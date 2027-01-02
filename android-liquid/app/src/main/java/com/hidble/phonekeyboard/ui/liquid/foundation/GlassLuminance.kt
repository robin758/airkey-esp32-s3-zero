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
private const val SAMPLE_INTERVAL_MS = 2_200L
private const val INITIAL_SAMPLE_DELAY_MS = 900L
private const val SCROLL_DEFER_MS = 350L
private const val LUMINANCE_THRESHOLD = 0.02f

/**
 * 限频 + 滚动避让 GPU 亮度采样器（对齐 SimpMusic-UI 准则 3）：
 * 1. 先在 GPU 缩放到 5×5 缩略层再读像素，避免全分辨率回读卡顿；
 * 2. 绑定 STARTED 生命周期，退后台自动停采；
 * 3. 冷启动延迟 900ms 且列表滚动期间（isScrollInProgress）自动暂缓 readPixels()，消除冷启与甩滑毛刺；
 * 4. 2.2s 节流 + 0.02 死区，供底栏与悬浮迷你状态胶囊共享同一份亮度状态。
 */
@Composable
fun rememberGlassLuminance(
    source: GraphicsLayer,
    enabled: Boolean = true,
    intervalMs: Long = SAMPLE_INTERVAL_MS,
    initialDelayMs: Long = INITIAL_SAMPLE_DELAY_MS,
    isScrollInProgress: () -> Boolean = { false }
): State<Float> {
    val sampleLayer = rememberGraphicsLayer()
    val luminance = remember { Animatable(0.45f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    LaunchedEffect(source, sampleLayer, enabled, intervalMs, initialDelayMs, lifecycle, density, layoutDirection) {
        if (!enabled) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (initialDelayMs > 0L) {
                delay(initialDelayMs)
            }
            val pixels = IntArray(SAMPLE_EDGE_PX * SAMPLE_EDGE_PX)
            while (isActive) {
                if (isScrollInProgress()) {
                    delay(SCROLL_DEFER_MS)
                    continue
                }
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
                        avg.toFloat().coerceIn(0.25f, 0.85f)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        return@repeatOnLifecycle
                    }
                    if (abs(target - luminance.targetValue) >= LUMINANCE_THRESHOLD) {
                        luminance.animateTo(target, tween(450))
                    }
                }
                delay(intervalMs)
            }
        }
    }
    return luminance.asState()
}
