/*
 * Airkey ESP32-S3-Zero 蓝牙转 USB HID 键盘桥接固件
 *
 * 手机 <-> 板子 BLE GATT 数据通道（兼容 Airkey App）：
 *   Service  0x1234
 *   写特征   0x1235  (手机 -> 板子: TEXT/KEY/MOD/UNI/UMOD/SPEED/STOP/ASCII_ALT/DEBUG，行尾 \n)
 *   通知特征 0x1236  (板子 -> 手机: OK / OK:STOPPED / ERR:xxx / STATUS:READY / DBG:...)
 *
 * 面向 Waveshare ESP32-S3-Zero (ESP32-S3FH4R2: 4MB Flash + 2MB Quad PSRAM) 的优化项：
 *   1. 修复 handle_command() 裁剪行尾空格导致 Lite 逐字发送及句末空格丢失的 Bug
 *   2. 引入 s_hid_mtx 互斥锁 + 卡键超时阈值，彻底消除看门狗误杀正常 Alt+小键盘 汉字输入
 *   3. 完善急停逻辑：物理 BOOT(GPIO0) 与 BLE STOP 均立即打断当前输出、清空行缓冲与环形缓冲
 *   4. 拔插换电脑自动重置主机 NumLock LED 记忆状态
 *   5. 驱动板载 GPIO21 WS2812 RGB 状态灯（低亮度指示 USB/BLE/打字/急停/异常状态）
 *   6. 支持基于芯片 BLE MAC 后 4 位自动生成唯一后缀，避免多台设备同名防误连
 *   7. 预留 ASCII_ALT 可选模式，供医院中文输入法常驻环境下测试防英文/标点劫持
 */
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <ctype.h>
#include <stdbool.h>
#include <strings.h>
#include <limits.h>

#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "freertos/semphr.h"
#include "freertos/queue.h"

#include "esp_log.h"
#include "esp_heap_caps.h"
#include "esp_mac.h"
#include "driver/gpio.h"

#include "host/ble_hs.h"
#include "host/ble_att.h"
#include "host/ble_uuid.h"
#include "host/ble_hs_mbuf.h"
#include "host/ble_gatt.h"
#include "host/util/util.h"
#include "os/os_mbuf.h"

#include "tinyusb.h"
#include "class/hid/hid_device.h"

#include "nimble/nimble_port.h"
#include "nimble/nimble_port_freertos.h"
#include "host/ble_hs_adv.h"
#include "services/gap/ble_svc_gap.h"
#include "services/gatt/ble_svc_gatt.h"
#include "nvs.h"
#include "nvs_flash.h"
#include "gbk_table.h"
#include "protocol_core.h"
#include "rgb_led.h"

static const char *TAG = "AIRKEY_ZERO";

#ifndef BRIDGE_DEVICE_NAME
#define BRIDGE_DEVICE_NAME "Airkey"
#endif
#ifndef BRIDGE_USB_PRODUCT_NAME
#define BRIDGE_USB_PRODUCT_NAME "USB HID Keyboard"
#endif
#ifndef BRIDGE_USB_MANUFACTURER
#define BRIDGE_USB_MANUFACTURER "Generic"
#endif
#ifndef BRIDGE_SERIAL_NUMBER
#define BRIDGE_SERIAL_NUMBER "AUTO"
#endif
#ifndef DEFAULT_ASCII_ALT_IN_GBK
#define DEFAULT_ASCII_ALT_IN_GBK 0
#endif
#ifndef ENABLE_BIDIRECTIONAL_HID
#define ENABLE_BIDIRECTIONAL_HID 0
#endif
#if ENABLE_BIDIRECTIONAL_HID && (!defined(CFG_TUD_HID) || (CFG_TUD_HID < 2))
#error "ENABLE_BIDIRECTIONAL_HID=1 requires CONFIG_TINYUSB_HID_COUNT>=2 (overlay sdkconfig.bidirectional_hid.defaults)"
#endif
#ifndef BRIDGE_USB_VID
#define BRIDGE_USB_VID 0x303A
#endif
#ifndef BRIDGE_USB_PID
#define BRIDGE_USB_PID 0x4012
#endif

static char s_serial_str[32];
static char s_device_name[64];
static char s_usb_product_name[64];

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

    /* BLE 广播名使用 Airkey-<MAC后4位>；USB 产品名使用规整英文以提升旧版 Windows 兼容性 */
    snprintf(s_device_name, sizeof(s_device_name), "%s-%s",
             BRIDGE_DEVICE_NAME, s_serial_str);
    snprintf(s_usb_product_name, sizeof(s_usb_product_name), "%s",
             BRIDGE_USB_PRODUCT_NAME);
}

/* ---------- 协议 UUID（与 Airkey App 一致） ---------- */
#define DATA_SVC_UUID      0x1234
#define DATA_CMD_UUID      0x1235
#define DATA_STATUS_UUID   0x1236
#if ENABLE_BIDIRECTIONAL_HID
#define DATA_CLIP_UUID     0x1237

/* ---------- 双向剪贴板回传协议（PC -> Vendor Raw HID -> BLE 0x1237 -> Android） ---------- */
#define CLIP_MAX_BYTES         (32u * 1024u)
#define CLIP_USB_FRAME_SIZE    64u
#define CLIP_USB_HEADER_SIZE   6u
#define CLIP_USB_PAYLOAD_MAX   58u
#define CLIP_RX_TIMEOUT_MS     5000u

#define CLIP_USB_MAGIC_REQ     0xCAu
#define CLIP_USB_MAGIC_RSP     0xCBu
#define PASTE_USB_MAGIC_PUSH   0xCCu

#define CLIP_USB_CMD_START        0x01u
#define CLIP_USB_CMD_DATA         0x02u
#define CLIP_USB_CMD_END          0x03u
#define CLIP_USB_CMD_CANCEL       0x04u
#define CLIP_USB_CMD_PING         0x10u
#define CLIP_USB_CMD_HELPER_HELLO 0x20u
#define CLIP_USB_CMD_PASTE_ACK    0x21u

#define PASTE_PUSH_START       0x01u
#define PASTE_PUSH_DATA        0x02u
#define PASTE_PUSH_END         0x03u
#define PASTE_PUSH_CANCEL      0x04u

#define PASTE_ACK_OK           0x00u
#define PASTE_ACK_ERR_CRC      0x01u
#define PASTE_ACK_ERR_SEQ      0x02u
#define PASTE_ACK_ERR_CLIP     0x03u

#define PC_HELPER_OS_UNKNOWN   0u
#define PC_HELPER_OS_WIN       1u
#define PC_HELPER_OS_MAC       2u

#define CLIP_RSP_ACK_OK        0x00u
#define CLIP_RSP_OK_SENT       0x01u
#define CLIP_RSP_ERR_NO_PHONE  0x02u
#define CLIP_RSP_ERR_TOO_LARGE 0x03u
#define CLIP_RSP_ERR_CRC       0x04u
#define CLIP_RSP_ERR_SEQ       0x05u
#define CLIP_RSP_ERR_BUSY      0x06u
#define CLIP_RSP_ERR_BLE_FAIL  0x07u

#define CLIP_BLE_TYPE_START    0xC1u
#define CLIP_BLE_TYPE_DATA     0xC2u
#endif

/* ---------- 缓冲 ---------- */
#define RX_BUF_PSRAM_SIZE  (512 * 1024)   /* 2MB Quad PSRAM 中划出 512KB 环形缓冲 */
#define RX_BUF_FALLBACK    (32 * 1024)    /* PSRAM 不可用时退回内部 RAM */
#define MAX_CMD_LINE       1200

/* ---------- 看门狗与保活参数 ---------- */
#define WATCHDOG_POLL_MS          200u
#define USB_KEEPALIVE_INTERVAL_MS 5000u
#define STUCK_KEY_IDLE_MS         500u    /* 非打字态下按键滞留超过 0.5 秒即强制释放 */
#define STUCK_KEY_ACTIVE_MS       3000u   /* 打字态下单个按键报告停滞超过 3 秒才判定卡键 */

/* USB HID usage */
#define MOD_LCTRL   0x01
#define MOD_LSHIFT  0x02
#define MOD_LALT    0x04
#define MOD_LGUI    0x08
#define MOD_RCTRL   0x10
#define MOD_RSHIFT  0x20
#define MOD_RALT    0x40
#define MOD_RGUI    0x80

#define KEY_A 0x04
#define KEY_V 0x19
#define KEY_X 0x1B
#define KEY_RETURN 0x28
#define KEY_ESC 0x29
#define KEY_BACKSPACE 0x2A
#define KEY_TAB 0x2B
#define KEY_SPACE 0x2C
#define KEY_KP_ADD 0x57
#define KEY_KP_0 0x62
#define KEY_NUMLOCK 0x53
#define KEY_F19 0x6E
#define KEY_F20 0x6F
#define REPORT_ID_KEYBOARD 1u

typedef enum {
    UNI_MODE_GBK  = 2,
    UNI_MODE_HOOK = 4,
} unicode_mode_t;

typedef struct {
    uint8_t key_down_ms;      /* 按键按下保持时长 */
    uint8_t key_up_ms;        /* 同字内连续按键抬起间隔 */
    uint8_t char_gap_ms;      /* 字符间额外间隔 */
    uint8_t alt_pre_rel_ms;   /* Alt/Option 组合码最后一位后、松开修饰键前等待 */
    uint8_t alt_post_rel_ms;  /* 松开 Alt/Option 后等待 OS 提交汉字 */
} speed_profile_t;

/*
 * 10 档精确毫秒节奏表（配合 CONFIG_FREERTOS_HZ=1000 + TinyUSB 帧完成事件同步 1ms USB 轮询）：
 *   1-5 档：医院老旧 HIS / 远程桌面稳健区（总耗时保持原样零退化）；
 *   6-8 档：日常高兼容高速区（8 档现代 Win/Mac/Edge 约 34~38 汉字/秒）；
 *   9-10 档：极限卡帧极速区（10 档标准按/抬约 55~65 汉字/秒，开启实验性滚键约 75~85 汉字/秒，英文 450+ 字/秒）。
 */
static const speed_profile_t s_speed_profiles[10] = {
    { 18, 18, 10, 60, 60 }, /* 1 档：极慢稳妥 */
    { 14, 14,  8, 45, 45 }, /* 2 档 */
    { 11, 11,  6, 35, 35 }, /* 3 档 */
    {  8,  8,  5, 25, 25 }, /* 4 档 */
    {  6,  6,  4, 18, 18 }, /* 5 档：默认 · 医院老电脑推荐 */
    {  5,  5,  2, 12, 12 }, /* 6 档：稳健提速 */
    {  4,  4,  2,  9, 11 }, /* 7 档：高速兼容（留足浏览器 Alt 释放余量） */
    {  2,  2,  1,  5,  8 }, /* 8 档：极速稳定（现代 Win/Mac/Edge 推荐） */
    {  1,  2,  1,  4,  5 }, /* 9 档：超速 */
    {  1,  1,  0,  2,  3 }, /* 10 档：1000Hz 卡帧满速 */
};

static uint16_t s_status_val_handle = 0;
#if ENABLE_BIDIRECTIONAL_HID
static uint16_t s_clip_val_handle = 0;
static volatile bool s_clip_notify_en = false;
static volatile bool s_clip_indicate_en = false;
static volatile bool s_pc_helper_has_lease = false;
static volatile uint8_t s_pc_helper_os = PC_HELPER_OS_UNKNOWN;
static volatile TickType_t s_pc_helper_expire_tick = 0;
static volatile uint32_t s_conn_gen = 0;
#endif
static volatile uint16_t s_conn_handle = BLE_HS_CONN_HANDLE_NONE;
static volatile uint32_t s_disconnect_seq = 0;
static volatile uint32_t s_stop_seq = 0;
static volatile uint32_t s_usb_umount_seq = 0;
static volatile bool s_initial_status_pending = false;
static TaskHandle_t s_keepalive_task = NULL;
static portMUX_TYPE s_state_spinlock = portMUX_INITIALIZER_UNLOCKED;

static void notify_status(const char *msg);
static void start_advertising(void);
#if ENABLE_BIDIRECTIONAL_HID
static bool pc_helper_is_online(void);
static void pc_helper_snapshot(bool *online, uint8_t *os);
static void pc_helper_clear_lease(void);
static void raw_rsp_queue_reset(void);
static void paste_wakeup_ack_on_stop(void);
static void clip_clear_rx_on_usb_reset(void);
static void clip_check_rx_timeout(void);
static const char *paste_state_msg(void);
static void notify_paste_state(void);
static void notify_paste_state_paced(void);
static void paste_reset_rx(void);
static void handle_paste_begin(const char *arg);
static void handle_paste_b64(const char *arg);
static void handle_paste_end(void);
#endif

static volatile uint8_t s_unicode_mode = UNI_MODE_GBK;
static volatile uint8_t s_speed = 5;
static volatile bool s_ascii_alt_in_gbk = (DEFAULT_ASCII_ALT_IN_GBK != 0);
static volatile bool s_key_rolling = false; /* 实验性不同位数字滚键（默认关闭） */
static uint8_t s_prev_ascii_usage = 0;

static inline const speed_profile_t *cur_speed_profile(void)
{
    uint8_t sp = s_speed;
    uint8_t idx = (sp >= 1u && sp <= 10u) ? (uint8_t)(sp - 1u) : 4u;
    return &s_speed_profiles[idx];
}

static volatile bool s_num_lock_on = false;
static volatile bool s_num_lock_known = false;
static volatile bool s_num_lock_unknown_warned = false;
static volatile bool s_caps_lock_on = false;
static volatile bool s_caps_lock_known = false;
static volatile bool s_last_was_alt_combo = false;

/* 宿主机系统识别（Windows vs macOS：仅高置信度信号触发，绝不因缺 LED 报告误切 Mac） */
#define HOST_OS_UNKNOWN           0u
#define HOST_OS_WIN               1u
#define HOST_OS_MAC               2u
#define HOST_OS_DETECT_SETTLE_MS  1800u
#if ENABLE_BIDIRECTIONAL_HID
_Static_assert(PC_HELPER_OS_UNKNOWN == HOST_OS_UNKNOWN &&
               PC_HELPER_OS_WIN == HOST_OS_WIN &&
               PC_HELPER_OS_MAC == HOST_OS_MAC,
               "PC_HELPER_OS_* must match HOST_OS_* values");
#endif

static volatile uint8_t s_detected_host_os = HOST_OS_UNKNOWN;
static volatile bool s_host_os_from_helper = false;
static volatile bool s_host_os_settle_logged = false;
static volatile uint32_t s_hid_led_report_count = 0;
static volatile bool s_hid_set_idle_seen = false;
static volatile uint8_t s_hid_set_idle_rate = 0;
static volatile bool s_usb_mount_valid = false;
static volatile TickType_t s_usb_mount_tick = 0;

static volatile bool s_hid_failed = false;
static volatile bool s_stop_requested = false;
static volatile bool s_typing_active = false;

/* HID 发送互斥锁、帧完成信号量与按键状态（仅在持有 s_hid_mtx 时读写 s_key_down / s_key_down_since） */
static SemaphoreHandle_t s_hid_mtx = NULL;
static SemaphoreHandle_t s_hid_tx_done_sem = NULL;
static volatile bool s_key_down = false;
static volatile TickType_t s_key_down_since = 0;

static inline bool tick_before(TickType_t now, TickType_t deadline)
{
    return (int32_t)(now - deadline) < 0;
}

/* LED 状态转发（实现已独立至 rgb_led.c，与 BLE/USB 解耦） */
static inline void mark_activity(void) { airkey_rgb_led_mark_activity(); }
static inline void mark_typing_led(uint32_t duration_ms) { airkey_rgb_led_mark_typing(duration_ms); }
static inline void mark_stop_led(uint32_t duration_ms) { airkey_rgb_led_mark_stop(duration_ms); }
static inline void mark_err_led(uint32_t duration_ms) { airkey_rgb_led_mark_err(duration_ms); }
#if ENABLE_BIDIRECTIONAL_HID
static inline void mark_clip_led(uint32_t duration_ms) { airkey_rgb_led_mark_clip(duration_ms); }
#endif

static bool led_hook_is_typing(void) { return s_typing_active; }
static bool led_hook_is_ble_connected(void) { return s_conn_handle != BLE_HS_CONN_HANDLE_NONE; }
static bool led_hook_is_usb_mounted(void) { return tud_mounted(); }

/* ---------- NVS 断电记忆（1.5s 防抖提交，避免高频拖动滑块反复阻塞 Flash 写缓存与磨损） ---------- */
#define NVS_SAVE_DEBOUNCE_MS 1500u
static volatile bool s_prefs_dirty = false;
static volatile TickType_t s_prefs_dirty_tick = 0;

static void nvs_mark_prefs_dirty(void)
{
    TickType_t now = xTaskGetTickCount();
    portENTER_CRITICAL(&s_state_spinlock);
    s_prefs_dirty = true;
    s_prefs_dirty_tick = now;
    portEXIT_CRITICAL(&s_state_spinlock);
}

static void nvs_load_prefs(void)
{
    nvs_handle_t h;
    if (nvs_open("carekey", NVS_READONLY, &h) != ESP_OK) {
        return;
    }
    uint8_t v = 0;
    if (nvs_get_u8(h, "umod", &v) == ESP_OK) {
        /* 兼容迁移：旧版 HEX(1) 统一平滑迁移至通用钩子翻译(4)，其余回落 GBK(2) */
        s_unicode_mode = (v == UNI_MODE_HOOK || v == 1u) ? UNI_MODE_HOOK : UNI_MODE_GBK;
    }
    if (nvs_get_u8(h, "speed", &v) == ESP_OK && v >= 1u && v <= 10u) {
        s_speed = v;
    }
    if (nvs_get_u8(h, "aalt", &v) == ESP_OK && v <= 1u) {
        s_ascii_alt_in_gbk = (v == 1u);
    }
    if (nvs_get_u8(h, "kroll", &v) == ESP_OK && v <= 1u) {
        s_key_rolling = (v == 1u);
    }
    nvs_close(h);
    ESP_LOGI(TAG, "NVS prefs loaded: umod=%u speed=%u aalt=%d kroll=%d",
             (unsigned)s_unicode_mode, (unsigned)s_speed,
             (int)s_ascii_alt_in_gbk, (int)s_key_rolling);
}

static void nvs_save_prefs(void)
{
    nvs_handle_t h;
    esp_err_t err = nvs_open("carekey", NVS_READWRITE, &h);
    if (err != ESP_OK) {
        ESP_LOGW(TAG, "nvs_open failed: %d", (int)err);
        return;
    }
    esp_err_t e1 = nvs_set_u8(h, "umod", s_unicode_mode);
    esp_err_t e2 = nvs_set_u8(h, "speed", s_speed);
    esp_err_t e3 = nvs_set_u8(h, "aalt", s_ascii_alt_in_gbk ? 1u : 0u);
    esp_err_t e4 = nvs_set_u8(h, "kroll", s_key_rolling ? 1u : 0u);
    esp_err_t e5 = nvs_commit(h);
    nvs_close(h);
    if (e1 != ESP_OK || e2 != ESP_OK || e3 != ESP_OK || e4 != ESP_OK || e5 != ESP_OK) {
        ESP_LOGW(TAG, "nvs_save_prefs partial err: %d/%d/%d/%d/%d",
                 (int)e1, (int)e2, (int)e3, (int)e4, (int)e5);
    }
}

/* ---------- PSRAM 环形缓冲（算法由 protocol_core.c 提供，此处封装 FreeRTOS 互斥锁） ---------- */
static airkey_rb_t s_rb_core = {0};
static uint8_t *s_rb = NULL;
static size_t s_rb_cap = 0;
static SemaphoreHandle_t s_rb_mtx = NULL;
static SemaphoreHandle_t s_rx_sem = NULL;
static volatile bool s_rx_at_line_start = true;
static SemaphoreHandle_t s_boot_btn_sem = NULL;

static size_t rb_push(const uint8_t *data, size_t len)
{
    if (!s_rb_mtx || len == 0) return 0;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    size_t written = airkey_rb_push_atomic(&s_rb_core, data, len);
    if (written == len && len > 0) {
        uint8_t last = data[len - 1u];
        s_rx_at_line_start = (last == '\n' || last == '\r');
    }
    xSemaphoreGive(s_rb_mtx);
    return written;
}

static size_t rb_pop_bulk(uint8_t *out, size_t max_len)
{
    if (!s_rb_mtx || !out || max_len == 0) return 0;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    size_t got = airkey_rb_pop_bulk(&s_rb_core, out, max_len);
    xSemaphoreGive(s_rb_mtx);
    return got;
}

static bool rb_is_at_line_start(void)
{
    if (!s_rb_mtx) return s_rx_at_line_start;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    bool v = s_rx_at_line_start;
    xSemaphoreGive(s_rb_mtx);
    return v;
}

static void rb_set_line_start(bool v)
{
    if (!s_rb_mtx) {
        s_rx_at_line_start = v;
        return;
    }
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    s_rx_at_line_start = v;
    xSemaphoreGive(s_rb_mtx);
}

/* ---------- 通知手机（含低 MTU=23 20B 载荷防截断适配） ---------- */
static uint16_t cur_notify_max_payload(void)
{
    uint16_t conn = s_conn_handle;
    if (conn == BLE_HS_CONN_HANDLE_NONE) return 20u;
    uint16_t mtu = ble_att_mtu(conn);
    return (mtu > 23u) ? (uint16_t)(mtu - 3u) : 20u;
}

static bool notify_status_once(const char *msg)
{
    uint16_t conn = s_conn_handle;
    if (conn == BLE_HS_CONN_HANDLE_NONE || s_status_val_handle == 0 || !msg) return false;
    struct os_mbuf *om = ble_hs_mbuf_from_flat(msg, strlen(msg));
    if (!om) return false;
    int rc = ble_gatts_notify_custom(conn, s_status_val_handle, om);
    if (rc != 0) {
        ESP_LOGD(TAG, "notify failed rc=%d msg=%s", rc, msg);
        return false;
    }
    return true;
}

static void notify_status(const char *msg)
{
    (void)notify_status_once(msg);
}

/* 任务上下文专用的节拍化通知（遇 NimBLE mbuf 瞬时紧张短重试，避免连发多条 STATUS 丢包） */
static void notify_status_paced(const char *msg)
{
    for (int attempt = 0; attempt < 3; attempt++) {
        if (s_conn_handle == BLE_HS_CONN_HANDLE_NONE) return;
        if (notify_status_once(msg)) break;
        vTaskDelay(pdMS_TO_TICKS(15));
    }
    vTaskDelay(pdMS_TO_TICKS(15));
}

static void notify_caps_paced(void)
{
    if (cur_notify_max_payload() < 22u) {
        notify_status_paced("STATUS:CAPS=TEXTN");
        notify_status_paced("STATUS:CAPS=HOOK");
    } else {
        notify_status_paced("STATUS:CAPS=TEXTN,HOOK");
    }
}

static void notify_numlock_unknown(void)
{
    if (cur_notify_max_payload() < 22u) {
        notify_status("STATUS:NUMLOCK=UNK");
    } else {
        notify_status("STATUS:NUMLOCK=UNKNOWN");
    }
}

static void notify_debug_chunked(const char *dbuf)
{
    if (!dbuf) return;
    size_t total = strlen(dbuf);
    uint16_t max_payload = cur_notify_max_payload();
    if (total <= max_payload) {
        notify_status(dbuf);
        return;
    }
    /* 低 MTU（如 ATT MTU=23 -> 20B 载荷）以 DBG+: 无损分片并在末尾发 DBG:END，供 Android 完整重组 */
    const char *body = (strncmp(dbuf, "DBG:", 4) == 0) ? (dbuf + 4) : dbuf;
    size_t body_cap = (max_payload > 5u) ? (size_t)(max_payload - 5u) : 15u;
    if (body_cap > 200u) body_cap = 200u;
    char chunk[212];
    size_t offset = 0u;
    while (1) {
        memcpy(chunk, "DBG+:", 5u);
        size_t take = airkey_debug_next_chunk(body, offset, body_cap, chunk + 5u, sizeof(chunk) - 5u);
        if (take == 0u) break;
        notify_status_paced(chunk);
        offset += take;
    }
    notify_status_paced("DBG:END");
}

static const char *host_os_label(uint8_t os)
{
    if (os == HOST_OS_MAC) return "MAC";
    if (os == HOST_OS_WIN) return "WIN";
    return "UNK";
}

static void reset_host_os_detection(void)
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

static void notify_usb_state(void)
{
    notify_status(tud_mounted() ? "STATUS:USB=1" : "STATUS:USB=0");
}

static void notify_host_os_state(void)
{
    if (!tud_mounted()) return;
    if (s_detected_host_os == HOST_OS_MAC) {
        notify_status("STATUS:OS=MAC");
    } else if (s_detected_host_os == HOST_OS_WIN) {
        notify_status("STATUS:OS=WIN");
    }
}

/* ---------- HID 发送与防卡键保护 ---------- */

/*
 * 线程安全地发送一份 HID 键盘报告：
 *   - 仅在检查就绪和提交报文时短暂持有 s_hid_mtx，等待期间释放锁以免阻塞急停；
 *   - 成功按下任意键/修饰键时刷新 s_key_down_since，避免看门狗误判正在执行的 Alt 组合键；
 *   - 配合 USB 1ms 轮询与 1000Hz 系统时钟，端点忙时以 1ms 步进等待，彻底消除 10ms 级白等；
 *   - max_wait_ms 传 0 表示单次即时尝试（适用于物理急停快速松键）。
 */
static inline void delay_after_synced_frame(uint32_t target_ms)
{
    if (!s_stop_requested && target_ms > 1u) {
        vTaskDelay(pdMS_TO_TICKS(target_ms - 1u));
    }
}

static bool hid_send_report_core(uint8_t modifier, const uint8_t *keycode, uint32_t max_wait_ms,
                                 bool wait_complete, bool ignore_stop)
{
    if (!s_hid_mtx) return false;
    bool is_release = (modifier == 0 && keycode == NULL);
    /* 急停或已检测到 HID 失败后的松键清场使用短超时，绝不阻塞急停 15 秒 */
    if (is_release && (s_stop_requested || s_hid_failed) && max_wait_ms > 250u) {
        max_wait_ms = 250u;
    }
    uint32_t waited = 0;

    while (1) {
        if (!is_release && !ignore_stop && s_stop_requested) {
            return false;
        }
        /* USB 明确未挂载且非挂起（如插在纯充电头或拔线）时快速失败，避免每字阻塞 15 秒 */
        if (!tud_mounted() && !tud_suspended()) {
            ESP_LOGW(TAG, "USB HID not mounted, failing fast");
            mark_err_led(1500);
            return false;
        }

        xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
        if (tud_hid_n_ready(0)) {
            if (wait_complete && s_hid_tx_done_sem) {
                xSemaphoreTake(s_hid_tx_done_sem, 0);
            }
            bool ok = tud_hid_keyboard_report(REPORT_ID_KEYBOARD, modifier, keycode);
            if (ok) {
                if (is_release) {
                    s_key_down = false;
                    s_key_down_since = 0;
                } else {
                    s_key_down = true;
                    s_key_down_since = xTaskGetTickCount();
                }
            }
            xSemaphoreGive(s_hid_mtx);
            if (ok && wait_complete && s_hid_tx_done_sem) {
                /* 等待主机在 1ms USB SOF 帧真正取走报告（通常 ≤1ms，遇挂起/异常最多 15ms 兜底） */
                xSemaphoreTake(s_hid_tx_done_sem, pdMS_TO_TICKS(15));
            }
            return ok;
        }
        bool suspended = tud_suspended();
        if (suspended) {
            tud_remote_wakeup();
        }
        xSemaphoreGive(s_hid_mtx);

        if (waited >= max_wait_ms) {
            break;
        }
        vTaskDelay(pdMS_TO_TICKS(1));
        waited += 1;
    }

    ESP_LOGW(TAG, "USB HID busy/suspended timeout (mount=%d susp=%d)",
             (int)tud_mounted(), (int)tud_suspended());
    mark_err_led(1500);
    return false;
}

static bool hid_send_report_ex(uint8_t modifier, const uint8_t *keycode, uint32_t max_wait_ms)
{
    return hid_send_report_core(modifier, keycode, max_wait_ms, false, false);
}

static bool hid_send_report(uint8_t modifier, const uint8_t *keycode)
{
    return hid_send_report_core(modifier, keycode, 15000u, true, false);
}

/* 翻译钩子模式被急停打断时，补发收尾 F20 避免 PC 端钩子在 1.5s 超时期内误吞用户物理按键 */
static void hid_press_force_close_f20(void)
{
    uint8_t keycode[6] = {0};
    keycode[0] = KEY_F20;
    if (hid_send_report_core(0, keycode, 80u, true, true)) {
        vTaskDelay(pdMS_TO_TICKS(2));
        (void)hid_send_report_core(0, NULL, 80u, true, true);
    }
}

/* 统一急停入口（可从 BLE 回调、物理 BOOT 键任务或 data_task 调用，原子清零旧指令且不抹除后续新指令） */
static void trigger_emergency_stop(const char *why)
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
        if (prev && !now) {          /* 下降沿：按下 BOOT 键 */
            trigger_emergency_stop("BOOT button");
            /* 尽最大努力立刻先发一次松键，随后由 data_task 彻底清场并通知手机 */
            hid_send_report_ex(0, NULL, 200u);
            vTaskDelay(pdMS_TO_TICKS(40)); /* 机械按键消抖 */
            now = (gpio_get_level(BOOT_BTN_GPIO) != 0);
        }
        prev = now;
    }
}

static void hid_press(uint8_t modifier, uint8_t usage)
{
    if (s_stop_requested) {
        if (s_key_down) hid_send_report_ex(0, NULL, 500u);
        return;
    }
    const speed_profile_t *prof = cur_speed_profile();
    uint8_t keycode[6] = {0};
    keycode[0] = usage;
    if (!hid_send_report(modifier, keycode)) {
        s_hid_failed = true;
        return;
    }
    mark_typing_led(220);
    delay_after_synced_frame(prof->key_down_ms);

    if (!hid_send_report(0, NULL)) {
        s_hid_failed = true;
    }
    s_prev_ascii_usage = 0;
    delay_after_synced_frame((uint32_t)prof->key_up_ms + (uint32_t)prof->char_gap_ms);
}

/* 英文/数字/符号快速通道：5 档及以上省去连续不同键额外 char_gap，同键连击保留防吞键缓冲 */
static void hid_press_ascii(uint8_t modifier, uint8_t usage)
{
    if (s_stop_requested) {
        if (s_key_down) hid_send_report_ex(0, NULL, 500u);
        return;
    }
    const speed_profile_t *prof = cur_speed_profile();
    if (s_prev_ascii_usage != 0 && s_prev_ascii_usage == usage) {
        vTaskDelay(pdMS_TO_TICKS(prof->key_up_ms >= 2u ? 2u : 1u));
        if (s_stop_requested) return;
    }
    uint8_t keycode[6] = {0};
    keycode[0] = usage;
    if (!hid_send_report(modifier, keycode)) {
        s_hid_failed = true;
        return;
    }
    mark_typing_led(220);
    delay_after_synced_frame(prof->key_down_ms);

    if (!hid_send_report(0, NULL)) {
        s_hid_failed = true;
    }
    s_prev_ascii_usage = usage;
    uint32_t up_total = (s_speed >= 5u)
        ? (uint32_t)prof->key_up_ms
        : ((uint32_t)prof->key_up_ms + (uint32_t)prof->char_gap_ms);
    delay_after_synced_frame(up_total);
}

#if ENABLE_BIDIRECTIONAL_HID
/* 瞬发粘贴专用的稳健硬件快捷键（4 步分序按下修饰键 + V，不受 10 档极速缩放影响，总耗时仅 ~39ms） */
static bool hid_press_paste(uint8_t mod)
{
    if (s_stop_requested) return false;
    uint8_t keycode[6] = {0};
    keycode[0] = KEY_V;
    if (!hid_send_report(mod, NULL)) return false;
    vTaskDelay(pdMS_TO_TICKS(8));
    if (!hid_send_report(mod, keycode)) {
        hid_send_report_ex(0, NULL, 300u);
        return false;
    }
    vTaskDelay(pdMS_TO_TICKS(18));
    if (!hid_send_report(mod, NULL)) {
        hid_send_report_ex(0, NULL, 300u);
        return false;
    }
    vTaskDelay(pdMS_TO_TICKS(8));
    if (!hid_send_report(0, NULL)) return false;
    vTaskDelay(pdMS_TO_TICKS(5));
    return true;
}
#endif

/*
 * USB 保活 + 防卡键看门狗 + 换机拔插检测 + PC 瞬发助手在线状态监控：
 *   1. 检测 USB 断开/重连，自动重置主机 NumLock LED 与 PC 助手租约；
 *   2. 仅当按键异常滞留超时才释放卡键，彻底杜绝打断正常的 Alt+小键盘 汉字序列；
 *   3. 仅在空闲无按键且未在打字时每 5 秒发一次空报文保活，防 Windows 挂起 USB HID。
 */
static void usb_keepalive_task(void *arg)
{
    (void)arg;
    bool prev_mounted = false;
    uint8_t prev_host_os = HOST_OS_UNKNOWN;
    uint32_t seen_umount_seq = s_usb_umount_seq;
#if ENABLE_BIDIRECTIONAL_HID
    bool prev_paste_online = false;
    uint8_t prev_paste_os = PC_HELPER_OS_UNKNOWN;
#endif
    TickType_t last_keepalive = xTaskGetTickCount();

    while (1) {
        if (s_initial_status_pending && s_conn_handle != BLE_HS_CONN_HANDLE_NONE) {
            s_initial_status_pending = false;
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
                /* USB 拔出/卸载时统一重置 LED、OS 检测、按键状态、PC 助手租约与延迟回执队列 */
                s_num_lock_known = false;
                s_num_lock_unknown_warned = false;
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
                /*
                 * 若发生 <200ms 瞬时 KVM 切换/总线复位，tud_umount_cb 已先行重置 LED/OS 与租约，
                 * 此处切勿再清空新主机刚下发的初始 LED 报告，仅刷新本任务镜像与清理残留锁态。
                 */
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
            if (!now_mounted || saw_umount) {
#if ENABLE_BIDIRECTIONAL_HID
                clip_clear_rx_on_usb_reset();
#endif
                if (s_hid_mtx) {
                    xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
                    s_key_down = false;
                    s_key_down_since = 0;
                    xSemaphoreGive(s_hid_mtx);
                }
            }
            prev_mounted = now_mounted;
            last_keepalive = xTaskGetTickCount();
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
                /*
                 * 1.8s 窗口到期后一律锁存 s_host_os_settle_logged = true，
                 * 既避免 24.85 天 tick 回绕后重新开启 early_init_led 窗口，也不盲目强切 Mac。
                 */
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
        pc_helper_snapshot(&now_paste_online, &now_paste_os);
        if (now_paste_online != prev_paste_online || now_paste_os != prev_paste_os) {
            prev_paste_online = now_paste_online;
            prev_paste_os = now_paste_os;
            ESP_LOGI(TAG, "PC paste helper state changed: online=%d os=%u",
                     (int)now_paste_online, (unsigned)now_paste_os);
            notify_paste_state();
        }
#endif

        /* 防抖落盘 NVS 偏好（待用户停止拖动滑块 1.5s 后写入，避免高频暂停 Flash Cache） */
        bool should_flush_prefs = false;
        portENTER_CRITICAL(&s_state_spinlock);
        if (s_prefs_dirty &&
            (int32_t)(xTaskGetTickCount() - s_prefs_dirty_tick) >= (int32_t)pdMS_TO_TICKS(NVS_SAVE_DEBOUNCE_MS)) {
            s_prefs_dirty = false;
            should_flush_prefs = true;
        }
        portEXIT_CRITICAL(&s_state_spinlock);
        if (should_flush_prefs) {
            nvs_save_prefs();
        }

        if (now_mounted && s_hid_mtx) {
            xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
            /* 必须在持有 s_hid_mtx 之后采样 now，杜绝双核下 s_key_down_since > now 引发无符号下溢误松 Alt */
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

/* ASCII -> (modifier, usage)，不支持的返回 false */
static bool ascii_to_hid(char ch, uint8_t *mod, uint8_t *usage)
{
    *mod = 0; *usage = 0;
    if (ch >= 'a' && ch <= 'z') { *usage = (uint8_t)(KEY_A + (ch - 'a')); return true; }
    if (ch >= 'A' && ch <= 'Z') { *mod = MOD_LSHIFT; *usage = (uint8_t)(KEY_A + (ch - 'A')); return true; }
    if (ch >= '1' && ch <= '9') { *usage = (uint8_t)(0x1E + (ch - '1')); return true; }
    if (ch == '0') { *usage = 0x27; return true; }
    switch (ch) {
        case '\n': case '\r': *usage = KEY_RETURN; return true;
        case '\t': *usage = KEY_TAB; return true;
        case ' ':  *usage = KEY_SPACE; return true;
        case '-': *usage = 0x2D; return true;
        case '_': *mod = MOD_LSHIFT; *usage = 0x2D; return true;
        case '=': *usage = 0x2E; return true;
        case '+': *mod = MOD_LSHIFT; *usage = 0x2E; return true;
        case '[': *usage = 0x2F; return true;
        case '{': *mod = MOD_LSHIFT; *usage = 0x2F; return true;
        case ']': *usage = 0x30; return true;
        case '}': *mod = MOD_LSHIFT; *usage = 0x30; return true;
        case '\\': *usage = 0x31; return true;
        case '|': *mod = MOD_LSHIFT; *usage = 0x31; return true;
        case ';': *usage = 0x33; return true;
        case ':': *mod = MOD_LSHIFT; *usage = 0x33; return true;
        case '\'': *usage = 0x34; return true;
        case '"': *mod = MOD_LSHIFT; *usage = 0x34; return true;
        case '`': *usage = 0x35; return true;
        case '~': *mod = MOD_LSHIFT; *usage = 0x35; return true;
        case ',': *usage = 0x36; return true;
        case '<': *mod = MOD_LSHIFT; *usage = 0x36; return true;
        case '.': *usage = 0x37; return true;
        case '>': *mod = MOD_LSHIFT; *usage = 0x37; return true;
        case '/': *usage = 0x38; return true;
        case '?': *mod = MOD_LSHIFT; *usage = 0x38; return true;
        case '!': *mod = MOD_LSHIFT; *usage = 0x1E; return true;
        case '@': *mod = MOD_LSHIFT; *usage = 0x1F; return true;
        case '#': *mod = MOD_LSHIFT; *usage = 0x20; return true;
        case '$': *mod = MOD_LSHIFT; *usage = 0x21; return true;
        case '%': *mod = MOD_LSHIFT; *usage = 0x22; return true;
        case '^': *mod = MOD_LSHIFT; *usage = 0x23; return true;
        case '&': *mod = MOD_LSHIFT; *usage = 0x24; return true;
        case '*': *mod = MOD_LSHIFT; *usage = 0x25; return true;
        case '(': *mod = MOD_LSHIFT; *usage = 0x26; return true;
        case ')': *mod = MOD_LSHIFT; *usage = 0x27; return true;
        default: return false;
    }
}

/* 特殊按键名 -> usage */
static uint8_t key_from_name(const char *name)
{
    if (!strcasecmp(name, "ENTER") || !strcasecmp(name, "RETURN")) return KEY_RETURN;
    if (!strcasecmp(name, "ESC") || !strcasecmp(name, "ESCAPE")) return KEY_ESC;
    if (!strcasecmp(name, "BACKSPACE")) return KEY_BACKSPACE;
    if (!strcasecmp(name, "TAB")) return KEY_TAB;
    if (!strcasecmp(name, "SPACE")) return KEY_SPACE;
    if (!strcasecmp(name, "CAPSLOCK")) return 0x39;
    if (!strcasecmp(name, "DELETE") || !strcasecmp(name, "DEL")) return 0x4C;
    if (!strcasecmp(name, "INSERT")) return 0x49;
    if (!strcasecmp(name, "HOME")) return 0x4A;
    if (!strcasecmp(name, "END")) return 0x4D;
    if (!strcasecmp(name, "PAGEUP")) return 0x4B;
    if (!strcasecmp(name, "PAGEDOWN")) return 0x4E;
    if (!strcasecmp(name, "UP")) return 0x52;
    if (!strcasecmp(name, "DOWN")) return 0x51;
    if (!strcasecmp(name, "LEFT")) return 0x50;
    if (!strcasecmp(name, "RIGHT")) return 0x4F;
    if (!strcasecmp(name, "PRINTSCREEN")) return 0x46;
    if (!strcasecmp(name, "NUMLOCK")) return 0x53;
    if (!strcasecmp(name, "SCROLLLOCK")) return 0x47;
    if (!strcasecmp(name, "PAUSE")) return 0x48;
    if (!strcasecmp(name, "MINUS")) return 0x2D;
    if (!strcasecmp(name, "EQUALS")) return 0x2E;
    if (!strcasecmp(name, "COMMA")) return 0x36;
    if (!strcasecmp(name, "PERIOD")) return 0x37;
    if (!strcasecmp(name, "SLASH")) return 0x38;
    if (!strcasecmp(name, "BACKSLASH")) return 0x31;
    if (!strcasecmp(name, "SEMICOLON")) return 0x33;
    if (!strcasecmp(name, "APOSTROPHE")) return 0x34;
    if (!strcasecmp(name, "GRAVE")) return 0x35;
    if (!strcasecmp(name, "LEFTBRACKET")) return 0x2F;
    if (!strcasecmp(name, "RIGHTBRACKET")) return 0x30;
    if ((name[0] == 'F' || name[0] == 'f') && name[1] >= '1' && name[1] <= '9') {
        uint32_t n = 0;
        if (airkey_parse_uint_strict(name + 1, 10, &n)) {
            if (n >= 1u && n <= 12u) return (uint8_t)(0x3A + (n - 1u));
            if (n >= 13u && n <= 24u) return (uint8_t)(0x68 + (n - 13u));
        }
    }
    if (!strncasecmp(name, "KP_", 3)) {
        const char *k = name + 3;
        if (k[0] >= '0' && k[0] <= '9' && k[1] == 0) {
            return (k[0] == '0') ? 0x62 : (uint8_t)(0x59 + (k[0] - '1'));
        }
        if (!strcasecmp(k, "DECIMAL")) return 0x63;
        if (!strcasecmp(k, "MULTIPLY")) return 0x55;
        if (!strcasecmp(k, "ADD")) return 0x57;
        if (!strcasecmp(k, "SUBTRACT")) return 0x56;
        if (!strcasecmp(k, "DIVIDE")) return 0x54;
        if (!strcasecmp(k, "ENTER")) return 0x58;
    }
    if (name[0] && name[1] == 0) {
        uint8_t mod = 0, usage = 0;
        if (ascii_to_hid(name[0], &mod, &usage)) return usage;
    }
    return 0;
}

static uint8_t modifiers_from_string(const char *name)
{
    if (!strcasecmp(name, "CTRL") || !strcasecmp(name, "CONTROL") || !strcasecmp(name, "LEFTCTRL")) return MOD_LCTRL;
    if (!strcasecmp(name, "RIGHTCTRL")) return MOD_RCTRL;
    if (!strcasecmp(name, "SHIFT") || !strcasecmp(name, "LEFTSHIFT")) return MOD_LSHIFT;
    if (!strcasecmp(name, "RIGHTSHIFT")) return MOD_RSHIFT;
    if (!strcasecmp(name, "ALT") || !strcasecmp(name, "LEFTALT")) return MOD_LALT;
    if (!strcasecmp(name, "RIGHTALT")) return MOD_RALT;
    if (!strcasecmp(name, "GUI") || !strcasecmp(name, "WIN") || !strcasecmp(name, "WINDOWS") ||
        !strcasecmp(name, "LEFTGUI") || !strcasecmp(name, "CMD") || !strcasecmp(name, "COMMAND") ||
        !strcasecmp(name, "SUPER")) return MOD_LGUI;
    if (!strcasecmp(name, "RIGHTGUI")) return MOD_RGUI;
    return 0;
}

static inline bool parse_uint_strict(const char *s, int base, uint32_t *out)
{
    return airkey_parse_uint_strict(s, base, out);
}

static inline uint32_t utf8_next(const uint8_t *s, size_t len, size_t *consumed)
{
    return airkey_utf8_next(s, len, consumed);
}


static uint8_t numpad_digit_key(char digit)
{
    if (digit == '0') return KEY_KP_0;
    if (digit >= '1' && digit <= '9') return (uint8_t)(0x59 + (digit - '1'));
    return 0;
}

/*
 * 按住 Alt 输入 1 位编码（支持标准按/抬与实验性不同位滚键）：
 *   - 标准模式（默认）：每键独立按/抬，最后一位抬起后跳过冗余 key_up_ms（交由 release_alt_after_combo 统一收尾）；
 *   - 滚键模式（s_key_rolling=true）：相邻不同键直接单帧切换，仅相邻同键插空抬起帧；最后一位先释放数字键再松 Alt。
 */
static bool alt_hold_key(uint8_t usage, uint8_t *prev_usage, bool is_last)
{
    if (s_stop_requested) return false;
    const speed_profile_t *prof = cur_speed_profile();
    bool same_as_prev = (prev_usage && *prev_usage == usage);

    if (s_key_rolling) {
        if (same_as_prev) {
            if (!hid_send_report(MOD_LALT, NULL)) {
                s_hid_failed = true;
                return false;
            }
            delay_after_synced_frame((uint32_t)prof->key_up_ms + 2u);
            if (s_stop_requested) return false;
        }
        uint8_t keycode[6] = {0};
        keycode[0] = usage;
        if (!hid_send_report(MOD_LALT, keycode)) {
            s_hid_failed = true;
            return false;
        }
        mark_typing_led(250);
        delay_after_synced_frame(prof->key_down_ms);
        if (prev_usage) {
            *prev_usage = usage;
        }
        if (is_last) {
            if (!hid_send_report(MOD_LALT, NULL)) {
                s_hid_failed = true;
                return false;
            }
        }
        return true;
    }

    if (same_as_prev) {
        /* 如 GBK 45755 的 "55" 或 Hex 4E00 的 "00"，加长抬起间隔防止浏览器/远程桌面合帧吞键 */
        vTaskDelay(pdMS_TO_TICKS((uint32_t)prof->key_up_ms + 2u));
        if (s_stop_requested) return false;
    }
    uint8_t keycode[6] = {0};
    keycode[0] = usage;
    if (!hid_send_report(MOD_LALT, keycode)) {
        s_hid_failed = true;
        return false;
    }
    mark_typing_led(250);
    delay_after_synced_frame(prof->key_down_ms);
    if (!hid_send_report(MOD_LALT, NULL)) {
        s_hid_failed = true;
        return false;
    }
    if (prev_usage) {
        *prev_usage = usage;
    }
    if (!is_last) {
        delay_after_synced_frame(prof->key_up_ms);
    }
    return true;
}

static void release_alt_after_combo(void)
{
    if (s_hid_failed) {
        (void)hid_send_report_ex(0, NULL, 250u);
        s_last_was_alt_combo = true;
        s_prev_ascii_usage = 0;
        return;
    }
    const speed_profile_t *prof = cur_speed_profile();
    delay_after_synced_frame(prof->alt_pre_rel_ms);
    if (!hid_send_report(0, NULL)) {
        s_hid_failed = true;
    }
    s_last_was_alt_combo = true;
    s_prev_ascii_usage = 0;
    if (!s_hid_failed) {
        delay_after_synced_frame(prof->alt_post_rel_ms);
    }
}

/* 汉字 Alt 组合刚结束紧跟普通 ASCII/Enter 时，补足清空缓冲防浏览器把下一键误判为 Alt+键 / Alt+Enter */
static void wait_after_alt_before_plain(void)
{
    if (!s_last_was_alt_combo) return;
    s_last_was_alt_combo = false;
    if (s_stop_requested) return;
    const speed_profile_t *prof = cur_speed_profile();
    uint32_t pad = (prof->alt_post_rel_ms < 14u) ? (14u - prof->alt_post_rel_ms) : 2u;
    vTaskDelay(pdMS_TO_TICKS(pad));
}

static bool wait_for_num_lock_state(bool expected, uint32_t timeout_ms)
{
    uint32_t waited = 0;
    while (waited < timeout_ms) {
        if (s_stop_requested) return false;
        if (s_num_lock_known && s_num_lock_on == expected) return true;
        vTaskDelay(pdMS_TO_TICKS(20));
        waited += 20;
    }
    return s_num_lock_known && s_num_lock_on == expected;
}

/*
 * GBK / Win-Hex Alt 码要求 NumLock 开启：
 *   - 仅当主机明确回报过 LED 且 NumLock=OFF 时才自动发送一次 KEY_NUMLOCK；
 *   - 若主机从未上报 LED（!s_num_lock_known），绝不盲按 NumLock，防止把原本开着的 NumLock 按关
 *     导致小键盘数字变方向键/Home 引发 Edge 前进/后退/跳主页暴走。
 */
static void ensure_num_lock_on(void)
{
    if (s_stop_requested || s_hid_failed) return;
    if (s_num_lock_known && s_num_lock_on) return;
    if (!s_num_lock_known) {
        if (!s_num_lock_unknown_warned) {
            s_num_lock_unknown_warned = true;
            ESP_LOGW(TAG, "Host has not reported NumLock LED state; skipping blind toggle");
            notify_numlock_unknown();
        }
        return;
    }
    ESP_LOGI(TAG, "Host reported NumLock OFF, toggling ON");
    hid_press(0, KEY_NUMLOCK);
    if (s_stop_requested || s_hid_failed) return;
    if (wait_for_num_lock_state(true, 800)) {
        ESP_LOGI(TAG, "NumLock confirmed ON");
    } else {
        ESP_LOGW(TAG, "NumLock state did not confirm ON after single toggle");
    }
}

/* Alt + 小键盘十进制。GBK 使用不带前导 0 的机内码，Unicode 十进制使用前导 0。 */
static void type_alt_numpad_decimal(uint32_t value, bool leading_zero)
{
    if (s_stop_requested || s_hid_failed) return;
    char digits[16];
    if (leading_zero) {
        snprintf(digits, sizeof(digits), "0%u", (unsigned)value);
    } else {
        snprintf(digits, sizeof(digits), "%u", (unsigned)value);
    }
    if (digits[0] == '\0') return;
    ensure_num_lock_on();
    if (s_stop_requested || s_hid_failed) return;
    if (!hid_send_report(MOD_LALT, NULL)) {
        s_hid_failed = true;
        return;
    }
    mark_typing_led(300);
    delay_after_synced_frame(cur_speed_profile()->key_up_ms);
    uint8_t prev_usage = 0;
    for (const char *p = digits; *p; p++) {
        if (s_stop_requested) break;
        uint8_t key = numpad_digit_key(*p);
        if (!key || !alt_hold_key(key, &prev_usage, p[1] == '\0')) break;
    }
    release_alt_after_combo();
}

static inline uint16_t crc16_ccitt(const uint8_t *data, size_t len)
{
    return airkey_crc16_ccitt(data, len);
}

/* ---------- 跨平台纯键盘钩子协议（F19 + Base32(UTF-8 + CRC16-BE) + F20） ---------- */
#define HOOK_CHUNK_MAX_UTF8 48u

static void send_hook_utf8_chunk(const uint8_t *utf8, size_t len)
{
    if (!utf8 || len == 0 || len > HOOK_CHUNK_MAX_UTF8 || s_stop_requested) return;
    uint8_t raw[HOOK_CHUNK_MAX_UTF8 + 2u];
    memcpy(raw, utf8, len);
    uint16_t crc = crc16_ccitt(utf8, len);
    raw[len] = (uint8_t)((crc >> 8) & 0xFFu);
    raw[len + 1u] = (uint8_t)(crc & 0xFFu);

    uint8_t syms[96];
    size_t sym_count = airkey_hook_base32_encode_syms(raw, len + 2u, syms, sizeof(syms));
    if (sym_count == 0u) return;

    wait_after_alt_before_plain();
    if (s_stop_requested || s_hid_failed) return;
    s_prev_ascii_usage = 0;
    hid_press_ascii(0, KEY_F19);
    if (s_hid_failed) return;
    if (s_stop_requested) {
        hid_press_force_close_f20();
        return;
    }

    for (size_t i = 0; i < sym_count && !s_stop_requested && !s_hid_failed; i++) {
        uint8_t usage = airkey_hook_b32_to_usage(syms[i]);
        if (usage != 0u) {
            hid_press_ascii(0, usage);
        }
    }
    if (s_hid_failed) return;
    if (s_stop_requested) {
        /* 急停发生在 F19 与 F20 之间时，强行补发收尾 F20，避免 PC 端钩子在 1.5s 超时期吞掉用户按键 */
        hid_press_force_close_f20();
        s_prev_ascii_usage = 0;
        return;
    }

    hid_press_ascii(0, KEY_F20);
    s_prev_ascii_usage = 0;
    if (!s_stop_requested) {
        vTaskDelay(pdMS_TO_TICKS(6));
    }
}

static inline size_t encode_utf8_cp(uint32_t cp, uint8_t out[4])
{
    return airkey_encode_utf8_cp(cp, out);
}

static inline uint32_t gbk_clinical_fallback_cp(uint32_t cp)
{
    return airkey_gbk_clinical_fallback_cp(cp);
}

static void type_codepoint(uint32_t cp)
{
    if (cp == 0 || s_stop_requested) return;
    if (s_unicode_mode == UNI_MODE_HOOK) {
        uint8_t u8[4];
        size_t u8_len = encode_utf8_cp(cp, u8);
        if (u8_len > 0) {
            send_hook_utf8_chunk(u8, u8_len);
        }
        return;
    }
    if (s_unicode_mode == UNI_MODE_GBK && cp >= 0x80 && gbk_from_unicode(cp) == 0xFFFFu) {
        uint32_t fb = gbk_clinical_fallback_cp(cp);
        if (fb != 0) {
            cp = fb;
        }
    }
    if (cp < 0x80) {
        if (s_unicode_mode == UNI_MODE_GBK && s_ascii_alt_in_gbk &&
            cp >= 0x21 && cp <= 0x7E) {
            /* 可选防中文输入法劫持：用 Alt + 小键盘十进制输出可见 ASCII（空格直接走 KEY_SPACE） */
            type_alt_numpad_decimal(cp, false);
            return;
        }
        uint8_t mod = 0, usage = 0;
        if (ascii_to_hid((char)cp, &mod, &usage)) {
            wait_after_alt_before_plain();
            /* 主机 CapsLock 开启时，自动反转英文字母的 Shift，保持大小写准确且不篡改主机大写灯 */
            bool is_alpha = ((cp >= 'a' && cp <= 'z') || (cp >= 'A' && cp <= 'Z'));
            if (is_alpha && s_caps_lock_known && s_caps_lock_on) {
                mod ^= MOD_LSHIFT;
            }
            hid_press_ascii(mod, usage);
        }
        return;
    }
    if (s_unicode_mode == UNI_MODE_GBK) {
        uint16_t gbk = gbk_from_unicode(cp);
        if (gbk == 0xFFFFu) {
            type_alt_numpad_decimal(cp, true);
        } else {
            type_alt_numpad_decimal(gbk, false);
        }
    } else {
        notify_status("ERR:UNI_MODE_NOT_READY");
    }
}

static void handle_text(const char *payload)
{
    const uint8_t *p = (const uint8_t *)payload;
    size_t remain = strlen(payload);
    if (s_unicode_mode == UNI_MODE_HOOK) {
        uint8_t chunk[HOOK_CHUNK_MAX_UTF8];
        size_t chunk_len = 0;
        while (remain > 0 && !s_stop_requested && !s_hid_failed) {
            size_t used = 0;
            uint32_t cp = utf8_next(p, remain, &used);
            if (cp != 0 && used > 0 && used <= HOOK_CHUNK_MAX_UTF8) {
                if (chunk_len + used > HOOK_CHUNK_MAX_UTF8) {
                    send_hook_utf8_chunk(chunk, chunk_len);
                    chunk_len = 0;
                    if (s_stop_requested || s_hid_failed) break;
                }
                memcpy(chunk + chunk_len, p, used);
                chunk_len += used;
            }
            p += used;
            remain -= used;
        }
        if (chunk_len > 0 && !s_stop_requested && !s_hid_failed) {
            send_hook_utf8_chunk(chunk, chunk_len);
        }
        s_prev_ascii_usage = 0;
        return;
    }
    while (remain > 0 && !s_stop_requested && !s_hid_failed) {
        size_t used = 0;
        uint32_t cp = utf8_next(p, remain, &used);
        type_codepoint(cp);
        p += used;
        remain -= used;
    }
    s_prev_ascii_usage = 0;
}

/* 转义多行文本命令（TEXTN:）：支持 \\n(回车)、\\t(Tab)、\\\\(反斜杠)，消除多行逐次 BLE 往返停顿 */
static void handle_text_escaped(const char *payload)
{
    const uint8_t *p = (const uint8_t *)payload;
    size_t remain = strlen(payload);
    if (s_unicode_mode == UNI_MODE_HOOK) {
        uint8_t chunk[HOOK_CHUNK_MAX_UTF8];
        size_t chunk_len = 0;
        while (remain > 0 && !s_stop_requested && !s_hid_failed) {
            if (p[0] == '\\' && remain >= 2) {
                char esc = (char)p[1];
                uint8_t decoded = 0;
                if (esc == 'n') decoded = '\n';
                else if (esc == 't') decoded = '\t';
                else if (esc == '\\') decoded = '\\';
                if (decoded != 0) {
                    if (chunk_len + 1u > HOOK_CHUNK_MAX_UTF8) {
                        send_hook_utf8_chunk(chunk, chunk_len);
                        chunk_len = 0;
                        if (s_stop_requested || s_hid_failed) break;
                    }
                    chunk[chunk_len++] = decoded;
                    p += 2;
                    remain -= 2;
                    continue;
                }
            }
            size_t used = 0;
            uint32_t cp = utf8_next(p, remain, &used);
            if (cp != 0 && used > 0 && used <= HOOK_CHUNK_MAX_UTF8) {
                if (chunk_len + used > HOOK_CHUNK_MAX_UTF8) {
                    send_hook_utf8_chunk(chunk, chunk_len);
                    chunk_len = 0;
                    if (s_stop_requested || s_hid_failed) break;
                }
                memcpy(chunk + chunk_len, p, used);
                chunk_len += used;
            }
            p += used;
            remain -= used;
        }
        if (chunk_len > 0 && !s_stop_requested && !s_hid_failed) {
            send_hook_utf8_chunk(chunk, chunk_len);
        }
        s_prev_ascii_usage = 0;
        return;
    }
    while (remain > 0 && !s_stop_requested && !s_hid_failed) {
        if (p[0] == '\\' && remain >= 2) {
            char esc = (char)p[1];
            if (esc == 'n') {
                wait_after_alt_before_plain();
                s_prev_ascii_usage = 0;
                hid_press(0, KEY_RETURN);
                p += 2;
                remain -= 2;
                continue;
            } else if (esc == 't') {
                wait_after_alt_before_plain();
                s_prev_ascii_usage = 0;
                hid_press(0, KEY_TAB);
                p += 2;
                remain -= 2;
                continue;
            } else if (esc == '\\') {
                type_codepoint('\\');
                p += 2;
                remain -= 2;
                continue;
            }
        }
        size_t used = 0;
        uint32_t cp = utf8_next(p, remain, &used);
        type_codepoint(cp);
        p += used;
        remain -= used;
    }
    s_prev_ascii_usage = 0;
}

static inline void trim_trailing_spaces(char *s)
{
    airkey_trim_trailing_spaces(s);
}

static void handle_command(char *line)
{
    /* 仅去掉行尾 \r，严禁裁剪 TEXT 载荷里的空格（修复 Lite 逐字发送空格丢失 Bug） */
    size_t n = strlen(line);
    while (n > 0 && line[n - 1] == '\r') line[--n] = 0;

    char *colon = strchr(line, ':');
    char *cmd = line;
    char *arg = "";
    if (colon) {
        *colon = 0;
        arg = colon + 1;
    }
    trim_trailing_spaces(cmd);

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
        trim_trailing_spaces(arg);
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
        trim_trailing_spaces(arg);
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
                /* 仅保留非字母符号所需 Shift（如 CTRL+!），避免 CTRL+C 大写字母误附加 Shift */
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
        trim_trailing_spaces(arg);
        const char *uarg = arg;
        while (*uarg == ' ' || *uarg == '\t') uarg++;
        int ubase = 10;
        if (uarg[0] == '0' && (uarg[1] == 'x' || uarg[1] == 'X')) {
            uarg += 2;
            ubase = 16;
        }
        uint32_t cp = 0;
        if (!parse_uint_strict(uarg, ubase, &cp) || cp == 0 || cp > 0x10FFFFu ||
            (cp >= 0xD800u && cp <= 0xDFFFu)) {
            notify_status("ERR:INVALID_CODEPOINT");
            return;
        }
        s_hid_failed = false;
        s_typing_active = true;
        type_codepoint(cp);
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "UMOD")) {
        trim_trailing_spaces(arg);
        uint32_t mode = 0;
        if (!parse_uint_strict(arg, 10, &mode) ||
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
        trim_trailing_spaces(arg);
        uint32_t level = 0;
        if (!parse_uint_strict(arg, 10, &level) || level < 1u || level > 10u) {
            notify_status("ERR:INVALID_SPEED");
            return;
        }
        if (s_speed != (uint8_t)level) {
            s_speed = (uint8_t)level;
            nvs_mark_prefs_dirty();
        }
        notify_status("OK");
    } else if (!strcasecmp(cmd, "ASCII_ALT")) {
        trim_trailing_spaces(arg);
        uint32_t enabled = 0;
        if (!parse_uint_strict(arg, 10, &enabled) || enabled > 1u) {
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
        /* 兼容旧版 App 的静默空操作（十六进制模式已由 UMOD:4 跨平台翻译钩子取代） */
        notify_status("OK");
    } else if (!strcasecmp(cmd, "KEY_ROLL")) {
        trim_trailing_spaces(arg);
        uint32_t enabled = 0;
        if (!parse_uint_strict(arg, 10, &enabled) || enabled > 1u) {
            notify_status("ERR:INVALID_ARG");
            return;
        }
        bool next_val = (enabled == 1u);
        if (s_key_rolling != next_val) {
            s_key_rolling = next_val;
            nvs_mark_prefs_dirty();
        }
        notify_status("OK");
    } else if (!strcasecmp(cmd, "PASTE_BEGIN")) {
#if ENABLE_BIDIRECTIONAL_HID
        trim_trailing_spaces(arg);
        handle_paste_begin(arg);
#endif
    } else if (!strcasecmp(cmd, "PASTE_B64")) {
#if ENABLE_BIDIRECTIONAL_HID
        trim_trailing_spaces(arg);
        handle_paste_b64(arg);
#endif
    } else if (!strcasecmp(cmd, "PASTE_END")) {
#if ENABLE_BIDIRECTIONAL_HID
        handle_paste_end();
#else
        notify_status("ERR:PASTE_UNSUPPORTED");
#endif
    } else if (!strcasecmp(cmd, "DEBUG")) {
        char dbuf[260];
        const char *os_str = host_os_label(s_detected_host_os);
#if ENABLE_BIDIRECTIONAL_HID
        bool p_on = false;
        uint8_t p_os = PC_HELPER_OS_UNKNOWN;
        pc_helper_snapshot(&p_on, &p_os);
        snprintf(dbuf, sizeof(dbuf),
                 "DBG:mount=%d susp=%d ready=%d hidrdy=%d umod=%u spd=%u nl=%d/%d cl=%d/%d aalt=%d kroll=%d bidir=1 csub=%d/%d phelp=%d/%u os=%s hz=%u caps=TEXTN,HOOK sn=%s",
                 (int)tud_mounted(), (int)tud_suspended(), (int)tud_ready(),
                 (int)tud_hid_n_ready(0), (unsigned)s_unicode_mode, (unsigned)s_speed,
                 (int)s_num_lock_known, (int)s_num_lock_on,
                 (int)s_caps_lock_known, (int)s_caps_lock_on,
                 (int)s_ascii_alt_in_gbk, (int)s_key_rolling,
                 (int)s_clip_notify_en, (int)s_clip_indicate_en,
                 (int)p_on, (unsigned)(p_on ? p_os : 0u),
                 os_str, (unsigned)configTICK_RATE_HZ, s_serial_str);
#else
        snprintf(dbuf, sizeof(dbuf),
                 "DBG:mount=%d susp=%d ready=%d hidrdy=%d umod=%u spd=%u nl=%d/%d cl=%d/%d aalt=%d kroll=%d bidir=0 os=%s hz=%u caps=TEXTN,HOOK sn=%s",
                 (int)tud_mounted(), (int)tud_suspended(), (int)tud_ready(),
                 (int)tud_hid_n_ready(0), (unsigned)s_unicode_mode, (unsigned)s_speed,
                 (int)s_num_lock_known, (int)s_num_lock_on,
                 (int)s_caps_lock_known, (int)s_caps_lock_on,
                 (int)s_ascii_alt_in_gbk, (int)s_key_rolling,
                 os_str, (unsigned)configTICK_RATE_HZ, s_serial_str);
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
            /*
             * 急停与 BLE 断连的原子清旧缓冲均已在 s_rb_mtx 内完成，
             * 此处仅消费序号并清空本地半行与局部批量缓存，绝不再做二次 rb_clear()，
             * 避免吞掉急停/重连后 App 立即下发的配置恢复指令。
             */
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
            s_prev_ascii_usage = 0;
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
            s_prev_ascii_usage = 0;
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

/* ---------- BLE GATT ---------- */
/* NimBLE host 任务单线程回调，使用 static 静态缓冲避免占用 4KB host 栈 */
static uint8_t s_gatt_rx_tmp[520];

static int gatt_cmd_access(uint16_t conn_handle, uint16_t attr_handle,
                           struct ble_gatt_access_ctxt *ctxt, void *arg)
{
    (void)attr_handle;
    (void)arg;
    if (ctxt->op != BLE_GATT_ACCESS_OP_WRITE_CHR) return BLE_ATT_ERR_UNLIKELY;
    uint16_t len = OS_MBUF_PKTLEN(ctxt->om);
    if (len == 0) return 0;
    if (len > sizeof(s_gatt_rx_tmp)) {
        ESP_LOGW(TAG, "GATT write too large (%u > %u), rejecting",
                 (unsigned)len, (unsigned)sizeof(s_gatt_rx_tmp));
        return BLE_ATT_ERR_INVALID_ATTR_VALUE_LEN;
    }
    uint16_t copied = 0;
    int rc = ble_hs_mbuf_to_flat(ctxt->om, s_gatt_rx_tmp, len, &copied);
    if (rc != 0 || copied != len) return BLE_ATT_ERR_UNLIKELY;
    s_conn_handle = conn_handle;
    mark_activity();
    bool at_line_start = rb_is_at_line_start();
    if (airkey_is_ble_stop_packet(s_gatt_rx_tmp, copied, at_line_start)) {
        trigger_emergency_stop("BLE STOP");
        return 0;
    }
    size_t written = rb_push(s_gatt_rx_tmp, copied);
    if (written > 0 && s_rx_sem) xSemaphoreGive(s_rx_sem);
    if (written < copied) notify_status("ERR:OVERFLOW");
    return 0;
}

static int gatt_status_access(uint16_t conn_handle, uint16_t attr_handle,
                              struct ble_gatt_access_ctxt *ctxt, void *arg)
{
    static const char ready[] = "STATUS:READY";
    if (ctxt->op == BLE_GATT_ACCESS_OP_READ_CHR) {
        int rc = os_mbuf_append(ctxt->om, ready, sizeof(ready) - 1);
        return rc == 0 ? 0 : BLE_ATT_ERR_INSUFFICIENT_RES;
    }
    return BLE_ATT_ERR_UNLIKELY;
}

#if ENABLE_BIDIRECTIONAL_HID
/* ---------- 双向剪贴板回传：PC (Vendor Raw HID 64B) -> BLE (0x1237) -> Android ---------- */
typedef enum {
    CLIP_STATE_IDLE = 0,
    CLIP_STATE_RECEIVING = 1,
    CLIP_STATE_SENDING_BLE = 2,
} clip_state_t;

static uint8_t *s_clip_buf = NULL;
static uint8_t *s_paste_buf = NULL;
static SemaphoreHandle_t s_clip_mtx = NULL;
static SemaphoreHandle_t s_raw_hid_mtx = NULL;
static SemaphoreHandle_t s_raw_hid_tx_done_sem = NULL;
static QueueHandle_t s_raw_rsp_queue = NULL;
static SemaphoreHandle_t s_clip_tx_sem = NULL;
static SemaphoreHandle_t s_ind_sem = NULL;
static SemaphoreHandle_t s_paste_ack_sem = NULL;
static volatile int s_ind_status = 0;
static volatile bool s_ind_in_flight = false;

/* 手机 -> 板子 -> PC 瞬发粘贴状态（单消费者 data_task 写入，USB 回调回报 PASTE_ACK） */
static bool s_paste_receiving = false;
static uint16_t s_paste_expected_len = 0;
static uint16_t s_paste_expected_crc = 0;
static uint8_t s_paste_flags = 0;
static uint16_t s_paste_len = 0;
static uint8_t s_paste_err = 0;
static uint8_t s_paste_msg_seq = 0;
static volatile uint8_t s_paste_active_msg_id = 0;
static volatile uint8_t s_paste_ack_status = 0xFFu;

static clip_state_t s_clip_state = CLIP_STATE_IDLE;
static uint8_t s_clip_msg_id = 0;
static uint8_t s_clip_bad_state_msg_id = 0xFFu;
static uint16_t s_clip_total_len = 0;
static uint16_t s_clip_received_len = 0;
static uint16_t s_clip_expected_seq = 0;
static uint16_t s_clip_expected_crc = 0;
static TickType_t s_clip_last_rx_tick = 0;

static void pc_helper_snapshot(bool *online, uint8_t *os)
{
    bool mounted = tud_mounted();
    TickType_t now = xTaskGetTickCount();
    bool active = false;
    uint8_t cur_os = PC_HELPER_OS_UNKNOWN;
    portENTER_CRITICAL(&s_state_spinlock);
    if (s_pc_helper_has_lease) {
        if (mounted && tick_before(now, s_pc_helper_expire_tick)) {
            active = true;
            cur_os = s_pc_helper_os;
        } else if (!tick_before(now, s_pc_helper_expire_tick)) {
            /* 到期立即清除租约标志，彻底杜绝 24.85 天 tick 回绕后旧租约死灰复燃 */
            s_pc_helper_has_lease = false;
            s_pc_helper_os = PC_HELPER_OS_UNKNOWN;
            s_pc_helper_expire_tick = 0;
        }
    }
    portEXIT_CRITICAL(&s_state_spinlock);
    if (online) *online = active;
    if (os) *os = cur_os;
}

static void pc_helper_clear_lease(void)
{
    portENTER_CRITICAL(&s_state_spinlock);
    s_pc_helper_has_lease = false;
    s_pc_helper_os = PC_HELPER_OS_UNKNOWN;
    s_pc_helper_expire_tick = 0;
    portEXIT_CRITICAL(&s_state_spinlock);
}

static void raw_rsp_queue_reset(void)
{
    if (s_raw_rsp_queue) {
        xQueueReset(s_raw_rsp_queue);
    }
}

static void paste_wakeup_ack_on_stop(void)
{
    if (s_paste_ack_sem) {
        xSemaphoreGive(s_paste_ack_sem);
    }
}

static void clip_clear_rx_on_usb_reset(void)
{
    if (!s_clip_mtx) return;
    xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
    if (s_clip_state == CLIP_STATE_RECEIVING) {
        if (s_clip_buf && s_clip_received_len > 0) {
            memset(s_clip_buf, 0, s_clip_received_len);
        }
        s_clip_state = CLIP_STATE_IDLE;
        s_clip_received_len = 0;
    }
    xSemaphoreGive(s_clip_mtx);
}

static void clip_check_rx_timeout(void)
{
    if (!s_clip_mtx) return;
    if (xSemaphoreTake(s_clip_mtx, 0) != pdTRUE) return;
    if (s_clip_state == CLIP_STATE_RECEIVING &&
        (int32_t)(xTaskGetTickCount() - s_clip_last_rx_tick) >= (int32_t)pdMS_TO_TICKS(CLIP_RX_TIMEOUT_MS)) {
        if (s_clip_buf && s_clip_received_len > 0) {
            memset(s_clip_buf, 0, s_clip_received_len);
        }
        ESP_LOGW(TAG, "Clipboard RX timed out (%uB partial zeroed)", (unsigned)s_clip_received_len);
        s_clip_state = CLIP_STATE_IDLE;
        s_clip_received_len = 0;
    }
    xSemaphoreGive(s_clip_mtx);
}

static bool pc_helper_is_online(void)
{
    bool online = false;
    pc_helper_snapshot(&online, NULL);
    return online;
}

static const char *paste_state_msg(void)
{
    bool online = false;
    uint8_t os = PC_HELPER_OS_UNKNOWN;
    pc_helper_snapshot(&online, &os);
    if (online) {
        if (os == PC_HELPER_OS_MAC) return "STATUS:PASTE=1,OS=MAC";
        if (os == PC_HELPER_OS_WIN) return "STATUS:PASTE=1,OS=WIN";
        return "STATUS:PASTE=1";
    }
    return "STATUS:PASTE=0";
}

static void notify_paste_state(void)
{
    bool online = false;
    uint8_t os = PC_HELPER_OS_UNKNOWN;
    pc_helper_snapshot(&online, &os);
    if (online && os != PC_HELPER_OS_UNKNOWN && cur_notify_max_payload() < 21u) {
        notify_status("STATUS:PASTE=1");
        notify_status(os == PC_HELPER_OS_MAC ? "STATUS:OS=MAC" : "STATUS:OS=WIN");
        return;
    }
    notify_status(paste_state_msg());
}

static void notify_paste_state_paced(void)
{
    bool online = false;
    uint8_t os = PC_HELPER_OS_UNKNOWN;
    pc_helper_snapshot(&online, &os);
    if (online && os != PC_HELPER_OS_UNKNOWN && cur_notify_max_payload() < 21u) {
        notify_status_paced("STATUS:PASTE=1");
        notify_status_paced(os == PC_HELPER_OS_MAC ? "STATUS:OS=MAC" : "STATUS:OS=WIN");
        return;
    }
    notify_status_paced(paste_state_msg());
}

static uint8_t clip_status_flags(void)
{
    uint8_t flags = 0;
    if (s_conn_handle != BLE_HS_CONN_HANDLE_NONE) flags |= 0x01u;
    if (s_clip_notify_en || s_clip_indicate_en)   flags |= 0x02u;
    if (s_typing_active)                          flags |= 0x04u;
    if (pc_helper_is_online())                    flags |= 0x08u;
    return flags;
}

static bool clip_usb_send_raw(const uint8_t rsp[CLIP_USB_FRAME_SIZE], uint32_t wait_ms, bool wait_complete)
{
    if (!s_raw_hid_mtx) return false;
    uint32_t waited = 0;
    while (1) {
        xSemaphoreTake(s_raw_hid_mtx, portMAX_DELAY);
        if (tud_mounted() && tud_hid_n_ready(1)) {
            if (wait_complete && s_raw_hid_tx_done_sem) {
                xSemaphoreTake(s_raw_hid_tx_done_sem, 0);
            }
            bool ok = tud_hid_n_report(1, 0, rsp, CLIP_USB_FRAME_SIZE);
            xSemaphoreGive(s_raw_hid_mtx);
            if (ok && wait_complete && s_raw_hid_tx_done_sem) {
                xSemaphoreTake(s_raw_hid_tx_done_sem, pdMS_TO_TICKS(15));
            }
            return ok;
        }
        xSemaphoreGive(s_raw_hid_mtx);
        if (waited >= wait_ms) break;
        vTaskDelay(pdMS_TO_TICKS(1));
        waited += 1;
    }
    return false;
}

static void clip_usb_send_rsp(uint8_t status, uint8_t msg_id, uint16_t detail,
                              const char *text, uint32_t wait_ms)
{
    uint8_t rsp[CLIP_USB_FRAME_SIZE];
    memset(rsp, 0, sizeof(rsp));
    rsp[0] = CLIP_USB_MAGIC_RSP;
    rsp[1] = status;
    rsp[2] = msg_id;
    rsp[3] = clip_status_flags();
    rsp[4] = (uint8_t)(detail & 0xFFu);
    rsp[5] = (uint8_t)((detail >> 8) & 0xFFu);
    if (text && text[0]) {
        strncpy((char *)&rsp[6], text, CLIP_USB_FRAME_SIZE - 7u);
        rsp[CLIP_USB_FRAME_SIZE - 1u] = '\0';
    }

    /* wait_ms == 0 在 tusb_tsk 回调内调用，严禁同步阻塞等待 s_raw_hid_tx_done_sem */
    if (clip_usb_send_raw(rsp, wait_ms, wait_ms > 0u)) {
        return;
    }

    /* 若在 TinyUSB 回调上下文里 IN 端点恰好忙，入队由独立轻量 raw_rsp_task 异步补发，彻底解耦 BLE 发送 */
    if (wait_ms == 0 && s_raw_rsp_queue) {
        if (xQueueSend(s_raw_rsp_queue, rsp, 0) != pdTRUE) {
            uint8_t dropped[CLIP_USB_FRAME_SIZE];
            (void)xQueueReceive(s_raw_rsp_queue, dropped, 0);
            (void)xQueueSend(s_raw_rsp_queue, rsp, 0);
        }
    }
}

static void raw_rsp_task(void *arg)
{
    (void)arg;
    uint8_t rsp_copy[CLIP_USB_FRAME_SIZE];
    while (1) {
        if (xQueueReceive(s_raw_rsp_queue, rsp_copy, portMAX_DELAY) == pdTRUE) {
            if (!clip_usb_send_raw(rsp_copy, 500, true)) {
                ESP_LOGW(TAG, "Deferred Raw HID RSP send failed (cmd/status=0x%02X)", (unsigned)rsp_copy[1]);
            }
        }
    }
}

static void clip_handle_usb_frame(const uint8_t *raw, uint16_t len)
{
    if (!raw || !s_clip_buf || !s_clip_mtx) return;
    /* 兼容某些主机在无 Report ID 报告前附带 1 字节 0x00 前缀 */
    if (len == (CLIP_USB_FRAME_SIZE + 1u) && raw[0] == 0x00u) {
        raw++;
        len = CLIP_USB_FRAME_SIZE;
    }
    if (len < CLIP_USB_HEADER_SIZE || raw[0] != CLIP_USB_MAGIC_REQ) {
        return;
    }
    mark_activity();

    uint8_t cmd = raw[1];
    uint8_t msg_id = raw[2];
    uint8_t plen = raw[3];
    uint16_t arg16 = (uint16_t)raw[4] | ((uint16_t)raw[5] << 8);

    if (cmd == CLIP_USB_CMD_PING) {
        uint16_t conn = s_conn_handle;
        uint16_t mtu = (conn != BLE_HS_CONN_HANDLE_NONE) ? ble_att_mtu(conn) : 0u;
        const char *info = "NO_PHONE";
        if (conn != BLE_HS_CONN_HANDLE_NONE) {
            info = (s_clip_notify_en || s_clip_indicate_en) ? "READY" : "OLD_APP";
        }
        clip_usb_send_rsp(CLIP_RSP_ACK_OK, msg_id, mtu, info, 0);
        return;
    }

    if (cmd == CLIP_USB_CMD_HELPER_HELLO) {
        uint8_t os_code = (plen <= PC_HELPER_OS_MAC) ? plen : PC_HELPER_OS_UNKNOWN;
        uint16_t lease_sec = arg16;
        if (lease_sec == 0) {
            pc_helper_clear_lease();
        } else {
            if (lease_sec > 60u) lease_sec = 60u;
            TickType_t exp = xTaskGetTickCount() + pdMS_TO_TICKS((uint32_t)lease_sec * 1000u);
            portENTER_CRITICAL(&s_state_spinlock);
            s_pc_helper_os = os_code;
            s_pc_helper_expire_tick = exp;
            s_pc_helper_has_lease = true;
            if (os_code == PC_HELPER_OS_MAC) {
                s_detected_host_os = HOST_OS_MAC;
                s_host_os_from_helper = true;
            } else if (os_code == PC_HELPER_OS_WIN) {
                s_detected_host_os = HOST_OS_WIN;
                s_host_os_from_helper = true;
            }
            portEXIT_CRITICAL(&s_state_spinlock);
        }
        uint16_t conn = s_conn_handle;
        uint16_t mtu = (conn != BLE_HS_CONN_HANDLE_NONE) ? ble_att_mtu(conn) : 0u;
        clip_usb_send_rsp(CLIP_RSP_ACK_OK, msg_id, mtu, (lease_sec > 0) ? "PASTE_ON" : "PASTE_OFF", 0);
        return;
    }

    if (cmd == CLIP_USB_CMD_PASTE_ACK) {
        uint8_t active_id = s_paste_active_msg_id;
        if (active_id != 0 && msg_id == active_id) {
            s_paste_ack_status = plen;
            if (s_paste_ack_sem) {
                xSemaphoreGive(s_paste_ack_sem);
            }
        }
        return;
    }

    if (cmd == CLIP_USB_CMD_CANCEL) {
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        if (s_clip_state == CLIP_STATE_RECEIVING) {
            if (s_clip_buf && s_clip_received_len > 0) {
                memset(s_clip_buf, 0, s_clip_received_len);
            }
            s_clip_state = CLIP_STATE_IDLE;
            s_clip_received_len = 0;
        }
        xSemaphoreGive(s_clip_mtx);
        clip_usb_send_rsp(CLIP_RSP_ACK_OK, msg_id, 0, "CANCELLED", 0);
        return;
    }

    if (cmd == CLIP_USB_CMD_START) {
        bool phone_ready = (s_conn_handle != BLE_HS_CONN_HANDLE_NONE) &&
                           (s_clip_notify_en || s_clip_indicate_en);
        if (!phone_ready) {
            mark_err_led(500);
            const char *reason = (s_conn_handle == BLE_HS_CONN_HANDLE_NONE) ? "NO_BLE" : "NO_0x1237_SUB";
            clip_usb_send_rsp(CLIP_RSP_ERR_NO_PHONE, msg_id, 0, reason, 0);
            return;
        }
        if (arg16 == 0 || arg16 > CLIP_MAX_BYTES) {
            clip_usb_send_rsp(CLIP_RSP_ERR_TOO_LARGE, msg_id, CLIP_MAX_BYTES, "TOO_LARGE", 0);
            return;
        }

        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        TickType_t now = xTaskGetTickCount();
        if (s_clip_state == CLIP_STATE_SENDING_BLE) {
            xSemaphoreGive(s_clip_mtx);
            clip_usb_send_rsp(CLIP_RSP_ERR_BUSY, msg_id, 0, "BLE_BUSY", 0);
            return;
        }
        if (s_clip_state == CLIP_STATE_RECEIVING) {
            if (s_clip_buf && s_clip_received_len > 0) {
                memset(s_clip_buf, 0, s_clip_received_len);
            }
            if ((int32_t)(now - s_clip_last_rx_tick) < (int32_t)pdMS_TO_TICKS(CLIP_RX_TIMEOUT_MS)) {
                /* 允许 PC 发起新的 START 覆写未完成接收，避免 PC 重试被自己阻塞 */
                ESP_LOGW(TAG, "Clipboard RX restarted by new START (old msg=%u -> new msg=%u)",
                         (unsigned)s_clip_msg_id, (unsigned)msg_id);
            }
        }
        s_clip_state = CLIP_STATE_RECEIVING;
        s_clip_msg_id = msg_id;
        s_clip_bad_state_msg_id = 0xFFu;
        s_clip_total_len = arg16;
        s_clip_received_len = 0;
        s_clip_expected_seq = 0;
        s_clip_expected_crc = 0;
        s_clip_last_rx_tick = now;
        xSemaphoreGive(s_clip_mtx);

        clip_usb_send_rsp(CLIP_RSP_ACK_OK, msg_id, arg16, "START_OK", 0);
        return;
    }

    if (cmd == CLIP_USB_CMD_DATA) {
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        if (s_clip_state != CLIP_STATE_RECEIVING || msg_id != s_clip_msg_id) {
            bool should_notify = (s_clip_bad_state_msg_id != msg_id);
            s_clip_bad_state_msg_id = msg_id;
            xSemaphoreGive(s_clip_mtx);
            /* 同一异常 msg_id 仅回一次 BAD_STATE，避免 PC 剩余数百片 DATA 瞬间打满 s_raw_rsp_queue */
            if (should_notify) {
                clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, 0, "BAD_STATE", 0);
            }
            return;
        }
        if (arg16 != s_clip_expected_seq || plen > CLIP_USB_PAYLOAD_MAX ||
            (size_t)(CLIP_USB_HEADER_SIZE + plen) > len ||
            (uint32_t)s_clip_received_len + plen > s_clip_total_len) {
            if (s_clip_buf && s_clip_received_len > 0) {
                memset(s_clip_buf, 0, s_clip_received_len);
            }
            s_clip_state = CLIP_STATE_IDLE;
            s_clip_received_len = 0;
            s_clip_bad_state_msg_id = msg_id;
            xSemaphoreGive(s_clip_mtx);
            mark_err_led(500);
            clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, arg16, "BAD_SEQ", 0);
            return;
        }
        if (plen > 0) {
            memcpy(s_clip_buf + s_clip_received_len, raw + CLIP_USB_HEADER_SIZE, plen);
            s_clip_received_len = (uint16_t)(s_clip_received_len + plen);
        }
        s_clip_expected_seq++;
        s_clip_last_rx_tick = xTaskGetTickCount();
        xSemaphoreGive(s_clip_mtx);
        return;
    }

    if (cmd == CLIP_USB_CMD_END) {
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        if (s_clip_state != CLIP_STATE_RECEIVING || msg_id != s_clip_msg_id) {
            xSemaphoreGive(s_clip_mtx);
            clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, 0, "BAD_END_STATE", 0);
            return;
        }
        if (s_clip_received_len != s_clip_total_len) {
            uint16_t got = s_clip_received_len;
            if (s_clip_buf && got > 0) {
                memset(s_clip_buf, 0, got);
            }
            s_clip_state = CLIP_STATE_IDLE;
            s_clip_received_len = 0;
            xSemaphoreGive(s_clip_mtx);
            mark_err_led(600);
            clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, got, "LEN_MISMATCH", 0);
            return;
        }
        /* 将 32KB PSRAM 整包 CRC16 校验移交 clip_tx_task，避免在 tusb_tsk 回调中阻塞 USB 1ms 帧响应 */
        s_clip_expected_crc = arg16;
        s_clip_state = CLIP_STATE_SENDING_BLE;
        xSemaphoreGive(s_clip_mtx);

        if (s_clip_tx_sem) {
            xSemaphoreGive(s_clip_tx_sem);
        }
        return;
    }
}

/* ---------- 手机 -> 板子 -> PC 瞬发粘贴（复用 protocol_core 严格 Base64 + Raw HID 0xCC 推送） ---------- */
static void paste_clear_rx(bool zero_buf)
{
    if (zero_buf && s_paste_buf && s_paste_len > 0) {
        memset(s_paste_buf, 0, s_paste_len);
    }
    s_paste_receiving = false;
    s_paste_expected_len = 0;
    s_paste_expected_crc = 0;
    s_paste_flags = 0;
    s_paste_len = 0;
    s_paste_err = 0;
}

static void paste_reset_rx(void)
{
    paste_clear_rx(true);
}

static void handle_paste_begin(const char *arg)
{
    paste_reset_rx();
    if (!s_paste_buf || !arg) {
        s_paste_err = 2;
        return;
    }
    /* 严格按 len:crc_hex[:flags] 切分并校验无符号整数，拒绝畸形后缀与溢出 */
    char tmp[64];
    size_t alen = strlen(arg);
    if (alen == 0 || alen >= sizeof(tmp)) {
        s_paste_err = 2;
        return;
    }
    memcpy(tmp, arg, alen + 1u);
    char *c1 = strchr(tmp, ':');
    if (!c1) {
        s_paste_err = 2;
        return;
    }
    *c1 = '\0';
    char *p_crc = c1 + 1;
    char *c2 = strchr(p_crc, ':');
    char *p_flags = NULL;
    if (c2) {
        *c2 = '\0';
        p_flags = c2 + 1;
    }
    uint32_t total_len = 0;
    uint32_t crc_hex = 0;
    uint32_t flags = 1u;
    if (!parse_uint_strict(tmp, 10, &total_len) ||
        !parse_uint_strict(p_crc, 16, &crc_hex) ||
        crc_hex > 0xFFFFu ||
        (p_flags && (!parse_uint_strict(p_flags, 10, &flags) || flags > 0xFFu))) {
        s_paste_err = 2;
        return;
    }
    if (total_len == 0 || total_len > CLIP_MAX_BYTES) {
        s_paste_err = (total_len > CLIP_MAX_BYTES) ? 1u : 2u;
        return;
    }
    s_paste_receiving = true;
    s_paste_expected_len = (uint16_t)total_len;
    s_paste_expected_crc = (uint16_t)crc_hex;
    s_paste_flags = (uint8_t)flags;
    s_paste_len = 0;
    s_paste_err = 0;
}

static void handle_paste_b64(const char *arg)
{
    if (!s_paste_receiving || s_paste_err != 0 || !s_paste_buf || !arg) {
        return;
    }
    size_t rem_cap = (s_paste_expected_len >= s_paste_len) ? (size_t)(s_paste_expected_len - s_paste_len) : 0u;
    size_t decoded = 0u;
    if (!airkey_b64_decode(arg, s_paste_buf + s_paste_len, rem_cap, &decoded) || decoded == 0u) {
        s_paste_err = 2;
        return;
    }
    s_paste_len = (uint16_t)(s_paste_len + decoded);
}

static bool paste_push_frame(uint8_t cmd, uint8_t msg_id, uint8_t meta, uint16_t arg16,
                             const uint8_t *payload, uint8_t plen)
{
    uint8_t frame[CLIP_USB_FRAME_SIZE];
    memset(frame, 0, sizeof(frame));
    frame[0] = PASTE_USB_MAGIC_PUSH;
    frame[1] = cmd;
    frame[2] = msg_id;
    frame[3] = meta;
    frame[4] = (uint8_t)(arg16 & 0xFFu);
    frame[5] = (uint8_t)((arg16 >> 8) & 0xFFu);
    if (payload && plen > 0) {
        if (plen > CLIP_USB_PAYLOAD_MAX) plen = CLIP_USB_PAYLOAD_MAX;
        memcpy(&frame[CLIP_USB_HEADER_SIZE], payload, plen);
    }
    return clip_usb_send_raw(frame, 120u, true);
}

static void handle_paste_end(void)
{
    bool was_rx = s_paste_receiving;
    uint16_t total_len = s_paste_len;
    uint16_t expected_len = s_paste_expected_len;
    uint16_t expected_crc = s_paste_expected_crc;
    uint8_t flags = s_paste_flags;
    uint8_t err = s_paste_err;
    paste_clear_rx(false);

    if (!tud_mounted()) {
        if (s_paste_buf && total_len > 0) memset(s_paste_buf, 0, total_len);
        notify_status("ERR:HID_NOT_READY");
        return;
    }
    if (!pc_helper_is_online()) {
        if (s_paste_buf && total_len > 0) memset(s_paste_buf, 0, total_len);
        notify_status("ERR:PASTE_NO_HELPER");
        return;
    }
    if (err == 1u) {
        if (s_paste_buf && total_len > 0) memset(s_paste_buf, 0, total_len);
        notify_status("ERR:PASTE_TOO_LARGE");
        return;
    }
    if (!was_rx || err != 0 || total_len == 0 || total_len != expected_len) {
        if (s_paste_buf && total_len > 0) memset(s_paste_buf, 0, total_len);
        notify_status("ERR:PASTE_LEN");
        return;
    }
    uint16_t calc_crc = crc16_ccitt(s_paste_buf, total_len);
    if (calc_crc != expected_crc) {
        if (s_paste_buf && total_len > 0) memset(s_paste_buf, 0, total_len);
        ESP_LOGW(TAG, "Paste BLE CRC mismatch: calc=0x%04X expected=0x%04X",
                 (unsigned)calc_crc, (unsigned)expected_crc);
        notify_status("ERR:PASTE_CRC");
        return;
    }

    s_paste_msg_seq++;
    if (s_paste_msg_seq == 0) s_paste_msg_seq = 1;
    uint8_t msg_id = s_paste_msg_seq;

    if (s_paste_ack_sem) xSemaphoreTake(s_paste_ack_sem, 0);
    s_paste_ack_status = 0xFFu;
    s_paste_active_msg_id = msg_id;

    bool ok = paste_push_frame(PASTE_PUSH_START, msg_id, flags, total_len, NULL, 0);
    uint16_t offset = 0;
    uint16_t seq = 0;
    while (ok && offset < total_len) {
        if (s_stop_requested) {
            paste_push_frame(PASTE_PUSH_CANCEL, msg_id, 0, 0, NULL, 0);
            s_paste_active_msg_id = 0;
            memset(s_paste_buf, 0, total_len);
            return;
        }
        uint16_t rem = (uint16_t)(total_len - offset);
        uint8_t chunk = (rem > CLIP_USB_PAYLOAD_MAX) ? (uint8_t)CLIP_USB_PAYLOAD_MAX : (uint8_t)rem;
        ok = paste_push_frame(PASTE_PUSH_DATA, msg_id, chunk, seq, s_paste_buf + offset, chunk);
        offset = (uint16_t)(offset + chunk);
        seq++;
    }
    memset(s_paste_buf, 0, total_len);
    if (ok) {
        ok = paste_push_frame(PASTE_PUSH_END, msg_id, flags, calc_crc, NULL, 0);
    }
    if (!ok) {
        s_paste_active_msg_id = 0;
        mark_err_led(600);
        notify_status("ERR:PASTE_USB");
        return;
    }

    bool got_ack = false;
    for (uint32_t waited = 0; waited < 2000u; waited += 50u) {
        if (s_stop_requested) {
            s_paste_active_msg_id = 0;
            return;
        }
        if (!tud_mounted()) break;
        if (s_paste_ack_sem && xSemaphoreTake(s_paste_ack_sem, pdMS_TO_TICKS(50)) == pdTRUE) {
            if (s_stop_requested) {
                s_paste_active_msg_id = 0;
                return;
            }
            got_ack = true;
            break;
        }
    }
    if (s_stop_requested) {
        s_paste_active_msg_id = 0;
        return;
    }
    uint8_t ack_st = s_paste_ack_status;
    s_paste_active_msg_id = 0;

    if (!got_ack) {
        mark_err_led(600);
        notify_status("ERR:PASTE_TIMEOUT");
        return;
    }
    if (ack_st != PASTE_ACK_OK) {
        mark_err_led(600);
        if (ack_st == PASTE_ACK_ERR_CRC) notify_status("ERR:PASTE_PC_CRC");
        else if (ack_st == PASTE_ACK_ERR_SEQ) notify_status("ERR:PASTE_PC_SEQ");
        else notify_status("ERR:PASTE_PC_CLIP");
        return;
    }

    if ((flags & 0x01u) != 0) {
        vTaskDelay(pdMS_TO_TICKS(15));
        uint8_t helper_os = PC_HELPER_OS_UNKNOWN;
        pc_helper_snapshot(NULL, &helper_os);
        uint8_t eff_os = (helper_os != PC_HELPER_OS_UNKNOWN) ? helper_os : s_detected_host_os;
        uint8_t mod = (eff_os == HOST_OS_MAC) ? MOD_LGUI : MOD_LCTRL;
        s_typing_active = true;
        bool pasted = hid_press_paste(mod);
        s_typing_active = false;
        if (!pasted && !s_stop_requested) {
            mark_err_led(600);
            notify_status("ERR:HID_NOT_READY");
            return;
        }
    }

    mark_clip_led(450);
    if (!s_stop_requested) {
        notify_status("OK:PASTED");
    }
    ESP_LOGI(TAG, "Instant paste completed (%u bytes)", (unsigned)total_len);
}

static bool clip_ble_send_packet(uint16_t conn, uint32_t conn_gen, const uint8_t *pkt, size_t len)
{
    if (conn == BLE_HS_CONN_HANDLE_NONE || s_clip_val_handle == 0 || !pkt || len == 0) {
        return false;
    }

    if (s_clip_indicate_en) {
        /* 若上一次 Indication 仍在协议栈挂起，先短暂等待其完成，防止迟到的 NOTIFY_TX 误满足本次等待 */
        for (int w = 0; w < 20 && s_ind_in_flight; w++) {
            if (s_conn_handle != conn || s_conn_gen != conn_gen || !s_clip_indicate_en) return false;
            vTaskDelay(pdMS_TO_TICKS(25));
        }
        if (s_ind_in_flight) {
            ESP_LOGW(TAG, "Previous BLE indication still in flight, aborting packet");
            return false;
        }

        for (int attempt = 0; attempt < 4; attempt++) {
            if (s_conn_handle != conn || s_conn_gen != conn_gen || !s_clip_indicate_en) return false;
            if (s_ind_sem) xSemaphoreTake(s_ind_sem, 0);
            s_ind_status = -1;
            s_ind_in_flight = true;

            struct os_mbuf *om = ble_hs_mbuf_from_flat(pkt, len);
            if (!om) {
                s_ind_in_flight = false;
                vTaskDelay(pdMS_TO_TICKS(20));
                continue;
            }
            int rc = ble_gatts_indicate_custom(conn, s_clip_val_handle, om);
            if (rc == 0) {
                if (s_ind_sem && xSemaphoreTake(s_ind_sem, pdMS_TO_TICKS(5000)) == pdTRUE) {
                    return (s_conn_gen == conn_gen && s_ind_status == BLE_HS_EDONE);
                }
                /* 超时不清除 s_ind_in_flight，留待真实 NOTIFY_TX 或 DISCONNECT 清除以防迟到回调串包 */
                ESP_LOGW(TAG, "BLE indication confirm timeout");
                return false;
            }
            s_ind_in_flight = false;
            if (rc == BLE_HS_ENOMEM || rc == BLE_HS_EBUSY) {
                vTaskDelay(pdMS_TO_TICKS(25));
                continue;
            }
            ESP_LOGW(TAG, "ble_gatts_indicate_custom failed rc=%d", rc);
            return false;
        }
        return false;
    }

    if (s_clip_notify_en) {
        for (int attempt = 0; attempt < 6; attempt++) {
            if (s_conn_handle != conn || s_conn_gen != conn_gen || !s_clip_notify_en) return false;
            struct os_mbuf *om = ble_hs_mbuf_from_flat(pkt, len);
            if (!om) {
                vTaskDelay(pdMS_TO_TICKS(20));
                continue;
            }
            int rc = ble_gatts_notify_custom(conn, s_clip_val_handle, om);
            if (rc == 0) {
                vTaskDelay(pdMS_TO_TICKS(15));
                return (s_conn_handle == conn && s_conn_gen == conn_gen);
            }
            if (rc == BLE_HS_ENOMEM || rc == BLE_HS_EBUSY) {
                vTaskDelay(pdMS_TO_TICKS(25));
                continue;
            }
            ESP_LOGW(TAG, "ble_gatts_notify_custom failed rc=%d", rc);
            return false;
        }
        return false;
    }

    return false;
}

static void clip_tx_task(void *arg)
{
    (void)arg;
    static uint8_t pkt[256];

    while (1) {
        xSemaphoreTake(s_clip_tx_sem, portMAX_DELAY);

        if (!s_clip_mtx) continue;
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        bool ready_to_send = (s_clip_state == CLIP_STATE_SENDING_BLE);
        uint8_t msg_id = s_clip_msg_id;
        uint16_t total_len = s_clip_total_len;
        uint16_t expected_crc = s_clip_expected_crc;
        xSemaphoreGive(s_clip_mtx);

        if (!ready_to_send) continue;

        /* 在非 USB 回调任务中计算 32KB 查表 CRC16，彻底避免阻塞 tusb_tsk */
        uint16_t crc = crc16_ccitt(s_clip_buf, total_len);
        if (crc != expected_crc) {
            mark_err_led(600);
            ESP_LOGW(TAG, "Clipboard CRC mismatch: calc=0x%04X expected=0x%04X",
                     (unsigned)crc, (unsigned)expected_crc);
            clip_usb_send_rsp(CLIP_RSP_ERR_CRC, msg_id, crc, "CRC_FAIL", 500);
            memset(s_clip_buf, 0, total_len);
            xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
            s_clip_state = CLIP_STATE_IDLE;
            xSemaphoreGive(s_clip_mtx);
            continue;
        }

        uint32_t conn_gen = 0;
        uint16_t conn = BLE_HS_CONN_HANDLE_NONE;
        bool ind_en = false;
        bool ntf_en = false;
        portENTER_CRITICAL(&s_state_spinlock);
        conn_gen = s_conn_gen;
        conn = s_conn_handle;
        ind_en = s_clip_indicate_en;
        ntf_en = s_clip_notify_en;
        portEXIT_CRITICAL(&s_state_spinlock);
        if (conn == BLE_HS_CONN_HANDLE_NONE || (!ind_en && !ntf_en)) {
            mark_err_led(600);
            clip_usb_send_rsp(CLIP_RSP_ERR_NO_PHONE, msg_id, 0, "NO_PHONE", 500);
            memset(s_clip_buf, 0, total_len);
            xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
            s_clip_state = CLIP_STATE_IDLE;
            xSemaphoreGive(s_clip_mtx);
            continue;
        }

        uint16_t mtu = ble_att_mtu(conn);
        if (mtu < 23u) mtu = 23u;
        size_t max_payload = (size_t)(mtu - 3u - 4u);
        if (max_payload < 16u) max_payload = 16u;
        if (max_payload > 240u) max_payload = 240u;
        uint16_t total_chunks = (uint16_t)((total_len + max_payload - 1u) / max_payload);

        ESP_LOGI(TAG, "Clipboard -> BLE: msg=%u len=%u crc=0x%04X mtu=%u chunks=%u mode=%s",
                 (unsigned)msg_id, (unsigned)total_len, (unsigned)crc, (unsigned)mtu,
                 (unsigned)total_chunks, s_clip_indicate_en ? "IND" : "NTF");

        /* 1) 首包 START (10 bytes) */
        pkt[0] = CLIP_BLE_TYPE_START;
        pkt[1] = msg_id;
        pkt[2] = (uint8_t)(total_len & 0xFFu);
        pkt[3] = (uint8_t)((total_len >> 8) & 0xFFu);
        pkt[4] = (uint8_t)(crc & 0xFFu);
        pkt[5] = (uint8_t)((crc >> 8) & 0xFFu);
        pkt[6] = (uint8_t)(total_chunks & 0xFFu);
        pkt[7] = (uint8_t)((total_chunks >> 8) & 0xFFu);
        pkt[8] = 0u;
        pkt[9] = 0u;

        bool ok = clip_ble_send_packet(conn, conn_gen, pkt, 10u);
        uint16_t sent = 0;

        /* 2) 数据分片 DATA (4 + N bytes) */
        for (uint16_t seq = 0; ok && seq < total_chunks; seq++) {
            size_t chunk_len = total_len - sent;
            if (chunk_len > max_payload) chunk_len = max_payload;
            pkt[0] = CLIP_BLE_TYPE_DATA;
            pkt[1] = msg_id;
            pkt[2] = (uint8_t)(seq & 0xFFu);
            pkt[3] = (uint8_t)((seq >> 8) & 0xFFu);
            memcpy(&pkt[4], s_clip_buf + sent, chunk_len);
            ok = clip_ble_send_packet(conn, conn_gen, pkt, 4u + chunk_len);
            if (ok) {
                sent = (uint16_t)(sent + chunk_len);
            }
        }

        memset(s_clip_buf, 0, total_len);

        if (ok) {
            mark_clip_led(500);
            clip_usb_send_rsp(CLIP_RSP_OK_SENT, msg_id, total_len, "OK", 1000);
            ESP_LOGI(TAG, "Clipboard -> BLE complete (%u bytes)", (unsigned)total_len);
        } else {
            mark_err_led(800);
            clip_usb_send_rsp(CLIP_RSP_ERR_BLE_FAIL, msg_id, sent, "BLE_TX_FAIL", 1000);
            ESP_LOGW(TAG, "Clipboard -> BLE failed at %u/%u bytes", (unsigned)sent, (unsigned)total_len);
        }

        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        s_clip_state = CLIP_STATE_IDLE;
        xSemaphoreGive(s_clip_mtx);
    }
}

static int gatt_clip_access(uint16_t conn_handle, uint16_t attr_handle,
                            struct ble_gatt_access_ctxt *ctxt, void *arg)
{
    static const char ready[] = "CLIP:READY";
    if (ctxt->op == BLE_GATT_ACCESS_OP_READ_CHR) {
        int rc = os_mbuf_append(ctxt->om, ready, sizeof(ready) - 1);
        return rc == 0 ? 0 : BLE_ATT_ERR_INSUFFICIENT_RES;
    }
    return BLE_ATT_ERR_UNLIKELY;
}
#endif /* ENABLE_BIDIRECTIONAL_HID */

static const struct ble_gatt_svc_def s_svcs[] = {
    {
        .type = BLE_GATT_SVC_TYPE_PRIMARY,
        .uuid = BLE_UUID16_DECLARE(DATA_SVC_UUID),
        .characteristics = (struct ble_gatt_chr_def[]) {
            {
                .uuid = BLE_UUID16_DECLARE(DATA_CMD_UUID),
                .access_cb = gatt_cmd_access,
                .flags = BLE_GATT_CHR_F_WRITE | BLE_GATT_CHR_F_WRITE_NO_RSP,
            },
            {
                .uuid = BLE_UUID16_DECLARE(DATA_STATUS_UUID),
                .access_cb = gatt_status_access,
                .val_handle = &s_status_val_handle,
                .flags = BLE_GATT_CHR_F_READ | BLE_GATT_CHR_F_NOTIFY,
            },
#if ENABLE_BIDIRECTIONAL_HID
            {
                .uuid = BLE_UUID16_DECLARE(DATA_CLIP_UUID),
                .access_cb = gatt_clip_access,
                .val_handle = &s_clip_val_handle,
                .flags = BLE_GATT_CHR_F_READ | BLE_GATT_CHR_F_NOTIFY | BLE_GATT_CHR_F_INDICATE,
            },
#endif
            { 0 }
        },
    },
    { 0 }
};

static int gap_event_cb(struct ble_gap_event *event, void *arg)
{
    (void)arg;
    switch (event->type) {
    case BLE_GAP_EVENT_CONNECT:
        ESP_LOGI(TAG, "BLE connect status=%d handle=%d", event->connect.status, event->connect.conn_handle);
        mark_activity();
        if (event->connect.status == 0) {
            portENTER_CRITICAL(&s_state_spinlock);
#if ENABLE_BIDIRECTIONAL_HID
            s_conn_gen++;
            s_ind_in_flight = false;
#endif
            s_conn_handle = event->connect.conn_handle;
            portEXIT_CRITICAL(&s_state_spinlock);
            rb_set_line_start(true);
            s_num_lock_unknown_warned = false;
        } else {
            start_advertising();
        }
        break;
    case BLE_GAP_EVENT_DISCONNECT:
        portENTER_CRITICAL(&s_state_spinlock);
        if (event->disconnect.conn.conn_handle == s_conn_handle) {
            s_conn_handle = BLE_HS_CONN_HANDLE_NONE;
        }
        s_initial_status_pending = false;
#if ENABLE_BIDIRECTIONAL_HID
        s_conn_gen++;
        s_clip_notify_en = false;
        s_clip_indicate_en = false;
        s_ind_in_flight = false;
        s_ind_status = BLE_HS_ENOTCONN;
#endif
        portEXIT_CRITICAL(&s_state_spinlock);
        /* 断连立即原子清空未发环形缓冲并中止当前打字/粘贴，防止手机断开后板子盲打或半截命令串包 */
        if (s_rb_mtx) {
            xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
            airkey_rb_clear(&s_rb_core);
            s_rx_at_line_start = true;
            s_disconnect_seq++;
            s_stop_requested = true;
            xSemaphoreGive(s_rb_mtx);
        } else {
            s_rx_at_line_start = true;
            s_disconnect_seq++;
            s_stop_requested = true;
        }
#if ENABLE_BIDIRECTIONAL_HID
        if (s_ind_sem) xSemaphoreGive(s_ind_sem);
        paste_wakeup_ack_on_stop();
#endif
        if (s_rx_sem) xSemaphoreGive(s_rx_sem);
        if (s_hid_tx_done_sem) xSemaphoreGive(s_hid_tx_done_sem);
        mark_activity();
        ESP_LOGI(TAG, "BLE disconnect reason=%d", event->disconnect.reason);
        start_advertising();
        break;
    case BLE_GAP_EVENT_SUBSCRIBE:
        mark_activity();
        if (event->subscribe.attr_handle == s_status_val_handle && event->subscribe.cur_notify) {
            s_conn_handle = event->subscribe.conn_handle;
            /* 交由 usb_keepalive_task 节拍化顺序补发初始 STATUS，避免 GAP 回调中突击连发多包丢帧 */
            s_initial_status_pending = true;
            if (s_keepalive_task) {
                xTaskNotifyGive(s_keepalive_task);
            }
            ESP_LOGI(TAG, "phone subscribed status char, handle=%d", s_conn_handle);
        }
#if ENABLE_BIDIRECTIONAL_HID
        else if (event->subscribe.attr_handle == s_clip_val_handle) {
            portENTER_CRITICAL(&s_state_spinlock);
            s_conn_handle = event->subscribe.conn_handle;
            s_clip_notify_en = (event->subscribe.cur_notify != 0);
            s_clip_indicate_en = (event->subscribe.cur_indicate != 0);
            portEXIT_CRITICAL(&s_state_spinlock);
            ESP_LOGI(TAG, "phone clipboard sub: notify=%d indicate=%d handle=%d",
                     (int)s_clip_notify_en, (int)s_clip_indicate_en, s_conn_handle);
        }
#endif
        break;
#if ENABLE_BIDIRECTIONAL_HID
    case BLE_GAP_EVENT_NOTIFY_TX:
        if (event->notify_tx.indication &&
            event->notify_tx.conn_handle == s_conn_handle &&
            event->notify_tx.attr_handle == s_clip_val_handle &&
            event->notify_tx.status != 0) {
            s_ind_status = event->notify_tx.status;
            s_ind_in_flight = false;
            if (s_ind_sem) xSemaphoreGive(s_ind_sem);
        }
        break;
#endif
    default:
        break;
    }
    return 0;
}

/* ================= USB HID（TinyUSB）================= */
static const uint8_t hid_report_descriptor[] = {
    TUD_HID_REPORT_DESC_KEYBOARD(HID_REPORT_ID(1))
};

#if ENABLE_BIDIRECTIONAL_HID
static const uint8_t raw_hid_report_descriptor[] = {
    TUD_HID_REPORT_DESC_GENERIC_INOUT(CLIP_USB_FRAME_SIZE)
};

/* 双向复合模式使用独立 USB PID，避免 Windows 缓存旧单接口描述符导致无法识别接口 1 */
static const tusb_desc_device_t s_bidir_device_descriptor = {
    .bLength = sizeof(tusb_desc_device_t),
    .bDescriptorType = TUSB_DESC_DEVICE,
    .bcdUSB = 0x0200,
    .bDeviceClass = 0x00,
    .bDeviceSubClass = 0x00,
    .bDeviceProtocol = 0x00,
    .bMaxPacketSize0 = CFG_TUD_ENDPOINT0_SIZE,
    .idVendor = BRIDGE_USB_VID,
    .idProduct = BRIDGE_USB_PID,
    .bcdDevice = 0x0100,
    .iManufacturer = 0x01,
    .iProduct = 0x02,
    .iSerialNumber = 0x03,
    .bNumConfigurations = 0x01,
};

#define TUSB_DESC_TOTAL_LEN (TUD_CONFIG_DESC_LEN + TUD_HID_DESC_LEN + TUD_HID_INOUT_DESC_LEN)

static const char *hid_string_descriptor[6] = {
    (char[]){0x09, 0x04},              /* 语言：en-US */
    BRIDGE_USB_MANUFACTURER,           /* 厂商（规整英文） */
    s_usb_product_name,                /* 产品名（规整英文） */
    s_serial_str,                      /* 唯一序列号（默认取 BLE MAC 后 4 位） */
    "HID Keyboard",                    /* 接口 0：标准 HID 键盘 */
    "Airkey Raw HID",                  /* 接口 1：Vendor Raw HID 剪贴板回传 */
};

static const uint8_t hid_configuration_descriptor[] = {
    TUD_CONFIG_DESCRIPTOR(1, 2, 0, TUSB_DESC_TOTAL_LEN, TUSB_DESC_CONFIG_ATT_REMOTE_WAKEUP, 100),
    TUD_HID_DESCRIPTOR(0, 4, HID_ITF_PROTOCOL_NONE, sizeof(hid_report_descriptor), 0x81, 16, 1),
    TUD_HID_INOUT_DESCRIPTOR(1, 5, HID_ITF_PROTOCOL_NONE, sizeof(raw_hid_report_descriptor), 0x02, 0x82, CLIP_USB_FRAME_SIZE, 1),
};
#else
#define TUSB_DESC_TOTAL_LEN (TUD_CONFIG_DESC_LEN + TUD_HID_DESC_LEN)

static const char *hid_string_descriptor[5] = {
    (char[]){0x09, 0x04},              /* 语言：en-US */
    BRIDGE_USB_MANUFACTURER,           /* 厂商（规整英文） */
    s_usb_product_name,                /* 产品名（规整英文，避免旧版 Windows 中文乱码） */
    s_serial_str,                      /* 唯一序列号（默认取 BLE MAC 后 4 位） */
    "HID Keyboard",                    /* HID 接口 */
};

static const uint8_t hid_configuration_descriptor[] = {
    TUD_CONFIG_DESCRIPTOR(1, 1, 0, TUSB_DESC_TOTAL_LEN, TUSB_DESC_CONFIG_ATT_REMOTE_WAKEUP, 100),
    TUD_HID_DESCRIPTOR(0, 4, HID_ITF_PROTOCOL_NONE, sizeof(hid_report_descriptor), 0x81, 16, 1),
};
#endif

uint8_t const *tud_hid_descriptor_report_cb(uint8_t instance)
{
#if ENABLE_BIDIRECTIONAL_HID
    if (instance == 1) {
        return raw_hid_report_descriptor;
    }
#endif
    return hid_report_descriptor;
}

uint16_t tud_hid_get_report_cb(uint8_t instance, uint8_t report_id, hid_report_type_t report_type,
                               uint8_t *buffer, uint16_t reqlen)
{
    (void)instance;
    (void)report_id;
    (void)report_type;
    (void)buffer;
    (void)reqlen;
    return 0;
}

void tud_mount_cb(void)
{
    TickType_t now = xTaskGetTickCount();
    portENTER_CRITICAL(&s_state_spinlock);
    s_usb_mount_tick = now;
    s_usb_mount_valid = true;
    portEXIT_CRITICAL(&s_state_spinlock);
    mark_activity();
    if (s_keepalive_task) {
        xTaskNotifyGive(s_keepalive_task);
    }
}

void tud_umount_cb(void)
{
    /* 快速换机 / KVM 总线复位（<200ms）即时清理旧主机 LED、OS 与助手租约，不等轮询 */
    s_num_lock_known = false;
    s_num_lock_unknown_warned = false;
    s_caps_lock_known = false;
    s_caps_lock_on = false;
    s_last_was_alt_combo = false;
    reset_host_os_detection();
#if ENABLE_BIDIRECTIONAL_HID
    pc_helper_clear_lease();
    raw_rsp_queue_reset();
#endif
    s_usb_umount_seq++;
    mark_activity();
    if (s_keepalive_task) {
        xTaskNotifyGive(s_keepalive_task);
    }
}

bool tud_hid_set_idle_cb(uint8_t instance, uint8_t idle_rate)
{
    if (instance == 0) {
        TickType_t now = xTaskGetTickCount();
        portENTER_CRITICAL(&s_state_spinlock);
        if (!s_usb_mount_valid) {
            s_usb_mount_tick = now;
            s_usb_mount_valid = true;
        }
        s_hid_set_idle_seen = true;
        s_hid_set_idle_rate = idle_rate;
        portEXIT_CRITICAL(&s_state_spinlock);
    }
    return true;
}

void tud_hid_report_complete_cb(uint8_t instance, uint8_t const *report, uint16_t len)
{
    (void)report;
    (void)len;
    if (instance == 0 && s_hid_tx_done_sem) {
        if (xPortInIsrContext()) {
            BaseType_t woken = pdFALSE;
            xSemaphoreGiveFromISR(s_hid_tx_done_sem, &woken);
            if (woken == pdTRUE) {
                portYIELD_FROM_ISR();
            }
        } else {
            xSemaphoreGive(s_hid_tx_done_sem);
        }
    }
#if ENABLE_BIDIRECTIONAL_HID
    else if (instance == 1 && s_raw_hid_tx_done_sem) {
        if (xPortInIsrContext()) {
            BaseType_t woken = pdFALSE;
            xSemaphoreGiveFromISR(s_raw_hid_tx_done_sem, &woken);
            if (woken == pdTRUE) {
                portYIELD_FROM_ISR();
            }
        } else {
            xSemaphoreGive(s_raw_hid_tx_done_sem);
        }
    }
#endif
}

void tud_hid_set_report_cb(uint8_t instance, uint8_t report_id, hid_report_type_t report_type,
                           uint8_t const *buffer, uint16_t bufsize)
{
#if ENABLE_BIDIRECTIONAL_HID
    if (instance == 1) {
        (void)report_id;
        /* Interrupt OUT 端点回调传入 report_type=0 (INVALID)，Control SET_REPORT 传入 OUTPUT */
        clip_handle_usb_frame(buffer, bufsize);
        return;
    }
#endif
    if (instance == 0 &&
        (report_id == 0 || report_id == REPORT_ID_KEYBOARD) &&
        report_type == HID_REPORT_TYPE_OUTPUT &&
        buffer && bufsize > 0) {
        TickType_t now = xTaskGetTickCount();
        bool num_on = (buffer[0] & 0x01u) != 0;
        bool caps_on = (buffer[0] & 0x02u) != 0;
        uint32_t led_cnt = 0;
        uint8_t os_snap = HOST_OS_UNKNOWN;
        s_num_lock_on = num_on;
        s_num_lock_known = true;
        s_caps_lock_on = caps_on;
        s_caps_lock_known = true;
        portENTER_CRITICAL(&s_state_spinlock);
        if (!s_usb_mount_valid) {
            s_usb_mount_tick = now;
            s_usb_mount_valid = true;
        }
        s_hid_led_report_count++;
        led_cnt = s_hid_led_report_count;
        if (!s_host_os_from_helper) {
            /*
             * 仅高置信度识别 Windows：
             *   1) NumLock LED 置位（macOS 永不置位 NumLock bit0）；
             *   2) 挂载后 HOST_OS_DETECT_SETTLE_MS 内主机主动下发初始 LED 报告（排除 Mac 上用户稍后按 CapsLock）。
             */
            bool early_init_led = s_usb_mount_valid &&
                                  !s_host_os_settle_logged &&
                                  ((int32_t)(now - s_usb_mount_tick) <= (int32_t)pdMS_TO_TICKS(HOST_OS_DETECT_SETTLE_MS));
            if (num_on || (early_init_led && s_detected_host_os == HOST_OS_UNKNOWN)) {
                s_detected_host_os = HOST_OS_WIN;
            }
        }
        os_snap = s_detected_host_os;
        portEXIT_CRITICAL(&s_state_spinlock);
        ESP_LOGI(TAG, "Host LED report #%lu: NumLock=%d CapsLock=%d (os=%s)",
                 (unsigned long)led_cnt,
                 num_on ? 1 : 0, caps_on ? 1 : 0,
                 host_os_label(os_snap));
    }
}

static void usb_hid_init(void)
{
    const tinyusb_config_t tusb_cfg = {
#if ENABLE_BIDIRECTIONAL_HID
        .device_descriptor = &s_bidir_device_descriptor,
#else
        .device_descriptor = NULL,
#endif
        .string_descriptor = hid_string_descriptor,
        .string_descriptor_count = sizeof(hid_string_descriptor) / sizeof(hid_string_descriptor[0]),
        .external_phy = false,
        .configuration_descriptor = hid_configuration_descriptor,
    };
    ESP_ERROR_CHECK(tinyusb_driver_install(&tusb_cfg));
#if ENABLE_BIDIRECTIONAL_HID
    ESP_LOGI(TAG, "USB HID Dual installed (VID=0x%04X PID=0x%04X usb=%s ble=%s)",
             (unsigned)BRIDGE_USB_VID, (unsigned)BRIDGE_USB_PID, s_usb_product_name, s_device_name);
#else
    ESP_LOGI(TAG, "USB HID keyboard installed (usb=%s, ble=%s)", s_usb_product_name, s_device_name);
#endif
}

/* ================= BLE（NimBLE 数据通道）================= */
static uint8_t s_own_addr_type = BLE_OWN_ADDR_PUBLIC;

static void start_advertising(void)
{
    struct ble_gap_adv_params adv_params;
    struct ble_hs_adv_fields fields;
    struct ble_hs_adv_fields response_fields;
    int rc;

    memset(&fields, 0, sizeof(fields));
    fields.flags = BLE_HS_ADV_F_DISC_GEN | BLE_HS_ADV_F_BREDR_UNSUP;
    static ble_uuid16_t uuid = BLE_UUID16_INIT(DATA_SVC_UUID);
    fields.uuids16 = &uuid;
    fields.num_uuids16 = 1;
    fields.uuids16_is_complete = 1;

    rc = ble_gap_adv_set_fields(&fields);
    if (rc != 0) { ESP_LOGE(TAG, "adv set fields failed: %d", rc); return; }

    /*
     * 广播名放进 Scan Response（上限 31 字节：2 字节头 + 最多 29 字节名），超长按 UTF-8 字符边界回退防劈裂多字节字符。
     */
    memset(&response_fields, 0, sizeof(response_fields));
    response_fields.name = (uint8_t *)s_device_name;
    size_t full_name_len = strlen(s_device_name);
    if (full_name_len > 29u) {
        size_t cut = 29u;
        while (cut > 0u && (((uint8_t)s_device_name[cut]) & 0xC0u) == 0x80u) {
            cut--;
        }
        response_fields.name_len = (uint8_t)cut;
        response_fields.name_is_complete = 0;
    } else {
        response_fields.name_len = (uint8_t)full_name_len;
        response_fields.name_is_complete = 1;
    }
    rc = ble_gap_adv_rsp_set_fields(&response_fields);
    if (rc != 0) { ESP_LOGE(TAG, "adv scan response failed: %d", rc); return; }

    memset(&adv_params, 0, sizeof(adv_params));
    adv_params.conn_mode = BLE_GAP_CONN_MODE_UND;
    adv_params.disc_mode = BLE_GAP_DISC_MODE_GEN;
    rc = ble_gap_adv_start(s_own_addr_type, NULL, BLE_HS_FOREVER, &adv_params, gap_event_cb, NULL);
    if (rc != 0) { ESP_LOGE(TAG, "adv start failed: %d", rc); }
}

static void on_sync(void)
{
    uint8_t addr_type = BLE_OWN_ADDR_PUBLIC;
    if (ble_hs_id_infer_auto(0, &addr_type) == 0) {
        s_own_addr_type = addr_type;
        ESP_LOGI(TAG, "BLE address type %d", (int)addr_type);
    }
    start_advertising();
}

static void on_reset(int reason)
{
    ESP_LOGW(TAG, "BLE reset, reason=%d", reason);
    s_conn_handle = BLE_HS_CONN_HANDLE_NONE;
    s_initial_status_pending = false;
    s_disconnect_seq++;
    if (s_rx_sem) xSemaphoreGive(s_rx_sem);
#if ENABLE_BIDIRECTIONAL_HID
    s_conn_gen++;
    s_clip_notify_en = false;
    s_clip_indicate_en = false;
    s_ind_in_flight = false;
    s_ind_status = BLE_HS_ENOTCONN;
    if (s_ind_sem) xSemaphoreGive(s_ind_sem);
#endif
}

static void host_task(void *param)
{
    nimble_port_run();
    nimble_port_freertos_deinit();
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
    s_clip_buf = (uint8_t *)heap_caps_malloc(CLIP_MAX_BYTES, MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT);
    if (!s_clip_buf) {
        s_clip_buf = (uint8_t *)malloc(CLIP_MAX_BYTES);
    }
    s_paste_buf = (uint8_t *)heap_caps_malloc(CLIP_MAX_BYTES, MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT);
    if (!s_paste_buf) {
        s_paste_buf = (uint8_t *)malloc(CLIP_MAX_BYTES);
    }
    s_clip_mtx = xSemaphoreCreateMutex();
    s_raw_hid_mtx = xSemaphoreCreateMutex();
    s_raw_hid_tx_done_sem = xSemaphoreCreateBinary();
    s_raw_rsp_queue = xQueueCreate(8, CLIP_USB_FRAME_SIZE);
    s_clip_tx_sem = xSemaphoreCreateBinary();
    s_ind_sem = xSemaphoreCreateBinary();
    s_paste_ack_sem = xSemaphoreCreateBinary();
    if (!s_clip_buf || !s_paste_buf || !s_clip_mtx || !s_raw_hid_mtx ||
        !s_raw_hid_tx_done_sem || !s_raw_rsp_queue ||
        !s_clip_tx_sem || !s_ind_sem || !s_paste_ack_sem) {
        ESP_LOGE(TAG, "no mem for bidirectional clipboard resources");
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
    if (xTaskCreate(data_task, "data_task", 4096, NULL, 5, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create data_task failed");
    }
    if (xTaskCreate(safety_task, "safety_task", 3072, NULL, 6, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create safety_task failed");
    }
    if (xTaskCreate(usb_keepalive_task, "usb_keepalive", 5120, NULL, 4, &s_keepalive_task) != pdPASS) {
        ESP_LOGE(TAG, "create usb_keepalive failed");
    }
#if ENABLE_BIDIRECTIONAL_HID
    if (xTaskCreate(raw_rsp_task, "raw_rsp", 3584, NULL, 5, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create raw_rsp failed");
    }
    if (xTaskCreate(clip_tx_task, "clip_tx", 4096, NULL, 5, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create clip_tx failed");
    }
#endif
    const airkey_led_status_hooks_t led_hooks = {
        .is_typing = led_hook_is_typing,
        .is_ble_connected = led_hook_is_ble_connected,
        .is_usb_mounted = led_hook_is_usb_mounted,
    };
    airkey_rgb_led_start_task(&led_hooks);

    /* 4) BLE 数据通道（NimBLE）：接收手机命令 */
    ESP_ERROR_CHECK(nimble_port_init());
    ble_svc_gap_init();
    ble_svc_gatt_init();
    ble_svc_gap_device_name_set(s_device_name);
    int rc = ble_gatts_count_cfg(s_svcs);
    if (rc != 0) { ESP_LOGE(TAG, "gatts_count_cfg: %d", rc); return; }
    rc = ble_gatts_add_svcs(s_svcs);
    if (rc != 0) { ESP_LOGE(TAG, "gatts_add_svcs: %d", rc); return; }
    /* 注意：gap_event_cb 已通过 ble_gap_adv_start() 注册为连接 GAP 回调，切勿再重复注册 ble_gap_event_listener_register，避免所有 GAP 事件（含 NOTIFY_TX Indication 确认）被触发两次 */
    ble_hs_cfg.sync_cb = on_sync;
    ble_hs_cfg.reset_cb = on_reset;
    nimble_port_freertos_init(host_task);

#if ENABLE_BIDIRECTIONAL_HID
    ESP_LOGI(TAG, "BRIDGE READY (BIDIR): %s | USB Keyboard+RawHID(0x%04X:0x%04X) + BLE(0x1234..0x1237) | buf=%u KB",
             s_device_name, (unsigned)BRIDGE_USB_VID, (unsigned)BRIDGE_USB_PID, (unsigned)(s_rb_cap / 1024));
#else
    ESP_LOGI(TAG, "BRIDGE READY: %s | USB HID out + BLE(0x1234/0x1235/0x1236) | buf=%u KB",
             s_device_name, (unsigned)(s_rb_cap / 1024));
#endif
}
