package com.hidble.phonekeyboard.ui.pet

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hidble.phonekeyboard.ui.expressive.isLightSurface
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.roundToInt

private val PILL_CORNER_SAFE_INSET = 10.dp
private val PET_DRAG_LIFT_ABOVE_FINGER = 56.dp
private const val PET_DRAG_LIFT_SCALE = 1.15f

/** 夜间深色/纯黑 OLED 下轻柔降亮，避免像素小猫在夜班屏幕过于刺眼 */
private val NIGHT_DIM_FILTER: ColorFilter by lazy {
    ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.90f, 0f, 0f, 0f, 0f,
                0f, 0.90f, 0f, 0f, 0f,
                0f, 0f, 0.90f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

/**
 * 底部悬浮药丸上沿像素小橘猫覆盖层：
 * - 外层全屏 Box 无触摸修饰符，空白区域 100% 穿透不挡列表滑动与导航点击；
 * - 仅宠物自身 48×48dp 区域响应轻点与拖拽，拖拽基于根窗口坐标系防抖动，松手弹性回落药丸上沿；
 * - 帧循环绑定 Lifecycle.State.RESUMED，弹键盘/进全屏页/开弹窗/退后台自动暂停零耗电。
 */
@Composable
fun PixelPetDockOverlay(
    enabled: Boolean,
    visible: Boolean,
    pausedByOverlay: Boolean,
    motionMode: PetMotionMode,
    skin: PetSkinSpec,
    signals: PetSignalSnapshot,
    pillWidthPx: Int,
    pillTopFromBottomPx: Int,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val isLight = MaterialTheme.colorScheme.isLightSurface

    val sheet by produceState<ImageBitmap?>(
        initialValue = PixelPetAssets.peek(skin),
        key1 = skin.assetPath
    ) {
        value = PixelPetAssets.load(context, skin)
    }

    val engine = remember(skin.id) {
        PixelPetEngine(
            initialNowMs = SystemClock.uptimeMillis(),
            skinId = skin.id
        )
    }
    var renderState by remember(skin.id) { mutableStateOf(engine.snapshot()) }

    val dropDeltaX = remember(skin.id) { Animatable(0f) }
    val dropDeltaY = remember(skin.id) { Animatable(0f) }
    val dragLiftY = remember(skin.id) { Animatable(0f) }
    val dragScale = remember(skin.id) { Animatable(1f) }
    var dropAnimJob by remember(skin.id) { mutableStateOf<Job?>(null) }
    var liftAnimJob by remember(skin.id) { mutableStateOf<Job?>(null) }

    var containerWidthPx by remember { mutableIntStateOf(0) }
    var containerHeightPx by remember { mutableIntStateOf(0) }
    var petCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val petDisplaySize = skin.displaySizeDp.dp
    val petSizePx = with(density) { petDisplaySize.toPx() }
    val groundingOverlapPx = with(density) { skin.groundingOverlapDp.dp.toPx() }
    val pillCornerInsetPx = with(density) { PILL_CORNER_SAFE_INSET.toPx() }
    val dragLiftPx = with(density) { PET_DRAG_LIFT_ABOVE_FINGER.toPx() }
    val edgeMarginPx = with(density) { 8.dp.toPx() }
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()

    // 根据屏幕密度标定自然步行速度（约 34dp/秒）
    LaunchedEffect(density, skin.id) {
        engine.setWalkSpeedPxPerSec(with(density) { 34.dp.toPx() })
    }

    // 响应 3 Tab / 4 Tab 切换、横竖屏旋转与分屏尺寸变化
    LaunchedEffect(skin.id, pillWidthPx, petSizePx, pillCornerInsetPx) {
        val halfTrack = if (pillWidthPx > 0) {
            ((pillWidthPx.toFloat() - petSizePx - pillCornerInsetPx * 2f) / 2f).coerceAtLeast(0f)
        } else {
            0f
        }
        engine.setTrackHalfWidth(halfTrack)
        renderState = engine.snapshot()
    }

    LaunchedEffect(skin.id, motionMode) {
        engine.setMotionMode(motionMode, SystemClock.uptimeMillis())
        renderState = engine.snapshot()
    }

    LaunchedEffect(skin.id, signals) {
        engine.updateSignals(signals, SystemClock.uptimeMillis())
        renderState = engine.snapshot()
    }

    val currentContainerW by rememberUpdatedState(containerWidthPx)
    val currentContainerH by rememberUpdatedState(containerHeightPx)
    val currentPillTopFromBottom by rememberUpdatedState(pillTopFromBottomPx)
    val currentStatusTop by rememberUpdatedState(statusBarTopPx)
    val currentNavBottom by rememberUpdatedState(navBarBottomPx)

    // 主帧调度循环：仅在可见、无弹窗遮挡、资源已就绪且 Activity 处于 RESUMED 时运行
    LaunchedEffect(lifecycleOwner, skin.id, visible, pausedByOverlay, sheet) {
        if (!visible || pausedByOverlay || sheet == null) {
            liftAnimJob?.cancel()
            dropAnimJob?.cancel()
            dragLiftY.snapTo(0f)
            dragScale.snapTo(1f)
            dropDeltaX.snapTo(0f)
            dropDeltaY.snapTo(0f)
            engine.onDragCancel(SystemClock.uptimeMillis())
            renderState = engine.snapshot()
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            dragLiftY.snapTo(0f)
            dragScale.snapTo(1f)
            dropDeltaX.snapTo(0f)
            dropDeltaY.snapTo(0f)
            var lastTick = SystemClock.uptimeMillis()
            try {
                while (isActive) {
                    val now = SystemClock.uptimeMillis()
                    val dt = (now - lastTick).coerceIn(0L, PixelPetEngine.MAX_STEP_DT_MS)
                    lastTick = now
                    renderState = engine.step(now, dt)
                    delay(engine.suggestedNextDelayMs())
                }
            } finally {
                liftAnimJob?.cancel()
                dropAnimJob?.cancel()
                withContext(NonCancellable) {
                    dragLiftY.snapTo(0f)
                    dragScale.snapTo(1f)
                    dropDeltaX.snapTo(0f)
                    dropDeltaY.snapTo(0f)
                }
                engine.onDragCancel(SystemClock.uptimeMillis())
                renderState = engine.snapshot()
            }
        }
    }

    DisposableEffect(engine) {
        onDispose {
            liftAnimJob?.cancel()
            dropAnimJob?.cancel()
            engine.onDragCancel(SystemClock.uptimeMillis())
        }
    }

    val effectivePillTopPx = if (pillTopFromBottomPx > 0) {
        pillTopFromBottomPx
    } else {
        // 首次布局测量完成前的稳妥兜底值（导航栏 + 12dp + 54dp 药丸高）
        (navBarBottomPx + with(density) { 66.dp.toPx() }).roundToInt()
    }

    val baseOffsetYPx = -(effectivePillTopPx - groundingOverlapPx)
    val bubbleGapPx = with(density) { 6.dp.toPx() }
    val bubbleHalfReservePx = with(density) { 130.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                containerWidthPx = size.width
                containerHeightPx = size.height
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        val loadedSheet = sheet
        val showPet = visible && loadedSheet != null
        val bubble = renderState.bubbleText
        val maxBubbleOffsetX = ((containerWidthPx / 2f) - bubbleHalfReservePx).coerceAtLeast(0f)
        val minBubbleOffsetY = if (containerHeightPx > 0) {
            -(containerHeightPx - statusBarTopPx - with(density) { 56.dp.toPx() }).coerceAtLeast(0f)
        } else {
            Float.NEGATIVE_INFINITY
        }

        // 1. 轻量状态短气泡（独立挂载于 BottomCenter，显隐绝不影响宠物坐标，并钳制在状态栏下方防出屏）
        AnimatedVisibility(
            visible = showPet && !bubble.isNullOrBlank() && !renderState.isDragging,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier.absoluteOffset {
                val rawX = renderState.totalOffsetXPx + dropDeltaX.value
                val clampedX = rawX.coerceIn(-maxBubbleOffsetX, maxBubbleOffsetX)
                val rawBubbleY = baseOffsetYPx + renderState.dragOffsetYPx + dropDeltaY.value -
                    petSizePx - bubbleGapPx
                val bubbleY = rawBubbleY.coerceAtLeast(minBubbleOffsetY)
                IntOffset(x = clampedX.roundToInt(), y = bubbleY.roundToInt())
            }
        ) {
            if (!bubble.isNullOrBlank()) {
                PixelPetStatusBubble(text = bubble)
            }
        }

        // 2. 宠物本体（仅此 48×48dp 区域响应轻点与拖拽，其余区域 100% 穿透）
        AnimatedVisibility(
            visible = showPet,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier.absoluteOffset {
                val visualX = renderState.totalOffsetXPx + dropDeltaX.value
                val visualY = baseOffsetYPx + renderState.dragOffsetYPx + dropDeltaY.value
                IntOffset(x = visualX.roundToInt(), y = visualY.roundToInt())
            }
        ) {
            if (loadedSheet == null) return@AnimatedVisibility
            Box(
                modifier = Modifier
                    .size(petDisplaySize)
                    .onGloballyPositioned { petCoords = it }
                    .semantics {
                        contentDescription = "${skin.name}，轻点查看状态或拖动互动"
                    }
                    .pointerInput(skin.id) {
                        val slop = viewConfig.touchSlop
                        while (true) {
                            var gestureDragging = false
                            try {
                                awaitPointerEventScope {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var lastRootPos: Offset? = petCoords?.takeIf { it.isAttached }?.localToRoot(down.position)
                                    var accumDx = 0f
                                    var accumDy = 0f
                                    var dragging = false
                                    var cancelled = false

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pointer = event.changes.firstOrNull { it.id == down.id }
                                        if (pointer == null) {
                                            cancelled = true
                                            break
                                        }
                                        if (!pointer.pressed) {
                                            if (pointer.isConsumed && !dragging) {
                                                cancelled = true
                                            }
                                            if (dragging) {
                                                pointer.consume()
                                            }
                                            break
                                        }

                                        val curRootPos = petCoords?.takeIf { it.isAttached }?.localToRoot(pointer.position)
                                        val delta = if (curRootPos != null && lastRootPos != null) {
                                            curRootPos - lastRootPos
                                        } else {
                                            Offset.Zero
                                        }
                                        if (curRootPos != null) {
                                            lastRootPos = curRootPos
                                        }

                                        if (!dragging) {
                                            if (pointer.isConsumed) {
                                                cancelled = true
                                                break
                                            }
                                            accumDx += delta.x
                                            accumDy += delta.y
                                            if (hypot(accumDx, accumDy) >= slop) {
                                                dragging = true
                                                gestureDragging = true
                                                pointer.consume()
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                val startXCarry = dropDeltaX.value
                                                val startYCarry = dropDeltaY.value + dragLiftY.value
                                                dropAnimJob?.cancel()
                                                liftAnimJob?.cancel()
                                                coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                    dropDeltaX.snapTo(0f)
                                                    dropDeltaY.snapTo(0f)
                                                    dragLiftY.snapTo(0f)
                                                }
                                                // 拎起时平滑浮升至指尖上方 56dp 并微放大，彻底避开拇指遮挡
                                                liftAnimJob = coroutineScope.launch {
                                                    coroutineScope {
                                                        launch {
                                                            dragLiftY.animateTo(
                                                                targetValue = -dragLiftPx,
                                                                animationSpec = spring(
                                                                    dampingRatio = 0.68f,
                                                                    stiffness = Spring.StiffnessMedium
                                                                )
                                                            )
                                                        }
                                                        launch {
                                                            dragScale.animateTo(
                                                                targetValue = PET_DRAG_LIFT_SCALE,
                                                                animationSpec = spring(
                                                                    dampingRatio = 0.72f,
                                                                    stiffness = Spring.StiffnessMedium
                                                                )
                                                            )
                                                        }
                                                    }
                                                }

                                                val now = SystemClock.uptimeMillis()
                                                engine.onDragStart(now)
                                                applyClampedDragDelta(
                                                    engine = engine,
                                                    dxPx = accumDx + startXCarry,
                                                    dyPx = accumDy + startYCarry,
                                                    containerWidthPx = currentContainerW,
                                                    containerHeightPx = currentContainerH,
                                                    pillTopFromBottomPx = currentPillTopFromBottom,
                                                    petSizePx = petSizePx,
                                                    statusBarTopPx = currentStatusTop,
                                                    navBarBottomPx = currentNavBottom,
                                                    edgeMarginPx = edgeMarginPx,
                                                    extraTopClearancePx = dragLiftPx
                                                )
                                                renderState = engine.snapshot()
                                            }
                                        } else {
                                            pointer.consume()
                                            if (delta != Offset.Zero) {
                                                applyClampedDragDelta(
                                                    engine = engine,
                                                    dxPx = delta.x,
                                                    dyPx = delta.y,
                                                    containerWidthPx = currentContainerW,
                                                    containerHeightPx = currentContainerH,
                                                    pillTopFromBottomPx = currentPillTopFromBottom,
                                                    petSizePx = petSizePx,
                                                    statusBarTopPx = currentStatusTop,
                                                    navBarBottomPx = currentNavBottom,
                                                    edgeMarginPx = edgeMarginPx,
                                                    extraTopClearancePx = dragLiftPx
                                                )
                                                renderState = engine.snapshot()
                                            }
                                        }
                                    }

                                    val endNow = SystemClock.uptimeMillis()
                                    if (dragging && cancelled) {
                                        gestureDragging = false
                                        liftAnimJob?.cancel()
                                        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            dragLiftY.snapTo(0f)
                                            dragScale.snapTo(1f)
                                        }
                                        engine.onDragCancel(endNow)
                                        renderState = engine.snapshot()
                                    } else if (dragging) {
                                        gestureDragging = false
                                        if (!engine.snapshot().isDragging) {
                                            liftAnimJob?.cancel()
                                            coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                dragLiftY.snapTo(0f)
                                                dragScale.snapTo(1f)
                                            }
                                            renderState = engine.snapshot()
                                        } else {
                                            val drop = engine.onDragEnd(endNow)
                                            val releaseLiftY = dragLiftY.value
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            liftAnimJob?.cancel()
                                            dropAnimJob?.cancel()
                                            dropAnimJob = coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                dragLiftY.snapTo(0f)
                                                dropDeltaX.snapTo(drop.releaseTotalXPx - drop.landedTrackXPx)
                                                dropDeltaY.snapTo(drop.releaseOffsetYPx + releaseLiftY)
                                                coroutineScope {
                                                    launch {
                                                        dropDeltaX.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = 0.68f,
                                                                stiffness = Spring.StiffnessMediumLow
                                                            )
                                                        )
                                                    }
                                                    launch {
                                                        dropDeltaY.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = 0.56f,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        )
                                                    }
                                                    launch {
                                                        dragScale.animateTo(
                                                            targetValue = 1f,
                                                            animationSpec = spring(
                                                                dampingRatio = 0.72f,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                            renderState = engine.snapshot()
                                        }
                                    } else if (!cancelled) {
                                        if (engine.onTap(endNow)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            renderState = engine.snapshot()
                                        }
                                    }
                                }
                            } finally {
                                // 系统手势取消（侧滑返回 / 下拉通知栏 / 三指截屏等 ACTION_CANCEL）强制复位防悬空卡死
                                if (gestureDragging || engine.snapshot().isDragging) {
                                    liftAnimJob?.cancel()
                                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        dragLiftY.snapTo(0f)
                                        dragScale.snapTo(1f)
                                    }
                                    engine.onDragCancel(SystemClock.uptimeMillis())
                                    renderState = engine.snapshot()
                                }
                            }
                        }
                    }
            ) {
                PixelSpriteFrameCanvas(
                    sheet = loadedSheet,
                    skin = skin,
                    mood = renderState.mood,
                    frameIndex = renderState.frameIndex,
                    facingRight = renderState.facingRight,
                    dimForNight = !isLight,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = dragLiftY.value
                            scaleX = dragScale.value
                            scaleY = dragScale.value
                            clip = false
                        }
                )
            }
        }
    }
}

private fun applyClampedDragDelta(
    engine: PixelPetEngine,
    dxPx: Float,
    dyPx: Float,
    containerWidthPx: Int,
    containerHeightPx: Int,
    pillTopFromBottomPx: Int,
    petSizePx: Float,
    statusBarTopPx: Float,
    navBarBottomPx: Float,
    edgeMarginPx: Float,
    extraTopClearancePx: Float = 0f
) {
    val halfW = if (containerWidthPx > 0) {
        (containerWidthPx / 2f - petSizePx / 2f - edgeMarginPx).coerceAtLeast(0f)
    } else {
        360f
    }
    val safePillTop = if (pillTopFromBottomPx > 0) pillTopFromBottomPx.toFloat() else (navBarBottomPx + 180f)
    val maxUpPx = if (containerHeightPx > 0) {
        (containerHeightPx - safePillTop - petSizePx - statusBarTopPx - edgeMarginPx - extraTopClearancePx)
            .coerceAtLeast(0f)
    } else {
        600f
    }
    val maxDownPx = (safePillTop - navBarBottomPx - edgeMarginPx).coerceAtLeast(0f)
    engine.onDragDelta(
        dxPx = dxPx,
        dyPx = dyPx,
        minTotalXPx = -halfW,
        maxTotalXPx = halfW,
        minOffsetYPx = -maxUpPx,
        maxOffsetYPx = maxDownPx
    )
}

/**
 * 纯 Canvas 像素精灵帧绘制（关闭插值 FilterQuality.None + 水平镜像复用向左动作）。
 */
@Composable
fun PixelSpriteFrameCanvas(
    sheet: ImageBitmap,
    skin: PetSkinSpec,
    mood: PetMood,
    frameIndex: Int,
    facingRight: Boolean,
    dimForNight: Boolean,
    modifier: Modifier = Modifier
) {
    val col = frameIndex.coerceIn(0, (skin.cols - 1).coerceAtLeast(0))
    val row = mood.row.coerceIn(0, (skin.rows - 1).coerceAtLeast(0))
    val srcOffset = IntOffset(col * skin.frameWidthPx, row * skin.frameHeightPx)
    val srcSize = IntSize(skin.frameWidthPx, skin.frameHeightPx)
    val filter = if (dimForNight) NIGHT_DIM_FILTER else null

    Canvas(modifier = modifier) {
        val dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
        if (facingRight) {
            drawImage(
                image = sheet,
                srcOffset = srcOffset,
                srcSize = srcSize,
                dstOffset = IntOffset.Zero,
                dstSize = dstSize,
                filterQuality = FilterQuality.None,
                colorFilter = filter
            )
        } else {
            scale(scaleX = -1f, scaleY = 1f, pivot = center) {
                drawImage(
                    image = sheet,
                    srcOffset = srcOffset,
                    srcSize = srcSize,
                    dstOffset = IntOffset.Zero,
                    dstSize = dstSize,
                    filterQuality = FilterQuality.None,
                    colorFilter = filter
                )
            }
        }
    }
}

@Composable
private fun PixelPetStatusBubble(
    text: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.widthIn(max = 252.dp),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHighest.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 4.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp
            ),
            color = cs.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/**
 * 供「设置 → 外观与主题」使用的轻量动态像素宠物预览图标。
 */
@Composable
fun PixelPetPreviewTile(
    skin: PetSkinSpec = PetSkins.SHINCHAN,
    animate: Boolean = true,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isLight = MaterialTheme.colorScheme.isLightSurface
    val sheet by produceState<ImageBitmap?>(
        initialValue = PixelPetAssets.peek(skin),
        key1 = skin.assetPath
    ) {
        value = PixelPetAssets.load(context, skin)
    }
    var frame by remember(skin.id) { mutableIntStateOf(0) }

    LaunchedEffect(lifecycleOwner, animate, sheet) {
        if (!animate || sheet == null) {
            frame = 0
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                delay(PetMood.IDLE.frameDurationMs)
                frame = (frame + 1) % PetMood.IDLE.frameCount
            }
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        val loaded = sheet
        if (loaded != null) {
            PixelSpriteFrameCanvas(
                sheet = loaded,
                skin = skin,
                mood = if (animate) PetMood.IDLE else PetMood.SLEEP,
                frameIndex = frame,
                facingRight = true,
                dimForNight = !isLight,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
