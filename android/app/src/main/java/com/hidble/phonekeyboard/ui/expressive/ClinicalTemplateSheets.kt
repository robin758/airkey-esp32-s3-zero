package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.CustomBlockTemplate
import com.hidble.phonekeyboard.clinical.DiseaseProfiles
import com.hidble.phonekeyboard.clinical.DocumentType
import com.hidble.phonekeyboard.clinical.HealthEducationSpec
import com.hidble.phonekeyboard.clinical.InitialBaseline
import com.hidble.phonekeyboard.clinical.QcIssue
import com.hidble.phonekeyboard.clinical.QcSeverity
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.RetrospectiveSummary
import com.hidble.phonekeyboard.clinical.TemplateBlockSpec

/**
 * 统一的「套用临床模板 / 健康宣教 / 我的模板 / 自由空白块」底部抽屉。
 * 适配分块式医院 HIS：支持一次生成整套文书分块，或勾选其中单块追加。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateAndBlockPickerSheet(
    patient: PatientRecord,
    defaultStage: RecordStage,
    customTemplates: List<CustomBlockTemplate>,
    sendingBusy: Boolean,
    onApplyTemplateSpecs: (List<TemplateBlockSpec>, String) -> Unit,
    onAddHealthEduAsBlock: (HealthEducationSpec) -> Unit,
    onSendHealthEduDirect: (HealthEducationSpec) -> Unit,
    onApplyCustomTemplate: (CustomBlockTemplate) -> Unit,
    onDeleteCustomTemplate: (CustomBlockTemplate) -> Unit,
    onExportCustomTemplates: () -> Unit,
    onImportCustomTemplates: () -> Unit,
    onCreateBlankBlock: (title: String, stage: RecordStage) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var modeTab by remember { mutableIntStateOf(0) } // 0=临床文书, 1=健康宣教, 2=我的模板, 3=空白块
    var selectedDiseaseId by remember(patient.id) { mutableStateOf(patient.diseaseProfileId) }
    var selectedDocType by remember { mutableStateOf(DocumentType.ADMISSION_NOTE) }

    val specsForSelection = remember(selectedDocType, selectedDiseaseId) {
        ClinicalTemplateCatalog.specsFor(selectedDocType, selectedDiseaseId)
    }
    var checkedIndices by remember(selectedDocType, selectedDiseaseId) {
        mutableStateOf(specsForSelection.indices.toSet())
    }

    // 自由空白块输入状态
    var blankTitle by remember { mutableStateOf("") }
    var blankStage by remember(defaultStage) { mutableStateOf(defaultStage) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "套用临床模板 / 添加块",
                subtitle = "当前：${patient.displayTitle} · 套用时自动预填初始态，未填处保留【占位槽】",
                icon = Icons.Rounded.AutoAwesome,
                accent = cs.primary
            )

            // 顶部 4 分类分段胶囊
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHigh)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf("临床文书", "健康宣教", "我的模板", "空白块")
                tabs.forEachIndexed { idx, label ->
                    val active = modeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) cs.primaryContainer else Color.Transparent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                modeTab = idx
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (modeTab) {
                    0 -> {
                        // 1) 选择本次套用的疾病谱（默认选中当前患者主疾病谱）
                        Text(
                            text = "1. 选择疾病谱（心血管内科）",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            DiseaseProfiles.all.forEach { prof ->
                                val active = selectedDiseaseId == prof.id
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedDiseaseId = prof.id
                                    },
                                    shape = CircleShape,
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Text(
                                        text = prof.shortLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // 2) 选择文书类型
                        Text(
                            text = "2. 选择住院文书类型",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DocumentType.entries.forEach { dt ->
                                val active = selectedDocType == dt
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedDocType = dt
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = dt.title,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (active) cs.onPrimaryContainer else cs.onSurface
                                        )
                                        Text(
                                            text = dt.deadlineHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // 3) 勾选要生成的分块（支持整套生成或只挑单块）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3. 将生成的分块（${checkedIndices.size}/${specsForSelection.size}）",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (checkedIndices.size == specsForSelection.size) "取消全选" else "全选",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        checkedIndices = if (checkedIndices.size == specsForSelection.size) {
                                            emptySet()
                                        } else {
                                            specsForSelection.indices.toSet()
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp)),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            specsForSelection.forEachIndexed { idx, spec ->
                                val checked = idx in checkedIndices
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (checked) cs.primaryContainer.copy(alpha = 0.4f) else cs.surfaceContainerHigh)
                                        .clickable {
                                            checkedIndices = if (checked) checkedIndices - idx else checkedIndices + idx
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = if (checked) cs.primary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = spec.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = cs.onSurface
                                        )
                                        if (spec.hint.isNotBlank()) {
                                            Text(
                                                text = spec.hint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(shape = CircleShape, color = cs.surfaceContainerLowest) {
                                        Text(
                                            text = spec.stage.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val chosenSpecs = specsForSelection.filterIndexed { i, _ -> i in checkedIndices }
                        OrionActionButton(
                            text = if (chosenSpecs.size <= 1) "生成并打开编辑" else "一键生成 ${chosenSpecs.size} 个分块",
                            icon = Icons.Rounded.AutoAwesome,
                            enabled = chosenSpecs.isNotEmpty(),
                            onClick = { onApplyTemplateSpecs(chosenSpecs, selectedDiseaseId) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    1 -> {
                        // 附录 6 大出院健康宣教专题（与当前疾病谱关联的优先标“推荐”）
                        Text(
                            text = "按疾病或术后专题直接套用进出院医嘱，也可一键发入电脑 HIS",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        val sortedEdu = remember(patient.diseaseProfileId) {
                            ClinicalTemplateCatalog.healthEducationModules.sortedByDescending {
                                patient.diseaseProfileId in it.linkedDiseaseIds
                            }
                        }
                        sortedEdu.forEach { edu ->
                            val recommended = patient.diseaseProfileId in edu.linkedDiseaseIds
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = if (recommended) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainerHigh,
                                border = if (recommended) BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)) else null
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OrionTonalIcon(
                                            icon = Icons.Rounded.HealthAndSafety,
                                            accent = if (recommended) ExpressiveAccents.Safe else ExpressiveAccents.Teal,
                                            shape = MaterialShapes.Cookie6Sided.toShape(),
                                            size = 36.dp,
                                            iconSize = 18.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = edu.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = cs.onSurface,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (recommended) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Surface(shape = CircleShape, color = ExpressiveAccents.Safe.copy(alpha = 0.18f)) {
                                                        Text(
                                                            text = "匹配当前病种",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = ExpressiveAccents.Safe,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = edu.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OrionActionButton(
                                            text = "加为信息块",
                                            icon = Icons.Rounded.Add,
                                            tonal = true,
                                            onClick = { onAddHealthEduAsBlock(edu) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        OrionActionButton(
                                            text = "直发电脑",
                                            icon = Icons.AutoMirrored.Rounded.Send,
                                            enabled = !sendingBusy,
                                            onClick = { onSendHealthEduDirect(edu) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // 我的个人自定义模板（支持跨科室沉淀与 JSON 导入导出）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OrionActionButton(
                                text = "导入模板 JSON",
                                icon = Icons.Rounded.FileUpload,
                                tonal = true,
                                onClick = onImportCustomTemplates,
                                modifier = Modifier.weight(1f)
                            )
                            OrionActionButton(
                                text = "导出备份",
                                icon = Icons.Rounded.FileDownload,
                                tonal = true,
                                enabled = customTemplates.isNotEmpty(),
                                onClick = onExportCustomTemplates,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (customTemplates.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = cs.surfaceContainerHigh
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text("还没有自定义模板", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                    Text(
                                        "在任意信息块编辑页点击「存为模板」，即可沉淀您自己的本科室或跨科室个人模板。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            customTemplates.forEach { tpl ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = cs.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onApplyCustomTemplate(tpl) }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = tpl.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = cs.onSurface,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Surface(shape = CircleShape, color = cs.primaryContainer) {
                                                    Text(
                                                        text = "${tpl.department} · ${tpl.stage.shortLabel}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = tpl.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "删除模板",
                                            tint = cs.error.copy(alpha = 0.78f),
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteCustomTemplate(tpl) }
                                                .padding(5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // 自由空白块
                        OutlinedTextField(
                            value = blankTitle,
                            onValueChange = { blankTitle = it },
                            placeholder = { Text("例如：现病史、外院CT、家属沟通、学习体会") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("归属文书阶段", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecordStage.entries.forEach { st ->
                                val active = blankStage == st
                                Surface(
                                    onClick = { blankStage = st },
                                    shape = CircleShape,
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.dp, cs.primary) else null
                                ) {
                                    Text(
                                        text = if (!st.sendableToHis) "${st.label} (不发HIS)" else st.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Text("快捷标题参考（可不选）", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PatientNotesStore.SUGGESTED_BLOCK_TITLES.forEach { preset ->
                                val active = blankTitle.trim() == preset
                                Surface(
                                    onClick = {
                                        blankTitle = preset
                                        if (preset == "复盘心得") blankStage = RecordStage.RETROSPECTIVE
                                    },
                                    shape = CircleShape,
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        OrionActionButton(
                            text = "创建空白块并放大录入",
                            icon = Icons.Rounded.Add,
                            enabled = blankTitle.trim().isNotEmpty(),
                            onClick = { onCreateBlankBlock(blankTitle.trim(), blankStage) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * 患者「入院初始状态快照」结构化编辑抽屉。
 * 既用于住院医师日后回顾患者入院初态，也自动作为跨文书模板的变量预填源。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun InitialBaselineSheet(
    patient: PatientRecord,
    onSave: (InitialBaseline) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val b = patient.baseline

    var admissionDate by remember(patient.id) {
        mutableStateOf(b.admissionDate.ifBlank { InitialBaseline.nowTimestamp() })
    }
    var chiefComplaint by remember(patient.id) { mutableStateOf(b.chiefComplaint) }
    var tempC by remember(patient.id) { mutableStateOf(b.tempC) }
    var pulseBpm by remember(patient.id) { mutableStateOf(b.pulseBpm) }
    var heartRateBpm by remember(patient.id) { mutableStateOf(b.heartRateBpm) }
    var respRpm by remember(patient.id) { mutableStateOf(b.respRpm) }
    var bp by remember(patient.id) { mutableStateOf(b.bp) }
    var spo2 by remember(patient.id) { mutableStateOf(b.spo2) }
    var oxygenStatus by remember(patient.id) { mutableStateOf(b.oxygenStatus.ifBlank { "未吸氧" }) }
    var keyExams by remember(patient.id) { mutableStateOf(b.keyExams) }
    var allergy by remember(patient.id) { mutableStateOf(b.allergy) }
    var initialDiagnosis by remember(patient.id) { mutableStateOf(b.initialDiagnosis) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = "入院初始状态快照",
                subtitle = "${patient.displayTitle} · 填一次即可自动预填多份文书，并留档用于回顾学习",
                icon = Icons.Rounded.MonitorHeart,
                accent = ExpressiveAccents.Teal
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = admissionDate,
                    onValueChange = { admissionDate = it },
                    label = { Text("入院日期时间") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chiefComplaint,
                    onValueChange = { chiefComplaint = it },
                    label = { Text("主诉（建议20字以内）") },
                    placeholder = { Text("例如：胸痛2小时；反复气促3年，加重3天") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("初始生命体征（房颤患者请分别填脉搏与心率）", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tempC,
                        onValueChange = { tempC = it },
                        label = { Text("体温 ℃") },
                        placeholder = { Text("36.5") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = respRpm,
                        onValueChange = { respRpm = it },
                        label = { Text("呼吸 次/分") },
                        placeholder = { Text("18") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pulseBpm,
                        onValueChange = { pulseBpm = it },
                        label = { Text("脉搏 次/分") },
                        placeholder = { Text("78") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heartRateBpm,
                        onValueChange = { heartRateBpm = it },
                        label = { Text("心率 (房颤选填)") },
                        placeholder = { Text("同脉搏留空") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bp,
                        onValueChange = { bp = it },
                        label = { Text("血压 mmHg") },
                        placeholder = { Text("132/78") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = spo2,
                        onValueChange = { spo2 = it },
                        label = { Text("SpO₂ %") },
                        placeholder = { Text("97") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("未吸氧", "鼻导管吸氧 2L/min", "鼻导管吸氧 3L/min", "面罩吸氧").forEach { opt ->
                        val active = oxygenStatus == opt
                        Surface(
                            onClick = { oxygenStatus = opt },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = keyExams,
                    onValueChange = { keyExams = it },
                    label = { Text("入院关键初检（ECG / cTnT / BNP / LVEF 等）") },
                    placeholder = { Text("例：急诊ECG示V4-V6 ST压低0.1mV，hs-cTnT 32 ng/L") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allergy,
                    onValueChange = { allergy = it },
                    label = { Text("过敏史") },
                    placeholder = { Text("例：否认药物及食物过敏 / 青霉素过敏(皮疹)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("否认药物及食物过敏", "青霉素过敏（皮疹）", "磺胺类过敏").forEach { quick ->
                        Surface(
                            onClick = { allergy = quick },
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = quick,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = initialDiagnosis,
                    onValueChange = { initialDiagnosis = it },
                    label = { Text("入院初步诊断") },
                    placeholder = { Text(DiseaseProfiles.byId(patient.diseaseProfileId).defaultPrelimDx) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OrionActionButton(
                    text = "保存初始状态快照",
                    icon = Icons.Rounded.Save,
                    onClick = {
                        onSave(
                            InitialBaseline(
                                admissionDate = admissionDate.trim(),
                                chiefComplaint = chiefComplaint.trim(),
                                tempC = tempC.trim(),
                                pulseBpm = pulseBpm.trim(),
                                heartRateBpm = heartRateBpm.trim(),
                                respRpm = respRpm.trim(),
                                bp = bp.trim(),
                                spo2 = spo2.trim(),
                                oxygenStatus = oxygenStatus.trim().ifEmpty { "未吸氧" },
                                keyExams = keyExams.trim(),
                                allergy = allergy.trim(),
                                initialDiagnosis = initialDiagnosis.trim()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 临床回顾性学习摘要抽屉（最终诊断、诊断修正标记、核心收获） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RetrospectiveSummarySheet(
    patient: PatientRecord,
    onSave: (RetrospectiveSummary) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var finalDx by remember(patient.id) { mutableStateOf(patient.retrospective.finalDiagnosis) }
    var changed by remember(patient.id) { mutableStateOf(patient.retrospective.diagnosisChanged) }
    var takeaway by remember(patient.id) { mutableStateOf(patient.retrospective.keyTakeaway) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "临床复盘与最终诊断",
                subtitle = "${patient.displayTitle} · 仅用于个人回顾学习与 Obsidian 归档，绝不发送给 HIS",
                icon = Icons.Rounded.School,
                accent = ExpressiveAccents.Indigo
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (patient.baseline.initialDiagnosis.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "入院初诊：${patient.baseline.initialDiagnosis}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = finalDx,
                    onValueChange = { finalDx = it },
                    label = { Text("最终诊断 / 出院诊断") },
                    placeholder = { Text("例如：非ST段抬高型心肌梗死（前降支近段90%狭窄，PCI术后）") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { changed = !changed }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("住院期间诊断发生修正", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text(
                                "开启后在患者档案列表高亮「诊断修正」标，方便重点复盘",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = changed, onCheckedChange = { changed = it })
                    }
                }
                OutlinedTextField(
                    value = takeaway,
                    onValueChange = { takeaway = it },
                    label = { Text("核心临床收获 / 经验教训") },
                    placeholder = { Text("例：高龄女性胸痛不典型仅表现为气促，及时复查2h hs-cTnT明确NSTEMI") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OrionActionButton(
                    text = "保存复盘摘要",
                    icon = Icons.Rounded.Save,
                    onClick = {
                        onSave(
                            RetrospectiveSummary(
                                finalDiagnosis = finalDx.trim(),
                                diagnosisChanged = changed,
                                keyTakeaway = takeaway.trim()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 发送前离线质控体检抽屉（拦截未填占位槽、丙级红线与常见逻辑矛盾，但始终允许人工核实后放行） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PreSendQcSheet(
    taskTitle: String,
    issues: List<QcIssue>,
    canJumpToEdit: Boolean,
    onJumpToEdit: () -> Unit,
    onForceSend: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasCritical = issues.any { it.severity == QcSeverity.CRITICAL }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = if (hasCritical) "发前质控拦截提醒" else "发前质控核对建议",
                subtitle = "$taskTitle · 发现 ${issues.size} 项需确认内容（纯本地检测）",
                icon = Icons.Rounded.Warning,
                accent = if (hasCritical) ExpressiveAccents.Danger else ExpressiveAccents.Caution
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                issues.forEach { issue ->
                    val (badgeLabel, accentColor, containerColor) = when (issue.severity) {
                        QcSeverity.CRITICAL -> Triple("高危必查", cs.error, cs.errorContainer.copy(alpha = 0.4f))
                        QcSeverity.WARNING -> Triple("逻辑核对", ExpressiveAccents.Caution, ExpressiveAccents.Caution.copy(alpha = 0.14f))
                        QcSeverity.INFO -> Triple("脱敏提醒", cs.primary, cs.primaryContainer.copy(alpha = 0.45f))
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = containerColor
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (issue.severity == QcSeverity.INFO) Icons.Rounded.Info else Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = issue.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = CircleShape, color = accentColor.copy(alpha = 0.18f)) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = issue.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrionActionButton(
                        text = if (canJumpToEdit) "去定位修改" else "返回检查",
                        icon = Icons.Rounded.EditNote,
                        onClick = if (canJumpToEdit) onJumpToEdit else onDismiss,
                        modifier = Modifier.weight(1.1f)
                    )
                    OrionActionButton(
                        text = "已核实仍发送",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        tonal = true,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface
                        ),
                        onClick = onForceSend,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** 将当前信息块正文保存为个人自定义模板的抽屉 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun SaveAsCustomTemplateSheet(
    initialTitle: String,
    initialDepartment: String,
    initialStage: RecordStage,
    onConfirm: (title: String, department: String, stage: RecordStage) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var department by remember(initialDepartment) { mutableStateOf(initialDepartment.ifBlank { "心血管内科" }) }
    var stage by remember(initialStage) { mutableStateOf(initialStage) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "存为我的自定义模板",
                subtitle = "支持自由修改科室名称，方便轮转其他科室继续复用",
                icon = Icons.Rounded.BookmarkAdd,
                accent = ExpressiveAccents.Purple
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("模板名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("所属科室（如：心血管内科 / 呼吸内科 / 消化内科）") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecordStage.entries.forEach { st ->
                        val active = stage == st
                        Surface(
                            onClick = { stage = st },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OrionActionButton(
                    text = "保存到我的模板库",
                    icon = Icons.Rounded.Check,
                    enabled = title.trim().isNotEmpty(),
                    onClick = { onConfirm(title.trim(), department.trim(), stage) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
