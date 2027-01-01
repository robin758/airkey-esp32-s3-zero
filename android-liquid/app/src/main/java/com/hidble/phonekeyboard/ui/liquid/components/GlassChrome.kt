package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassIconButton
import com.hidble.phonekeyboard.ui.liquid.foundation.ultraThinHazeBarStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Haze 2.2.0 硬件毛玻璃吸顶栏容器：
 * - 页面在顶部（atTop = true）时完全通透，露出底部 360dp 氛围光晕；
 * - 列表向上滚动后 300ms 平滑淡入 ultraThin 实时毛玻璃（Android 11 及以下自动安全降级为实色）。
 */
@Composable
fun GlassHazeTopBarContainer(
    hazeState: HazeState,
    atTop: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val barStyle = ultraThinHazeBarStyle()
    AnimatedContent(
        targetState = atTop,
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(260)) },
        modifier = modifier.fillMaxWidth(),
        label = "glass_haze_top_bar"
    ) { transparent ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (transparent) Modifier.background(Color.Transparent)
                    else Modifier.hazeBlur(HazeInput.Sources(hazeState), barStyle)
                )
        ) {
            content()
        }
    }
}

/**
 * 统一液态玻璃二级页顶栏（圆形液态玻璃返回按钮 + 标题/副标题 + 右侧操作槽 + Haze 毛玻璃底）。
 */
@Composable
fun GlassDetailTopBar(
    title: String,
    subtitle: String? = null,
    hazeState: HazeState? = null,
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

    if (hazeState != null) {
        GlassHazeTopBarContainer(
            hazeState = hazeState,
            atTop = atTop,
            modifier = modifier,
            content = inner
        )
    } else {
        Box(modifier = modifier.fillMaxWidth()) { inner() }
    }
}

/**
 * Material 3 Expressive 1.5.0 波浪进度条安全封装：
 * 遵循 SimpMusic `WavySeekBar` 实测防冻坑：amplitude 直接给原生 0f/1f 跳变值（绝不外层 animateFloat），
 * 让 Material3 内部动画平稳展开或拉直波浪，防止暂停时波浪冻死。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LiquidWavyProgressBar(
    progress: Float,
    active: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    modifier: Modifier = Modifier
) {
    val targetAmplitude = if (active) 1f else 0f
    LinearWavyProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        color = color,
        trackColor = trackColor,
        amplitude = { p -> if (p > 0f) targetAmplitude else 0f },
        modifier = modifier.fillMaxWidth()
    )
}
