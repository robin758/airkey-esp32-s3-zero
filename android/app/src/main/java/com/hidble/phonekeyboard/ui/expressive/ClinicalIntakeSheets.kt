package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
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
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }

    val imageItems = remember(inboxItems) { inboxItems.filter { it.isImage } }
    val textItems = remember(inboxItems) { inboxItems.filter { !it.isImage && it.text.isNotBlank() }.take(10) }
    val stagedIds = remember(stagedImages) { stagedImages.map { it.id }.toSet() }

    OrionModalSheet(onDismiss = onDismiss, spacedBy = 12.dp, bottomPadding = 22.dp) {
        OrionSheetHeader(
            title = "导入检验检查资料",
            subtitle = "目标：${target.label.ifBlank { "当前病历" }} · 拍照、相册与电脑截图可混选",
            icon = AirkeyIcons.Image,
            accent = cs.primary
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 纸质报告连续拍照 / 相册多选加图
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

            // 1.5 已选图片篮（复用统一单层条带，去重且无嵌套描边）
            if (stagedImages.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        AttachedReportImagesStrip(
                            images = stagedImages,
                            accent = cs.primary,
                            hintText = "已选 ${stagedImages.size} 张报告图",
                            onClearAll = onClearStagedImages,
                            onRemove = onRemoveStagedImage,
                            onAddMore = null
                        )
                    }
                }
            }

            // 2. 电脑收件箱截图
            Text(
                text = if (imageItems.isNotEmpty()) {
                    "电脑截图（点选加入上方）"
                } else {
                    "电脑截图（Win+Shift+S 截屏自动同步到此处）"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.primary
            )

            if (imageItems.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(imageItems, key = { it.id }) { img ->
                        val picked = img.id in stagedIds
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (picked) Modifier.border(2.2.dp, cs.primary, RoundedCornerShape(14.dp))
                                    else Modifier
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
                                    .size(21.dp)
                                    .clip(CircleShape)
                                    .background(if (picked) cs.primary else cs.surface.copy(alpha = 0.82f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (picked) AirkeyIcons.Check else AirkeyIcons.Add,
                                    contentDescription = null,
                                    tint = if (picked) cs.onPrimary else cs.onSurface,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Surface(
                                color = cs.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(topEnd = 8.dp),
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

            // 2.5 图片篮动作按钮（短标签防止 OrionActionButton 单行截断）
            if (stagedImages.isNotEmpty() || imageItems.isNotEmpty()) {
                if (supportsCombinedAiAttach) {
                    OrionActionButton(
                        text = when {
                            stagedImages.isEmpty() -> "请先拍照或选图"
                            isSingleBlockTarget -> "挂载 ${stagedImages.size} 张图去 AI"
                            else -> "挂载 ${stagedImages.size} 张图拆填"
                        },
                        icon = AirkeyIcons.AutoAwesome,
                        enabled = stagedImages.isNotEmpty(),
                        onClick = { onAttachForCombinedAi(stagedImages) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (stagedImages.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLaunchVisionForStagedImages(stagedImages)
                                }
                            ) {
                                Icon(AirkeyIcons.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("或仅单独识图提取文字")
                            }
                        }
                    }
                } else {
                    OrionActionButton(
                        text = if (stagedImages.isEmpty()) {
                            "请先拍照或选图"
                        } else {
                            "综合识图 (${stagedImages.size} 张)"
                        },
                        icon = AirkeyIcons.AutoAwesome,
                        enabled = stagedImages.isNotEmpty(),
                        onClick = { onLaunchVisionForStagedImages(stagedImages) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. 电脑收件箱文字（单层 M3 分段列表，无描边）
            if (textItems.isNotEmpty()) {
                Text(
                    text = "电脑文字（点选直接追加）",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    textItems.forEachIndexed { idx, txtItem ->
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAppendRawText(txtItem.text)
                            },
                            shape = segmentedCardShape(idx, textItems.lastIndex, outerCorner = 20.dp, innerCorner = 4.dp),
                            color = cs.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = timeFmt.format(Date(txtItem.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${txtItem.text.length} 字 · 追加",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.primary
                                    )
                                }
                                Text(
                                    text = txtItem.text.trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface,
                                    maxLines = 2,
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

    var selectedLevel by remember(patient.id) { mutableStateOf(patient.careLevel) }
    var customInterval by remember(patient.id) { mutableIntStateOf(patient.courseIntervalDays) }
    var archived by remember(patient.id) { mutableStateOf(patient.archived) }
    var customDaysExpanded by remember(patient.id) { mutableStateOf(patient.courseIntervalDays > 0) }
    val dueInfo = remember(patient) { ClinicalContextAssembler.computeCourseDueStatus(patient) }

    val activeAccent = when (selectedLevel) {
        PatientCareLevel.CRITICAL -> cs.error
        PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange
        PatientCareLevel.NORMAL -> cs.primary
    }

    OrionModalSheet(onDismiss = onDismiss, spacedBy = 12.dp, bottomPadding = 24.dp) {
        OrionSheetHeader(
            title = "病情分级与病程周期",
            subtitle = "${patient.displayTitle} · ${if (dueInfo.badgeText.isNotBlank()) dueInfo.badgeText else "按规范提醒补写日常病程"}",
            icon = AirkeyIcons.Schedule,
            accent = activeAccent
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "病情级别",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.primary
            )

            // 3 档病情级别单层分段列表（仅选中态微描边着色）
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PatientCareLevel.entries.forEachIndexed { idx, level ->
                    val active = selectedLevel == level
                    val accent = when (level) {
                        PatientCareLevel.CRITICAL -> cs.error
                        PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange
                        PatientCareLevel.NORMAL -> cs.primary
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedLevel = level
                            customInterval = 0
                        },
                        shape = segmentedCardShape(idx, PatientCareLevel.entries.lastIndex, outerCorner = 20.dp, innerCorner = 4.dp),
                        color = if (active) accent.copy(alpha = 0.12f) else cs.surfaceContainerLowest,
                        border = if (active) BorderStroke(1.2.dp, accent.copy(alpha = 0.6f)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${level.label} · ${if (level.defaultIntervalDays <= 1) "每日" else "每 ${level.defaultIntervalDays} 天"}1次",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) accent else cs.onSurface
                                )
                                Text(
                                    text = level.aiHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (active) {
                                Spacer(Modifier.width(8.dp))
                                Icon(AirkeyIcons.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }

            // 提醒周期与出院归档合并为一组分段卡片
            val intervalSummary = if (customInterval <= 0) {
                "跟随级别 (${selectedLevel.defaultIntervalDays}天)"
            } else if (customInterval == 1) {
                "每日"
            } else {
                "每 ${customInterval} 天"
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    shape = segmentedCardShape(0, 1, outerCorner = 20.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    customDaysExpanded = !customDaysExpanded
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "提醒周期",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = intervalSummary,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (customDaysExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = customDaysExpanded) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val options = listOf(0 to "跟随级别") +
                                    (1..7).map { d -> d to if (d == 1) "每日" else "每${d}天" }
                                options.forEach { (days, label) ->
                                    val active = customInterval == days
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            customInterval = days
                                        },
                                        shape = CircleShape,
                                        color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = segmentedCardShape(1, 1, outerCorner = 20.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = archived,
                                role = Role.Switch,
                                onValueChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    archived = it
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "已出院归档",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (archived) "停止日常提醒，历史病历完整保留" else "出院后开启，不再占在院待办视线",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = archived, onCheckedChange = null)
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
