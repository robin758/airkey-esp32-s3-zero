package com.hidble.phonekeyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class HookCodecV3Test {

    @Test
    fun chordKeyMapsAreDisjointAcrossAll32KeysAndRejectOutOfRange() {
        val hiKeys = (0..15).map { HookCodecV3.hiNibbleToKey(it) }
        val loKeys = (0..15).map { HookCodecV3.loNibbleToKey(it) }
        assertEquals(16, hiKeys.toSet().size)
        assertEquals(16, loKeys.toSet().size)
        assertTrue(hiKeys.none { it == 0 || it == HidKeys.KEY_F19 || it == HidKeys.KEY_F20 || it == HidKeys.KEY_ESCAPE })
        assertTrue(loKeys.none { it == 0 || it == HidKeys.KEY_F19 || it == HidKeys.KEY_F20 || it == HidKeys.KEY_ESCAPE })
        assertTrue(hiKeys.intersect(loKeys.toSet()).isEmpty())

        for (n in 0..15) {
            assertEquals(n, HookCodecV3.keyToChordSlot(hiKeys[n]))
            assertEquals(16 + n, HookCodecV3.keyToChordSlot(loKeys[n]))
        }
        assertEquals(0, HookCodecV3.hiNibbleToKey(-1))
        assertEquals(0, HookCodecV3.hiNibbleToKey(16))
        assertEquals(0, HookCodecV3.loNibbleToKey(-1))
        assertEquals(0, HookCodecV3.loNibbleToKey(16))
        assertEquals(-1, HookCodecV3.keyToChordSlot(HidKeys.KEY_F19))
    }

    @Test
    fun encodeShortPlainAndLongClinicalTextRoundTripWithCompression() {
        val shortText = "您好SpO₂!"
        val shortFrames = HookCodecV3.encodeTextToFrames(shortText)
        assertEquals(1, shortFrames.size)
        assertFalse(shortFrames[0].compressed)
        assertEquals(shortText, HookCodecV3.decodeFrameBytes(HookCodecV3.wrapFrameWithCrc(shortFrames[0].body)))

        val clinical = (
            "2026-12-22 查房记录：患者神志清楚，SpO₂ 98%，BMI 24.5 kg/m²，BP 126/78mmHg。\n" +
                "复查血常规示WBC 9.2×10^9/L，CRP 18.6mg/L，继续当前方案治疗。\tEmoji😀\n"
            ).repeat(25)
        val longFrames = HookCodecV3.encodeTextToFrames(clinical)
        assertTrue("Long clinical note should compress into 1-2 frames", longFrames.size <= 2)
        assertTrue(longFrames.all { it.compressed && it.body[0] == HookCodecV3.DEFLATE_MAGIC })
        assertTrue(longFrames.all { it.body.size <= HookCodecV3.MAX_FRAME_WIRE_BYTES })
        assertEquals(clinical.codePointCount(0, clinical.length), longFrames.last().endCodePointCount)

        val rebuilt = longFrames.joinToString("") { chunk ->
            HookCodecV3.decodeFrameBytes(HookCodecV3.wrapFrameWithCrc(chunk.body)) ?: error("Decode failed")
        }
        assertEquals(clinical, rebuilt)

        // Verify HOOKB command fits comfortably inside firmware 1600B command buffer
        longFrames.forEach { chunk ->
            val cmd = HookCodecV3.buildHookBCommand(chunk.body)
            assertTrue(cmd.startsWith("HOOKB:"))
            assertTrue("HOOKB command exceeds firmware line buffer: ${cmd.length}", cmd.length < 1500)
        }
    }

    @Test
    fun incompressibleLargeInputAutoSubSplitsWithoutExceedingWireCap() {
        val rng = Random(42L)
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#\$%^&*()-_=+[]{}|;:,./<>?"
        val sb = StringBuilder(2600)
        repeat(2600) { sb.append(chars[rng.nextInt(chars.length)]) }
        val randomText = sb.toString()

        val frames = HookCodecV3.encodeTextToFrames(randomText)
        assertTrue(frames.size >= 2)
        assertTrue(frames.all { it.body.size <= HookCodecV3.MAX_FRAME_WIRE_BYTES })
        val rebuilt = frames.joinToString("") { chunk ->
            HookCodecV3.decodeFrameBytes(HookCodecV3.wrapFrameWithCrc(chunk.body)) ?: error("Decode failed")
        }
        assertEquals(randomText, rebuilt)
    }

    @Test
    fun decodeRejectsCorruptCrcAndZipBombAbove64KiB() {
        val sample = HookCodecV3.encodeTextToFrames("测试CRC校验与ZipBomb防护").first()
        val raw = HookCodecV3.wrapFrameWithCrc(sample.body)
        val tampered = raw.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        assertNotEquals(raw[raw.lastIndex], tampered[tampered.lastIndex])
        assertNull(HookCodecV3.decodeFrameBytes(tampered))

        val huge = ByteArray(HookCodecV3.MAX_DECOMPRESSED_BYTES + 4096) { 'A'.code.toByte() }
        val comp = ClipboardCodecV2.deflateRaw(huge)
        val bombBody = ByteArray(1 + comp.size)
        bombBody[0] = HookCodecV3.DEFLATE_MAGIC
        System.arraycopy(comp, 0, bombBody, 1, comp.size)
        assertNull(HookCodecV3.decodeFrameBytes(HookCodecV3.wrapFrameWithCrc(bombBody)))
    }
}
