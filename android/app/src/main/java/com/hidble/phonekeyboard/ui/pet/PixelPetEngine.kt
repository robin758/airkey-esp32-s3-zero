package com.hidble.phonekeyboard.ui.pet

import kotlin.random.Random

/**
 * 像素宠物纯 Kotlin 状态机与 1D 漫游/拖拽控制器（零 Android 依赖，支持纯 JVM 单测）。
 *
 * 优先级仲裁：
 *   DRAGGED > REACT(点击) > TYPING > THINKING > ALERT > CELEBRATE > SLEEP > WALK / IDLE
 */
class PixelPetEngine(
    private val random: Random = Random.Default,
    initialNowMs: Long = 0L,
    skinId: String = PetSkins.DEFAULT_SKIN_ID
) {
    companion object {
        const val TAP_COOLDOWN_MS = 250L
        const val TAP_REACT_DURATION_MS = 1_400L
        const val CELEBRATE_CLIP_DURATION_MS = 2_400L
        const val CELEBRATE_SEND_DURATION_MS = 2_200L
        const val DROP_LAND_HAPPY_DURATION_MS = 1_100L
        const val DISCONNECTED_SLEEP_DELAY_MS = 6_000L
        const val IDLE_SLEEP_DELAY_MS = 60_000L

        const val WALK_TICK_MS = 33L
        const val MAX_STEP_DT_MS = 250L
        const val MIN_WALK_HALF_TRACK_PX = 18f
        const val DEFAULT_WALK_SPEED_PX_PER_SEC = 48f

        private const val MIN_IDLE_PHASE_MS = 2_400L
        private const val MAX_IDLE_PHASE_MS = 5_200L
        private const val MIN_WALK_PHASE_MS = 1_600L
        private const val MAX_WALK_PHASE_MS = 3_800L
    }

    private var dialogues: PetDialoguePack = PixelPetDialogues.forSkin(skinId)
    private var tapCycleIndex = 0
    private var sleepBubbleShownForCycle = false

    private var signals = PetSignalSnapshot()
    private var signalsInitialized = false
    private var lastObservedClipId = 0L
    private var wasTypingActive = false

    private var motionMode = PetMotionMode.ROAM
    private var halfTrackPx = 0f
    private var walkSpeedPxPerSec = DEFAULT_WALK_SPEED_PX_PER_SEC

    private var mood = PetMood.IDLE
    private var frameIndex = 0
    private var frameAccumMs = 0L
    private var facingRight = true
    private var trackXPx = 0f

    private var isDragging = false
    private var dragOffsetXPx = 0f
    private var dragOffsetYPx = 0f

    private var lastTapMs = Long.MIN_VALUE / 4
    private var reactUntilMs = Long.MIN_VALUE / 4
    private var celebrateUntilMs = Long.MIN_VALUE / 4
    private var lastActivityMs = initialNowMs

    private var roamWalking = false
    private var roamPhaseUntilMs = initialNowMs + 2_600L

    private var bubbleText: String? = null
    private var bubbleUntilMs = Long.MIN_VALUE / 4

    fun snapshot(): PetRenderState = PetRenderState(
        mood = mood,
        frameIndex = frameIndex,
        facingRight = facingRight,
        trackXPx = trackXPx,
        dragOffsetXPx = dragOffsetXPx,
        dragOffsetYPx = dragOffsetYPx,
        isDragging = isDragging,
        bubbleText = bubbleText
    )

    fun setSkinId(skinId: String) {
        dialogues = PixelPetDialogues.forSkin(skinId)
        tapCycleIndex = 0
    }

    fun setWalkSpeedPxPerSec(speedPxPerSec: Float) {
        if (speedPxPerSec > 0f) {
            walkSpeedPxPerSec = speedPxPerSec
        }
    }

    fun setTrackHalfWidth(newHalfTrackPx: Float) {
        halfTrackPx = newHalfTrackPx.coerceAtLeast(0f)
        trackXPx = trackXPx.coerceIn(-halfTrackPx, halfTrackPx)
        if (halfTrackPx < MIN_WALK_HALF_TRACK_PX) {
            roamWalking = false
        }
    }

    fun setMotionMode(mode: PetMotionMode, nowMs: Long) {
        if (motionMode == mode) return
        motionMode = mode
        if (mode == PetMotionMode.QUIET) {
            roamWalking = false
            if (mood == PetMood.WALK) {
                transitionMood(PetMood.IDLE, nowMs)
            }
        } else {
            roamPhaseUntilMs = nowMs + 1_200L
        }
    }

    fun updateSignals(next: PetSignalSnapshot, nowMs: Long) {
        if (!signalsInitialized) {
            signalsInitialized = true
            signals = next
            lastObservedClipId = next.latestClipId
            wasTypingActive = next.typingActive
            lastActivityMs = nowMs
            syncMoodOnly(nowMs)
            return
        }

        val prev = signals
        signals = next

        // 新电脑剪贴板到达：短时庆祝
        if (next.latestClipId > lastObservedClipId) {
            lastObservedClipId = next.latestClipId
            val text = dialogues.clipboardReceivedLine
            val duration = maxOf(CELEBRATE_CLIP_DURATION_MS, PixelPetDialogues.bubbleDurationMs(text))
            celebrateUntilMs = maxOf(celebrateUntilMs, nowMs + CELEBRATE_CLIP_DURATION_MS)
            lastActivityMs = nowMs
            showBubble(text, nowMs + duration)
        }

        // 发字任务正常结束：短时庆祝（急停/报错不误报成功）
        if (wasTypingActive && !next.typingActive && next.lastOutputSucceeded && !next.hasErrorAlert) {
            val text = dialogues.sendDoneLine
            val duration = maxOf(CELEBRATE_SEND_DURATION_MS, PixelPetDialogues.bubbleDurationMs(text))
            celebrateUntilMs = maxOf(celebrateUntilMs, nowMs + CELEBRATE_SEND_DURATION_MS)
            lastActivityMs = nowMs
            showBubble(text, nowMs + duration)
        }
        wasTypingActive = next.typingActive

        // 活跃状态变化或刚连上硬件时唤醒宠物
        val newlyConnected = !prev.connected && next.connected
        val busyNow = next.typingActive || next.aiBusy || next.hasErrorAlert || next.reconnecting
        if (newlyConnected) {
            lastActivityMs = nowMs
            celebrateUntilMs = maxOf(celebrateUntilMs, nowMs + 1_200L)
            val text = if (next.pcPasteReady) dialogues.connectedInstantLine else dialogues.connectedReadyLine
            showBubble(text, nowMs + PixelPetDialogues.bubbleDurationMs(text))
        } else if (busyNow) {
            lastActivityMs = nowMs
        }

        syncMoodOnly(nowMs)
    }

    /** 轻点互动：触发开心蹦跳 + 单次轮播台词 / 状态短气泡 */
    fun onTap(nowMs: Long): Boolean {
        if (isDragging) return false
        if (nowMs - lastTapMs < TAP_COOLDOWN_MS) return false
        val wasSleeping = mood == PetMood.SLEEP
        lastTapMs = nowMs
        lastActivityMs = nowMs
        reactUntilMs = nowMs + TAP_REACT_DURATION_MS
        roamWalking = false
        val text = buildTapBubbleText(wasSleeping = wasSleeping)
        showBubble(text, nowMs + PixelPetDialogues.bubbleDurationMs(text))
        transitionMood(PetMood.HAPPY, nowMs)
        return true
    }

    /** 开始手指拎起拖拽 */
    fun onDragStart(nowMs: Long) {
        isDragging = true
        lastActivityMs = nowMs
        roamWalking = false
        clearBubble()
        transitionMood(PetMood.DRAGGED, nowMs)
    }

    /**
     * 拖拽位移增量更新，并将总位置钳制在屏幕安全可视边界内。
     */
    fun onDragDelta(
        dxPx: Float,
        dyPx: Float,
        minTotalXPx: Float,
        maxTotalXPx: Float,
        minOffsetYPx: Float,
        maxOffsetYPx: Float
    ) {
        if (!isDragging) return
        val safeMinX = minOf(minTotalXPx, maxTotalXPx)
        val safeMaxX = maxOf(minTotalXPx, maxTotalXPx)
        val safeMinY = minOf(minOffsetYPx, maxOffsetYPx)
        val safeMaxY = maxOf(minOffsetYPx, maxOffsetYPx)

        val nextTotalX = (trackXPx + dragOffsetXPx + dxPx).coerceIn(safeMinX, safeMaxX)
        dragOffsetXPx = nextTotalX - trackXPx
        dragOffsetYPx = (dragOffsetYPx + dyPx).coerceIn(safeMinY, safeMaxY)

        if (dxPx > 1.5f) {
            facingRight = true
        } else if (dxPx < -1.5f) {
            facingRight = false
        }
    }

    /** 松手拖拽：返回释放点与钳制到药丸上沿的落脚点，并触发落地俏皮气泡（非拖拽态安全空操作） */
    fun onDragEnd(nowMs: Long): PetDragDropResult {
        if (!isDragging) {
            return PetDragDropResult(
                releaseTotalXPx = trackXPx,
                releaseOffsetYPx = 0f,
                landedTrackXPx = trackXPx
            )
        }
        val releaseTotalX = trackXPx + dragOffsetXPx
        val releaseY = dragOffsetYPx
        val landedX = releaseTotalX.coerceIn(-halfTrackPx, halfTrackPx)

        trackXPx = landedX
        dragOffsetXPx = 0f
        dragOffsetYPx = 0f
        isDragging = false
        lastActivityMs = nowMs
        reactUntilMs = maxOf(reactUntilMs, nowMs + DROP_LAND_HAPPY_DURATION_MS)
        roamWalking = false
        roamPhaseUntilMs = nowMs + 2_200L
        val landText = dialogues.dragLandLine
        showBubble(landText, nowMs + PixelPetDialogues.bubbleDurationMs(landText))
        syncMoodOnly(nowMs)

        return PetDragDropResult(
            releaseTotalXPx = releaseTotalX,
            releaseOffsetYPx = releaseY,
            landedTrackXPx = landedX
        )
    }

    /** 手势被系统/弹键盘/退后台打断时安全复位，绝不悬空卡死 */
    fun onDragCancel(nowMs: Long) {
        if (!isDragging) return
        isDragging = false
        dragOffsetXPx = 0f
        dragOffsetYPx = 0f
        lastActivityMs = nowMs
        syncMoodOnly(nowMs)
    }

    /** 单步推进状态机、漫游位移与帧索引 */
    fun step(nowMs: Long, dtMs: Long): PetRenderState {
        val clampedDt = dtMs.coerceIn(0L, MAX_STEP_DT_MS)

        if (bubbleText != null && nowMs >= bubbleUntilMs) {
            clearBubble()
        }

        val targetMood = resolveMood(nowMs)
        if (targetMood != mood) {
            transitionMood(targetMood, nowMs)
        }

        if (mood == PetMood.WALK && clampedDt > 0L && halfTrackPx >= MIN_WALK_HALF_TRACK_PX) {
            val deltaX = (if (facingRight) 1f else -1f) * walkSpeedPxPerSec * (clampedDt / 1000f)
            var nextX = trackXPx + deltaX
            if (nextX >= halfTrackPx) {
                nextX = halfTrackPx
                facingRight = false
            } else if (nextX <= -halfTrackPx) {
                nextX = -halfTrackPx
                facingRight = true
            }
            trackXPx = nextX
        }

        if (clampedDt > 0L) {
            frameAccumMs += clampedDt
            val frameDur = mood.frameDurationMs.coerceAtLeast(16L)
            if (frameAccumMs >= frameDur) {
                val advance = (frameAccumMs / frameDur).toInt()
                frameAccumMs %= frameDur
                frameIndex = (frameIndex + advance) % mood.frameCount
            }
        }

        return snapshot()
    }

    /** 动态节流休眠间隔：待机与打盹大幅降频省电 */
    fun suggestedNextDelayMs(): Long = when (mood) {
        PetMood.WALK -> WALK_TICK_MS
        else -> mood.frameDurationMs
    }

    private fun syncMoodOnly(nowMs: Long) {
        val nextMood = resolveMood(nowMs)
        if (nextMood != mood) {
            transitionMood(nextMood, nowMs)
        }
    }

    private fun resolveMood(nowMs: Long): PetMood {
        if (isDragging) return PetMood.DRAGGED
        if (nowMs < reactUntilMs) return PetMood.HAPPY
        if (signals.typingActive && !signals.typingPaused) return PetMood.TYPING
        if (signals.aiBusy) return PetMood.THINKING
        if (signals.hasErrorAlert || (signals.connected && signals.usbMounted == false)) {
            return PetMood.ALERT
        }
        if (nowMs < celebrateUntilMs) return PetMood.HAPPY

        val idleElapsed = nowMs - lastActivityMs
        val shouldSleep = (!signals.connected && !signals.reconnecting && idleElapsed >= DISCONNECTED_SLEEP_DELAY_MS) ||
            (idleElapsed >= IDLE_SLEEP_DELAY_MS)
        if (shouldSleep) {
            roamWalking = false
            return PetMood.SLEEP
        }

        if (motionMode == PetMotionMode.QUIET || halfTrackPx < MIN_WALK_HALF_TRACK_PX) {
            roamWalking = false
            return PetMood.IDLE
        }

        if (nowMs >= roamPhaseUntilMs) {
            roamWalking = !roamWalking
            if (roamWalking) {
                // 贴近边缘时优先向内转身，避免原地蹭边
                facingRight = when {
                    trackXPx <= -halfTrackPx * 0.75f -> true
                    trackXPx >= halfTrackPx * 0.75f -> false
                    else -> random.nextBoolean()
                }
                roamPhaseUntilMs = nowMs + randomLongInclusive(MIN_WALK_PHASE_MS, MAX_WALK_PHASE_MS)
            } else {
                roamPhaseUntilMs = nowMs + randomLongInclusive(MIN_IDLE_PHASE_MS, MAX_IDLE_PHASE_MS)
            }
        }

        return if (roamWalking) PetMood.WALK else PetMood.IDLE
    }

    private fun transitionMood(next: PetMood, nowMs: Long) {
        if (mood == next) return
        mood = next
        frameIndex = 0
        frameAccumMs = 0L

        if (next == PetMood.SLEEP) {
            if (!sleepBubbleShownForCycle && bubbleText == null) {
                sleepBubbleShownForCycle = true
                val text = dialogues.sleepLine
                showBubble(text, nowMs + PixelPetDialogues.bubbleDurationMs(text))
            }
        } else {
            sleepBubbleShownForCycle = false
        }
    }

    private fun showBubble(text: String, untilMs: Long) {
        bubbleText = text
        bubbleUntilMs = untilMs
    }

    private fun clearBubble() {
        bubbleText = null
        bubbleUntilMs = Long.MIN_VALUE / 4
    }

    private fun buildTapBubbleText(wasSleeping: Boolean): String = when {
        signals.typingActive && signals.typingPaused -> dialogues.typingPausedLine
        signals.typingActive -> dialogues.typingActiveLine
        signals.aiBusy -> dialogues.aiBusyLine
        signals.hasErrorAlert -> dialogues.errorAlertLine
        signals.connected && signals.usbMounted == false -> dialogues.usbUnmountedLine
        signals.reconnecting -> dialogues.reconnectingLine
        wasSleeping -> dialogues.sleepLine
        else -> nextTapCycleLine()
    }

    private fun nextTapCycleLine(): String {
        val lines = dialogues.tapCycleLines
        if (lines.isEmpty()) return ""
        val chosen = lines[tapCycleIndex % lines.size]
        tapCycleIndex = (tapCycleIndex + 1) % lines.size
        return chosen
    }

    private fun randomLongInclusive(minMs: Long, maxMs: Long): Long {
        if (maxMs <= minMs) return minMs
        return minMs + random.nextLong(maxMs - minMs + 1L)
    }
}
