#ifndef AIRKEY_RGB_LED_H
#define AIRKEY_RGB_LED_H

#include <stdbool.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    bool (*is_typing)(void);
    bool (*is_ble_connected)(void);
    bool (*is_usb_mounted)(void);
} airkey_led_status_hooks_t;

void airkey_rgb_led_init(void);
void airkey_rgb_led_start_task(const airkey_led_status_hooks_t *hooks);

void airkey_rgb_led_mark_activity(void);
void airkey_rgb_led_mark_typing(uint32_t duration_ms);
void airkey_rgb_led_mark_stop(uint32_t duration_ms);
void airkey_rgb_led_mark_err(uint32_t duration_ms);
void airkey_rgb_led_mark_clip(uint32_t duration_ms);

#ifdef __cplusplus
}
#endif

#endif /* AIRKEY_RGB_LED_H */
