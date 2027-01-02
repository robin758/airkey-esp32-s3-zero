package com.hidble.phonekeyboard.ui.liquid.foundation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

val AmbientGlowHeight: Dp = 360.dp

/**
 * 顶栏毛玻璃样式（Haze 2.2.0）：
 * 保留 Android 12+（API 31 RenderEffect）默认硬件模糊，Android 11 及以下走不透明 fallbackColorEffect，
 * 绝不强开 RenderScript 以免发生原生 SIGSEGV。
 */
fun hazeBarStyle(
    tint: Color,
    tintAlpha: Float = 0.62f
): HazeBlurStyle = HazeBlurStyle {
    blurRadius(24.dp)
    backgroundColor(tint)
    colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = tintAlpha))))
    fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = 1f)))
}

@Composable
fun ultraThinHazeBarStyle(): HazeBlurStyle {
    val surface = MaterialTheme.colorScheme.surface
    return HazeMaterials.ultraThin(surface).then {
        fallbackColorEffect(HazeColorEffect.tint(surface))
    }
}

/**
 * 24 段 Smoothstep S 曲线渐变：杜绝暗色界面色带与 `Color.Transparent` 非预乘黑边。
 */
fun smoothScrimBrush(
    from: Color,
    to: Color,
    startFraction: Float = 0f,
    endFraction: Float = 1f,
    startY: Float = 0f,
    endY: Float = Float.POSITIVE_INFINITY,
    steps: Int = 24
): Brush = Brush.verticalGradient(
    colorStops = Array(steps + 1) { i ->
        val t = i / steps.toFloat()
        val pos = startFraction + (endFraction - startFraction) * t
        pos to lerp(from, to, t * t * (3f - 2f * t))
    },
    startY = startY,
    endY = endY
)

fun ambientScrimBrush(
    color: Color,
    steps: Int = 24
): Brush = smoothScrimBrush(from = color.copy(alpha = 0f), to = color, steps = steps)

private fun easedColorStops(
    colors: List<Color>,
    stepsPerSegment: Int = 24
): Array<Pair<Float, Color>> {
    val segments = colors.size - 1
    val total = segments * stepsPerSegment
    return Array(total + 1) { i ->
        val segment = minOf(i / stepsPerSegment, segments - 1)
        val t = (i - segment * stepsPerSegment) / stepsPerSegment.toFloat()
        i / total.toFloat() to lerp(
            colors[segment],
            colors[segment + 1],
            t * t * (3f - 2f * t)
        )
    }
}

fun Modifier.angledGradientBackground(
    colors: List<Color>,
    degrees: Float
): Modifier = this.then(
    if (colors.size < 2) {
        Modifier
    } else {
        Modifier.drawBehind {
            val (x, y) = size
            val gamma = atan2(y, x)
            if (gamma == 0f || gamma == (PI / 2).toFloat()) return@drawBehind
            val degreesNorm = (degrees % 360f).let { if (it < 0f) it + 360f else it }
            val alpha = (degreesNorm * PI / 180.0).toFloat()
            val gradientLength = when (alpha) {
                in 0f..gamma, in (2 * PI - gamma).toFloat()..(2 * PI).toFloat() -> x / cos(alpha)
                in gamma..(PI - gamma).toFloat() -> y / sin(alpha)
                in (PI - gamma).toFloat()..(PI + gamma).toFloat() -> x / -cos(alpha)
                in (PI + gamma).toFloat()..(2 * PI - gamma).toFloat() -> y / -sin(alpha)
                else -> hypot(x, y)
            }
            val cx = cos(alpha) * gradientLength / 2f
            val cy = sin(alpha) * gradientLength / 2f
            drawRect(
                brush = Brush.linearGradient(
                    colorStops = easedColorStops(colors),
                    start = Offset(center.x - cx, center.y - cy),
                    end = Offset(center.x + cx, center.y + cy)
                ),
                size = size
            )
        }
    }
)

fun Color.rgbFactor(factor: Float): Color = Color(
    red = min(red * factor, 1f),
    green = min(green * factor, 1f),
    blue = min(blue * factor, 1f),
    alpha = alpha
)

/**
 * 顶部 360dp 斜向氛围光晕 + 底部 180dp Smoothstep 柔化遮罩：
 * - 浅色模式保持纯净通透的 #EFEFF4 雾面浅灰底，彻底取消发灰发紫的顶部偏色晕染，让纯白卡片与乳白玻璃层次更锐利；
 * - 深色 / 暮色 / OLED 模式保留柔和 25° 低噪主题呼吸光晕（500ms 过渡）。
 */
@Composable
fun AmbientThemeGlow(
    modifier: Modifier = Modifier,
    tint: Color? = MaterialTheme.colorScheme.primary
) {
    val pageBackground = MaterialTheme.colorScheme.background
    val isLight = pageBackground.luminance() > 0.5f
    if (isLight) {
        Box(
            modifier
                .fillMaxWidth()
                .height(1.dp)
        )
        return
    }
    val glow by animateColorAsState(
        targetValue = if (tint == null) pageBackground else tint.rgbFactor(0.38f),
        animationSpec = tween(500),
        label = "airkey_ambient_glow"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(AmbientGlowHeight)
            .angledGradientBackground(listOf(glow, pageBackground), 25f)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .align(Alignment.BottomCenter)
                .background(ambientScrimBrush(pageBackground))
        )
    }
}
