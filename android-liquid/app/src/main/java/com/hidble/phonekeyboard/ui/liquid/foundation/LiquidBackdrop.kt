package com.hidble.phonekeyboard.ui.liquid.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as nativeLayerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop as rememberDrawnBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * 液态玻璃折射采样的底层画布句柄。
 * 严格隔离两级作用域防止 RuntimeShader 渲染反馈死循环：
 * 1. `LocalAppBackdrop`：仅由根 Activity 提供，仅供独立 Window 的 `GlassModalSheet` 及根级兄弟底栏消费；
 * 2. `LocalScreenBackdrop`：由单个页面内部创建，仅挂在页面的滚动内容层，供同级悬浮返回按钮/顶栏/操作胶囊消费。
 */
typealias AirkeyBackdrop = LayerBackdrop

fun Modifier.airkeyLayerBackdrop(backdrop: AirkeyBackdrop): Modifier =
    this.nativeLayerBackdrop(backdrop)

@Composable
fun rememberAirkeyBackdrop(backgroundColor: Color): AirkeyBackdrop =
    rememberLayerBackdrop {
        drawRect(backgroundColor)
        drawContent()
    }

@Composable
fun rememberDimmedAirkeyBackdrop(
    backdrop: AirkeyBackdrop,
    scrimColor: Color = Color.Black.copy(alpha = 0.5f)
): Backdrop = rememberDrawnBackdrop(backdrop) { drawPage ->
    drawPage()
    drawRect(scrimColor)
}

/** 顶层 Activity 提供的全局 Backdrop，仅供独立 Window 底部弹框复用。 */
val LocalAppBackdrop = staticCompositionLocalOf<AirkeyBackdrop?> { null }

/** 单页面内部提供的同级局部 Backdrop，供悬浮按钮/顶栏胶囊采样本页滚动内容，绝不与 LocalAppBackdrop 混用。 */
val LocalScreenBackdrop = staticCompositionLocalOf<AirkeyBackdrop?> { null }

/** 顶层 Activity 的窗口像素高度，供玻璃弹框判断贴顶渐变为实色。 */
val LocalAppWindowHeight = compositionLocalOf { 0 }
