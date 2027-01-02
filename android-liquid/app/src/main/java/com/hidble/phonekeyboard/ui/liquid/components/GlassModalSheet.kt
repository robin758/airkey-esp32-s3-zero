package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.hidble.phonekeyboard.ui.expressive.rememberSheetSmoothNestedScroll
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalAppBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.drawInteractiveGlass
import com.hidble.phonekeyboard.ui.liquid.foundation.isOpticalGlassSupported
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberDimmedAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberDisplayCornerRadius
import com.hidble.phonekeyboard.ui.liquid.theme.LocalAppIsDark
import com.hidble.phonekeyboard.ui.liquid.theme.LocalForceDarkText
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import com.hidble.phonekeyboard.ui.liquid.theme.LocalSheetOverDarkScreen
import com.hidble.phonekeyboard.ui.liquid.theme.SheetTheme

private val SheetInset = 10.dp
private val SheetLightOverlayScrim = Color.Black.copy(alpha = 0.28f)
private val SheetDarkOverlayScrim = Color.Black.copy(alpha = 0.52f)
private val SheetLightGlassBackdropTint = Color.Black.copy(alpha = 0.05f)
private val SheetDarkGlassBackdropTint = Color.Black.copy(alpha = 0.46f)
private val SheetFallbackDisplayCorner = 38.dp
private const val SheetLightOverDarkTint = 0.86f

/**
 * 对齐 SimpMusic-UI `ConcentricSheet` 的高性能同心圆角玻璃底部抽屉：
 * - 一次性按物理屏幕圆角计算同心圆角（`displayCorner - 10dp`），彻底移除原先逐帧读取
 *   `sheetState.requireOffset()` 触发的全树重排与圆角轮廓重建，消除长内容弹框首次滑入卡顿；
 * - 复用主屏叠暗 `LocalAppBackdrop` 做单次光学折射（Android 13+ 且开启玻璃时），
 *   性能模式或旧系统自动降级为单层高对比 M3 卡片。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassModalSheet(
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    useImePadding: Boolean = false,
    spacedBy: Dp = 14.dp,
    bottomPadding: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    val effectiveDark = if (LocalForceDarkText.current) LocalAppIsDark.current else LocalIsDarkTheme.current
    val overlayScrim = if (effectiveDark) SheetDarkOverlayScrim else SheetLightOverlayScrim

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = Color.Transparent,
        dragHandle = null,
        scrimColor = overlayScrim,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        GlassSheetSurface(
            sheetState = sheetState,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .let { if (useImePadding) it.imePadding() else it }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f))
                )
            }
            val innerMod = Modifier
                .fillMaxWidth()
                .nestedScroll(smoothNestedScroll)
                .let { if (scrollable) it.verticalScroll(rememberScrollState()) else it }
                .navigationBarsPadding()
                .padding(bottom = bottomPadding)
            Column(
                modifier = innerMod,
                verticalArrangement = Arrangement.spacedBy(spacedBy),
                content = content
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSheetSurface(
    @Suppress("UNUSED_PARAMETER") sheetState: SheetState? = null,
    modifier: Modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    flatShape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val backdrop = LocalAppBackdrop.current
    val glassOn = LocalLiquidGlassEnabled.current && isOpticalGlassSupported() && backdrop != null
    val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * 0.86f).dp.coerceAtLeast(360.dp)
    val safeBoundsModifier = Modifier
        .statusBarsPadding()
        .padding(top = 12.dp)
        .heightIn(max = maxSheetHeight)

    SheetTheme(glassActive = glassOn) {
        val cs = MaterialTheme.colorScheme
        if (!glassOn) {
            Surface(
                modifier = safeBoundsModifier.then(modifier),
                shape = flatShape,
                color = cs.background,
                contentColor = cs.onSurface
            ) {
                Column(modifier = Modifier.fillMaxWidth(), content = content)
            }
            return@SheetTheme
        }

        val darkGlass = LocalIsDarkTheme.current
        val lightOverDark = !darkGlass && LocalSheetOverDarkScreen.current
        val backdropTint = when {
            darkGlass || lightOverDark -> SheetDarkGlassBackdropTint
            else -> SheetLightGlassBackdropTint
        }
        val dimmedBackdrop = rememberDimmedAirkeyBackdrop(backdrop!!, backdropTint)
        val displayCorner = rememberDisplayCornerRadius()
        val concentricRadius = ((displayCorner ?: SheetFallbackDisplayCorner) - SheetInset).coerceAtLeast(18.dp)
        val floatingShape = remember(concentricRadius) { RoundedCornerShape(concentricRadius) }
        val rimBorder = remember(darkGlass) {
            BorderStroke(
                width = 0.75.dp,
                color = if (darkGlass) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.86f)
            )
        }

        Surface(
            modifier = safeBoundsModifier
                .padding(start = SheetInset, end = SheetInset, bottom = SheetInset)
                .then(modifier)
                .drawInteractiveGlass(
                    isDark = darkGlass,
                    backdrop = dimmedBackdrop,
                    layer = null,
                    luminance = { 0.5f },
                    shape = floatingShape,
                    interaction = null,
                    highlight = Highlight(width = 1.dp),
                    blurScale = if (darkGlass) 2.2f else 2.4f,
                    minScrim = when {
                        lightOverDark -> SheetLightOverDarkTint
                        darkGlass -> 0.42f
                        else -> 0.84f
                    },
                    maxScrim = when {
                        lightOverDark -> SheetLightOverDarkTint
                        darkGlass -> 0.58f
                        else -> 0.90f
                    },
                    lensHeight = 8.dp,
                    lensAmount = 16.dp,
                    innerShadow = InnerShadow(
                        radius = 10.dp,
                        offset = DpOffset.Zero,
                        color = Color.Black.copy(alpha = if (darkGlass) 0.30f else 0.05f)
                    )
                ),
            shape = floatingShape,
            color = Color.Transparent,
            border = rimBorder,
            contentColor = cs.onSurface
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}
