package com.hidble.phonekeyboard.ui.expressive

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ClipboardImageCache
import com.hidble.phonekeyboard.ClipboardImageHelper
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.clinical.ExternalAiApp
import com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** 手机 AI 接力识图内置快捷提示词预设（默认综合检验/检查一体提取，兼容混杂多页报告） */
private enum class VisionPromptPreset(
    val label: String,
    val prompt: String
) {
    CLINICAL_COMBINED(
        label = "综合检验/检查提取",
        prompt = "请综合阅读图片中的各类医疗检验与检查报告（可能混杂血化验、心电图、超声、内镜、CT/MRI、造影、病理或诊断用药清单），自动分类并整理为可直接录入病历的精炼纯文本：\n1. 检验（血/尿/体液）：按「检查日期 + 项目名称 + 关键异常数值及单位（标明↑/↓）+ 重要阴性参考」提炼；\n2. 器械/影像/病理（心电/超声/内镜/CT/MRI等）：按「检查日期 + 检查项目 + 核心阳性/关键测量值（如LVEF、心腔大小、狭窄程度、病变部位大小）+ 报告提示/结论」完整保留；\n3. 模糊或看不清的数值请标注「【模糊待核】」，严禁编造或猜数。仅输出纯文本结果，不要开场白或 Markdown 符号。"
    ),
    CLINICAL_MEDS(
        label = "药盒/处方",
        prompt = "请识别图片中的药盒、处方或外院出院带药清单，逐药按「通用名 + 规格 + 每次剂量 + 用药频次/途径」整理为清晰的病历用药清单纯文本；看不清剂量或规格请标注「【待核对】」，严禁猜数。仅输出纯文本结果，不要开场白或 Markdown 符号。"
    ),
    OCR(
        label = "精准转文字 (OCR)",
        prompt = "请精准提取并转录图片中的全部文字、数值、单位与表格内容，保持清晰分段与原有逻辑，不要编造或遗漏任何内容。请仅直接输出最终纯文本结果，不要添加开场白、结束语或 Markdown 格式符号。"
    ),
    CUSTOM(
        label = "自定义提示词",
        prompt = ""
    )
}

/**
 * 异步降采样图片缩略图组件：
 * - `maxEdgePx <= 480` 自动命中 L1 内存 LruCache（首帧零闪烁）+ L2 磁盘微缩略图（2 线程限流防 OOM）；
 * - `maxEdgePx > 480`（如大图查看）先展示已缓存缩略图占位，再在 IO 线程解码高清图无缝替换。
 */
@Composable
fun InboxImageThumbnail(
    item: ReceivedClipboardItem,
    maxEdgePx: Int = 360,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val cachedThumb = remember(item.imageFileName) {
        item.imageFileName?.let { ClipboardImageCache.getMemoryThumb(it) }
    }
    val bitmap by produceState<Bitmap?>(
        initialValue = cachedThumb,
        key1 = item.id,
        key2 = item.imageFileName,
        key3 = maxEdgePx
    ) {
        if (maxEdgePx <= 480) {
            val fileName = item.imageFileName
            if (fileName.isNullOrBlank()) {
                value = null
                return@produceState
            }
            val memHit = ClipboardImageCache.getMemoryThumb(fileName)
            if (memHit != null) {
                value = memHit
                return@produceState
            }
            value = ClipboardImageCache.loadThumb(context, item)
        } else {
            value = withContext(Dispatchers.IO) {
                val file = ClipboardImageHelper.getImageFile(context, item) ?: return@withContext null
                ClipboardImageHelper.decodeSampledBitmap(file, maxEdgePx)
            }
        }
    }

    Box(
        modifier = modifier.background(cs.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.text,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = AirkeyIcons.Image,
                contentDescription = null,
                tint = cs.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/** 收件箱大图预览抽屉：支持左右滑动切换全部图片、双指缩放、双击复位，以及一键 AI 识图 / 复制 / 存相册 / 分享 / 删除 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InboxImageDetailSheet(
    item: ReceivedClipboardItem,
    allImages: List<ReceivedClipboardItem> = listOf(item),
    onLaunchVisionAi: (ReceivedClipboardItem) -> Unit,
    onCopyImage: (ReceivedClipboardItem) -> Unit,
    onSaveToGallery: (ReceivedClipboardItem) -> Unit,
    onShareImage: (ReceivedClipboardItem) -> Unit,
    onDelete: (ReceivedClipboardItem) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }

    val pages = remember(allImages, item) {
        if (allImages.isNotEmpty()) allImages else listOf(item)
    }
    val initialPage = remember {
        pages.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    ) { pages.size }

    val activeIndex = pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val activeItem = pages[activeIndex]
    var activePageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage, pages.size) {
        activePageZoomed = false
    }

    val sizeText = remember(activeItem.byteCount) {
        ClipboardImageHelper.formatSizeBytes(activeItem.byteCount.toLong())
    }
    val timeText = remember(activeItem.timestampMs) {
        if (activeItem.timestampMs > 0L) timeFormat.format(Date(activeItem.timestampMs)) else "刚刚"
    }
    val dimText = if (activeItem.imageWidth > 0 && activeItem.imageHeight > 0) {
        "${activeItem.imageWidth}×${activeItem.imageHeight} · $sizeText"
    } else {
        sizeText
    }
    val titleText = if (pages.size > 1) {
        "电脑高清图片 · ${activeIndex + 1} / ${pages.size}"
    } else {
        "电脑高清图片"
    }
    val subtitleText = buildString {
        append(timeText)
        append(" · ")
        append(dimText)
        append(if (pages.size > 1) " · 左右滑切图 / 双指缩放" else " · 双指缩放 / 双击复位")
    }

    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(smoothNestedScroll)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrionTonalIcon(
                    icon = AirkeyIcons.Image,
                    accent = ExpressiveAccents.Ocean,
                    shape = ExpressiveShapes.Cookie6Sided,
                    size = 38.dp,
                    iconSize = 19.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDelete(activeItem)
                }) {
                    Icon(AirkeyIcons.DeleteOutline, contentDescription = "删除图片", tint = cs.error)
                }
                IconButton(onClick = onDismiss) {
                    Icon(AirkeyIcons.Close, contentDescription = "关闭", tint = cs.onSurfaceVariant)
                }
            }

            // 支持左右滑切图 + 双指缩放与放大后平移的大图视口（未放大时不拦截横向滑动）
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !activePageZoomed,
                key = { idx -> pages.getOrNull(idx)?.id ?: idx },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            ) { pageIndex ->
                val pageItem = pages.getOrNull(pageIndex) ?: return@HorizontalPager
                ZoomableImagePagerPage(
                    item = pageItem,
                    isCurrentPage = pagerState.currentPage == pageIndex,
                    onZoomStateChanged = { zoomed ->
                        if (pagerState.currentPage == pageIndex) {
                            activePageZoomed = zoomed
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surfaceContainerHighest)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLaunchVisionAi(activeItem)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(AirkeyIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("发给手机 AI 识图 / 提取文字", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyImage(activeItem)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(AirkeyIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("复制图片", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSaveToGallery(activeItem)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(AirkeyIcons.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("存相册", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShareImage(activeItem)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(AirkeyIcons.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("分享", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableImagePagerPage(
    item: ReceivedClipboardItem,
    isCurrentPage: Boolean,
    onZoomStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember(item.id) { mutableFloatStateOf(1f) }
    var offset by remember(item.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }
    LaunchedEffect(scale > 1.02f, isCurrentPage) {
        if (isCurrentPage) {
            onZoomStateChanged(scale > 1.02f)
        }
    }

    Box(
        modifier = modifier
            .pointerInput(item.id) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                            offset = Offset.Zero
                        }
                    }
                )
            }
            .pointerInput(item.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pastTouchSlop = false
                    var panAccum = Offset.Zero
                    val touchSlop = viewConfiguration.touchSlop
                    do {
                        val event = awaitPointerEvent()
                        val canceled = event.changes.any { it.isConsumed }
                        if (!canceled) {
                            val pressedCount = event.changes.count { it.pressed }
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val isMultiTouchZoom = pressedCount >= 2 || abs(zoomChange - 1f) > 0.005f
                            if (!pastTouchSlop && (isMultiTouchZoom || scale > 1.02f)) {
                                panAccum += panChange
                                if (isMultiTouchZoom || panAccum.getDistance() > touchSlop) {
                                    pastTouchSlop = true
                                }
                            }
                            if (pastTouchSlop && (isMultiTouchZoom || scale > 1.02f)) {
                                val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
                                scale = nextScale
                                offset = if (nextScale <= 1.02f) {
                                    Offset.Zero
                                } else {
                                    val maxX = (size.width * (nextScale - 1f)) / 2f
                                    val maxY = (size.height * (nextScale - 1f)) / 2f
                                    Offset(
                                        x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                        y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                    )
                                }
                                event.changes.forEach { change ->
                                    if (change.positionChanged()) {
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        InboxImageThumbnail(
            item = item,
            maxEdgePx = 2048,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

/**
 * 手机 AI 接力识图面板（支持单图 / 多图勾选）：
 * - 顶部横向预览全部已选图片（可删减确认顺序）；
 * - 内置「精准转文字 (OCR) / 提取化验检查结果 / 自定义提示词（自动记忆）」3 档切换并支持随时微调；
 * - 复用 4 大消费级手机 AI App（GPT / Gemini / DeepSeek / 豆包）+ 系统分享，复制 AI 回复切回 Airkey 自动弹出回填预览。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VisionAiRelaySheet(
    initialImages: List<ReceivedClipboardItem>,
    defaultClinicalPreset: Boolean = false,
    targetLabel: String = "",
    onAddFromCamera: (() -> Unit)? = null,
    onAddFromGallery: (() -> Unit)? = null,
    onRemoveImage: ((Long) -> Unit)? = null,
    onDispatch: (selectedImages: List<ReceivedClipboardItem>, app: ExternalAiApp, prompt: String, copyOnly: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    val installedMap = remember(context) { ExternalAiRelayHelper.installedStates(context) }

    val initialPreset = if (defaultClinicalPreset) VisionPromptPreset.CLINICAL_COMBINED else VisionPromptPreset.OCR
    var selectedImages by remember(initialImages) { mutableStateOf(initialImages) }
    var activePreset by remember(defaultClinicalPreset) { mutableStateOf(initialPreset) }
    var customPromptSaved by remember { mutableStateOf(PcClipboardStore.getVisionAiCustomPrompt(context)) }
    var promptText by remember(defaultClinicalPreset) { mutableStateOf(initialPreset.prompt) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(smoothNestedScroll)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = if (selectedImages.size <= 1) "手机 AI 接力识图" else "多图 AI 接力识图（${selectedImages.size} 张）",
                subtitle = if (targetLabel.isNotBlank()) {
                    "识别回程将一键追加到「$targetLabel」· 复制 AI 回复切回即可"
                } else {
                    "附带图片并复制提示词唤起手机 AI，复制结果切回 Airkey 即可自动回填或直发电脑"
                },
                icon = AirkeyIcons.AutoAwesome,
                accent = ExpressiveAccents.Indigo
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // 0. 透明标注当前识图规则与回填去向
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ExpressiveAccents.Indigo.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ExpressiveAccents.Indigo.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AirkeyIcons.AutoAwesome, contentDescription = null, tint = ExpressiveAccents.Indigo, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "识图规则：${activePreset.label}" + if (targetLabel.isNotBlank()) " → 回填至「$targetLabel」" else " · 下方提示词可直接改",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ExpressiveAccents.Indigo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 1. 已选图片横向懒加载缩略图条 + 继续拍照/相册加图
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(selectedImages, key = { _, img -> img.id }) { idx, img ->
                        SelectedVisionThumb(
                            item = img,
                            orderNumber = idx + 1,
                            removable = selectedImages.size > 1,
                            size = 76.dp,
                            onRemove = {
                                selectedImages = selectedImages.filterNot { it.id == img.id }
                                onRemoveImage?.invoke(img.id)
                            }
                        )
                    }
                    if (onAddFromCamera != null) {
                        item(key = "add_camera") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cs.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddFromCamera()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(AirkeyIcons.Add, contentDescription = "继续拍照", tint = cs.primary, modifier = Modifier.size(20.dp))
                                    Text("继续拍", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                                }
                            }
                        }
                    }
                    if (onAddFromGallery != null) {
                        item(key = "add_gallery") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cs.surfaceContainerHigh,
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddFromGallery()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(AirkeyIcons.FileUpload, contentDescription = "相册加图", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    Text("加相册", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // 2. 快捷提示词预设切换
                Text(
                    text = "识图提示词（可直接修改）",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisionPromptPreset.entries.forEach { preset ->
                        val selected = activePreset == preset
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (activePreset == VisionPromptPreset.CUSTOM) {
                                    customPromptSaved = promptText
                                    PcClipboardStore.setVisionAiCustomPrompt(context, promptText)
                                }
                                activePreset = preset
                                promptText = when (preset) {
                                    VisionPromptPreset.CUSTOM -> customPromptSaved
                                    else -> preset.prompt
                                }
                            },
                            shape = CircleShape,
                            color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (selected) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { next ->
                        promptText = next
                        if (activePreset == VisionPromptPreset.CUSTOM) {
                            customPromptSaved = next
                            PcClipboardStore.setVisionAiCustomPrompt(context, next)
                        }
                    },
                    placeholder = { Text("输入希望 AI 对图片执行的指令，例如：提取表格中的检查项目与数值…") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ExpressiveAccents.Caution.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "提示：发送前请确认截图已隐去患者姓名、住院号等敏感隐私信息。若个别 AI App 接收图片时未自动填入文字，直接在对话框粘贴提示词即可。",
                        style = MaterialTheme.typography.labelSmall,
                        color = ExpressiveAccents.cautionText(cs.isLightSurface),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // 3. 选择目标手机 AI App（2×2 宫格）
                Text(
                    text = "选择手机 AI App",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )

                val apps = ExternalAiApp.DIRECT_APPS
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    apps.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { app ->
                                val installed = installedMap[app] == true
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (activePreset == VisionPromptPreset.CUSTOM) {
                                            PcClipboardStore.setVisionAiCustomPrompt(context, promptText)
                                        }
                                        onDispatch(selectedImages, app, promptText, false)
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (installed) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (installed) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (installed) cs.onPrimaryContainer else cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (installed) "已安装 · 点击传图" else "未检测到 · 走分享",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (installed) ExpressiveAccents.safeText(cs.isLightSurface) else cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (activePreset == VisionPromptPreset.CUSTOM) {
                                PcClipboardStore.setVisionAiCustomPrompt(context, promptText)
                            }
                            onDispatch(selectedImages, ExternalAiApp.SYSTEM_SHARE, promptText, false)
                        },
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(AirkeyIcons.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("系统分享到其他 AI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (activePreset == VisionPromptPreset.CUSTOM) {
                                PcClipboardStore.setVisionAiCustomPrompt(context, promptText)
                            }
                            onDispatch(selectedImages, ExternalAiApp.SYSTEM_SHARE, promptText, true)
                        },
                        modifier = Modifier
                            .weight(0.8f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("仅复制提示词", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedVisionThumb(
    item: ReceivedClipboardItem,
    orderNumber: Int,
    removable: Boolean,
    size: Dp,
    onRemove: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
    ) {
        InboxImageThumbnail(
            item = item,
            maxEdgePx = 280,
            modifier = Modifier.fillMaxSize()
        )
        Surface(
            shape = CircleShape,
            color = cs.primary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp)
                .size(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = orderNumber.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onPrimary
                )
            }
        }
        if (removable) {
            Surface(
                shape = CircleShape,
                color = cs.surface.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
                    .clickable(onClick = onRemove)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AirkeyIcons.Close,
                        contentDescription = "移除此图",
                        tint = cs.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
