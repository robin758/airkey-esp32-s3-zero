package com.hidble.phonekeyboard

import java.util.Base64

/**
 * 纯键盘「通用 · 钩子翻译 V3」纯 Kotlin 编解码器（零 Android SDK 依赖，100% JVM 可单测）：
 *
 * 1. 端到端 Raw Deflate 透明压缩（RFC 1951）：
 *    - 按 ≤4096 B UTF-8（约 1,350 汉字）切块并尝试 Raw Deflate；
 *    - 仅当 `1 + deflated.size < utf8.size` 时加非法 UTF-8 魔术前缀 `0xFE`，否则直出明文；
 *    - 严格控制单帧线载 ≤1024 B（适配 ESP32 固件 `HOOKB:` 1600 B 命令行缓冲与 PC 钩子 2048 B 上限）。
 * 2. 双键 16×16 零序和弦映射（供手机直连蓝牙 HID `TypingEngine` 与 JVM 单元测试共用，与固件 `protocol_core.c` 逐字节对齐）：
 *    - Bank H（高位半字节 0..15）：`a..p`（HID 0x04..0x13）
 *    - Bank L（低位半字节 0..15）：`q..z`（0x14..0x1D）+ `2..7`（0x1F..0x24）
 */
object HookCodecV3 {

    const val DEFLATE_MAGIC: Byte = 0xFE.toByte()
    const val MAX_FRAME_WIRE_BYTES: Int = 1024
    const val MAX_CHUNK_PLAIN_UTF8_BYTES: Int = 4096
    const val MAX_DECOMPRESSED_BYTES: Int = 65536

    data class HookFrameChunk(
        val body: ByteArray,
        val compressed: Boolean,
        val endCodePointCount: Int
    )

    /** 将任意文本编码为一组适合 `HOOKB:<base64>` 或蓝牙直连双键和弦发送的 V3 帧 */
    fun encodeTextToFrames(text: String): List<HookFrameChunk> {
        if (text.isEmpty()) return emptyList()
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        val codePoints = normalized.codePoints().toArray()
        val out = ArrayList<HookFrameChunk>()
        var idx = 0
        while (idx < codePoints.size) {
            var end = idx
            var bytes = 0
            while (end < codePoints.size) {
                val cpBytes = utf8ByteLen(codePoints[end])
                if (end > idx && bytes + cpBytes > MAX_CHUNK_PLAIN_UTF8_BYTES) break
                bytes += cpBytes
                end++
            }
            emitRangeFittingWireLimit(codePoints, idx, end, out)
            idx = end
        }
        return out
    }

    private fun emitRangeFittingWireLimit(
        codePoints: IntArray,
        start: Int,
        end: Int,
        out: MutableList<HookFrameChunk>
    ) {
        if (start >= end) return
        val utf8 = codePointsToUtf8(codePoints, start, end)
        val compressedBody = tryBuildCompressedBody(utf8)
        if (compressedBody != null && compressedBody.size <= MAX_FRAME_WIRE_BYTES) {
            out += HookFrameChunk(
                body = compressedBody,
                compressed = true,
                endCodePointCount = end
            )
            return
        }
        if (utf8.size <= MAX_FRAME_WIRE_BYTES) {
            out += HookFrameChunk(
                body = utf8,
                compressed = false,
                endCodePointCount = end
            )
            return
        }
        // 极端不可压缩随机数据 >1024 B：按码点二分拆块，保证单帧严格 ≤1024 B 且绝不劈断代理对
        val mid = start + ((end - start) ushr 1).coerceAtLeast(1)
        emitRangeFittingWireLimit(codePoints, start, mid, out)
        emitRangeFittingWireLimit(codePoints, mid, end, out)
    }

    private fun tryBuildCompressedBody(utf8: ByteArray): ByteArray? {
        if (utf8.size < 24) return null
        val deflated = ClipboardCodecV2.deflateRaw(utf8)
        if (1 + deflated.size >= utf8.size) return null
        val body = ByteArray(1 + deflated.size)
        body[0] = DEFLATE_MAGIC
        System.arraycopy(deflated, 0, body, 1, deflated.size)
        return body
    }

    fun encodeBodyToBase64(body: ByteArray): String =
        Base64.getEncoder().encodeToString(body)

    fun buildHookBCommand(body: ByteArray): String =
        "HOOKB:${encodeBodyToBase64(body)}"

    /** 在 body 末尾追加 CRC-16/CCITT-FALSE 大端 2 字节，得到实际按键和弦字节流 */
    fun wrapFrameWithCrc(body: ByteArray): ByteArray {
        val crc = Crc16Ccitt.compute(body)
        val out = ByteArray(body.size + 2)
        System.arraycopy(body, 0, out, 0, body.size)
        out[body.size] = ((crc ushr 8) and 0xFF).toByte()
        out[body.size + 1] = (crc and 0xFF).toByte()
        return out
    }

    /** Bank H（高位 0..15 -> a..p = 0x04..0x13） */
    fun hiNibbleToKey(nibble: Int): Int =
        if (nibble in 0..15) HidKeys.KEY_A + nibble else 0

    /** Bank L（低位 0..9 -> q..z = 0x14..0x1D；10..15 -> '2'..'7' = 0x1F..0x24） */
    fun loNibbleToKey(nibble: Int): Int = when (nibble) {
        in 0..9 -> HidKeys.KEY_A + 16 + nibble
        in 10..15 -> HidKeys.KEY_1 + 1 + (nibble - 10)
        else -> 0
    }

    /** 反向解析 HID keycode 为双键和弦槽位（0..15 = Bank H，16..31 = Bank L，其余 -1） */
    fun keyToChordSlot(keyCode: Int): Int = when (keyCode) {
        in HidKeys.KEY_A..(HidKeys.KEY_A + 25) -> keyCode - HidKeys.KEY_A
        in (HidKeys.KEY_1 + 1)..(HidKeys.KEY_1 + 6) -> 26 + (keyCode - (HidKeys.KEY_1 + 1))
        else -> -1
    }

    /** 完整解码带 CRC16-BE 尾部的 V3 帧（供单测验证与固件/PC 钩子算法逐字节一致） */
    fun decodeFrameBytes(raw: ByteArray): String? {
        if (raw.size < 3 || raw.size > 2048) return null
        val bodyLen = raw.size - 2
        val expectedCrc = ((raw[bodyLen].toInt() and 0xFF) shl 8) or (raw[bodyLen + 1].toInt() and 0xFF)
        if (Crc16Ccitt.compute(raw, 0, bodyLen) != expectedCrc) return null
        val body = raw.copyOfRange(0, bodyLen)
        val plain = if (body[0] == DEFLATE_MAGIC) {
            if (body.size < 2) return null
            val compressed = body.copyOfRange(1, body.size)
            runCatching {
                ClipboardCodecV2.inflateRawBounded(compressed, MAX_DECOMPRESSED_BYTES)
            }.getOrNull() ?: return null
        } else {
            body
        }
        return runCatching { ClipboardCodecV2.decodeUtf8Strict(plain) }.getOrNull()
    }

    private fun utf8ByteLen(cp: Int): Int = when {
        cp <= 0x7F -> 1
        cp <= 0x7FF -> 2
        cp <= 0xFFFF -> 3
        else -> 4
    }

    private fun codePointsToUtf8(codePoints: IntArray, start: Int, end: Int): ByteArray {
        val sb = StringBuilder((end - start) * 2)
        for (i in start until end) {
            sb.appendCodePoint(codePoints[i])
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }
}
