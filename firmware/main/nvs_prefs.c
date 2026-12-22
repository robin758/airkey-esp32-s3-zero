/*
 * NVS 断电记忆模块（1.5s 防抖提交，避免高频拖动滑块反复阻塞 Flash 写缓存与磨损）
 */
#include "bridge_internal.h"
#include "nvs.h"

#define NVS_SAVE_DEBOUNCE_MS 1500u

static volatile bool s_prefs_dirty = false;
static volatile TickType_t s_prefs_dirty_tick = 0;

void nvs_mark_prefs_dirty(void)
{
    TickType_t now = xTaskGetTickCount();
    portENTER_CRITICAL(&s_state_spinlock);
    s_prefs_dirty = true;
    s_prefs_dirty_tick = now;
    portEXIT_CRITICAL(&s_state_spinlock);
}

void nvs_load_prefs(void)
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

void nvs_save_prefs(void)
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

void nvs_prefs_maybe_flush(void)
{
    /* 避让高速打字/钩子发送窗口，避免 SPI Flash Cache 暂停干扰 1000Hz 卡帧节奏 */
    if (s_typing_active) return;
    bool should_flush = false;
    portENTER_CRITICAL(&s_state_spinlock);
    if (s_prefs_dirty &&
        (int32_t)(xTaskGetTickCount() - s_prefs_dirty_tick) >= (int32_t)pdMS_TO_TICKS(NVS_SAVE_DEBOUNCE_MS)) {
        s_prefs_dirty = false;
        should_flush = true;
    }
    portEXIT_CRITICAL(&s_state_spinlock);
    if (should_flush) {
        nvs_save_prefs();
    }
}
