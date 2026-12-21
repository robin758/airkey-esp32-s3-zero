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

        // 模拟瞬发粘贴超时刚入队 STOP，紧接着用户又点急停清空旧队列再入队新 STOP
        val e1 = tracker.onStopEnqueued()
        assertEquals(1L, e1)
        assertEquals(1, tracker.pendingStopAckCount)

        // 清空队列时移除 1 个尚未发出的 STOP
        tracker.onQueuedStopsDropped(1)
        assertEquals(0, tracker.pendingStopAckCount)

        val e2 = tracker.onStopEnqueued()
        assertEquals(2L, e2)
        assertEquals(1, tracker.pendingStopAckCount)

        // 收到本次软件 STOP 对应的 OK:STOPPED -> 返回 true 并清零计数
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

        // 冗余扣减不产生负数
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
    fun debugAssemblerReassemblesLowMtuChunksLosslessly() {
        val asm = BleDebugAssembler()
        val expected =
            "DBG:mount=1 susp=0 ready=1 hidrdy=1 umod=4 spd=8 nl=1/1 cl=1/0 aalt=1 kroll=0 " +
                "bidir=1 csub=1/1 phelp=1/2 os=MAC hz=1000 caps=TEXTN,HOOK sn=0123456789ABCDEF"
        val body = expected.removePrefix("DBG:")
        // 模拟 MTU=23 20B 载荷：前缀 "DBG+:" 占 5B，每片正文最多 15B（包含超长 token 被劈断场景）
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
}
