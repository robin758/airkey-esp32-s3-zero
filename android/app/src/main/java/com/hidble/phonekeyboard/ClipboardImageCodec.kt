package com.hidble.phonekeyboard

import java.io.ByteArrayOutputStream

/**
 * Airkey 电脑 -> 手机高清剪贴板图片分卷协议（纯 Kotlin，零 Android SDK 依赖，100% JVM 可单测）。
 *
 * 复用现有 ESP32-S3-Zero 双向固件 128 KiB PSRAM 通道（免重刷固件）：
 *  - 帧头 18 字节：
 *    [0..6]   Magic: 0xFF, 'A', 'K', 'I', 'M', 'G', 0x01（前导 0xFF 与所有合法 UTF-8 文本数学互斥，旧 App 必安全拒收）
 *    [7]      flags: 0x00 = image/jpeg（其余位保留为 0）
 *    [8..9]   imageId: uint16 LE（同一张图所有分卷共享，防跨次错拼）
 *    [10]     partIndex: uint8（0 .. partTotal - 1）
 *    [11]     partTotal: uint8（1 .. 6）
 *    [12..13] width: uint16 LE（像素宽，1..16384）
 *    [14..15] height: uint16 LE（像素高，1..16384）
 *    [16..17] totalCrc16: uint16 LE（整张完整 JPEG 文件的 CRC-16/CCITT-FALSE）
 *    [18..]   本卷原始 JPEG 字节切片（单卷建议 <= 120 KiB，含头 < 128 KiB）
 */
object ClipboardImageCodec {

    val MAGIC: ByteArray = byteArrayOf(
        0xFF.toByte(),
        'A'.code.toByte(),
        'K'.code.toByte(),
        'I'.code.toByte(),
        'M'.code.toByte(),
        'G'.code.toByte(),
        0x01.toByte()
    )

    const val HEADER_SIZE: Int = 18
    const val MIME_FLAG_JPEG: Int = 0x00
    const val MAX_PARTS: Int = 6
    const val MAX_DIMENSION: Int = 16384
    const val DEFAULT_PART_PAYLOAD_BYTES: Int = 120 * 1024
    const val MAX_PART_PAYLOAD_BYTES: Int = 126 * 1024
    const val MAX_TOTAL_IMAGE_BYTES: Int = 768 * 1024
    const val DEFAULT_ASSEMBLY_TIMEOUT_MS: Long = 60_000L

    data class ImagePartPacket(
        val flags: Int,
        val imageId: Int,
        val partIndex: Int,
        val partTotal: Int,
        val width: Int,
        val height: Int,
        val totalCrc16: Int,
        val payload: ByteArray
    )

    sealed class AssemblyOutcome {
        data class InProgress(
            val imageId: Int,
            val receivedParts: Int,
            val partTotal: Int,
            val receivedBytes: Int,
            val width: Int,
            val height: Int
        ) : AssemblyOutcome()

        data class Completed(
            val imageId: Int,
            val jpegBytes: ByteArray,
            val width: Int,
            val height: Int,
            val partTotal: Int
        ) : AssemblyOutcome()

        data class Error(val message: String) : AssemblyOutcome()
    }

    /** 快速判断来自 BLE 0x1237 的原始载荷是否为 Airkey 图片分卷包 */
    fun isImageEnvelope(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC.size) return false
        for (i in MAGIC.indices) {
            if (bytes[i] != MAGIC[i]) return false
        }
        return true
    }

    /** 检查 JPEG 文件头 SOI (FF D8) 与尾 EOI (FF D9) */
    fun isValidJpeg(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val e0 = bytes[bytes.size - 2].toInt() and 0xFF
        val e1 = bytes[bytes.size - 1].toInt() and 0xFF
        return b0 == 0xFF && b1 == 0xD8 && e0 == 0xFF && e1 == 0xD9
    }

    /** 解析并严检单卷图片数据包 */
    fun parsePart(wireBytes: ByteArray): ImagePartPacket {
        require(wireBytes.size > HEADER_SIZE) { "图片分卷长度非法 (${wireBytes.size}B)" }
        require(isImageEnvelope(wireBytes)) { "非 Airkey 图片分卷魔术头" }

        val flags = wireBytes[7].toInt() and 0xFF
        require(flags == MIME_FLAG_JPEG) { "不支持的图片格式标志 (flags=0x${flags.toString(16)})" }

        val imageId = readU16Le(wireBytes, 8)
        val partIndex = wireBytes[10].toInt() and 0xFF
        val partTotal = wireBytes[11].toInt() and 0xFF
        val width = readU16Le(wireBytes, 12)
        val height = readU16Le(wireBytes, 14)
        val totalCrc16 = readU16Le(wireBytes, 16)

        require(partTotal in 1..MAX_PARTS) { "图片分卷总数超限 ($partTotal，上限 $MAX_PARTS)" }
        require(partIndex in 0 until partTotal) { "图片分卷序号越界 ($partIndex/$partTotal)" }
        require(width in 1..MAX_DIMENSION && height in 1..MAX_DIMENSION) {
            "图片尺寸非法 (${width}x${height})"
        }

        val payloadLen = wireBytes.size - HEADER_SIZE
        require(payloadLen in 1..MAX_PART_PAYLOAD_BYTES) {
            "图片分卷载荷超限 (${payloadLen}B)"
        }
        val payload = wireBytes.copyOfRange(HEADER_SIZE, wireBytes.size)
        return ImagePartPacket(
            flags = flags,
            imageId = imageId,
            partIndex = partIndex,
            partTotal = partTotal,
            width = width,
            height = height,
            totalCrc16 = totalCrc16,
            payload = payload
        )
    }

    /** 将完整 JPEG 字节切分为 1..6 卷带 18B 头的线缆包（用于单测及端侧对照） */
    fun encodeParts(
        jpegBytes: ByteArray,
        width: Int,
        height: Int,
        imageId: Int,
        maxPartPayloadBytes: Int = DEFAULT_PART_PAYLOAD_BYTES
    ): List<ByteArray> {
        require(jpegBytes.isNotEmpty() && jpegBytes.size <= MAX_TOTAL_IMAGE_BYTES) {
            "图片大小超限 (${jpegBytes.size}B)"
        }
        require(isValidJpeg(jpegBytes)) { "仅支持合法 JPEG 图片字节流" }
        require(width in 1..MAX_DIMENSION && height in 1..MAX_DIMENSION) { "图片尺寸非法" }
        require(maxPartPayloadBytes in 1..MAX_PART_PAYLOAD_BYTES) { "单卷容量非法" }

        val partTotal = (jpegBytes.size + maxPartPayloadBytes - 1) / maxPartPayloadBytes
        require(partTotal in 1..MAX_PARTS) { "图片分卷数超限 ($partTotal > $MAX_PARTS)" }

        val totalCrc = Crc16Ccitt.compute(jpegBytes)
        val out = ArrayList<ByteArray>(partTotal)
        for (idx in 0 until partTotal) {
            val start = idx * maxPartPayloadBytes
            val end = minOf(start + maxPartPayloadBytes, jpegBytes.size)
            val sliceLen = end - start
            val packet = ByteArray(HEADER_SIZE + sliceLen)
            System.arraycopy(MAGIC, 0, packet, 0, MAGIC.size)
            packet[7] = MIME_FLAG_JPEG.toByte()
            writeU16Le(packet, 8, imageId)
            packet[10] = idx.toByte()
            packet[11] = partTotal.toByte()
            writeU16Le(packet, 12, width)
            writeU16Le(packet, 14, height)
            writeU16Le(packet, 16, totalCrc)
            System.arraycopy(jpegBytes, start, packet, HEADER_SIZE, sliceLen)
            out.add(packet)
        }
        return out
    }

    /** 多卷图片重组状态机：支持乱序容错、同 ID 元数据一致性校验、60 秒超时自清理与整图 CRC-16 + JPEG 校验 */
    class ImagePartAssembler(
        private val timeoutMs: Long = DEFAULT_ASSEMBLY_TIMEOUT_MS
    ) {
        private var activeImageId: Int = -1
        private var partTotal: Int = 0
        private var width: Int = 0
        private var height: Int = 0
        private var totalCrc16: Int = 0
        private var parts: Array<ByteArray?>? = null
        private var receivedCount: Int = 0
        private var receivedBytes: Int = 0
        private var lastActivityMs: Long = 0L

        fun reset() {
            activeImageId = -1
            partTotal = 0
            width = 0
            height = 0
            totalCrc16 = 0
            parts = null
            receivedCount = 0
            receivedBytes = 0
            lastActivityMs = 0L
        }

        fun hasPendingAssembly(nowMs: Long = System.currentTimeMillis()): Boolean {
            if (activeImageId < 0) return false
            if (nowMs - lastActivityMs > timeoutMs) {
                reset()
                return false
            }
            return true
        }

        /** 返回当前未完成多卷图片的 (已收卷数, 总卷数)，无活跃多卷时返回 null */
        fun pendingPartProgress(nowMs: Long = System.currentTimeMillis()): Pair<Int, Int>? =
            if (hasPendingAssembly(nowMs) && partTotal > 1) receivedCount to partTotal else null

        fun feed(part: ImagePartPacket, nowMs: Long = System.currentTimeMillis()): AssemblyOutcome {
            if (activeImageId >= 0 && nowMs - lastActivityMs > timeoutMs) {
                reset()
            }
            // 单卷图直接校验完成，不污染可能存在的旧态
            if (part.partTotal == 1) {
                reset()
                return finalizeBytes(part.imageId, part.payload, part.width, part.height, 1, part.totalCrc16)
            }

            if (activeImageId != part.imageId) {
                // 新的一张图片开始：丢弃旧的未完成残卷
                reset()
                activeImageId = part.imageId
                partTotal = part.partTotal
                width = part.width
                height = part.height
                totalCrc16 = part.totalCrc16
                parts = arrayOfNulls(part.partTotal)
                receivedCount = 0
                receivedBytes = 0
            } else {
                // 同一 imageId 的分卷元数据必须完全一致
                if (partTotal != part.partTotal ||
                    width != part.width ||
                    height != part.height ||
                    totalCrc16 != part.totalCrc16
                ) {
                    reset()
                    return AssemblyOutcome.Error("图片分卷元数据不一致，已中止接收")
                }
            }

            val arr = parts ?: run {
                reset()
                return AssemblyOutcome.Error("图片重组缓冲异常")
            }
            lastActivityMs = nowMs

            if (arr[part.partIndex] == null) {
                val nextTotal = receivedBytes + part.payload.size
                if (nextTotal > MAX_TOTAL_IMAGE_BYTES) {
                    reset()
                    return AssemblyOutcome.Error("图片总大小超过安全上限 (${MAX_TOTAL_IMAGE_BYTES / 1024} KiB)")
                }
                arr[part.partIndex] = part.payload
                receivedCount++
                receivedBytes = nextTotal
            }

            if (receivedCount < partTotal) {
                return AssemblyOutcome.InProgress(
                    imageId = activeImageId,
                    receivedParts = receivedCount,
                    partTotal = partTotal,
                    receivedBytes = receivedBytes,
                    width = width,
                    height = height
                )
            }

            val out = ByteArrayOutputStream(receivedBytes)
            for (slice in arr) {
                if (slice == null) {
                    reset()
                    return AssemblyOutcome.Error("图片分卷缺失，已中止接收")
                }
                out.write(slice)
            }
            val merged = out.toByteArray()
            val id = activeImageId
            val w = width
            val h = height
            val pt = partTotal
            val expectedCrc = totalCrc16
            reset()
            return finalizeBytes(id, merged, w, h, pt, expectedCrc)
        }

        private fun finalizeBytes(
            imageId: Int,
            merged: ByteArray,
            width: Int,
            height: Int,
            partTotal: Int,
            expectedCrc: Int
        ): AssemblyOutcome {
            if (merged.size > MAX_TOTAL_IMAGE_BYTES) {
                return AssemblyOutcome.Error("图片超过大小上限 (${MAX_TOTAL_IMAGE_BYTES / 1024} KiB)")
            }
            val actualCrc = Crc16Ccitt.compute(merged)
            if (actualCrc != expectedCrc) {
                return AssemblyOutcome.Error(
                    "图片整图校验失败 (crc=0x${actualCrc.toString(16)}/0x${expectedCrc.toString(16)})"
                )
            }
            if (!isValidJpeg(merged)) {
                return AssemblyOutcome.Error("收到的图片数据非合法 JPEG 格式")
            }
            return AssemblyOutcome.Completed(
                imageId = imageId,
                jpegBytes = merged,
                width = width,
                height = height,
                partTotal = partTotal
            )
        }
    }

    private fun readU16Le(buf: ByteArray, off: Int): Int =
        (buf[off].toInt() and 0xFF) or ((buf[off + 1].toInt() and 0xFF) shl 8)

    private fun writeU16Le(buf: ByteArray, off: Int, value: Int) {
        buf[off] = (value and 0xFF).toByte()
        buf[off + 1] = ((value ushr 8) and 0xFF).toByte()
    }
}
