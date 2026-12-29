#include "protocol_core.h"

#include <ctype.h>
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/* ---------- 原子整包环形缓冲 ---------- */
void airkey_rb_init(airkey_rb_t *rb, uint8_t *backing, size_t cap)
{
    if (!rb) return;
    rb->buf = backing;
    rb->cap = (backing && cap >= 2u) ? cap : 0u;
    rb->head = 0u;
    rb->tail = 0u;
}

void airkey_rb_clear(airkey_rb_t *rb)
{
    if (!rb) return;
    rb->head = 0u;
    rb->tail = 0u;
}

size_t airkey_rb_free(const airkey_rb_t *rb)
{
    if (!rb || !rb->buf || rb->cap < 2u) return 0u;
    size_t head = rb->head;
    size_t tail = rb->tail;
    return (tail > head) ? (tail - head - 1u) : (rb->cap - head + tail - 1u);
}

size_t airkey_rb_used(const airkey_rb_t *rb)
{
    if (!rb || !rb->buf || rb->cap < 2u) return 0u;
    size_t head = rb->head;
    size_t tail = rb->tail;
    return (head >= tail) ? (head - tail) : (rb->cap - tail + head);
}

size_t airkey_rb_push_atomic(airkey_rb_t *rb, const uint8_t *data, size_t len)
{
    if (!rb || !rb->buf || rb->cap < 2u || !data || len == 0u) return 0u;
    if (airkey_rb_free(rb) < len) return 0u;
    size_t head = rb->head;
    size_t first = rb->cap - head;
    if (first > len) first = len;
    memcpy(rb->buf + head, data, first);
    if (len > first) {
        memcpy(rb->buf, data + first, len - first);
    }
    head += len;
    if (head >= rb->cap) head -= rb->cap;
    rb->head = head;
    return len;
}

bool airkey_rb_pop(airkey_rb_t *rb, uint8_t *out)
{
    if (!rb || !rb->buf || rb->cap < 2u || !out) return false;
    if (rb->head == rb->tail) return false;
    *out = rb->buf[rb->tail];
    rb->tail = (rb->tail + 1u) % rb->cap;
    return true;
}

size_t airkey_rb_pop_bulk(airkey_rb_t *rb, uint8_t *out, size_t max_len)
{
    if (!rb || !rb->buf || rb->cap < 2u || !out || max_len == 0u) return 0u;
    size_t avail = airkey_rb_used(rb);
    if (avail == 0u) return 0u;
    size_t take = (avail < max_len) ? avail : max_len;
    size_t tail = rb->tail;
    size_t first = rb->cap - tail;
    if (first > take) first = take;
    memcpy(out, rb->buf + tail, first);
    if (take > first) {
        memcpy(out + first, rb->buf, take - first);
    }
    tail += take;
    if (tail >= rb->cap) tail -= rb->cap;
    rb->tail = tail;
    return take;
}

/* ---------- CRC-16/CCITT-FALSE (256 项 .rodata 查表, poly=0x1021, init=0xFFFF) ---------- */
static const uint16_t s_crc16_table[256] = {
    0x0000u, 0x1021u, 0x2042u, 0x3063u, 0x4084u, 0x50A5u, 0x60C6u, 0x70E7u,
    0x8108u, 0x9129u, 0xA14Au, 0xB16Bu, 0xC18Cu, 0xD1ADu, 0xE1CEu, 0xF1EFu,
    0x1231u, 0x0210u, 0x3273u, 0x2252u, 0x52B5u, 0x4294u, 0x72F7u, 0x62D6u,
    0x9339u, 0x8318u, 0xB37Bu, 0xA35Au, 0xD3BDu, 0xC39Cu, 0xF3FFu, 0xE3DEu,
    0x2462u, 0x3443u, 0x0420u, 0x1401u, 0x64E6u, 0x74C7u, 0x44A4u, 0x5485u,
    0xA56Au, 0xB54Bu, 0x8528u, 0x9509u, 0xE5EEu, 0xF5CFu, 0xC5ACu, 0xD58Du,
    0x3653u, 0x2672u, 0x1611u, 0x0630u, 0x76D7u, 0x66F6u, 0x5695u, 0x46B4u,
    0xB75Bu, 0xA77Au, 0x9719u, 0x8738u, 0xF7DFu, 0xE7FEu, 0xD79Du, 0xC7BCu,
    0x48C4u, 0x58E5u, 0x6886u, 0x78A7u, 0x0840u, 0x1861u, 0x2802u, 0x3823u,
    0xC9CCu, 0xD9EDu, 0xE98Eu, 0xF9AFu, 0x8948u, 0x9969u, 0xA90Au, 0xB92Bu,
    0x5AF5u, 0x4AD4u, 0x7AB7u, 0x6A96u, 0x1A71u, 0x0A50u, 0x3A33u, 0x2A12u,
    0xDBFDu, 0xCBDCu, 0xFBBFu, 0xEB9Eu, 0x9B79u, 0x8B58u, 0xBB3Bu, 0xAB1Au,
    0x6CA6u, 0x7C87u, 0x4CE4u, 0x5CC5u, 0x2C22u, 0x3C03u, 0x0C60u, 0x1C41u,
    0xEDAEu, 0xFD8Fu, 0xCDECu, 0xDDCDu, 0xAD2Au, 0xBD0Bu, 0x8D68u, 0x9D49u,
    0x7E97u, 0x6EB6u, 0x5ED5u, 0x4EF4u, 0x3E13u, 0x2E32u, 0x1E51u, 0x0E70u,
    0xFF9Fu, 0xEFBEu, 0xDFDDu, 0xCFFCu, 0xBF1Bu, 0xAF3Au, 0x9F59u, 0x8F78u,
    0x9188u, 0x81A9u, 0xB1CAu, 0xA1EBu, 0xD10Cu, 0xC12Du, 0xF14Eu, 0xE16Fu,
    0x1080u, 0x00A1u, 0x30C2u, 0x20E3u, 0x5004u, 0x4025u, 0x7046u, 0x6067u,
    0x83B9u, 0x9398u, 0xA3FBu, 0xB3DAu, 0xC33Du, 0xD31Cu, 0xE37Fu, 0xF35Eu,
    0x02B1u, 0x1290u, 0x22F3u, 0x32D2u, 0x4235u, 0x5214u, 0x6277u, 0x7256u,
    0xB5EAu, 0xA5CBu, 0x95A8u, 0x8589u, 0xF56Eu, 0xE54Fu, 0xD52Cu, 0xC50Du,
    0x34E2u, 0x24C3u, 0x14A0u, 0x0481u, 0x7466u, 0x6447u, 0x5424u, 0x4405u,
    0xA7DBu, 0xB7FAu, 0x8799u, 0x97B8u, 0xE75Fu, 0xF77Eu, 0xC71Du, 0xD73Cu,
    0x26D3u, 0x36F2u, 0x0691u, 0x16B0u, 0x6657u, 0x7676u, 0x4615u, 0x5634u,
    0xD94Cu, 0xC96Du, 0xF90Eu, 0xE92Fu, 0x99C8u, 0x89E9u, 0xB98Au, 0xA9ABu,
    0x5844u, 0x4865u, 0x7806u, 0x6827u, 0x18C0u, 0x08E1u, 0x3882u, 0x28A3u,
    0xCB7Du, 0xDB5Cu, 0xEB3Fu, 0xFB1Eu, 0x8BF9u, 0x9BD8u, 0xABBBu, 0xBB9Au,
    0x4A75u, 0x5A54u, 0x6A37u, 0x7A16u, 0x0AF1u, 0x1AD0u, 0x2AB3u, 0x3A92u,
    0xFD2Eu, 0xED0Fu, 0xDD6Cu, 0xCD4Du, 0xBDAAu, 0xAD8Bu, 0x9DE8u, 0x8DC9u,
    0x7C26u, 0x6C07u, 0x5C64u, 0x4C45u, 0x3CA2u, 0x2C83u, 0x1CE0u, 0x0CC1u,
    0xEF1Fu, 0xFF3Eu, 0xCF5Du, 0xDF7Cu, 0xAF9Bu, 0xBFBAu, 0x8FD9u, 0x9FF8u,
    0x6E17u, 0x7E36u, 0x4E55u, 0x5E74u, 0x2E93u, 0x3EB2u, 0x0ED1u, 0x1EF0u,
};

uint16_t airkey_crc16_ccitt(const uint8_t *data, size_t len)
{
    uint16_t crc = 0xFFFFu;
    if (!data) return crc;
    for (size_t i = 0; i < len; i++) {
        crc = (uint16_t)((crc << 8) ^ s_crc16_table[((crc >> 8) ^ data[i]) & 0xFFu]);
    }
    return crc;
}

/* ---------- 严格无符号整数解析 ---------- */
bool airkey_parse_uint_strict(const char *s, int base, uint32_t *out)
{
    if (!s || !out) return false;
    while (*s == ' ' || *s == '\t') s++;
    if (*s == '\0' || *s == '-' || *s == '+' || isspace((unsigned char)*s)) return false;
    errno = 0;
    char *end = NULL;
    unsigned long v = strtoul(s, &end, base);
    if (errno == ERANGE || end == s || *end != '\0' || v > UINT32_MAX) return false;
    *out = (uint32_t)v;
    return true;
}

/* ---------- 严格 UTF-8 编解码 ---------- */
uint32_t airkey_utf8_next(const uint8_t *s, size_t len, size_t *consumed)
{
    if (!s || len == 0u) {
        if (consumed) *consumed = 0u;
        return 0u;
    }
    uint8_t c = s[0];
    if (c < 0x80u) {
        if (consumed) *consumed = 1u;
        return c;
    }
    if ((c & 0xE0u) == 0xC0u && len >= 2u && (s[1] & 0xC0u) == 0x80u) {
        uint32_t cp = ((uint32_t)(c & 0x1Fu) << 6) | (uint32_t)(s[1] & 0x3Fu);
        if (cp >= 0x80u) {
            if (consumed) *consumed = 2u;
            return cp;
        }
    } else if ((c & 0xF0u) == 0xE0u && len >= 3u &&
               (s[1] & 0xC0u) == 0x80u && (s[2] & 0xC0u) == 0x80u) {
        uint32_t cp = ((uint32_t)(c & 0x0Fu) << 12) |
                      ((uint32_t)(s[1] & 0x3Fu) << 6) |
                      (uint32_t)(s[2] & 0x3Fu);
        if (cp >= 0x800u && !(cp >= 0xD800u && cp <= 0xDFFFu)) {
            if (consumed) *consumed = 3u;
            return cp;
        }
    } else if ((c & 0xF8u) == 0xF0u && len >= 4u &&
               (s[1] & 0xC0u) == 0x80u && (s[2] & 0xC0u) == 0x80u && (s[3] & 0xC0u) == 0x80u) {
        uint32_t cp = ((uint32_t)(c & 0x07u) << 18) |
                      ((uint32_t)(s[1] & 0x3Fu) << 12) |
                      ((uint32_t)(s[2] & 0x3Fu) << 6) |
                      (uint32_t)(s[3] & 0x3Fu);
        if (cp >= 0x10000u && cp <= 0x10FFFFu) {
            if (consumed) *consumed = 4u;
            return cp;
        }
    }
    if (consumed) *consumed = 1u;
    return 0u;
}

size_t airkey_encode_utf8_cp(uint32_t cp, uint8_t out[4])
{
    if (!out || cp == 0u || cp > 0x10FFFFu || (cp >= 0xD800u && cp <= 0xDFFFu)) return 0u;
    if (cp < 0x80u) {
        out[0] = (uint8_t)cp;
        return 1u;
    } else if (cp < 0x800u) {
        out[0] = (uint8_t)(0xC0u | (cp >> 6));
        out[1] = (uint8_t)(0x80u | (cp & 0x3Fu));
        return 2u;
    } else if (cp < 0x10000u) {
        out[0] = (uint8_t)(0xE0u | (cp >> 12));
        out[1] = (uint8_t)(0x80u | ((cp >> 6) & 0x3Fu));
        out[2] = (uint8_t)(0x80u | (cp & 0x3Fu));
        return 3u;
    } else {
        out[0] = (uint8_t)(0xF0u | (cp >> 18));
        out[1] = (uint8_t)(0x80u | ((cp >> 12) & 0x3Fu));
        out[2] = (uint8_t)(0x80u | ((cp >> 6) & 0x3Fu));
        out[3] = (uint8_t)(0x80u | (cp & 0x3Fu));
        return 4u;
    }
}

uint32_t airkey_gbk_clinical_fallback_cp(uint32_t cp)
{
    switch (cp) {
        case 0x2080u: return '0';
        case 0x2081u: return '1';
        case 0x2082u: return '2'; /* ₂ (SpO₂ / CO₂) */
        case 0x2083u: return '3';
        case 0x2084u: return '4';
        case 0x2085u: return '5';
        case 0x2086u: return '6';
        case 0x2087u: return '7';
        case 0x2088u: return '8';
        case 0x2089u: return '9';
        case 0x2070u: return '0'; /* ⁰ */
        case 0x00B9u: return '1';
        case 0x00B2u: return '2'; /* ² (kg/m²) */
        case 0x00B3u: return '3'; /* ³ (cm³) */
        case 0x2074u: return '4';
        case 0x2075u: return '5';
        case 0x2076u: return '6';
        case 0x2077u: return '7';
        case 0x2078u: return '8';
        case 0x2079u: return '9';
        case 0x207Au: return '+'; /* ⁺ (K⁺ / Na⁺) */
        case 0x207Bu: return '-'; /* ⁻ (Cl⁻ / HCO₃⁻) */
        case 0x2022u: return 0x00B7u; /* • -> · */
        case 0x00A0u: return ' ';
        default: return 0u;
    }
}

/* ---------- Hook Base32 & Base64 ---------- */
size_t airkey_hook_base32_encode_syms(const uint8_t *data, size_t len, uint8_t *out_syms, size_t out_cap)
{
    if (!data || !out_syms || len == 0u) return 0u;
    if (len > (SIZE_MAX - 4u) / 8u) return 0u;
    size_t needed = (len * 8u + 4u) / 5u;
    if (out_cap < needed) return 0u;
    size_t pos = 0u;
    uint32_t bit_buf = 0u;
    int bit_count = 0;
    for (size_t i = 0; i < len; i++) {
        bit_buf = (bit_buf << 8) | data[i];
        bit_count += 8;
        while (bit_count >= 5) {
            bit_count -= 5;
            out_syms[pos++] = (uint8_t)((bit_buf >> bit_count) & 0x1Fu);
        }
        bit_buf &= (bit_count > 0) ? ((1u << bit_count) - 1u) : 0u;
    }
    if (bit_count > 0) {
        out_syms[pos++] = (uint8_t)((bit_buf << (5 - bit_count)) & 0x1Fu);
    }
    return pos;
}

uint8_t airkey_hook_b32_to_usage(uint8_t sym)
{
    if (sym < 26u) return (uint8_t)(0x04u + sym); /* KEY_A .. KEY_Z */
    if (sym < 32u) return (uint8_t)(0x1Fu + (sym - 26u)); /* '2'..'7' */
    return 0u;
}

uint8_t airkey_hook_hi_to_usage(uint8_t nibble)
{
    if (nibble < 16u) return (uint8_t)(0x04u + nibble); /* Bank H: KEY_A .. KEY_P */
    return 0u;
}

uint8_t airkey_hook_lo_to_usage(uint8_t nibble)
{
    if (nibble < 10u) return (uint8_t)(0x14u + nibble); /* Bank L[0..9]: KEY_Q .. KEY_Z */
    if (nibble < 16u) return (uint8_t)(0x1Fu + (nibble - 10u)); /* Bank L[10..15]: '2' .. '7' */
    return 0u;
}

int airkey_b64_char_val(char c)
{
    if (c >= 'A' && c <= 'Z') return c - 'A';
    if (c >= 'a' && c <= 'z') return (c - 'a') + 26;
    if (c >= '0' && c <= '9') return (c - '0') + 52;
    if (c == '+') return 62;
    if (c == '/') return 63;
    return -1;
}

bool airkey_b64_decode(const char *b64, uint8_t *out, size_t out_cap, size_t *out_len)
{
    if (!b64 || !out || !out_len) return false;
    char quad[4];
    int qlen = 0;
    size_t pos = 0u;
    bool finished = false;
    for (const char *p = b64; *p; p++) {
        char c = *p;
        if (c == ' ' || c == '\t' || c == '\r' || c == '\n') continue;
        if (finished) goto fail; /* '=' 填充后严禁出现任何非空白字符 */
        quad[qlen++] = c;
        if (qlen == 4) {
            int v0 = airkey_b64_char_val(quad[0]);
            int v1 = airkey_b64_char_val(quad[1]);
            if (v0 < 0 || v1 < 0) goto fail;
            if (quad[2] == '=') {
                if (quad[3] != '=' || (v1 & 0x0F) != 0) goto fail;
                if (pos >= out_cap) goto fail;
                out[pos++] = (uint8_t)((v0 << 2) | (v1 >> 4));
                finished = true;
            } else if (quad[3] == '=') {
                int v2 = airkey_b64_char_val(quad[2]);
                if (v2 < 0 || (v2 & 0x03) != 0) goto fail;
                if (out_cap - pos < 2u) goto fail;
                out[pos++] = (uint8_t)((v0 << 2) | (v1 >> 4));
                out[pos++] = (uint8_t)(((v1 & 0x0F) << 4) | (v2 >> 2));
                finished = true;
            } else {
                int v2 = airkey_b64_char_val(quad[2]);
                int v3 = airkey_b64_char_val(quad[3]);
                if (v2 < 0 || v3 < 0) goto fail;
                if (out_cap - pos < 3u) goto fail;
                out[pos++] = (uint8_t)((v0 << 2) | (v1 >> 4));
                out[pos++] = (uint8_t)(((v1 & 0x0F) << 4) | (v2 >> 2));
                out[pos++] = (uint8_t)(((v2 & 0x03) << 6) | v3);
            }
            qlen = 0;
        }
    }
    if (qlen != 0) goto fail; /* 非 4 字节整数倍长度拒绝 */
    *out_len = pos;
    return true;
fail:
    airkey_secure_zero(out, pos);
    *out_len = 0u;
    return false;
}

/* ---------- 命令行辅助 ---------- */
bool airkey_contains_stop_command(const uint8_t *data, size_t len)
{
    if (!data || len < 4u) return false;
    size_t s = 0u;
    size_t e = len;
    while (s < e && (data[s] == '\n' || data[s] == '\r' || data[s] == ' ' || data[s] == '\t')) s++;
    while (e > s && (data[e - 1u] == '\n' || data[e - 1u] == '\r' || data[e - 1u] == ' ' || data[e - 1u] == '\t')) e--;
    if (e - s != 4u) return false;
    const char expected[4] = {'S', 'T', 'O', 'P'};
    for (size_t i = 0; i < 4u; i++) {
        uint8_t ch = data[s + i];
        if (ch >= 'a' && ch <= 'z') ch = (uint8_t)(ch - ('a' - 'A'));
        if (ch != (uint8_t)expected[i]) return false;
    }
    return true;
}

bool airkey_is_ble_stop_packet(const uint8_t *data, size_t len, bool at_line_start)
{
    if (!data || len < 4u) return false;
    bool has_leading_eol = (data[0] == '\n' || data[0] == '\r');
    if (!has_leading_eol && !at_line_start) return false;
    return airkey_contains_stop_command(data, len);
}

void airkey_trim_trailing_spaces(char *s)
{
    if (!s) return;
    size_t len = strlen(s);
    while (len > 0u && (s[len - 1u] == ' ' || s[len - 1u] == '\t' || s[len - 1u] == '\r')) {
        s[--len] = '\0';
    }
}

size_t airkey_debug_next_chunk(const char *body, size_t offset, size_t max_body_len,
                               char *out, size_t out_cap)
{
    if (!body || !out || max_body_len == 0u || out_cap <= 1u) return 0u;
    size_t total = strlen(body);
    if (offset >= total) return 0u;
    size_t cap = max_body_len;
    if (cap >= out_cap) cap = out_cap - 1u;
    size_t rem = total - offset;
    size_t take = (rem <= cap) ? rem : cap;
    if (take < rem) {
        size_t cut = take;
        while (cut > 0u && body[offset + cut - 1u] != ' ') {
            cut--;
        }
        if (cut > 0u) {
            take = cut;
        }
    }
    memcpy(out, body + offset, take);
    out[take] = '\0';
    return take;
}

/* ---------- 双向剪贴板 V2 帧编解码（V1 兼容） ---------- */
uint32_t airkey_clip_decode_usb_len32(const uint8_t *raw, size_t len)
{
    if (!raw || len < 6u) return 0u;
    uint32_t lo = (uint32_t)raw[4] | ((uint32_t)raw[5] << 8);
    uint32_t hi = (len >= 8u) ? ((uint32_t)raw[6] | ((uint32_t)raw[7] << 8)) : 0u;
    return lo | (hi << 16);
}

void airkey_clip_encode_usb_len32(uint8_t *frame, size_t frame_cap, uint32_t total_len)
{
    if (!frame || frame_cap < 6u) return;
    frame[4] = (uint8_t)(total_len & 0xFFu);
    frame[5] = (uint8_t)((total_len >> 8) & 0xFFu);
    if (frame_cap >= 8u) {
        frame[6] = (uint8_t)((total_len >> 16) & 0xFFu);
        frame[7] = (uint8_t)((total_len >> 24) & 0xFFu);
    }
}

bool airkey_clip_decode_usb_start_crc(const uint8_t *raw, size_t len, uint16_t *crc_out)
{
    if (!raw || len < 12u) return false;
    if (raw[8] != 0x43u || raw[9] != 0x52u) return false; /* Magic 'C', 'R' */
    if (crc_out) {
        *crc_out = (uint16_t)raw[10] | ((uint16_t)raw[11] << 8);
    }
    return true;
}

void airkey_clip_build_ble_start(uint8_t out[10], uint8_t msg_id, uint32_t total_len,
                                 uint16_t crc16, uint16_t total_chunks, uint8_t flags)
{
    if (!out) return;
    out[0] = 0xC1u;
    out[1] = msg_id;
    out[2] = (uint8_t)(total_len & 0xFFu);
    out[3] = (uint8_t)((total_len >> 8) & 0xFFu);
    out[4] = (uint8_t)(crc16 & 0xFFu);
    out[5] = (uint8_t)((crc16 >> 8) & 0xFFu);
    out[6] = (uint8_t)(total_chunks & 0xFFu);
    out[7] = (uint8_t)((total_chunks >> 8) & 0xFFu);
    out[8] = flags;
    out[9] = (uint8_t)((total_len >> 16) & 0xFFu);
}

bool airkey_clip_requires_v2(uint32_t wire_len, uint8_t flags, uint8_t deflate_mask)
{
    return (wire_len > (32u * 1024u)) || ((flags & deflate_mask) != 0u);
}

bool airkey_clip_rx_map_init(airkey_clip_rx_map_t *m, uint32_t total_len)
{
    if (!m || total_len == 0u) return false;
    uint32_t frames = (total_len + (AIRKEY_CLIP_USB_PAYLOAD_MAX - 1u)) / AIRKEY_CLIP_USB_PAYLOAD_MAX;
    if (frames == 0u || frames > AIRKEY_CLIP_MAX_FRAMES) return false;
    size_t bbytes = (size_t)((frames + 7u) / 8u);
    memset(m->bitmap, 0, bbytes);
    m->total_len = total_len;
    m->total_frames = (uint16_t)frames;
    m->received_frames = 0u;
    m->contig_frames = 0u;
    m->contig_bytes = 0u;
    return true;
}

airkey_clip_frame_rc_t airkey_clip_rx_map_place(airkey_clip_rx_map_t *m, uint16_t seq, uint8_t plen,
                                                const uint8_t *payload, uint8_t *dst_buf, size_t dst_cap)
{
    if (!m || !payload || !dst_buf || m->total_frames == 0u || seq >= m->total_frames) {
        return AIRKEY_CLIP_FRAME_ERR;
    }
    uint32_t offset = (uint32_t)seq * AIRKEY_CLIP_USB_PAYLOAD_MAX;
    uint32_t rem = m->total_len - offset;
    uint8_t expected_plen = (rem > AIRKEY_CLIP_USB_PAYLOAD_MAX) ? (uint8_t)AIRKEY_CLIP_USB_PAYLOAD_MAX : (uint8_t)rem;
    if (plen != expected_plen || (size_t)offset + (size_t)plen > dst_cap) {
        return AIRKEY_CLIP_FRAME_ERR;
    }
    uint8_t mask = (uint8_t)(1u << (seq & 7u));
    if ((m->bitmap[seq >> 3] & mask) != 0u) {
        return AIRKEY_CLIP_FRAME_DUP;
    }
    memcpy(dst_buf + offset, payload, plen);
    m->bitmap[seq >> 3] |= mask;
    m->received_frames++;
    while (m->contig_frames < m->total_frames) {
        uint16_t cf = m->contig_frames;
        if ((m->bitmap[cf >> 3] & (uint8_t)(1u << (cf & 7u))) == 0u) {
            break;
        }
        m->contig_frames++;
    }
    if (m->contig_frames == m->total_frames) {
        m->contig_bytes = m->total_len;
    } else {
        m->contig_bytes = (uint32_t)m->contig_frames * AIRKEY_CLIP_USB_PAYLOAD_MAX;
    }
    return AIRKEY_CLIP_FRAME_OK;
}

bool airkey_clip_rx_map_complete(const airkey_clip_rx_map_t *m)
{
    return m && m->total_frames > 0u &&
           m->received_frames == m->total_frames &&
           m->contig_bytes == m->total_len;
}

size_t airkey_format_clip2_low_mtu(uint16_t cap_kb, char *out, size_t out_cap)
{
    if (!out || out_cap == 0u) return 0u;
    int n = snprintf(out, out_cap, "STATUS:CLIP2=%u", (unsigned)cap_kb);
    if (n < 0) {
        out[0] = '\0';
        return 0u;
    }
    size_t written = (size_t)n;
    return (written < out_cap) ? written : (out_cap - 1u);
}

void airkey_secure_zero(void *ptr, size_t len)
{
    if (!ptr || len == 0u) return;
    volatile uint8_t *p = (volatile uint8_t *)ptr;
    while (len--) {
        *p++ = 0u;
    }
}
