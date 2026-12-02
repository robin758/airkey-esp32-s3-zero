package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hidble.phonekeyboard.LogChannel
import com.hidble.phonekeyboard.LogLevel
import com.hidble.phonekeyboard.LogStore
import com.hidble.phonekeyboard.RuntimeLogEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FILTER_ALL = 0
private const val FILTER_ERRORS = 1
private const val FILTER_PHONE_BOARD = 2
private const val FILTER_BOARD_PC = 3

/**
 * 本次连接运行诊断日志全屏页（纯内存上限 300 条，新发起连接时自动清空上一轮）。
 * 支持按链路/错误筛选、一键复制脱敏日志及导出 .txt 文件。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RuntimeLogScreen(
    entries: List<RuntimeLogEntry>,
    onCopyLog: () -> Unit,
    onExportLog: () -> Unit,
    onClearLog: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
    var filter by remember { mutableIntStateOf(FILTER_ALL) }

    val errCount = remember(entries) { entries.count { it.level == LogLevel.ERROR || it.level == LogLevel.WARN } }
    val displayList = remember(entries, filter) {
        val base = when (filter) {
            FILTER_ERRORS -> entries.filter { it.level == LogLevel.ERROR || it.level == LogLevel.WARN }
            FILTER_PHONE_BOARD -> entries.filter { it.channel == LogChannel.PHONE_BOARD }
            FILTER_BOARD_PC -> entries.filter { it.channel == LogChannel.BOARD_PC }
            else -> entries
        }
        base.asReversed() // 最新日志置顶，断线报错一眼可见；导出 .txt 按时间正序
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. 顶部栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "运行日志",
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = "已记录 ${entries.size} / ${LogStore.MAX_ENTRIES} 条 · 下次新连接自动清空 · 不含病历正文",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                if (entries.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearLog()
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空日志")
                    }
                }
            }

            // 2. 筛选胶囊条
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LogFilterChip(
                    label = "全部 (${entries.size})",
                    selected = filter == FILTER_ALL,
                    onClick = { filter = FILTER_ALL }
                )
                LogFilterChip(
                    label = if (errCount > 0) "错误/警告 ($errCount)" else "错误/警告",
                    selected = filter == FILTER_ERRORS,
                    accentError = errCount > 0,
                    onClick = { filter = FILTER_ERRORS }
                )
                LogFilterChip(
                    label = "手机↔硬件",
                    selected = filter == FILTER_PHONE_BOARD,
                    onClick = { filter = FILTER_PHONE_BOARD }
                )
                LogFilterChip(
                    label = "硬件↔电脑",
                    selected = filter == FILTER_BOARD_PC,
                    onClick = { filter = FILTER_BOARD_PC }
                )
            }

            // 3. 日志正文列表
            if (displayList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    OrionEmptyState(
                        icon = Icons.Rounded.Article,
                        title = if (entries.isEmpty()) "本次尚无连接日志" else "当前筛选下暂无记录",
                        body = if (entries.isEmpty()) {
                            "发起蓝牙连接、插拔 USB 或发送文字后，双链路事件与报错会自动记录在这里"
                        } else {
                            "可切换上方筛选条件查看全部运行记录"
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(displayList, key = { _, e -> e.id }) { index, entry ->
                        val topCorner = if (index == 0) 24.dp else 6.dp
                        val bottomCorner = if (index == displayList.lastIndex) 24.dp else 6.dp
                        val shape = RoundedCornerShape(
                            topStart = topCorner,
                            topEnd = topCorner,
                            bottomStart = bottomCorner,
                            bottomEnd = bottomCorner
                        )
                        val (lvBg, lvFg) = levelColors(entry.level, cs)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = shape,
                            color = if (entry.level == LogLevel.ERROR) {
                                cs.errorContainer.copy(alpha = 0.28f)
                            } else {
                                cs.surfaceContainerLow
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = timeFmt.format(Date(entry.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp
                                        ),
                                        color = cs.onSurfaceVariant
                                    )
                                    Surface(shape = CircleShape, color = lvBg) {
                                        Text(
                                            text = entry.level.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = lvFg,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                    Surface(shape = CircleShape, color = cs.surfaceContainerHigh) {
                                        Text(
                                            text = entry.channel.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = entry.message,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 4. 底部操作栏：复制日志 / 导出 .txt
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrionActionButton(
                        text = "复制日志",
                        icon = Icons.Rounded.ContentCopy,
                        tonal = true,
                        onClick = onCopyLog,
                        modifier = Modifier.weight(1f)
                    )
                    OrionActionButton(
                        text = "导出 .txt",
                        icon = Icons.Rounded.FileDownload,
                        onClick = onExportLog,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LogFilterChip(
    label: String,
    selected: Boolean,
    accentError: Boolean = false,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val bg = when {
        selected && accentError -> cs.errorContainer
        selected -> cs.primaryContainer
        else -> cs.surfaceContainerHigh
    }
    val fg = when {
        selected && accentError -> cs.onErrorContainer
        selected -> cs.onPrimaryContainer
        accentError -> ExpressiveAccents.Danger
        else -> cs.onSurfaceVariant
    }
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = Modifier
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun levelColors(
    level: LogLevel,
    cs: androidx.compose.material3.ColorScheme
): Pair<Color, Color> = when (level) {
    LogLevel.ERROR -> cs.errorContainer to cs.onErrorContainer
    LogLevel.WARN -> ExpressiveAccents.Caution.copy(alpha = 0.2f) to ExpressiveAccents.Caution
    LogLevel.OK -> ExpressiveAccents.Safe.copy(alpha = 0.2f) to ExpressiveAccents.Safe
    LogLevel.INFO -> cs.primaryContainer.copy(alpha = 0.7f) to cs.onPrimaryContainer
}
