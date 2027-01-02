package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme

private val LiquidMenuShape = RoundedCornerShape(20.dp)
private val LiquidMenuItemShape = RoundedCornerShape(13.dp)
private val LiquidMenuIconBadgeShape = RoundedCornerShape(9.dp)

/**
 * 全应用统一的大圆角悬浮弹出菜单（替代原生 Material3 4dp 直角灰白 DropdownMenu）：
 * - 20dp 大圆角 + 纯净浮层底色 + 0.75dp 柔光细描边 + 轻投影；
 * - 复用原生 Popup 锚点定位与屏幕边缘防裁切，就地顺滑弹出不打断视线。
 */
@Composable
fun LiquidPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 6.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val containerColor = if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        cs.outlineVariant.copy(alpha = 0.45f)
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = 188.dp, max = 264.dp),
        offset = offset,
        shape = LiquidMenuShape,
        containerColor = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 14.dp else 10.dp,
        border = BorderStroke(0.75.dp, borderColor)
    ) {
        Spacer(Modifier.height(2.dp))
        content()
        Spacer(Modifier.height(2.dp))
    }
}

/**
 * 统一悬浮菜单条目：带柔和圆角图标徽章、清晰层级字体与危险操作柔红强调。
 */
@Composable
fun LiquidPopupMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
    danger: Boolean = false,
    accent: Color? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current

    val effectiveFg = when {
        !enabled -> cs.onSurface.copy(alpha = 0.38f)
        danger -> cs.error
        accent != null -> accent
        else -> cs.onSurface
    }
    val iconBg = when {
        !enabled -> cs.surfaceContainerHigh.copy(alpha = 0.40f)
        danger -> cs.error.copy(alpha = if (isDark) 0.18f else 0.10f)
        accent != null -> accent.copy(alpha = if (isDark) 0.18f else 0.11f)
        else -> cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.72f else 0.65f)
    }
    val iconTint = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.38f)
        danger -> cs.error
        accent != null -> accent
        else -> cs.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 1.dp)
            .clip(LiquidMenuItemShape)
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(
                    if (danger) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(LiquidMenuIconBadgeShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (danger || accent != null) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = effectiveFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant.copy(alpha = if (enabled) 0.85f else 0.38f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** 菜单内细分隔线（常用于分隔危险操作与常规项） */
@Composable
fun LiquidPopupDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
    )
}
