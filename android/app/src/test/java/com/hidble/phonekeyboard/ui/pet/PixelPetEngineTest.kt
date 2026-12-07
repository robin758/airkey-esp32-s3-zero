package com.hidble.phonekeyboard.ui.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PixelPetEngineTest {

    @Test
    fun moodPriorityRespectsDragOverReactOverTypingOverThinkingOverAlert() {
        val engine = PixelPetEngine(random = Random(42), initialNowMs = 1_000L)
        engine.setTrackHalfWidth(120f)
        engine.updateSignals(
            PetSignalSnapshot(
                connected = true,
                usbMounted = false,
                aiBusy = true,
                typingActive = true,
                hasErrorAlert = true
            ),
            nowMs = 1_000L
        )

        // TYPING 高于 THINKING / ALERT
        assertEquals(PetMood.TYPING, engine.step(1_050L, 50L).mood)

        // 点击 REACT 临时高于 TYPING
        assertTrue(engine.onTap(1_100L))
        assertEquals(PetMood.HAPPY, engine.step(1_150L, 50L).mood)
        assertNotNull(engine.snapshot().bubbleText)

        // 拖拽 DRAGGED 最高优先级，覆盖点击与发字
        engine.onDragStart(1_200L)
        val dragged = engine.step(1_250L, 50L)
        assertEquals(PetMood.DRAGGED, dragged.mood)
        assertTrue(dragged.isDragging)
        assertNull(dragged.bubbleText)

        // 取消拖拽后回到活跃高优先级状态
        engine.onDragCancel(1_300L)
        assertFalse(engine.snapshot().isDragging)
        assertEquals(PetMood.HAPPY, engine.step(1_350L, 50L).mood)

        // 点击窗口过期后回到 TYPING -> 关闭发字回 THINKING -> 关闭 AI 回 ALERT
        assertEquals(PetMood.TYPING, engine.step(2_600L, 50L).mood)

        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = false, aiBusy = true, typingActive = false),
            nowMs = 2_650L
        )
        assertEquals(PetMood.THINKING, engine.step(2_700L, 50L).mood)

        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = false, aiBusy = false, typingActive = false),
            nowMs = 2_750L
        )
        assertEquals(PetMood.ALERT, engine.step(2_800L, 50L).mood)
    }

    @Test
    fun shinchanSingleTapCyclesThroughAllConfiguredLinesInOrder() {
        val engine = PixelPetEngine(
            random = Random(2),
            initialNowMs = 0L,
            skinId = PetSkins.SKIN_SHINCHAN_ID
        )
        engine.updateSignals(PetSignalSnapshot(connected = true, usbMounted = true), nowMs = 0L)

        val expected = PixelPetDialogues.SHINCHAN.tapCycleLines
        assertEquals(5, expected.size)

        var now = 1_000L
        expected.forEach { line ->
            assertTrue(engine.onTap(now))
            assertEquals(line, engine.snapshot().bubbleText)
            now += 400L
        }
        // 播完一轮后无缝回到第 1 句
        assertTrue(engine.onTap(now))
        assertEquals(expected.first(), engine.snapshot().bubbleText)
    }

    @Test
    fun sleepingTapAndEnterSleepTriggerSkinSpecificSleepLine() {
        val shinchan = PixelPetEngine(
            random = Random(6),
            initialNowMs = 0L,
            skinId = PetSkins.SKIN_SHINCHAN_ID
        )
        shinchan.updateSignals(PetSignalSnapshot(connected = false), nowMs = 0L)

        val tSleep = PixelPetEngine.DISCONNECTED_SLEEP_DELAY_MS + 100L
        val sleeping = shinchan.step(tSleep, 100L)
        assertEquals(PetMood.SLEEP, sleeping.mood)
        assertEquals(PixelPetDialogues.SHINCHAN.sleepLine, sleeping.bubbleText)

        // 趴睡状态下轻点依然弹出趴睡专属台词并唤醒
        assertTrue(shinchan.onTap(tSleep + 5_000L))
        assertEquals(PetMood.HAPPY, shinchan.snapshot().mood)
        assertEquals(PixelPetDialogues.SHINCHAN.sleepLine, shinchan.snapshot().bubbleText)

        // 小橘猫使用独立的猫咪趴睡与单点台词包
        val cat = PixelPetEngine(
            random = Random(6),
            initialNowMs = 0L,
            skinId = PetSkins.SKIN_ORANGE_CAT_ID
        )
        cat.updateSignals(PetSignalSnapshot(connected = false), nowMs = 0L)
        val catSleep = cat.step(tSleep, 100L)
        assertEquals(PixelPetDialogues.ORANGE_CAT.sleepLine, catSleep.bubbleText)
    }

    @Test
    fun coldStartDoesNotCelebrateExistingClipboardAndNewClipTriggersCelebrate() {
        val engine = PixelPetEngine(
            random = Random(7),
            initialNowMs = 0L,
            skinId = PetSkins.SKIN_SHINCHAN_ID
        )
        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = true, latestClipId = 10L),
            nowMs = 0L
        )
        assertEquals(PetMood.IDLE, engine.step(100L, 100L).mood)
        assertNull(engine.snapshot().bubbleText)

        // 新剪贴板到达（id 递增）触发短暂开心与小新气泡
        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = true, latestClipId = 11L),
            nowMs = 200L
        )
        val celebrating = engine.step(300L, 100L)
        assertEquals(PetMood.HAPPY, celebrating.mood)
        assertEquals(PixelPetDialogues.SHINCHAN.clipboardReceivedLine, celebrating.bubbleText)

        // 庆祝与气泡窗口全部结束后回落且气泡消失
        val after = engine.step(200L + 4_500L, 50L)
        assertTrue(after.mood == PetMood.IDLE || after.mood == PetMood.WALK)
        assertNull(after.bubbleText)
    }

    @Test
    fun typingCompletionCelebratesOnlyWhenSucceeded() {
        val engine = PixelPetEngine(
            random = Random(9),
            initialNowMs = 0L,
            skinId = PetSkins.SKIN_ORANGE_CAT_ID
        )
        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = true, typingActive = true),
            nowMs = 0L
        )
        assertEquals(PetMood.TYPING, engine.step(100L, 100L).mood)

        // 手动急停（lastOutputSucceeded = false）不应误报发送完成
        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = true, typingActive = false, lastOutputSucceeded = false),
            nowMs = 200L
        )
        assertNull(engine.snapshot().bubbleText)

        // 再次发字并正常完成 -> 触发庆祝
        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = true, typingActive = true),
            nowMs = 300L
        )
        engine.updateSignals(
            PetSignalSnapshot(connected = true, usbMounted = true, typingActive = false, lastOutputSucceeded = true),
            nowMs = 400L
        )
        val done = engine.step(450L, 50L)
        assertEquals(PetMood.HAPPY, done.mood)
        assertEquals(PixelPetDialogues.ORANGE_CAT.sendDoneLine, done.bubbleText)
    }

    @Test
    fun dragClampsToScreenBoundsAndLandsWithDialogueOnPillTrack() {
        val engine = PixelPetEngine(
            random = Random(3),
            initialNowMs = 0L,
            skinId = PetSkins.SKIN_SHINCHAN_ID
        )
        engine.setTrackHalfWidth(80f)
        engine.updateSignals(PetSignalSnapshot(connected = true, usbMounted = true), nowMs = 0L)

        engine.onDragStart(100L)
        engine.onDragDelta(
            dxPx = 500f,
            dyPx = -800f,
            minTotalXPx = -200f,
            maxTotalXPx = 200f,
            minOffsetYPx = -400f,
            maxOffsetYPx = 0f
        )
        val mid = engine.snapshot()
        assertEquals(200f, mid.totalOffsetXPx, 0.01f)
        assertEquals(-400f, mid.dragOffsetYPx, 0.01f)
        assertTrue(mid.facingRight)

        // 松手时水平落脚点被钳制回药丸安全轨道 [-80, 80] 并弹出落地俏皮台词
        val drop = engine.onDragEnd(200L)
        assertEquals(200f, drop.releaseTotalXPx, 0.01f)
        assertEquals(-400f, drop.releaseOffsetYPx, 0.01f)
        assertEquals(80f, drop.landedTrackXPx, 0.01f)

        val landed = engine.snapshot()
        assertFalse(landed.isDragging)
        assertEquals(80f, landed.trackXPx, 0.01f)
        assertEquals(0f, landed.dragOffsetXPx, 0.01f)
        assertEquals(0f, landed.dragOffsetYPx, 0.01f)
        assertEquals(PetMood.HAPPY, landed.mood)
        assertEquals(PixelPetDialogues.SHINCHAN.dragLandLine, landed.bubbleText)

        // 屏幕旋转或切 3 Tab 轨道变窄时自动钳制坐标
        engine.setTrackHalfWidth(50f)
        assertEquals(50f, engine.snapshot().trackXPx, 0.01f)
    }

    @Test
    fun roamWalkBouncesWithinTrackAndQuietModeStopsWalking() {
        val engine = PixelPetEngine(random = Random(1), initialNowMs = 0L)
        engine.setTrackHalfWidth(40f)
        engine.setWalkSpeedPxPerSec(100f)
        engine.updateSignals(PetSignalSnapshot(connected = true, usbMounted = true), nowMs = 0L)

        var sawWalk = false
        var sawLeftTurn = false
        var now = 0L
        repeat(240) {
            now += 50L
            val s = engine.step(now, 50L)
            assertTrue("x=${s.trackXPx} out of [-40, 40]", s.trackXPx in -40.01f..40.01f)
            if (s.mood == PetMood.WALK) {
                sawWalk = true
                if (!s.facingRight) sawLeftTurn = true
            }
        }
        assertTrue("Expected pet to walk in ROAM mode", sawWalk)
        assertTrue("Expected pet to bounce/turn left within track", sawLeftTurn)

        // 切换安静模式后立即停止漫游
        engine.setMotionMode(PetMotionMode.QUIET, now)
        val quiet = engine.step(now + 100L, 100L)
        assertEquals(PetMood.IDLE, quiet.mood)
        assertEquals(PetMood.IDLE.frameDurationMs, engine.suggestedNextDelayMs())
    }

    @Test
    fun idleAndDisconnectedTriggerSleepWithLowWakeupRate() {
        val engine = PixelPetEngine(random = Random(5), initialNowMs = 0L)
        engine.setTrackHalfWidth(100f)
        engine.updateSignals(PetSignalSnapshot(connected = false), nowMs = 0L)

        // 未连接 6 秒后自动打盹
        val sleeping = engine.step(PixelPetEngine.DISCONNECTED_SLEEP_DELAY_MS + 100L, 100L)
        assertEquals(PetMood.SLEEP, sleeping.mood)
        assertEquals(PetMood.SLEEP.frameDurationMs, engine.suggestedNextDelayMs())

        // 点击瞬间唤醒
        assertTrue(engine.onTap(PixelPetEngine.DISCONNECTED_SLEEP_DELAY_MS + 200L))
        assertEquals(PetMood.HAPPY, engine.snapshot().mood)

        // 已连接但空闲超 60 秒同样进入打盹
        val tConn = 20_000L
        engine.updateSignals(PetSignalSnapshot(connected = true, usbMounted = true), nowMs = tConn)
        val idleSleep = engine.step(tConn + PixelPetEngine.IDLE_SLEEP_DELAY_MS + 100L, 100L)
        assertEquals(PetMood.SLEEP, idleSleep.mood)
    }

    @Test
    fun tapCooldownPreventsRapidDoubleTrigger() {
        val engine = PixelPetEngine(random = Random(11), initialNowMs = 0L)
        engine.updateSignals(PetSignalSnapshot(connected = true, usbMounted = true), nowMs = 0L)

        assertTrue(engine.onTap(1_000L))
        assertFalse(engine.onTap(1_100L))
        assertTrue(engine.onTap(1_300L))
    }

    @Test
    fun onDragEndWithoutActiveDragIsSafeNoOp() {
        val engine = PixelPetEngine(
            random = Random(12),
            initialNowMs = 0L,
            skinId = PetSkins.SKIN_SHINCHAN_ID
        )
        engine.setTrackHalfWidth(80f)
        engine.updateSignals(PetSignalSnapshot(connected = true, usbMounted = true), nowMs = 0L)
        val before = engine.snapshot()

        val result = engine.onDragEnd(500L)
        val after = engine.snapshot()
        assertEquals(before.trackXPx, result.landedTrackXPx, 0.01f)
        assertFalse(after.isDragging)
        assertNull("Spurious onDragEnd must not emit drag-land dialogue", after.bubbleText)
    }
}
