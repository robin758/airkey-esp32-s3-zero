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

    /* Reject malformed, signed, trailing garbage, empty, overflow */
    assert(!airkey_parse_uint_strict("", 10, &v));
    assert(!airkey_parse_uint_strict("   ", 10, &v));
    assert(!airkey_parse_uint_strict("-1", 10, &v));
    assert(!airkey_parse_uint_strict("+5", 10, &v));
    assert(!airkey_parse_uint_strict("12abc", 10, &v));
    assert(!airkey_parse_uint_strict("12 ", 10, &v));
    assert(!airkey_parse_uint_strict("100000000", 16, &v));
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

    /* 3-byte: U+4E2D (中) */
    const uint8_t zhong[] = {0xE4u, 0xB8u, 0xADu};
    assert(airkey_utf8_next(zhong, 3, &n) == 0x4E2Du && n == 3u);

    /* 4-byte: U+1F600 (😀) */
    const uint8_t emoji[] = {0xF0u, 0x9Fu, 0x98u, 0x80u};
    assert(airkey_utf8_next(emoji, 4, &n) == 0x1F600u && n == 4u);

    /* Reject overlong 2-byte encoding of '/' (0xC0 0xAF) */
    const uint8_t overlong[] = {0xC0u, 0xAFu};
    assert(airkey_utf8_next(overlong, 2, &n) == 0u && n == 1u);

    /* Reject UTF-16 surrogate U+D800 (0xED 0xA0 0x80) */
    const uint8_t surrogate[] = {0xEDu, 0xA0u, 0x80u};
    assert(airkey_utf8_next(surrogate, 3, &n) == 0u && n == 1u);

    /* Reject truncated 3-byte sequence */
    assert(airkey_utf8_next(zhong, 2, &n) == 0u && n == 1u);

    /* Encode round-trip + surrogate rejection */
    uint8_t enc[4];
    assert(airkey_encode_utf8_cp(0xD800u, enc) == 0u);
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

    /* Wrap-around atomic write */
    assert(airkey_rb_push_atomic(&rb, pkt3, 3u) == 3u);
    assert(airkey_rb_used(&rb) == 6u);

    const char expected[] = "XT1ABC";
    for (size_t i = 0; i < 6u; i++) {
        assert(airkey_rb_pop(&rb, &b) && b == (uint8_t)expected[i]);
    }
    assert(!airkey_rb_pop(&rb, &b));
}

static void test_base32_and_base64(void)
{
    const uint8_t payload[] = "Hi";
    uint16_t crc = airkey_crc16_ccitt(payload, 2u);
    uint8_t frame[4] = {'H', 'i', (uint8_t)(crc >> 8), (uint8_t)(crc & 0xFFu)};
    uint8_t syms[16];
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
    assert(!airkey_b64_decode("SGVs!G8=", dec, sizeof(dec), &dlen));
    assert(!airkey_b64_decode("SGVs=G8=", dec, sizeof(dec), &dlen));
    assert(!airkey_b64_decode("SGVsbG8=", dec, 2u, &dlen)); /* overflow rejected */
}

static void test_stop_and_trim(void)
{
    assert(airkey_contains_stop_command((const uint8_t *)"STOP\n", 5u));
    assert(airkey_contains_stop_command((const uint8_t *)"\nSTOP\n", 6u));
    assert(!airkey_contains_stop_command((const uint8_t *)"TEXT:STOPPED\n", 13u));
    assert(!airkey_contains_stop_command((const uint8_t *)"TEXT:STOP\n", 10u));

    char buf[] = "KEY:ENTER \t\r";
    airkey_trim_trailing_spaces(buf);
    assert(strcmp(buf, "KEY:ENTER") == 0);
}

int main(void)
{
    test_crc16();
    test_parse_uint_strict();
    test_utf8_and_fallback();
    test_ring_buffer_atomic();
    test_base32_and_base64();
    test_stop_and_trim();
    printf("[OK] firmware protocol_core host unit tests passed!\n");
    return 0;
}
