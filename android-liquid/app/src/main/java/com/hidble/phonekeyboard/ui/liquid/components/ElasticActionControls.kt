package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalRenderingPolicy

data class ElasticActionSpec(
    val label: String,
    val icon: ImageVector? = null,
    val containerColor: Color,
    val contentColor: Color,
    val baseWeight: Float = 1f,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val heavyHaptic: Boolean = false,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

/**
 * 借鉴 SimpMusic-UI `ElasticPushControlRow` 的 M3 Expressive 弹簧挤压动作条：
 * 按下任意按钮时，该按钮物理膨胀（1.24× 权重 + 圆角向方圆收紧），邻近按钮平滑回缩（0.84×），
 * 赋予「暂停 / 急停」「断开 / 扫描」等高频核心按钮极佳的物理确认手感；
 * 在 `LiquidRenderingPolicy.Performance` 性能模式下自动关闭形变保持零额外布局开销。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ElasticPushActionRow(
    items: List<ElasticActionSpec>,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    spacing: Dp = 10.dp
) {
    val policy = LocalRenderingPolicy.current
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val interactions = remember(items.size) { List(items.size) { MutableInteractionSource() } }
    val pressedStates = interactions.map { it.collectIsPressedAsState().value }
    val pressedIndex = pressedStates.indexOfFirst { it }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val targetWeight = when {
                !policy.expressiveMotion || pressedIndex == -1 || !item.enabled -> item.baseWeight
                pressedIndex == index -> item.baseWeight * 1.24f
                else -> (item.baseWeight * 0.84f).coerceAtLeast(0.55f)
            }
            val animatedWeight by animateFloatAsState(
                targetValue = targetWeight,
                animationSpec = spring(
                    dampingRatio = 0.58f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "airkey_elastic_weight_$index"
            )
            val cornerPercent by animateFloatAsState(
                targetValue = if (policy.expressiveMotion && pressedIndex == index && item.enabled) 28f else 50f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                label = "airkey_elastic_corner_$index"
            )
            val shape = RoundedCornerShape(percent = cornerPercent.toInt().coerceIn(22, 50))
            val bg = if (item.enabled) item.containerColor else cs.onSurface.copy(alpha = 0.12f)
            val fg = if (item.enabled) item.contentColor else cs.onSurface.copy(alpha = 0.38f)

            Box(
                modifier = Modifier
                    .weight(animatedWeight)
                    .height(height)
                    .clip(shape)
                    .background(bg)
                    .combinedClickable(
                        interactionSource = interactions[index],
                        indication = null,
                        enabled = item.enabled,
                        onClick = {
                            haptic.performHapticFeedback(
                                if (item.heavyHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                            item.onClick()
                        },
                        onLongClick = item.onLongClick?.let { longAction ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                longAction()
                            }
                        }
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = fg
                        )
                        Spacer(Modifier.width(7.dp))
                    } else if (item.icon != null) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
