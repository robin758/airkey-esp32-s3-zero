package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.ClipboardImageHelper
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.ReceivedClipboardItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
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
    onSaveImageToGallery: (ReceivedClipboardItem) -> Unit = {},
    onStartVisionAiRelay: (List<ReceivedClipboardItem>) -> Unit = {},
    onDeleteItem: (ReceivedClipboardItem) -> Unit,
    onInspectItem: (ReceivedClipboardItem) -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val timeFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }
    val rxProgress by PcClipboardStore.receiveProgress.collectAsState()

    val imageItems = remember(items) { items.filter { it.isImage } }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedImageIds by remember { mutableStateOf<List<Long>>(emptyList()) }

    // 列表变动时剔除已删除图片 ID；若无图片则自动退出多选模式
    LaunchedEffect(imageItems) {
        val validIds = imageItems.map { it.id }.toSet()
        selectedImageIds = selectedImageIds.filter { it in validIds }
        if (imageItems.isEmpty()) {
            multiSelectMode = false
        }
    }

    fun toggleImageSelection(item: ReceivedClipboardItem) {
        if (!item.isImage) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedImageIds = if (item.id in selectedImageIds) {
            selectedImageIds - item.id
        } else {
            selectedImageIds + item.id
        }
    }

    val selectedImagesOrdered = remember(selectedImageIds, imageItems) {
        val byId = imageItems.associateBy { it.id }
        selectedImageIds.mapNotNull { byId[it] }
    }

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
                        text = when {
                            items.isEmpty() -> "电脑回传的文字与截图图片都会自动收录在这里"
                            imageItems.isNotEmpty() -> "共收录 ${items.size} 条（含 ${imageItems.size} 张图，长按图片可多选识图）"
                            else -> "共收录 ${items.size} 条（最多保留最近 20 条）"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (imageItems.isNotEmpty()) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (multiSelectMode) {
                                multiSelectMode = false
                                selectedImageIds = emptyList()
                            } else {
                                multiSelectMode = true
                                selectedImageIds = listOf(imageItems.first().id)
                            }
                        },
                        shape = CircleShape,
                        color = if (multiSelectMode) cs.primary else cs.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (multiSelectMode) AirkeyIcons.Close else AirkeyIcons.AutoAwesome,
                                contentDescription = null,
                                tint = if (multiSelectMode) cs.onPrimary else cs.onSecondaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (multiSelectMode) "取消选择" else "多选识图",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (multiSelectMode) cs.onPrimary else cs.onSecondaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                }
                if (items.isNotEmpty() && !multiSelectMode) {
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearAll()
                        },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(AirkeyIcons.DeleteSweep, contentDescription = "清空历史")
                    }
                }
            }
        }

        // 1.5 多选图片 AI 识图快捷操作条
        if (multiSelectMode) {
            item(key = "multi_select_bar") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = cs.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.2.dp, cs.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AirkeyIcons.AutoAwesome,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedImagesOrdered.isEmpty()) {
                                    "点击下方图片卡片勾选（按勾选顺序发送）"
                                } else {
                                    "已选 ${selectedImagesOrdered.size} / ${imageItems.size} 张图片"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedImageIds = if (selectedImageIds.size == imageItems.size) {
                                        emptyList()
                                    } else {
                                        imageItems.map { it.id }
                                    }
                                },
                                shape = CircleShape,
                                color = cs.surfaceContainerLowest.copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = if (selectedImageIds.size == imageItems.size) "全不选" else "全选图片",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        OrionActionButton(
                            text = if (selectedImagesOrdered.isEmpty()) {
                                "请先勾选至少 1 张图片"
                            } else {
                                "发给手机 AI 识图提取（${selectedImagesOrdered.size} 张）"
                            },
                            icon = AirkeyIcons.AutoAwesome,
                            enabled = selectedImagesOrdered.isNotEmpty(),
                            onClick = {
                                val chosen = selectedImagesOrdered
                                multiSelectMode = false
                                selectedImageIds = emptyList()
                                onStartVisionAiRelay(chosen)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 2. 双向通道实时状态横幅
        item {
            val (bannerIcon, bannerAccent, bannerTitle, bannerSub) = when {
                boardState.clipboardSubscribed -> QuadInboxBanner(
                    AirkeyIcons.SyncAlt,
                    ExpressiveAccents.Safe,
                    if (autoCopyEnabled) "双向通道就绪 · 自动写入手机剪贴板" else "双向通道就绪 · 仅存入收件箱",
                    "Windows 按 Ctrl+Alt+C · macOS 按 Control+Option+C 即刻传文字或高清截图"
                )
                !receiveEnabled -> QuadInboxBanner(
                    AirkeyIcons.LinkOff,
                    ExpressiveAccents.Caution,
                    "双向接收已关闭（BLE 0x1237 已退订）",
                    "当前处于纯单向键盘模式，可前往设置随时重新开启"
                )
                boardState.connected -> QuadInboxBanner(
                    AirkeyIcons.LinkOff,
                    cs.secondary,
                    "当前固件未提供双向剪贴板通道",
                    "已连接纯单向固件，刷入 bidirectional_hid 固件即可开启电脑回传"
                )
                else -> QuadInboxBanner(
                    AirkeyIcons.SyncAlt,
                    cs.primary,
                    "等待连接双向 ESP32-S3-Zero",
                    "连接开发板后即可接收电脑端发送的文字或高清图片"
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
                            Icon(AirkeyIcons.Settings, contentDescription = "前往设置")
                        }
                    }
                }
            }
        }

        // 2.5 长文本 / 高清图片分卷接收实时进度条
        val activeRx = rxProgress
        if (activeRx != null && activeRx.totalWireBytes > 0) {
            item(key = "rx_progress") {
                val frac = (activeRx.receivedBytes.toFloat() / activeRx.totalWireBytes.toFloat()).coerceIn(0f, 1f)
                val pct = (frac * 100f).toInt()
                val recvKb = (activeRx.receivedBytes + 512) / 1024
                val totalKb = (activeRx.totalWireBytes + 512) / 1024
                val titleLabel = when {
                    activeRx.isImage && activeRx.imagePartTotal > 1 ->
                        "正在接收电脑高清图片（第 ${(activeRx.imagePartIndex + 1).coerceAtMost(activeRx.imagePartTotal)}/${activeRx.imagePartTotal} 卷）"
                    activeRx.isImage -> "正在接收电脑高清图片"
                    activeRx.compressed -> "正在接收电脑长文本（压缩传输）"
                    else -> "正在接收电脑剪贴板"
                }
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
                                text = titleLabel,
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

        // 3. 空状态 vs 历史记录列表
        if (items.isEmpty()) {
            item {
                OrionEmptyState(
                    icon = AirkeyIcons.Inbox,
                    title = "还没有收到电脑剪贴板",
                    body = "在电脑运行双向剪贴板助手，复制文字或截图后按 Ctrl+Alt+C（Mac 按 Control+Option+C）即可同步到这里"
                )
            }
        } else {
            // 最新一条高亮卡片
            val latest = items.first()
            val latestOrder = selectedImageIds.indexOf(latest.id).let { if (it >= 0) it + 1 else null }
            item(key = "hero_${latest.id}") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .combinedClickable(
                            onClick = {
                                if (multiSelectMode && latest.isImage) {
                                    toggleImageSelection(latest)
                                } else {
                                    onInspectItem(latest)
                                }
                            },
                            onLongClick = {
                                if (latest.isImage) {
                                    multiSelectMode = true
                                    toggleImageSelection(latest)
                                }
                            }
                        ),
                    shape = RoundedCornerShape(28.dp),
                    color = if (latestOrder != null) cs.primaryContainer.copy(alpha = 0.85f) else cs.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (latestOrder != null) 2.dp else 1.dp,
                        color = if (latestOrder != null) cs.primary else cs.primary.copy(alpha = 0.25f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (multiSelectMode && latest.isImage) {
                                SelectionOrderBadge(orderNumber = latestOrder)
                                Spacer(Modifier.width(8.dp))
                            }
                            Surface(
                                shape = CircleShape,
                                color = cs.primary
                            ) {
                                Text(
                                    text = if (latest.isImage) "最新图片" else "最新一条",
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
                                text = if (latest.isImage) {
                                    formatImageMeta(latest)
                                } else {
                                    "${latest.text.length} 字"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onPrimaryContainer
                            )
                        }

                        if (latest.isImage) {
                            InboxImageThumbnail(
                                item = latest,
                                maxEdgePx = 1024,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            if (!multiSelectMode) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OrionActionButton(
                                        text = "AI 识图",
                                        icon = AirkeyIcons.AutoAwesome,
                                        onClick = { onStartVisionAiRelay(listOf(latest)) },
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    OrionActionButton(
                                        text = "复制图片",
                                        icon = AirkeyIcons.ContentCopy,
                                        tonal = true,
                                        onClick = { onCopyItem(latest) },
                                        modifier = Modifier.weight(0.95f)
                                    )
                                }
                            }
                        } else {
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
                                    icon = AirkeyIcons.ContentCopy,
                                    onClick = { onCopyItem(latest) },
                                    modifier = Modifier.weight(1f)
                                )
                                OrionActionButton(
                                    text = if (minimalMode) "填入输入" else "存为新块",
                                    icon = AirkeyIcons.EditNote,
                                    tonal = true,
                                    onClick = { onFillItem(latest) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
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
                    val selOrder = selectedImageIds.indexOf(item.id).let { if (it >= 0) it + 1 else null }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .combinedClickable(
                                onClick = {
                                    if (multiSelectMode && item.isImage) {
                                        toggleImageSelection(item)
                                    } else {
                                        onInspectItem(item)
                                    }
                                },
                                onLongClick = {
                                    if (item.isImage) {
                                        multiSelectMode = true
                                        toggleImageSelection(item)
                                    }
                                }
                            ),
                        shape = cardShape,
                        color = if (selOrder != null) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerLow,
                        border = if (selOrder != null) BorderStroke(1.5.dp, cs.primary) else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (multiSelectMode && item.isImage) {
                                    SelectionOrderBadge(orderNumber = selOrder)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = formatClipTime(item.timestampMs, timeFormat),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (item.isImage) formatImageMeta(item) else "${item.text.length} 字",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Spacer(Modifier.weight(1f))
                                if (!multiSelectMode) {
                                    if (item.isImage) {
                                        CompactPillAction("识图", AirkeyIcons.AutoAwesome) { onStartVisionAiRelay(listOf(item)) }
                                        Spacer(Modifier.width(6.dp))
                                        CompactPillAction("存相册", AirkeyIcons.FileDownload) { onSaveImageToGallery(item) }
                                    } else {
                                        CompactPillAction("复制", AirkeyIcons.ContentCopy) { onCopyItem(item) }
                                        Spacer(Modifier.width(6.dp))
                                        CompactPillAction(if (minimalMode) "填入" else "存新块", AirkeyIcons.EditNote) { onFillItem(item) }
                                    }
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
                                            imageVector = AirkeyIcons.DeleteOutline,
                                            contentDescription = "删除",
                                            tint = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            if (item.isImage) {
                                InboxImageThumbnail(
                                    item = item,
                                    maxEdgePx = 720,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(144.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            } else {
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
}

@Composable
private fun SelectionOrderBadge(orderNumber: Int?) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (orderNumber != null) cs.primary else cs.surfaceContainerHighest,
        border = BorderStroke(1.5.dp, if (orderNumber != null) cs.primary else cs.outline),
        modifier = Modifier.size(24.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (orderNumber != null) {
                Text(
                    text = orderNumber.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onPrimary
                )
            }
        }
    }
}

private fun formatImageMeta(item: ReceivedClipboardItem): String {
    val sz = ClipboardImageHelper.formatSizeKb(item.byteCount)
    return if (item.imageWidth > 0 && item.imageHeight > 0) {
        "${item.imageWidth}×${item.imageHeight} · $sz"
    } else {
        "图片 · $sz"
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
