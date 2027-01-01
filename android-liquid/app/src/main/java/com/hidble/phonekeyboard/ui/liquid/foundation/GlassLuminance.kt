package com.hidble.phonekeyboard.ui.liquid.foundation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs

private const val SAMPLE_EDGE_PX = 5
private const val SAMPLE_INTERVAL_MS = 2_500L
private const val LUMINANCE_THRESHOLD = 0.02f

/**
 * 限频 GPU 亮度采样器（5×5 缩略图、2.5 秒周期、绑定 STARTED 生命周期）：
 * 在亮色页面上自动压深玻璃暗化层，避免液态玻璃发白发灰（“đục trắng”），且几乎零性能开销。
 */
@Composable
fun rememberGlassLuminance(
    source: GraphicsLayer,
    enabled: Boolean = true
): State<Float> {
    val sampleLayer = rememberGraphicsLayer()
    val luminance = remember { Animatable(0.45f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    LaunchedEffect(source, sampleLayer, enabled, lifecycle, density, layoutDirection) {
        if (!enabled) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val pixels = IntArray(SAMPLE_EDGE_PX * SAMPLE_EDGE_PX)
            while (isActive) {
                val srcSize = source.size
                if (srcSize.width > 0 && srcSize.height > 0) {
                    val target = try {
                        sampleLayer.record(
                            density,
                            layoutDirection,
                            IntSize(SAMPLE_EDGE_PX, SAMPLE_EDGE_PX)
                        ) {
                            scale(
                                scaleX = SAMPLE_EDGE_PX.toFloat() / srcSize.width,
                                scaleY = SAMPLE_EDGE_PX.toFloat() / srcSize.height,
                                pivot = Offset.Zero
                            ) {
                                drawLayer(source)
                            }
                        }
                        sampleLayer.toImageBitmap().readPixels(pixels)
                        val avg = pixels.sumOf { color ->
                            val r = (color shr 16 and 0xFF) / 255.0
                            val g = (color shr 8 and 0xFF) / 255.0
                            val b = (color and 0xFF) / 255.0
                            0.2126 * r + 0.7152 * g + 0.0722 * b
                        } / pixels.size
                        avg.toFloat().coerceIn(0.3f, 0.8f)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        return@repeatOnLifecycle
                    }
                    if (abs(target - luminance.targetValue) >= LUMINANCE_THRESHOLD) {
                        luminance.animateTo(target, tween(500))
                    }
                }
                delay(SAMPLE_INTERVAL_MS)
            }
        }
    }
    return luminance.asState()
}
