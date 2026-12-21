package com.hidble.phonekeyboard

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingEngineHookProtocolTest {

    private fun decodeHookBase32(encoded: String): ByteArray {
        val alphabet = "abcdefghijklmnopqrstuvwxyz234567"
        var bitBuf = 0
        var bitCount = 0
        val out = ArrayList<Byte>()
        for (ch in encoded) {
            val v = alphabet.indexOf(ch)
            require(v >= 0) { "Invalid base32 char: $ch" }
            bitBuf = (bitBuf shl 5) or v
            bitCount += 5
            while (bitCount >= 8) {
                bitCount -= 8
                out.add(((bitBuf ushr bitCount) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    @Test
    fun defaultSpeedLevelIsEight() {
        assertEquals(8, TypingEngine.DEFAULT_SPEED_LEVEL)
        assertEquals(8, TypingEngine(send = { true }).speedLevel)
    }

    @Test
    fun sanitizeModeMigratesLegacyValuesSafely() {
        assertEquals(TypingEngine.MODE_HOOK, TypingEngine.sanitizeMode(TypingEngine.MODE_HOOK))
        assertEquals(TypingEngine.MODE_HOOK, TypingEngine.sanitizeMode(1)) // legacy Hex -> Hook
        assertEquals(TypingEngine.MODE_GBK, TypingEngine.sanitizeMode(TypingEngine.MODE_GBK))
        assertEquals(TypingEngine.MODE_GBK, TypingEngine.sanitizeMode(0))
        assertEquals(TypingEngine.MODE_GBK, TypingEngine.sanitizeMode(3))
        assertEquals(TypingEngine.MODE_GBK, TypingEngine.sanitizeMode(99))
    }

    @Test
    fun encodeHookPayloadRoundTripsUtf8AndCrc16Be() {
        val engine = TypingEngine(send = { true })
        val sample = "患者男，62岁；SpO₂ 98%，BMI 24.5 kg/m²。\nEmoji😀!"
        val utf8 = sample.toByteArray(Charsets.UTF_8)
        val encoded = engine.encodeHookPayload(utf8)
        assertTrue(encoded.all { it in 'a'..'z' || it in '2'..'7' })

        val decoded = decodeHookBase32(encoded)
        assertEquals(utf8.size + 2, decoded.size)
        val payload = decoded.copyOfRange(0, utf8.size)
        val wireCrc = ((decoded[utf8.size].toInt() and 0xFF) shl 8) or (decoded[utf8.size + 1].toInt() and 0xFF)
        assertEquals(Crc16Ccitt.compute(payload), wireCrc)
        assertEquals(sample, payload.toString(Charsets.UTF_8))
    }

    @Test
    fun hookModeSendsF19PayloadAndClosingF20EvenOnSurrogateAndLongText() = runTest {
        val reports = mutableListOf<ByteArray>()
        val engine = TypingEngine(send = { report ->
            reports.add(report.copyOf())
            true
        })
        engine.unicodeMode = TypingEngine.MODE_HOOK
        engine.speedLevel = 10

        val text = "心率78次/分，血压120/80mmHg，SpO₂98%，😀"
        engine.typeText(text)

        val keyDowns = reports.map { it[2].toInt() and 0xFF }.filter { it != 0 }
        assertTrue("Expected F19 start", keyDowns.first() == HidKeys.KEY_F19)
        assertTrue("Expected F20 end", keyDowns.last() == HidKeys.KEY_F20)
        // Every report in hook mode must have zero modifiers
        assertTrue(reports.all { it[0].toInt() == 0 })
    }

    @Test
    fun hookModeCancellationSendsBestEffortClosingF20() = runTest {
        val reports = mutableListOf<ByteArray>()
        val control = TextOutputControl()
        val engine = TypingEngine(send = { report ->
            reports.add(report.copyOf())
            if ((report[2].toInt() and 0xFF) == HidKeys.KEY_F19) {
                control.cancel()
            }
            true
        })
        engine.unicodeMode = TypingEngine.MODE_HOOK
        engine.speedLevel = 10

        var cancelled = false
        try {
            engine.typeText("测试中断补发F20收尾保护", control)
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue("Expected CancellationException", cancelled)
        val keyDowns = reports.map { it[2].toInt() and 0xFF }.filter { it != 0 }
        assertTrue("F19 should be sent", keyDowns.contains(HidKeys.KEY_F19))
        assertTrue("Closing F20 must be emitted on abort", keyDowns.contains(HidKeys.KEY_F20))
    }

    @Test
    fun typeTextAppliesModeAndSpeedOverridesAtomically() = runTest {
        val reports = mutableListOf<ByteArray>()
        val engine = TypingEngine(send = { report ->
            reports.add(report.copyOf())
            true
        })
        engine.unicodeMode = TypingEngine.MODE_GBK
        engine.speedLevel = 1

        engine.typeText(
            text = "测试原子模式覆盖",
            control = null,
            speedOverride = 10,
            unicodeModeOverride = TypingEngine.MODE_HOOK
        )

        assertEquals(TypingEngine.MODE_HOOK, engine.unicodeMode)
        assertEquals(10, engine.speedLevel)
        val keyDowns = reports.map { it[2].toInt() and 0xFF }.filter { it != 0 }
        assertEquals(HidKeys.KEY_F19, keyDowns.first())
        assertEquals(HidKeys.KEY_F20, keyDowns.last())
    }

    @Test
    fun gbkClinicalFallbackCoversAll24ClinicalSymbolsMatchingFirmware() {
        val engine = TypingEngine(send = { true })
        val expected = mapOf(
            0x2080 to '0'.code,
            0x2081 to '1'.code,
            0x2082 to '2'.code,
            0x2083 to '3'.code,
            0x2084 to '4'.code,
            0x2085 to '5'.code,
            0x2086 to '6'.code,
            0x2087 to '7'.code,
            0x2088 to '8'.code,
            0x2089 to '9'.code,
            0x2070 to '0'.code,
            0x00B9 to '1'.code,
            0x00B2 to '2'.code,
            0x00B3 to '3'.code,
            0x2074 to '4'.code,
            0x2075 to '5'.code,
            0x2076 to '6'.code,
            0x2077 to '7'.code,
            0x2078 to '8'.code,
            0x2079 to '9'.code,
            0x207A to '+'.code,
            0x207B to '-'.code,
            0x2022 to 0x00B7,
            0x00A0 to ' '.code
        )
        assertEquals(24, expected.size)
        expected.forEach { (cp, mapped) ->
            assertEquals("Mismatch for U+${cp.toString(16)}", mapped, engine.gbkClinicalFallback(cp))
        }
        assertEquals(null, engine.gbkClinicalFallback('A'.code))
        assertEquals(null, engine.gbkClinicalFallback('中'.code))
    }
}
