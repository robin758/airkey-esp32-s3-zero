/*
 * Airkey ESP32-S3-Zero 蓝牙转 USB HID 键盘桥接主控模块
 *
 * 职责边界：
 *   - bridge.c         : 共享状态定义、设备命名、紧急急停与物理 BOOT 键守护、USB 保活看门狗、命令分发与 app_main
 *   - ble_gatt.c       : NimBLE GATT/GAP、PSRAM 环形缓冲并发封装与低 MTU 分片通知
 *   - usb_keyboard.c   : TinyUSB 描述符/回调、10 档卡帧节奏、GBK Alt+小键盘与 UMOD:4 钩子帧编码
 *   - raw_hid_clip.c   : ENABLE_BIDIRECTIONAL_HID=1 下的 Vendor Raw HID 剪贴板回传与瞬发粘贴
 *   - nvs_prefs.c      : NVS 1.5s 防抖断电记忆
 *   - protocol_core.c  : 纯 C99 可主机单测协议算法（环形缓冲、CRC16、Base64、Base32、DEBUG 分片等）
 *   - rgb_led.c        : GPIO21 WS2812 RGB 异步指示灯
 */
#include "bridge_internal.h"

#include "esp_heap_caps.h"
#include "esp_mac.h"
#include "driver/gpio.h"
#include "nvs_flash.h"

/* ---------- 跨模块共享全局状态 ---------- */
char s_serial_str[32];
char s_device_name[64];
char s_usb_product_name[64];

portMUX_TYPE s_state_spinlock = portMUX_INITIALIZER_UNLOCKED;
TaskHandle_t s_keepalive_task = NULL;

volatile uint16_t s_conn_handle = BLE_HS_CONN_HANDLE_NONE;
volatile uint32_t s_disconnect_seq = 0;
volatile uint32_t s_stop_seq = 0;
volatile uint32_t s_usb_umount_seq = 0;
volatile bool s_initial_status_pending = false;

volatile uint8_t s_unicode_mode = UNI_MODE_GBK;
volatile uint8_t s_speed = 10;
volatile bool s_ascii_alt_in_gbk = (DEFAULT_ASCII_ALT_IN_GBK != 0);
volatile bool s_key_rolling = true;
uint8_t s_prev_ascii_usage = 0;
uint8_t s_prev_ascii_mod = 0;
bool s_ascii_key_held = false;

volatile bool s_num_lock_on = false;
volatile bool s_num_lock_known = false;
volatile bool s_num_lock_unknown_warned = false;
volatile bool s_num_lock_toggle_failed = false;
volatile bool s_caps_lock_on = false;
volatile bool s_caps_lock_known = false;
volatile bool s_last_was_alt_combo = false;

volatile uint8_t s_detected_host_os = HOST_OS_UNKNOWN;
volatile bool s_host_os_from_helper = false;
volatile bool s_host_os_settle_logged = false;
volatile uint32_t s_hid_led_report_count = 0;
volatile bool s_hid_set_idle_seen = false;
volatile uint8_t s_hid_set_idle_rate = 0;
volatile bool s_usb_mount_valid = false;
volatile TickType_t s_usb_mount_tick = 0;

volatile bool s_hid_failed = false;
volatile bool s_stop_requested = false;
volatile bool s_typing_active = false;

SemaphoreHandle_t s_hid_mtx = NULL;
SemaphoreHandle_t s_hid_tx_done_sem = NULL;
volatile bool s_key_down = false;
volatile TickType_t s_key_down_since = 0;

airkey_rb_t s_rb_core = {0};
uint8_t *s_rb = NULL;
size_t s_rb_cap = 0;
SemaphoreHandle_t s_rb_mtx = NULL;
SemaphoreHandle_t s_rx_sem = NULL;
volatile bool s_rx_at_line_start = true;

static SemaphoreHandle_t s_boot_btn_sem = NULL;

static bool led_hook_is_typing(void) { return s_typing_active; }
static bool led_hook_is_ble_connected(void) { return s_conn_handle != BLE_HS_CONN_HANDLE_NONE; }
static bool led_hook_is_usb_mounted(void) { return tud_mounted(); }

static void init_device_name(void)
{
    if (BRIDGE_SERIAL_NUMBER[0] == '\0' || !strcasecmp(BRIDGE_SERIAL_NUMBER, "AUTO")) {
        uint8_t mac[6] = {0};
        if (esp_read_mac(mac, ESP_MAC_BT) == ESP_OK) {
            snprintf(s_serial_str, sizeof(s_serial_str), "%02X%02X", mac[4], mac[5]);
        } else {
            snprintf(s_serial_str, sizeof(s_serial_str), "0001");
        }
    } else {
        snprintf(s_serial_str, sizeof(s_serial_str), "%s", BRIDGE_SERIAL_NUMBER);
    }

    snprintf(s_device_name, sizeof(s_device_name), "%s-%s",
             BRIDGE_DEVICE_NAME, s_serial_str);
    snprintf(s_usb_product_name, sizeof(s_usb_product_name), "%s",
             BRIDGE_USB_PRODUCT_NAME);
}

void reset_host_os_detection(void)
{
    portENTER_CRITICAL(&s_state_spinlock);
    s_detected_host_os = HOST_OS_UNKNOWN;
    s_host_os_from_helper = false;
    s_host_os_settle_logged = false;
    s_hid_led_report_count = 0;
    s_hid_set_idle_seen = false;
    s_hid_set_idle_rate = 0;
    s_usb_mount_valid = false;
    s_usb_mount_tick = 0;
    portEXIT_CRITICAL(&s_state_spinlock);
}

/* 统一急停入口（可从 BLE 回调、物理 BOOT 键任务或 data_task 调用，原子清零旧指令且不抹除后续新指令） */
void trigger_emergency_stop(const char *why)
{
    if (s_rb_mtx) {
        xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
        airkey_rb_clear(&s_rb_core);
        s_rx_at_line_start = true;
        s_stop_seq++;
        s_stop_requested = true;
        xSemaphoreGive(s_rb_mtx);
    } else {
        s_stop_seq++;
        s_stop_requested = true;
    }
    mark_stop_led(1200);
    if (s_rx_sem) xSemaphoreGive(s_rx_sem);
    if (s_hid_tx_done_sem) xSemaphoreGive(s_hid_tx_done_sem);
#if ENABLE_BIDIRECTIONAL_HID
    paste_wakeup_ack_on_stop();
#endif
    ESP_LOGW(TAG, "EMERGENCY STOP requested (%s)", why ? why : "manual");
}

/* ---------- 安全阀：BOOT 键（GPIO0）下降沿中断唤醒 = 紧急停止 ---------- */
#define BOOT_BTN_GPIO GPIO_NUM_0

static void IRAM_ATTR boot_btn_isr_handler(void *arg)
{
    (void)arg;
    BaseType_t woken = pdFALSE;
    if (s_boot_btn_sem) {
        xSemaphoreGiveFromISR(s_boot_btn_sem, &woken);
        if (woken == pdTRUE) {
            portYIELD_FROM_ISR();
        }
    }
}

static void safety_task(void *arg)
{
    (void)arg;
    gpio_config_t cfg = {
        .pin_bit_mask = BIT64(BOOT_BTN_GPIO),
        .mode = GPIO_MODE_INPUT,
        .pull_up_en = true,
        .pull_down_en = false,
        .intr_type = GPIO_INTR_NEGEDGE,
    };
    gpio_config(&cfg);
    esp_err_t isr_err = gpio_install_isr_service(0);
    if (isr_err == ESP_OK || isr_err == ESP_ERR_INVALID_STATE) {
        (void)gpio_isr_handler_add(BOOT_BTN_GPIO, boot_btn_isr_handler, NULL);
    }
    bool prev = (gpio_get_level(BOOT_BTN_GPIO) != 0);
    while (1) {
        if (s_boot_btn_sem) {
            xSemaphoreTake(s_boot_btn_sem, pdMS_TO_TICKS(500));
        } else {
            vTaskDelay(pdMS_TO_TICKS(50));
        }
        bool now = (gpio_get_level(BOOT_BTN_GPIO) != 0);
        if (prev && !now) {
            trigger_emergency_stop("BOOT button");
            hid_send_report_ex(0, NULL, 200u);
            vTaskDelay(pdMS_TO_TICKS(40));
            now = (gpio_get_level(BOOT_BTN_GPIO) != 0);
        }
        prev = now;
    }
}

/* ---------- USB 保活 + 防卡键看门狗 + 换机拔插检测 + PC 瞬发助手监控 ---------- */
static void usb_keepalive_task(void *arg)
{
    (void)arg;
    bool prev_mounted = false;
    uint8_t prev_host_os = HOST_OS_UNKNOWN;
    uint32_t seen_umount_seq = s_usb_umount_seq;
#if ENABLE_BIDIRECTIONAL_HID
    bool prev_paste_online = false;
    uint8_t prev_paste_os = PC_HELPER_OS_UNKNOWN;
    bool prev_paste_v2 = false;
#endif
    TickType_t last_keepalive = xTaskGetTickCount();

    while (1) {
        bool send_initial = false;
        portENTER_CRITICAL(&s_state_spinlock);
        if (s_initial_status_pending && s_conn_handle != BLE_HS_CONN_HANDLE_NONE) {
            s_initial_status_pending = false;
            send_initial = true;
        }
        portEXIT_CRITICAL(&s_state_spinlock);
        if (send_initial) {
            notify_status_paced("STATUS:READY");
            notify_caps_paced();
            notify_status_paced(tud_mounted() ? "STATUS:USB=1" : "STATUS:USB=0");
            if (tud_mounted()) {
                if (s_detected_host_os == HOST_OS_MAC) {
                    notify_status_paced("STATUS:OS=MAC");
                } else if (s_detected_host_os == HOST_OS_WIN) {
                    notify_status_paced("STATUS:OS=WIN");
                }
            }
#if ENABLE_BIDIRECTIONAL_HID
            notify_paste_state_paced();
#endif
        }

        bool now_mounted = tud_mounted();
        uint32_t cur_umount_seq = s_usb_umount_seq;
        bool saw_umount = (cur_umount_seq != seen_umount_seq);
        if (prev_mounted != now_mounted || saw_umount) {
            seen_umount_seq = cur_umount_seq;
            ESP_LOGI(TAG, "USB mount state changed: %d -> %d (umount_ev=%d)",
                     (int)prev_mounted, (int)now_mounted, (int)saw_umount);
            mark_activity();
            if (!now_mounted) {
                s_num_lock_known = false;
                s_num_lock_unknown_warned = false;
                s_num_lock_toggle_failed = false;
                s_caps_lock_known = false;
                s_caps_lock_on = false;
                s_last_was_alt_combo = false;
                reset_host_os_detection();
                prev_host_os = HOST_OS_UNKNOWN;
#if ENABLE_BIDIRECTIONAL_HID
                pc_helper_clear_lease();
                raw_rsp_queue_reset();
#endif
            } else {
                if (saw_umount) {
                    prev_host_os = HOST_OS_UNKNOWN;
                }
                portENTER_CRITICAL(&s_state_spinlock);
                if (!s_usb_mount_valid) {
                    s_usb_mount_tick = xTaskGetTickCount();
                    s_usb_mount_valid = true;
                }
                portEXIT_CRITICAL(&s_state_spinlock);
            }
            if (!now_mounted) {
#if ENABLE_BIDIRECTIONAL_HID
                clip_clear_rx_on_usb_reset();
#endif
            }
            if (!now_mounted || saw_umount) {
                if (s_hid_mtx) {
                    xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
                    s_key_down = false;
                    s_key_down_since = 0;
                    xSemaphoreGive(s_hid_mtx);
                }
            }
            prev_mounted = now_mounted;
            last_keepalive = xTaskGetTickCount();
            /* KVM 快速换机（<200ms 拔插）补发一次 USB=0，确保手机端清空旧宿主机 OS 记忆 */
            if (saw_umount && now_mounted) {
                notify_status_paced("STATUS:USB=0");
            }
            notify_usb_state();
        }

        if (now_mounted) {
            bool log_stay_unk = false;
            bool idle_seen_snap = false;
            uint8_t idle_rate_snap = 0;
            uint8_t cur_host_os = HOST_OS_UNKNOWN;
            bool from_helper_snap = false;
            TickType_t now_tick = xTaskGetTickCount();
            portENTER_CRITICAL(&s_state_spinlock);
            if (!s_host_os_settle_logged &&
                s_usb_mount_valid &&
                (int32_t)(now_tick - s_usb_mount_tick) >= (int32_t)pdMS_TO_TICKS(HOST_OS_DETECT_SETTLE_MS)) {
                s_host_os_settle_logged = true;
                if (!s_host_os_from_helper &&
                    s_detected_host_os == HOST_OS_UNKNOWN &&
                    s_hid_led_report_count == 0) {
                    log_stay_unk = true;
                    idle_seen_snap = s_hid_set_idle_seen;
                    idle_rate_snap = s_hid_set_idle_rate;
                }
            }
            cur_host_os = s_detected_host_os;
            from_helper_snap = s_host_os_from_helper;
            portEXIT_CRITICAL(&s_state_spinlock);
            if (log_stay_unk) {
                ESP_LOGI(TAG, "USB HID host OS stays UNK (no initial LED report in %ums, idle=%d/%u; avoiding false Mac switch)",
                         (unsigned)HOST_OS_DETECT_SETTLE_MS,
                         (int)idle_seen_snap, (unsigned)idle_rate_snap);
            }
            if (cur_host_os != prev_host_os) {
                prev_host_os = cur_host_os;
                if (cur_host_os != HOST_OS_UNKNOWN) {
                    ESP_LOGI(TAG, "Detected host OS changed -> %s (helper=%d)",
                             host_os_label(cur_host_os), (int)from_helper_snap);
                    notify_host_os_state();
                }
            }
        }

#if ENABLE_BIDIRECTIONAL_HID
        clip_check_rx_timeout();
        bool now_paste_online = false;
        uint8_t now_paste_os = PC_HELPER_OS_UNKNOWN;
        bool now_paste_v2 = false;
        pc_helper_snapshot_ex(&now_paste_online, &now_paste_os, &now_paste_v2);
        if (now_paste_online != prev_paste_online ||
            now_paste_os != prev_paste_os ||
            now_paste_v2 != prev_paste_v2) {
            prev_paste_online = now_paste_online;
            prev_paste_os = now_paste_os;
            prev_paste_v2 = now_paste_v2;
            ESP_LOGI(TAG, "PC paste helper state changed: online=%d os=%u v2=%d",
                     (int)now_paste_online, (unsigned)now_paste_os, (int)now_paste_v2);
            notify_paste_state();
        }
#endif

        nvs_prefs_maybe_flush();

        if (now_mounted && s_hid_mtx) {
            xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
            TickType_t now = xTaskGetTickCount();
            if (s_key_down) {
                int32_t held_signed = (int32_t)(now - s_key_down_since);
                bool idle_stuck = (!s_typing_active && held_signed >= (int32_t)pdMS_TO_TICKS(STUCK_KEY_IDLE_MS));
                bool active_stuck = (held_signed >= (int32_t)pdMS_TO_TICKS(STUCK_KEY_ACTIVE_MS));
                if ((idle_stuck || active_stuck) && tud_hid_n_ready(0)) {
                    if (tud_hid_keyboard_report(REPORT_ID_KEYBOARD, 0, NULL)) {
                        s_key_down = false;
                        s_key_down_since = 0;
                        ESP_LOGW(TAG, "watchdog released stuck key (held=%ld ms, typing=%d)",
                                 (long)(held_signed * (int32_t)portTICK_PERIOD_MS), (int)s_typing_active);
                    }
                }
            } else if (!s_typing_active &&
                       (int32_t)(now - last_keepalive) >= (int32_t)pdMS_TO_TICKS(USB_KEEPALIVE_INTERVAL_MS)) {
                if (tud_hid_n_ready(0)) {
                    tud_hid_keyboard_report(REPORT_ID_KEYBOARD, 0, NULL);
                    last_keepalive = now;
                }
            }
            xSemaphoreGive(s_hid_mtx);
        }

        ulTaskNotifyTake(pdTRUE, pdMS_TO_TICKS(WATCHDOG_POLL_MS));
    }
}

/* ---------- 命令解析与分发 ---------- */
static void handle_command(char *line)
{
    size_t n = strlen(line);
    while (n > 0 && line[n - 1] == '\r') line[--n] = 0;

    char *colon = strchr(line, ':');
    char *cmd = line;
    char *arg = "";
    if (colon) {
        *colon = 0;
        arg = colon + 1;
    }
    airkey_trim_trailing_spaces(cmd);

    if (!strcasecmp(cmd, "TEXT")) {
        s_hid_failed = false;
        s_typing_active = true;
        handle_text(arg);
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "TEXTN")) {
        s_hid_failed = false;
        s_typing_active = true;
        handle_text_escaped(arg);
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "KEY")) {
        airkey_trim_trailing_spaces(arg);
        uint8_t usage = key_from_name(arg);
        if (!usage) { notify_status("ERR:INVALID_KEY"); return; }
        s_hid_failed = false;
        s_typing_active = true;
        wait_after_alt_before_plain();
        hid_press(0, usage);
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "MOD")) {
        airkey_trim_trailing_spaces(arg);
        char buf[128];
        strncpy(buf, arg, sizeof(buf) - 1);
        buf[sizeof(buf) - 1] = 0;
        uint8_t mod = 0;
        char *last = NULL;
        char *saveptr = NULL;
        char *tok = strtok_r(buf, "+", &saveptr);
        while (tok) {
            char *nxt = strtok_r(NULL, "+", &saveptr);
            if (nxt == NULL) { last = tok; break; }
            uint8_t m = modifiers_from_string(tok);
            if (m == 0) { notify_status("ERR:INVALID_MOD"); return; }
            mod |= m;
            tok = nxt;
        }
        uint8_t usage = 0;
        if (last && last[0] != '\0' && last[1] == '\0') {
            uint8_t m = 0;
            if (ascii_to_hid(last[0], &m, &usage)) {
                if (!(last[0] >= 'A' && last[0] <= 'Z')) {
                    mod |= m;
                }
            }
        } else if (last) {
            usage = key_from_name(last);
        }
        if (!usage) { notify_status("ERR:INVALID_KEY"); return; }
        s_hid_failed = false;
        s_typing_active = true;
        wait_after_alt_before_plain();
        hid_press(mod, usage);
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "UNI")) {
        airkey_trim_trailing_spaces(arg);
        const char *uarg = arg;
        while (*uarg == ' ' || *uarg == '\t') uarg++;
        int ubase = 10;
        if (uarg[0] == '0' && (uarg[1] == 'x' || uarg[1] == 'X')) {
            uarg += 2;
            ubase = 16;
        }
        uint32_t cp = 0;
        if (!airkey_parse_uint_strict(uarg, ubase, &cp) || cp == 0 || cp > 0x10FFFFu ||
            (cp >= 0xD800u && cp <= 0xDFFFu)) {
            notify_status("ERR:BAD_CODEPOINT");
            return;
        }
        s_hid_failed = false;
        s_typing_active = true;
        type_codepoint(cp);
        flush_ascii_rollover();
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "HOOKB")) {
        airkey_trim_trailing_spaces(arg);
        handle_hook_b64(arg);
    } else if (!strcasecmp(cmd, "UMOD")) {
        airkey_trim_trailing_spaces(arg);
        uint32_t mode = 0;
        if (!airkey_parse_uint_strict(arg, 10, &mode) ||
            (mode != UNI_MODE_GBK && mode != UNI_MODE_HOOK)) {
            notify_status("ERR:INVALID_MODE");
            return;
        }
        if (s_unicode_mode != (uint8_t)mode) {
            s_unicode_mode = (uint8_t)mode;
            nvs_mark_prefs_dirty();
        }
        notify_status("OK");
    } else if (!strcasecmp(cmd, "SPEED")) {
        airkey_trim_trailing_spaces(arg);
        uint32_t level = 0;
        if (!airkey_parse_uint_strict(arg, 10, &level) || level < 1u || level > 10u) {
            notify_status("ERR:INVALID_SPEED");
            return;
        }
        if (s_speed != (uint8_t)level) {
            s_speed = (uint8_t)level;
            nvs_mark_prefs_dirty();
        }
        notify_status("OK");
    } else if (!strcasecmp(cmd, "ASCII_ALT")) {
        airkey_trim_trailing_spaces(arg);
        uint32_t enabled = 0;
        if (!airkey_parse_uint_strict(arg, 10, &enabled) || enabled > 1u) {
            notify_status("ERR:INVALID_ARG");
            return;
        }
        bool next_val = (enabled == 1u);
        if (s_ascii_alt_in_gbk != next_val) {
            s_ascii_alt_in_gbk = next_val;
            nvs_mark_prefs_dirty();
        }
        notify_status("OK");
    } else if (!strcasecmp(cmd, "MAC_HEX")) {
        notify_status("OK");
    } else if (!strcasecmp(cmd, "KEY_ROLL")) {
        airkey_trim_trailing_spaces(arg);
        uint32_t enabled = 0;
        if (!airkey_parse_uint_strict(arg, 10, &enabled) || enabled > 1u) {
            notify_status("ERR:INVALID_ARG");
            return;
        }
        bool next_val = (enabled == 1u);
        if (s_key_rolling != next_val) {
            s_key_rolling = next_val;
            nvs_mark_prefs_dirty();
        }
        notify_status("OK");
    } else if (!strcasecmp(cmd, "CLIP_CAP")) {
#if ENABLE_BIDIRECTIONAL_HID
        airkey_trim_trailing_spaces(arg);
        handle_clip_cap(arg);
#else
        notify_status("ERR:NO_PASTE");
#endif
    } else if (!strcasecmp(cmd, "PASTE_BEGIN")) {
#if ENABLE_BIDIRECTIONAL_HID
        airkey_trim_trailing_spaces(arg);
        handle_paste_begin(arg);
#endif
    } else if (!strcasecmp(cmd, "PASTE_B64")) {
#if ENABLE_BIDIRECTIONAL_HID
        airkey_trim_trailing_spaces(arg);
        handle_paste_b64(arg);
#endif
    } else if (!strcasecmp(cmd, "PASTE_END")) {
#if ENABLE_BIDIRECTIONAL_HID
        handle_paste_end();
#else
        notify_status("ERR:NO_PASTE");
#endif
    } else if (!strcasecmp(cmd, "DEBUG")) {
        static char dbuf[384];
        const char *os_str = host_os_label(s_detected_host_os);
#if ENABLE_BIDIRECTIONAL_HID
        bool p_on = false;
        uint8_t p_os = PC_HELPER_OS_UNKNOWN;
        bool p_v2 = false;
        pc_helper_snapshot_ex(&p_on, &p_os, &p_v2);
        unsigned clip2_kb = (unsigned)((raw_hid_clip_max_wire_bytes() / 1024u) & 0xFFFFu);
        snprintf(dbuf, sizeof(dbuf),
                 "DBG:mount=%d susp=%d ready=%d hidrdy=%d umod=%u spd=%u nl=%d/%d cl=%d/%d aalt=%d kroll=%d bidir=1 csub=%d/%d phelp=%d/%u os=%s hz=%u caps=TEXTN,HOOK3,HOOKB,CLIP2=%u pv2=%d hv2=%d fw=%s sn=%s",
                 (int)tud_mounted(), (int)tud_suspended(), (int)tud_ready(),
                 (int)tud_hid_n_ready(0), (unsigned)s_unicode_mode, (unsigned)s_speed,
                 (int)s_num_lock_known, (int)s_num_lock_on,
                 (int)s_caps_lock_known, (int)s_caps_lock_on,
                 (int)s_ascii_alt_in_gbk, (int)s_key_rolling,
                 (int)s_clip_notify_en, (int)s_clip_indicate_en,
                 (int)p_on, (unsigned)(p_on ? p_os : 0u),
                 os_str, (unsigned)configTICK_RATE_HZ,
                 clip2_kb, (int)s_phone_clip_v2, (int)p_v2, AIRKEY_FW_VERSION, s_serial_str);
#else
        snprintf(dbuf, sizeof(dbuf),
                 "DBG:mount=%d susp=%d ready=%d hidrdy=%d umod=%u spd=%u nl=%d/%d cl=%d/%d aalt=%d kroll=%d bidir=0 os=%s hz=%u caps=TEXTN,HOOK3,HOOKB fw=%s sn=%s",
                 (int)tud_mounted(), (int)tud_suspended(), (int)tud_ready(),
                 (int)tud_hid_n_ready(0), (unsigned)s_unicode_mode, (unsigned)s_speed,
                 (int)s_num_lock_known, (int)s_num_lock_on,
                 (int)s_caps_lock_known, (int)s_caps_lock_on,
                 (int)s_ascii_alt_in_gbk, (int)s_key_rolling,
                 os_str, (unsigned)configTICK_RATE_HZ, AIRKEY_FW_VERSION, s_serial_str);
#endif
        notify_debug_chunked(dbuf);
    } else if (!strcasecmp(cmd, "STOP")) {
        trigger_emergency_stop("STOP command");
    } else {
        notify_status("ERR:INVALID_CMD");
    }
}

/* ---------- 消费者任务：从 PSRAM 缓冲批量取命令并执行（事件驱动零空转） ---------- */
static void data_task(void *arg)
{
    (void)arg;
    static char line[MAX_CMD_LINE];
    uint8_t bulk[128];
    size_t bulk_len = 0;
    size_t bulk_pos = 0;
    size_t len = 0;
    bool discard_until_eol = false;
    uint32_t seen_stop_seq = s_stop_seq;
    uint32_t seen_disconnect_seq = s_disconnect_seq;
    ESP_LOGI(TAG, "data task started, ring buffer %u bytes", (unsigned)s_rb_cap);
    while (1) {
        bool stop_triggered = false;
        bool disc_triggered = false;
        if (s_stop_seq != seen_stop_seq || s_disconnect_seq != seen_disconnect_seq || s_stop_requested) {
            if (s_rb_mtx) {
                xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
                if (s_stop_seq != seen_stop_seq) {
                    seen_stop_seq = s_stop_seq;
                    seen_disconnect_seq = s_disconnect_seq;
                    s_stop_requested = false;
                    stop_triggered = true;
                } else if (s_disconnect_seq != seen_disconnect_seq) {
                    seen_disconnect_seq = s_disconnect_seq;
                    s_stop_requested = false;
                    disc_triggered = true;
                } else if (s_stop_requested) {
                    s_stop_requested = false;
                    stop_triggered = true;
                }
                xSemaphoreGive(s_rb_mtx);
            } else {
                if (s_stop_seq != seen_stop_seq || s_stop_requested) {
                    seen_stop_seq = s_stop_seq;
                    seen_disconnect_seq = s_disconnect_seq;
                    s_stop_requested = false;
                    stop_triggered = true;
                } else if (s_disconnect_seq != seen_disconnect_seq) {
                    seen_disconnect_seq = s_disconnect_seq;
                    disc_triggered = true;
                }
            }
        }
        if (stop_triggered) {
            len = 0;
            bulk_len = 0;
            bulk_pos = 0;
            discard_until_eol = false;
#if ENABLE_BIDIRECTIONAL_HID
            paste_reset_rx();
#endif
            s_typing_active = false;
            s_last_was_alt_combo = false;
            s_ascii_key_held = false;
            s_prev_ascii_usage = 0;
            s_prev_ascii_mod = 0;
            hid_send_report_ex(0, NULL, 250u);
            notify_status("OK:STOPPED");
            ESP_LOGI(TAG, "STOP consumed: output interrupted & local line cleared");
            continue;
        }
        if (disc_triggered) {
            bulk_len = 0;
            bulk_pos = 0;
            if (len > 0 || discard_until_eol) {
                ESP_LOGW(TAG, "BLE disconnect cleanup: discarded incomplete fragment (%u bytes)",
                         (unsigned)len);
                len = 0;
                discard_until_eol = false;
            }
#if ENABLE_BIDIRECTIONAL_HID
            paste_reset_rx();
#endif
            s_typing_active = false;
            s_last_was_alt_combo = false;
            s_ascii_key_held = false;
            s_prev_ascii_usage = 0;
            s_prev_ascii_mod = 0;
            bool key_stuck = false;
            if (s_hid_mtx) {
                xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
                key_stuck = s_key_down;
                xSemaphoreGive(s_hid_mtx);
            }
            if (key_stuck) {
                hid_send_report_ex(0, NULL, 250u);
            }
            continue;
        }
        if (bulk_pos >= bulk_len) {
            bulk_pos = 0;
            bulk_len = rb_pop_bulk(bulk, sizeof(bulk));
            if (bulk_len == 0) {
                if (s_rx_sem) {
                    xSemaphoreTake(s_rx_sem, portMAX_DELAY);
                } else {
                    vTaskDelay(pdMS_TO_TICKS(20));
                }
                continue;
            }
        }
        uint8_t ch = bulk[bulk_pos++];
        if (ch == '\n' || ch == '\r') {
            if (discard_until_eol) {
                discard_until_eol = false;
                len = 0;
            } else if (len > 0) {
                line[len] = 0;
                handle_command(line);
                airkey_secure_zero(line, len);
                len = 0;
            }
            continue;
        }
        if (discard_until_eol) {
            continue;
        }
        if (len < sizeof(line) - 1) {
            line[len++] = (char)ch;
        } else {
            len = 0;
            discard_until_eol = true;
            notify_status("ERR:TEXT_TOO_LARGE");
        }
    }
}

void app_main(void)
{
    init_device_name();

    esp_err_t ret = nvs_flash_init();
    if (ret == ESP_ERR_NVS_NO_FREE_PAGES || ret == ESP_ERR_NVS_NEW_VERSION_FOUND) {
        ESP_ERROR_CHECK(nvs_flash_erase());
        ret = nvs_flash_init();
    }
    ESP_ERROR_CHECK(ret);
    nvs_load_prefs();
    mark_activity();

    s_hid_mtx = xSemaphoreCreateMutex();
    s_hid_tx_done_sem = xSemaphoreCreateBinary();
    if (!s_hid_mtx || !s_hid_tx_done_sem) { ESP_LOGE(TAG, "no mem for HID sync"); return; }

#if ENABLE_BIDIRECTIONAL_HID
    if (!raw_hid_clip_init()) {
        return;
    }
#endif

    airkey_rgb_led_init();

    /* 1) USB HID 键盘（可选双接口 Vendor Raw HID） */
    usb_hid_init();

    /* 2) PSRAM 大缓冲 */
    s_rb = (uint8_t *)heap_caps_malloc(RX_BUF_PSRAM_SIZE, MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT);
    s_rb_cap = RX_BUF_PSRAM_SIZE;
    if (!s_rb) {
        s_rb = (uint8_t *)malloc(RX_BUF_FALLBACK);
        s_rb_cap = RX_BUF_FALLBACK;
        ESP_LOGW(TAG, "PSRAM alloc failed, fallback to %d bytes", RX_BUF_FALLBACK);
    }
    if (!s_rb) { ESP_LOGE(TAG, "no mem for ring buffer"); return; }
    airkey_rb_init(&s_rb_core, s_rb, s_rb_cap);
    s_rb_mtx = xSemaphoreCreateMutex();
    s_rx_sem = xSemaphoreCreateBinary();
    s_boot_btn_sem = xSemaphoreCreateBinary();
    if (!s_rb_mtx || !s_rx_sem || !s_boot_btn_sem) { ESP_LOGE(TAG, "no mem for ring/button sync"); return; }

    /* 3) 先拉起消费者/急停/保活/双向/状态灯任务，再启动 BLE Host 避免早期回调竞态 */
    if (xTaskCreate(data_task, "data_task", 5120, NULL, 5, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create data_task failed");
    }
    if (xTaskCreate(safety_task, "safety_task", 3584, NULL, 6, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create safety_task failed");
    }
    if (xTaskCreate(usb_keepalive_task, "usb_keepalive", 5120, NULL, 4, &s_keepalive_task) != pdPASS) {
        ESP_LOGE(TAG, "create usb_keepalive failed");
    }
#if ENABLE_BIDIRECTIONAL_HID
    raw_hid_clip_start_tasks();
#endif
    const airkey_led_status_hooks_t led_hooks = {
        .is_typing = led_hook_is_typing,
        .is_ble_connected = led_hook_is_ble_connected,
        .is_usb_mounted = led_hook_is_usb_mounted,
    };
    airkey_rgb_led_start_task(&led_hooks);

    /* 4) BLE 数据通道（NimBLE）：接收手机命令 */
    if (!ble_gatt_init()) {
        return;
    }

#if ENABLE_BIDIRECTIONAL_HID
    ESP_LOGI(TAG, "BRIDGE READY (BIDIR): %s | USB Keyboard+RawHID(0x%04X:0x%04X) + BLE(0x1234..0x1237) | buf=%u KB",
             s_device_name, (unsigned)BRIDGE_USB_VID, (unsigned)BRIDGE_USB_PID, (unsigned)(s_rb_cap / 1024));
#else
    ESP_LOGI(TAG, "BRIDGE READY: %s | USB HID out + BLE(0x1234/0x1235/0x1236) | buf=%u KB",
             s_device_name, (unsigned)(s_rb_cap / 1024));
#endif
}
