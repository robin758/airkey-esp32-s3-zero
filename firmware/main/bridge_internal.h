/*
 * Airkey ESP32-S3-Zero 内部模块共享头（仅供 firmware/main 内部编译单元使用）
 */
#ifndef AIRKEY_BRIDGE_INTERNAL_H
#define AIRKEY_BRIDGE_INTERNAL_H

#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <ctype.h>
#include <stdbool.h>
#include <stdint.h>
#include <strings.h>
#include <limits.h>

#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "freertos/semphr.h"
#include "freertos/queue.h"

#include "esp_log.h"
#include "tinyusb.h"
#include "class/hid/hid_device.h"

#include "host/ble_hs.h"
#include "host/ble_att.h"
#include "host/ble_uuid.h"
#include "host/ble_hs_mbuf.h"
#include "host/ble_gatt.h"
#include "os/os_mbuf.h"

#include "airkey_version.h"
#include "protocol_core.h"
#include "rgb_led.h"

#define TAG "AIRKEY_ZERO"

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
#if ENABLE_BIDIRECTIONAL_HID && defined(CFG_TUD_HID_EP_BUFSIZE)
_Static_assert(CFG_TUD_HID_EP_BUFSIZE >= 64u, "TinyUSB HID EP buffer must hold 64B Raw HID frames");
#endif
#ifndef BRIDGE_USB_VID
#define BRIDGE_USB_VID 0x303A
#endif
#ifndef BRIDGE_USB_PID
#define BRIDGE_USB_PID 0x4012
#endif

/* ---------- 协议 UUID（与 Airkey App 一致） ---------- */
#define DATA_SVC_UUID      0x1234
#define DATA_CMD_UUID      0x1235
#define DATA_STATUS_UUID   0x1236
#if ENABLE_BIDIRECTIONAL_HID
#define DATA_CLIP_UUID     0x1237

/* ---------- 双向剪贴板回传协议（V1 32KiB + V2 128KiB/Deflate 兼容） ---------- */
#define CLIP_V1_MAX_BYTES         (32u * 1024u)
#define CLIP_WIRE_PSRAM_BYTES     (128u * 1024u)
#define CLIP_WIRE_FALLBACK_BYTES  (32u * 1024u)
#define CLIP_MAX_BYTES            CLIP_WIRE_PSRAM_BYTES
#define CLIP_USB_FRAME_SIZE       64u
#define CLIP_USB_HEADER_SIZE      6u
#define CLIP_USB_PAYLOAD_MAX      58u
#define CLIP_RX_TIMEOUT_MS        5000u

#define CLIP_FLAG_DEFLATE         0x01u
#define PASTE_FLAG_AUTO_PASTE     0x01u
#define PASTE_FLAG_DEFLATE        0x02u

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
#define PASTE_ACK_OK_MANUAL    0x04u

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
#define CLIP_RSP_ERR_OLD_PHONE 0x08u

#define CLIP_BLE_TYPE_START    0xC1u
#define CLIP_BLE_TYPE_DATA     0xC2u
#endif

/* ---------- 缓冲与看门狗参数 ---------- */
#define RX_BUF_PSRAM_SIZE         (512 * 1024)
#define RX_BUF_FALLBACK           (32 * 1024)
#define MAX_CMD_LINE              1600
#define HOOK_RAW_MAX_BYTES        1024u
#define HOOK_CHUNK_MAX_UTF8       512u

#define WATCHDOG_POLL_MS          200u
#define USB_KEEPALIVE_INTERVAL_MS 5000u
#define STUCK_KEY_IDLE_MS         500u
#define STUCK_KEY_ACTIVE_MS       3000u

/* ---------- USB HID usage ---------- */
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

/* ---------- 宿主机系统识别常量 ---------- */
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

typedef enum {
    UNI_MODE_GBK  = 2,
    UNI_MODE_HOOK = 4,
} unicode_mode_t;

typedef struct {
    uint8_t key_down_ms;
    uint8_t key_up_ms;
    uint8_t char_gap_ms;
    uint8_t alt_pre_rel_ms;
    uint8_t alt_post_rel_ms;
} speed_profile_t;

static inline bool tick_before(TickType_t now, TickType_t deadline)
{
    return (int32_t)(now - deadline) < 0;
}

static inline const char *host_os_label(uint8_t os)
{
    if (os == HOST_OS_MAC) return "MAC";
    if (os == HOST_OS_WIN) return "WIN";
    return "UNK";
}

static inline void mark_activity(void) { airkey_rgb_led_mark_activity(); }
static inline void mark_typing_led(uint32_t duration_ms) { airkey_rgb_led_mark_typing(duration_ms); }
static inline void mark_stop_led(uint32_t duration_ms) { airkey_rgb_led_mark_stop(duration_ms); }
static inline void mark_err_led(uint32_t duration_ms) { airkey_rgb_led_mark_err(duration_ms); }
#if ENABLE_BIDIRECTIONAL_HID
static inline void mark_clip_led(uint32_t duration_ms) { airkey_rgb_led_mark_clip(duration_ms); }
#endif

/* ---------- 跨模块共享状态（定义于 bridge.c） ---------- */
extern char s_serial_str[32];
extern char s_device_name[64];
extern char s_usb_product_name[64];

extern portMUX_TYPE s_state_spinlock;
extern TaskHandle_t s_keepalive_task;

extern volatile uint16_t s_conn_handle;
extern volatile uint32_t s_disconnect_seq;
extern volatile uint32_t s_stop_seq;
extern volatile uint32_t s_usb_umount_seq;
extern volatile bool s_initial_status_pending;

extern volatile uint8_t s_unicode_mode;
extern volatile uint8_t s_speed;
extern volatile bool s_ascii_alt_in_gbk;
extern volatile bool s_key_rolling;
extern uint8_t s_prev_ascii_usage;
extern uint8_t s_prev_ascii_mod;
extern bool s_ascii_key_held;

extern volatile bool s_num_lock_on;
extern volatile bool s_num_lock_known;
extern volatile bool s_num_lock_unknown_warned;
extern volatile bool s_num_lock_toggle_failed;
extern volatile bool s_caps_lock_on;
extern volatile bool s_caps_lock_known;
extern volatile bool s_last_was_alt_combo;

extern volatile uint8_t s_detected_host_os;
extern volatile bool s_host_os_from_helper;
extern volatile bool s_host_os_settle_logged;
extern volatile uint32_t s_hid_led_report_count;
extern volatile bool s_hid_set_idle_seen;
extern volatile uint8_t s_hid_set_idle_rate;
extern volatile bool s_usb_mount_valid;
extern volatile TickType_t s_usb_mount_tick;

extern volatile bool s_hid_failed;
extern volatile bool s_stop_requested;
extern volatile bool s_typing_active;

extern SemaphoreHandle_t s_hid_mtx;
extern SemaphoreHandle_t s_hid_tx_done_sem;
extern volatile bool s_key_down;
extern volatile TickType_t s_key_down_since;

extern airkey_rb_t s_rb_core;
extern uint8_t *s_rb;
extern size_t s_rb_cap;
extern SemaphoreHandle_t s_rb_mtx;
extern SemaphoreHandle_t s_rx_sem;
extern volatile bool s_rx_at_line_start;

#if ENABLE_BIDIRECTIONAL_HID
extern uint16_t s_clip_val_handle;
extern volatile bool s_clip_notify_en;
extern volatile bool s_clip_indicate_en;
extern volatile bool s_phone_clip_v2;
extern volatile bool s_pc_helper_has_lease;
extern volatile uint8_t s_pc_helper_os;
extern volatile bool s_pc_helper_v2;
extern volatile TickType_t s_pc_helper_expire_tick;
extern volatile uint32_t s_conn_gen;

extern SemaphoreHandle_t s_raw_hid_tx_done_sem;
extern SemaphoreHandle_t s_ind_sem;
extern volatile int s_ind_status;
extern volatile bool s_ind_in_flight;
#endif

/* ---------- bridge.c 导出 ---------- */
void trigger_emergency_stop(const char *why);
void reset_host_os_detection(void);

/* ---------- nvs_prefs.c 导出 ---------- */
void nvs_mark_prefs_dirty(void);
void nvs_load_prefs(void);
void nvs_save_prefs(void);
void nvs_prefs_maybe_flush(void);

/* ---------- ble_gatt.c 导出 ---------- */
size_t rb_push(const uint8_t *data, size_t len);
size_t rb_pop_bulk(uint8_t *out, size_t max_len);
bool rb_is_at_line_start(void);
void rb_set_line_start(bool v);

uint16_t cur_notify_max_payload(void);
void notify_status(const char *msg);
void notify_status_paced(const char *msg);
void notify_caps_paced(void);
void notify_numlock_unknown(void);
void notify_debug_chunked(const char *dbuf);
void notify_usb_state(void);
void notify_host_os_state(void);
bool ble_gatt_init(void);

/* ---------- usb_keyboard.c 导出 ---------- */
const speed_profile_t *cur_speed_profile(void);
bool hid_send_report_ex(uint8_t modifier, const uint8_t *keycode, uint32_t max_wait_ms);
bool hid_send_report(uint8_t modifier, const uint8_t *keycode);
void hid_press(uint8_t modifier, uint8_t usage);
void hid_press_ascii(uint8_t modifier, uint8_t usage);
void flush_ascii_rollover(void);
bool ascii_to_hid(char ch, uint8_t *mod, uint8_t *usage);
uint8_t key_from_name(const char *name);
uint8_t modifiers_from_string(const char *name);
void wait_after_alt_before_plain(void);
void wait_after_alt_before_plain_for(uint8_t next_usage);
void send_hook_raw_frame(const uint8_t *body, size_t len);
void handle_hook_b64(const char *b64);
void type_codepoint(uint32_t cp);
void handle_text(const char *payload);
void handle_text_escaped(const char *payload);
void usb_hid_init(void);
#if ENABLE_BIDIRECTIONAL_HID
bool hid_press_paste(uint8_t mod);
#endif

/* ---------- raw_hid_clip.c 导出 ---------- */
#if ENABLE_BIDIRECTIONAL_HID
bool raw_hid_clip_init(void);
void raw_hid_clip_start_tasks(void);
size_t raw_hid_clip_max_wire_bytes(void);
void pc_helper_snapshot(bool *online, uint8_t *os);
void pc_helper_snapshot_ex(bool *online, uint8_t *os, bool *v2);
void pc_helper_clear_lease(void);
void raw_rsp_queue_reset(void);
void paste_wakeup_ack_on_stop(void);
void clip_clear_rx_on_usb_reset(void);
void clip_check_rx_timeout(void);
void notify_paste_state(void);
void notify_paste_state_paced(void);
void clip_handle_usb_frame(const uint8_t *raw, uint16_t len);
void paste_reset_rx(void);
void handle_clip_cap(const char *arg);
void handle_paste_begin(const char *arg);
void handle_paste_b64(const char *arg);
void handle_paste_end(void);
int gatt_clip_access(uint16_t conn_handle, uint16_t attr_handle,
                     struct ble_gatt_access_ctxt *ctxt, void *arg);
#endif

#endif /* AIRKEY_BRIDGE_INTERNAL_H */
