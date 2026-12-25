package com.hidble.phonekeyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardBleProtocolHelpersTest {

    @Test
    fun stopAckTrackerAccountsDroppedQueuedStopsAndPreservesPhysicalBootStop() {
        val tracker = BleStopAckTracker()

        val e1 = tracker.onStopEnqueued()
        assertEquals(1L, e1)
        assertEquals(1, tracker.pendingStopAckCount)

        tracker.onQueuedStopsDropped(1)
        assertEquals(0, tracker.pendingStopAckCount)

        val e2 = tracker.onStopEnqueued()
        assertEquals(2L, e2)
        assertEquals(1, tracker.pendingStopAckCount)

        assertTrue(tracker.onStoppedAckReceived())
        assertEquals(0, tracker.pendingStopAckCount)

        // 后续真实按下板载物理 BOOT 键发来 OK:STOPPED -> 必须识别为外部急停（false）
        assertFalse(tracker.onStoppedAckReceived())
        assertEquals(0, tracker.pendingStopAckCount)
    }

    @Test
    fun stopAckTrackerAccountsDispatchFailureWithoutGoingNegative() {
        val tracker = BleStopAckTracker()
        tracker.onStopEnqueued()
        tracker.onStopDispatchFailed()
        assertEquals(0, tracker.pendingStopAckCount)

        tracker.onStopDispatchFailed()
        tracker.onQueuedStopsDropped(3)
        assertEquals(0, tracker.pendingStopAckCount)
        assertFalse(tracker.onStoppedAckReceived())
    }

    @Test
    fun stopAckTrackerResetAdvancesEpochAndClearsPending() {
        val tracker = BleStopAckTracker()
        tracker.onStopEnqueued()
        tracker.onStopEnqueued()
        val before = tracker.stopEpoch
        tracker.reset()
        assertTrue(tracker.stopEpoch > before)
        assertEquals(0, tracker.pendingStopAckCount)
    }

    @Test
    fun stopAckTrackerCoalescesConsecutiveStopsAndSelfHealsAfterTimeout() {
        val tracker = BleStopAckTracker()

        // 连续双 STOP（无新命令夹在中间）时合并待确认计数为 1，匹配固件合并仅回 1 次 OK:STOPPED
        val e1 = tracker.onStopEnqueued(nowMs = 1000L, coalesceIfPending = false)
        val e2 = tracker.onStopEnqueued(nowMs = 1020L, coalesceIfPending = true)
        assertEquals(1L, e1)
        assertEquals(2L, e2)
        assertEquals(1, tracker.pendingStopAckCount)
        assertTrue(tracker.onStoppedAckReceived())
        assertEquals(0, tracker.pendingStopAckCount)

        // 若单次 OK:STOPPED BLE 通知丢包，超过 1500ms 自愈窗口后自动归零，绝不永久阻塞新命令 ACK
        tracker.onStopEnqueued(nowMs = 5000L, coalesceIfPending = false)
        assertEquals(1, tracker.effectivePendingCount(nowMs = 6000L))
        assertEquals(0, tracker.effectivePendingCount(nowMs = 5000L + BleStopAckTracker.STOP_ACK_EXPIRE_MS))
        assertEquals(0, tracker.pendingStopAckCount)
    }

    @Test
    fun debugAssemblerReassemblesLowMtuChunksLosslessly() {
        val asm = BleDebugAssembler()
        val expected =
            "DBG:mount=1 susp=0 ready=1 hidrdy=1 umod=4 spd=8 nl=1/1 cl=1/0 aalt=1 kroll=0 " +
                "bidir=1 csub=1/1 phelp=1/2 os=MAC hz=1000 caps=TEXTN,HOOK sn=0123456789ABCDEF"
        val body = expected.removePrefix("DBG:")
        var offset = 0
        var chunkCount = 0
        while (offset < body.length) {
            val end = minOf(offset + 15, body.length)
            val pkt = "DBG+:" + body.substring(offset, end)
            assertTrue("MTU=23 packet must fit 20 bytes: $pkt", pkt.toByteArray(Charsets.UTF_8).size <= 20)
            assertNull(asm.feed(pkt))
            offset = end
            chunkCount++
        }
        assertTrue(chunkCount >= 10)
        assertEquals(expected, asm.feed("DBG:END"))
    }

    @Test
    fun debugAssemblerSupportsSinglePacketAndReset() {
        val asm = BleDebugAssembler()
        val single = "DBG:mount=1 os=WIN spd=8 sn=0001"
        assertEquals(single, asm.feed(single))
        assertEquals("OK", asm.feed("OK"))
        assertEquals("STATUS:USB=1", asm.feed("STATUS:USB=1"))

        assertNull(asm.feed("DBG+:mount=1 "))
        asm.reset()
        assertEquals("DBG:", asm.feed("DBG:END"))
    }

    @Test
    fun commandChunkerPreservesSurrogatePairsAndSplitsByMtu() {
        val emoji = "\uD83D\uDE00" // 4 UTF-8 bytes, 2 UTF-16 chars
        val sample = "患者$emoji" // 6 + 4 = 10 UTF-8 bytes
        // 8 bytes cannot fit the 4-byte emoji -> must stop cleanly after "患者" (6 bytes), never split surrogate pair
        val head = BleCommandChunker.takeUtf8Bytes(sample, 8)
        assertEquals("患者", head)
        val tail = sample.substring(head.length)
        assertEquals(emoji, tail)
        // Even if maxBytes < 4, single code point still advances by whole surrogate pair (no infinite loop)
        assertEquals(emoji, BleCommandChunker.takeUtf8Bytes(emoji, 2))

        val cmds = BleCommandChunker.splitTextToCommands("第一行\r\n第二行\r第三行", maxBytes = 6)
        assertEquals(
            listOf("TEXT:第一", "TEXT:行", "KEY:ENTER", "TEXT:第二", "TEXT:行", "KEY:ENTER", "TEXT:第三", "TEXT:行"),
            cmds
        )

        val packets = BleCommandChunker.chunkCommandForMtu("TEXT:" + "A".repeat(40), mtu = 23)
        assertEquals(3, packets.size)
        assertTrue(packets.all { it.size <= 20 })
        val reassembled = packets.fold(ByteArray(0)) { acc, b -> acc + b }.toString(Charsets.UTF_8)
        assertEquals("TEXT:" + "A".repeat(40) + "\n", reassembled)
    }

    @Test
    fun statusLineParserHandlesAllFirmwareNotices() {
        assertEquals(BleStatusNotice.UsbState(true), BleStatusLineParser.parse("STATUS:USB=1"))
        assertEquals(BleStatusNotice.UsbState(false), BleStatusLineParser.parse("STATUS:USB=0"))
        assertEquals(
            BleStatusNotice.Caps(hasTextN = true, hasHook = true, raw = "STATUS:CAPS=TEXTN,HOOK"),
            BleStatusLineParser.parse("STATUS:CAPS=TEXTN,HOOK")
        )
        assertEquals(
            BleStatusNotice.Caps(hasTextN = false, hasHook = true, raw = "STATUS:CAPS=HOOK"),
            BleStatusLineParser.parse("STATUS:CAPS=HOOK")
        )
        assertEquals(BleStatusNotice.NumLockUnknown, BleStatusLineParser.parse("STATUS:NUMLOCK=UNK"))
        assertEquals(BleStatusNotice.NumLockUnknown, BleStatusLineParser.parse("STATUS:NUMLOCK=UNKNOWN"))
        assertEquals(
            BleStatusNotice.HostOs(os = "MAC", raw = "STATUS:OS=MAC"),
            BleStatusLineParser.parse("STATUS:OS=MAC")
        )
        assertEquals(
            BleStatusNotice.PasteState(ready = true, os = "WIN"),
            BleStatusLineParser.parse("STATUS:PASTE=1,OS=WIN")
        )
        assertEquals(
            BleStatusNotice.PasteState(ready = false, os = null),
            BleStatusLineParser.parse("STATUS:PASTE=0")
        )
        assertEquals(BleStatusNotice.StoppedAck, BleStatusLineParser.parse("OK:STOPPED"))
        assertEquals(
            BleStatusNotice.FirmwareError("ERR:HID_NOT_READY", isHidError = true),
            BleStatusLineParser.parse("ERR:HID_NOT_READY")
        )
        assertEquals(
            BleStatusNotice.FirmwareError("ERR:PASTE_CRC", isHidError = false),
            BleStatusLineParser.parse("ERR:PASTE_CRC")
        )
        assertEquals(
            BleStatusNotice.PlainAck("OK:PASTED"),
            BleStatusLineParser.parse("OK:PASTED")
        )

        assertEquals(
            BleStatusNotice.Caps(
                hasTextN = true,
                hasHook = true,
                raw = "STATUS:CAPS=TEXTN,HOOK,CLIP2=128",
                clipV2MaxWireBytes = 128 * 1024
            ),
            BleStatusLineParser.parse("STATUS:CAPS=TEXTN,HOOK,CLIP2=128")
        )
        assertEquals(
            BleStatusNotice.Caps(
                hasTextN = false,
                hasHook = false,
                raw = "STATUS:CAPS=CLIP2=32",
                clipV2MaxWireBytes = 32 * 1024
            ),
            BleStatusLineParser.parse("STATUS:CAPS=CLIP2=32")
        )
        assertEquals(
            BleStatusNotice.Caps(
                hasTextN = false,
                hasHook = false,
                raw = "STATUS:CLIP2=128",
                clipV2MaxWireBytes = 128 * 1024
            ),
            BleStatusLineParser.parse("STATUS:CLIP2=128")
        )
        assertEquals(
            BleStatusNotice.PasteState(ready = true, os = "WIN", helperV2 = true),
            BleStatusLineParser.parse("STATUS:PASTE=1,OS=WIN,V=2")
        )
        assertEquals(
            BleStatusNotice.PasteVersion(v2 = true),
            BleStatusLineParser.parse("STATUS:PASTE_V=2")
        )
        assertEquals(
            BleStatusNotice.PlainAck("OK:PASTED_MANUAL"),
            BleStatusLineParser.parse("OK:PASTED_MANUAL")
        )

        assertEquals(
            BleStatusNotice.Caps(
                hasTextN = true,
                hasHook = true,
                raw = "STATUS:CAPS=TEXTN,HOOK3,HOOKB,CLIP2=128",
                clipV2MaxWireBytes = 128 * 1024,
                hasHookBinary = true
            ),
            BleStatusLineParser.parse("STATUS:CAPS=TEXTN,HOOK3,HOOKB,CLIP2=128")
        )
        assertEquals(
            BleStatusNotice.Caps(
                hasTextN = false,
                hasHook = true,
                raw = "STATUS:CAPS=HOOKB",
                hasHookBinary = true
            ),
            BleStatusLineParser.parse("STATUS:CAPS=HOOKB")
        )
        val dbg = BleStatusLineParser.parse(
            "DBG:mount=1 susp=0 ready=1 umod=4 spd=10 bidir=1 phelp=1/2 os=UNK caps=TEXTN,HOOK3,HOOKB,CLIP2=128 pv2=1 hv2=1 sn=1234"
        ) as BleStatusNotice.DebugReport
        assertEquals(true, dbg.usbMounted)
        assertEquals("MAC", dbg.detectedHostOs)
        assertTrue(dbg.hasHelperUpdate)
        assertTrue(dbg.pcPasteReady)
        assertEquals("MAC", dbg.pcHelperOs)
        assertTrue(dbg.hasTextN)
        assertTrue(dbg.hasHook)
        assertTrue(dbg.hasHookBinary)
        assertEquals(128 * 1024, dbg.clipV2MaxWireBytes)
        assertEquals(true, dbg.pcHelperClipV2)
    }

    @Test
    fun configSyncPlannerDiffsOnlyChangedFieldsAndGuardsLegacyKeyRoll() {
        // Legacy firmware (supportsTextEscaped=false) skips default keyRolling=false
        val legacyPlan = BleConfigSyncPlanner.plan(
            synced = BleSyncedConfig(),
            speedLevel = 8,
            unicodeMode = TypingEngine.MODE_GBK,
            asciiAltEnabled = true,
            keyRollingEnabled = false,
            supportsTextEscaped = false
        )
        assertEquals(listOf("SPEED:8", "UMOD:2", "ASCII_ALT:1"), legacyPlan.map { it.command })

        // New firmware (supportsTextEscaped=true) includes KEY_ROLL:0 when unsynced
        val modernPlan = BleConfigSyncPlanner.plan(
            synced = BleSyncedConfig(speed = 8, umod = 2, asciiAlt = true, keyRolling = null),
            speedLevel = 8,
            unicodeMode = 2,
            asciiAltEnabled = true,
            keyRollingEnabled = false,
            supportsTextEscaped = true
        )
        assertEquals(listOf("KEY_ROLL:0"), modernPlan.map { it.command })

        // Explicit keyRolling=true is synced even on legacy firmware (firmware returns ERR:INVALID_CMD and degrades cleanly)
        val explicitRoll = BleConfigSyncPlanner.plan(
            synced = BleSyncedConfig(speed = 8, umod = 2, asciiAlt = true, keyRolling = false),
            speedLevel = 8,
            unicodeMode = 2,
            asciiAltEnabled = true,
            keyRollingEnabled = true,
            supportsTextEscaped = false
        )
        assertEquals(listOf("KEY_ROLL:1"), explicitRoll.map { it.command })

        // Identical state produces zero BLE commands
        val noOp = BleConfigSyncPlanner.plan(
            synced = BleSyncedConfig(speed = 8, umod = 4, asciiAlt = false, keyRolling = false),
            speedLevel = 8,
            unicodeMode = 4,
            asciiAltEnabled = false,
            keyRollingEnabled = false,
            supportsTextEscaped = true
        )
        assertTrue(noOp.isEmpty())
    }

    @Test
    fun detectPhoneHidHostOsAndDefaultBannerCoverDualLinkStates() {
        assertEquals("MAC", ClipboardIntentCoordinator.detectPhoneHidHostOs("Robin's MacBook Pro"))
        assertEquals("MAC", ClipboardIntentCoordinator.detectPhoneHidHostOs("My Mac"))
        assertEquals("WIN", ClipboardIntentCoordinator.detectPhoneHidHostOs("DESKTOP-8A1BC2"))
        assertEquals("WIN", ClipboardIntentCoordinator.detectPhoneHidHostOs("ThinkPad X1"))
        assertNull(ClipboardIntentCoordinator.detectPhoneHidHostOs("Hospital-Terminal-01"))
        assertNull(ClipboardIntentCoordinator.detectPhoneHidHostOs("Macaroni"))

        val unmounted = ClipboardIntentCoordinator.computeDefaultBanner(
            board = BoardLinkSnapshot(connected = true, usbMounted = false),
            phoneHidConnected = false,
            instantPasteEnabled = true,
            receiveEnabled = true,
            silentReconnecting = false
        )
        assertEquals(com.hidble.phonekeyboard.ui.expressive.StatusTone.WARN, unmounted.tone)

        val pasteMac = ClipboardIntentCoordinator.computeDefaultBanner(
            board = BoardLinkSnapshot(connected = true, usbMounted = true, pcPasteReady = true, pcHelperOs = "MAC"),
            phoneHidConnected = false,
            instantPasteEnabled = true,
            receiveEnabled = true,
            silentReconnecting = false
        )
        assertEquals(com.hidble.phonekeyboard.ui.expressive.StatusTone.SUCCESS, pasteMac.tone)
        assertTrue(pasteMac.message.contains("macOS"))
    }

    @Test
    fun statusLineParserParsesFirmwareVersionFromStatusAndDebug() {
        val fw = BleStatusLineParser.parse("STATUS:FW=4.14.0") as BleStatusNotice.FirmwareVersion
        assertEquals("4.14.0", fw.version)

        val dbg = BleStatusLineParser.parse(
            "DBG:mount=1 susp=0 ready=1 hidrdy=1 umod=2 spd=10 bidir=1 phelp=1/1 os=WIN hz=1000 caps=TEXTN,HOOK3,HOOKB,CLIP2=128 pv2=1 hv2=1 fw=4.14.0 sn=B154"
        ) as BleStatusNotice.DebugReport
        assertEquals("4.14.0", dbg.firmwareVersion)
        assertEquals(128 * 1024, dbg.clipV2MaxWireBytes)
        assertTrue(dbg.hasHookBinary)
    }
}
