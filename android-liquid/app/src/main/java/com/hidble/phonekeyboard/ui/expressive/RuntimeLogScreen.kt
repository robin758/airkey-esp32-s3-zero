package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hidble.phonekeyboard.LogChannel
import com.hidble.phonekeyboard.LogLevel
import com.hidble.phonekeyboard.LogStore
import com.hidble.phonekeyboard.RuntimeLogEntry
import com.hidble.phonekeyboard.ui.liquid.components.GlassDetailTopBar
import com.hidble.phonekeyboard.ui.liquid.components.GlassHazeTopBarContainer
import com.hidble.phonekeyboard.ui.liquid.foundation.AmbientThemeGlow
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassIconButton
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScreenBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.airkeyLayerBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FILTER_ALL = 0
private const val FILTER_ERRORS = 1
private const val FILTER_PHONE_BOARD = 2
private const val FILTER_BOARD_PC = 3

/**
 * 本次连接运行诊断日志全屏页（纯内存上限 300 条，新发起连接时自动清空上一轮）。
 * 采用 M3 分段筛选条 + 单层紧凑等宽元信息行（去双胶囊并修复浅色对比度）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val isLight = cs.isLightSurface
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val hazeState = rememberHazeState()
    val screenBackdrop = rememberAirkeyBackdrop(cs.background)
    val glassEnabled = LocalLiquidGlassEnabled.current
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val atTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 8
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }
    var filter by remember { mutableIntStateOf(FILTER_ALL) }

    val errCount = remember(entries) { entries.count { it.level == LogLevel.ERROR || it.level == LogLevel.WARN } }
    val displayList = remember(entries, filter) {
        val base = when (filter) {
            FILTER_ERRORS -> entries.filter { it.level == LogLevel.ERROR || it.level == LogLevel.WARN }
            FILTER_PHONE_BOARD -> entries.filter { it.channel == LogChannel.PHONE_BOARD }
            FILTER_BOARD_PC -> entries.filter { it.channel == LogChannel.BOARD_PC }
            else -> entries
        }
        base.asReversed()
    }
    val topSpacerDp = with(density) { topBarHeightPx.toDp() }
    val filterOptions = listOf(
        FILTER_ALL to "全部",
        FILTER_ERRORS to if (errCount > 0) "异常($errCount)" else "异常",
        FILTER_PHONE_BOARD to "手机↔板",
        FILTER_BOARD_PC to "板↔电脑"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AmbientThemeGlow(
                    tint = if (errCount > 0) cs.error else cs.primary,
                    modifier = Modifier.graphicsLayer {
                        val scrollPx = if (listState.firstVisibleItemIndex == 0) {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        } else {
                            size.height
                        }
                        translationY = -scrollPx.coerceAtMost(size.height)
                    }
                )

                // 3. 日志正文列表（2dp 分段列表 + 等宽内联元信息，去双胶囊并修正浅色模式对比度）
                if (displayList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                            .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(screenBackdrop) else Modifier)
                            .padding(top = if (topBarHeightPx > 0) topSpacerDp else 130.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OrionEmptyState(
                            icon = AirkeyIcons.Article,
                            title = if (entries.isEmpty()) "本次尚无连接日志" else "当前筛选下暂无记录",
                            body = if (entries.isEmpty()) {
                                "发起蓝牙连接、插拔 USB 或发送文字后，双链路事件与报错会自动记录在这里"
                            } else {
                                "可切换上方筛选查看全部运行记录"
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                            .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(screenBackdrop) else Modifier),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (topBarHeightPx > 0) topSpacerDp + 6.dp else 134.dp,
                            bottom = 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                    itemsIndexed(displayList, key = { _, e -> e.id }) { index, entry ->
                        val shape = segmentedCardShape(index, displayList.lastIndex, outerCorner = 22.dp, innerCorner = 4.dp)
                        val lvColor = levelTextColor(entry.level, cs, isLight)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = shape,
                            color = if (entry.level == LogLevel.ERROR) {
                                cs.errorContainer.copy(alpha = 0.28f)
                            } else {
                                cs.surfaceContainerLowest
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                    Text(
                                        text = entry.level.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = lvColor
                                    )
                                    Text(
                                        text = "· ${entry.channel.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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

                // 顶部悬浮 Haze 2.2 毛玻璃顶栏 + 分段筛选条
                GlassHazeTopBarContainer(
                    hazeState = hazeState,
                    atTop = atTop,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarHeightPx = it.height }
                ) {
                    CompositionLocalProvider(
                        LocalScreenBackdrop provides if (glassEnabled) screenBackdrop else null
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            GlassDetailTopBar(
                                title = "运行日志",
                                subtitle = "${entries.size} / ${LogStore.MAX_ENTRIES} 条 · 下次连接自动清空 · 不含病历正文",
                                onBack = onBack
                            ) {
                                if (entries.isNotEmpty()) {
                                    Spacer(Modifier.width(6.dp))
                                    LiquidGlassIconButton(
                                        icon = AirkeyIcons.DeleteSweep,
                                        contentDescription = "清空日志",
                                        onClick = onClearLog
                                    )
                                }
                            }
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                            ) {
                                filterOptions.forEachIndexed { idx, (key, label) ->
                                    SegmentedButton(
                                        selected = filter == key,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            filter = key
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = filterOptions.size),
                                        icon = {},
                                        label = {
                                            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. 底部操作栏（顶部发丝分割线，空日志时自动禁用）
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cs.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrionActionButton(
                        text = "复制日志",
                        icon = AirkeyIcons.ContentCopy,
                        tonal = true,
                        enabled = entries.isNotEmpty(),
                        onClick = onCopyLog,
                        modifier = Modifier.weight(1f)
                    )
                    OrionActionButton(
                        text = "导出 .txt",
                        icon = AirkeyIcons.FileDownload,
                        enabled = entries.isNotEmpty(),
                        onClick = onExportLog,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        }
    }
}

private fun levelTextColor(
    level: LogLevel,
    cs: androidx.compose.material3.ColorScheme,
    isLight: Boolean
): Color = when (level) {
    LogLevel.ERROR -> cs.error
    LogLevel.WARN -> ExpressiveAccents.cautionText(isLight)
    LogLevel.OK -> ExpressiveAccents.safeText(isLight)
    LogLevel.INFO -> cs.primary
}
