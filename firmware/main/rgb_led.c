#include "rgb_led.h"

#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "esp_log.h"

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
#ifndef LED_IDLE_OFF_MS
#define LED_IDLE_OFF_MS 120000u
#endif

#if RGB_LED_ENABLE
#include "led_strip.h"

static const char *LED_TAG = "AIRKEY_LED";
static led_strip_handle_t s_led_strip = NULL;
static portMUX_TYPE s_led_spinlock = portMUX_INITIALIZER_UNLOCKED;
static airkey_led_status_hooks_t s_hooks = {0};
static TaskHandle_t s_led_task = NULL;

static bool s_typing_led_active = false;
static TickType_t s_typing_led_until = 0;
static bool s_stop_led_active = false;
static TickType_t s_stop_led_until = 0;
static bool s_err_led_active = false;
static TickType_t s_err_led_until = 0;
static bool s_clip_led_active = false;
static TickType_t s_clip_led_until = 0;
static TickType_t s_last_activity_tick = 0;
static bool s_idle_sleeping = false;

static inline bool led_tick_before(TickType_t now, TickType_t deadline)
{
    return (int32_t)(now - deadline) < 0;
}

static inline void led_wake_task(void)
{
    TaskHandle_t t = s_led_task;
    if (t) {
        xTaskNotifyGive(t);
    }
}

void airkey_rgb_led_mark_activity(void)
{
    TickType_t now = xTaskGetTickCount();
    bool need_wake = false;
    portENTER_CRITICAL(&s_led_spinlock);
    s_last_activity_tick = now;
    if (s_idle_sleeping || !s_typing_led_active) {
        need_wake = true;
    }
    s_idle_sleeping = false;
    portEXIT_CRITICAL(&s_led_spinlock);
    if (need_wake) {
        led_wake_task();
    }
}

void airkey_rgb_led_mark_typing(uint32_t duration_ms)
{
    TickType_t now = xTaskGetTickCount();
    bool need_wake = false;
    portENTER_CRITICAL(&s_led_spinlock);
    s_last_activity_tick = now;
    if (s_idle_sleeping || !s_typing_led_active) {
        need_wake = true;
    }
    s_idle_sleeping = false;
    s_typing_led_until = now + pdMS_TO_TICKS(duration_ms);
    s_typing_led_active = true;
    portEXIT_CRITICAL(&s_led_spinlock);
    if (need_wake) {
        led_wake_task();
    }
}

void airkey_rgb_led_mark_stop(uint32_t duration_ms)
{
    TickType_t now = xTaskGetTickCount();
    portENTER_CRITICAL(&s_led_spinlock);
    s_last_activity_tick = now;
    s_idle_sleeping = false;
    s_stop_led_until = now + pdMS_TO_TICKS(duration_ms);
    s_stop_led_active = true;
    portEXIT_CRITICAL(&s_led_spinlock);
    led_wake_task();
}

void airkey_rgb_led_mark_err(uint32_t duration_ms)
{
    TickType_t now = xTaskGetTickCount();
    portENTER_CRITICAL(&s_led_spinlock);
    s_last_activity_tick = now;
    s_idle_sleeping = false;
    s_err_led_until = now + pdMS_TO_TICKS(duration_ms);
    s_err_led_active = true;
    portEXIT_CRITICAL(&s_led_spinlock);
    led_wake_task();
}

void airkey_rgb_led_mark_clip(uint32_t duration_ms)
{
    TickType_t now = xTaskGetTickCount();
    portENTER_CRITICAL(&s_led_spinlock);
    s_last_activity_tick = now;
    s_idle_sleeping = false;
    s_clip_led_until = now + pdMS_TO_TICKS(duration_ms);
    s_clip_led_active = true;
    portEXIT_CRITICAL(&s_led_spinlock);
    led_wake_task();
}

void airkey_rgb_led_init(void)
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
        ESP_LOGW(LED_TAG, "RGB LED init failed on GPIO%d (err=%d), continuing without LED",
                 RGB_LED_GPIO, (int)err);
        s_led_strip = NULL;
        return;
    }
    led_strip_clear(s_led_strip);
    ESP_LOGI(LED_TAG, "RGB LED ready on GPIO%d (order=%s)",
             RGB_LED_GPIO, RGB_LED_COLOR_ORDER_RGB ? "RGB" : "GRB");
}

static void led_status_task(void *arg)
{
    (void)arg;
    uint8_t last_r = 255, last_g = 255, last_b = 255;

    while (1) {
        if (s_led_strip) {
            uint8_t r = 0, g = 0, b = 0;
            const uint8_t hi = RGB_LED_BRIGHTNESS;
            const uint8_t mid = RGB_LED_BRIGHTNESS / 2u;

            bool stop_flash = false;
            bool err_flash = false;
            bool typing_flash = false;
            bool clip_flash = false;
            bool idle_sleeping = false;
            TickType_t last_act = 0;
            TickType_t now = xTaskGetTickCount();
            /* 按真实 100ms 墙钟节奏计算闪烁相位，彻底避免高频事件唤醒造成 RMT 刷新风暴 */
            TickType_t phase_ticks = pdMS_TO_TICKS(100u);
            if (phase_ticks == 0u) phase_ticks = 1u;
            uint32_t phase = (uint32_t)(now / phase_ticks);

            portENTER_CRITICAL(&s_led_spinlock);
            last_act = s_last_activity_tick;
            idle_sleeping = s_idle_sleeping;
            if (s_stop_led_active) {
                if (led_tick_before(now, s_stop_led_until)) {
                    stop_flash = true;
                } else {
                    s_stop_led_active = false;
                }
            }
            if (s_err_led_active) {
                if (led_tick_before(now, s_err_led_until)) {
                    err_flash = true;
                } else {
                    s_err_led_active = false;
                }
            }
            if (s_clip_led_active) {
                if (led_tick_before(now, s_clip_led_until)) {
                    clip_flash = true;
                } else {
                    s_clip_led_active = false;
                }
            }
            if (s_typing_led_active) {
                if (led_tick_before(now, s_typing_led_until)) {
                    typing_flash = true;
                } else {
                    s_typing_led_active = false;
                }
            }
            portEXIT_CRITICAL(&s_led_spinlock);

            TickType_t wait_ticks = pdMS_TO_TICKS(100u);
            if (stop_flash) {
                if ((phase & 1u) == 0) r = hi;
            } else if (err_flash) {
                if ((phase & 2u) == 0) { r = hi; b = hi; }
            } else if (clip_flash) {
                if ((phase & 1u) == 0) { r = hi; g = hi; b = hi; }
            } else {
                bool typing_now = (s_hooks.is_typing && s_hooks.is_typing()) || typing_flash;
                int32_t idle_ticks = (int32_t)(now - last_act);
                if (!idle_sleeping && !typing_now && LED_IDLE_OFF_MS > 0u &&
                    idle_ticks >= (int32_t)pdMS_TO_TICKS(LED_IDLE_OFF_MS)) {
                    /* 锁存息灯态，彻底免疫 24.85 天 FreeRTOS 32 位 tick 回绕导致夜间自行复亮 */
                    portENTER_CRITICAL(&s_led_spinlock);
                    if (s_last_activity_tick == last_act) {
                        s_idle_sleeping = true;
                        idle_sleeping = true;
                    }
                    portEXIT_CRITICAL(&s_led_spinlock);
                }
                if (typing_now) {
                    if ((phase & 1u) == 0) g = hi;
                } else if (idle_sleeping) {
                    r = 0; g = 0; b = 0;
                    wait_ticks = portMAX_DELAY;
                } else if (s_hooks.is_ble_connected && s_hooks.is_ble_connected()) {
                    g = mid / 2u;
                    b = hi;
                    wait_ticks = pdMS_TO_TICKS(500u);
                } else if (s_hooks.is_usb_mounted && s_hooks.is_usb_mounted()) {
                    if ((phase % 12u) < 4u) { r = hi; g = mid; }
                } else {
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
            ulTaskNotifyTake(pdTRUE, wait_ticks);
            continue;
        }
        ulTaskNotifyTake(pdTRUE, pdMS_TO_TICKS(500));
    }
}

void airkey_rgb_led_start_task(const airkey_led_status_hooks_t *hooks)
{
    if (hooks) {
        s_hooks = *hooks;
    }
    if (!s_led_strip) return;
    if (xTaskCreate(led_status_task, "led_status", 3072, NULL, 3, &s_led_task) != pdPASS) {
        ESP_LOGE(LED_TAG, "create led_status failed");
    }
}

#else

void airkey_rgb_led_init(void) {}
void airkey_rgb_led_start_task(const airkey_led_status_hooks_t *hooks) { (void)hooks; }
void airkey_rgb_led_mark_activity(void) {}
void airkey_rgb_led_mark_typing(uint32_t duration_ms) { (void)duration_ms; }
void airkey_rgb_led_mark_stop(uint32_t duration_ms) { (void)duration_ms; }
void airkey_rgb_led_mark_err(uint32_t duration_ms) { (void)duration_ms; }
void airkey_rgb_led_mark_clip(uint32_t duration_ms) { (void)duration_ms; }

#endif /* RGB_LED_ENABLE */
