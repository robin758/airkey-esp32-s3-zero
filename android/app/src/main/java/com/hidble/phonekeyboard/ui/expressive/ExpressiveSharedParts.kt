package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private object SegmentedShapeCache {
    val single24 = RoundedCornerShape(24.dp)
    val top24 = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val bottom24 = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    val single26 = RoundedCornerShape(26.dp)
    val top26 = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val bottom26 = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp)

    val single28 = RoundedCornerShape(28.dp)
    val top28 = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val bottom28 = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 28.dp, bottomEnd = 28.dp)

    val middle6 = RoundedCornerShape(6.dp)
}

/**
 * M3 Expressive 分段列表卡片圆角（缓存常用 24/26/28dp 规格，滚动 LazyColumn 零分配）。
 */
fun segmentedCardShape(
    index: Int,
    lastIndex: Int,
    outerCorner: Dp = 26.dp,
    innerCorner: Dp = 6.dp
): Shape {
    val isFirst = index == 0
    val isLast = index >= lastIndex
    if (innerCorner == 6.dp) {
        when (outerCorner) {
            24.dp -> return when {
                isFirst && isLast -> SegmentedShapeCache.single24
                isFirst -> SegmentedShapeCache.top24
                isLast -> SegmentedShapeCache.bottom24
                else -> SegmentedShapeCache.middle6
            }
            26.dp -> return when {
                isFirst && isLast -> SegmentedShapeCache.single26
                isFirst -> SegmentedShapeCache.top26
                isLast -> SegmentedShapeCache.bottom26
                else -> SegmentedShapeCache.middle6
            }
            28.dp -> return when {
                isFirst && isLast -> SegmentedShapeCache.single28
                isFirst -> SegmentedShapeCache.top28
                isLast -> SegmentedShapeCache.bottom28
                else -> SegmentedShapeCache.middle6
            }
        }
    }
    val top = if (isFirst) outerCorner else innerCorner
    val bottom = if (isLast) outerCorner else innerCorner
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom
    )
}

/**
 * 统一 AI 错误提示条（含「去配置」直达入口与 48dp 无障碍关闭按钮）。
 */
@Composable
fun AiInlineErrorBanner(
    errorMessage: String,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    verticalPadding: Dp = 8.dp
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cs.errorContainer.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "去配置",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        onDismiss()
                        onOpenSettings()
                    }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "关闭提示",
                    tint = cs.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
