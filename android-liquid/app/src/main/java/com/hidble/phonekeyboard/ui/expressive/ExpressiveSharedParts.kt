package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ui.liquid.components.GlassModalSheet
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme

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
        shape = RoundedCornerShape(16.dp),
        color = cs.errorContainer.copy(alpha = 0.58f)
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
                    imageVector = AirkeyIcons.Clear,
                    contentDescription = "关闭提示",
                    tint = cs.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun rememberSheetSmoothNestedScroll(): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
    }
}

@Composable
fun AiRuleDirectBadge(
    ruleLabel: String,
    accent: Color = ExpressiveAccents.Indigo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AirkeyIcons.AutoAwesome,
                contentDescription = "当前 AI 规则",
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "AI 规则：$ruleLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "查看/调整 ›",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

/**
 * 全应用统一底部抽屉入口 —— 直接升级为 SimpMusic 液态玻璃同心圆角抽屉（GlassModalSheet），
 * 一次性覆盖全应用 12+ 个业务底部抽屉，关闭液态玻璃时自动平滑降级为平实卡片。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrionModalSheet(
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    useImePadding: Boolean = false,
    spacedBy: Dp = 14.dp,
    bottomPadding: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassModalSheet(
        onDismiss = onDismiss,
        scrollable = scrollable,
        useImePadding = useImePadding,
        spacedBy = spacedBy,
        bottomPadding = bottomPadding,
        content = content
    )
}

@Composable
fun OrionConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "取消",
    dangerConfirm: Boolean = false,
    confirmEnabled: Boolean = true,
    secondaryLabel: String? = null,
    secondaryDanger: Boolean = false,
    onSecondary: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = if (isDark) cs.surfaceContainerHigh else cs.surfaceBright,
        tonalElevation = 0.dp,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(enabled = confirmEnabled, onClick = onConfirm) {
                Text(
                    confirmLabel,
                    color = if (dangerConfirm) cs.error else cs.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) {
                    Text(dismissLabel, color = cs.onSurfaceVariant)
                }
                if (secondaryLabel != null && onSecondary != null) {
                    TextButton(onClick = onSecondary) {
                        Text(
                            secondaryLabel,
                            color = if (secondaryDanger) cs.error else cs.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun OrionInlineNoteBox(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
