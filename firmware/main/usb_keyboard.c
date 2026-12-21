/*
 * USB HID 键盘驱动（TinyUSB 描述符/回调）、10 档卡帧节奏、GBK Alt+小键盘与 UMOD:4 钩子帧编码模块
 */
#include "bridge_internal.h"
#include "gbk_table.h"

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

const speed_profile_t *cur_speed_profile(void)
{
    uint8_t sp = s_speed;
    uint8_t idx = (sp >= 1u && sp <= 10u) ? (uint8_t)(sp - 1u) : 4u;
    return &s_speed_profiles[idx];
}

static inline void delay_after_synced_frame(uint32_t target_ms)
{
    if (!s_stop_requested && target_ms > 1u) {
        vTaskDelay(pdMS_TO_TICKS(target_ms - 1u));
    }
}

/* ---------- HID 发送与防卡键保护 ---------- */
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

bool hid_send_report_ex(uint8_t modifier, const uint8_t *keycode, uint32_t max_wait_ms)
{
    return hid_send_report_core(modifier, keycode, max_wait_ms, false, false);
}

bool hid_send_report(uint8_t modifier, const uint8_t *keycode)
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

void hid_press(uint8_t modifier, uint8_t usage)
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
void hid_press_ascii(uint8_t modifier, uint8_t usage)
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
bool hid_press_paste(uint8_t mod)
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

/* ASCII -> (modifier, usage)，不支持的返回 false */
bool ascii_to_hid(char ch, uint8_t *mod, uint8_t *usage)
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
uint8_t key_from_name(const char *name)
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

uint8_t modifiers_from_string(const char *name)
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

static uint8_t numpad_digit_key(char digit)
{
    if (digit == '0') return KEY_KP_0;
    if (digit >= '1' && digit <= '9') return (uint8_t)(0x59 + (digit - '1'));
    return 0;
}

/*
 * 按住 Alt 输入 1 位编码（支持标准按/抬与实验性不同位滚键）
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
void wait_after_alt_before_plain(void)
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

/* ---------- 跨平台纯键盘钩子协议（F19 + Base32(UTF-8 + CRC16-BE) + F20） ---------- */
#define HOOK_CHUNK_MAX_UTF8 48u

static void send_hook_utf8_chunk(const uint8_t *utf8, size_t len)
{
    if (!utf8 || len == 0 || len > HOOK_CHUNK_MAX_UTF8 || s_stop_requested) return;
    uint8_t raw[HOOK_CHUNK_MAX_UTF8 + 2u];
    memcpy(raw, utf8, len);
    uint16_t crc = airkey_crc16_ccitt(utf8, len);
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

void type_codepoint(uint32_t cp)
{
    if (cp == 0 || s_stop_requested) return;
    if (s_unicode_mode == UNI_MODE_HOOK) {
        uint8_t u8[4];
        size_t u8_len = airkey_encode_utf8_cp(cp, u8);
        if (u8_len > 0) {
            send_hook_utf8_chunk(u8, u8_len);
        }
        return;
    }
    if (s_unicode_mode == UNI_MODE_GBK && cp >= 0x80 && gbk_from_unicode(cp) == 0xFFFFu) {
        uint32_t fb = airkey_gbk_clinical_fallback_cp(cp);
        if (fb != 0) {
            cp = fb;
        }
    }
    if (cp < 0x80) {
        if (s_unicode_mode == UNI_MODE_GBK && s_ascii_alt_in_gbk &&
            cp >= 0x21 && cp <= 0x7E) {
            type_alt_numpad_decimal(cp, false);
            return;
        }
        uint8_t mod = 0, usage = 0;
        if (ascii_to_hid((char)cp, &mod, &usage)) {
            wait_after_alt_before_plain();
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

void handle_text(const char *payload)
{
    const uint8_t *p = (const uint8_t *)payload;
    size_t remain = strlen(payload);
    if (s_unicode_mode == UNI_MODE_HOOK) {
        uint8_t chunk[HOOK_CHUNK_MAX_UTF8];
        size_t chunk_len = 0;
        while (remain > 0 && !s_stop_requested && !s_hid_failed) {
            size_t used = 0;
            uint32_t cp = airkey_utf8_next(p, remain, &used);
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
        uint32_t cp = airkey_utf8_next(p, remain, &used);
        type_codepoint(cp);
        p += used;
        remain -= used;
    }
    s_prev_ascii_usage = 0;
}

/* 转义多行文本命令（TEXTN:）：支持 \\n(回车)、\\t(Tab)、\\\\(反斜杠)，消除多行逐次 BLE 往返停顿 */
void handle_text_escaped(const char *payload)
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
            uint32_t cp = airkey_utf8_next(p, remain, &used);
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
        uint32_t cp = airkey_utf8_next(p, remain, &used);
        type_codepoint(cp);
        p += used;
        remain -= used;
    }
    s_prev_ascii_usage = 0;
}

/* ================= USB HID（TinyUSB 描述符与回调）================= */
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

void usb_hid_init(void)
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
