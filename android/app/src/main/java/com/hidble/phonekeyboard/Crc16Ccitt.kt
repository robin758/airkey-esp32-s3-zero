package com.hidble.phonekeyboard

/**
 * 共享 CRC-16/CCITT-FALSE（poly=0x1021, init=0xFFFF, xorOut=0x0000），
 * 与 ESP32-S3-Zero 固件、Windows/macOS 剪贴板及钩子脚本、WebHID 调试页严格一致。
 * 标准测试向量："123456789" -> 0x29B1。
 */
object Crc16Ccitt {

    private val TABLE: IntArray = IntArray(256) { i ->
        var crc = i shl 8
        repeat(8) {
            crc = if ((crc and 0x8000) != 0) {
                ((crc shl 1) xor 0x1021) and 0xFFFF
            } else {
                (crc shl 1) and 0xFFFF
            }
        }
        crc
    }

    fun compute(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Int {
        require(offset >= 0 && length >= 0 && offset + length <= data.size) {
            "Invalid range: offset=$offset, length=$length, size=${data.size}"
        }
        var crc = 0xFFFF
        val end = offset + length
        for (idx in offset until end) {
            val b = data[idx].toInt() and 0xFF
            crc = ((crc shl 8) xor TABLE[((crc ushr 8) xor b) and 0xFF]) and 0xFFFF
        }
        return crc
    }
}
