package com.hidble.phonekeyboard.ui.liquid.foundation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.sign

/**
 * 全局液态玻璃通透度调节器（0f = 通透 Clear，0.5f = 平衡默认，1f = 浓雾 Tinted）。
 * 在绘制阶段直接读取，拖动外观设置滑块时实时重绘全应用玻璃，零重组抖动。
 */
object LiquidGlassLook {
    const val DEFAULT = 0.5f

    var tint by mutableFloatStateOf(DEFAULT)

    internal val clearing: Float get() = ((DEFAULT - tint) / DEFAULT).coerceIn(0f, 1f)
    internal val frosting: Float get() = ((tint - DEFAULT) / (1f - DEFAULT)).coerceIn(0f, 1f)

    /** 模糊倍率：Clear 端 ×0.25，默认 ×1，Tinted 端 ×4 */
    val blurFactor: Float get() = lerp(1f, 0.25f, clearing) * lerp(1f, 4f, frosting)
}

private const val TINTED_LIGHT_ALPHA = 0.85f
private const val TINTED_DARK_ALPHA = 0.30f
private val TintedDarkVeil = Color(0xFF666666)

internal fun DrawScope.drawGlassVeil(
    isDark: Boolean,
    base: Float,
    color: Color = if (isDark) Color.Black else Color.White
) {
    val clear = base * lerp(1f, 0.3f, LiquidGlassLook.clearing)
    val frost = LiquidGlassLook.frosting
    if (!isDark && color == Color.White) {
        drawRect(color.copy(alpha = lerp(clear, maxOf(base, TINTED_LIGHT_ALPHA), frost)))
        return
    }
    drawRect(color.copy(alpha = clear * (1f - frost)))
    if (frost > 0f) {
        drawRect(
            if (isDark) TintedDarkVeil.copy(alpha = TINTED_DARK_ALPHA * frost)
            else Color.White.copy(alpha = TINTED_LIGHT_ALPHA * frost)
        )
    }
}

/**
 * 纯观察型液态触控反馈状态：绝不消费触摸事件，让内部按钮点击完全正常，
 * 同时驱动按压微缩放、折射加深与跟随手指的径向高光。
 */
class GlassInteraction(
    private val animationScope: CoroutineScope
) {
    private val pressSpec = spring(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)
    private val pressAnimation = Animatable(0f, 0.001f)

    val pressProgress: Float get() = pressAnimation.value

    var touchPosition by mutableStateOf(Offset.Zero)
        private set

    suspend fun detectPress(pointer: PointerInputScope) = with(pointer) {
        inspectDragGestures(
            onDragStart = { down ->
                touchPosition = down.position
                animationScope.launch { pressAnimation.animateTo(1f, pressSpec) }
            },
            onDragEnd = { animationScope.launch { pressAnimation.animateTo(0f, pressSpec) } },
            onDragCancel = { animationScope.launch { pressAnimation.animateTo(0f, pressSpec) } }
        ) { change, _ ->
            touchPosition = change.position
        }
    }
}

@Composable
fun rememberGlassInteraction(): GlassInteraction {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlassInteraction(scope) }
}

@Composable
fun Modifier.liquidGlass(
    backdrop: AirkeyBackdrop? = LocalScreenBackdrop.current,
    shape: Shape = CircleShape,
    interactive: Boolean = true,
    pressedScale: Float = 1.06f,
    highlight: Highlight = Highlight.Default,
    luminance: State<Float>? = null,
    recordLayer: GraphicsLayer? = null,
    blurScale: Float = 1f,
    minScrim: Float = 0.14f,
    maxScrim: Float = 0.48f,
    chromaticAberration: Boolean = false
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    if (!LocalLiquidGlassEnabled.current || !isOpticalGlassSupported() || backdrop == null) {
        val fallbackBg = if (isDark) {
            cs.surfaceContainerHigh.copy(alpha = 0.92f)
        } else {
            cs.surfaceContainerLowest
        }
        val fallbackStroke = cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.42f)
        return this
            .clip(shape)
            .background(fallbackBg)
            .border(BorderStroke(0.75.dp, fallbackStroke), shape)
    }
    val interaction = if (interactive) rememberGlassInteraction() else null
    val resolvedMinScrim = if (isDark) minScrim else maxOf(minScrim, 0.56f)
    val resolvedMaxScrim = if (isDark) maxScrim else maxOf(maxScrim, 0.76f)
    val lightRim = remember(isDark) {
        if (isDark) null else Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.90f), Color(0xFFC8CCD8).copy(alpha = 0.38f))
        )
    }
    return this
        .drawInteractiveGlass(
            isDark = isDark,
            backdrop = backdrop,
            layer = recordLayer,
            luminance = { luminance?.value ?: 0.5f },
            shape = shape,
            interaction = interaction,
            pressedScale = pressedScale,
            highlight = highlight,
            blurScale = blurScale,
            minScrim = resolvedMinScrim,
            maxScrim = resolvedMaxScrim,
            chromaticAberration = chromaticAberration
        )
        .let { mod ->
            if (lightRim != null) mod.border(BorderStroke(0.75.dp, lightRim), shape) else mod
        }
}

@Composable
fun Modifier.liquidGlass(
    backdrop: AirkeyBackdrop,
    layer: GraphicsLayer,
    luminance: State<Float>,
    shape: Shape = CircleShape,
    interactive: Boolean = true,
    pressedScale: Float = 1.04f,
    blurScale: Float = 1f,
    minScrim: Float = 0.12f,
    maxScrim: Float = 0.5f
): Modifier = liquidGlass(
    backdrop = backdrop,
    shape = shape,
    interactive = interactive,
    pressedScale = pressedScale,
    luminance = luminance,
    recordLayer = layer,
    blurScale = blurScale,
    minScrim = minScrim,
    maxScrim = maxScrim
)

fun Modifier.drawInteractiveGlass(
    isDark: Boolean,
    backdrop: Backdrop,
    layer: GraphicsLayer?,
    luminance: () -> Float,
    shape: Shape,
    interaction: GlassInteraction?,
    pressedScale: Float = 1.08f,
    highlight: Highlight = Highlight.Default,
    blurScale: Float = 1f,
    minScrim: Float = 0.12f,
    maxScrim: Float = 0.5f,
    lensHeight: Dp? = null,
    lensAmount: Dp? = null,
    innerShadow: InnerShadow? = null,
    chromaticAberration: Boolean = false
): Modifier = this
    .drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        innerShadow = innerShadow?.let { edge -> { edge } },
        highlight = { highlight },
        effects = {
            val l = (luminance() * 2f - 1f).let { sign(it) * it * it }
            val press = interaction?.pressProgress ?: 0f
            vibrancy()
            colorControls(
                brightness = 0.04f,
                contrast = 1f,
                saturation = 1.45f
            )
            blur(
                (
                    if (l > 0f) {
                        lerp(8f.dp.toPx(), 16f.dp.toPx(), l)
                    } else {
                        lerp(8f.dp.toPx(), 3f.dp.toPx(), -l)
                    }
                ) * blurScale * LiquidGlassLook.blurFactor + 2f.dp.toPx() * press
            )
            // 安全上限防中轴黑缝：refractionHeight 严禁超过 minDimension * 0.42
            val safeHeight = (lensHeight?.toPx() ?: (size.minDimension / 4f + 2f.dp.toPx() * press))
                .coerceAtMost(size.minDimension * 0.42f)
            val safeAmount = lensAmount?.toPx() ?: (size.minDimension / 2.1f)
            lens(safeHeight, safeAmount, false, chromaticAberration)
        },
        onDrawBackdrop = { drawBackdrop ->
            drawBackdrop()
            layer?.record { drawBackdrop() }
        },
        onDrawSurface = {
            drawGlassVeil(
                isDark = isDark,
                base = lerp(minScrim, maxScrim, ((luminance() - 0.3f) / 0.5f).coerceIn(0f, 1f))
            )
            val press = interaction?.pressProgress ?: 0f
            if (press > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f * press),
                            Color.Transparent
                        ),
                        center = interaction?.touchPosition ?: Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 1.2f
                    ),
                    blendMode = BlendMode.Plus
                )
            }
        },
        layerBlock = if (interaction != null) {
            {
                val scale = lerp(1f, pressedScale, interaction.pressProgress)
                scaleX = scale
                scaleY = scale
            }
        } else {
            null
        }
    )
    .then(
        if (interaction != null) {
            Modifier.pointerInput(interaction) { interaction.detectPress(this) }
        } else {
            Modifier
        }
    )

@Composable
fun LiquidGlassContainer(
    modifier: Modifier = Modifier,
    backdrop: AirkeyBackdrop? = LocalScreenBackdrop.current,
    shape: Shape = CircleShape,
    interactive: Boolean = true,
    pressedScale: Float = 1.05f,
    highlight: Highlight = Highlight.Default,
    luminance: State<Float>? = null,
    recordLayer: GraphicsLayer? = null,
    blurScale: Float = 1f,
    chromaticAberration: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.liquidGlass(
            backdrop = backdrop,
            shape = shape,
            interactive = interactive,
            pressedScale = pressedScale,
            highlight = highlight,
            luminance = luminance,
            recordLayer = recordLayer,
            blurScale = blurScale,
            chromaticAberration = chromaticAberration
        ),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.size(44.dp),
    backdrop: AirkeyBackdrop? = LocalScreenBackdrop.current,
    shape: Shape = CircleShape,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
    highlight: Highlight = Highlight.Plain
) {
    val haptic = LocalHapticFeedback.current
    LiquidGlassContainer(
        backdrop = backdrop,
        modifier = modifier
            .clip(shape)
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = shape,
        interactive = enabled,
        pressedScale = 1.10f,
        highlight = highlight
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(iconSize)
        )
    }
}

internal suspend fun PointerInputScope.inspectDragGestures(
    onDragStart: (down: PointerInputChange) -> Unit = {},
    onDragEnd: (change: PointerInputChange) -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val down = awaitFirstDown(requireUnconsumed = false)
        onDragStart(down)
        onDrag(down, Offset.Zero)
        val upEvent = dragObserve(
            pointerId = down.id,
            onDrag = { onDrag(it, it.positionChange()) }
        )
        if (upEvent == null) {
            onDragCancel()
        } else {
            onDragEnd(upEvent)
        }
    }
}

private suspend inline fun AwaitPointerEventScope.dragObserve(
    pointerId: PointerId,
    onDrag: (PointerInputChange) -> Unit
): PointerInputChange? {
    val isPointerUp = currentEvent.changes.fastFirstOrNull { it.id == pointerId }?.pressed != true
    if (isPointerUp) return null
    var pointer = pointerId
    while (true) {
        val change = awaitDragOrUpObserve(pointer) ?: return null
        if (change.isConsumed) return null
        if (change.changedToUpIgnoreConsumed()) return change
        onDrag(change)
        pointer = change.id
    }
}

private suspend inline fun AwaitPointerEventScope.awaitDragOrUpObserve(
    pointerId: PointerId
): PointerInputChange? {
    var pointer = pointerId
    while (true) {
        val event = awaitPointerEvent()
        val dragEvent = event.changes.fastFirstOrNull { it.id == pointer } ?: return null
        if (dragEvent.changedToUpIgnoreConsumed()) {
            val otherDown = event.changes.fastFirstOrNull { it.pressed }
            if (otherDown == null) {
                return dragEvent
            } else {
                pointer = otherDown.id
            }
        } else {
            if (dragEvent.previousPosition != dragEvent.position) {
                return dragEvent
            }
        }
    }
}
