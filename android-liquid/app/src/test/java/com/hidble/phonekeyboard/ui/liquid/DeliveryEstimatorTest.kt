package com.hidble.phonekeyboard.ui.liquid

import com.hidble.phonekeyboard.TypingEngine
import com.hidble.phonekeyboard.ui.liquid.foundation.DeliveryEstimator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryEstimatorTest {

    @Test
    fun instantPasteShowsSubSecondBadgeAndInstantActionLabel() {
        val empty = DeliveryEstimator.estimate(
            charCount = 0,
            pcPasteActive = true,
            unicodeMode = TypingEngine.MODE_GBK,
            speedLevel = 10
        )
        assertTrue(empty.isInstantPaste)
        assertEquals("瞬发就绪", empty.badgeText)
        assertEquals("瞬发到电脑", empty.primaryButtonLabel)

        val nonEmpty = DeliveryEstimator.estimate(
            charCount = 600,
            pcPasteActive = true,
            unicodeMode = TypingEngine.MODE_GBK,
            speedLevel = 5
        )
        assertTrue(nonEmpty.isInstantPaste)
        assertEquals("瞬发 ~0.2s", nonEmpty.badgeText)
        assertEquals("瞬发到电脑", nonEmpty.primaryButtonLabel)
    }

    @Test
    fun keyboardFallbackEstimatesSecondsAndMinutesBySpeedAndMode() {
        val empty = DeliveryEstimator.estimate(
            charCount = 0,
            pcPasteActive = false,
            unicodeMode = TypingEngine.MODE_GBK,
            speedLevel = 10
        )
        assertFalse(empty.isInstantPaste)
        assertEquals("", empty.badgeText)
        assertEquals("发送到电脑", empty.primaryButtonLabel)

        val fastGbk = DeliveryEstimator.estimate(
            charCount = 130,
            pcPasteActive = false,
            unicodeMode = TypingEngine.MODE_GBK,
            speedLevel = 10
        )
        assertEquals("GBK ~2s", fastGbk.badgeText)

        val slowGbk = DeliveryEstimator.estimate(
            charCount = 350,
            pcPasteActive = false,
            unicodeMode = TypingEngine.MODE_GBK,
            speedLevel = 1
        )
        assertEquals("GBK ~1分10秒", slowGbk.badgeText)

        val hook = DeliveryEstimator.estimate(
            charCount = 210,
            pcPasteActive = false,
            unicodeMode = TypingEngine.MODE_HOOK,
            speedLevel = 10
        )
        assertEquals("钩子 ~2s", hook.badgeText)
    }
}
