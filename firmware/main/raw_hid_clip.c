/*
 * 双向 Vendor Raw HID（接口 1，64B）剪贴板回传（0xCA -> BLE 0x1237）与手机->电脑瞬发粘贴（PASTE_B64 -> 0xCC）模块
 */
#include "bridge_internal.h"

#if ENABLE_BIDIRECTIONAL_HID
#include "esp_heap_caps.h"

typedef enum {
    CLIP_STATE_IDLE = 0,
    CLIP_STATE_RECEIVING = 1,
    CLIP_STATE_SENDING_BLE = 2,
    CLIP_STATE_STREAMING = 3,
} clip_state_t;

/* 跨模块引用（ble_gatt.c / usb_keyboard.c） */
uint16_t s_clip_val_handle = 0;
volatile bool s_clip_notify_en = false;
volatile bool s_clip_indicate_en = false;
volatile bool s_phone_clip_v2 = false;
volatile bool s_pc_helper_has_lease = false;
volatile uint8_t s_pc_helper_os = PC_HELPER_OS_UNKNOWN;
volatile bool s_pc_helper_v2 = false;
volatile TickType_t s_pc_helper_expire_tick = 0;
volatile uint32_t s_conn_gen = 0;

SemaphoreHandle_t s_raw_hid_tx_done_sem = NULL;
SemaphoreHandle_t s_ind_sem = NULL;
volatile int s_ind_status = 0;
volatile bool s_ind_in_flight = false;

static uint8_t *s_clip_buf = NULL;
static size_t s_clip_cap = 0;
static uint8_t *s_paste_buf = NULL;
static size_t s_paste_cap = 0;
static SemaphoreHandle_t s_clip_mtx = NULL;
static SemaphoreHandle_t s_raw_hid_mtx = NULL;
static QueueHandle_t s_raw_rsp_queue = NULL;
static SemaphoreHandle_t s_clip_tx_sem = NULL;
static SemaphoreHandle_t s_clip_data_sem = NULL;
static SemaphoreHandle_t s_paste_ack_sem = NULL;

/* 手机 -> 板子 -> PC 瞬发粘贴状态（单消费者 data_task 写入，USB 回调回报 PASTE_ACK） */
static bool s_paste_receiving = false;
static uint32_t s_paste_expected_len = 0;
static uint16_t s_paste_expected_crc = 0;
static uint8_t s_paste_flags = 0;
static uint32_t s_paste_len = 0;
static uint8_t s_paste_err = 0;
static uint8_t s_paste_msg_seq = 0;
static volatile uint8_t s_paste_active_msg_id = 0;
static volatile uint8_t s_paste_ack_status = 0xFFu;

static clip_state_t s_clip_state = CLIP_STATE_IDLE;
static uint8_t s_clip_msg_id = 0;
static uint8_t s_clip_bad_state_msg_id = 0xFFu;
static uint8_t s_clip_flags = 0;
static uint32_t s_clip_total_len = 0;
static airkey_clip_rx_map_t s_clip_rx_map;
static uint16_t s_clip_expected_crc = 0;
static TickType_t s_clip_last_rx_tick = 0;
/* USB->BLE 流式流水线共享进度（由 s_state_spinlock 保护发布，消除大锁争用） */
static volatile uint32_t s_clip_stream_rx_len = 0;
static volatile uint32_t s_clip_stream_next_wake = 0;
static volatile bool s_clip_stream_usb_done = false;
static volatile bool s_clip_stream_abort = false;
static volatile uint8_t s_clip_stream_abort_rsp = 0;
static volatile uint16_t s_clip_stream_abort_detail = 0;

size_t raw_hid_clip_max_wire_bytes(void)
{
    return (s_clip_cap < s_paste_cap) ? s_clip_cap : s_paste_cap;
}

void pc_helper_snapshot_ex(bool *online, uint8_t *os, bool *v2)
{
    bool mounted = tud_mounted();
    TickType_t now = xTaskGetTickCount();
    bool active = false;
    uint8_t cur_os = PC_HELPER_OS_UNKNOWN;
    bool cur_v2 = false;
    portENTER_CRITICAL(&s_state_spinlock);
    if (s_pc_helper_has_lease) {
        if (mounted && tick_before(now, s_pc_helper_expire_tick)) {
            active = true;
            cur_os = s_pc_helper_os;
            cur_v2 = s_pc_helper_v2;
        } else if (!tick_before(now, s_pc_helper_expire_tick)) {
            /* 到期立即清除租约标志，彻底杜绝 24.85 天 tick 回绕后旧租约死灰复燃 */
            s_pc_helper_has_lease = false;
            s_pc_helper_os = PC_HELPER_OS_UNKNOWN;
            s_pc_helper_v2 = false;
            s_pc_helper_expire_tick = 0;
        }
    }
    portEXIT_CRITICAL(&s_state_spinlock);
    if (online) *online = active;
    if (os) *os = cur_os;
    if (v2) *v2 = cur_v2;
}

void pc_helper_snapshot(bool *online, uint8_t *os)
{
    pc_helper_snapshot_ex(online, os, NULL);
}

void pc_helper_clear_lease(void)
{
    portENTER_CRITICAL(&s_state_spinlock);
    s_pc_helper_has_lease = false;
    s_pc_helper_os = PC_HELPER_OS_UNKNOWN;
    s_pc_helper_v2 = false;
    s_pc_helper_expire_tick = 0;
    portEXIT_CRITICAL(&s_state_spinlock);
}

void raw_rsp_queue_reset(void)
{
    if (s_raw_rsp_queue) {
        xQueueReset(s_raw_rsp_queue);
    }
}

void paste_wakeup_ack_on_stop(void)
{
    if (s_paste_ack_sem) {
        xSemaphoreGive(s_paste_ack_sem);
    }
}

void clip_clear_rx_on_usb_reset(void)
{
    if (!s_clip_mtx) return;
    if (xSemaphoreTake(s_clip_mtx, pdMS_TO_TICKS(50)) != pdTRUE) return;
    if (s_clip_state == CLIP_STATE_RECEIVING) {
        if (s_clip_buf && s_clip_total_len > 0 && s_clip_total_len <= s_clip_cap) {
            airkey_secure_zero(s_clip_buf, s_clip_total_len);
        }
        s_clip_state = CLIP_STATE_IDLE;
        s_clip_total_len = 0;
        memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
    } else if (s_clip_state == CLIP_STATE_STREAMING) {
        /* 流式发送期间不直接擦除缓冲区，通知 clip_tx_task 退出后统一安全清零并复位状态 */
        portENTER_CRITICAL(&s_state_spinlock);
        s_clip_stream_abort = true;
        s_clip_stream_abort_rsp = 0;
        portEXIT_CRITICAL(&s_state_spinlock);
        if (s_clip_data_sem) xSemaphoreGive(s_clip_data_sem);
    }
    xSemaphoreGive(s_clip_mtx);
}

void clip_check_rx_timeout(void)
{
    if (!s_clip_mtx) return;
    if (xSemaphoreTake(s_clip_mtx, 0) != pdTRUE) return;
    if (s_clip_state == CLIP_STATE_RECEIVING &&
        (int32_t)(xTaskGetTickCount() - s_clip_last_rx_tick) >= (int32_t)pdMS_TO_TICKS(CLIP_RX_TIMEOUT_MS)) {
        uint32_t zero_len = (s_clip_total_len <= s_clip_cap) ? s_clip_total_len : s_clip_cap;
        if (s_clip_buf && zero_len > 0) {
            airkey_secure_zero(s_clip_buf, zero_len);
        }
        ESP_LOGW(TAG, "Clipboard RX timed out (%u/%u frames partial zeroed)",
                 (unsigned)s_clip_rx_map.received_frames, (unsigned)s_clip_rx_map.total_frames);
        s_clip_state = CLIP_STATE_IDLE;
        s_clip_total_len = 0;
        memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
    } else if (s_clip_state == CLIP_STATE_STREAMING &&
               !s_clip_stream_usb_done &&
               (int32_t)(xTaskGetTickCount() - s_clip_last_rx_tick) >= (int32_t)pdMS_TO_TICKS(CLIP_RX_TIMEOUT_MS)) {
        uint32_t contig_got = s_clip_rx_map.contig_bytes;
        ESP_LOGW(TAG, "Clipboard stream RX timed out (%u/%u frames, %u/%uB contig)",
                 (unsigned)s_clip_rx_map.received_frames, (unsigned)s_clip_rx_map.total_frames,
                 (unsigned)contig_got, (unsigned)s_clip_total_len);
        portENTER_CRITICAL(&s_state_spinlock);
        s_clip_stream_abort = true;
        s_clip_stream_abort_rsp = CLIP_RSP_ERR_SEQ;
        s_clip_stream_abort_detail = (uint16_t)(contig_got & 0xFFFFu);
        portEXIT_CRITICAL(&s_state_spinlock);
        if (s_clip_data_sem) xSemaphoreGive(s_clip_data_sem);
    }
    xSemaphoreGive(s_clip_mtx);
}

static bool pc_helper_is_online(void)
{
    bool online = false;
    pc_helper_snapshot(&online, NULL);
    return online;
}

static const char *paste_state_msg(bool online, uint8_t os, bool v2)
{
    if (!online) return "STATUS:PASTE=0";
    if (v2) {
        if (os == PC_HELPER_OS_MAC) return "STATUS:PASTE=1,OS=MAC,V=2";
        if (os == PC_HELPER_OS_WIN) return "STATUS:PASTE=1,OS=WIN,V=2";
        return "STATUS:PASTE=1,V=2";
    }
    if (os == PC_HELPER_OS_MAC) return "STATUS:PASTE=1,OS=MAC";
    if (os == PC_HELPER_OS_WIN) return "STATUS:PASTE=1,OS=WIN";
    return "STATUS:PASTE=1";
}

void notify_paste_state(void)
{
    /* notify_paste_state 仅由 usb_keepalive_task 调用，低 MTU 拆包直接复用节拍化补发避免丢包 */
    notify_paste_state_paced();
}

void notify_paste_state_paced(void)
{
    bool online = false;
    uint8_t os = PC_HELPER_OS_UNKNOWN;
    bool v2 = false;
    pc_helper_snapshot_ex(&online, &os, &v2);
    const char *msg = paste_state_msg(online, os, v2);
    if (online && strlen(msg) > cur_notify_max_payload()) {
        notify_status_paced("STATUS:PASTE=1");
        if (os == PC_HELPER_OS_MAC) notify_status_paced("STATUS:OS=MAC");
        else if (os == PC_HELPER_OS_WIN) notify_status_paced("STATUS:OS=WIN");
        if (v2) notify_status_paced("STATUS:PASTE_V=2");
        return;
    }
    notify_status_paced(msg);
}

static uint8_t clip_status_flags(void)
{
    uint8_t flags = 0;
    if (s_conn_handle != BLE_HS_CONN_HANDLE_NONE) flags |= 0x01u;
    if (s_clip_notify_en || s_clip_indicate_en)   flags |= 0x02u;
    if (s_typing_active)                          flags |= 0x04u;
    if (pc_helper_is_online())                    flags |= 0x08u;
    flags |= 0x10u; /* bit4: 固件支持双向剪贴板 V2（32 位长度 + Deflate 透传） */
    if (s_phone_clip_v2)                          flags |= 0x20u; /* bit5: 手机 App 已确认支持 V2 */
    flags |= 0x40u; /* bit6: 固件支持 3 车道并行纯 HID 乱序重组 (0xFF00/0xFF01/0xFF02) */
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
        strncpy((char *)&rsp[6], text, 53u);
        rsp[59] = '\0';
    }
    /* 帧尾 4 字节统一附带 V2 元信息（'V', 0x02, cap_kb_lo, cap_kb_hi），旧脚本按 '\0' 截断 ASCII 串完全无感 */
    uint16_t cap_kb = (uint16_t)(raw_hid_clip_max_wire_bytes() / 1024u);
    rsp[60] = 0x56u; /* 'V' */
    rsp[61] = 0x02u;
    rsp[62] = (uint8_t)(cap_kb & 0xFFu);
    rsp[63] = (uint8_t)((cap_kb >> 8) & 0xFFu);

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

void clip_handle_usb_frame(const uint8_t *raw, uint16_t len)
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
        /* 4s 保活心跳不调用 mark_activity()，确保夜间 2 分钟自动息灯正常生效 */
        uint8_t os_code = (plen <= PC_HELPER_OS_MAC) ? plen : PC_HELPER_OS_UNKNOWN;
        uint16_t lease_sec = arg16;
        bool helper_v2 = (len >= 7u && raw[6] >= 2u);
        if (lease_sec == 0) {
            pc_helper_clear_lease();
        } else {
            if (lease_sec > 120u) lease_sec = 120u;
            TickType_t exp = xTaskGetTickCount() + pdMS_TO_TICKS((uint32_t)lease_sec * 1000u);
            portENTER_CRITICAL(&s_state_spinlock);
            s_pc_helper_os = os_code;
            s_pc_helper_v2 = helper_v2;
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

    mark_activity();

    if (cmd == CLIP_USB_CMD_PASTE_ACK) {
        bool wakeup = false;
        portENTER_CRITICAL(&s_state_spinlock);
        if (s_paste_active_msg_id != 0 && msg_id == s_paste_active_msg_id) {
            s_paste_ack_status = plen;
            s_paste_active_msg_id = 0;
            wakeup = true;
        }
        portEXIT_CRITICAL(&s_state_spinlock);
        if (wakeup && s_paste_ack_sem) {
            xSemaphoreGive(s_paste_ack_sem);
        }
        return;
    }

    if (cmd == CLIP_USB_CMD_CANCEL) {
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        if (s_clip_state == CLIP_STATE_RECEIVING) {
            uint32_t zero_len = (s_clip_total_len <= s_clip_cap) ? s_clip_total_len : s_clip_cap;
            if (s_clip_buf && zero_len > 0) {
                airkey_secure_zero(s_clip_buf, zero_len);
            }
            s_clip_state = CLIP_STATE_IDLE;
            s_clip_total_len = 0;
            memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
        } else if (s_clip_state == CLIP_STATE_STREAMING) {
            portENTER_CRITICAL(&s_state_spinlock);
            s_clip_stream_abort = true;
            s_clip_stream_abort_rsp = 0;
            portEXIT_CRITICAL(&s_state_spinlock);
            s_clip_bad_state_msg_id = msg_id;
            if (s_clip_data_sem) xSemaphoreGive(s_clip_data_sem);
        }
        xSemaphoreGive(s_clip_mtx);
        clip_usb_send_rsp(CLIP_RSP_ACK_OK, msg_id, 0, "CANCELLED", 0);
        return;
    }

    if (cmd == CLIP_USB_CMD_START) {
        bool phone_ready = false;
        bool use_stream_ntf = false;
        portENTER_CRITICAL(&s_state_spinlock);
        phone_ready = (s_conn_handle != BLE_HS_CONN_HANDLE_NONE) &&
                      (s_clip_notify_en || s_clip_indicate_en);
        use_stream_ntf = (s_conn_handle != BLE_HS_CONN_HANDLE_NONE) &&
                         s_clip_notify_en && !s_clip_indicate_en;
        portEXIT_CRITICAL(&s_state_spinlock);
        if (!phone_ready) {
            mark_err_led(500);
            const char *reason = (s_conn_handle == BLE_HS_CONN_HANDLE_NONE) ? "NO_BLE" : "NO_0x1237_SUB";
            clip_usb_send_rsp(CLIP_RSP_ERR_NO_PHONE, msg_id, 0, reason, 0);
            return;
        }
        uint8_t start_flags = plen;
        if ((start_flags & ~CLIP_FLAG_DEFLATE) != 0u) {
            clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, start_flags, "BAD_FLAGS", 0);
            return;
        }
        uint32_t total_len = airkey_clip_decode_usb_len32(raw, len);
        if (airkey_clip_requires_v2(total_len, start_flags, CLIP_FLAG_DEFLATE) && !s_phone_clip_v2) {
            mark_err_led(500);
            clip_usb_send_rsp(CLIP_RSP_ERR_OLD_PHONE, msg_id, CLIP_V1_MAX_BYTES, "OLD_APP", 0);
            return;
        }
        if (total_len == 0u || total_len > s_clip_cap) {
            uint16_t cap_detail = (s_clip_cap <= 0xFFFFu) ? (uint16_t)s_clip_cap : 0xFFFFu;
            clip_usb_send_rsp(CLIP_RSP_ERR_TOO_LARGE, msg_id, cap_detail, "TOO_LARGE", 0);
            return;
        }

        uint16_t start_crc = 0u;
        bool enable_stream = use_stream_ntf &&
                             airkey_clip_decode_usb_start_crc(raw, len, &start_crc);

        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        TickType_t now = xTaskGetTickCount();
        if (s_clip_state == CLIP_STATE_SENDING_BLE || s_clip_state == CLIP_STATE_STREAMING) {
            xSemaphoreGive(s_clip_mtx);
            clip_usb_send_rsp(CLIP_RSP_ERR_BUSY, msg_id, 0, "BLE_BUSY", 0);
            return;
        }
        if (s_clip_state == CLIP_STATE_RECEIVING) {
            uint32_t zero_len = (s_clip_total_len <= s_clip_cap) ? s_clip_total_len : s_clip_cap;
            if (s_clip_buf && zero_len > 0) {
                airkey_secure_zero(s_clip_buf, zero_len);
            }
            if ((int32_t)(now - s_clip_last_rx_tick) < (int32_t)pdMS_TO_TICKS(CLIP_RX_TIMEOUT_MS)) {
                ESP_LOGW(TAG, "Clipboard RX restarted by new START (old msg=%u -> new msg=%u)",
                         (unsigned)s_clip_msg_id, (unsigned)msg_id);
            }
        }
        if (!airkey_clip_rx_map_init(&s_clip_rx_map, total_len)) {
            xSemaphoreGive(s_clip_mtx);
            clip_usb_send_rsp(CLIP_RSP_ERR_TOO_LARGE, msg_id, 0, "TOO_LARGE", 0);
            return;
        }
        s_clip_msg_id = msg_id;
        s_clip_bad_state_msg_id = 0xFFu;
        s_clip_flags = start_flags;
        s_clip_total_len = total_len;
        s_clip_expected_crc = enable_stream ? start_crc : 0u;
        s_clip_last_rx_tick = now;
        if (enable_stream) {
            portENTER_CRITICAL(&s_state_spinlock);
            s_clip_stream_rx_len = 0;
            s_clip_stream_next_wake = 505u;
            s_clip_stream_usb_done = false;
            s_clip_stream_abort = false;
            s_clip_stream_abort_rsp = 0;
            s_clip_stream_abort_detail = 0;
            portEXIT_CRITICAL(&s_state_spinlock);
            if (s_clip_data_sem) xSemaphoreTake(s_clip_data_sem, 0);
            s_clip_state = CLIP_STATE_STREAMING;
        } else {
            s_clip_state = CLIP_STATE_RECEIVING;
        }
        xSemaphoreGive(s_clip_mtx);

        clip_usb_send_rsp(CLIP_RSP_ACK_OK, msg_id, (uint16_t)(total_len & 0xFFFFu), "START_OK", 0);
        if (enable_stream && s_clip_tx_sem) {
            xSemaphoreGive(s_clip_tx_sem);
        }
        return;
    }

    if (cmd == CLIP_USB_CMD_DATA) {
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        bool is_stream = (s_clip_state == CLIP_STATE_STREAMING);
        if ((!is_stream && s_clip_state != CLIP_STATE_RECEIVING) || msg_id != s_clip_msg_id) {
            bool should_notify = (s_clip_bad_state_msg_id != msg_id);
            s_clip_bad_state_msg_id = msg_id;
            xSemaphoreGive(s_clip_mtx);
            if (should_notify) {
                clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, 0, "BAD_STATE", 0);
            }
            return;
        }
        if (plen == 0u || plen > CLIP_USB_PAYLOAD_MAX ||
            (size_t)(CLIP_USB_HEADER_SIZE + plen) > len) {
            if (is_stream) {
                portENTER_CRITICAL(&s_state_spinlock);
                s_clip_stream_abort = true;
                s_clip_stream_abort_rsp = 0;
                portEXIT_CRITICAL(&s_state_spinlock);
                s_clip_bad_state_msg_id = msg_id;
                if (s_clip_data_sem) xSemaphoreGive(s_clip_data_sem);
            } else {
                uint32_t zero_len = (s_clip_total_len <= s_clip_cap) ? s_clip_total_len : s_clip_cap;
                if (s_clip_buf && zero_len > 0) {
                    airkey_secure_zero(s_clip_buf, zero_len);
                }
                s_clip_state = CLIP_STATE_IDLE;
                s_clip_total_len = 0;
                memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
                s_clip_bad_state_msg_id = msg_id;
            }
            xSemaphoreGive(s_clip_mtx);
            mark_err_led(500);
            clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, arg16, "BAD_SEQ", 0);
            return;
        }
        airkey_clip_frame_rc_t frc = airkey_clip_rx_map_place(
            &s_clip_rx_map, arg16, plen, raw + CLIP_USB_HEADER_SIZE, s_clip_buf, s_clip_cap);
        if (frc == AIRKEY_CLIP_FRAME_ERR) {
            if (is_stream) {
                portENTER_CRITICAL(&s_state_spinlock);
                s_clip_stream_abort = true;
                s_clip_stream_abort_rsp = 0; /* 本函数下方直接回 BAD_SEQ，不重复响应 */
                portEXIT_CRITICAL(&s_state_spinlock);
                s_clip_bad_state_msg_id = msg_id;
                if (s_clip_data_sem) xSemaphoreGive(s_clip_data_sem);
            } else {
                uint32_t zero_len = (s_clip_total_len <= s_clip_cap) ? s_clip_total_len : s_clip_cap;
                if (s_clip_buf && zero_len > 0) {
                    airkey_secure_zero(s_clip_buf, zero_len);
                }
                s_clip_state = CLIP_STATE_IDLE;
                s_clip_total_len = 0;
                memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
                s_clip_bad_state_msg_id = msg_id;
            }
            xSemaphoreGive(s_clip_mtx);
            mark_err_led(500);
            clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, arg16, "BAD_SEQ", 0);
            return;
        }
        s_clip_last_rx_tick = xTaskGetTickCount();
        bool wake_stream = false;
        if (is_stream && frc == AIRKEY_CLIP_FRAME_OK) {
            uint32_t rx_now = s_clip_rx_map.contig_bytes;
            portENTER_CRITICAL(&s_state_spinlock);
            s_clip_stream_rx_len = rx_now;
            if (rx_now >= s_clip_stream_next_wake || rx_now >= s_clip_total_len) {
                s_clip_stream_next_wake = rx_now + 505u;
                wake_stream = true;
            }
            portEXIT_CRITICAL(&s_state_spinlock);
        }
        xSemaphoreGive(s_clip_mtx);
        if (wake_stream && s_clip_data_sem) {
            xSemaphoreGive(s_clip_data_sem);
        }
        return;
    }

    if (cmd == CLIP_USB_CMD_END) {
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        bool is_stream = (s_clip_state == CLIP_STATE_STREAMING);
        if ((!is_stream && s_clip_state != CLIP_STATE_RECEIVING) || msg_id != s_clip_msg_id) {
            bool already_bad = (s_clip_bad_state_msg_id == msg_id);
            xSemaphoreGive(s_clip_mtx);
            if (!already_bad) {
                clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, 0, "BAD_END_STATE", 0);
            }
            return;
        }
        if (!airkey_clip_rx_map_complete(&s_clip_rx_map)) {
            uint32_t got = s_clip_rx_map.contig_bytes;
            if (is_stream) {
                portENTER_CRITICAL(&s_state_spinlock);
                s_clip_stream_abort = true;
                s_clip_stream_abort_rsp = CLIP_RSP_ERR_SEQ;
                s_clip_stream_abort_detail = (uint16_t)(got & 0xFFFFu);
                portEXIT_CRITICAL(&s_state_spinlock);
                xSemaphoreGive(s_clip_mtx);
                if (s_clip_data_sem) xSemaphoreGive(s_clip_data_sem);
            } else {
                uint32_t zero_len = (s_clip_total_len <= s_clip_cap) ? s_clip_total_len : s_clip_cap;
                if (s_clip_buf && zero_len > 0) {
                    airkey_secure_zero(s_clip_buf, zero_len);
                }
                s_clip_state = CLIP_STATE_IDLE;
                s_clip_total_len = 0;
                memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
                xSemaphoreGive(s_clip_mtx);
                mark_err_led(600);
                clip_usb_send_rsp(CLIP_RSP_ERR_SEQ, msg_id, (uint16_t)(got & 0xFFFFu), "LEN_MISMATCH", 0);
            }
            return;
        }
        if (is_stream) {
            portENTER_CRITICAL(&s_state_spinlock);
            s_clip_stream_rx_len = s_clip_rx_map.contig_bytes;
            if (arg16 != s_clip_expected_crc) {
                s_clip_stream_abort = true;
                s_clip_stream_abort_rsp = CLIP_RSP_ERR_CRC;
                s_clip_stream_abort_detail = arg16;
            } else {
                s_clip_stream_usb_done = true;
            }
            portEXIT_CRITICAL(&s_state_spinlock);
            xSemaphoreGive(s_clip_mtx);
            if (s_clip_data_sem) {
                xSemaphoreGive(s_clip_data_sem);
            }
            return;
        }
        s_clip_expected_crc = arg16;
        s_clip_state = CLIP_STATE_SENDING_BLE;
        xSemaphoreGive(s_clip_mtx);

        if (s_clip_tx_sem) {
            xSemaphoreGive(s_clip_tx_sem);
        }
        return;
    }
}

/* ---------- 手机 -> 板子 -> PC 瞬发粘贴 ---------- */
static void paste_clear_rx(bool zero_buf)
{
    if (zero_buf && s_paste_buf && s_paste_len > 0) {
        airkey_secure_zero(s_paste_buf, s_paste_len);
    }
    s_paste_receiving = false;
    s_paste_expected_len = 0;
    s_paste_expected_crc = 0;
    s_paste_flags = 0;
    s_paste_len = 0;
    s_paste_err = 0;
}

void paste_reset_rx(void)
{
    paste_clear_rx(true);
}

void handle_clip_cap(const char *arg)
{
    uint32_t ver = 0;
    if (!arg || !airkey_parse_uint_strict(arg, 10, &ver) || ver == 0u || ver > 16u) {
        notify_status("ERR:INVALID_ARG");
        return;
    }
    portENTER_CRITICAL(&s_state_spinlock);
    s_phone_clip_v2 = (ver >= 2u);
    portEXIT_CRITICAL(&s_state_spinlock);
    ESP_LOGI(TAG, "Phone clipboard capability set: v=%lu (v2=%d)",
             (unsigned long)ver, (int)s_phone_clip_v2);
    notify_status("OK");
}

void handle_paste_begin(const char *arg)
{
    paste_reset_rx();
    if (!s_paste_buf || !arg) {
        s_paste_err = 2;
        return;
    }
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
    uint32_t flags = PASTE_FLAG_AUTO_PASTE;
    if (!airkey_parse_uint_strict(tmp, 10, &total_len) ||
        !airkey_parse_uint_strict(p_crc, 16, &crc_hex) ||
        crc_hex > 0xFFFFu ||
        (p_flags && (!airkey_parse_uint_strict(p_flags, 10, &flags) ||
                     (flags & ~(uint32_t)(PASTE_FLAG_AUTO_PASTE | PASTE_FLAG_DEFLATE)) != 0u))) {
        s_paste_err = 2;
        return;
    }
    if (total_len == 0u || total_len > s_paste_cap) {
        s_paste_err = (total_len > s_paste_cap) ? 1u : 2u;
        return;
    }
    bool helper_v2 = false;
    pc_helper_snapshot_ex(NULL, NULL, &helper_v2);
    if (airkey_clip_requires_v2(total_len, (uint8_t)flags, PASTE_FLAG_DEFLATE) && !helper_v2) {
        s_paste_err = 3u;
        return;
    }
    s_paste_receiving = true;
    s_paste_expected_len = total_len;
    s_paste_expected_crc = (uint16_t)crc_hex;
    s_paste_flags = (uint8_t)flags;
    s_paste_len = 0;
    s_paste_err = 0;
}

void handle_paste_b64(const char *arg)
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
    s_paste_len += (uint32_t)decoded;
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

static bool paste_push_start_frame(uint8_t msg_id, uint8_t flags, uint32_t total_len)
{
    uint8_t frame[CLIP_USB_FRAME_SIZE];
    memset(frame, 0, sizeof(frame));
    frame[0] = PASTE_USB_MAGIC_PUSH;
    frame[1] = PASTE_PUSH_START;
    frame[2] = msg_id;
    frame[3] = flags;
    airkey_clip_encode_usb_len32(frame, sizeof(frame), total_len);
    return clip_usb_send_raw(frame, 120u, true);
}

void handle_paste_end(void)
{
    bool was_rx = s_paste_receiving;
    uint32_t total_len = s_paste_len;
    uint32_t expected_len = s_paste_expected_len;
    uint16_t expected_crc = s_paste_expected_crc;
    uint8_t flags = s_paste_flags;
    uint8_t err = s_paste_err;
    paste_clear_rx(false);

    if (!tud_mounted()) {
        if (s_paste_buf && total_len > 0) airkey_secure_zero(s_paste_buf, total_len);
        notify_status("ERR:HID_NOT_READY");
        return;
    }
    bool helper_online = false;
    uint8_t helper_os = PC_HELPER_OS_UNKNOWN;
    bool helper_v2 = false;
    pc_helper_snapshot_ex(&helper_online, &helper_os, &helper_v2);
    if (!helper_online) {
        if (s_paste_buf && total_len > 0) airkey_secure_zero(s_paste_buf, total_len);
        notify_status("ERR:PASTE_NO_HELPER");
        return;
    }
    if (err == 3u) {
        if (s_paste_buf && total_len > 0) airkey_secure_zero(s_paste_buf, total_len);
        notify_status("ERR:PASTE_OLD_HELPER");
        return;
    }
    if (err == 1u) {
        if (s_paste_buf && total_len > 0) airkey_secure_zero(s_paste_buf, total_len);
        notify_status("ERR:PASTE_TOO_LARGE");
        return;
    }
    if (!was_rx || err != 0 || total_len == 0u || total_len != expected_len) {
        if (s_paste_buf && total_len > 0) airkey_secure_zero(s_paste_buf, total_len);
        notify_status("ERR:PASTE_LEN");
        return;
    }
    if (airkey_clip_requires_v2(total_len, flags, PASTE_FLAG_DEFLATE) && !helper_v2) {
        if (s_paste_buf && total_len > 0) airkey_secure_zero(s_paste_buf, total_len);
        notify_status("ERR:PASTE_OLD_HELPER");
        return;
    }
    uint16_t calc_crc = airkey_crc16_ccitt(s_paste_buf, total_len);
    if (calc_crc != expected_crc) {
        if (s_paste_buf && total_len > 0) airkey_secure_zero(s_paste_buf, total_len);
        ESP_LOGW(TAG, "Paste BLE CRC mismatch: calc=0x%04X expected=0x%04X",
                 (unsigned)calc_crc, (unsigned)expected_crc);
        notify_status("ERR:PASTE_CRC");
        return;
    }

    s_paste_msg_seq++;
    if (s_paste_msg_seq == 0) s_paste_msg_seq = 1;
    uint8_t msg_id = s_paste_msg_seq;

    if (s_paste_ack_sem) xSemaphoreTake(s_paste_ack_sem, 0);
    portENTER_CRITICAL(&s_state_spinlock);
    s_paste_ack_status = 0xFFu;
    s_paste_active_msg_id = msg_id;
    portEXIT_CRITICAL(&s_state_spinlock);

    bool ok = paste_push_start_frame(msg_id, flags, total_len);
    uint32_t offset = 0;
    uint16_t seq = 0;
    while (ok && offset < total_len) {
        if (s_stop_requested) {
            paste_push_frame(PASTE_PUSH_CANCEL, msg_id, 0, 0, NULL, 0);
            portENTER_CRITICAL(&s_state_spinlock);
            s_paste_active_msg_id = 0;
            portEXIT_CRITICAL(&s_state_spinlock);
            airkey_secure_zero(s_paste_buf, total_len);
            return;
        }
        uint32_t rem = total_len - offset;
        uint8_t chunk = (rem > CLIP_USB_PAYLOAD_MAX) ? (uint8_t)CLIP_USB_PAYLOAD_MAX : (uint8_t)rem;
        ok = paste_push_frame(PASTE_PUSH_DATA, msg_id, chunk, seq, s_paste_buf + offset, chunk);
        offset += chunk;
        seq++;
    }
    airkey_secure_zero(s_paste_buf, total_len);
    if (ok) {
        ok = paste_push_frame(PASTE_PUSH_END, msg_id, flags, calc_crc, NULL, 0);
    } else if (tud_mounted()) {
        /* 推送中途失败时通知 PC 助手释放已分配的大缓冲，避免残留状态 */
        (void)paste_push_frame(PASTE_PUSH_CANCEL, msg_id, 0, 0, NULL, 0);
    }
    if (!ok) {
        portENTER_CRITICAL(&s_state_spinlock);
        s_paste_active_msg_id = 0;
        portEXIT_CRITICAL(&s_state_spinlock);
        mark_err_led(600);
        notify_status("ERR:PASTE_USB");
        return;
    }

    bool got_ack = false;
    for (uint32_t waited = 0; waited < 3500u; waited += 50u) {
        if (s_stop_requested) {
            portENTER_CRITICAL(&s_state_spinlock);
            s_paste_active_msg_id = 0;
            portEXIT_CRITICAL(&s_state_spinlock);
            return;
        }
        if (!tud_mounted()) break;
        if (s_paste_ack_sem && xSemaphoreTake(s_paste_ack_sem, pdMS_TO_TICKS(50)) == pdTRUE) {
            if (s_stop_requested) {
                portENTER_CRITICAL(&s_state_spinlock);
                s_paste_active_msg_id = 0;
                portEXIT_CRITICAL(&s_state_spinlock);
                return;
            }
            got_ack = true;
            break;
        }
    }
    uint8_t ack_st = 0xFFu;
    portENTER_CRITICAL(&s_state_spinlock);
    ack_st = s_paste_ack_status;
    s_paste_active_msg_id = 0;
    portEXIT_CRITICAL(&s_state_spinlock);
    if (s_stop_requested) {
        return;
    }

    if (!got_ack) {
        mark_err_led(600);
        notify_status("ERR:PASTE_TIMEOUT");
        return;
    }
    if (ack_st == PASTE_ACK_OK_MANUAL) {
        /* 电脑助手检测到传输途中前台窗口已切换：已安全写剪贴板，跳过自动 Ctrl+V/Cmd+V 防误贴 */
        mark_clip_led(450);
        if (!s_stop_requested) {
            notify_status("OK:PASTED_MANUAL");
        }
        ESP_LOGI(TAG, "Instant paste wrote clipboard only (focus changed, %lu bytes)",
                 (unsigned long)total_len);
        return;
    }
    if (ack_st != PASTE_ACK_OK) {
        mark_err_led(600);
        if (ack_st == PASTE_ACK_ERR_CRC) notify_status("ERR:PASTE_PC_CRC");
        else if (ack_st == PASTE_ACK_ERR_SEQ) notify_status("ERR:PASTE_PC_SEQ");
        else notify_status("ERR:PASTE_PC_CLIP");
        return;
    }

    if ((flags & PASTE_FLAG_AUTO_PASTE) != 0u) {
        vTaskDelay(pdMS_TO_TICKS(15));
        uint8_t fresh_os = PC_HELPER_OS_UNKNOWN;
        pc_helper_snapshot(NULL, &fresh_os);
        if (fresh_os != PC_HELPER_OS_UNKNOWN) {
            helper_os = fresh_os;
        }
        uint8_t eff_os = (helper_os != PC_HELPER_OS_UNKNOWN) ? helper_os : s_detected_host_os;
        uint8_t mod = (eff_os == HOST_OS_MAC) ? MOD_LGUI : MOD_LCTRL;
        s_typing_active = true;
        bool pasted = hid_press_paste(mod);
        s_typing_active = false;
        if (s_stop_requested) {
            return;
        }
        if (!pasted) {
            mark_err_led(600);
            notify_status("ERR:HID_NOT_READY");
            return;
        }
    }

    if (s_stop_requested) {
        return;
    }
    mark_clip_led(450);
    notify_status("OK:PASTED");
    ESP_LOGI(TAG, "Instant paste completed (%lu wire bytes, flags=0x%02X)",
             (unsigned long)total_len, (unsigned)flags);
}

static bool clip_ble_send_packet(uint16_t conn, uint32_t conn_gen, const uint8_t *pkt, size_t len)
{
    if (conn == BLE_HS_CONN_HANDLE_NONE || s_clip_val_handle == 0 || !pkt || len == 0) {
        return false;
    }

    bool use_ind = false;
    bool use_ntf = false;
    portENTER_CRITICAL(&s_state_spinlock);
    bool valid_conn = (s_conn_handle == conn && s_conn_gen == conn_gen);
    use_ind = valid_conn && s_clip_indicate_en;
    use_ntf = valid_conn && !use_ind && s_clip_notify_en;
    portEXIT_CRITICAL(&s_state_spinlock);

    if (use_ind) {
        for (int w = 0; w < 20; w++) {
            bool busy = false;
            portENTER_CRITICAL(&s_state_spinlock);
            valid_conn = (s_conn_handle == conn && s_conn_gen == conn_gen && s_clip_indicate_en);
            busy = s_ind_in_flight;
            portEXIT_CRITICAL(&s_state_spinlock);
            if (!valid_conn) return false;
            if (!busy) break;
            vTaskDelay(pdMS_TO_TICKS(25));
        }
        bool still_busy = false;
        portENTER_CRITICAL(&s_state_spinlock);
        still_busy = s_ind_in_flight;
        portEXIT_CRITICAL(&s_state_spinlock);
        if (still_busy) {
            ESP_LOGW(TAG, "Previous BLE indication still in flight, aborting packet");
            return false;
        }

        for (int attempt = 0; attempt < 4; attempt++) {
            struct os_mbuf *om = ble_hs_mbuf_from_flat(pkt, len);
            if (!om) {
                vTaskDelay(pdMS_TO_TICKS(20));
                continue;
            }
            if (s_ind_sem) xSemaphoreTake(s_ind_sem, 0);
            portENTER_CRITICAL(&s_state_spinlock);
            valid_conn = (s_conn_handle == conn && s_conn_gen == conn_gen && s_clip_indicate_en);
            if (valid_conn) {
                s_ind_status = -1;
                s_ind_in_flight = true;
            }
            portEXIT_CRITICAL(&s_state_spinlock);
            if (!valid_conn) {
                os_mbuf_free_chain(om);
                return false;
            }
            int rc = ble_gatts_indicate_custom(conn, s_clip_val_handle, om);
            if (rc == 0) {
                if (s_ind_sem && xSemaphoreTake(s_ind_sem, pdMS_TO_TICKS(5000)) == pdTRUE) {
                    portENTER_CRITICAL(&s_state_spinlock);
                    bool done = (s_conn_gen == conn_gen && s_ind_status == BLE_HS_EDONE);
                    portEXIT_CRITICAL(&s_state_spinlock);
                    return done;
                }
                portENTER_CRITICAL(&s_state_spinlock);
                if (s_conn_gen == conn_gen) s_ind_in_flight = false;
                portEXIT_CRITICAL(&s_state_spinlock);
                ESP_LOGW(TAG, "BLE indication confirm timeout");
                return false;
            }
            portENTER_CRITICAL(&s_state_spinlock);
            if (s_conn_gen == conn_gen) s_ind_in_flight = false;
            portEXIT_CRITICAL(&s_state_spinlock);
            if (rc == BLE_HS_ENOMEM || rc == BLE_HS_EBUSY) {
                vTaskDelay(pdMS_TO_TICKS(25));
                continue;
            }
            ESP_LOGW(TAG, "ble_gatts_indicate_custom failed rc=%d", rc);
            return false;
        }
        return false;
    }

    if (use_ntf) {
        for (int attempt = 0; attempt < 120; attempt++) {
            struct os_mbuf *om = ble_hs_mbuf_from_flat(pkt, len);
            if (!om) {
                vTaskDelay(pdMS_TO_TICKS(2));
                continue;
            }
            portENTER_CRITICAL(&s_state_spinlock);
            valid_conn = (s_conn_handle == conn && s_conn_gen == conn_gen && s_clip_notify_en);
            portEXIT_CRITICAL(&s_state_spinlock);
            if (!valid_conn) {
                os_mbuf_free_chain(om);
                return false;
            }
            int rc = ble_gatts_notify_custom(conn, s_clip_val_handle, om);
            if (rc == 0) {
                /* 极速流式 Notify：零人为延时跑满 BLE 5.0 2M PHY，仅依赖 NimBLE ACL/mbuf 真实背压 */
                portENTER_CRITICAL(&s_state_spinlock);
                bool still_same = (s_conn_handle == conn && s_conn_gen == conn_gen);
                portEXIT_CRITICAL(&s_state_spinlock);
                return still_same;
            }
            if (rc == BLE_HS_ENOMEM || rc == BLE_HS_EBUSY) {
                vTaskDelay(pdMS_TO_TICKS(2));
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
    static uint8_t pkt[516];

    while (1) {
        xSemaphoreTake(s_clip_tx_sem, portMAX_DELAY);

        if (!s_clip_mtx) continue;
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        bool is_stream = (s_clip_state == CLIP_STATE_STREAMING);
        bool ready_to_send = is_stream || (s_clip_state == CLIP_STATE_SENDING_BLE);
        uint8_t msg_id = s_clip_msg_id;
        uint8_t clip_flags = s_clip_flags;
        uint32_t total_len = s_clip_total_len;
        uint16_t expected_crc = s_clip_expected_crc;
        xSemaphoreGive(s_clip_mtx);

        if (!ready_to_send) continue;

        if (!is_stream) {
            uint16_t crc = airkey_crc16_ccitt(s_clip_buf, total_len);
            if (crc != expected_crc) {
                airkey_secure_zero(s_clip_buf, total_len);
                xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
                s_clip_state = CLIP_STATE_IDLE;
                s_clip_total_len = 0;
                memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
                xSemaphoreGive(s_clip_mtx);
                mark_err_led(600);
                clip_usb_send_rsp(CLIP_RSP_ERR_CRC, msg_id, crc, "CRC_FAIL", 500);
                ESP_LOGW(TAG, "Clipboard CRC mismatch: calc=0x%04X expected=0x%04X",
                         (unsigned)crc, (unsigned)expected_crc);
                continue;
            }
        }

        uint32_t conn_gen = 0;
        uint16_t conn = BLE_HS_CONN_HANDLE_NONE;
        bool ind_en = false;
        bool ntf_en = false;
        bool phone_v2 = false;
        portENTER_CRITICAL(&s_state_spinlock);
        conn_gen = s_conn_gen;
        conn = s_conn_handle;
        ind_en = s_clip_indicate_en;
        ntf_en = s_clip_notify_en;
        phone_v2 = s_phone_clip_v2;
        portEXIT_CRITICAL(&s_state_spinlock);
        if (conn == BLE_HS_CONN_HANDLE_NONE || (!ind_en && !ntf_en)) {
            airkey_secure_zero(s_clip_buf, total_len);
            xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
            s_clip_state = CLIP_STATE_IDLE;
            s_clip_total_len = 0;
            memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
            s_clip_bad_state_msg_id = msg_id;
            xSemaphoreGive(s_clip_mtx);
            mark_err_led(600);
            clip_usb_send_rsp(CLIP_RSP_ERR_NO_PHONE, msg_id, 0, "NO_PHONE", 500);
            continue;
        }
        if (airkey_clip_requires_v2(total_len, clip_flags, CLIP_FLAG_DEFLATE) && !phone_v2) {
            airkey_secure_zero(s_clip_buf, total_len);
            xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
            s_clip_state = CLIP_STATE_IDLE;
            s_clip_total_len = 0;
            memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
            s_clip_bad_state_msg_id = msg_id;
            xSemaphoreGive(s_clip_mtx);
            mark_err_led(600);
            clip_usb_send_rsp(CLIP_RSP_ERR_OLD_PHONE, msg_id, CLIP_V1_MAX_BYTES, "OLD_APP", 500);
            continue;
        }

        uint16_t mtu = ble_att_mtu(conn);
        if (mtu < 23u) mtu = 23u;
        size_t max_payload = (size_t)(mtu - 3u - 4u);
        if (max_payload < 16u) max_payload = 16u;
        if (max_payload > 505u) max_payload = 505u;
        uint16_t total_chunks = (uint16_t)((total_len + max_payload - 1u) / max_payload);

        ESP_LOGI(TAG, "Clipboard -> BLE (%s): msg=%u len=%lu flags=0x%02X crc=0x%04X mtu=%u chunks=%u mode=%s",
                 is_stream ? "STREAM" : "STORE",
                 (unsigned)msg_id, (unsigned long)total_len, (unsigned)clip_flags, (unsigned)expected_crc,
                 (unsigned)mtu, (unsigned)total_chunks, ind_en ? "IND" : "NTF");

        airkey_clip_build_ble_start(pkt, msg_id, total_len, expected_crc, total_chunks, clip_flags);

        bool ok = clip_ble_send_packet(conn, conn_gen, pkt, 10u);
        uint32_t sent = 0;
        bool aborted = false;
        uint8_t abort_rsp = 0;
        uint16_t abort_detail = 0;
        bool crc_mismatch = false;
        uint16_t calc_crc = expected_crc;

        for (uint16_t seq = 0; ok && seq < total_chunks; seq++) {
            size_t chunk_len = total_len - sent;
            if (chunk_len > max_payload) chunk_len = max_payload;
            bool is_last = (seq + 1u == total_chunks);

            if (is_stream) {
                while (1) {
                    uint32_t rx_now = 0;
                    bool usb_done = false;
                    bool ab = false;
                    uint8_t ab_rsp = 0;
                    uint16_t ab_det = 0;
                    bool link_ok = false;
                    portENTER_CRITICAL(&s_state_spinlock);
                    rx_now = s_clip_stream_rx_len;
                    usb_done = s_clip_stream_usb_done;
                    ab = s_clip_stream_abort;
                    ab_rsp = s_clip_stream_abort_rsp;
                    ab_det = s_clip_stream_abort_detail;
                    link_ok = (s_conn_handle == conn && s_conn_gen == conn_gen && s_clip_notify_en);
                    portEXIT_CRITICAL(&s_state_spinlock);

                    if (ab) {
                        aborted = true;
                        abort_rsp = ab_rsp;
                        abort_detail = ab_det;
                        ok = false;
                        break;
                    }
                    if (!link_ok) {
                        ok = false;
                        break;
                    }
                    /* 尾包必须等 USB END 到达并核验全量 CRC 后才发出，确保手机绝不入库损坏数据 */
                    if (!is_last && rx_now >= sent + chunk_len) {
                        break;
                    }
                    if (is_last && usb_done && rx_now >= total_len) {
                        calc_crc = airkey_crc16_ccitt(s_clip_buf, total_len);
                        if (calc_crc != expected_crc) {
                            crc_mismatch = true;
                            ok = false;
                        }
                        break;
                    }
                    if (s_clip_data_sem) {
                        xSemaphoreTake(s_clip_data_sem, pdMS_TO_TICKS(10));
                    } else {
                        vTaskDelay(pdMS_TO_TICKS(1));
                    }
                }
                if (!ok) break;
            }

            pkt[0] = CLIP_BLE_TYPE_DATA;
            pkt[1] = msg_id;
            pkt[2] = (uint8_t)(seq & 0xFFu);
            pkt[3] = (uint8_t)((seq >> 8) & 0xFFu);
            memcpy(&pkt[4], s_clip_buf + sent, chunk_len);
            ok = clip_ble_send_packet(conn, conn_gen, pkt, 4u + chunk_len);
            if (ok) {
                sent += (uint32_t)chunk_len;
                if (((seq + 1u) & 7u) == 0u) {
                    taskYIELD();
                }
            }
        }

        if (ok && ntf_en && !ind_en) {
            /* 尾包发出后留 2ms 排空控制队列，避免紧接下一分卷压满手机端回调 */
            vTaskDelay(pdMS_TO_TICKS(2));
        }

        /* 必须先擦除敏感缓冲并切回 IDLE，再发 USB 响应，避免 PC 紧接连发误报 BLE_BUSY */
        airkey_secure_zero(s_clip_buf, total_len);
        airkey_secure_zero(pkt, sizeof(pkt));
        xSemaphoreTake(s_clip_mtx, portMAX_DELAY);
        s_clip_state = CLIP_STATE_IDLE;
        s_clip_total_len = 0;
        memset(&s_clip_rx_map, 0, sizeof(s_clip_rx_map));
        if (!ok) {
            s_clip_bad_state_msg_id = msg_id;
        }
        portENTER_CRITICAL(&s_state_spinlock);
        s_clip_stream_rx_len = 0;
        s_clip_stream_usb_done = false;
        s_clip_stream_abort = false;
        s_clip_stream_abort_rsp = 0;
        s_clip_stream_abort_detail = 0;
        portEXIT_CRITICAL(&s_state_spinlock);
        xSemaphoreGive(s_clip_mtx);

        if (ok) {
            mark_clip_led(500);
            clip_usb_send_rsp(CLIP_RSP_OK_SENT, msg_id, (uint16_t)(total_len & 0xFFFFu), "OK", 1000);
            ESP_LOGI(TAG, "Clipboard -> BLE complete (%lu wire bytes, %s)",
                     (unsigned long)total_len, is_stream ? "STREAM" : "STORE");
        } else if (crc_mismatch) {
            mark_err_led(600);
            clip_usb_send_rsp(CLIP_RSP_ERR_CRC, msg_id, calc_crc, "CRC_FAIL", 500);
            ESP_LOGW(TAG, "Clipboard stream CRC mismatch: calc=0x%04X expected=0x%04X",
                     (unsigned)calc_crc, (unsigned)expected_crc);
        } else if (aborted) {
            if (abort_rsp != 0) {
                mark_err_led(600);
                clip_usb_send_rsp(abort_rsp, msg_id, abort_detail,
                                  (abort_rsp == CLIP_RSP_ERR_CRC) ? "CRC_FAIL" : "STREAM_ABORT", 500);
            }
        } else {
            mark_err_led(800);
            clip_usb_send_rsp(CLIP_RSP_ERR_BLE_FAIL, msg_id, (uint16_t)(sent & 0xFFFFu), "BLE_TX_FAIL", 1000);
            ESP_LOGW(TAG, "Clipboard -> BLE failed at %lu/%lu bytes",
                     (unsigned long)sent, (unsigned long)total_len);
        }
    }
}

int gatt_clip_access(uint16_t conn_handle, uint16_t attr_handle,
                     struct ble_gatt_access_ctxt *ctxt, void *arg)
{
    (void)conn_handle;
    (void)attr_handle;
    (void)arg;
    static const char ready[] = "CLIP:READY";
    if (ctxt->op == BLE_GATT_ACCESS_OP_READ_CHR) {
        int rc = os_mbuf_append(ctxt->om, ready, sizeof(ready) - 1);
        return rc == 0 ? 0 : BLE_ATT_ERR_INSUFFICIENT_RES;
    }
    return BLE_ATT_ERR_UNLIKELY;
}

bool raw_hid_clip_init(void)
{
    s_clip_buf = (uint8_t *)heap_caps_malloc(CLIP_WIRE_PSRAM_BYTES, MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT);
    if (s_clip_buf) {
        s_clip_cap = CLIP_WIRE_PSRAM_BYTES;
    } else {
        s_clip_buf = (uint8_t *)malloc(CLIP_WIRE_FALLBACK_BYTES);
        s_clip_cap = s_clip_buf ? CLIP_WIRE_FALLBACK_BYTES : 0u;
    }
    s_paste_buf = (uint8_t *)heap_caps_malloc(CLIP_WIRE_PSRAM_BYTES, MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT);
    if (s_paste_buf) {
        s_paste_cap = CLIP_WIRE_PSRAM_BYTES;
    } else {
        s_paste_buf = (uint8_t *)malloc(CLIP_WIRE_FALLBACK_BYTES);
        s_paste_cap = s_paste_buf ? CLIP_WIRE_FALLBACK_BYTES : 0u;
    }
    s_clip_mtx = xSemaphoreCreateMutex();
    s_raw_hid_mtx = xSemaphoreCreateMutex();
    s_raw_hid_tx_done_sem = xSemaphoreCreateBinary();
    s_raw_rsp_queue = xQueueCreate(8, CLIP_USB_FRAME_SIZE);
    s_clip_tx_sem = xSemaphoreCreateBinary();
    s_clip_data_sem = xSemaphoreCreateBinary();
    s_ind_sem = xSemaphoreCreateBinary();
    s_paste_ack_sem = xSemaphoreCreateBinary();
    if (!s_clip_buf || !s_paste_buf || !s_clip_mtx || !s_raw_hid_mtx ||
        !s_raw_hid_tx_done_sem || !s_raw_rsp_queue ||
        !s_clip_tx_sem || !s_clip_data_sem || !s_ind_sem || !s_paste_ack_sem) {
        ESP_LOGE(TAG, "no mem for bidirectional clipboard resources");
        return false;
    }
    ESP_LOGI(TAG, "Bidirectional clipboard buffers ready: clip=%u KB, paste=%u KB",
             (unsigned)(s_clip_cap / 1024u), (unsigned)(s_paste_cap / 1024u));
    return true;
}

void raw_hid_clip_start_tasks(void)
{
    if (xTaskCreate(raw_rsp_task, "raw_rsp", 3584, NULL, 5, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create raw_rsp failed");
    }
    if (xTaskCreate(clip_tx_task, "clip_tx", 4096, NULL, 5, NULL) != pdPASS) {
        ESP_LOGE(TAG, "create clip_tx failed");
    }
}
#else
/* keyboard_only 单向固件编译空桩，消除 ISO C 空翻译单元告警 */
typedef int airkey_raw_hid_clip_unused_t;
#endif /* ENABLE_BIDIRECTIONAL_HID */
