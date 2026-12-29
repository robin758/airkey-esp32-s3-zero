#ifndef AIRKEY_PROTOCOL_CORE_H
#define AIRKEY_PROTOCOL_CORE_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 100% 平台无关的纯 C99 协议核心模块：
 *  - CRC-16/CCITT-FALSE（256 项查表，与 Android / Win / Mac / WebHID 严格一致）
 *  - 严格无符号整数解析（拒绝符号、后缀垃圾、空串与 uint32 溢出）
 *  - 严格 UTF-8 编解码（过滤过长编码、代理对 D800..DFFF 与超界码点）
 *  - 临床高频上下标 GBK 降级映射
 *  - RFC 4648 Base32 编码（F19/F20 翻译钩子协议）与 Base64 字符解码
 *  - 整包原子写入环形缓冲（空间不足全包拒收，杜绝半截命令污染行边界）
 */

typedef struct {
    uint8_t *buf;
    size_t cap;
    size_t head;
    size_t tail;
} airkey_rb_t;

void airkey_rb_init(airkey_rb_t *rb, uint8_t *backing, size_t cap);
void airkey_rb_clear(airkey_rb_t *rb);
size_t airkey_rb_free(const airkey_rb_t *rb);
size_t airkey_rb_used(const airkey_rb_t *rb);
/** 原子整包入队：仅当剩余空间 >= len 时全部写入并返回 len，否则返回 0 不写入任何字节 */
size_t airkey_rb_push_atomic(airkey_rb_t *rb, const uint8_t *data, size_t len);
bool airkey_rb_pop(airkey_rb_t *rb, uint8_t *out);
size_t airkey_rb_pop_bulk(airkey_rb_t *rb, uint8_t *out, size_t max_len);

uint16_t airkey_crc16_ccitt(const uint8_t *data, size_t len);

bool airkey_parse_uint_strict(const char *s, int base, uint32_t *out);

uint32_t airkey_utf8_next(const uint8_t *s, size_t len, size_t *consumed);
size_t airkey_encode_utf8_cp(uint32_t cp, uint8_t out[4]);
uint32_t airkey_gbk_clinical_fallback_cp(uint32_t cp);

/** 将 data[0..len) 编码为 RFC 4648 Base32 符号索引序列（0..31），返回输出符号数（缓冲区不足返回 0） */
size_t airkey_hook_base32_encode_syms(const uint8_t *data, size_t len, uint8_t *out_syms, size_t out_cap);
/** 将 5-bit Base32 符号（0..31）映射为标准 USB HID Usage（'a'..'z'=0x04..0x1D, '2'..'7'=0x1F..0x24；越界返回 0） */
uint8_t airkey_hook_b32_to_usage(uint8_t sym);
/** 钩子 V3 双键 16x16 零序和弦：高位半字节（0..15 -> 'a'..'p'=0x04..0x13；越界返回 0） */
uint8_t airkey_hook_hi_to_usage(uint8_t nibble);
/** 钩子 V3 双键 16x16 零序和弦：低位半字节（0..9 -> 'q'..'z'=0x14..0x1D, 10..15 -> '2'..'7'=0x1F..0x24；越界返回 0） */
uint8_t airkey_hook_lo_to_usage(uint8_t nibble);

int airkey_b64_char_val(char c);
/** 解码一段单行 Base64（忽略空白，严格校验 RFC 4648 长度/填充/尾部零位与溢出），成功返回 true 并写入 *out_len */
bool airkey_b64_decode(const char *b64, uint8_t *out, size_t out_cap, size_t *out_len);

bool airkey_contains_stop_command(const uint8_t *data, size_t len);
/** 判定 BLE 单个写包是否应触发快速急停：显式以 \n/\r 开头或当前处于行首时才匹配 STOP，杜绝长文/Base64 分包误触 */
bool airkey_is_ble_stop_packet(const uint8_t *data, size_t len, bool at_line_start);
void airkey_trim_trailing_spaces(char *s);
/** 将 DBG: 正文按不超 max_body_len 字节无损切片（尽量在空格后截断，拼接后字节级还原原文），返回本次消耗字节数（0 表示结束） */
size_t airkey_debug_next_chunk(const char *body, size_t offset, size_t max_body_len,
                               char *out, size_t out_cap);

/** 双向剪贴板 V2 帧编解码（与 V1 32 KiB 帧格式逐字节兼容） */
uint32_t airkey_clip_decode_usb_len32(const uint8_t *raw, size_t len);
void airkey_clip_encode_usb_len32(uint8_t *frame, size_t frame_cap, uint32_t total_len);
/** 从 0xCA START 帧 Byte 8..11 解析可选流式预置 CRC（Magic 'C','R' + uint16 LE）；无标记返回 false */
bool airkey_clip_decode_usb_start_crc(const uint8_t *raw, size_t len, uint16_t *crc_out);
void airkey_clip_build_ble_start(uint8_t out[10], uint8_t msg_id, uint32_t total_len,
                                 uint16_t crc16, uint16_t total_chunks, uint8_t flags);
bool airkey_clip_requires_v2(uint32_t wire_len, uint8_t flags, uint8_t deflate_mask);

/** 多车道并行 USB Raw HID 乱序重组位图与连续前沿追踪器（覆盖 128 KiB / 58B = 2,260 帧，零堆分配） */
#define AIRKEY_CLIP_USB_PAYLOAD_MAX  58u
#define AIRKEY_CLIP_MAX_FRAMES       2304u
#define AIRKEY_CLIP_BITMAP_BYTES     (AIRKEY_CLIP_MAX_FRAMES / 8u)

typedef struct {
    uint8_t  bitmap[AIRKEY_CLIP_BITMAP_BYTES];
    uint32_t total_len;
    uint16_t total_frames;
    uint16_t received_frames;
    uint16_t contig_frames;
    uint32_t contig_bytes;
} airkey_clip_rx_map_t;

typedef enum {
    AIRKEY_CLIP_FRAME_OK  = 0,
    AIRKEY_CLIP_FRAME_DUP = 1,
    AIRKEY_CLIP_FRAME_ERR = 2,
} airkey_clip_frame_rc_t;

bool airkey_clip_rx_map_init(airkey_clip_rx_map_t *m, uint32_t total_len);
airkey_clip_frame_rc_t airkey_clip_rx_map_place(airkey_clip_rx_map_t *m, uint16_t seq, uint8_t plen,
                                                const uint8_t *payload, uint8_t *dst_buf, size_t dst_cap);
bool airkey_clip_rx_map_complete(const airkey_clip_rx_map_t *m);

/** 低 MTU=23（单包 <= 20B）安全的 CLIP2 能力短报文格式化（"STATUS:CLIP2=<kb>"） */
size_t airkey_format_clip2_low_mtu(uint16_t cap_kb, char *out, size_t out_cap);
/** 防编译器优化的敏感内存擦除（用于病历文本/剪贴板/Base64 临时缓冲） */
void airkey_secure_zero(void *ptr, size_t len);

#ifdef __cplusplus
}
#endif

#endif /* AIRKEY_PROTOCOL_CORE_H */
