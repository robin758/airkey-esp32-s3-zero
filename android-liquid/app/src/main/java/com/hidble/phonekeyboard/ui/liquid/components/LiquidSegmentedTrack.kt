package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme

/**
 * 无硬黑边滑动胶囊分段条（替代 Material3 带 1dp 灰黑描边的 SingleChoiceSegmentedButtonRow）：
 * - 外层柔和浅灰/暗雾轨道（16dp 圆角，零硬描边）；
 * - 内层同心 13dp 纯白微浮滑块（深色模式为主色柔光滑块），切换时弹簧平滑滑动。
 */
@Composable
fun LiquidSegmentedTrack(
    labels: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (labels.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current

    val trackHeight = if (compact) 38.dp else 42.dp
    val trackPadding = 3.dp
    val outerShape = RoundedCornerShape(if (compact) 14.dp else 16.dp)
    val thumbShape = RoundedCornerShape(if (compact) 11.dp else 13.dp)
    val trackBg = if (isDark) {
        cs.surfaceContainerHigh.copy(alpha = 0.72f)
    } else {
        cs.surfaceContainer
    }
    val thumbBg = if (isDark) cs.primaryContainer else cs.surfaceContainerLowest

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .clip(outerShape)
            .background(trackBg)
            .padding(trackPadding)
    ) {
        val segmentWidth = maxWidth / labels.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f),
            label = "liquid_segment_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (isDark) 0.dp else 2.dp,
                    shape = thumbShape,
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.12f)
                )
                .clip(thumbShape)
                .background(thumbBg)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = when {
                        selected && isDark -> cs.onPrimaryContainer
                        selected -> cs.primary
                        else -> cs.onSurfaceVariant
                    },
                    label = "liquid_segment_text_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(thumbShape)
                        .clickable(role = Role.Tab) {
                            if (idx != safeIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectIndex(idx)
                            }
                        }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun <T> LiquidSegmentedTrack(
    items: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val selectedIndex = items.indexOfFirst { it.first == selectedValue }.coerceAtLeast(0)
    LiquidSegmentedTrack(
        labels = items.map { it.second },
        selectedIndex = selectedIndex,
        onSelectIndex = { idx -> items.getOrNull(idx)?.let { onSelect(it.first) } },
        modifier = modifier,
        compact = compact
    )
}
