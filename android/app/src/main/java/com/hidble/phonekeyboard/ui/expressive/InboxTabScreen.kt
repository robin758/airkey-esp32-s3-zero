package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.ReceivedClipboardItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InboxTabScreen(
    boardState: BoardLinkSnapshot,
    minimalMode: Boolean,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    items: List<ReceivedClipboardItem>,
    lastError: String?,
    bottomPadding: PaddingValues,
    onCopyItem: (ReceivedClipboardItem) -> Unit,
    onFillItem: (ReceivedClipboardItem) -> Unit,
    onDeleteItem: (ReceivedClipboardItem) -> Unit,
    onInspectItem: (ReceivedClipboardItem) -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val timeFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }
    val rxProgress by PcClipboardStore.receiveProgress.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 顶部大标题栏
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "剪贴板收件箱",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onSurface
                    )
                    Text(
                        text = if (items.isEmpty()) "电脑回传的文字会自动收录在这里" else "共收录 ${items.size} 条（最多保留最近 20 条）",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (items.isNotEmpty()) {
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearAll()
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空历史")
                    }
                }
            }
        }

        // 2. 双向通道实时状态横幅
        item {
            val (bannerIcon, bannerAccent, bannerTitle, bannerSub) = when {
                boardState.clipboardSubscribed -> QuadInboxBanner(
                    Icons.Rounded.SyncAlt,
                    ExpressiveAccents.Safe,
                    if (autoCopyEnabled) "双向通道就绪 · 自动写入手机剪贴板" else "双向通道就绪 · 仅存入收件箱",
                    "Windows 按 Ctrl+Alt+C · macOS 按 Control+Option+C 即刻传至手机"
                )
                !receiveEnabled -> QuadInboxBanner(
                    Icons.Rounded.LinkOff,
                    ExpressiveAccents.Caution,
                    "双向接收已关闭（BLE 0x1237 已退订）",
                    "当前处于纯单向键盘模式，可前往设置随时重新开启"
                )
                boardState.connected -> QuadInboxBanner(
                    Icons.Rounded.LinkOff,
                    cs.secondary,
                    "当前固件未提供双向剪贴板通道",
                    "已连接纯单向固件，刷入 bidirectional_hid 固件即可开启电脑回传"
                )
                else -> QuadInboxBanner(
                    Icons.Rounded.SyncAlt,
                    cs.primary,
                    "等待连接双向 ESP32-S3-Zero",
                    "连接开发板后即可接收电脑端发送的剪贴板内容"
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrionTonalIcon(
                        icon = bannerIcon,
                        accent = bannerAccent,
                        shape = ExpressiveShapes.Flower,
                        size = 42.dp,
                        iconSize = 20.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = bannerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = lastError ?: bannerSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lastError != null) cs.error else cs.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (!receiveEnabled) {
                        Spacer(Modifier.width(8.dp))
                        FilledTonalIconButton(
                            onClick = onOpenSettings,
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "前往设置")
                        }
                    }
                }
            }
        }

        // 2.5 大文本接收实时进度条
        val activeRx = rxProgress
        if (activeRx != null && activeRx.totalWireBytes > 0) {
            item(key = "rx_progress") {
                val frac = (activeRx.receivedBytes.toFloat() / activeRx.totalWireBytes.toFloat()).coerceIn(0f, 1f)
                val pct = (frac * 100f).toInt()
                val recvKb = (activeRx.receivedBytes + 512) / 1024
                val totalKb = (activeRx.totalWireBytes + 512) / 1024
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (activeRx.compressed) "正在接收电脑长文本（压缩传输）" else "正在接收电脑剪贴板",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$pct% · ${recvKb}/${totalKb} KB",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSecondaryContainer
                            )
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }

        // 3. 空状态 vs 历史记录列表（Orion 28dp/4dp 分段圆角卡片）
        if (items.isEmpty()) {
            item {
                OrionEmptyState(
                    icon = Icons.Rounded.Inbox,
                    title = "还没有收到电脑剪贴板",
                    body = "在电脑运行单文件脚本，选中文字按 Ctrl+Alt+C（Mac 按 Control+Option+C）即可同步到这里"
                )
            }
        } else {
            // 最新一条高亮卡片
            val latest = items.first()
            item(key = "hero_${latest.id}") {
                Surface(
                    onClick = { onInspectItem(latest) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = cs.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = cs.primary
                            ) {
                                Text(
                                    text = "最新一条",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatClipTime(latest.timestampMs, timeFormat),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${latest.text.length} 字",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onPrimaryContainer
                            )
                        }

                        val latestPreview = remember(latest.id) {
                            if (latest.text.length > 400) latest.text.take(400) + "…" else latest.text
                        }
                        Text(
                            text = latestPreview,
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(cs.surfaceContainerLowest.copy(alpha = 0.9f))
                                .padding(12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OrionActionButton(
                                text = "复制",
                                icon = Icons.Rounded.ContentCopy,
                                onClick = { onCopyItem(latest) },
                                modifier = Modifier.weight(1f)
                            )
                            OrionActionButton(
                                text = if (minimalMode) "填入输入" else "存为新块",
                                icon = Icons.Rounded.EditNote,
                                tonal = true,
                                onClick = { onFillItem(latest) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (items.size > 1) {
                item {
                    Text(
                        text = "历史记录",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                    )
                }

                val rest = items.drop(1)
                itemsIndexed(rest, key = { _, it -> it.id }) { index, item ->
                    val cardShape = segmentedCardShape(index, rest.lastIndex, outerCorner = 26.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable { onInspectItem(item) },
                        shape = cardShape,
                        color = cs.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatClipTime(item.timestampMs, timeFormat),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${item.text.length} 字",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Spacer(Modifier.weight(1f))
                                CompactPillAction("复制", Icons.Rounded.ContentCopy) { onCopyItem(item) }
                                Spacer(Modifier.width(6.dp))
                                CompactPillAction(if (minimalMode) "填入" else "存新块", Icons.Rounded.EditNote) { onFillItem(item) }
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDeleteItem(item)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除",
                                        tint = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            val itemPreview = remember(item.id) {
                                if (item.text.length > 240) item.text.take(240) + "…" else item.text
                            }
                            Text(
                                text = itemPreview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPillAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = cs.primary, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
    }
}

private data class QuadInboxBanner(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: androidx.compose.ui.graphics.Color,
    val title: String,
    val subtitle: String
)

private fun formatClipTime(ts: Long, fmt: SimpleDateFormat): String =
    if (ts > 0L) fmt.format(Date(ts)) else "刚刚"
