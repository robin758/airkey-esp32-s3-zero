package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import com.hidble.phonekeyboard.ui.liquid.foundation.AirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassLook
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassIconButton
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalRenderingPolicy
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScreenBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.isRenderEffectBlurSupported
import com.hidble.phonekeyboard.ui.liquid.foundation.ultraThinHazeBarStyle
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * 根级单次离屏捕获顶栏宿主（对齐 SimpMusic-UI 准则 1：全屏最多 1 次 FBO 离屏捕获）：
 * 各页面在内容树内调用 [RegisterSharedTopBar] 登记顶栏内容与 `atTop` 状态，
 * 由根 Activity 在 `Modifier.airkeyLayerBackdrop(appBackdrop)` 外部作为严格兄弟节点统一渲染，
 * 彻底消除各页面内部叠加 `hazeSource` + `screenBackdrop` 造成的三重全屏 FBO 开销。
 */
class SharedTopBarSlot(
    initialAtTop: Boolean = true,
    initialContent: @Composable () -> Unit = {}
) {
    var atTop by mutableStateOf(initialAtTop)
    var content by mutableStateOf(initialContent)
}

class SharedTopBarHost {
    internal val slots = mutableStateMapOf<String, SharedTopBarSlot>()
    internal val heightsPx = mutableStateMapOf<String, Int>()

    fun update(
        key: String,
        atTop: Boolean,
        content: @Composable () -> Unit
    ) {
        val existing = slots[key]
        if (existing != null) {
            if (existing.atTop != atTop) existing.atTop = atTop
            existing.content = content
        } else {
            slots[key] = SharedTopBarSlot(atTop, content)
        }
    }

    fun clear(key: String) {
        slots.remove(key)
    }

    fun setHeightPx(key: String, heightPx: Int) {
        if (heightPx > 0 && heightsPx[key] != heightPx) {
            heightsPx[key] = heightPx
        }
    }

    fun heightPxFor(key: String): Int = heightsPx[key] ?: 0
}

val LocalSharedTopBarHost = staticCompositionLocalOf<SharedTopBarHost?> { null }

/**
 * 将当前页面的顶栏注册到根级兄弟层宿主（0 额外 FBO）；
 * 若页面在无宿主的独立预览/测试环境下渲染，自动优雅回退为本地顶栏，零崩溃。
 */
@Composable
fun RegisterSharedTopBar(
    key: String,
    atTop: Boolean,
    content: @Composable () -> Unit
) {
    val host = LocalSharedTopBarHost.current
    if (host != null) {
        SideEffect {
            host.update(key, atTop, content)
        }
        DisposableEffect(host, key) {
            onDispose { host.clear(key) }
        }
    } else {
        SharedBackdropTopBarContainer(
            backdrop = LocalScreenBackdrop.current,
            atTop = atTop,
            content = content
        )
    }
}

/** 获取指定页面在根级共享顶栏中测量出的顶部留白高度。 */
@Composable
fun sharedTopBarInsetDp(
    key: String,
    extraGap: Dp = 6.dp,
    fallback: Dp = 76.dp
): Dp {
    val host = LocalSharedTopBarHost.current ?: return fallback
    val px = host.heightPxFor(key)
    if (px <= 0) return fallback
    val density = LocalDensity.current
    return with(density) { px.toDp() } + extraGap
}

/**
 * 根级兄弟节点顶栏叠加层：直接复用根 `appBackdrop` 做高斯磨砂与按钮折射，
 * 严禁放在 `Modifier.airkeyLayerBackdrop(appBackdrop)` 内部。
 */
@Composable
fun SharedBackdropTopBarOverlay(
    host: SharedTopBarHost,
    activeKey: String?,
    backdrop: AirkeyBackdrop?,
    modifier: Modifier = Modifier
) {
    val key = activeKey ?: return
    val slot = host.slots[key] ?: return
    CompositionLocalProvider(LocalScreenBackdrop provides backdrop) {
        SharedBackdropTopBarContainer(
            backdrop = backdrop,
            atTop = slot.atTop,
            modifier = modifier
                .fillMaxWidth()
                .onSizeChanged { host.setHeightPx(key, it.height) }
        ) {
            slot.content()
        }
    }
}

/**
 * 单次离屏捕获毛玻璃顶栏容器（参考 SimpMusic-UI `SharedBackdropTopBar`）：
 * - 背景模糊与前景控件分离，越过 `atTop` 仅平滑淡入背景层（0 前景重复重组、下拉菜单绝不闪断）；
 * - 复用外层兄弟 `backdrop` 做纯高斯模糊 + 柔和底部渐隐遮罩（无透镜畸变，无二次 `hazeSource` FBO）；
 * - 性能模式或关闭玻璃时自动降级为柔和渐变实底（0 FBO）。
 */
@Composable
fun SharedBackdropTopBarContainer(
    backdrop: AirkeyBackdrop?,
    atTop: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bg = MaterialTheme.colorScheme.background
    val blurAllowed = LocalLiquidGlassEnabled.current && isRenderEffectBlurSupported() && backdrop != null
    val bgAlpha by animateFloatAsState(
        targetValue = if (atTop) 0f else 1f,
        animationSpec = tween(200),
        label = "shared_top_bar_alpha"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        if (bgAlpha > 0.01f) {
            val layerMod = if (blurAllowed && backdrop != null) {
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = bgAlpha }
                    .drawPlainBackdrop(
                        backdrop = backdrop,
                        shape = { RectangleShape },
                        effects = {
                            blur(14f.dp.toPx() * LiquidGlassLook.blurFactor.coerceIn(0.6f, 1.8f))
                        },
                        onDrawSurface = {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to bg.copy(alpha = if (isDark) 0.76f else 0.86f),
                                    0.76f to bg.copy(alpha = if (isDark) 0.46f else 0.58f),
                                    1f to bg.copy(alpha = 0f)
                                )
                            )
                        }
                    )
            } else {
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = bgAlpha }
                    .background(
                        brush = Brush.verticalGradient(
                            0f to bg.copy(alpha = 0.96f),
                            0.84f to bg.copy(alpha = 0.90f),
                            1f to bg.copy(alpha = 0f)
                        )
                    )
            }
            Box(modifier = layerMod)
        }
        content()
    }
}

/**
 * 独立 Haze 2.2.0 硬件毛玻璃吸顶栏容器（仅用于无外层 `layerBackdrop` 的独立页面；
 * 已将模糊层抽至背景，避免 `AnimatedContent` 导致前景双重重组）。
 */
@Composable
fun GlassHazeTopBarContainer(
    hazeState: HazeState,
    atTop: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val blurAllowed = LocalLiquidGlassEnabled.current && isRenderEffectBlurSupported()
    val barStyle = ultraThinHazeBarStyle()
    val bg = MaterialTheme.colorScheme.background
    val bgAlpha by animateFloatAsState(
        targetValue = if (atTop) 0f else 1f,
        animationSpec = tween(200),
        label = "glass_haze_top_bar_alpha"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        if (bgAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = bgAlpha }
                    .then(
                        if (blurAllowed) {
                            Modifier.hazeBlur(HazeInput.Sources(hazeState), barStyle)
                        } else {
                            Modifier.background(bg.copy(alpha = 0.95f))
                        }
                    )
            )
        }
        content()
    }
}

/**
 * 统一液态玻璃二级页顶栏（圆形液态玻璃返回按钮 + 标题/副标题 + 右侧操作槽）。
 * 优先复用兄弟 `backdrop`（0 额外 FBO），也可按需透传独立 `hazeState` 或直接作为纯内容放进 [RegisterSharedTopBar]。
 */
@Composable
fun GlassDetailTopBar(
    title: String,
    subtitle: String? = null,
    hazeState: HazeState? = null,
    backdrop: AirkeyBackdrop? = null,
    atTop: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val inner: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassIconButton(
                icon = AirkeyIcons.ArrowBack,
                contentDescription = "返回",
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing()
        }
    }

    when {
        backdrop != null -> SharedBackdropTopBarContainer(
            backdrop = backdrop,
            atTop = atTop,
            modifier = modifier,
            content = inner
        )
        hazeState != null -> GlassHazeTopBarContainer(
            hazeState = hazeState,
            atTop = atTop,
            modifier = modifier,
            content = inner
        )
        else -> Box(modifier = modifier.fillMaxWidth()) { inner() }
    }
}

/**
 * Material 3 Expressive 1.5.0 波浪进度条安全封装：
 * 遵循 SimpMusic `WavySeekBar` 防冻红线：amplitude 直接给原生 0f/1f 跳变值（不外层 animateFloat），
 * 并在性能模式（`!expressiveMotion`）下自动拉平为直线。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LiquidWavyProgressBar(
    progress: Float,
    active: Boolean,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    trackColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    modifier: Modifier = Modifier
) {
    val policy = LocalRenderingPolicy.current
    val targetAmplitude = if (active && policy.expressiveMotion) 1f else 0f
    LinearWavyProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        color = color,
        trackColor = trackColor,
        amplitude = { p -> if (p > 0f) targetAmplitude else 0f },
        modifier = modifier.fillMaxWidth()
    )
}
