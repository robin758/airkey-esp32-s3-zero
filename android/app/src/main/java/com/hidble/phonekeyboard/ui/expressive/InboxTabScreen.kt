package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.ClipboardImageHelper
import com.hidble.phonekeyboard.InboxDateSection
import com.hidble.phonekeyboard.InboxFilter
import com.hidble.phonekeyboard.InboxGrouping
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.ReceivedClipboardItem
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val IMG_KEY_PREFIX = "img_"

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    onStartVisionAiRelay: (List<ReceivedClipboardItem>) -> Unit = {},
    onExportImagesToGallery: (
        List<ReceivedClipboardItem>,
        onProgress: (Int, Int) -> Unit,
        onDone: () -> Unit
    ) -> Unit = { _, _, done -> done() },
    onExportImagesToZip: (
        List<ReceivedClipboardItem>,
        onProgress: (Int, Int) -> Unit,
        onDone: () -> Unit
    ) -> Unit = { _, _, done -> done() },
    onShareImages: (List<ReceivedClipboardItem>) -> Unit = {},
    onCopyMergedText: (String) -> Unit = {},
    onFillMergedText: (String) -> Unit = {},
    onDeleteItem: (ReceivedClipboardItem) -> Unit,
    onDeleteItems: (List<ReceivedClipboardItem>) -> Unit = {},
    onCleanOlderImages: (Int) -> Unit = {},
    onInspectItem: (ReceivedClipboardItem) -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val timeOnlyFormat = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val rxProgress by PcClipboardStore.receiveProgress.collectAsState()

    var activeFilter by remember { mutableStateOf(InboxFilter.ALL) }
    var gridCols by remember { mutableIntStateOf(PcClipboardStore.getInboxGridColumns(context)) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showCleanupMenu by remember { mutableStateOf(false) }
    var batchExportProgress by remember { mutableStateOf<Pair<String, Pair<Int, Int>>?>(null) }

    BackHandler(enabled = multiSelectMode) {
        multiSelectMode = false
        selectedIds = emptyList()
    }

    val stats = remember(items) { InboxGrouping.computeStorageStats(items) }
    val sections = remember(items, activeFilter) {
        InboxGrouping.groupByDate(items, filter = activeFilter)
    }
    val visibleItemIds = remember(sections) {
        sections.flatMap { it.allIds }
    }
    val visibleImageIds = remember(sections) {
        sections.flatMap { sec -> sec.images.map { it.id } }
    }

    // 列表变动时剔除已删除 ID；列表清空则自动退出多选模式
    LaunchedEffect(items) {
        val validIds = items.mapTo(HashSet(items.size)) { it.id }
        val filtered = selectedIds.filter { it in validIds }
        if (filtered.size != selectedIds.size) {
            selectedIds = filtered
        }
        if (items.isEmpty()) {
            multiSelectMode = false
            showBatchDeleteConfirm = false
        }
    }

    fun toggleItemSelection(item: ReceivedClipboardItem) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedIds = if (item.id in selectedIds) {
            selectedIds - item.id
        } else {
            selectedIds + item.id
        }
    }

    fun toggleSectionSelection(section: InboxDateSection) {
        val secIds = section.allIds
        if (secIds.isEmpty()) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val selSet = selectedIds.toSet()
        val allInSec = secIds.all { it in selSet }
        selectedIds = if (allInSec) {
            val drop = secIds.toSet()
            selectedIds.filterNot { it in drop }
        } else {
            selectedIds + secIds.filterNot { it in selSet }
        }
    }

    val selectedItemsOrdered = remember(selectedIds, items) {
        val byId = items.associateBy { it.id }
        selectedIds.mapNotNull { byId[it] }
    }
    val selectedImagesOrdered = remember(selectedItemsOrdered) {
        selectedItemsOrdered.filter { it.isImage }
    }
    val selectedTextsOrdered = remember(selectedItemsOrdered) {
        selectedItemsOrdered.filter { !it.isImage }
    }
    val selectedOrderMap = remember(selectedIds) {
        val m = HashMap<Long, Int>(selectedIds.size)
        selectedIds.forEachIndexed { idx, id -> m[id] = idx + 1 }
        m
    }

    // 批量删除二次确认
    if (showBatchDeleteConfirm && selectedItemsOrdered.isNotEmpty()) {
        OrionConfirmDialog(
            title = "批量删除记录",
            message = "确定要删除已勾选的 ${selectedItemsOrdered.size} 条记录" +
                (if (selectedImagesOrdered.isNotEmpty()) "（含 ${selectedImagesOrdered.size} 张原图）" else "") +
                "吗？删除后无法恢复。",
            confirmLabel = "删除 (${selectedItemsOrdered.size})",
            dangerConfirm = true,
            onConfirm = {
                val chosen = selectedItemsOrdered
                showBatchDeleteConfirm = false
                multiSelectMode = false
                selectedIds = emptyList()
                onDeleteItems(chosen)
            },
            onDismiss = { showBatchDeleteConfirm = false }
        )
    }

    // 空间管理与清理菜单（保留最近 30 天 / 清空全部）
    if (showCleanupMenu) {
        InboxCleanupDialog(
            stats = stats,
            onClean30Days = {
                showCleanupMenu = false
                onCleanOlderImages(30)
            },
            onClearAll = {
                showCleanupMenu = false
                onClearAll()
            },
            onDismiss = { showCleanupMenu = false }
        )
    }

    val gridState = rememberLazyGridState()
    var autoScrollDelta by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(autoScrollDelta) {
        if (autoScrollDelta != 0f) {
            while (true) {
                gridState.scrollBy(autoScrollDelta)
                delay(16L)
            }
        }
    }

    val latestSelectedIds by rememberUpdatedState(selectedIds)
    val latestVisibleImageIds by rememberUpdatedState(visibleImageIds)
    val horizontalPadPx = with(density) { 12.dp.toPx() }
    val edgeThresholdPx = with(density) { 56.dp.toPx() }
    val maxAutoScrollPx = with(density) { 14.dp.toPx() }

    val baseBottom = bottomPadding.calculateBottomPadding()
    val gridBottomPad = if (multiSelectMode) baseBottom + 132.dp else baseBottom + 20.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(gridCols),
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(horizontalPadPx, edgeThresholdPx) {
                    var anchorIdx = -1
                    var dragAdding = true
                    var baselineIds: List<Long> = emptyList()
                    var lastHitIdx = -1

                    fun findImageIndexAt(pos: Offset): Int {
                        val imgId = hitTestGridImageId(gridState, pos, horizontalPadPx) ?: return -1
                        return latestVisibleImageIds.indexOf(imgId)
                    }

                    fun applyRange(targetIdx: Int) {
                        if (anchorIdx < 0 || targetIdx < 0 || targetIdx == lastHitIdx) return
                        val ids = latestVisibleImageIds
                        if (anchorIdx >= ids.size || targetIdx >= ids.size) return
                        lastHitIdx = targetIdx
                        val range = if (anchorIdx <= targetIdx) {
                            ids.subList(anchorIdx, targetIdx + 1)
                        } else {
                            ids.subList(targetIdx, anchorIdx + 1).asReversed()
                        }
                        val baseSet = baselineIds.toSet()
                        selectedIds = if (dragAdding) {
                            baselineIds + range.filterNot { it in baseSet }
                        } else {
                            val drop = range.toSet()
                            baselineIds.filterNot { it in drop }
                        }
                    }

                    detectDragGesturesAfterLongPress(
                        onDragStart = { startOffset ->
                            val hitIdx = findImageIndexAt(startOffset)
                            if (hitIdx >= 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                multiSelectMode = true
                                val hitId = latestVisibleImageIds[hitIdx]
                                anchorIdx = hitIdx
                                lastHitIdx = -1
                                baselineIds = latestSelectedIds
                                dragAdding = hitId !in baselineIds
                                applyRange(hitIdx)
                            } else {
                                anchorIdx = -1
                            }
                        },
                        onDragEnd = {
                            anchorIdx = -1
                            lastHitIdx = -1
                            autoScrollDelta = 0f
                        },
                        onDragCancel = {
                            anchorIdx = -1
                            lastHitIdx = -1
                            autoScrollDelta = 0f
                        },
                        onDrag = { change, _ ->
                            if (anchorIdx < 0) return@detectDragGesturesAfterLongPress
                            change.consume()
                            val pos = change.position
                            val vpHeight = gridState.layoutInfo.viewportSize.height.toFloat()
                            autoScrollDelta = when {
                                pos.y < edgeThresholdPx -> {
                                    val factor = ((edgeThresholdPx - pos.y) / edgeThresholdPx).coerceIn(0f, 1f)
                                    -maxAutoScrollPx * factor
                                }
                                vpHeight > 0f && pos.y > vpHeight - edgeThresholdPx -> {
                                    val factor = ((pos.y - (vpHeight - edgeThresholdPx)) / edgeThresholdPx).coerceIn(0f, 1f)
                                    maxAutoScrollPx * factor
                                }
                                else -> 0f
                            }
                            val curIdx = findImageIndexAt(pos)
                            if (curIdx >= 0) {
                                applyRange(curIdx)
                            }
                        }
                    )
                },
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 12.dp,
                bottom = gridBottomPad
            ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. 顶部标题栏 / 多选上下文顶栏
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                if (multiSelectMode) {
                    val allVisibleSelected = visibleItemIds.isNotEmpty() &&
                        visibleItemIds.all { it in selectedOrderMap }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = cs.primaryContainer.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        multiSelectMode = false
                                        selectedIds = emptyList()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    AirkeyIcons.Close,
                                    contentDescription = "退出多选",
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedItemsOrdered.isEmpty()) {
                                        "长按滑选或点选项目"
                                    } else {
                                        "已选 ${selectedItemsOrdered.size} 项"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1
                                )
                                if (selectedItemsOrdered.isNotEmpty()) {
                                    val detail = buildString {
                                        if (selectedImagesOrdered.isNotEmpty()) append("${selectedImagesOrdered.size} 张图")
                                        if (selectedImagesOrdered.isNotEmpty() && selectedTextsOrdered.isNotEmpty()) append(" · ")
                                        if (selectedTextsOrdered.isNotEmpty()) append("${selectedTextsOrdered.size} 条文")
                                    }
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedIds = if (allVisibleSelected) {
                                        val drop = visibleItemIds.toSet()
                                        selectedIds.filterNot { it in drop }
                                    } else {
                                        val curSet = selectedIds.toSet()
                                        selectedIds + visibleItemIds.filterNot { it in curSet }
                                    }
                                },
                                shape = CircleShape,
                                color = cs.surfaceContainerLowest.copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = if (allVisibleSelected) "全不选" else "全选",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                } else {
                    var inboxMenuExpanded by remember { mutableStateOf(false) }
                    val isHealthy = boardState.clipboardSubscribed && lastError == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    text = "收件箱",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                if (isHealthy) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(ExpressiveAccents.Safe)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (autoCopyEnabled) "双向 · 自动复制" else "双向就绪",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = ExpressiveAccents.safeText(cs.isLightSurface),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    items.isEmpty() -> "电脑截图与文字按日收录，不限存图张数"
                                    stats.imageCount > 0 -> {
                                        val sz = ClipboardImageHelper.formatSizeBytes(stats.totalImageBytes)
                                        "${stats.totalCount} 条 · ${stats.imageCount} 图 ($sz) · 长按滑选"
                                    }
                                    else -> "${stats.textCount} 条文字 · 长按可多选"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        if (items.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        multiSelectMode = true
                                        selectedIds = emptyList()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.SelectAll,
                                    contentDescription = "多选",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            inboxMenuExpanded = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.MoreVert,
                                        contentDescription = "收件箱更多操作",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = inboxMenuExpanded,
                                    onDismissRequest = { inboxMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (gridCols == 3) "切换为 4 列密集视图" else "切换为 3 列大图视图") },
                                        leadingIcon = { Icon(AirkeyIcons.Image, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            inboxMenuExpanded = false
                                            val next = if (gridCols == 3) 4 else 3
                                            gridCols = next
                                            PcClipboardStore.setInboxGridColumns(context, next)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("空间清理") },
                                        leadingIcon = { Icon(AirkeyIcons.DeleteSweep, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            inboxMenuExpanded = false
                                            showCleanupMenu = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. 仅非就绪/异常态显示轻提示条（正常双向就绪态已静默并入顶栏绿点，零占屏）
            val isHealthyInbox = boardState.clipboardSubscribed && lastError == null
            if (!isHealthyInbox) {
                item(key = "status_strip", span = { GridItemSpan(maxLineSpan) }) {
                    CompactInboxStatusStrip(
                        boardState = boardState,
                        receiveEnabled = receiveEnabled,
                        lastError = lastError,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            // 2.5 接收进度条 / 批量导出进度条
            val activeRx = rxProgress
            if (activeRx != null && activeRx.totalWireBytes > 0) {
                item(key = "rx_progress", span = { GridItemSpan(maxLineSpan) }) {
                    val frac = (activeRx.receivedBytes.toFloat() / activeRx.totalWireBytes.toFloat()).coerceIn(0f, 1f)
                    val pct = (frac * 100f).toInt()
                    val recvKb = (activeRx.receivedBytes + 512) / 1024
                    val totalKb = (activeRx.totalWireBytes + 512) / 1024
                    val titleLabel = when {
                        activeRx.isImage && activeRx.imagePartTotal > 1 ->
                            "正在接收高清图片（第 ${(activeRx.imagePartIndex + 1).coerceAtMost(activeRx.imagePartTotal)}/${activeRx.imagePartTotal} 卷）"
                        activeRx.isImage -> "正在接收电脑高清图片"
                        activeRx.compressed -> "正在接收电脑长文本（压缩传输）"
                        else -> "正在接收电脑剪贴板"
                    }
                    InboxProgressBanner(
                        title = titleLabel,
                        trailing = "$pct% · ${recvKb}/${totalKb} KB",
                        progress = frac
                    )
                }
            }

            val activeExport = batchExportProgress
            if (activeExport != null) {
                item(key = "export_progress", span = { GridItemSpan(maxLineSpan) }) {
                    val (label, pair) = activeExport
                    val (done, total) = pair
                    val frac = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    InboxProgressBanner(
                        title = label,
                        trailing = "$done / $total",
                        progress = frac
                    )
                }
            }

            // 3. M3 一体分段筛选栏（全部 / 图片 / 文字，对齐患者档案页规范）
            if (items.isNotEmpty()) {
                item(key = "filter_bar", span = { GridItemSpan(maxLineSpan) }) {
                    val filterOptions = listOf(
                        InboxFilter.ALL to "全部",
                        InboxFilter.IMAGES to "图片 (${stats.imageCount})",
                        InboxFilter.TEXT to "文字 (${stats.textCount})"
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 4.dp)
                    ) {
                        filterOptions.forEachIndexed { idx, (filter, label) ->
                            SegmentedButton(
                                selected = activeFilter == filter,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeFilter = filter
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

            // 4. 空状态 vs 按日期平铺内容
            if (items.isEmpty()) {
                item(key = "empty_all", span = { GridItemSpan(maxLineSpan) }) {
                    Box(modifier = Modifier.padding(top = 12.dp)) {
                        OrionEmptyState(
                            icon = AirkeyIcons.Inbox,
                            title = "还没有收到电脑剪贴板",
                            body = "在电脑运行双向剪贴板助手，Win+Shift+S 截屏自动发图，或按 Ctrl+Alt+C（Mac 按 Control+Option+C）即可同步到这里"
                        )
                    }
                }
            } else if (sections.isEmpty()) {
                item(key = "empty_filtered", span = { GridItemSpan(maxLineSpan) }) {
                    Box(modifier = Modifier.padding(top = 16.dp)) {
                        OrionEmptyState(
                            icon = if (activeFilter == InboxFilter.IMAGES) AirkeyIcons.Image else AirkeyIcons.Article,
                            title = if (activeFilter == InboxFilter.IMAGES) "暂无图片记录" else "暂无文字记录",
                            body = "可切换上方分类胶囊查看全部收录内容"
                        )
                    }
                }
            } else {
                sections.forEach { section ->
                    // 日期分组标题（跨列，多选态支持一键选当天）
                    item(key = "hdr_${section.dayKey}", span = { GridItemSpan(maxLineSpan) }) {
                        val secIds = section.allIds
                        val allDaySelected = multiSelectMode &&
                            secIds.isNotEmpty() &&
                            secIds.all { it in selectedOrderMap }
                        InboxDateHeaderRow(
                            section = section,
                            multiSelectMode = multiSelectMode,
                            allDaySelected = allDaySelected,
                            onToggleDay = { toggleSectionSelection(section) }
                        )
                    }

                    // 当天照片 3/4 列紧凑正方形平铺
                    if (section.images.isNotEmpty()) {
                        items(
                            items = section.images,
                            key = { "$IMG_KEY_PREFIX${it.id}" }
                        ) { img ->
                            val selOrder = selectedOrderMap[img.id]
                            InboxPhotoGridTile(
                                item = img,
                                timeText = formatClipTime(img.timestampMs, timeOnlyFormat),
                                multiSelectMode = multiSelectMode,
                                orderNumber = selOrder,
                                onClick = {
                                    if (multiSelectMode) {
                                        toggleItemSelection(img)
                                    } else {
                                        onInspectItem(img)
                                    }
                                }
                            )
                        }
                    }

                    // 当天文字记录以紧凑双行跨列卡紧跟在照片网格下方
                    if (section.texts.isNotEmpty()) {
                        itemsIndexed(
                            items = section.texts,
                            key = { _, txtItem -> "txt_${txtItem.id}" },
                            span = { _, _ -> GridItemSpan(maxLineSpan) }
                        ) { txtIdx, txtItem ->
                            val selOrder = selectedOrderMap[txtItem.id]
                            val segShape = segmentedCardShape(
                                index = txtIdx,
                                lastIndex = section.texts.lastIndex,
                                outerCorner = 20.dp,
                                innerCorner = 4.dp
                            )
                            InboxCompactTextCard(
                                item = txtItem,
                                shape = segShape,
                                timeText = formatClipTime(txtItem.timestampMs, timeOnlyFormat),
                                minimalMode = minimalMode,
                                multiSelectMode = multiSelectMode,
                                orderNumber = selOrder,
                                onClick = {
                                    if (multiSelectMode) {
                                        toggleItemSelection(txtItem)
                                    } else {
                                        onInspectItem(txtItem)
                                    }
                                },
                                onLongClick = {
                                    multiSelectMode = true
                                    toggleItemSelection(txtItem)
                                },
                                onCopy = { onCopyItem(txtItem) },
                                onFill = { onFillItem(txtItem) },
                                onDelete = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDeleteItem(txtItem)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. 底部悬浮多选批量操作栏（单手大拇指直达：AI 识图 / 批量存相册 / 分享 / 打包 ZIP / 合并文字 / 批量删除）
        AnimatedVisibility(
            visible = multiSelectMode,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = baseBottom + 8.dp
                )
        ) {
            InboxMultiSelectBottomBar(
                totalSelected = selectedItemsOrdered.size,
                imageCount = selectedImagesOrdered.size,
                textCount = selectedTextsOrdered.size,
                minimalMode = minimalMode,
                isExporting = batchExportProgress != null,
                onVisionAi = {
                    val chosen = selectedImagesOrdered
                    multiSelectMode = false
                    selectedIds = emptyList()
                    onStartVisionAiRelay(chosen)
                },
                onExportGallery = {
                    val chosen = selectedImagesOrdered
                    if (chosen.isNotEmpty() && batchExportProgress == null) {
                        batchExportProgress = "正在导出到系统相册" to (0 to chosen.size)
                        onExportImagesToGallery(
                            chosen,
                            { done, total -> batchExportProgress = "正在导出到系统相册" to (done to total) },
                            {
                                batchExportProgress = null
                                multiSelectMode = false
                                selectedIds = emptyList()
                            }
                        )
                    }
                },
                onShareImages = {
                    val chosen = selectedImagesOrdered
                    if (chosen.isNotEmpty()) {
                        multiSelectMode = false
                        selectedIds = emptyList()
                        onShareImages(chosen)
                    }
                },
                onExportZip = {
                    val chosen = selectedImagesOrdered
                    if (chosen.isNotEmpty() && batchExportProgress == null) {
                        batchExportProgress = "正在打包 ZIP" to (0 to chosen.size)
                        onExportImagesToZip(
                            chosen,
                            { done, total -> batchExportProgress = "正在打包 ZIP" to (done to total) },
                            {
                                batchExportProgress = null
                                multiSelectMode = false
                                selectedIds = emptyList()
                            }
                        )
                    }
                },
                onMergeCopyText = {
                    val merged = InboxGrouping.mergeTextItems(selectedItemsOrdered)
                    if (merged.isNotEmpty()) {
                        multiSelectMode = false
                        selectedIds = emptyList()
                        onCopyMergedText(merged)
                    }
                },
                onMergeFillText = {
                    val merged = InboxGrouping.mergeTextItems(selectedItemsOrdered)
                    if (merged.isNotEmpty()) {
                        multiSelectMode = false
                        selectedIds = emptyList()
                        onFillMergedText(merged)
                    }
                },
                onDeleteSelected = {
                    if (selectedItemsOrdered.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showBatchDeleteConfirm = true
                    }
                }
            )
        }
    }
}

private fun hitTestGridImageId(
    gridState: LazyGridState,
    pointer: Offset,
    horizontalPadPx: Float
): Long? {
    val layoutInfo = gridState.layoutInfo
    val contentX = pointer.x - horizontalPadPx
    val contentY = pointer.y + layoutInfo.viewportStartOffset
    for (info in layoutInfo.visibleItemsInfo) {
        val key = info.key as? String ?: continue
        if (!key.startsWith(IMG_KEY_PREFIX)) continue
        val left = info.offset.x.toFloat()
        val top = info.offset.y.toFloat()
        val right = left + info.size.width.toFloat()
        val bottom = top + info.size.height.toFloat()
        if (contentX in left..right && contentY in top..bottom) {
            return key.removePrefix(IMG_KEY_PREFIX).toLongOrNull()
        }
    }
    return null
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactInboxStatusStrip(
    boardState: BoardLinkSnapshot,
    receiveEnabled: Boolean,
    lastError: String?,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val (bannerIcon, bannerAccent, bannerTitle, bannerSub) = when {
        !receiveEnabled -> QuadInboxBanner(
            AirkeyIcons.LinkOff,
            ExpressiveAccents.cautionText(cs.isLightSurface),
            "双向接收已关闭",
            "当前为单向键盘模式，点右侧可去设置开启"
        )
        boardState.connected && !boardState.clipboardSubscribed -> QuadInboxBanner(
            AirkeyIcons.LinkOff,
            cs.onSurfaceVariant,
            "当前固件未开启双向剪贴板通道",
            "刷入 bidirectional_hid 固件可开启电脑图文回传"
        )
        lastError != null -> QuadInboxBanner(
            AirkeyIcons.Warning,
            cs.error,
            "最近一次接收异常",
            lastError
        )
        else -> QuadInboxBanner(
            AirkeyIcons.SyncAlt,
            cs.onSurfaceVariant,
            "等待连接双向 ESP32-S3-Zero",
            "连接后自动收录电脑文字与高清截图"
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (lastError != null) cs.errorContainer.copy(alpha = 0.45f) else cs.surfaceContainerLowest
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = bannerIcon,
                contentDescription = null,
                tint = bannerAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = bannerTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bannerSub,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (lastError != null) cs.error else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!receiveEnabled) {
                Spacer(Modifier.width(6.dp))
                FilledTonalIconButton(onClick = onOpenSettings, shapes = IconButtonDefaults.shapes()) {
                    Icon(AirkeyIcons.Settings, contentDescription = "前往设置")
                }
            }
        }
    }
}

@Composable
private fun InboxProgressBanner(
    title: String,
    trailing: String,
    progress: Float
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.secondaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSecondaryContainer
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun InboxDateHeaderRow(
    section: InboxDateSection,
    multiSelectMode: Boolean,
    allDaySelected: Boolean,
    onToggleDay: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val countSummary = buildString {
        if (section.images.isNotEmpty()) append("${section.images.size} 张图")
        if (section.images.isNotEmpty() && section.texts.isNotEmpty()) append(" · ")
        if (section.texts.isNotEmpty()) append("${section.texts.size} 条文")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = section.label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = cs.onSurface
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = countSummary,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (multiSelectMode) {
            Surface(
                onClick = onToggleDay,
                shape = CircleShape,
                color = if (allDaySelected) cs.primary else cs.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (allDaySelected) cs.primary else cs.outlineVariant.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (allDaySelected) AirkeyIcons.Check else AirkeyIcons.SelectAll,
                        contentDescription = null,
                        tint = if (allDaySelected) cs.onPrimary else cs.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (allDaySelected) "已选当天" else "选当天",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (allDaySelected) cs.onPrimary else cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InboxPhotoGridTile(
    item: ReceivedClipboardItem,
    timeText: String,
    multiSelectMode: Boolean,
    orderNumber: Int?,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val selected = orderNumber != null
    val inset by animateDpAsState(targetValue = if (selected) 5.dp else 0.dp, label = "tile_inset")
    val shape = RoundedCornerShape(if (selected) 14.dp else 10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) cs.primaryContainer.copy(alpha = 0.65f) else cs.surfaceContainerHigh)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(inset)
                .clip(shape)
        ) {
            InboxImageThumbnail(
                item = item,
                maxEdgePx = 320,
                modifier = Modifier.fillMaxSize()
            )
            // 右下角极简时间角标
            if (!multiSelectMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.50f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        if (selected) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inset),
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(2.2.dp, cs.primary)
            ) {}
        }

        if (multiSelectMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                SelectionOrderBadge(orderNumber = orderNumber)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InboxCompactTextCard(
    item: ReceivedClipboardItem,
    shape: Shape,
    timeText: String,
    minimalMode: Boolean,
    multiSelectMode: Boolean,
    orderNumber: Int?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCopy: () -> Unit,
    onFill: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val selected = orderNumber != null
    val preview = remember(item.id) {
        val single = item.text.replace('\n', ' ').trim()
        if (single.length > 160) single.take(160) + "…" else single
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = if (selected) cs.primaryContainer.copy(alpha = 0.62f) else cs.surfaceContainerLowest,
        border = if (selected) BorderStroke(1.6.dp, cs.primary) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (multiSelectMode) {
                    SelectionOrderBadge(orderNumber = orderNumber)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(
                        AirkeyIcons.Article,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = "$timeText · ${item.text.length} 字",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                if (!multiSelectMode) {
                    CompactInlineIcon(AirkeyIcons.ContentCopy, "复制", cs.onSurfaceVariant, onCopy)
                    CompactInlineIcon(
                        AirkeyIcons.EditNote,
                        if (minimalMode) "填入输入" else "存为新块",
                        cs.onSurfaceVariant,
                        onFill
                    )
                    CompactInlineIcon(AirkeyIcons.DeleteOutline, "删除", cs.onSurfaceVariant, onDelete)
                }
            }
            Text(
                text = preview,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactInlineIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun InboxMultiSelectBottomBar(
    totalSelected: Int,
    imageCount: Int,
    textCount: Int,
    minimalMode: Boolean,
    isExporting: Boolean,
    onVisionAi: () -> Unit,
    onExportGallery: () -> Unit,
    onShareImages: () -> Unit,
    onExportZip: () -> Unit,
    onMergeCopyText: () -> Unit,
    onMergeFillText: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val hasAny = totalSelected > 0 && !isExporting
    var moreExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = cs.surfaceContainerHigh,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (imageCount > 0) {
                BottomDockActionPill(
                    label = "AI 识图 ($imageCount)",
                    icon = AirkeyIcons.AutoAwesome,
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                    enabled = hasAny,
                    modifier = Modifier.weight(1.25f),
                    onClick = onVisionAi
                )
                BottomDockActionPill(
                    label = "存相册",
                    icon = AirkeyIcons.FileDownload,
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    enabled = hasAny,
                    modifier = Modifier.weight(0.95f),
                    onClick = onExportGallery
                )
                Box {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLowest)
                            .clickable(enabled = hasAny) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                moreExpanded = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.MoreVert,
                            contentDescription = "更多批量操作",
                            tint = if (hasAny) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = moreExpanded,
                        onDismissRequest = { moreExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("系统分享图片") },
                            leadingIcon = { Icon(AirkeyIcons.Share, null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                moreExpanded = false
                                onShareImages()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("打包导出 ZIP") },
                            leadingIcon = { Icon(AirkeyIcons.FolderShared, null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                moreExpanded = false
                                onExportZip()
                            }
                        )
                        if (textCount > 0) {
                            DropdownMenuItem(
                                text = { Text("合并复制文字 ($textCount)") },
                                leadingIcon = { Icon(AirkeyIcons.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    moreExpanded = false
                                    onMergeCopyText()
                                }
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(cs.errorContainer)
                        .clickable(enabled = hasAny) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDeleteSelected()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AirkeyIcons.DeleteOutline,
                        contentDescription = "删除已选 ($totalSelected)",
                        tint = if (hasAny) cs.onErrorContainer else cs.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            } else {
                BottomDockActionPill(
                    label = "合并复制",
                    icon = AirkeyIcons.ContentCopy,
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                    enabled = hasAny && textCount > 0,
                    modifier = Modifier.weight(1f),
                    onClick = onMergeCopyText
                )
                BottomDockActionPill(
                    label = if (minimalMode) "合并填入" else "合并存块",
                    icon = AirkeyIcons.EditNote,
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    enabled = hasAny && textCount > 0,
                    modifier = Modifier.weight(1f),
                    onClick = onMergeFillText
                )
                BottomDockActionPill(
                    label = if (totalSelected > 0) "删除($totalSelected)" else "删除",
                    icon = AirkeyIcons.DeleteOutline,
                    containerColor = cs.errorContainer,
                    contentColor = cs.onErrorContainer,
                    enabled = hasAny,
                    modifier = Modifier.weight(0.95f),
                    onClick = onDeleteSelected
                )
            }
        }
    }
}

@Composable
private fun BottomDockActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = {
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) containerColor else cs.surfaceContainerHighest.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) contentColor else cs.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) contentColor else cs.onSurfaceVariant.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InboxCleanupDialog(
    stats: com.hidble.phonekeyboard.InboxStorageStats,
    onClean30Days: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sizeText = ClipboardImageHelper.formatSizeBytes(stats.totalImageBytes)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("收件箱空间管理", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "当前收录 ${stats.totalCount} 条（${stats.imageCount} 张图，共占用 $sizeText；${stats.textCount} 条文字）。图片已解除自动淘汰上限，你可随时按需手动清理：",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                if (stats.imageCount > 0) {
                    Surface(
                        onClick = onClean30Days,
                        shape = RoundedCornerShape(14.dp),
                        color = cs.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.DateRange, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "清理 30 天前的旧图片",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSecondaryContainer
                                )
                                Text(
                                    "保留近 30 天图片与全部文字记录",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
                Surface(
                    onClick = onClearAll,
                    shape = RoundedCornerShape(14.dp),
                    color = cs.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AirkeyIcons.DeleteSweep, null, tint = cs.onErrorContainer, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "清空全部收件箱",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onErrorContainer
                            )
                            Text(
                                "删除全部图片与文字记录",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onErrorContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
private fun SelectionOrderBadge(orderNumber: Int?) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (orderNumber != null) cs.primary else Color.Black.copy(alpha = 0.35f),
        border = BorderStroke(1.5.dp, if (orderNumber != null) cs.primary else Color.White.copy(alpha = 0.88f)),
        modifier = Modifier.size(22.dp)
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

private data class QuadInboxBanner(
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val subtitle: String
)

private fun formatClipTime(ts: Long, fmt: SimpleDateFormat): String =
    if (ts > 0L) fmt.format(Date(ts)) else "刚刚"
