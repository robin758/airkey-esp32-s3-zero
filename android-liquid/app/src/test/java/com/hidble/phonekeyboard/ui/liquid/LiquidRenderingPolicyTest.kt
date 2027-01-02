package com.hidble.phonekeyboard.ui.liquid

import com.hidble.phonekeyboard.ActiveInboxBatch
import com.hidble.phonekeyboard.ClipboardReceiveProgress
import com.hidble.phonekeyboard.ui.expressive.LiteTabs
import com.hidble.phonekeyboard.ui.expressive.OutputProgressState
import com.hidble.phonekeyboard.ui.liquid.components.shouldShowFloatingStatusMiniCapsule
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidRenderingPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidRenderingPolicyTest {

    @Test
    fun defaultPolicyUsesPerformanceOnLowRamOrLegacyAndroid() {
        assertEquals(
            LiquidRenderingPolicy.Performance,
            LiquidRenderingPolicy.defaultFor(isLowRamDevice = true, sdkInt = 35)
        )
        assertEquals(
            LiquidRenderingPolicy.Performance,
            LiquidRenderingPolicy.defaultFor(isLowRamDevice = false, sdkInt = 30)
        )
        assertEquals(
            LiquidRenderingPolicy.Normal,
            LiquidRenderingPolicy.defaultFor(isLowRamDevice = false, sdkInt = 31)
        )
        assertEquals(
            LiquidRenderingPolicy.Normal,
            LiquidRenderingPolicy.defaultFor(isLowRamDevice = false, sdkInt = 35)
        )
        assertFalse(LiquidRenderingPolicy.Performance.liveGlass)
        assertFalse(LiquidRenderingPolicy.Performance.expressiveMotion)
        assertTrue(LiquidRenderingPolicy.Normal.liveGlass)
        assertTrue(LiquidRenderingPolicy.Normal.expressiveMotion)
    }

    @Test
    fun floatingMiniCapsuleVisibilityFollowsCrossTabPriorityRules() {
        val idleOutput = OutputProgressState(active = false)
        val activeOutput = OutputProgressState(active = true, sent = 42, total = 200)
        val activeRx = ClipboardReceiveProgress(receivedBytes = 512, totalWireBytes = 2048, compressed = true, isImage = true)
        val batch = ActiveInboxBatch(
            batchId = "20270102_01",
            label = "患者01",
            dateKey = "2027-01-02",
            reservedSeq = 1,
            itemCount = 3,
            imageCount = 3
        )

        // Idle everywhere -> hidden
        assertFalse(shouldShowFloatingStatusMiniCapsule(LiteTabs.INPUT, idleOutput, null, null))
        assertFalse(shouldShowFloatingStatusMiniCapsule(LiteTabs.SETTINGS, idleOutput, null, null))

        // Active output hidden on INPUT tab (already shown inline), visible on other tabs
        assertFalse(shouldShowFloatingStatusMiniCapsule(LiteTabs.INPUT, activeOutput, null, null))
        assertTrue(shouldShowFloatingStatusMiniCapsule(LiteTabs.PATIENTS, activeOutput, null, null))
        assertTrue(shouldShowFloatingStatusMiniCapsule(LiteTabs.INBOX, activeOutput, null, null))
        assertTrue(shouldShowFloatingStatusMiniCapsule(LiteTabs.SETTINGS, activeOutput, null, null))

        // Active clipboard receive hidden on INBOX tab, visible on other tabs
        assertFalse(shouldShowFloatingStatusMiniCapsule(LiteTabs.INBOX, idleOutput, activeRx, null))
        assertTrue(shouldShowFloatingStatusMiniCapsule(LiteTabs.INPUT, idleOutput, activeRx, null))

        // Active batch collection hidden on INBOX tab, visible on other tabs
        assertFalse(shouldShowFloatingStatusMiniCapsule(LiteTabs.INBOX, idleOutput, null, batch))
        assertTrue(shouldShowFloatingStatusMiniCapsule(LiteTabs.INPUT, idleOutput, null, batch))
        assertTrue(shouldShowFloatingStatusMiniCapsule(LiteTabs.SETTINGS, idleOutput, null, batch))
    }
}
