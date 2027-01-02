package com.hidble.phonekeyboard.ui.liquid.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import com.hidble.phonekeyboard.ui.expressive.ExpressiveAccents
import com.hidble.phonekeyboard.ui.expressive.LiteTabs
import com.hidble.phonekeyboard.ui.liquid.foundation.AirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassLook
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalAppBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalGlassChromaticAberration
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScrollInProgress
import com.hidble.phonekeyboard.ui.liquid.foundation.drawGlassVeil
import com.hidble.phonekeyboard.ui.liquid.foundation.drawInteractiveGlass
import com.hidble.phonekeyboard.ui.liquid.foundation.inspectDragGestures
import com.hidble.phonekeyboard.ui.liquid.foundation.isOpticalGlassSupported
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberGlassInteraction
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberGlassLuminance
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private val CapsuleShape = RoundedCornerShape(percent = 50)
private val MaxTabWidth = 92.dp
private val BarHeight = 64.dp
private val BlobHeight = 56.dp
private val BarInset = 5.dp
private val BarHorizontalMargin = 16.dp
private val BarBottomPadding = 12.dp

private data class DockTabSpec(
    val tabId: Int,
    val label: String,
    val icon: ImageVector
)

/**
 * 对齐 SimpMusic-UI 准则 2 & 3 的常驻悬浮三层液态滑动胶囊底栏：
 * 1. 底层：5×5 GPU 滚动避让亮度自适应光学折射玻璃胶囊（稳态单次光学 Pass）；
 * 2. 中层（静止态合并着色器 Rest-State Shader Merge）：
 *    - 静止或轻点切换 Tab 时使用零 Shader 轻量化高光胶囊 + 0.75dp 渐变描边，稳态 GPU 成本减半且消除首次点击色散冷编译卡顿；
 *    - 手指横向拖拽时动态切入完整 `drawBackdrop` 折射透镜、色散、内阴影与速度挤压形变；
 * 3. 顶层：清晰图标 + 短标签 + 收件箱未读红点；
 * 支持与上方悬浮迷你状态胶囊共享同一份亮度采样器（[sharedLuminance] / [sharedRecordLayer]）。
 */
@Composable
fun LiquidGlassCapsuleDock(
    selectedTab: Int,
    minimalMode: Boolean,
    hasUnreadInbox: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: AirkeyBackdrop? = LocalAppBackdrop.current,
    sharedLuminance: State<Float>? = null,
    sharedRecordLayer: GraphicsLayer? = null,
    applyNavigationBarsPadding: Boolean = true,
    onPillMetricsChanged: (pillWidthPx: Int, pillTopFromBottomPx: Int) -> Unit = { _, _ -> }
) {
    val tabs = remember(minimalMode) {
        if (minimalMode) {
            listOf(
                DockTabSpec(LiteTabs.INPUT, "输入", AirkeyIcons.Keyboard),
                DockTabSpec(LiteTabs.INBOX, "收件箱", AirkeyIcons.Inbox),
                DockTabSpec(LiteTabs.SETTINGS, "设置", AirkeyIcons.Settings)
            )
        } else {
            listOf(
                DockTabSpec(LiteTabs.INPUT, "输入", AirkeyIcons.Keyboard),
                DockTabSpec(LiteTabs.PATIENTS, "患者", AirkeyIcons.FolderShared),
                DockTabSpec(LiteTabs.INBOX, "收件箱", AirkeyIcons.Inbox),
                DockTabSpec(LiteTabs.SETTINGS, "设置", AirkeyIcons.Settings)
            )
        }
    }
    val selectedPosition = remember(tabs, selectedTab) {
        tabs.indexOfFirst { it.tabId == selectedTab }.coerceAtLeast(0)
    }

    val density = LocalDensity.current
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density)
    val dockBottomPadPx = with(density) { BarBottomPadding.roundToPx() }
    var measuredPillWidthPx by remember { mutableIntStateOf(0) }
    var measuredPillHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(measuredPillWidthPx, measuredPillHeightPx, navBarBottomPx, dockBottomPadPx) {
        if (measuredPillWidthPx > 0 && measuredPillHeightPx > 0) {
            onPillMetricsChanged(
                measuredPillWidthPx,
                navBarBottomPx + dockBottomPadPx + measuredPillHeightPx
            )
        }
    }

    val glassActive = LocalLiquidGlassEnabled.current && isOpticalGlassSupported() && backdrop != null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(
                start = BarHorizontalMargin,
                end = BarHorizontalMargin,
                top = 4.dp,
                bottom = BarBottomPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        val tabsCount = tabs.size
        val tabWidth = ((maxWidth - BarInset * 2) / tabsCount).coerceAtMost(MaxTabWidth)
        val fullWidth = tabWidth * tabsCount + BarInset * 2

        if (glassActive && backdrop != null) {
            LiquidSlidingGlassBar(
                tabs = tabs,
                selectedPosition = selectedPosition,
                hasUnreadInbox = hasUnreadInbox,
                tabWidth = tabWidth,
                fullWidth = fullWidth,
                backdrop = backdrop,
                sharedLuminance = sharedLuminance,
                sharedRecordLayer = sharedRecordLayer,
                onSelectTab = onSelectTab,
                onMeasured = { w, h ->
                    measuredPillWidthPx = w
                    measuredPillHeightPx = h
                }
            )
        } else {
            FlatSlidingCapsuleBar(
                tabs = tabs,
                selectedPosition = selectedPosition,
                hasUnreadInbox = hasUnreadInbox,
                tabWidth = tabWidth,
                fullWidth = fullWidth,
                onSelectTab = onSelectTab,
                onMeasured = { w, h ->
                    measuredPillWidthPx = w
                    measuredPillHeightPx = h
                }
            )
        }
    }
}

@Composable
private fun LiquidSlidingGlassBar(
    tabs: List<DockTabSpec>,
    selectedPosition: Int,
    hasUnreadInbox: Boolean,
    tabWidth: Dp,
    fullWidth: Dp,
    backdrop: AirkeyBackdrop,
    sharedLuminance: State<Float>?,
    sharedRecordLayer: GraphicsLayer?,
    onSelectTab: (Int) -> Unit,
    onMeasured: (Int, Int) -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val chromaticEnabled = LocalGlassChromaticAberration.current
    val scrollBusy = LocalScrollInProgress.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val tabsCount = tabs.size
    val tabWidthPx = with(density) { tabWidth.toPx() }
    val currentTabWidthPx by rememberUpdatedState(tabWidthPx)
    val latestTabs by rememberUpdatedState(tabs)
    val latestOnSelect by rememberUpdatedState(onSelectTab)
    val animationScope = rememberCoroutineScope()

    val ownSampleLayer = rememberGraphicsLayer()
    val recordTarget = sharedRecordLayer ?: ownSampleLayer
    val luminance = sharedLuminance ?: rememberGlassLuminance(
        source = ownSampleLayer,
        enabled = true,
        isScrollInProgress = { scrollBusy.value }
    )
    val barInteraction = rememberGlassInteraction()

    var currentIndex by remember(tabsCount) {
        mutableIntStateOf(selectedPosition.coerceIn(0, (tabsCount - 1).coerceAtLeast(0)))
    }
    var isDraggingHorizontally by remember(tabsCount) { mutableStateOf(false) }
    val draggedFlag = remember(tabsCount) { booleanArrayOf(false) }

    val dampedDrag = remember(animationScope, tabsCount) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedPosition.coerceIn(0, (tabsCount - 1).coerceAtLeast(0)).toFloat(),
            valueRange = 0f..(tabsCount - 1).coerceAtLeast(0).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 68f / 56f,
            onDragStarted = {
                draggedFlag[0] = false
                isDraggingHorizontally = false
            },
            onDragStopped = {
                val wasDragged = draggedFlag[0]
                isDraggingHorizontally = false
                if (wasDragged) {
                    val target = targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                    if (target != currentIndex) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentIndex = target
                    animateToValue(target.toFloat(), bulge = false)
                }
            },
            onDrag = { _, dragAmount ->
                if (abs(dragAmount.x) > 0.5f) {
                    draggedFlag[0] = true
                    if (!isDraggingHorizontally) {
                        isDraggingHorizontally = true
                        press()
                    }
                }
                if (draggedFlag[0]) {
                    updateValue(
                        (targetValue + dragAmount.x / currentTabWidthPx * if (isLtr) 1f else -1f)
                            .coerceIn(0f, (tabsCount - 1).coerceAtLeast(0).toFloat())
                    )
                }
            }
        )
    }

    LaunchedEffect(selectedPosition) {
        if (selectedPosition in 0 until tabsCount && currentIndex != selectedPosition) {
            currentIndex = selectedPosition
        }
    }

    LaunchedEffect(dampedDrag) {
        snapshotFlow { currentIndex }
            .drop(1)
            .collectLatest { index ->
                dampedDrag.animateToValue(index.toFloat(), bulge = false)
                if (draggedFlag[0]) {
                    latestTabs.getOrNull(index)?.let { latestOnSelect(it.tabId) }
                }
            }
    }

    Box(
        modifier = Modifier
            .height(BarHeight)
            .width(fullWidth)
            .onSizeChanged { onMeasured(it.width, it.height) }
            .pointerInput(barInteraction) { barInteraction.detectPress(this) },
        contentAlignment = Alignment.CenterStart
    ) {
        // 1) 底层亮度自适应光学折射玻璃胶囊（浅色纯白浮起玻璃，成为柔白大底+轻雾卡上唯一纯白发光层）
        val dockRimBrush = remember(isDark) {
            Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))
                } else {
                    listOf(Color.White.copy(alpha = 0.96f), Color(0xFFCED5E1).copy(alpha = 0.58f))
                }
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .shadow(
                    elevation = if (isDark) 8.dp else 14.dp,
                    shape = CapsuleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.06f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.12f)
                )
                .drawInteractiveGlass(
                    isDark = isDark,
                    backdrop = backdrop,
                    layer = recordTarget,
                    luminance = { luminance.value },
                    shape = CapsuleShape,
                    interaction = barInteraction,
                    pressedScale = 1.03f,
                    minScrim = if (isDark) 0.28f else 0.72f,
                    maxScrim = if (isDark) 0.56f else 0.86f
                )
                .border(BorderStroke(0.75.dp, dockRimBrush), CapsuleShape)
        )

        // 2) 中层选中滑块（Rest-State Shader Merge：静止/点击零额外 Shader；横向拖拽切入完整光学透镜折射）
        val blobTransformModifier = Modifier
            .graphicsLayer {
                translationX =
                    (if (isLtr) dampedDrag.value else (tabsCount - 1) - dampedDrag.value) * tabWidthPx +
                    BarInset.toPx()
                scaleX = dampedDrag.scaleX
                scaleY = dampedDrag.scaleY
                val vel = dampedDrag.velocity / 10f
                scaleX /= 1f - (vel * 0.75f).fastCoerceIn(-0.18f, 0.18f)
                scaleY *= 1f - (vel * 0.25f).fastCoerceIn(-0.18f, 0.18f)
            }
            .width(tabWidth)
            .height(BlobHeight)

        if (isDraggingHorizontally) {
            Box(
                modifier = blobTransformModifier.drawBackdrop(
                    backdrop = backdrop,
                    shape = { CapsuleShape },
                    effects = {
                        val l = (luminance.value * 2f - 1f).let { sign(it) * it * it }
                        vibrancy()
                        colorControls(
                            brightness = 0.05f,
                            contrast = 1f,
                            saturation = 1.5f
                        )
                        blur(
                            (
                                (
                                    if (l > 0f) lerp(10f.dp.toPx(), 18f.dp.toPx(), l)
                                    else 10f.dp.toPx()
                                ) + 14f.dp.toPx()
                            ) * LiquidGlassLook.blurFactor
                        )
                        lens(
                            9f.dp.toPx(),
                            14f.dp.toPx(),
                            false,
                            chromaticEnabled
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.65f) },
                    shadow = { Shadow(radius = 4.dp, alpha = 0.32f) },
                    innerShadow = { InnerShadow(radius = 6.dp, alpha = 0.5f) },
                    onDrawSurface = {
                        val lumNorm = ((luminance.value - 0.25f) / 0.6f).coerceIn(0f, 1f)
                        val darken = if (isDark) lerp(0.20f, 0.44f, lumNorm) else lerp(0.08f, 0.16f, lumNorm)
                        drawGlassVeil(
                            isDark = isDark,
                            base = darken,
                            color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black
                        )
                    }
                )
            )
        } else {
            val cs = MaterialTheme.colorScheme
            val restFill = if (isDark) {
                Color.White.copy(alpha = 0.14f)
            } else {
                cs.primary.copy(alpha = 0.11f)
            }
            val rimBrush = remember(isDark, cs.primary) {
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.85f), cs.primary.copy(alpha = 0.18f))
                    }
                )
            }
            Box(
                modifier = blobTransformModifier
                    .clip(CapsuleShape)
                    .background(restFill)
                    .border(BorderStroke(0.75.dp, rimBrush), CapsuleShape)
            )
        }

        // 3) 顶层清晰图标 + 标签（承接水平拖动手势与即时点击）
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = BarInset)
                .then(dampedDrag.modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { pos, tab ->
                val isSelected = currentIndex == pos
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    label = "liquid_tab_fg_${tab.tabId}"
                )
                Column(
                    modifier = Modifier
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(CapsuleShape)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            draggedFlag[0] = false
                            currentIndex = pos
                            onSelectTab(tab.tabId)
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = fgColor,
                            modifier = Modifier.size(21.dp)
                        )
                        if (tab.tabId == LiteTabs.INBOX && hasUnreadInbox && !isSelected) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ExpressiveAccents.Danger)
                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            )
                        }
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = fgColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** 关闭液态玻璃 / 性能模式 / Android 12 及以下时的同几何平实胶囊降级实现 */
@Composable
private fun FlatSlidingCapsuleBar(
    tabs: List<DockTabSpec>,
    selectedPosition: Int,
    hasUnreadInbox: Boolean,
    tabWidth: Dp,
    fullWidth: Dp,
    onSelectTab: (Int) -> Unit,
    onMeasured: (Int, Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val indicatorOffset by animateDpAsState(
        targetValue = BarInset + tabWidth * selectedPosition,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "flat_dock_slide"
    )

    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = Modifier
            .height(BarHeight)
            .width(fullWidth)
            .onSizeChanged { onMeasured(it.width, it.height) }
            .shadow(
                elevation = if (isDark) 8.dp else 10.dp,
                shape = CapsuleShape,
                ambientColor = cs.primary.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.26f else 0.14f)
            ),
        shape = CapsuleShape,
        color = if (isDark) cs.surfaceContainerHigh else cs.surfaceBright,
        border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.65f))
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                    .width(tabWidth)
                    .height(BlobHeight)
                    .clip(CapsuleShape)
                    .background(cs.primaryContainer)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = BarInset),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { pos, tab ->
                    val isSelected = selectedPosition == pos
                    val fg = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .width(tabWidth)
                            .fillMaxHeight()
                            .clip(CapsuleShape)
                            .clickable(role = Role.Tab) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab.tabId)
                            },
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = fg,
                                modifier = Modifier.size(21.dp)
                            )
                            if (tab.tabId == LiteTabs.INBOX && hasUnreadInbox && !isSelected) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(ExpressiveAccents.Danger)
                                        .border(1.5.dp, cs.surfaceContainerHigh, CircleShape)
                                )
                            }
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScale: Float,
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    val onDragStopped: DampedDragAnimation.() -> Unit,
    val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit
) {
    private val valueAnimationSpec = spring(0.76f, 480f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.55f, 320f, visibilityThreshold * 10f)
    private val scaleXAnimationSpec = spring(0.6f, 280f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 280f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        inspectDragGestures(
            onDragStart = { down ->
                onDragStarted(down.position)
            },
            onDragEnd = {
                onDragStopped()
                release()
            },
            onDragCancel = {
                onDragStopped()
                release()
            }
        ) { _, dragAmount ->
            onDrag(size, dragAmount)
        }
    }

    fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        animationScope.launch {
            withFrameNanos {}
            if (value != targetValue) {
                val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
                val threshold = span * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
            if (velocity != 0f) {
                launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
            }
        }
    }

    fun updateValue(value: Float) {
        val target = value.coerceIn(valueRange.start, valueRange.endInclusive)
        animationScope.launch {
            valueAnimation.animateTo(target, valueAnimationSpec) { updateVelocity() }
        }
    }

    fun animateToValue(value: Float, bulge: Boolean = false) {
        animationScope.launch {
            mutatorMutex.mutate {
                if (bulge) press()
                val target = value.coerceIn(valueRange.start, valueRange.endInclusive)
                launch { valueAnimation.animateTo(target, valueAnimationSpec) }
                if (velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                if (bulge) release()
            }
        }
    }

    private fun updateVelocity() {
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
        velocityTracker.addPosition(SystemClock.uptimeMillis(), Offset(value, 0f))
        val targetVelocity = velocityTracker.calculateVelocity().x / span
        animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}
