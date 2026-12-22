package com.hidble.phonekeyboard

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingEngineHookProtocolTest {

    /** 模拟 PC 端 V3 双键 16x16 零序和弦状态机，从 HID 报告流中还原出全部帧并解码原文 */
    private fun decodeV3ChordReports(reports: List<ByteArray>): String {
        val frames = mutableListOf<ByteArray>()
        var receiving = false
        var hi = -1
        var lo = -1
        val buf = ArrayList<Byte>()
        var prevKeys = emptySet<Int>()

        for (r in reports) {
            assertEquals("Hook mode must never set modifiers", 0, r[0].toInt() and 0xFF)
            val curKeys = (2..7).map { r[it].toInt() and 0xFF }.filter { it != 0 }.toSet()
            val newlyPressed = curKeys - prevKeys
            prevKeys = curKeys
            for (k in newlyPressed) {
                when (k) {
                    HidKeys.KEY_F19 -> {
                        buf.clear()
                        hi = -1
                        lo = -1
                        receiving = true
                    }
                    HidKeys.KEY_F20 -> {
                        if (receiving) {
                            assertTrue("Dangling nibble at F20", hi < 0 && lo < 0)
                            frames += buf.toByteArray()
                            buf.clear()
                            receiving = false
                        }
                    }
                    else -> if (receiving) {
                        val slot = HookCodecV3.keyToChordSlot(k)
                        assertTrue("Unexpected keycode 0x${k.toString(16)}", slot in 0..31)
                        if (slot < 16) {
                            assertTrue("Duplicate Bank H before Bank L", hi < 0)
                            hi = slot
                        } else {
                            assertTrue("Duplicate Bank L before Bank H", lo < 0)
                            lo = slot - 16
                        }
                        if (hi >= 0 && lo >= 0) {
                            buf.add(((hi shl 4) or lo).toByte())
                            hi = -1
                            lo = -1
                        }
                    }
                }
            }
        }
        return frames.joinToString("") { raw ->
            HookCodecV3.decodeFrameBytes(raw) ?: error("Failed to decode V3 frame (${raw.size}B)")
        }
    }

    @Test
    fun defaultSpeedLevelIsTen() {
        assertEquals(10, TypingEngine.DEFAULT_SPEED_LEVEL)
        assertEquals(10, TypingEngine(send = { true }).speedLevel)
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
    fun hookModeV3SendsValid2Key16x16ChordFramesForShortAndLongClinicalText() = runTest {
        val reports = mutableListOf<ByteArray>()
        val engine = TypingEngine(send = { report ->
            reports.add(report.copyOf())
            true
        })
        engine.unicodeMode = TypingEngine.MODE_HOOK
        engine.speedLevel = 10

        val text = "心率78次/分，血压120/80mmHg，SpO₂98%，BMI 24.5 kg/m²，Emoji😀！\n".repeat(12)
        engine.typeText(text)

        val decoded = decodeV3ChordReports(reports)
        assertEquals(text, decoded)
        // 验证使用了双键和弦（报告中存在同时按下两个不同键位的帧）
        assertTrue(reports.any { (it[2].toInt() and 0xFF) != 0 && (it[3].toInt() and 0xFF) != 0 })
        // 压缩 + 双键和弦下，整段 ~450 字应远少于 400 份 HID 报告
        assertTrue("Expected compact V3 report count, got ${reports.size}", reports.size < 400)
    }

    @Test
    fun gbkModeUsesKeyRollingToMinimizeHidReports() = runTest {
        val reports = mutableListOf<ByteArray>()
        val engine = TypingEngine(send = { report ->
            reports.add(report.copyOf())
            true
        })
        engine.unicodeMode = TypingEngine.MODE_GBK
        engine.speedLevel = 10
        engine.onLedReport(0x01) // NumLock ON

        engine.typeText("测试") // 两个汉字（10 位 GBK 数字）
        // 有滚键时每汉字约 7-8 份报告（无滚键约 12-14 份），两字合计应 <= 20 份
        assertTrue("Expected rolled GBK reports <= 20, got ${reports.size}", reports.size <= 20)
        // 末尾必释放全部按键
        assertTrue(reports.last().all { it.toInt() == 0 })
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
