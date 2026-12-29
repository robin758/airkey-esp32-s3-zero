#include "../main/protocol_core.h"

#include <assert.h>
#include <stdio.h>
#include <string.h>

static void test_crc16(void)
{
    const uint8_t vec[] = "123456789";
    assert(airkey_crc16_ccitt(vec, 9) == 0x29B1u);
    assert(airkey_crc16_ccitt(vec, 0) == 0xFFFFu);
    assert(airkey_crc16_ccitt(NULL, 0) == 0xFFFFu);

    const uint8_t cn[] = "\xE6\x82\xA3\xE8\x80\x85"; /* 患者 */
    uint16_t c1 = airkey_crc16_ccitt(cn, sizeof(cn) - 1u);
    assert(c1 != 0xFFFFu);
}

static void test_parse_uint_strict(void)
{
    uint32_t v = 0;
    assert(airkey_parse_uint_strict("0", 10, &v) && v == 0u);
    assert(airkey_parse_uint_strict("  42", 10, &v) && v == 42u);
    assert(airkey_parse_uint_strict("4E00", 16, &v) && v == 0x4E00u);
    assert(airkey_parse_uint_strict("FFFFFFFF", 16, &v) && v == 0xFFFFFFFFu);

    /* Reject malformed, signed, control whitespace (\v/\f), trailing garbage, empty, overflow */
    assert(!airkey_parse_uint_strict("", 10, &v));
    assert(!airkey_parse_uint_strict("   ", 10, &v));
    assert(!airkey_parse_uint_strict("-1", 10, &v));
    assert(!airkey_parse_uint_strict("+5", 10, &v));
    assert(!airkey_parse_uint_strict("\v-1", 10, &v));
    assert(!airkey_parse_uint_strict("\f+5", 10, &v));
    assert(!airkey_parse_uint_strict("\n42", 10, &v));
    assert(!airkey_parse_uint_strict("12abc", 10, &v));
    assert(!airkey_parse_uint_strict("12 ", 10, &v));
    assert(!airkey_parse_uint_strict("100000000", 16, &v));
    assert(airkey_parse_uint_strict("0x4E2D", 0, &v) && v == 0x4E2Du);
}

static void test_utf8_and_fallback(void)
{
    size_t n = 0;
    const uint8_t ascii[] = "A";
    assert(airkey_utf8_next(ascii, 1, &n) == 'A' && n == 1u);

    /* 2-byte: U+00B2 (²) */
    const uint8_t sup2[] = {0xC2u, 0xB2u};
    assert(airkey_utf8_next(sup2, 2, &n) == 0x00B2u && n == 2u);
    assert(airkey_gbk_clinical_fallback_cp(0x00B2u) == '2');
    assert(airkey_gbk_clinical_fallback_cp(0x207Au) == '+');
    assert(airkey_gbk_clinical_fallback_cp(0x207Bu) == '-');
    assert(airkey_gbk_clinical_fallback_cp(0x2085u) == '5');
    assert(airkey_gbk_clinical_fallback_cp(0x2070u) == '0');

    /* 3-byte: U+4E2D (中) */
    const uint8_t zhong[] = {0xE4u, 0xB8u, 0xADu};
    assert(airkey_utf8_next(zhong, 3, &n) == 0x4E2Du && n == 3u);

    /* 4-byte: U+1F600 (😀) */
    const uint8_t emoji[] = {0xF0u, 0x9Fu, 0x98u, 0x80u};
    assert(airkey_utf8_next(emoji, 4, &n) == 0x1F600u && n == 4u);

    /* Reject overlong 2/3/4-byte encodings */
    const uint8_t overlong2[] = {0xC0u, 0xAFu};
    assert(airkey_utf8_next(overlong2, 2, &n) == 0u && n == 1u);
    const uint8_t overlong3[] = {0xE0u, 0x80u, 0xAFu};
    assert(airkey_utf8_next(overlong3, 3, &n) == 0u && n == 1u);
    const uint8_t overlong4[] = {0xF0u, 0x80u, 0x80u, 0xAFu};
    assert(airkey_utf8_next(overlong4, 4, &n) == 0u && n == 1u);

    /* Reject UTF-16 surrogates U+D800 / U+DFFF and > U+10FFFF */
    const uint8_t surrogate_lo[] = {0xEDu, 0xA0u, 0x80u};
    const uint8_t surrogate_hi[] = {0xEDu, 0xBFu, 0xBFu};
    const uint8_t above_max[] = {0xF4u, 0x90u, 0x80u, 0x80u};
    assert(airkey_utf8_next(surrogate_lo, 3, &n) == 0u && n == 1u);
    assert(airkey_utf8_next(surrogate_hi, 3, &n) == 0u && n == 1u);
    assert(airkey_utf8_next(above_max, 4, &n) == 0u && n == 1u);

    /* Reject truncated 3-byte sequence */
    assert(airkey_utf8_next(zhong, 2, &n) == 0u && n == 1u);

    /* Encode round-trip + surrogate rejection */
    uint8_t enc[4];
    assert(airkey_encode_utf8_cp(0xD800u, enc) == 0u);
    assert(airkey_encode_utf8_cp(0xDFFFu, enc) == 0u);
    assert(airkey_encode_utf8_cp(0x110000u, enc) == 0u);
    assert(airkey_encode_utf8_cp(0x1F600u, enc) == 4u);
    assert(memcmp(enc, emoji, 4) == 0);
}

static void test_ring_buffer_atomic(void)
{
    uint8_t backing[8];
    airkey_rb_t rb;
    airkey_rb_init(&rb, backing, sizeof(backing));
    /* Usable capacity is cap - 1 = 7 bytes */
    assert(airkey_rb_free(&rb) == 7u);
    assert(airkey_rb_used(&rb) == 0u);

    const uint8_t pkt5[] = "TEXT1";
    assert(airkey_rb_push_atomic(&rb, pkt5, 5u) == 5u);
    assert(airkey_rb_free(&rb) == 2u);

    /* Pushing 3 bytes when only 2 free must fail atomically (write 0 bytes!) */
    const uint8_t pkt3[] = "ABC";
    assert(airkey_rb_push_atomic(&rb, pkt3, 3u) == 0u);
    assert(airkey_rb_used(&rb) == 5u);

    uint8_t b = 0;
    assert(airkey_rb_pop(&rb, &b) && b == 'T');
    assert(airkey_rb_pop(&rb, &b) && b == 'E');
    assert(airkey_rb_free(&rb) == 4u);

    /* Wrap-around atomic write + bulk pop across boundary */
    assert(airkey_rb_push_atomic(&rb, pkt3, 3u) == 3u);
    assert(airkey_rb_used(&rb) == 6u);

    uint8_t bulk[8];
    assert(airkey_rb_pop_bulk(&rb, bulk, sizeof(bulk)) == 6u);
    assert(memcmp(bulk, "XT1ABC", 6u) == 0);
    assert(!airkey_rb_pop(&rb, &b));

    assert(airkey_rb_push_atomic(&rb, pkt5, 5u) == 5u);
    airkey_rb_clear(&rb);
    assert(airkey_rb_used(&rb) == 0u && airkey_rb_free(&rb) == 7u);
}

static void test_base32_and_base64(void)
{
    /* RFC 4648 exact vector: "foobar" -> MZXW6YTBOI (12,25,23,22,30,24,19,1,14,8) */
    const uint8_t rfc_in[] = "foobar";
    const uint8_t rfc_exp[10] = {12u, 25u, 23u, 22u, 30u, 24u, 19u, 1u, 14u, 8u};
    uint8_t syms[16];
    assert(airkey_hook_base32_encode_syms(rfc_in, 6u, syms, sizeof(syms)) == 10u);
    assert(memcmp(syms, rfc_exp, 10u) == 0);
    assert(airkey_hook_base32_encode_syms(rfc_in, 6u, syms, 9u) == 0u); /* out_cap too small */
    assert(airkey_hook_b32_to_usage(32u) == 0u); /* out-of-range sym rejected */

    const uint8_t payload[] = "Hi";
    uint16_t crc = airkey_crc16_ccitt(payload, 2u);
    uint8_t frame[4] = {'H', 'i', (uint8_t)(crc >> 8), (uint8_t)(crc & 0xFFu)};
    size_t n = airkey_hook_base32_encode_syms(frame, 4u, syms, sizeof(syms));
    assert(n == 7u);
    for (size_t i = 0; i < n; i++) {
        assert(syms[i] < 32u);
        uint8_t u = airkey_hook_b32_to_usage(syms[i]);
        assert((u >= 0x04u && u <= 0x1Du) || (u >= 0x1Fu && u <= 0x24u));
    }

    uint8_t dec[32];
    size_t dlen = 0;
    assert(airkey_b64_decode("SGVsbG8sIEFpcmtleSE=", dec, sizeof(dec), &dlen));
    assert(dlen == 14u && memcmp(dec, "Hello, Airkey!", 14u) == 0);
    assert(airkey_b64_decode("QQ==", dec, sizeof(dec), &dlen) && dlen == 1u && dec[0] == 'A');
    assert(airkey_b64_decode("QUI=", dec, sizeof(dec), &dlen) && dlen == 2u && memcmp(dec, "AB", 2u) == 0);
    assert(!airkey_b64_decode("SGVs!G8=", dec, sizeof(dec), &dlen));
    assert(!airkey_b64_decode("SGVs=G8=", dec, sizeof(dec), &dlen));
    assert(!airkey_b64_decode("SGVsbG8=", dec, 2u, &dlen)); /* overflow rejected */
    assert(!airkey_b64_decode("A", dec, sizeof(dec), &dlen)); /* len % 4 == 1 rejected */
    assert(!airkey_b64_decode("QQ", dec, sizeof(dec), &dlen)); /* missing padding rejected */
    assert(!airkey_b64_decode("====", dec, sizeof(dec), &dlen)); /* all padding rejected */
    assert(!airkey_b64_decode("QR==", dec, sizeof(dec), &dlen)); /* non-zero trailing pad bits rejected */
    assert(!airkey_b64_decode("QUJ=", dec, sizeof(dec), &dlen)); /* non-zero 2-bit pad rejected */

    /* Failed decode must securely zero partially written output bytes ("Hello" = 5 bytes) */
    memset(dec, 0xAA, sizeof(dec));
    dlen = 99u;
    assert(!airkey_b64_decode("SGVsbG8=!bad", dec, sizeof(dec), &dlen));
    assert(dlen == 0u);
    for (size_t i = 0; i < 5u; i++) {
        assert(dec[i] == 0u);
    }
    assert(dec[5] == 0xAAu);
}

static void test_stop_and_trim(void)
{
    assert(airkey_contains_stop_command((const uint8_t *)"STOP\n", 5u));
    assert(airkey_contains_stop_command((const uint8_t *)"\nSTOP\n", 6u));
    assert(!airkey_contains_stop_command((const uint8_t *)"TEXT:STOPPED\n", 13u));
    assert(!airkey_contains_stop_command((const uint8_t *)"TEXT:STOP\n", 10u));

    /* BLE chunk boundary STOP guard */
    assert(airkey_is_ble_stop_packet((const uint8_t *)"\nSTOP\n", 6u, false));
    assert(airkey_is_ble_stop_packet((const uint8_t *)"STOP\n", 5u, true));
    assert(!airkey_is_ble_stop_packet((const uint8_t *)"STOP\n", 5u, false));
    assert(!airkey_is_ble_stop_packet((const uint8_t *)"sToP\n", 5u, false));

    char buf[] = "KEY:ENTER \t\r";
    airkey_trim_trailing_spaces(buf);
    assert(strcmp(buf, "KEY:ENTER") == 0);
}

static void test_debug_chunking_lossless(void)
{
    const char *full =
        "mount=1 susp=0 ready=1 hidrdy=1 umod=4 spd=8 nl=1/1 cl=1/0 aalt=1 kroll=0 "
        "bidir=1 csub=1/1 phelp=1/2 os=MAC hz=1000 caps=TEXTN,HOOK sn=0123456789ABCDEF";
    char rebuilt[512];
    rebuilt[0] = '\0';
    size_t offset = 0u;
    size_t chunks = 0u;
    char part[32];
    /* Simulate MTU=23 (20B ATT payload - 5B "DBG+:" prefix = 15B body cap) */
    while (1) {
        size_t take = airkey_debug_next_chunk(full, offset, 15u, part, sizeof(part));
        if (take == 0u) break;
        assert(take <= 15u);
        assert(strlen(part) == take);
        assert(strlen(rebuilt) + take < sizeof(rebuilt));
        strcat(rebuilt, part);
        offset += take;
        chunks++;
    }
    assert(chunks >= 10u);
    assert(strcmp(rebuilt, full) == 0);

    /* Ensure single-chunk path fits without splitting when cap >= len */
    char one[256];
    assert(airkey_debug_next_chunk(full, 0u, 239u, one, sizeof(one)) == strlen(full));
    assert(strcmp(one, full) == 0);
    assert(airkey_debug_next_chunk(full, strlen(full), 15u, part, sizeof(part)) == 0u);
}

static void test_all_24_clinical_fallbacks(void)
{
    const struct { uint32_t cp; uint32_t expected; } table[] = {
        {0x2080u, '0'}, {0x2081u, '1'}, {0x2082u, '2'}, {0x2083u, '3'}, {0x2084u, '4'},
        {0x2085u, '5'}, {0x2086u, '6'}, {0x2087u, '7'}, {0x2088u, '8'}, {0x2089u, '9'},
        {0x2070u, '0'}, {0x00B9u, '1'}, {0x00B2u, '2'}, {0x00B3u, '3'}, {0x2074u, '4'},
        {0x2075u, '5'}, {0x2076u, '6'}, {0x2077u, '7'}, {0x2078u, '8'}, {0x2079u, '9'},
        {0x207Au, '+'}, {0x207Bu, '-'}, {0x2022u, 0x00B7u}, {0x00A0u, ' '}
    };
    for (size_t i = 0; i < sizeof(table) / sizeof(table[0]); i++) {
        assert(airkey_gbk_clinical_fallback_cp(table[i].cp) == table[i].expected);
    }
    assert(airkey_gbk_clinical_fallback_cp('A') == 0u);
}

static void test_clipboard_v2_framing(void)
{
    /* 1. V1 compatible <= 32 KiB frame */
    uint8_t usb_frame[64];
    memset(usb_frame, 0, sizeof(usb_frame));
    airkey_clip_encode_usb_len32(usb_frame, sizeof(usb_frame), 32768u);
    assert(usb_frame[4] == 0x00u && usb_frame[5] == 0x80u);
    assert(usb_frame[6] == 0x00u && usb_frame[7] == 0x00u);
    assert(airkey_clip_decode_usb_len32(usb_frame, sizeof(usb_frame)) == 32768u);
    assert(airkey_clip_decode_usb_len32(usb_frame, 6u) == 32768u);
    assert(!airkey_clip_requires_v2(32768u, 0x00u, 0x01u));

    /* 2. V2 > 64 KiB (128 KiB = 0x00020000) + Deflate flag */
    airkey_clip_encode_usb_len32(usb_frame, sizeof(usb_frame), 131072u);
    assert(usb_frame[4] == 0x00u && usb_frame[5] == 0x00u);
    assert(usb_frame[6] == 0x02u && usb_frame[7] == 0x00u);
    assert(airkey_clip_decode_usb_len32(usb_frame, sizeof(usb_frame)) == 131072u);
    assert(airkey_clip_requires_v2(131072u, 0x00u, 0x01u));
    assert(airkey_clip_requires_v2(1024u, 0x01u, 0x01u));
    assert(airkey_clip_requires_v2(1024u, 0x03u, 0x02u));
    assert(!airkey_clip_requires_v2(1024u, 0x01u, 0x02u));

    /* 3. Optional streaming START CRC magic 'C','R' (backward-compatible with V1/V2 scripts) */
    uint16_t parsed_crc = 0u;
    assert(!airkey_clip_decode_usb_start_crc(usb_frame, sizeof(usb_frame), &parsed_crc));
    usb_frame[8] = 'C';
    usb_frame[9] = 'R';
    usb_frame[10] = 0x34u;
    usb_frame[11] = 0x12u;
    assert(airkey_clip_decode_usb_start_crc(usb_frame, sizeof(usb_frame), &parsed_crc));
    assert(parsed_crc == 0x1234u);
    assert(!airkey_clip_decode_usb_start_crc(usb_frame, 11u, &parsed_crc));

    /* 4. BLE 0xC1 START header: 10 bytes, V1 has pkt[8..9]==0, V2 packs flags + byte2 */
    uint8_t ble_v1[10];
    airkey_clip_build_ble_start(ble_v1, 7u, 12345u, 0xBEEFu, 52u, 0x00u);
    assert(ble_v1[0] == 0xC1u && ble_v1[1] == 7u);
    assert(ble_v1[8] == 0x00u && ble_v1[9] == 0x00u);

    uint8_t ble_v2[10];
    airkey_clip_build_ble_start(ble_v2, 9u, 0x01F456u, 0x1234u, 255u, 0x01u);
    assert(ble_v2[0] == 0xC1u && ble_v2[1] == 9u);
    uint32_t decoded_len = (uint32_t)ble_v2[2] | ((uint32_t)ble_v2[3] << 8) | ((uint32_t)ble_v2[9] << 16);
    assert(decoded_len == 0x01F456u);
    assert(ble_v2[8] == 0x01u);
}

static void test_hook_v3_chord(void)
{
    /* Verify Bank H (0..15 -> a..p) and Bank L (0..15 -> q..z,2..7) are 100% disjoint, unique, and valid */
    uint8_t seen_hi[256] = {0};
    uint8_t seen_lo[256] = {0};
    for (uint8_t n = 0; n < 16u; n++) {
        uint8_t h = airkey_hook_hi_to_usage(n);
        uint8_t l = airkey_hook_lo_to_usage(n);
        assert(h >= 0x04u && h <= 0x13u);
        assert((l >= 0x14u && l <= 0x1Du) || (l >= 0x1Fu && l <= 0x24u));
        assert(h != l);
        assert(h != 0x6Eu && h != 0x6Fu && h != 0x29u);
        assert(l != 0x6Eu && l != 0x6Fu && l != 0x29u);
        assert(seen_hi[h] == 0u);
        assert(seen_lo[l] == 0u);
        seen_hi[h] = 1u;
        seen_lo[l] = 1u;
    }
    for (size_t u = 0; u < 256u; u++) {
        assert(!(seen_hi[u] && seen_lo[u]));
    }
    assert(airkey_hook_hi_to_usage(16u) == 0u);
    assert(airkey_hook_lo_to_usage(16u) == 0u);
}

static void test_low_mtu_20b_messages_and_secure_zero(void)
{
    /* All MTU=23 split status/error messages must fit strictly within 20B ATT payload */
    char clip2[24];
    size_t n128 = airkey_format_clip2_low_mtu(128u, clip2, sizeof(clip2));
    assert(n128 == strlen("STATUS:CLIP2=128") && n128 <= 20u);
    assert(strcmp(clip2, "STATUS:CLIP2=128") == 0);

    size_t n65535 = airkey_format_clip2_low_mtu(65535u, clip2, sizeof(clip2));
    assert(n65535 <= 20u && strcmp(clip2, "STATUS:CLIP2=65535") == 0);

    const char *low_mtu_msgs[] = {
        "STATUS:READY",
        "STATUS:CAPS=TEXTN",
        "STATUS:CAPS=HOOK3",
        "STATUS:CAPS=HOOKB",
        "STATUS:NUMLOCK=UNK",
        "STATUS:USB=1",
        "STATUS:OS=WIN",
        "STATUS:PASTE=1",
        "STATUS:PASTE_V=2",
        "ERR:BAD_CODEPOINT",
        "ERR:NO_PASTE",
        "ERR:TEXT_TOO_LARGE",
        "ERR:PASTE_OLD_HELPER",
        "ERR:PASTE_TOO_LARGE",
        "ERR:PASTE_NO_HELPER",
        "OK:PASTED_MANUAL",
        "OK:STOPPED",
    };
    for (size_t i = 0; i < sizeof(low_mtu_msgs) / sizeof(low_mtu_msgs[0]); i++) {
        assert(strlen(low_mtu_msgs[i]) <= 20u);
    }

    uint8_t secret[16];
    memset(secret, 0x5A, sizeof(secret));
    airkey_secure_zero(secret, sizeof(secret));
    for (size_t i = 0; i < sizeof(secret); i++) {
        assert(secret[i] == 0u);
    }
}

static void test_clip_rx_map_multilane_out_of_order(void)
{
    airkey_clip_rx_map_t m;
    assert(!airkey_clip_rx_map_init(&m, 0u));
    assert(!airkey_clip_rx_map_init(&m, AIRKEY_CLIP_MAX_FRAMES * AIRKEY_CLIP_USB_PAYLOAD_MAX + 1u));

    /* 1. Simulate 3-lane striped out-of-order delivery across 128 KiB (2260 frames) */
    const uint32_t total = 128u * 1024u;
    static uint8_t src[128u * 1024u];
    static uint8_t dst[128u * 1024u];
    for (uint32_t i = 0; i < total; i++) {
        src[i] = (uint8_t)((i * 73u + 19u) & 0xFFu);
    }
    memset(dst, 0, sizeof(dst));
    assert(airkey_clip_rx_map_init(&m, total));
    assert(m.total_frames == 2260u);
    assert(!airkey_clip_rx_map_complete(&m));

    /* Deliver lane 2 (seq % 3 == 2), then lane 1 (seq % 3 == 1), then lane 0 (seq % 3 == 0) */
    for (int lane = 2; lane >= 0; lane--) {
        for (uint16_t seq = (uint16_t)lane; seq < m.total_frames; seq = (uint16_t)(seq + 3u)) {
            uint32_t off = (uint32_t)seq * AIRKEY_CLIP_USB_PAYLOAD_MAX;
            uint8_t plen = (uint8_t)((total - off > AIRKEY_CLIP_USB_PAYLOAD_MAX)
                                         ? AIRKEY_CLIP_USB_PAYLOAD_MAX
                                         : (total - off));
            assert(airkey_clip_rx_map_place(&m, seq, plen, src + off, dst, sizeof(dst)) == AIRKEY_CLIP_FRAME_OK);
        }
        if (lane == 2 || lane == 1) {
            /* seq 0 still missing -> contiguous streaming prefix must stay 0! */
            assert(m.contig_bytes == 0u);
            assert(!airkey_clip_rx_map_complete(&m));
        }
    }
    assert(airkey_clip_rx_map_complete(&m));
    assert(m.contig_bytes == total);
    assert(memcmp(src, dst, total) == 0);

    /* 2. Step-by-step hole closing + duplicate handling + invalid length/seq rejection */
    uint8_t small_src[150];
    uint8_t small_dst[150];
    for (size_t i = 0; i < sizeof(small_src); i++) small_src[i] = (uint8_t)(i ^ 0x5Au);
    memset(small_dst, 0, sizeof(small_dst));
    assert(airkey_clip_rx_map_init(&m, sizeof(small_src)));
    assert(m.total_frames == 3u); /* 58 + 58 + 34 = 150 */

    /* Frame 2 (last frame, 34B) arrives first -> contig still 0 */
    assert(airkey_clip_rx_map_place(&m, 2u, 33u, small_src + 116u, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_ERR);
    assert(airkey_clip_rx_map_place(&m, 2u, 35u, small_src + 116u, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_ERR);
    assert(airkey_clip_rx_map_place(&m, 3u, 34u, small_src + 116u, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_ERR);
    assert(airkey_clip_rx_map_place(&m, 2u, 34u, small_src + 116u, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_OK);
    assert(m.contig_bytes == 0u && m.received_frames == 1u);

    /* Frame 0 (58B) arrives -> contig jumps to 58B */
    assert(airkey_clip_rx_map_place(&m, 0u, 57u, small_src, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_ERR);
    assert(airkey_clip_rx_map_place(&m, 0u, 58u, small_src, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_OK);
    assert(m.contig_bytes == 58u && m.received_frames == 2u);

    /* Duplicate Frame 0 is idempotent */
    assert(airkey_clip_rx_map_place(&m, 0u, 58u, small_src, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_DUP);
    assert(m.contig_bytes == 58u && m.received_frames == 2u);

    /* Frame 1 fills the hole -> contig jumps all the way to 150B and completes */
    assert(airkey_clip_rx_map_place(&m, 1u, 58u, small_src + 58u, small_dst, sizeof(small_dst)) == AIRKEY_CLIP_FRAME_OK);
    assert(airkey_clip_rx_map_complete(&m));
    assert(m.contig_bytes == 150u);
    assert(memcmp(small_src, small_dst, sizeof(small_src)) == 0);
}

int main(void)
{
    test_crc16();
    test_parse_uint_strict();
    test_utf8_and_fallback();
    test_ring_buffer_atomic();
    test_base32_and_base64();
    test_stop_and_trim();
    test_debug_chunking_lossless();
    test_all_24_clinical_fallbacks();
    test_clipboard_v2_framing();
    test_hook_v3_chord();
    test_low_mtu_20b_messages_and_secure_zero();
    test_clip_rx_map_multilane_out_of_order();
    printf("[OK] firmware protocol_core host unit tests passed!\n");
    return 0;
}
