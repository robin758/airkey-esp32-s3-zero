package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import com.hidble.phonekeyboard.ui.liquid.theme.LocalIsDarkTheme

val SettingGroupShape = RoundedCornerShape(20.dp)
private val SettingDividerThickness = 0.5.dp
private val SettingRowHorizontalPadding = 16.dp

/** 设置页顶部搜索关键词（已 trim + lowercase），由 GlassSettingGroup/行项自动感知过滤 */
val LocalSettingSearch = compositionLocalOf { "" }

fun normalizeSettingQuery(raw: String): String = raw.trim().lowercase()

@Composable
fun settingMatchesSearch(vararg texts: String): Boolean {
    val q = LocalSettingSearch.current
    if (q.isEmpty()) return true
    return texts.any { it.lowercase().contains(q) }
}

/** 分组卡片底色：浅色在 #FAFBFC 柔白大底上用 #F2F4F8 轻雾卡安静平铺；深色保持半透低噪浮层 */
@Composable
fun glassGroupBackground(): Color {
    val cs = MaterialTheme.colorScheme
    return if (LocalIsDarkTheme.current) {
        cs.surfaceContainer.copy(alpha = 0.64f)
    } else {
        cs.surfaceContainerLowest
    }
}

/** 为分组内行绘制 0.5dp 顶部缩进细分隔线（首行会被外层 GlassSettingGroup 自动裁切掉，无多余顶线） */
@Composable
fun Modifier.glassGroupRowDivider(
    insetDp: androidx.compose.ui.unit.Dp = SettingRowHorizontalPadding
): Modifier {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    return this.drawBehind {
        val y = SettingDividerThickness.toPx() / 2f
        val inset = insetDp.toPx()
        val rtl = layoutDirection == LayoutDirection.Rtl
        drawLine(
            color = dividerColor,
            start = Offset(if (rtl) 0f else inset, y),
            end = Offset(if (rtl) size.width - inset else size.width, y),
            strokeWidth = SettingDividerThickness.toPx()
        )
    }
}

/**
 * SimpMusic / Apple 风格通透设置分组容器：
 * - 顶部轻标题 + 20dp 圆角通透卡片 + 首行自动裁除顶线；
 * - 支持 LocalSettingSearch 实时过滤，整组无匹配项时在测量阶段自动折叠为 0 高度。
 */
@Composable
fun GlassSettingGroup(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val query = LocalSettingSearch.current
    val titleMatches = query.isNotEmpty() && title.lowercase().contains(query)
    val filtering = query.isNotEmpty() && !titleMatches
    val bg = glassGroupBackground()

    CompositionLocalProvider(LocalSettingSearch provides if (titleMatches) "" else query) {
        Layout(
            modifier = modifier.fillMaxWidth(),
            contents = listOf(
                {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                        trailing?.invoke()
                    }
                },
                {
                    val isDark = LocalIsDarkTheme.current
                    val borderStroke = BorderStroke(
                        0.75.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.55f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SettingGroupShape)
                            .background(bg)
                            .border(borderStroke, SettingGroupShape)
                            .drawWithContent {
                                clipRect(top = SettingDividerThickness.toPx()) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        content = content
                    )
                }
            )
        ) { (headers, cards), constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val cardPlaceables = cards.map { it.measure(loose) }
            if (filtering && cardPlaceables.all { it.height == 0 }) {
                return@Layout layout(constraints.maxWidth, 0) {}
            }
            val headerPlaceables = headers.map { it.measure(loose) }
            val headerH = headerPlaceables.sumOf { it.height }
            val cardH = cardPlaceables.sumOf { it.height }
            layout(constraints.maxWidth, headerH + cardH) {
                headerPlaceables.forEach { it.placeRelative(0, 0) }
                cardPlaceables.forEach { it.placeRelative(0, headerH) }
            }
        }
    }
}

/** SimpMusic 风格圆角通透设置搜索栏 */
@Composable
fun GlassSearchBarField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SettingGroupShape)
            .background(glassGroupBackground())
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = AirkeyIcons.Search,
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                cursorBrush = SolidColor(cs.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHighest.copy(alpha = 0.75f))
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AirkeyIcons.Close,
                    contentDescription = "清空搜索",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
