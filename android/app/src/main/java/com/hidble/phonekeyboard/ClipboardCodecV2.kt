package com.hidble.phonekeyboard

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.zip.DataFormatException
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * 双向剪贴板 V2 纯 Kotlin 协议与编解码核心（零 Android SDK 依赖，100% JVM 可单测）：
 *  - Raw Deflate（RFC 1951, nowrap=true）与 Windows DeflateStream / macOS zlib(wbits=-15) / Web CompressionStream 逐字节互通；
 *  - 流式防压缩炸弹（Zip Bomb）解压，超明文硬上限（384 KiB）立即中止；
 *  - 严格 UTF-8 解码，拒绝静默替换非法字节；
 *  - 三端 V1/V2 能力协商与精确缺端升级提示，严禁超限静默降级逐字打字；
 *  - 24-bit BLE 0xC1 头解析与 2 MiB 历史总字节预算淘汰。
 */
object ClipboardCodecV2 {

    const val V1_MAX_BYTES: Int = 32 * 1024
    const val V2_MAX_WIRE_BYTES: Int = 128 * 1024
    const val V2_MAX_PLAIN_BYTES: Int = 384 * 1024
    const val V2_MAX_CHUNKS: Int = 8192
    const val MAX_HISTORY_TOTAL_BYTES: Int = 2 * 1024 * 1024
    const val MAX_HISTORY_TEXT_ITEMS: Int = 300
    const val MAX_HISTORY_TEXT_BYTES: Int = 8 * 1024 * 1024
    const val MAX_HISTORY_IMAGE_BYTES: Int = 64 * 1024 * 1024

    const val CLIP_FLAG_DEFLATE: Int = 0x01
    const val PASTE_FLAG_AUTO_PASTE: Int = 0x01
    const val PASTE_FLAG_DEFLATE: Int = 0x02

    const val MIN_COMPRESS_BYTES: Int = 128
    private const val PKT_START: Int = 0xC1

    sealed class PasteEncodePlan {
        data object Empty : PasteEncodePlan()

        data class Ready(
            val wireBytes: ByteArray,
            val compressed: Boolean,
            val plainBytes: Int,
            val crc16: Int
        ) : PasteEncodePlan()

        data class UpgradeRequired(
            val component: String,
            val reason: String
        ) : PasteEncodePlan()

        data class TooLarge(
            val plainBytes: Int,
            val wireBytes: Int,
            val maxPlainBytes: Int,
            val maxWireBytes: Int,
            val reason: String
        ) : PasteEncodePlan()
    }

    data class BleClipStartHeader(
        val msgId: Int,
        val wireLen: Int,
        val crc16: Int,
        val totalChunks: Int,
        val flags: Int
    ) {
        val compressed: Boolean get() = (flags and CLIP_FLAG_DEFLATE) != 0
    }

    /** RFC 1951 Raw Deflate 压缩（无 zlib/gzip 头尾） */
    fun deflateRaw(raw: ByteArray, level: Int = Deflater.DEFAULT_COMPRESSION): ByteArray {
        val deflater = Deflater(level, /* nowrap = */ true)
        try {
            deflater.setInput(raw)
            deflater.finish()
            val out = ByteArrayOutputStream(minOf(raw.size, 16 * 1024).coerceAtLeast(64))
            val buf = ByteArray(4096)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                if (count <= 0) {
                    if (deflater.needsInput()) break
                } else {
                    out.write(buf, 0, count)
                }
            }
            return out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    /** 流式 Raw Inflate 解压（强制校验明文上限防 Zip Bomb，且要求完整结束） */
    fun inflateRawBounded(compressed: ByteArray, maxPlainBytes: Int = V2_MAX_PLAIN_BYTES): ByteArray {
        if (compressed.isEmpty()) throw IllegalArgumentException("压缩数据为空")
        val inflater = Inflater(/* nowrap = */ true)
        try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream(minOf(compressed.size * 3, maxPlainBytes).coerceAtLeast(256))
            val buf = ByteArray(4096)
            var total = 0
            while (!inflater.finished()) {
                val count = try {
                    inflater.inflate(buf)
                } catch (e: DataFormatException) {
                    throw IllegalArgumentException("剪贴板压缩流损坏: ${e.message}", e)
                }
                if (count > 0) {
                    total += count
                    if (total > maxPlainBytes) {
                        throw IllegalArgumentException("剪贴板解压超过安全上限 (${maxPlainBytes / 1024} KiB)")
                    }
                    out.write(buf, 0, count)
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    throw IllegalArgumentException("剪贴板压缩流不完整")
                }
            }
            if (total == 0) {
                throw IllegalArgumentException("剪贴板解压结果为空")
            }
            return out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    /** 严格 UTF-8 解码，拒绝静默替换为 U+FFFD */
    fun decodeUtf8Strict(bytes: ByteArray): String {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return decoder.decode(ByteBuffer.wrap(bytes)).toString()
    }

    /**
     * 规划「手机 -> 固件 -> PC」瞬发粘贴编码：
     *  - 三端均支持 V2 时自动择优 Raw Deflate 压缩（最大 384 KiB 明文，线上不超开发板物理上限）；
     *  - 任一端仍为 V1 且原文 <= 32 KiB 时无缝沿用 V1 明文；
     *  - 原文 > 32 KiB 但缺少固件或电脑助手 V2 支持时，精确指明待升级组件（绝不静默降级打字）。
     */
    fun encodeForInstantPaste(
        text: String,
        boardMaxWireBytes: Int,
        helperSupportsV2: Boolean
    ): PasteEncodePlan {
        val utf8 = text.toByteArray(Charsets.UTF_8)
        if (utf8.isEmpty()) return PasteEncodePlan.Empty

        if (utf8.size > V2_MAX_PLAIN_BYTES) {
            return PasteEncodePlan.TooLarge(
                plainBytes = utf8.size,
                wireBytes = utf8.size,
                maxPlainBytes = V2_MAX_PLAIN_BYTES,
                maxWireBytes = boardMaxWireBytes.coerceAtLeast(V1_MAX_BYTES),
                reason = "文本过长（${utf8.size / 1024} KiB），超过单次瞬发上限 ${V2_MAX_PLAIN_BYTES / 1024} KiB（约 13 万汉字）"
            )
        }

        val effectiveBoardCap = if (boardMaxWireBytes > 0) {
            boardMaxWireBytes.coerceAtMost(V2_MAX_WIRE_BYTES)
        } else {
            0
        }
        val canUseV2 = effectiveBoardCap > 0 && helperSupportsV2

        if (!canUseV2) {
            if (utf8.size <= V1_MAX_BYTES) {
                return PasteEncodePlan.Ready(
                    wireBytes = utf8,
                    compressed = false,
                    plainBytes = utf8.size,
                    crc16 = Crc16Ccitt.compute(utf8)
                )
            }
            val missing = when {
                effectiveBoardCap <= 0 && !helperSupportsV2 -> "ESP32 固件与电脑剪贴板助手"
                effectiveBoardCap <= 0 -> "ESP32 固件"
                else -> "电脑剪贴板助手"
            }
            return PasteEncodePlan.UpgradeRequired(
                component = missing,
                reason = "文本超过 32 KiB（当前 ${utf8.size / 1024} KiB），请升级${missing}至 V2 版本以启用 384 KiB 瞬发同步"
            )
        }

        var wire = utf8
        var compressed = false
        if (utf8.size >= MIN_COMPRESS_BYTES) {
            val deflated = deflateRaw(utf8)
            if (deflated.isNotEmpty() && deflated.size < utf8.size) {
                wire = deflated
                compressed = true
            }
        }

        if (wire.size > effectiveBoardCap) {
            val capKb = effectiveBoardCap / 1024
            return PasteEncodePlan.TooLarge(
                plainBytes = utf8.size,
                wireBytes = wire.size,
                maxPlainBytes = V2_MAX_PLAIN_BYTES,
                maxWireBytes = effectiveBoardCap,
                reason = if (compressed) {
                    "文本熵值过高，压缩后（${wire.size / 1024} KiB）仍超过开发板传输上限 ${capKb} KiB"
                } else {
                    "文本超过开发板传输上限 ${capKb} KiB"
                }
            )
        }

        return PasteEncodePlan.Ready(
            wireBytes = wire,
            compressed = compressed,
            plainBytes = utf8.size,
            crc16 = Crc16Ccitt.compute(wire)
        )
    }

    /** 解析 BLE 0x1237 10 字节 0xC1 START 头（兼容 V1 pkt[8..9]==0 与 V2 flags+24bit 长度） */
    fun parseBleClipStartHeader(packet: ByteArray): BleClipStartHeader? {
        if (packet.size < 10 || (packet[0].toInt() and 0xFF) != PKT_START) return null
        val msgId = packet[1].toInt() and 0xFF
        val lenLo = (packet[2].toInt() and 0xFF) or ((packet[3].toInt() and 0xFF) shl 8)
        val crc16 = (packet[4].toInt() and 0xFF) or ((packet[5].toInt() and 0xFF) shl 8)
        val totalChunks = (packet[6].toInt() and 0xFF) or ((packet[7].toInt() and 0xFF) shl 8)
        val flags = packet[8].toInt() and 0xFF
        val lenHi = packet[9].toInt() and 0xFF
        if ((flags and CLIP_FLAG_DEFLATE.inv()) != 0) return null
        val wireLen = lenLo or (lenHi shl 16)
        val maxAllowedChunks = minOf(wireLen, V2_MAX_CHUNKS)
        if (wireLen <= 0 || wireLen > V2_MAX_WIRE_BYTES || totalChunks <= 0 || totalChunks > maxAllowedChunks) {
            return null
        }
        return BleClipStartHeader(
            msgId = msgId,
            wireLen = wireLen,
            crc16 = crc16,
            totalChunks = totalChunks,
            flags = flags
        )
    }

    /** 对收齐并校验过 CRC-16 的线上剪贴板载荷执行按需解压与严格 UTF-8 解码 */
    fun decodeReceivedClipboardPayload(wireBytes: ByteArray, compressed: Boolean): String {
        val plainBytes = if (compressed) {
            inflateRawBounded(wireBytes, V2_MAX_PLAIN_BYTES)
        } else {
            if (wireBytes.size > V2_MAX_PLAIN_BYTES) {
                throw IllegalArgumentException("剪贴板正文超过安全上限 (${V2_MAX_PLAIN_BYTES / 1024} KiB)")
            }
            wireBytes
        }
        return decodeUtf8Strict(plainBytes)
    }

    /** 根据当前 ATT MTU 计算每行 PASTE_B64 的最佳 3 字节倍数原始分片大小 */
    fun pasteRawChunkSizeForMtu(mtu: Int): Int {
        val attPayload = (mtu - 3).coerceIn(20, 509)
        // "PASTE_B64:" (10B) + "\n" (1B) = 11B 包装；每 4 字节 Base64 编码 3 字节原始载荷
        val availB64 = (attPayload - 11).coerceAtLeast(16)
        return ((availB64 / 4) * 3).coerceIn(12, 360)
    }

    /** 对剪贴板收件箱历史施加条数上限 + 文本/图片独立总字节预算（始终保留最新 1 条，超预算时优先淘汰较旧条目） */
    fun enforceHistoryByteBudget(
        items: List<ReceivedClipboardItem>,
        maxItems: Int = 20,
        maxTotalBytes: Int = MAX_HISTORY_TOTAL_BYTES,
        maxImageBytes: Int = MAX_HISTORY_IMAGE_BYTES
    ): List<ReceivedClipboardItem> {
        if (items.isEmpty()) return emptyList()
        val out = ArrayList<ReceivedClipboardItem>(minOf(items.size, maxItems))
        var totalTextBytes = 0
        var totalImgBytes = 0
        for (item in items) {
            if (out.size >= maxItems) break
            val itemBytes = item.byteCount.coerceAtLeast(1)
            if (item.isImage) {
                if (out.isNotEmpty() && totalImgBytes + itemBytes > maxImageBytes) {
                    continue
                }
                out.add(item)
                totalImgBytes += itemBytes
            } else {
                if (out.isNotEmpty() && totalTextBytes + itemBytes > maxTotalBytes) {
                    continue
                }
                out.add(item)
                totalTextBytes += itemBytes
            }
        }
        return out
    }

    /**
     * 图文解耦的历史预算裁剪：
     *  - 图片默认不设条数与总大小硬上限（永久保留直至用户主动删除，避免连拍或跨日工作时静默丢图）；
     *  - 纯文字独立保留合理上限（默认 300 条 / 8 MiB，始终保留最新 1 条文字），防止超大纯文本拖慢 JSON 索引序列化。
     */
    fun enforceSplitHistoryBudget(
        items: List<ReceivedClipboardItem>,
        maxTextItems: Int = MAX_HISTORY_TEXT_ITEMS,
        maxTextBytes: Int = MAX_HISTORY_TEXT_BYTES,
        maxImageItems: Int = Int.MAX_VALUE,
        maxImageBytes: Long = Long.MAX_VALUE
    ): List<ReceivedClipboardItem> {
        if (items.isEmpty()) return emptyList()
        val out = ArrayList<ReceivedClipboardItem>(items.size)
        var textCount = 0
        var totalTextBytes = 0L
        var imgCount = 0
        var totalImgBytes = 0L
        for (item in items) {
            val itemBytes = item.byteCount.coerceAtLeast(1).toLong()
            if (item.isImage) {
                if (imgCount >= maxImageItems) continue
                if (imgCount > 0 && maxImageBytes < Long.MAX_VALUE && totalImgBytes + itemBytes > maxImageBytes) {
                    continue
                }
                out.add(item)
                imgCount++
                totalImgBytes += itemBytes
            } else {
                if (textCount >= maxTextItems) continue
                if (textCount > 0 && totalTextBytes + itemBytes > maxTextBytes.toLong()) {
                    continue
                }
                out.add(item)
                textCount++
                totalTextBytes += itemBytes
            }
        }
        return out
    }
}
