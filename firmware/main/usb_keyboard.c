/*
 * USB HID 键盘驱动（TinyUSB 描述符/回调）、10 档卡帧节奏、GBK Alt+小键盘与 UMOD:4 钩子帧编码模块
 */
#include "bridge_internal.h"
#include "gbk_table.h"

/*
 * 10 档精确毫秒节奏表（配合 CONFIG_FREERTOS_HZ=1000 + TinyUSB 帧完成事件同步 1ms USB 轮询）：
 *   1-6 档：医院老旧 HIS / 远程桌面稳健区；
 *   7-9 档：高兼容高速 ~ 稳态极速区（8 档 ~55 字/秒，9 档 ~70 字/秒）；
 *   10 档（默认）：1000Hz 卡帧物理极限（GBK 滚键 ~92 汉字/秒 / 混排 120+ 字/秒，零 Shift ASCII 滚键 ~940 字/秒，钩子 V3 双键和弦+压缩 ~1,375+ 字/秒）。
 */
static const speed_profile_t s_speed_profiles[10] = {
    { 18, 18, 10, 60, 60 }, /* 1 档：极慢稳妥 */
    { 14, 14,  8, 45, 45 }, /* 2 档 */
    { 11, 11,  6, 35, 35 }, /* 3 档 */
    {  8,  8,  5, 25, 25 }, /* 4 档 */
    {  6,  6,  4, 18, 18 }, /* 5 档：老旧 HIS 稳健 */
    {  5,  5,  2, 12, 12 }, /* 6 档：老机提速 */
    {  4,  4,  2,  8,  9 }, /* 7 档：稳健高速 */
    {  1,  2,  0,  4,  5 }, /* 8 档：高兼容极速（~55 字/秒） */
    {  1,  1,  0,  3,  4 }, /* 9 档：稳态极速（~70 字/秒） */
    {  1,  1,  0,  2,  2 }, /* 10 档（默认）：1000Hz 卡帧满速极限 */
};

const speed_profile_t *cur_speed_profile(void)
{
    uint8_t sp = s_speed;
    uint8_t idx = (sp >= 1u && sp <= 10u) ? (uint8_t)(sp - 1u) : 9u;
    return &s_speed_profiles[idx];
}

static inline bool is_key_rolling_allowed(void)
{
    /* 1-4 档为医院老旧 HIS / RDP 稳健区，强制退回标准按-抬间隔，不受默认 KEY_ROLL=1 影响 */
    return s_key_rolling && (s_speed >= 5u);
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

void flush_ascii_rollover(void)
{
    if (s_ascii_key_held) {
        if (s_stop_requested || s_hid_failed) {
            (void)hid_send_report_ex(0, NULL, 250u);
        } else if (!hid_send_report(0, NULL)) {
            s_hid_failed = true;
        }
        s_ascii_key_held = false;
    }
    s_prev_ascii_usage = 0;
    s_prev_ascii_mod = 0;
}

void hid_press(uint8_t modifier, uint8_t usage)
{
    flush_ascii_rollover();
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
    s_prev_ascii_mod = 0;
    delay_after_synced_frame((uint32_t)prof->key_up_ms + (uint32_t)prof->char_gap_ms);
}

/*
 * 英文/数字/符号快速通道：
 * - 开启滚键且 5 档以上（非 Enter/Tab）时，仅在【同修饰键且不同键】时 1 帧直切（零 Shift 载荷 ~940 字/秒）；
 * - 凡遇修饰键切换（Shift 0<->1）或连续同键，严格插入 (0, NULL) 并留足 ≥2ms 释放窗防大小写错乱与吞键。
 */
void hid_press_ascii(uint8_t modifier, uint8_t usage)
{
    if (s_stop_requested) {
        flush_ascii_rollover();
        if (s_key_down) hid_send_report_ex(0, NULL, 500u);
        return;
    }
    const speed_profile_t *prof = cur_speed_profile();
    bool allow_roll = is_key_rolling_allowed() &&
                      (usage != KEY_RETURN) && (usage != KEY_TAB);
    if (allow_roll) {
        if (s_ascii_key_held) {
            bool mod_changed = (modifier != s_prev_ascii_mod);
            bool same_key = (usage == s_prev_ascii_usage);
            if (mod_changed || same_key) {
                if (!hid_send_report(0, NULL)) {
                    (void)hid_send_report_ex(0, NULL, 250u);
                    if (!s_stop_requested) s_hid_failed = true;
                    s_ascii_key_held = false;
                    s_prev_ascii_usage = 0;
                    s_prev_ascii_mod = 0;
                    return;
                }
                s_ascii_key_held = false;
                uint32_t rel_ms = mod_changed
                    ? ((prof->key_up_ms < 2u) ? 2u : (uint32_t)prof->key_up_ms)
                    : ((uint32_t)prof->key_up_ms + 1u);
                delay_after_synced_frame(rel_ms);
                if (s_stop_requested) {
                    s_prev_ascii_usage = 0;
                    s_prev_ascii_mod = 0;
                    return;
                }
            }
        }
        uint8_t keycode[6] = {0};
        keycode[0] = usage;
        if (!hid_send_report(modifier, keycode)) {
            if (s_ascii_key_held) {
                (void)hid_send_report_ex(0, NULL, 250u);
            }
            if (!s_stop_requested) s_hid_failed = true;
            s_ascii_key_held = false;
            s_prev_ascii_usage = 0;
            s_prev_ascii_mod = 0;
            return;
        }
        mark_typing_led(220);
        s_ascii_key_held = true;
        s_prev_ascii_usage = usage;
        s_prev_ascii_mod = modifier;
        delay_after_synced_frame(prof->key_down_ms);
        return;
    }

    if (s_ascii_key_held) {
        flush_ascii_rollover();
        delay_after_synced_frame((prof->key_up_ms < 2u) ? 2u : (uint32_t)prof->key_up_ms);
        if (s_stop_requested || s_hid_failed) return;
    }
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
    s_prev_ascii_mod = modifier;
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

    if (is_key_rolling_allowed()) {
        if (same_as_prev) {
            if (!hid_send_report(MOD_LALT, NULL)) {
                if (!s_stop_requested) s_hid_failed = true;
                return false;
            }
            uint32_t same_rel_ms = (uint32_t)prof->key_up_ms + (s_speed >= 10u ? 1u : 2u);
            delay_after_synced_frame(same_rel_ms);
            if (s_stop_requested) return false;
        }
        uint8_t keycode[6] = {0};
        keycode[0] = usage;
        if (!hid_send_report(MOD_LALT, keycode)) {
            if (!s_stop_requested) s_hid_failed = true;
            return false;
        }
        mark_typing_led(250);
        delay_after_synced_frame(prof->key_down_ms);
        if (prev_usage) {
            *prev_usage = usage;
        }
        if (is_last) {
            if (!hid_send_report(MOD_LALT, NULL)) {
                if (!s_stop_requested) s_hid_failed = true;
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

/* 汉字 Alt 组合刚结束紧跟普通键时，按目标键风险分级补足清空缓冲防快捷键串扰 */
void wait_after_alt_before_plain_for(uint8_t next_usage)
{
    if (!s_last_was_alt_combo) return;
    s_last_was_alt_combo = false;
    if (s_stop_requested) return;
    const speed_profile_t *prof = cur_speed_profile();
    uint32_t target = 14u;
    if (next_usage >= 0x59u && next_usage <= 0x62u) {
        target = 6u;  /* 小键盘数字 KP_0..KP_9：防 Alt+KP_3 误出符号 */
    } else if (next_usage == KEY_SPACE) {
        target = 8u;  /* 空格：防 Alt+Space 弹出窗口系统菜单 */
    } else if (next_usage == KEY_RETURN) {
        target = 10u; /* 回车：防 Alt+Enter 全屏/属性 */
    }
    uint32_t pad = (prof->alt_post_rel_ms < target) ? (target - prof->alt_post_rel_ms) : 1u;
    vTaskDelay(pdMS_TO_TICKS(pad));
}

void wait_after_alt_before_plain(void)
{
    wait_after_alt_before_plain_for(0u);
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
    if (s_num_lock_known && s_num_lock_on) {
        s_num_lock_toggle_failed = false;
        return;
    }
    if (!s_num_lock_known) {
        if (!s_num_lock_unknown_warned) {
            s_num_lock_unknown_warned = true;
            ESP_LOGW(TAG, "Host has not reported NumLock LED state; skipping blind toggle");
            notify_numlock_unknown();
        }
        return;
    }
    if (s_num_lock_toggle_failed) {
        /* 本次 USB 挂载周期内已尝试切换但主机未确认 ON（如 Mac / 慢回传 KVM），停止重复盲按与 800ms 阻塞 */
        return;
    }
    ESP_LOGI(TAG, "Host reported NumLock OFF, toggling ON");
    hid_press(0, KEY_NUMLOCK);
    if (s_stop_requested || s_hid_failed) return;
    if (wait_for_num_lock_state(true, 800)) {
        ESP_LOGI(TAG, "NumLock confirmed ON");
    } else {
        s_num_lock_toggle_failed = true;
        ESP_LOGW(TAG, "NumLock state did not confirm ON after single toggle; latching backoff");
        notify_numlock_unknown();
    }
}

/* Alt + 小键盘十进制。GBK 使用不带前导 0 的机内码，Unicode 十进制使用前导 0。 */
static void type_alt_numpad_decimal(uint32_t value, bool leading_zero)
{
    if (s_stop_requested || s_hid_failed) return;
    flush_ascii_rollover();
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

/* ---------- 跨平台纯键盘钩子 V3 协议（F19 + 2-Key 16x16 零序双键和弦(Body + CRC16-BE) + F20） ---------- */
static uint8_t s_hook_raw_buf[HOOK_RAW_MAX_BYTES + 2u];
static uint8_t s_hook_utf8_chunk[HOOK_CHUNK_MAX_UTF8];

void send_hook_raw_frame(const uint8_t *body, size_t len)
{
    if (!body || len == 0u || len > HOOK_RAW_MAX_BYTES || s_stop_requested || s_hid_failed) return;
    if (body != s_hook_raw_buf) {
        memmove(s_hook_raw_buf, body, len);
    }
    uint16_t crc = airkey_crc16_ccitt(s_hook_raw_buf, len);
    s_hook_raw_buf[len] = (uint8_t)((crc >> 8) & 0xFFu);
    s_hook_raw_buf[len + 1u] = (uint8_t)(crc & 0xFFu);
    size_t total = len + 2u;

    flush_ascii_rollover();
    wait_after_alt_before_plain();
    if (s_stop_requested || s_hid_failed) {
        airkey_secure_zero(s_hook_raw_buf, total);
        return;
    }

    const speed_profile_t *prof = cur_speed_profile();
    const bool allow_roll = is_key_rolling_allowed();
    uint8_t kc_f19[6] = { KEY_F19, 0, 0, 0, 0, 0 };
    if (!hid_send_report(0, kc_f19)) {
        if (!s_stop_requested) s_hid_failed = true;
        airkey_secure_zero(s_hook_raw_buf, total);
        return;
    }
    mark_typing_led(220);
    delay_after_synced_frame(prof->key_down_ms);
    if (!hid_send_report(0, NULL)) {
        if (!s_stop_requested) s_hid_failed = true;
        airkey_secure_zero(s_hook_raw_buf, total);
        if (s_stop_requested) hid_press_force_close_f20();
        return;
    }
    delay_after_synced_frame(prof->key_up_ms);
    if (s_stop_requested) {
        hid_press_force_close_f20();
        airkey_secure_zero(s_hook_raw_buf, total);
        return;
    }

    uint8_t prev_hi = 0u;
    uint8_t prev_lo = 0u;
    for (size_t i = 0; i < total && !s_stop_requested && !s_hid_failed; i++) {
        uint8_t b = s_hook_raw_buf[i];
        uint8_t u_hi = airkey_hook_hi_to_usage((uint8_t)((b >> 4) & 0x0Fu));
        uint8_t u_lo = airkey_hook_lo_to_usage((uint8_t)(b & 0x0Fu));
        if (u_hi == 0u || u_lo == 0u) continue;
        uint8_t kc[6] = { u_hi, u_lo, 0, 0, 0, 0 };
        if (allow_roll) {
            if (prev_hi != 0u && (u_hi == prev_hi || u_lo == prev_lo)) {
                if (!hid_send_report(0, NULL)) {
                    if (!s_stop_requested) s_hid_failed = true;
                    break;
                }
                delay_after_synced_frame(prof->key_up_ms);
                if (s_stop_requested) break;
            }
            if (!hid_send_report(0, kc)) {
                if (!s_stop_requested) s_hid_failed = true;
                break;
            }
            mark_typing_led(220);
            delay_after_synced_frame(prof->key_down_ms);
            prev_hi = u_hi;
            prev_lo = u_lo;
        } else {
            if (!hid_send_report(0, kc)) {
                if (!s_stop_requested) s_hid_failed = true;
                break;
            }
            mark_typing_led(220);
            delay_after_synced_frame(prof->key_down_ms);
            if (!hid_send_report(0, NULL)) {
                if (!s_stop_requested) s_hid_failed = true;
                break;
            }
            delay_after_synced_frame(prof->key_up_ms);
        }
    }

    airkey_secure_zero(s_hook_raw_buf, total);
    /* F19 已发出：若被急停打断必须优先松键并强发 F20 收尾，防止 PC 钩子 1.5s 吞键 */
    if (s_stop_requested) {
        (void)hid_send_report_ex(0, NULL, 80u);
        hid_press_force_close_f20();
        return;
    }
    if (s_hid_failed) {
        (void)hid_send_report_ex(0, NULL, 250u);
        return;
    }

    if (allow_roll && prev_hi != 0u) {
        if (!hid_send_report(0, NULL)) {
            if (!s_stop_requested) s_hid_failed = true;
            if (s_stop_requested) hid_press_force_close_f20();
            return;
        }
        delay_after_synced_frame(prof->key_up_ms);
        if (s_stop_requested) {
            hid_press_force_close_f20();
            return;
        }
    }

    uint8_t kc_f20[6] = { KEY_F20, 0, 0, 0, 0, 0 };
    if (!hid_send_report(0, kc_f20)) {
        if (s_stop_requested) {
            hid_press_force_close_f20();
        } else {
            s_hid_failed = true;
        }
        return;
    }
    delay_after_synced_frame(prof->key_down_ms);
    if (!hid_send_report(0, NULL)) {
        if (!s_stop_requested) s_hid_failed = true;
        return;
    }
    if (!s_stop_requested) {
        vTaskDelay(pdMS_TO_TICKS(3));
    }
}

void handle_hook_b64(const char *b64)
{
    size_t decoded_len = 0u;
    if (!b64 || !airkey_b64_decode(b64, s_hook_raw_buf, HOOK_RAW_MAX_BYTES, &decoded_len) || decoded_len == 0u) {
        airkey_secure_zero(s_hook_raw_buf, sizeof(s_hook_raw_buf));
        notify_status("ERR:HOOK_BAD_B64");
        return;
    }
    s_hid_failed = false;
    s_typing_active = true;
    send_hook_raw_frame(s_hook_raw_buf, decoded_len);
    s_typing_active = false;
    if (!s_stop_requested) {
        notify_status(s_hid_failed ? "ERR:HID_NOT_READY" : "OK");
    }
}

void type_codepoint(uint32_t cp)
{
    if (cp == 0 || s_stop_requested) return;
    if (s_unicode_mode == UNI_MODE_HOOK) {
        uint8_t u8[4];
        size_t u8_len = airkey_encode_utf8_cp(cp, u8);
        if (u8_len > 0) {
            send_hook_raw_frame(u8, u8_len);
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
            /* NumLock 已明确开启时，纯数字 0-9 直走小键盘 KP_0..KP_9（绕开中文输入法且快 5 倍） */
            if (cp >= '0' && cp <= '9' && s_num_lock_known && s_num_lock_on) {
                uint8_t kp = numpad_digit_key((char)cp);
                if (kp != 0u) {
                    wait_after_alt_before_plain_for(kp);
                    hid_press_ascii(0, kp);
                    return;
                }
            }
            type_alt_numpad_decimal(cp, false);
            return;
        }
        uint8_t mod = 0, usage = 0;
        if (ascii_to_hid((char)cp, &mod, &usage)) {
            wait_after_alt_before_plain_for(usage);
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
        size_t chunk_len = 0;
        while (remain > 0 && !s_stop_requested && !s_hid_failed) {
            size_t used = 0;
            uint32_t cp = airkey_utf8_next(p, remain, &used);
            if (cp != 0 && used > 0 && used <= HOOK_CHUNK_MAX_UTF8) {
                if (chunk_len + used > HOOK_CHUNK_MAX_UTF8) {
                    send_hook_raw_frame(s_hook_utf8_chunk, chunk_len);
                    chunk_len = 0;
                    if (s_stop_requested || s_hid_failed) break;
                }
                memcpy(s_hook_utf8_chunk + chunk_len, p, used);
                chunk_len += used;
            }
            p += used;
            remain -= used;
        }
        if (chunk_len > 0 && !s_stop_requested && !s_hid_failed) {
            send_hook_raw_frame(s_hook_utf8_chunk, chunk_len);
        }
        airkey_secure_zero(s_hook_utf8_chunk, sizeof(s_hook_utf8_chunk));
        flush_ascii_rollover();
        return;
    }
    while (remain > 0 && !s_stop_requested && !s_hid_failed) {
        size_t used = 0;
        uint32_t cp = airkey_utf8_next(p, remain, &used);
        type_codepoint(cp);
        p += used;
        remain -= used;
    }
    flush_ascii_rollover();
}

/* 转义多行文本命令（TEXTN:）：支持 \\n(回车)、\\t(Tab)、\\\\(反斜杠)，消除多行逐次 BLE 往返停顿 */
void handle_text_escaped(const char *payload)
{
    const uint8_t *p = (const uint8_t *)payload;
    size_t remain = strlen(payload);
    if (s_unicode_mode == UNI_MODE_HOOK) {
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
                        send_hook_raw_frame(s_hook_utf8_chunk, chunk_len);
                        chunk_len = 0;
                        if (s_stop_requested || s_hid_failed) break;
                    }
                    s_hook_utf8_chunk[chunk_len++] = decoded;
                    p += 2;
                    remain -= 2;
                    continue;
                }
            }
            size_t used = 0;
            uint32_t cp = airkey_utf8_next(p, remain, &used);
            if (cp != 0 && used > 0 && used <= HOOK_CHUNK_MAX_UTF8) {
                if (chunk_len + used > HOOK_CHUNK_MAX_UTF8) {
                    send_hook_raw_frame(s_hook_utf8_chunk, chunk_len);
                    chunk_len = 0;
                    if (s_stop_requested || s_hid_failed) break;
                }
                memcpy(s_hook_utf8_chunk + chunk_len, p, used);
                chunk_len += used;
            }
            p += used;
            remain -= used;
        }
        if (chunk_len > 0 && !s_stop_requested && !s_hid_failed) {
            send_hook_raw_frame(s_hook_utf8_chunk, chunk_len);
        }
        airkey_secure_zero(s_hook_utf8_chunk, sizeof(s_hook_utf8_chunk));
        flush_ascii_rollover();
        return;
    }
    while (remain > 0 && !s_stop_requested && !s_hid_failed) {
        if (p[0] == '\\' && remain >= 2) {
            char esc = (char)p[1];
            if (esc == 'n') {
                flush_ascii_rollover();
                wait_after_alt_before_plain_for(KEY_RETURN);
                hid_press(0, KEY_RETURN);
                p += 2;
                remain -= 2;
                continue;
            } else if (esc == 't') {
                flush_ascii_rollover();
                wait_after_alt_before_plain_for(KEY_TAB);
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
    flush_ascii_rollover();
}

/* ================= USB HID（TinyUSB 描述符与回调）================= */
static const uint8_t hid_report_descriptor[] = {
    TUD_HID_REPORT_DESC_KEYBOARD(HID_REPORT_ID(1))
};

#if ENABLE_BIDIRECTIONAL_HID
static const uint8_t raw_hid_report_descriptor[] = {
    TUD_HID_REPORT_DESC_GENERIC_INOUT(CLIP_USB_FRAME_SIZE)
};

/* 并行纯 HID 数据车道 1/2（UsagePage 0xFF01 / 0xFF02：64B OUT + 8B 规范占位 IN，完全免驱且不影响旧脚本匹配 0xFF00） */
static const uint8_t raw_hid_lane1_report_descriptor[] = {
    0x06, 0x01, 0xFF, /* Usage Page (Vendor Defined 0xFF01) */
    0x09, 0x01,       /* Usage (0x01) */
    0xA1, 0x01,       /* Collection (Application) */
    0x09, 0x02,       /*   Usage (0x02) */
    0x15, 0x00,       /*   Logical Minimum (0) */
    0x26, 0xFF, 0x00, /*   Logical Maximum (255) */
    0x75, 0x08,       /*   Report Size (8) */
    0x95, 0x08,       /*   Report Count (8B dummy IN) */
    0x81, 0x02,       /*   Input (Data, Var, Abs) */
    0x09, 0x03,       /*   Usage (0x03) */
    0x95, 0x40,       /*   Report Count (64B OUT) */
    0x91, 0x02,       /*   Output (Data, Var, Abs) */
    0xC0              /* End Collection */
};

static const uint8_t raw_hid_lane2_report_descriptor[] = {
    0x06, 0x02, 0xFF, /* Usage Page (Vendor Defined 0xFF02) */
    0x09, 0x01,       /* Usage (0x01) */
    0xA1, 0x01,       /* Collection (Application) */
    0x09, 0x02,       /*   Usage (0x02) */
    0x15, 0x00,       /*   Logical Minimum (0) */
    0x26, 0xFF, 0x00, /*   Logical Maximum (255) */
    0x75, 0x08,       /*   Report Size (8) */
    0x95, 0x08,       /*   Report Count (8B dummy IN) */
    0x81, 0x02,       /*   Input (Data, Var, Abs) */
    0x09, 0x03,       /*   Usage (0x03) */
    0x95, 0x40,       /*   Report Count (64B OUT) */
    0x91, 0x02,       /*   Output (Data, Var, Abs) */
    0xC0              /* End Collection */
};

/* 并行数据车道接口描述符：64B Interrupt OUT (1ms 满速) + 8B 占位 Interrupt IN (32ms 零带宽负担且省 DWC2 TX FIFO) */
#define AIRKEY_HID_BULK_LANE_DESC(_itfnum, _stridx, _report_desc_len, _epout, _epin) \
    9, TUSB_DESC_INTERFACE, _itfnum, 0, 2, TUSB_CLASS_HID, 0, HID_ITF_PROTOCOL_NONE, _stridx, \
    9, HID_DESC_TYPE_HID, U16_TO_U8S_LE(0x0111), 0, 1, HID_DESC_TYPE_REPORT, U16_TO_U8S_LE(_report_desc_len), \
    7, TUSB_DESC_ENDPOINT, _epout, TUSB_XFER_INTERRUPT, U16_TO_U8S_LE(CLIP_USB_FRAME_SIZE), 1, \
    7, TUSB_DESC_ENDPOINT, _epin,  TUSB_XFER_INTERRUPT, U16_TO_U8S_LE(8), 32

/* 双向复合模式使用独立 USB PID；升级至 4 接口（键盘 + 3 车道 Raw HID）后递增 bcdDevice=0x0200，触发 Windows PnP 干净刷新接口枚举 */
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
    .bcdDevice = 0x0200,
    .iManufacturer = 0x01,
    .iProduct = 0x02,
    .iSerialNumber = 0x03,
    .bNumConfigurations = 0x01,
};

#define TUSB_DESC_TOTAL_LEN (TUD_CONFIG_DESC_LEN + TUD_HID_DESC_LEN + (3 * TUD_HID_INOUT_DESC_LEN))

static const char *hid_string_descriptor[8] = {
    (char[]){0x09, 0x04},              /* 语言：en-US */
    BRIDGE_USB_MANUFACTURER,           /* 厂商（规整英文） */
    s_usb_product_name,                /* 产品名（规整英文） */
    s_serial_str,                      /* 唯一序列号（默认取 BLE MAC 后 4 位） */
    "HID Keyboard",                    /* 接口 0：标准 HID 键盘 */
    "Airkey Raw HID",                  /* 接口 1：主控/双向 Raw HID 车道 0 (0xFF00) */
    "Airkey Raw HID L1",               /* 接口 2：并行高速数据车道 1 (0xFF01) */
    "Airkey Raw HID L2",               /* 接口 3：并行高速数据车道 2 (0xFF02) */
};

static const uint8_t hid_configuration_descriptor[] = {
    TUD_CONFIG_DESCRIPTOR(1, 4, 0, TUSB_DESC_TOTAL_LEN, TUSB_DESC_CONFIG_ATT_REMOTE_WAKEUP, 100),
    TUD_HID_DESCRIPTOR(0, 4, HID_ITF_PROTOCOL_NONE, sizeof(hid_report_descriptor), 0x81, 16, 1),
    TUD_HID_INOUT_DESCRIPTOR(1, 5, HID_ITF_PROTOCOL_NONE, sizeof(raw_hid_report_descriptor), 0x02, 0x82, CLIP_USB_FRAME_SIZE, 1),
    AIRKEY_HID_BULK_LANE_DESC(2, 6, sizeof(raw_hid_lane1_report_descriptor), 0x03, 0x83),
    AIRKEY_HID_BULK_LANE_DESC(3, 7, sizeof(raw_hid_lane2_report_descriptor), 0x04, 0x84),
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
    if (instance == 2) {
        return raw_hid_lane1_report_descriptor;
    }
    if (instance == 3) {
        return raw_hid_lane2_report_descriptor;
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
    s_num_lock_toggle_failed = false;
    s_caps_lock_known = false;
    s_caps_lock_on = false;
    s_last_was_alt_combo = false;
    reset_host_os_detection();
#if ENABLE_BIDIRECTIONAL_HID
    pc_helper_clear_lease();
    raw_rsp_queue_reset();
    clip_clear_rx_on_usb_reset();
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
    if (instance >= 1u && instance <= 3u) {
        (void)report_id;
        /* Interrupt OUT 端点回调传入 report_type=0 (INVALID)，Control SET_REPORT 传入 OUTPUT；3 车道并行汇入乱序重组器 */
        clip_handle_usb_frame(buffer, bufsize);
        return;
    }
#endif
    if (instance == 0 &&
        (report_id == 0 || report_id == REPORT_ID_KEYBOARD) &&
        report_type == HID_REPORT_TYPE_OUTPUT &&
        buffer && bufsize > 0) {
        TickType_t now = xTaskGetTickCount();
        uint8_t led_bits = (report_id == 0 && bufsize >= 2u && buffer[0] == REPORT_ID_KEYBOARD)
            ? buffer[1] : buffer[0];
        bool num_on = (led_bits & 0x01u) != 0;
        bool caps_on = (led_bits & 0x02u) != 0;
        uint32_t led_cnt = 0;
        uint8_t os_snap = HOST_OS_UNKNOWN;
        s_num_lock_on = num_on;
        s_num_lock_known = true;
        if (num_on) s_num_lock_toggle_failed = false;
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
            /* 排除 macOS 亮 CapsLock 插入时发送的 {0x02}（caps_on=1, num_on=0），避免将 Mac 误判为 Windows */
            if (num_on || (early_init_led && !caps_on && s_detected_host_os == HOST_OS_UNKNOWN)) {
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
