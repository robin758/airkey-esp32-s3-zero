/*
 * CareKey ESP32-S3-Zero 蓝牙转 USB HID 键盘桥接固件
 *
 * 手机 <-> 板子 BLE GATT 数据通道（兼容 CareKey Lite 与 CareKey Clinical 双 App）：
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

#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "freertos/semphr.h"

#include "esp_log.h"
#include "esp_heap_caps.h"
#include "esp_mac.h"
#include "driver/gpio.h"

#include "host/ble_hs.h"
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
#include "nvs_flash.h"
#include "gbk_table.h"

#ifndef RGB_LED_ENABLE
#define RGB_LED_ENABLE 1
#endif
#ifndef RGB_LED_GPIO
#define RGB_LED_GPIO 21
#endif
#ifndef RGB_LED_COLOR_ORDER_RGB
#define RGB_LED_COLOR_ORDER_RGB 1
#endif
#ifndef RGB_LED_BRIGHTNESS
#define RGB_LED_BRIGHTNESS 18u
#endif

#if RGB_LED_ENABLE
#include "led_strip.h"
#endif

static const char *TAG = "CAREKEY_ZERO";

#ifndef BRIDGE_DEVICE_NAME
#define BRIDGE_DEVICE_NAME "ESP32蓝牙键盘终端"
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
#ifndef DEFAULT_HEX_MODE_FOR_MACOS
#define DEFAULT_HEX_MODE_FOR_MACOS 1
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

    /* BLE 广播名保留中文前缀以匹配 CareKey App；USB 产品名使用规整英文以提升旧版 Windows 兼容性 */
    snprintf(s_device_name, sizeof(s_device_name), "%s-%s",
             BRIDGE_DEVICE_NAME, s_serial_str);
    snprintf(s_usb_product_name, sizeof(s_usb_product_name), "%s",
             BRIDGE_USB_PRODUCT_NAME);
}

/* ---------- 协议 UUID（与 CareKey Lite / Clinical App 一致） ---------- */
#define DATA_SVC_UUID      0x1234
#define DATA_CMD_UUID      0x1235
#define DATA_STATUS_UUID   0x1236

/* ---------- 缓冲 ---------- */
#define RX_BUF_PSRAM_SIZE  (512 * 1024)   /* 2MB Quad PSRAM 中划出 512KB 环形缓冲 */
#define RX_BUF_FALLBACK    (32 * 1024)    /* PSRAM 不可用时退回内部 RAM */
#define MAX_CMD_LINE       1200

/* ---------- 打字节奏（对齐 Lite7 提速档位，按速度档缩放） ---------- */
#define T_KEY_DOWN_MS   15u
#define T_KEY_UP_MS     15u
#define T_CHAR_GAP_MS    8u
#define T_ALT_FINAL_MS  80u
#define T_MIN_MS         2u

/* ---------- 看门狗与保活参数 ---------- */
#define WATCHDOG_POLL_MS          500u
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
#define KEY_X 0x1B
#define KEY_RETURN 0x28
#define KEY_ESC 0x29
#define KEY_BACKSPACE 0x2A
#define KEY_TAB 0x2B
#define KEY_SPACE 0x2C
#define KEY_KP_ADD 0x57
#define KEY_KP_0 0x62
#define KEY_NUMLOCK 0x53

typedef enum {
    UNI_MODE_DECIMAL = 0,
    UNI_MODE_HEX = 1,
    UNI_MODE_GBK = 2,
    UNI_MODE_ALTX = 3,
} unicode_mode_t;

static uint16_t s_status_val_handle = 0;
static volatile uint16_t s_conn_handle = BLE_HS_CONN_HANDLE_NONE;
static struct ble_gap_event_listener s_gap_listener;

static void notify_status(const char *msg);
static void start_advertising(void);

static const uint32_t s_speed_scales[10] = {
    1136, 909, 727, 545, 455, 364, 295, 227, 182, 136
};

static uint8_t s_unicode_mode = UNI_MODE_ALTX;
static uint8_t s_speed = 5;
static uint32_t s_scale = 455;                 /* 与默认速度 5 档对齐 */
static volatile bool s_ascii_alt_in_gbk = (DEFAULT_ASCII_ALT_IN_GBK != 0);
static volatile bool s_hex_mode_for_macos = (DEFAULT_HEX_MODE_FOR_MACOS != 0);

static volatile bool s_num_lock_on = false;
static volatile bool s_num_lock_known = false;
static volatile bool s_num_lock_fallback_on = false;
static volatile bool s_caps_lock_on = false;
static volatile bool s_caps_lock_known = false;

static volatile bool s_hid_failed = false;
static volatile bool s_stop_requested = false;
static volatile bool s_ble_disconnected = false;
static volatile bool s_typing_active = false;

/* HID 发送互斥锁与按键状态（仅在持有 s_hid_mtx 时读写 s_key_down / s_key_down_since） */
static SemaphoreHandle_t s_hid_mtx = NULL;
static volatile bool s_key_down = false;
static volatile TickType_t s_key_down_since = 0;

/* LED 临时脉冲提示状态 */
static volatile bool s_typing_led_active = false;
static volatile TickType_t s_typing_led_until = 0;
static volatile bool s_stop_led_active = false;
static volatile TickType_t s_stop_led_until = 0;
static volatile bool s_err_led_active = false;
static volatile TickType_t s_err_led_until = 0;

static inline bool tick_before(TickType_t now, TickType_t deadline)
{
    return (int32_t)(now - deadline) < 0;
}

static void mark_typing_led(uint32_t duration_ms)
{
    s_typing_led_until = xTaskGetTickCount() + pdMS_TO_TICKS(duration_ms);
    s_typing_led_active = true;
}

static void mark_stop_led(uint32_t duration_ms)
{
    s_stop_led_until = xTaskGetTickCount() + pdMS_TO_TICKS(duration_ms);
    s_stop_led_active = true;
}

static void mark_err_led(uint32_t duration_ms)
{
    s_err_led_until = xTaskGetTickCount() + pdMS_TO_TICKS(duration_ms);
    s_err_led_active = true;
}

/* ---------- PSRAM 环形缓冲（单生产者 BLE 回调 / 单消费者任务） ---------- */
static uint8_t *s_rb = NULL;
static size_t s_rb_cap = 0;
static volatile size_t s_rb_head = 0;
static volatile size_t s_rb_tail = 0;
static SemaphoreHandle_t s_rb_mtx = NULL;

static size_t rb_push(const uint8_t *data, size_t len)
{
    if (!s_rb || !s_rb_mtx || len == 0) return 0;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    size_t written = 0;
    while (written < len) {
        size_t next = (s_rb_head + 1) % s_rb_cap;
        if (next == s_rb_tail) break;           /* 满 */
        s_rb[s_rb_head] = data[written++];
        s_rb_head = next;
    }
    xSemaphoreGive(s_rb_mtx);
    return written;
}

static void rb_clear(void)
{
    if (!s_rb_mtx) return;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    s_rb_head = s_rb_tail = 0;
    xSemaphoreGive(s_rb_mtx);
}

static bool rb_pop(uint8_t *out)
{
    if (!s_rb || !s_rb_mtx) return false;
    bool ok = false;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    if (s_rb_head != s_rb_tail) {
        *out = s_rb[s_rb_tail];
        s_rb_tail = (s_rb_tail + 1) % s_rb_cap;
        ok = true;
    }
    xSemaphoreGive(s_rb_mtx);
    return ok;
}

/* ---------- 通知手机 ---------- */
static void notify_status(const char *msg)
{
    uint16_t conn = s_conn_handle;
    if (conn == BLE_HS_CONN_HANDLE_NONE || s_status_val_handle == 0 || !msg) return;
    struct os_mbuf *om = ble_hs_mbuf_from_flat(msg, strlen(msg));
    if (!om) return;
    int rc = ble_gatts_notify_custom(conn, s_status_val_handle, om);
    if (rc != 0) {
        ESP_LOGD(TAG, "notify failed rc=%d", rc);
    }
}

/* ---------- HID 发送与防卡键保护 ---------- */
static uint32_t scaled(uint32_t ms)
{
    uint32_t v = (ms * s_scale) / 1000u;
    uint32_t min_ms = s_speed >= 9 ? 1u : T_MIN_MS;
    return v < min_ms ? min_ms : v;
}

/*
 * 线程安全地发送一份 HID 键盘报告：
 *   - 仅在检查就绪和提交报文时短暂持有 s_hid_mtx，等待期间释放锁以免阻塞急停；
 *   - 成功按下任意键/修饰键时刷新 s_key_down_since，避免看门狗误判正在执行的 Alt 组合键；
 *   - max_wait_ms 传 0 表示单次即时尝试（适用于物理急停快速松键）。
 */
static bool hid_send_report_ex(uint8_t modifier, const uint8_t *keycode, uint32_t max_wait_ms)
{
    if (!s_hid_mtx) return false;
    bool is_release = (modifier == 0 && keycode == NULL);
    uint32_t waited = 0;

    while (1) {
        if (!is_release && s_stop_requested) {
            return false;
        }

        xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
        if (tud_hid_n_ready(0)) {
            bool ok = tud_hid_keyboard_report(HID_ITF_PROTOCOL_KEYBOARD, modifier, keycode);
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
        vTaskDelay(pdMS_TO_TICKS(10));
        waited += 10;
    }

    ESP_LOGW(TAG, "USB HID busy/suspended timeout (mount=%d susp=%d)",
             (int)tud_mounted(), (int)tud_suspended());
    mark_err_led(1500);
    return false;
}

static bool hid_send_report(uint8_t modifier, const uint8_t *keycode)
{
    return hid_send_report_ex(modifier, keycode, 15000u);
}

/* 统一急停入口（可从 BLE 回调或物理 BOOT 键任务调用，不阻塞调用方） */
static void trigger_emergency_stop(const char *why)
{
    s_stop_requested = true;
    mark_stop_led(1200);
    rb_clear();
    ESP_LOGW(TAG, "EMERGENCY STOP requested (%s)", why ? why : "manual");
}

/* ---------- 安全阀：BOOT 键（GPIO0）按下 = 紧急停止 ---------- */
#define BOOT_BTN_GPIO GPIO_NUM_0

static void safety_task(void *arg)
{
    gpio_config_t cfg = {
        .pin_bit_mask = BIT64(BOOT_BTN_GPIO),
        .mode = GPIO_MODE_INPUT,
        .pull_up_en = true,
        .pull_down_en = false,
        .intr_type = GPIO_INTR_DISABLE,
    };
    gpio_config(&cfg);
    bool prev = true;
    while (1) {
        bool now = gpio_get_level(BOOT_BTN_GPIO);
        if (prev && !now) {          /* 下降沿：按下 BOOT 键 */
            trigger_emergency_stop("BOOT button");
            /* 尽最大努力立刻先发一次松键，随后由 data_task 彻底清场并通知手机 */
            hid_send_report_ex(0, NULL, 200u);
        }
        prev = now;
        vTaskDelay(pdMS_TO_TICKS(50));
    }
}

static void hid_press(uint8_t modifier, uint8_t usage)
{
    if (s_stop_requested) {
        if (s_key_down) hid_send_report_ex(0, NULL, 500u);
        return;
    }
    uint8_t keycode[6] = {0};
    keycode[0] = usage;
    if (!hid_send_report(modifier, keycode)) {
        s_hid_failed = true;
        return;
    }
    mark_typing_led(220);
    vTaskDelay(pdMS_TO_TICKS(scaled(T_KEY_DOWN_MS)));

    if (!hid_send_report(0, NULL)) {
        s_hid_failed = true;
    }
    if (!s_stop_requested) {
        vTaskDelay(pdMS_TO_TICKS(scaled(T_KEY_UP_MS + T_CHAR_GAP_MS)));
    }
}

/*
 * USB 保活 + 防卡键看门狗 + 换机拔插检测：
 *   1. 检测 USB 断开/重连，自动重置主机 NumLock LED 记忆状态（适配换诊室电脑插拔）；
 *   2. 仅当按键异常滞留超时才释放卡键，彻底杜绝打断正常的 Alt+小键盘 汉字序列；
 *   3. 仅在空闲无按键且未在打字时每 5 秒发一次空报文保活，防 Windows 挂起 USB HID。
 */
static void usb_keepalive_task(void *arg)
{
    bool prev_mounted = false;
    TickType_t last_keepalive = xTaskGetTickCount();

    while (1) {
        bool now_mounted = tud_mounted();
        if (prev_mounted != now_mounted) {
            ESP_LOGI(TAG, "USB mount state changed: %d -> %d", (int)prev_mounted, (int)now_mounted);
            s_num_lock_known = false;
            s_num_lock_fallback_on = false;
            s_caps_lock_known = false;
            s_caps_lock_on = false;
            if (!now_mounted && s_hid_mtx) {
                xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
                s_key_down = false;
                s_key_down_since = 0;
                xSemaphoreGive(s_hid_mtx);
            }
            prev_mounted = now_mounted;
            last_keepalive = xTaskGetTickCount();
        }

        if (now_mounted && s_hid_mtx) {
            TickType_t now = xTaskGetTickCount();
            xSemaphoreTake(s_hid_mtx, portMAX_DELAY);
            if (s_key_down) {
                TickType_t held = now - s_key_down_since;
                bool idle_stuck = (!s_typing_active && held >= pdMS_TO_TICKS(STUCK_KEY_IDLE_MS));
                bool active_stuck = (held >= pdMS_TO_TICKS(STUCK_KEY_ACTIVE_MS));
                if ((idle_stuck || active_stuck) && tud_hid_n_ready(0)) {
                    if (tud_hid_keyboard_report(HID_ITF_PROTOCOL_KEYBOARD, 0, NULL)) {
                        s_key_down = false;
                        s_key_down_since = 0;
                        ESP_LOGW(TAG, "watchdog released stuck key (held=%lu ms, typing=%d)",
                                 (unsigned long)(held * portTICK_PERIOD_MS), (int)s_typing_active);
                    }
                }
            } else if (!s_typing_active &&
                       (now - last_keepalive) >= pdMS_TO_TICKS(USB_KEEPALIVE_INTERVAL_MS)) {
                if (tud_hid_n_ready(0)) {
                    tud_hid_keyboard_report(HID_ITF_PROTOCOL_KEYBOARD, 0, NULL);
                    last_keepalive = now;
                }
            }
            xSemaphoreGive(s_hid_mtx);
        }

        vTaskDelay(pdMS_TO_TICKS(WATCHDOG_POLL_MS));
    }
}

/* ---------- 板载 WS2812 RGB 状态灯（GPIO21） ---------- */
#if RGB_LED_ENABLE
static led_strip_handle_t s_led_strip = NULL;

static void rgb_led_init(void)
{
    led_strip_config_t strip_config = {
        .strip_gpio_num = RGB_LED_GPIO,
        .max_leds = 1,
        .led_model = LED_MODEL_WS2812,
        .color_component_format =
#if RGB_LED_COLOR_ORDER_RGB
            LED_STRIP_COLOR_COMPONENT_FMT_RGB,
#else
            LED_STRIP_COLOR_COMPONENT_FMT_GRB,
#endif
        .flags = {
            .invert_out = false,
        },
    };
    led_strip_rmt_config_t rmt_config = {
        .clk_src = RMT_CLK_SRC_DEFAULT,
        .resolution_hz = 10 * 1000 * 1000,
        .flags = {
            .with_dma = false,
        },
    };
    esp_err_t err = led_strip_new_rmt_device(&strip_config, &rmt_config, &s_led_strip);
    if (err != ESP_OK) {
        ESP_LOGW(TAG, "RGB LED init failed on GPIO%d (err=%d), continuing without LED",
                 RGB_LED_GPIO, (int)err);
        s_led_strip = NULL;
        return;
    }
    led_strip_clear(s_led_strip);
    ESP_LOGI(TAG, "RGB LED ready on GPIO%d (order=%s)",
             RGB_LED_GPIO, RGB_LED_COLOR_ORDER_RGB ? "RGB" : "GRB");
}

static void led_status_task(void *arg)
{
    uint8_t last_r = 255, last_g = 255, last_b = 255;
    uint32_t phase = 0;

    while (1) {
        if (s_led_strip) {
            TickType_t now = xTaskGetTickCount();
            uint8_t r = 0, g = 0, b = 0;
            const uint8_t hi = RGB_LED_BRIGHTNESS;
            const uint8_t mid = RGB_LED_BRIGHTNESS / 2u;

            if (s_stop_led_active) {
                if (tick_before(now, s_stop_led_until)) {
                    /* 急停触发：红灯快闪 */
                    if ((phase & 1u) == 0) r = hi;
                } else {
                    s_stop_led_active = false;
                }
            }
            if (!s_stop_led_active && s_err_led_active) {
                if (tick_before(now, s_err_led_until)) {
                    /* HID 异常：紫红闪烁 */
                    if ((phase & 2u) == 0) { r = hi; b = hi; }
                } else {
                    s_err_led_active = false;
                }
            }
            if (!s_stop_led_active && !s_err_led_active) {
                bool typing_now = s_typing_active;
                if (s_typing_led_active) {
                    if (tick_before(now, s_typing_led_until)) {
                        typing_now = true;
                    } else {
                        s_typing_led_active = false;
                    }
                }

                if (typing_now) {
                    /* 正在输出文字：绿灯快闪 */
                    if ((phase & 1u) == 0) g = hi;
                } else if (s_conn_handle != BLE_HS_CONN_HANDLE_NONE) {
                    /* BLE 已连接就绪：蓝青灯常亮 */
                    g = mid / 2u;
                    b = hi;
                } else if (tud_mounted()) {
                    /* USB 已挂载，等待手机连接：琥珀黄慢闪 */
                    if ((phase % 12u) < 4u) { r = hi; g = mid; }
                } else {
                    /* 仅供电未挂载 USB：暗红慢闪 */
                    if ((phase % 12u) < 3u) r = mid;
                }
            }

            if (r != last_r || g != last_g || b != last_b) {
                led_strip_set_pixel(s_led_strip, 0, r, g, b);
                led_strip_refresh(s_led_strip);
                last_r = r;
                last_g = g;
                last_b = b;
            }
        }
        phase++;
        vTaskDelay(pdMS_TO_TICKS(100));
    }
}
#endif /* RGB_LED_ENABLE */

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
    if (name[0] == 'F' && name[1] >= '1' && name[1] <= '9') {
        int n = atoi(name + 1);
        if (n >= 1 && n <= 12) return (uint8_t)(0x3A + (n - 1));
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
    if (!strcasecmp(name, "GUI") || !strcasecmp(name, "WIN") || !strcasecmp(name, "WINDOWS") || !strcasecmp(name, "LEFTGUI")) return MOD_LGUI;
    if (!strcasecmp(name, "RIGHTGUI")) return MOD_RGUI;
    return 0;
}

/* UTF-8 -> 码点；失败返回 0 并 *consumed=1 */
static uint32_t utf8_next(const uint8_t *s, size_t len, size_t *consumed)
{
    uint8_t c = s[0];
    if (c < 0x80) { *consumed = 1; return c; }
    if ((c & 0xE0) == 0xC0 && len >= 2) { *consumed = 2; return ((c & 0x1F) << 6) | (s[1] & 0x3F); }
    if ((c & 0xF0) == 0xE0 && len >= 3) { *consumed = 3; return ((c & 0x0F) << 12) | ((s[1] & 0x3F) << 6) | (s[2] & 0x3F); }
    if ((c & 0xF8) == 0xF0 && len >= 4) { *consumed = 4; return ((c & 0x07) << 18) | ((s[1] & 0x3F) << 12) | ((s[2] & 0x3F) << 6) | (s[3] & 0x3F); }
    *consumed = 1;
    return 0;
}

/* Alt+X：先打十六进制码（大写），再按 Alt+X */
static void type_altx(uint32_t codepoint)
{
    if (s_stop_requested) return;
    char hex[12];
    int n = snprintf(hex, sizeof(hex), "%X", (unsigned)codepoint);
    for (int i = 0; i < n; i++) {
        if (s_stop_requested) return;
        uint8_t mod = 0, usage = 0;
        if (ascii_to_hid(hex[i], &mod, &usage)) hid_press(mod, usage);
    }
    if (s_stop_requested) return;
    vTaskDelay(pdMS_TO_TICKS(scaled(T_CHAR_GAP_MS * 4)));
    hid_press(MOD_LALT, KEY_X);
    if (!s_stop_requested) {
        vTaskDelay(pdMS_TO_TICKS(scaled(T_ALT_FINAL_MS)));
    }
}

static uint8_t numpad_digit_key(char digit)
{
    if (digit == '0') return KEY_KP_0;
    if (digit >= '1' && digit <= '9') return (uint8_t)(0x59 + (digit - '1'));
    return 0;
}

/* 按住 Alt 输入一个键，随后只松开该键但保持 Alt 按下。 */
static bool alt_hold_key(uint8_t usage)
{
    if (s_stop_requested) return false;
    uint8_t keycode[6] = {0};
    keycode[0] = usage;
    if (!hid_send_report(MOD_LALT, keycode)) {
        s_hid_failed = true;
        return false;
    }
    mark_typing_led(250);
    vTaskDelay(pdMS_TO_TICKS(scaled(T_KEY_DOWN_MS)));
    if (!hid_send_report(MOD_LALT, NULL)) {
        s_hid_failed = true;
        return false;
    }
    if (!s_stop_requested) {
        vTaskDelay(pdMS_TO_TICKS(scaled(T_KEY_UP_MS + T_CHAR_GAP_MS)));
    }
    return true;
}

static void release_alt_after_combo(void)
{
    if (!s_stop_requested) {
        vTaskDelay(pdMS_TO_TICKS(scaled(T_ALT_FINAL_MS)));
    }
    if (!hid_send_report(0, NULL)) {
        s_hid_failed = true;
    }
    if (!s_stop_requested) {
        vTaskDelay(pdMS_TO_TICKS(scaled(T_ALT_FINAL_MS)));
    }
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
 * GBK Alt 码要求 NumLock 开启。电脑通过 HID OUT 报告回报 LED 状态；
 * 如果读到关闭状态，固件自动按一次 NumLock，并等待主机确认 LED 已开启。
 * 若首次状态未知，也按一次，再根据主机回报判断是否需要恢复为开启。
 */
static void ensure_num_lock_on(void)
{
    if (s_stop_requested) return;
    if (s_num_lock_known && s_num_lock_on) return;
    if (!s_num_lock_known && s_num_lock_fallback_on) return;
    if (!s_num_lock_known) s_num_lock_fallback_on = true;
    ESP_LOGI(TAG, "NumLock unknown/off, toggling automatically");
    hid_press(0, KEY_NUMLOCK);
    if (wait_for_num_lock_state(true, 800)) {
        ESP_LOGI(TAG, "NumLock confirmed ON");
        return;
    }
    if (s_stop_requested) return;
    if (s_num_lock_known && !s_num_lock_on) {
        hid_press(0, KEY_NUMLOCK);
        if (wait_for_num_lock_state(true, 800)) {
            ESP_LOGI(TAG, "NumLock confirmed ON after second toggle");
        } else {
            ESP_LOGW(TAG, "NumLock state did not confirm ON");
        }
    } else if (!s_num_lock_known) {
        ESP_LOGW(TAG, "Host did not report NumLock LED state");
    }
}

/* Alt + 小键盘十进制。GBK 使用不带前导 0 的机内码，Unicode 十进制使用前导 0。 */
static void type_alt_numpad_decimal(uint32_t value, bool leading_zero)
{
    if (s_stop_requested) return;
    char digits[16];
    if (leading_zero) {
        snprintf(digits, sizeof(digits), "0%u", (unsigned)value);
    } else {
        snprintf(digits, sizeof(digits), "%u", (unsigned)value);
    }
    ensure_num_lock_on();
    if (s_stop_requested) return;
    if (!hid_send_report(MOD_LALT, NULL)) {
        s_hid_failed = true;
        return;
    }
    mark_typing_led(300);
    vTaskDelay(pdMS_TO_TICKS(scaled(T_CHAR_GAP_MS)));
    for (const char *p = digits; *p; p++) {
        if (s_stop_requested) break;
        uint8_t key = numpad_digit_key(*p);
        if (!key || !alt_hold_key(key)) break;
    }
    release_alt_after_combo();
}

/* Alt + 小键盘加号 + 十六进制码点（需要 Windows EnableHexNumpad 和 NumLock）。 */
static void type_alt_hex(uint32_t codepoint)
{
    if (s_stop_requested) return;
    char digits[12];
    snprintf(digits, sizeof(digits), "%X", (unsigned)codepoint);
    ensure_num_lock_on();
    if (s_stop_requested) return;
    if (!hid_send_report(MOD_LALT, NULL)) {
        s_hid_failed = true;
        return;
    }
    mark_typing_led(300);
    vTaskDelay(pdMS_TO_TICKS(scaled(T_CHAR_GAP_MS)));
    if (alt_hold_key(KEY_KP_ADD)) {
        for (const char *p = digits; *p; p++) {
            if (s_stop_requested) break;
            uint8_t usage = 0;
            if (*p >= '0' && *p <= '9') usage = numpad_digit_key(*p);
            else if (*p >= 'A' && *p <= 'F') usage = (uint8_t)(KEY_A + (*p - 'A'));
            if (!usage || !alt_hold_key(usage)) break;
        }
    }
    release_alt_after_combo();
}

/* 主键盘区十六进制字符 -> USB HID usage（无 Shift，专供 macOS Option+4位十六进制） */
static uint8_t main_hex_key(char ch)
{
    if (ch == '0') return 0x27;
    if (ch >= '1' && ch <= '9') return (uint8_t)(0x1E + (ch - '1'));
    if (ch >= 'A' && ch <= 'F') return (uint8_t)(KEY_A + (ch - 'A'));
    if (ch >= 'a' && ch <= 'f') return (uint8_t)(KEY_A + (ch - 'a'));
    return 0;
}

static void type_macos_hex_unit(uint16_t utf16_unit)
{
    if (s_stop_requested) return;
    char digits[8];
    snprintf(digits, sizeof(digits), "%04X", (unsigned)utf16_unit);
    /* macOS Unicode 十六进制输入：按住 Option(Left Alt) + 主键盘 4 位十六进制（不按 NumLock、不加 '+'） */
    if (!hid_send_report(MOD_LALT, NULL)) {
        s_hid_failed = true;
        return;
    }
    mark_typing_led(300);
    vTaskDelay(pdMS_TO_TICKS(scaled(T_CHAR_GAP_MS)));
    for (int i = 0; i < 4; i++) {
        if (s_stop_requested) break;
        uint8_t usage = main_hex_key(digits[i]);
        if (!usage || !alt_hold_key(usage)) break;
    }
    release_alt_after_combo();
}

/* macOS Unicode 十六进制输入（支持 BMP 汉字及 UTF-16 代理对字符） */
static void type_macos_hex(uint32_t codepoint)
{
    if (s_stop_requested) return;
    if (codepoint <= 0xFFFFu) {
        type_macos_hex_unit((uint16_t)codepoint);
    } else if (codepoint <= 0x10FFFFu) {
        uint32_t v = codepoint - 0x10000u;
        uint16_t high = (uint16_t)(0xD800u + (v >> 10));
        uint16_t low  = (uint16_t)(0xDC00u + (v & 0x3FFu));
        type_macos_hex_unit(high);
        if (!s_stop_requested) {
            type_macos_hex_unit(low);
        }
    }
}

static void type_codepoint(uint32_t cp)
{
    if (cp == 0 || s_stop_requested) return;
    if (cp < 0x80) {
        if (s_unicode_mode == UNI_MODE_GBK && s_ascii_alt_in_gbk &&
            cp >= 0x21 && cp <= 0x7E) {
            /* 可选防中文输入法劫持：用 Alt + 小键盘十进制输出可见 ASCII（空格直接走 KEY_SPACE） */
            type_alt_numpad_decimal(cp, false);
            return;
        }
        uint8_t mod = 0, usage = 0;
        if (ascii_to_hid((char)cp, &mod, &usage)) {
            /* 主机 CapsLock 开启时，自动反转英文字母的 Shift，保持大小写准确且不篡改主机大写灯 */
            bool is_alpha = ((cp >= 'a' && cp <= 'z') || (cp >= 'A' && cp <= 'Z'));
            if (is_alpha && s_caps_lock_known && s_caps_lock_on) {
                mod ^= MOD_LSHIFT;
            }
            hid_press(mod, usage);
        }
        return;
    }
    if (s_unicode_mode == UNI_MODE_ALTX) {
        type_altx(cp);
    } else if (s_unicode_mode == UNI_MODE_GBK) {
        uint16_t gbk = gbk_from_unicode(cp);
        if (gbk == 0xFFFFu) {
            type_alt_numpad_decimal(cp, true);
        } else {
            type_alt_numpad_decimal(gbk, false);
        }
    } else if (s_unicode_mode == UNI_MODE_HEX) {
        if (s_hex_mode_for_macos) {
            type_macos_hex(cp);
        } else {
            type_alt_hex(cp);
        }
    } else if (s_unicode_mode == UNI_MODE_DECIMAL) {
        type_alt_numpad_decimal(cp, true);
    } else {
        notify_status("ERR:UNI_MODE_NOT_READY");
    }
}

static void handle_text(const char *payload)
{
    const uint8_t *p = (const uint8_t *)payload;
    size_t remain = strlen(payload);
    while (remain > 0) {
        if (s_stop_requested) break;
        size_t used = 0;
        uint32_t cp = utf8_next(p, remain, &used);
        type_codepoint(cp);
        p += used;
        remain -= used;
    }
}

static void trim_trailing_spaces(char *s)
{
    size_t n = strlen(s);
    while (n > 0 && (s[n - 1] == ' ' || s[n - 1] == '\t')) {
        s[--n] = 0;
    }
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
    } else if (!strcasecmp(cmd, "KEY")) {
        trim_trailing_spaces(arg);
        uint8_t usage = key_from_name(arg);
        if (!usage) { notify_status("ERR:INVALID_KEY"); return; }
        s_hid_failed = false;
        s_typing_active = true;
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
        char *tok = strtok(buf, "+");
        while (tok) {
            char *nxt = strtok(NULL, "+");
            if (nxt == NULL) { last = tok; break; }
            mod |= modifiers_from_string(tok);
            tok = nxt;
        }
        uint8_t usage = last ? key_from_name(last) : 0;
        if (!usage && last && strlen(last) == 1) {
            uint8_t m = 0;
            ascii_to_hid(last[0], &m, &usage);
            mod |= m;
        }
        if (!usage) { notify_status("ERR:INVALID_KEY"); return; }
        s_hid_failed = false;
        s_typing_active = true;
        hid_press(mod, usage);
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "UNI")) {
        trim_trailing_spaces(arg);
        uint32_t cp = (uint32_t)strtoul(arg, NULL, 0);
        if (cp == 0 || cp > 0x10FFFF) { notify_status("ERR:INVALID_CODEPOINT"); return; }
        s_hid_failed = false;
        s_typing_active = true;
        type_codepoint(cp);
        s_typing_active = false;
        if (!s_stop_requested) {
            notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
        }
    } else if (!strcasecmp(cmd, "UMOD")) {
        trim_trailing_spaces(arg);
        int mode = atoi(arg);
        if (mode < 0 || mode > 3) { notify_status("ERR:INVALID_MODE"); return; }
        s_unicode_mode = (uint8_t)mode;
        notify_status("OK");
    } else if (!strcasecmp(cmd, "SPEED")) {
        trim_trailing_spaces(arg);
        int level = atoi(arg);
        if (level < 1 || level > 10) { notify_status("ERR:INVALID_SPEED"); return; }
        s_speed = (uint8_t)level;
        s_scale = s_speed_scales[level - 1];
        notify_status("OK");
    } else if (!strcasecmp(cmd, "ASCII_ALT")) {
        trim_trailing_spaces(arg);
        int enabled = atoi(arg);
        if (enabled != 0 && enabled != 1) { notify_status("ERR:INVALID_ARG"); return; }
        s_ascii_alt_in_gbk = (enabled == 1);
        notify_status("OK");
    } else if (!strcasecmp(cmd, "MAC_HEX")) {
        trim_trailing_spaces(arg);
        int enabled = atoi(arg);
        if (enabled != 0 && enabled != 1) { notify_status("ERR:INVALID_ARG"); return; }
        s_hex_mode_for_macos = (enabled == 1);
        notify_status("OK");
    } else if (!strcasecmp(cmd, "DEBUG")) {
        char dbuf[160];
        snprintf(dbuf, sizeof(dbuf),
                 "DBG:mount=%d susp=%d ready=%d hidrdy=%d umod=%u spd=%u nl=%d/%d cl=%d/%d aalt=%d mhex=%d sn=%s",
                 (int)tud_mounted(), (int)tud_suspended(), (int)tud_ready(),
                 (int)tud_hid_n_ready(0), (unsigned)s_unicode_mode, (unsigned)s_speed,
                 (int)s_num_lock_known, (int)s_num_lock_on,
                 (int)s_caps_lock_known, (int)s_caps_lock_on,
                 (int)s_ascii_alt_in_gbk, (int)s_hex_mode_for_macos, s_serial_str);
        notify_status(dbuf);
    } else if (!strcasecmp(cmd, "STOP")) {
        trigger_emergency_stop("STOP command");
    } else {
        notify_status("ERR:INVALID_CMD");
    }
}

/* ---------- 消费者任务：从 PSRAM 缓冲取命令并执行 ---------- */
static void data_task(void *arg)
{
    static char line[MAX_CMD_LINE];
    size_t len = 0;
    ESP_LOGI(TAG, "data task started, ring buffer %u bytes", (unsigned)s_rb_cap);
    while (1) {
        if (s_stop_requested) {
            len = 0;                 /* 清掉可能残留的半条未完成命令 */
            rb_clear();
            s_typing_active = false;
            s_stop_requested = false;
            s_ble_disconnected = false;
            hid_send_report_ex(0, NULL, 1000u);
            notify_status("OK:STOPPED");
            ESP_LOGI(TAG, "STOP consumed: output interrupted, line & ring buffer cleared");
            continue;
        }
        uint8_t ch;
        if (!rb_pop(&ch)) {
            /* 蓝牙断开且环形缓冲已读空时，丢弃末尾未以换行结束的断包残片，防止污染下次重连 */
            if (s_ble_disconnected) {
                if (len > 0) {
                    ESP_LOGW(TAG, "BLE disconnect cleanup: discarded incomplete fragment (%u bytes)",
                             (unsigned)len);
                    len = 0;
                }
                if (s_key_down) {
                    hid_send_report_ex(0, NULL, 500u);
                }
                s_ble_disconnected = false;
            }
            vTaskDelay(pdMS_TO_TICKS(20));
            continue;
        }
        if (ch == '\n' || ch == '\r') {
            if (len > 0) {
                line[len] = 0;
                handle_command(line);
                len = 0;
            }
            continue;
        }
        if (len < sizeof(line) - 1) {
            line[len++] = (char)ch;
        } else {
            len = 0;
            notify_status("ERR:TEXT_TOO_LARGE");
        }
    }
}

/* ---------- BLE GATT ---------- */
static bool contains_stop_command(const uint8_t *data, size_t len)
{
    for (size_t i = 0; i + 4 <= len; i++) {
        if (data[i] != 'S' || data[i + 1] != 'T' ||
            data[i + 2] != 'O' || data[i + 3] != 'P') {
            continue;
        }
        bool starts_token = i == 0 || data[i - 1] == '\n' || data[i - 1] == '\r';
        bool ends_token = i + 4 == len ||
            data[i + 4] == '\n' || data[i + 4] == '\r';
        if (starts_token && ends_token) return true;
    }
    return false;
}

static int gatt_cmd_access(uint16_t conn_handle, uint16_t attr_handle,
                           struct ble_gatt_access_ctxt *ctxt, void *arg)
{
    if (ctxt->op != BLE_GATT_ACCESS_OP_WRITE_CHR) return BLE_ATT_ERR_UNLIKELY;
    uint16_t len = OS_MBUF_PKTLEN(ctxt->om);
    if (len == 0) return 0;
    uint8_t tmp[512];
    uint16_t to_copy = len > sizeof(tmp) ? sizeof(tmp) : len;
    uint16_t copied = 0;
    int rc = ble_hs_mbuf_to_flat(ctxt->om, tmp, to_copy, &copied);
    if (rc != 0) return BLE_ATT_ERR_UNLIKELY;
    s_conn_handle = conn_handle;
    if (contains_stop_command(tmp, copied)) {
        trigger_emergency_stop("BLE STOP");
        return 0;
    }
    size_t written = rb_push(tmp, copied);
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
            { 0 }
        },
    },
    { 0 }
};

static int gap_event_cb(struct ble_gap_event *event, void *arg)
{
    switch (event->type) {
    case BLE_GAP_EVENT_CONNECT:
        ESP_LOGI(TAG, "BLE connect status=%d handle=%d", event->connect.status, event->connect.conn_handle);
        if (event->connect.status == 0) {
            s_conn_handle = event->connect.conn_handle;
            s_ble_disconnected = false;
        } else {
            start_advertising();
        }
        break;
    case BLE_GAP_EVENT_DISCONNECT:
        if (event->disconnect.conn.conn_handle == s_conn_handle) {
            s_conn_handle = BLE_HS_CONN_HANDLE_NONE;
        }
        s_ble_disconnected = true;
        ESP_LOGI(TAG, "BLE disconnect reason=%d", event->disconnect.reason);
        start_advertising();
        break;
    case BLE_GAP_EVENT_SUBSCRIBE:
        if (event->subscribe.attr_handle == s_status_val_handle && event->subscribe.cur_notify) {
            s_conn_handle = event->subscribe.conn_handle;
            notify_status("STATUS:READY");
            ESP_LOGI(TAG, "phone subscribed status char, handle=%d", s_conn_handle);
        }
        break;
    default:
        break;
    }
    return 0;
}

/* ================= USB HID（TinyUSB）================= */
#define TUSB_DESC_TOTAL_LEN (TUD_CONFIG_DESC_LEN + TUD_HID_DESC_LEN)

static const uint8_t hid_report_descriptor[] = {
    TUD_HID_REPORT_DESC_KEYBOARD(HID_REPORT_ID(1))
};

static const char *hid_string_descriptor[5] = {
    (char[]){0x09, 0x04},              /* 语言：en-US */
    BRIDGE_USB_MANUFACTURER,           /* 厂商（规整英文） */
    s_usb_product_name,                /* 产品名（规整英文，避免旧版 Windows 中文乱码） */
    s_serial_str,                      /* 唯一序列号（默认取 BLE MAC 后 4 位） */
    "HID Keyboard",                    /* HID 接口 */
};

static const uint8_t hid_configuration_descriptor[] = {
    TUD_CONFIG_DESCRIPTOR(1, 1, 0, TUSB_DESC_TOTAL_LEN, TUSB_DESC_CONFIG_ATT_REMOTE_WAKEUP, 100),
    TUD_HID_DESCRIPTOR(0, 4, false, sizeof(hid_report_descriptor), 0x81, 16, 10),
};

uint8_t const *tud_hid_descriptor_report_cb(uint8_t instance) { return hid_report_descriptor; }
uint16_t tud_hid_get_report_cb(uint8_t instance, uint8_t report_id, hid_report_type_t report_type,
                               uint8_t *buffer, uint16_t reqlen) { return 0; }
void tud_hid_set_report_cb(uint8_t instance, uint8_t report_id, hid_report_type_t report_type,
                           uint8_t const *buffer, uint16_t bufsize)
{
    if (report_type == HID_REPORT_TYPE_OUTPUT && buffer && bufsize > 0) {
        s_num_lock_on = (buffer[0] & 0x01u) != 0;
        s_num_lock_known = true;
        s_caps_lock_on = (buffer[0] & 0x02u) != 0;
        s_caps_lock_known = true;
        ESP_LOGI(TAG, "Host LED report: NumLock=%d CapsLock=%d",
                 s_num_lock_on ? 1 : 0, s_caps_lock_on ? 1 : 0);
    }
}

static void usb_hid_init(void)
{
    const tinyusb_config_t tusb_cfg = {
        .device_descriptor = NULL,
        .string_descriptor = hid_string_descriptor,
        .string_descriptor_count = sizeof(hid_string_descriptor) / sizeof(hid_string_descriptor[0]),
        .external_phy = false,
        .configuration_descriptor = hid_configuration_descriptor,
    };
    ESP_ERROR_CHECK(tinyusb_driver_install(&tusb_cfg));
    ESP_LOGI(TAG, "USB HID keyboard installed (usb=%s, ble=%s)", s_usb_product_name, s_device_name);
}

/* ================= BLE（NimBLE 数据通道）================= */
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
     * 中文广播名占 28 UTF-8 字节，放进 Scan Response（上限 31 字节：2 字节头 + 28 字节名 = 30 字节）。
     */
    memset(&response_fields, 0, sizeof(response_fields));
    response_fields.name = (uint8_t *)s_device_name;
    response_fields.name_len = strlen(s_device_name);
    if (response_fields.name_len > 29) {
        response_fields.name_len = 29;
        response_fields.name_is_complete = 0;
    } else {
        response_fields.name_is_complete = 1;
    }
    rc = ble_gap_adv_rsp_set_fields(&response_fields);
    if (rc != 0) { ESP_LOGE(TAG, "adv scan response failed: %d", rc); return; }

    memset(&adv_params, 0, sizeof(adv_params));
    adv_params.conn_mode = BLE_GAP_CONN_MODE_UND;
    adv_params.disc_mode = BLE_GAP_DISC_MODE_GEN;
    rc = ble_gap_adv_start(BLE_OWN_ADDR_PUBLIC, NULL, BLE_HS_FOREVER, &adv_params, gap_event_cb, NULL);
    if (rc != 0) { ESP_LOGE(TAG, "adv start failed: %d", rc); }
}

static void on_sync(void)
{
    uint8_t addr_type = 0;
    if (ble_hs_id_infer_auto(0, &addr_type) == 0) {
        ESP_LOGI(TAG, "BLE address type %d", addr_type);
    }
    start_advertising();
}

static void on_reset(int reason)
{
    ESP_LOGW(TAG, "BLE reset, reason=%d", reason);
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

    s_hid_mtx = xSemaphoreCreateMutex();
    if (!s_hid_mtx) { ESP_LOGE(TAG, "no mem for HID mutex"); return; }

#if RGB_LED_ENABLE
    rgb_led_init();
#endif

    /* 1) USB HID 键盘：输出到电脑 */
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
    s_rb_mtx = xSemaphoreCreateMutex();
    if (!s_rb_mtx) { ESP_LOGE(TAG, "no mem for ring mutex"); return; }

    /* 3) BLE 数据通道（NimBLE）：接收手机命令 */
    ESP_ERROR_CHECK(nimble_port_init());
    ble_svc_gap_init();
    ble_svc_gatt_init();
    ble_svc_gap_device_name_set(s_device_name);
    int rc = ble_gatts_count_cfg(s_svcs);
    if (rc != 0) { ESP_LOGE(TAG, "gatts_count_cfg: %d", rc); }
    rc = ble_gatts_add_svcs(s_svcs);
    if (rc != 0) { ESP_LOGE(TAG, "gatts_add_svcs: %d", rc); }
    ble_gap_event_listener_register(&s_gap_listener, gap_event_cb, NULL);
    ble_hs_cfg.sync_cb = on_sync;
    ble_hs_cfg.reset_cb = on_reset;
    nimble_port_freertos_init(host_task);

    /* 4) 命令解析 + 急停 + 保活 + 状态灯任务 */
    xTaskCreate(data_task, "data_task", 4096, NULL, 5, NULL);
    xTaskCreate(safety_task, "safety_task", 3072, NULL, 6, NULL);
    xTaskCreate(usb_keepalive_task, "usb_keepalive", 3072, NULL, 4, NULL);
#if RGB_LED_ENABLE
    if (s_led_strip) {
        xTaskCreate(led_status_task, "led_status", 3072, NULL, 3, NULL);
    }
#endif

    ESP_LOGI(TAG, "BRIDGE READY: %s | USB HID out + BLE(0x1234/0x1235/0x1236) | buf=%u KB",
             s_device_name, (unsigned)(s_rb_cap / 1024));
}
