package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.hidble.phonekeyboard.ui.expressive.rememberSheetSmoothNestedScroll
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalAppBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalAppWindowHeight
import com.hidble.phonekeyboard.ui.liquid.foundation.drawInteractiveGlass
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberDimmedAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberDisplayCornerRadius
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import com.hidble.phonekeyboard.ui.liquid.theme.LocalSheetOverDarkScreen
import com.hidble.phonekeyboard.ui.liquid.theme.SheetTheme

private val SheetInset = 8.dp
private val SheetScrim = Color.Black.copy(alpha = 0.5f)
private val SheetFallbackDisplayCorner = 38.dp
private val SheetFullHeightRamp = 56.dp
private const val SheetLightOverDarkTint = 0.78f

/**
 * SimpMusic / iOS 27 风格液态玻璃底部抽屉容器：
 * - 读取真机物理屏幕圆角做同心圆角（displayCorner - 8dp）；
 * - 复用主屏叠暗 `LocalAppBackdrop` 画出折射玻璃浮层；
 * - 抽屉接近满屏高度时平滑过渡为实色贴边；关闭液态玻璃时优雅降级为平实卡片。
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = Color.Transparent,
        dragHandle = null,
        scrimColor = SheetScrim,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        GlassSheetSurface(
            sheetState = sheetState,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .let { if (useImePadding) it.imePadding() else it }
        ) {
            // 居中柔和拖拽手柄
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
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
    sheetState: SheetState? = null,
    modifier: Modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    flatShape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    content: @Composable ColumnScope.() -> Unit
) = SheetTheme {
    val cs = MaterialTheme.colorScheme
    val solidColor = cs.surfaceContainerLow
    val backdrop = LocalAppBackdrop.current

    if (!LocalLiquidGlassEnabled.current || backdrop == null) {
        Card(
            modifier = modifier,
            shape = flatShape,
            colors = CardDefaults.cardColors(
                containerColor = solidColor,
                contentColor = cs.onSurface
            ),
            content = content
        )
        return@SheetTheme
    }

    val darkGlass = LocalIsDarkTheme.current
    val lightOverDark = !darkGlass && LocalSheetOverDarkScreen.current
    val dimmedBackdrop = rememberDimmedAirkeyBackdrop(backdrop, SheetScrim)
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density)
    val rampPx = with(density) { SheetFullHeightRamp.toPx() }
    val windowHeightPx = LocalAppWindowHeight.current.takeIf { it > 0 }
        ?: LocalWindowInfo.current.containerSize.height
    var cardHeightPx by remember { mutableIntStateOf(0) }

    val fullHeight by remember(sheetState, statusBarPx, rampPx, windowHeightPx) {
        derivedStateOf {
            if (cardHeightPx == 0) return@derivedStateOf 0f
            val byHeight = (1f - ((windowHeightPx - statusBarPx) - cardHeightPx) / rampPx).coerceIn(0f, 1f)
            if (sheetState == null) return@derivedStateOf byHeight
            val top = runCatching { sheetState.requireOffset() }.getOrNull() ?: return@derivedStateOf 0f
            minOf(byHeight, (1f - (top - statusBarPx) / rampPx).coerceIn(0f, 1f))
        }
    }

    val displayCorner = rememberDisplayCornerRadius()
    val radius = ((displayCorner ?: SheetFallbackDisplayCorner) - SheetInset).coerceAtLeast(16.dp)
    val inset = lerp(SheetInset, 0.dp, fullHeight)
    val bottomRadius = lerp(radius, 0.dp, fullHeight)
    val shape = RoundedCornerShape(
        topStart = radius,
        topEnd = radius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )

    Card(
        modifier = Modifier
            .padding(start = inset, end = inset, bottom = inset)
            .then(modifier)
            .onSizeChanged { cardHeightPx = it.height }
            .drawInteractiveGlass(
                isDark = darkGlass,
                backdrop = dimmedBackdrop,
                layer = null,
                luminance = { 0.5f },
                shape = shape,
                interaction = null,
                highlight = Highlight(width = 1.dp),
                blurScale = 3f,
                minScrim = if (lightOverDark) SheetLightOverDarkTint else 0.34f,
                maxScrim = if (lightOverDark) SheetLightOverDarkTint else 0.54f,
                lensHeight = 12.dp,
                lensAmount = 24.dp,
                innerShadow = InnerShadow(
                    radius = 12.dp,
                    offset = DpOffset.Zero,
                    color = Color.Black.copy(alpha = if (darkGlass) 0.35f else 0.12f)
                )
            ),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = solidColor.copy(alpha = fullHeight.coerceAtLeast(if (darkGlass) 0.18f else 0.42f)),
            contentColor = cs.onSurface
        ),
        content = content
    )
}
