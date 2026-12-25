package com.hidble.phonekeyboard

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardImageCodecTest {

    private fun fakeJpeg(bodySize: Int, seed: Int = 0x37): ByteArray {
        val out = ByteArray(bodySize + 4)
        out[0] = 0xFF.toByte()
        out[1] = 0xD8.toByte()
        for (i in 0 until bodySize) {
            out[2 + i] = ((i * 31 + seed) and 0xFF).toByte()
        }
        out[out.size - 2] = 0xFF.toByte()
        out[out.size - 1] = 0xD9.toByte()
        return out
    }

    @Test
    fun singlePart_roundTrip_succeedsAndIsDisjointFromUtf8() {
        val jpg = fakeJpeg(4096)
        val parts = ClipboardImageCodec.encodeParts(jpg, width = 1280, height = 720, imageId = 0x1234)
        assertEquals(1, parts.size)
        assertTrue(ClipboardImageCodec.isImageEnvelope(parts[0]))
        // 0xFF 开头必被严格 UTF-8 拒绝，绝不会与普通文本混淆
        var utf8Rejected = false
        try {
            ClipboardCodecV2.decodeUtf8Strict(parts[0])
        } catch (_: Exception) {
            utf8Rejected = true
        }
        assertTrue("Image envelope must never decode as valid UTF-8", utf8Rejected)
        assertFalse(ClipboardImageCodec.isImageEnvelope("患者体温 37.2℃".toByteArray(Charsets.UTF_8)))

        val asm = ClipboardImageCodec.ImagePartAssembler()
        val parsed = ClipboardImageCodec.parsePart(parts[0])
        val outcome = asm.feed(parsed, nowMs = 1000L)
        assertTrue(outcome is ClipboardImageCodec.AssemblyOutcome.Completed)
        val done = outcome as ClipboardImageCodec.AssemblyOutcome.Completed
        assertEquals(0x1234, done.imageId)
        assertEquals(1280, done.width)
        assertEquals(720, done.height)
        assertEquals(1, done.partTotal)
        assertArrayEquals(jpg, done.jpegBytes)
    }

    @Test
    fun multiPart_outOfOrderAndDuplicateParts_reassembleCleanly() {
        val jpg = fakeJpeg(280 * 1024, seed = 0x91)
        val parts = ClipboardImageCodec.encodeParts(
            jpegBytes = jpg,
            width = 2048,
            height = 1536,
            imageId = 42,
            maxPartPayloadBytes = 100 * 1024
        )
        assertEquals(3, parts.size)
        val asm = ClipboardImageCodec.ImagePartAssembler()

        // 乱序：先第 2 卷，再重复第 2 卷，再第 0 卷，最后第 1 卷
        val r1 = asm.feed(ClipboardImageCodec.parsePart(parts[2]), nowMs = 1000L)
        assertTrue(r1 is ClipboardImageCodec.AssemblyOutcome.InProgress)
        assertEquals(1, (r1 as ClipboardImageCodec.AssemblyOutcome.InProgress).receivedParts)

        val rDup = asm.feed(ClipboardImageCodec.parsePart(parts[2]), nowMs = 1500L)
        assertTrue(rDup is ClipboardImageCodec.AssemblyOutcome.InProgress)
        assertEquals(1, (rDup as ClipboardImageCodec.AssemblyOutcome.InProgress).receivedParts)

        val r2 = asm.feed(ClipboardImageCodec.parsePart(parts[0]), nowMs = 2000L)
        assertTrue(r2 is ClipboardImageCodec.AssemblyOutcome.InProgress)
        assertEquals(2, (r2 as ClipboardImageCodec.AssemblyOutcome.InProgress).receivedParts)

        val r3 = asm.feed(ClipboardImageCodec.parsePart(parts[1]), nowMs = 2500L)
        assertTrue(r3 is ClipboardImageCodec.AssemblyOutcome.Completed)
        val done = r3 as ClipboardImageCodec.AssemblyOutcome.Completed
        assertEquals(2048, done.width)
        assertEquals(1536, done.height)
        assertEquals(3, done.partTotal)
        assertArrayEquals(jpg, done.jpegBytes)
        assertFalse(asm.hasPendingAssembly(nowMs = 3000L))
    }

    @Test
    fun corruptedCrc_and_invalidJpeg_areRejected() {
        val jpg = fakeJpeg(8192)
        val parts = ClipboardImageCodec.encodeParts(jpg, width = 800, height = 600, imageId = 7)
        val corrupted = parts[0].copyOf()
        corrupted[corrupted.size - 5] = (corrupted[corrupted.size - 5].toInt() xor 0xFF).toByte()

        val asm = ClipboardImageCodec.ImagePartAssembler()
        val outcome = asm.feed(ClipboardImageCodec.parsePart(corrupted), nowMs = 1000L)
        assertTrue(outcome is ClipboardImageCodec.AssemblyOutcome.Error)
        assertTrue((outcome as ClipboardImageCodec.AssemblyOutcome.Error).message.contains("校验失败"))

        // 合法 CRC 但非 JPEG 头尾（全 0）也必须拒绝
        val nonJpg = ByteArray(128) { 0x41 }
        val nonJpgPacket = ByteArray(ClipboardImageCodec.HEADER_SIZE + nonJpg.size)
        System.arraycopy(ClipboardImageCodec.MAGIC, 0, nonJpgPacket, 0, ClipboardImageCodec.MAGIC.size)
        nonJpgPacket[7] = 0
        nonJpgPacket[8] = 9; nonJpgPacket[9] = 0
        nonJpgPacket[10] = 0; nonJpgPacket[11] = 1
        nonJpgPacket[12] = 100; nonJpgPacket[13] = 0
        nonJpgPacket[14] = 100; nonJpgPacket[15] = 0
        val crc = Crc16Ccitt.compute(nonJpg)
        nonJpgPacket[16] = (crc and 0xFF).toByte()
        nonJpgPacket[17] = ((crc ushr 8) and 0xFF).toByte()
        System.arraycopy(nonJpg, 0, nonJpgPacket, ClipboardImageCodec.HEADER_SIZE, nonJpg.size)

        val out2 = asm.feed(ClipboardImageCodec.parsePart(nonJpgPacket), nowMs = 2000L)
        assertTrue(out2 is ClipboardImageCodec.AssemblyOutcome.Error)
        assertTrue((out2 as ClipboardImageCodec.AssemblyOutcome.Error).message.contains("JPEG"))
    }

    @Test
    fun stalePartialAssembly_resetsAfterTimeoutOrNewImageId() {
        val jpg1 = fakeJpeg(160 * 1024, seed = 1)
        val jpg2 = fakeJpeg(150 * 1024, seed = 2)
        val p1 = ClipboardImageCodec.encodeParts(jpg1, 1000, 1000, imageId = 1, maxPartPayloadBytes = 90 * 1024)
        val p2 = ClipboardImageCodec.encodeParts(jpg2, 1200, 900, imageId = 2, maxPartPayloadBytes = 90 * 1024)

        val asm = ClipboardImageCodec.ImagePartAssembler(timeoutMs = 10_000L)
        val o1 = asm.feed(ClipboardImageCodec.parsePart(p1[0]), nowMs = 1000L)
        assertTrue(o1 is ClipboardImageCodec.AssemblyOutcome.InProgress)
        assertTrue(asm.hasPendingAssembly(nowMs = 5000L))
        assertFalse(asm.hasPendingAssembly(nowMs = 15_000L))

        // 跨 imageId 切新图时立即覆盖残卷并顺利完成新图
        asm.feed(ClipboardImageCodec.parsePart(p1[0]), nowMs = 20_000L)
        asm.feed(ClipboardImageCodec.parsePart(p2[0]), nowMs = 21_000L)
        val done = asm.feed(ClipboardImageCodec.parsePart(p2[1]), nowMs = 22_000L)
        assertTrue(done is ClipboardImageCodec.AssemblyOutcome.Completed)
        assertArrayEquals(jpg2, (done as ClipboardImageCodec.AssemblyOutcome.Completed).jpegBytes)
    }
}
