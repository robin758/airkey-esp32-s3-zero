package com.hidble.phonekeyboard.ui.liquid.foundation

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * 全局渲染与性能降级策略（对齐 SimpMusic-UI / GlassExpressive 准则 5）：
 * - Normal：启用单次离屏捕获、实时液态玻璃折射、波浪进度与弹性动效；
 * - Performance：彻底卸载全屏离屏 FBO（0 FBO）、拉平波浪并关闭高频形变，
 *   将 GPU 开销压回纯 Material 3 Expressive 基准（低内存机型或 Android 11 以下自动默认开启）。
 */
enum class LiquidRenderingPolicy(
    val liveGlass: Boolean,
    val animatedBackdrop: Boolean,
    val expressiveMotion: Boolean
) {
    Normal(liveGlass = true, animatedBackdrop = true, expressiveMotion = true),
    Performance(liveGlass = false, animatedBackdrop = false, expressiveMotion = false);

    companion object {
        private const val ANDROID_12_API = 31

        fun defaultFor(
            isLowRamDevice: Boolean,
            sdkInt: Int
        ): LiquidRenderingPolicy =
            if (isLowRamDevice || sdkInt < ANDROID_12_API) {
                Performance
            } else {
                Normal
            }
    }
}

/** Android 12+ (API 31) 安全支持硬件 RenderEffect 模糊，绝不在 API 30- 强开 RenderScript。 */
fun isRenderEffectBlurSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Android 13+ (API 33) 原生支持 AGSL RuntimeShader 光学液态玻璃折射。 */
fun isOpticalGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** 根据本机内存等级与系统版本推算默认渲染策略。 */
fun resolveDefaultRenderingPolicy(context: Context): LiquidRenderingPolicy {
    val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    return LiquidRenderingPolicy.defaultFor(
        isLowRamDevice = am?.isLowRamDevice == true,
        sdkInt = Build.VERSION.SDK_INT
    )
}

@Composable
fun rememberDefaultRenderingPolicy(): LiquidRenderingPolicy {
    val context = LocalContext.current
    return remember(context) { resolveDefaultRenderingPolicy(context) }
}

val LocalRenderingPolicy = staticCompositionLocalOf { LiquidRenderingPolicy.Normal }

/** 边缘棱镜色散开关（仅拖拽液态透镜时生效，静止零开销）。 */
val LocalGlassChromaticAberration = staticCompositionLocalOf { true }

/**
 * 共享滚动活跃信号：各滚动列表将 `isScrollInProgress` 同步到此处，
 * 供 `rememberGlassLuminance` 在高速甩滑期间暂停 GPU→CPU `readPixels()` 回读。
 */
val LocalScrollInProgress = staticCompositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

@Composable
fun BindScrollInProgress(isScrolling: Boolean) {
    val scrollBusy = LocalScrollInProgress.current
    LaunchedEffect(scrollBusy, isScrolling) {
        scrollBusy.value = isScrolling
    }
    DisposableEffect(scrollBusy) {
        onDispose { scrollBusy.value = false }
    }
}
