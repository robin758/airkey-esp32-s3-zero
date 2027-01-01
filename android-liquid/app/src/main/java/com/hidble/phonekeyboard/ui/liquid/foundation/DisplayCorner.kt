package com.hidble.phonekeyboard.ui.liquid.foundation

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * 读取真机物理屏幕圆角半径（Android 12+），让悬浮玻璃弹框圆角与机身 R 角保持同心视觉对齐。
 */
@Composable
fun rememberDisplayCornerRadius(): Dp? {
    val context = LocalContext.current
    val density = LocalDensity.current
    return remember(context, density) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@remember null
        val px = runCatching {
            context.display.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius
        }.getOrNull()
        if (px == null || px <= 0) null else with(density) { px.toDp() }
    }
}
