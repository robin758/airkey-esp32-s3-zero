package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ClinicalContextAssembler
import com.hidble.phonekeyboard.ClinicalIntakeTarget
import com.hidble.phonekeyboard.PatientCareLevel
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.ReceivedClipboardItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 临床采集多源选图与资料导入抽屉（服务入院统一采集框 / 辅助检查块 / 日常病程 / 任意单块编辑页）：
 * 1. 支持连续拍多张纸质报告 + 相册多选 + 电脑收件箱截图自由混搭进同一个「待选图片篮」（不限张数）；
 * 2. 在入院大框 / 日常病程 3 块口述框 / 任意单块编辑页中，支持「挂载照片与正文/病历上下文一步发手机 AI 生成」，也支持「仅单独识图提取文字」；
 * 3. 单击电脑收件箱文字（如独立窗口复制的超声、内镜或检验报告）→ 免 AI 一键追加。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ClinicalInboxQuickPickSheet(
    target: ClinicalIntakeTarget,
    inboxItems: List<ReceivedClipboardItem>,
    stagedImages: List<ReceivedClipboardItem>,
    supportsCombinedAiAttach: Boolean = false,
    isSingleBlockTarget: Boolean = false,
    onTakePhotoAdd: () -> Unit,
    onPickGalleryAdd: () -> Unit,
    onToggleInboxImage: (ReceivedClipboardItem) -> Unit,
    onRemoveStagedImage: (Long) -> Unit,
    onClearStagedImages: () -> Unit,
    onAttachForCombinedAi: (List<ReceivedClipboardItem>) -> Unit = {},
    onLaunchVisionForStagedImages: (List<ReceivedClipboardItem>) -> Unit,
    onAppendRawText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }

    val imageItems = remember(inboxItems) { inboxItems.filter { it.isImage } }
    val textItems = remember(inboxItems) { inboxItems.filter { !it.isImage && it.text.isNotBlank() }.take(10) }
    val stagedIds = remember(stagedImages) { stagedImages.map { it.id }.toSet() }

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
                title = "导入 / 挂载检验检查资料",
                subtitle = "目标：${target.label.ifBlank { "当前病历" }} · 可连续拍多张并混选相册与电脑截图（不限张数）",
                icon = AirkeyIcons.Image,
                accent = ExpressiveAccents.Ocean
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. 纸质报告连续拍照 / 相册多选加图（零权限，不限张数，全部汇入下方待选图片篮）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTakePhotoAdd()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AirkeyIcons.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (stagedImages.isEmpty()) "拍纸质报告" else "继续拍一张",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPickGalleryAdd()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AirkeyIcons.FileUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("相册加图", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                // 1.5 已选图片篮（展示拍照 + 相册 + 电脑收件箱混合勾选的全部图片，支持移除/清空）
                if (stagedImages.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ExpressiveAccents.Indigo.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ExpressiveAccents.Indigo.copy(alpha = 0.24f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "已加入待处理图片篮（共 ${stagedImages.size} 张，可继续连拍或点选下方截图）",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ExpressiveAccents.Indigo,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "清空",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.error,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onClearStagedImages() }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(stagedImages, key = { _, img -> "staged_${img.id}" }) { idx, img ->
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(1.5.dp, ExpressiveAccents.Indigo.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    ) {
                                        InboxImageThumbnail(
                                            item = img,
                                            maxEdgePx = 240,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = ExpressiveAccents.Indigo,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .size(19.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = cs.onPrimary
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(cs.surface.copy(alpha = 0.88f))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onRemoveStagedImage(img.id)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AirkeyIcons.Close,
                                                contentDescription = "移除此图",
                                                tint = cs.onSurface,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. 电脑收件箱截图（LazyRow 懒加载防左右滑动卡顿，点选直接加入/移出上方图片篮）
                Text(
                    text = if (imageItems.isNotEmpty()) {
                        "电脑收件箱截图（点选加入上方图片篮，与拍照/相册混合发送）"
                    } else {
                        "电脑收件箱截图（暂无，在电脑按 Win+Shift+S 截图会自动传到此处）"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )

                if (imageItems.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(imageItems, key = { it.id }) { img ->
                            val picked = img.id in stagedIds
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .then(
                                        if (picked) Modifier.border(2.5.dp, cs.primary, RoundedCornerShape(16.dp))
                                        else Modifier.border(1.dp, cs.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleInboxImage(img)
                                    }
                            ) {
                                InboxImageThumbnail(
                                    item = img,
                                    maxEdgePx = 320,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (picked) cs.primary else cs.surface.copy(alpha = 0.8f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (picked) AirkeyIcons.Check else AirkeyIcons.Add,
                                        contentDescription = null,
                                        tint = if (picked) cs.onPrimary else cs.onSurface,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Surface(
                                    color = cs.surface.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(topEnd = 10.dp),
                                    modifier = Modifier.align(Alignment.BottomStart)
                                ) {
                                    Text(
                                        text = timeFmt.format(Date(img.timestampMs)).takeLast(5),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2.5 图片篮动作按钮（支持与口述/本块上下文一步合并发 AI，或先单独识图提取文字）
                if (stagedImages.isNotEmpty() || imageItems.isNotEmpty()) {
                    if (supportsCombinedAiAttach) {
                        OrionActionButton(
                            text = when {
                                stagedImages.isEmpty() && isSingleBlockTarget ->
                                    "拍照、选相册或勾选截图，与当前分块一步发手机 AI 生成"
                                stagedImages.isEmpty() ->
                                    "拍照、选相册或勾选截图，与口述一步发 AI 拆填"
                                isSingleBlockTarget ->
                                    "挂载这 ${stagedImages.size} 张图（与本块上下文一步发手机 AI）"
                                else ->
                                    "挂载这 ${stagedImages.size} 张图（与口述文字一步发手机 AI 拆填）"
                            },
                            icon = AirkeyIcons.AutoAwesome,
                            enabled = stagedImages.isNotEmpty(),
                            onClick = { onAttachForCombinedAi(stagedImages) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (stagedImages.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLaunchVisionForStagedImages(stagedImages)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(AirkeyIcons.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("或仅单独识图提取文字 → 追加到输入框", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        OrionActionButton(
                            text = if (stagedImages.isEmpty()) {
                                "拍照、选相册或勾选截图，一键发给手机 AI 综合识图"
                            } else {
                                "综合识图提取已选 ${stagedImages.size} 张图 → 追加到目标"
                            },
                            icon = AirkeyIcons.AutoAwesome,
                            enabled = stagedImages.isNotEmpty(),
                            onClick = { onLaunchVisionForStagedImages(stagedImages) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3. 电脑收件箱文字（直接复制的超声 / 内镜 / 化验结果，单击免 AI 追加）
                if (textItems.isNotEmpty()) {
                    Text(
                        text = "电脑收件箱文字（点击直接追加，适合超声/内镜复制文本）",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        textItems.forEach { txtItem ->
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAppendRawText(txtItem.text)
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = cs.surfaceContainerHigh,
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = timeFmt.format(Date(txtItem.timestampMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${txtItem.text.length} 字 · 点此追加",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ExpressiveAccents.Teal
                                        )
                                    }
                                    Text(
                                        text = txtItem.text.trim(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
            }
        }
    }
}

/**
 * 患者「病情分级 · 病程周期 · 出院归档」一键速调抽屉：
 * 随时在住院途中升降级（普通每3天 / 病重每2天 / 病危每日 / 自定义 1–7 天），或一键出院归档。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun PatientCareLevelQuickSheet(
    patient: PatientRecord,
    onSave: (careLevel: PatientCareLevel, customIntervalDays: Int, archived: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedLevel by remember(patient.id) { mutableStateOf(patient.careLevel) }
    var customInterval by remember(patient.id) { mutableIntStateOf(patient.courseIntervalDays) }
    var archived by remember(patient.id) { mutableStateOf(patient.archived) }
    val dueInfo = remember(patient) { ClinicalContextAssembler.computeCourseDueStatus(patient) }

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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = "病情分级与病程周期",
                subtitle = "${patient.displayTitle} · ${if (dueInfo.badgeText.isNotBlank()) dueInfo.badgeText else "按规范自动提醒补写日常病程"}",
                icon = AirkeyIcons.Schedule,
                accent = when (selectedLevel) {
                    PatientCareLevel.CRITICAL -> cs.error
                    PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange
                    PatientCareLevel.NORMAL -> ExpressiveAccents.Teal
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "1. 选择当前病情级别（同时联动日常病程 AI 写作详略档位）",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PatientCareLevel.entries.forEach { level ->
                        val active = selectedLevel == level
                        val accent = when (level) {
                            PatientCareLevel.CRITICAL -> cs.error
                            PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange
                            PatientCareLevel.NORMAL -> ExpressiveAccents.Teal
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLevel = level
                                customInterval = 0
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) accent.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) accent else cs.outlineVariant.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${level.label}（默认${if (level.defaultIntervalDays <= 1) "每日" else "每 ${level.defaultIntervalDays} 天"}1次病程）",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) accent else cs.onSurface
                                    )
                                    Text(
                                        text = level.aiHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                if (active) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(AirkeyIcons.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "2. 自定义病程提醒天数（可选，默认跟随上方病情级别）",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val options = listOf(0 to "跟随级别(${selectedLevel.defaultIntervalDays}天)") +
                        (1..7).map { d -> d to if (d == 1) "每日" else "每${d}天" }
                    options.forEach { (days, label) ->
                        val active = customInterval == days
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                customInterval = days
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // 3. 在院 / 已出院归档切换
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        archived = !archived
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (archived) cs.secondaryContainer.copy(alpha = 0.7f) else cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (archived) "当前状态：已出院归档（停止日常病程提醒）" else "当前状态：在院管理中",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = if (archived) "点击可恢复为在院状态，历史病历均完整保留" else "出院后点此归档，不再占日常在院待办视线",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = cs.primaryContainer) {
                            Text(
                                text = if (archived) "恢复在院" else "出院归档",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                OrionActionButton(
                    text = "保存设置",
                    icon = AirkeyIcons.Save,
                    onClick = { onSave(selectedLevel, customInterval, archived) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
