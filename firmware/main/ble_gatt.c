/*
 * BLE GATT / NimBLE 数据通道、PSRAM 环形缓冲并发封装与状态通知模块
 */
#include "bridge_internal.h"

#include "host/util/util.h"
#include "nimble/nimble_port.h"
#include "nimble/nimble_port_freertos.h"
#include "host/ble_hs_adv.h"
#include "services/gap/ble_svc_gap.h"
#include "services/gatt/ble_svc_gatt.h"

static uint16_t s_status_val_handle = 0;
static uint8_t s_own_addr_type = BLE_OWN_ADDR_PUBLIC;
/* NimBLE host 任务单线程回调，使用 static 静态缓冲避免占用 4KB host 栈 */
static uint8_t s_gatt_rx_tmp[520];

static void start_advertising(void);

/* ---------- PSRAM 环形缓冲（算法由 protocol_core.c 提供，此处封装 FreeRTOS 互斥锁） ---------- */
size_t rb_push(const uint8_t *data, size_t len)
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

size_t rb_pop_bulk(uint8_t *out, size_t max_len)
{
    if (!s_rb_mtx || !out || max_len == 0) return 0;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    size_t got = airkey_rb_pop_bulk(&s_rb_core, out, max_len);
    xSemaphoreGive(s_rb_mtx);
    return got;
}

bool rb_is_at_line_start(void)
{
    if (!s_rb_mtx) return s_rx_at_line_start;
    xSemaphoreTake(s_rb_mtx, portMAX_DELAY);
    bool v = s_rx_at_line_start;
    xSemaphoreGive(s_rb_mtx);
    return v;
}

void rb_set_line_start(bool v)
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
uint16_t cur_notify_max_payload(void)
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

void notify_status(const char *msg)
{
    (void)notify_status_once(msg);
}

/* 任务上下文专用的节拍化通知（遇 NimBLE mbuf 瞬时紧张短重试，避免连发多条 STATUS 丢包） */
void notify_status_paced(const char *msg)
{
    for (int attempt = 0; attempt < 3; attempt++) {
        if (s_conn_handle == BLE_HS_CONN_HANDLE_NONE) return;
        if (notify_status_once(msg)) break;
        vTaskDelay(pdMS_TO_TICKS(15));
    }
    vTaskDelay(pdMS_TO_TICKS(15));
}

void notify_caps_paced(void)
{
    notify_status_paced("STATUS:FW=" AIRKEY_FW_VERSION);
#if ENABLE_BIDIRECTIONAL_HID
    unsigned cap_kb = (unsigned)((raw_hid_clip_max_wire_bytes() / 1024u) & 0xFFFFu);
    char full_caps[64];
    snprintf(full_caps, sizeof(full_caps), "STATUS:CAPS=TEXTN,HOOK3,HOOKB,CLIP2=%u", cap_kb);
    if (cur_notify_max_payload() < strlen(full_caps)) {
        char clip_cap[24];
        (void)airkey_format_clip2_low_mtu((uint16_t)cap_kb, clip_cap, sizeof(clip_cap));
        notify_status_paced("STATUS:CAPS=TEXTN");
        notify_status_paced("STATUS:CAPS=HOOK3");
        notify_status_paced("STATUS:CAPS=HOOKB");
        notify_status_paced(clip_cap);
    } else {
        notify_status_paced(full_caps);
    }
#else
    if (cur_notify_max_payload() < 30u) {
        notify_status_paced("STATUS:CAPS=TEXTN");
        notify_status_paced("STATUS:CAPS=HOOK3");
        notify_status_paced("STATUS:CAPS=HOOKB");
    } else {
        notify_status_paced("STATUS:CAPS=TEXTN,HOOK3,HOOKB");
    }
#endif
}

void notify_numlock_unknown(void)
{
    if (cur_notify_max_payload() < 22u) {
        notify_status("STATUS:NUMLOCK=UNK");
    } else {
        notify_status("STATUS:NUMLOCK=UNKNOWN");
    }
}

void notify_debug_chunked(const char *dbuf)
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

void notify_usb_state(void)
{
    notify_status(tud_mounted() ? "STATUS:USB=1" : "STATUS:USB=0");
}

void notify_host_os_state(void)
{
    if (!tud_mounted()) return;
    if (s_detected_host_os == HOST_OS_MAC) {
        notify_status("STATUS:OS=MAC");
    } else if (s_detected_host_os == HOST_OS_WIN) {
        notify_status("STATUS:OS=WIN");
    }
}

/* ---------- GATT 特征回调与服务注册 ---------- */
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
        airkey_secure_zero(s_gatt_rx_tmp, copied);
        trigger_emergency_stop("BLE STOP");
        return 0;
    }
    size_t written = rb_push(s_gatt_rx_tmp, copied);
    airkey_secure_zero(s_gatt_rx_tmp, copied);
    if (written > 0 && s_rx_sem) xSemaphoreGive(s_rx_sem);
    if (written < copied) notify_status("ERR:OVERFLOW");
    return 0;
}

static int gatt_status_access(uint16_t conn_handle, uint16_t attr_handle,
                              struct ble_gatt_access_ctxt *ctxt, void *arg)
{
    (void)conn_handle;
    (void)attr_handle;
    (void)arg;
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

/* 统一断连/控制器复位清场：加锁复位 BLE 状态并原子清空环形缓冲，防止断链后继续盲打 */
static void ble_handle_link_down_cleanup(bool reset_all_conn, uint16_t disc_conn_handle)
{
    portENTER_CRITICAL(&s_state_spinlock);
    if (reset_all_conn || disc_conn_handle == s_conn_handle) {
        s_conn_handle = BLE_HS_CONN_HANDLE_NONE;
    }
    s_initial_status_pending = false;
#if ENABLE_BIDIRECTIONAL_HID
    s_conn_gen++;
    s_clip_notify_en = false;
    s_clip_indicate_en = false;
    s_phone_clip_v2 = false;
    s_ind_in_flight = false;
    s_ind_status = BLE_HS_ENOTCONN;
#endif
    portEXIT_CRITICAL(&s_state_spinlock);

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
}

/* ---------- GAP 事件回调与广播 ---------- */
static int gap_event_cb(struct ble_gap_event *event, void *arg)
{
    (void)arg;
    switch (event->type) {
    case BLE_GAP_EVENT_CONNECT:
        ESP_LOGI(TAG, "BLE connect status=%d handle=%d", event->connect.status, event->connect.conn_handle);
        mark_activity();
        if (event->connect.status == 0) {
            uint16_t ch = event->connect.conn_handle;
            portENTER_CRITICAL(&s_state_spinlock);
#if ENABLE_BIDIRECTIONAL_HID
            s_conn_gen++;
            s_ind_in_flight = false;
#endif
            s_conn_handle = ch;
            portEXIT_CRITICAL(&s_state_spinlock);
            rb_set_line_start(true);
            s_num_lock_unknown_warned = false;
#if ENABLE_BIDIRECTIONAL_HID
            /* 双向模式主动协商 BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟连接间隔（旧手机不支持会自动兼容忽略） */
            (void)ble_gap_set_data_len(ch, 251u, 2120u);
#ifdef BLE_GAP_LE_PHY_2M_MASK
            (void)ble_gap_set_prefered_le_phy(ch, BLE_GAP_LE_PHY_2M_MASK, BLE_GAP_LE_PHY_2M_MASK,
                                              BLE_GAP_LE_PHY_CODED_ANY);
#endif
            struct ble_gap_upd_params upd = {
                .itvl_min = 6u,
                .itvl_max = 12u,
                .latency = 0u,
                .supervision_timeout = 400u,
                .min_ce_len = 0u,
                .max_ce_len = 0u,
            };
            (void)ble_gap_update_params(ch, &upd);
#endif
        } else {
            start_advertising();
        }
        break;
#if ENABLE_BIDIRECTIONAL_HID
    case BLE_GAP_EVENT_MTU:
        ESP_LOGI(TAG, "BLE MTU updated: handle=%u mtu=%u",
                 (unsigned)event->mtu.conn_handle, (unsigned)event->mtu.value);
        break;
    case BLE_GAP_EVENT_PHY_UPDATE_COMPLETE:
        ESP_LOGI(TAG, "BLE PHY updated: status=%d tx=%u rx=%u",
                 event->phy_updated.status,
                 (unsigned)event->phy_updated.tx_phy,
                 (unsigned)event->phy_updated.rx_phy);
        break;
#endif
    case BLE_GAP_EVENT_DISCONNECT:
        ble_handle_link_down_cleanup(false, event->disconnect.conn.conn_handle);
        mark_activity();
        ESP_LOGI(TAG, "BLE disconnect reason=%d", event->disconnect.reason);
        start_advertising();
        break;
    case BLE_GAP_EVENT_SUBSCRIBE:
        mark_activity();
        if (event->subscribe.attr_handle == s_status_val_handle && event->subscribe.cur_notify) {
            portENTER_CRITICAL(&s_state_spinlock);
            s_conn_handle = event->subscribe.conn_handle;
            /* 交由 usb_keepalive_task 节拍化顺序补发初始 STATUS，避免 GAP 回调中突击连发多包丢帧 */
            s_initial_status_pending = true;
            portEXIT_CRITICAL(&s_state_spinlock);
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
            if (!s_clip_notify_en && !s_clip_indicate_en) {
                s_phone_clip_v2 = false;
            }
            portEXIT_CRITICAL(&s_state_spinlock);
            ESP_LOGI(TAG, "phone clipboard sub: notify=%d indicate=%d handle=%d",
                     (int)s_clip_notify_en, (int)s_clip_indicate_en, s_conn_handle);
        }
#endif
        break;
#if ENABLE_BIDIRECTIONAL_HID
    case BLE_GAP_EVENT_NOTIFY_TX:
        if (event->notify_tx.indication &&
            event->notify_tx.attr_handle == s_clip_val_handle &&
            event->notify_tx.status != 0) {
            bool matched = false;
            portENTER_CRITICAL(&s_state_spinlock);
            if (event->notify_tx.conn_handle == s_conn_handle && s_ind_in_flight) {
                s_ind_status = event->notify_tx.status;
                s_ind_in_flight = false;
                matched = true;
            }
            portEXIT_CRITICAL(&s_state_spinlock);
            if (matched && s_ind_sem) xSemaphoreGive(s_ind_sem);
        }
        break;
#endif
    default:
        break;
    }
    return 0;
}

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
    ble_handle_link_down_cleanup(true, BLE_HS_CONN_HANDLE_NONE);
}

static void host_task(void *param)
{
    (void)param;
    nimble_port_run();
    nimble_port_freertos_deinit();
}

bool ble_gatt_init(void)
{
    ESP_ERROR_CHECK(nimble_port_init());
    ble_svc_gap_init();
    ble_svc_gatt_init();
    (void)ble_att_set_preferred_mtu(517);
    ble_svc_gap_device_name_set(s_device_name);
    int rc = ble_gatts_count_cfg(s_svcs);
    if (rc != 0) { ESP_LOGE(TAG, "gatts_count_cfg: %d", rc); return false; }
    rc = ble_gatts_add_svcs(s_svcs);
    if (rc != 0) { ESP_LOGE(TAG, "gatts_add_svcs: %d", rc); return false; }
    /* 注意：gap_event_cb 已通过 ble_gap_adv_start() 注册为连接 GAP 回调，切勿再重复注册 ble_gap_event_listener_register */
    ble_hs_cfg.sync_cb = on_sync;
    ble_hs_cfg.reset_cb = on_reset;
    nimble_port_freertos_init(host_task);
    return true;
}
