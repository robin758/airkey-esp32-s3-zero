package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.PatientBlock
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.clinical.DiseaseProfiles
import com.hidble.phonekeyboard.clinical.RecordStage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val patientAvatarAccents = listOf(
    ExpressiveAccents.Ocean,
    ExpressiveAccents.Teal,
    ExpressiveAccents.Indigo,
    ExpressiveAccents.Green,
    ExpressiveAccents.Pink,
    ExpressiveAccents.Orange
)

private const val FILTER_DX_CHANGED = "__dx_changed__"

/**
 * 底部第 2 Tab：「患者」档案库、按疾病谱筛选回顾与 Obsidian .md 导出页。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun PatientsTabScreen(
    patients: List<PatientRecord>,
    activePatientId: String,
    bottomPadding: PaddingValues,
    onCreatePatient: () -> Unit,
    onSelectAndOpenWorkspace: (PatientRecord) -> Unit,
    onReviewPatient: (PatientRecord) -> Unit,
    onExportSingleMarkdown: (PatientRecord) -> Unit,
    onExportAllMarkdown: () -> Unit,
    onEditPatientMeta: (PatientRecord) -> Unit,
    onDeletePatient: (PatientRecord) -> Unit,
    onClearAllPatients: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    var query by remember { mutableStateOf("") }
    var diseaseFilter by remember { mutableStateOf<String?>(null) }

    val filtered = remember(patients, query, diseaseFilter) {
        val byDisease = when (diseaseFilter) {
            null -> patients
            FILTER_DX_CHANGED -> patients.filter { it.retrospective.diagnosisChanged }
            else -> patients.filter { it.diseaseProfileId == diseaseFilter }
        }
        val q = query.trim()
        if (q.isEmpty()) byDisease
        else byDisease.filter { p ->
            val profile = DiseaseProfiles.byId(p.diseaseProfileId)
            p.displayTitle.contains(q, ignoreCase = true) ||
                p.code.contains(q, ignoreCase = true) ||
                p.bedNumber.contains(q, ignoreCase = true) ||
                p.note.contains(q, ignoreCase = true) ||
                profile.name.contains(q, ignoreCase = true) ||
                p.baseline.chiefComplaint.contains(q, ignoreCase = true) ||
                p.baseline.initialDiagnosis.contains(q, ignoreCase = true) ||
                p.retrospective.finalDiagnosis.contains(q, ignoreCase = true) ||
                p.retrospective.keyTakeaway.contains(q, ignoreCase = true) ||
                p.blocks.any { b ->
                    b.title.contains(q, ignoreCase = true) || b.content.contains(q, ignoreCase = true)
                }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 顶部大标题 + 导出全部 .md + 清空 + 新建患者
        item(key = "patients_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "患者档案",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onSurface
                    )
                    Text(
                        text = "共 ${patients.size} 位 · 脱敏记录初态与复盘，支持导出 Obsidian .md",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExportAllMarkdown()
                    },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = "导出全部 .md")
                }
                Spacer(Modifier.width(6.dp))
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClearAllPatients()
                    },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空全部患者")
                }
                Spacer(Modifier.width(6.dp))
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCreatePatient()
                    },
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "新建患者")
                }
            }
        }

        // 2. 搜索条（支持床号/代号/病种/主诉/初终诊/复盘与全部块正文）
        item(key = "patients_search") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "搜索床号、代号、疾病谱、诊断或复盘关键词…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                            cursorBrush = SolidColor(cs.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "清除搜索",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { query = "" }
                        )
                    }
                }
            }
        }

        // 3. 按疾病谱 & 诊断修正筛选胶囊条（助力住院医师按病种回顾性学习）
        item(key = "disease_filter_bar") {
            val dxChangedCount = remember(patients) { patients.count { it.retrospective.diagnosisChanged } }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DiseaseFilterChip(
                    label = "全部 (${patients.size})",
                    selected = diseaseFilter == null,
                    highlightAccent = false
                ) { diseaseFilter = null }

                if (dxChangedCount > 0) {
                    DiseaseFilterChip(
                        label = "诊断修正 ($dxChangedCount)",
                        selected = diseaseFilter == FILTER_DX_CHANGED,
                        highlightAccent = true
                    ) { diseaseFilter = FILTER_DX_CHANGED }
                }

                DiseaseProfiles.all.forEach { prof ->
                    val cnt = patients.count { it.diseaseProfileId == prof.id }
                    DiseaseFilterChip(
                        label = if (cnt > 0) "${prof.shortLabel} ($cnt)" else prof.shortLabel,
                        selected = diseaseFilter == prof.id,
                        highlightAccent = false
                    ) { diseaseFilter = prof.id }
                }
            }
        }

        // 4. 患者分段卡片列表
        if (filtered.isEmpty()) {
            item(key = "patients_empty") {
                OrionEmptyState(
                    icon = Icons.Rounded.FolderShared,
                    title = if (query.isBlank() && diseaseFilter == null) "还没有患者档案" else "当前筛选下暂无病例",
                    body = if (query.isBlank() && diseaseFilter == null) {
                        "点击右上角新增患者（自动生成可改床号与代号），按疾病谱套模书写并沉淀复盘笔记"
                    } else {
                        "可切换上方疾病谱筛选或清空关键词查看全部档案"
                    }
                )
            }
        } else {
            itemsIndexed(filtered, key = { _, p -> p.id }) { index, patient ->
                val isCurrent = patient.id == activePatientId
                val profile = DiseaseProfiles.byId(patient.diseaseProfileId)
                val topCorner = if (index == 0) 28.dp else 6.dp
                val bottomCorner = if (index == filtered.lastIndex) 28.dp else 6.dp
                val cardShape = RoundedCornerShape(
                    topStart = topCorner,
                    topEnd = topCorner,
                    bottomStart = bottomCorner,
                    bottomEnd = bottomCorner
                )
                val accent = patientAvatarAccents[index % patientAvatarAccents.size]
                val (avatarBg, avatarFg) = expressiveTonalPair(accent)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .clickable { onReviewPatient(patient) },
                    shape = cardShape,
                    color = if (isCurrent) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainerLow,
                    border = if (isCurrent) BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f)) else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val badgeText = patient.bedNumber.filter { it.isDigit() }.take(2)
                                .ifEmpty { patient.code.trim().lastOrNull()?.toString() ?: "患" }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(avatarBg, MaterialShapes.Cookie6Sided.toShape()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = avatarFg
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = patient.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isCurrent) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(shape = CircleShape, color = cs.primary) {
                                            Text(
                                                text = "当前",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onPrimary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                FlowRow(
                                    modifier = Modifier.padding(top = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(shape = CircleShape, color = cs.secondaryContainer) {
                                        Text(
                                            text = profile.shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                    if (patient.retrospective.diagnosisChanged) {
                                        Surface(shape = CircleShape, color = ExpressiveAccents.Caution.copy(alpha = 0.2f)) {
                                            Text(
                                                text = "诊断修正",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ExpressiveAccents.Caution,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${patient.blocks.size}块 · ${patient.totalChars}字 · ${timeFmt.format(Date(patient.updatedAtMs))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "修改患者信息",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { onEditPatientMeta(patient) }
                                    .padding(5.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "删除患者",
                                tint = cs.error.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeletePatient(patient) }
                                    .padding(5.dp)
                            )
                        }

                        // 入院初态 & 复盘速览条（方便回顾学习一眼检索）
                        if (patient.baseline.hasAnyClinicalData() || patient.retrospective.finalDiagnosis.isNotBlank() || patient.retrospective.keyTakeaway.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.surfaceContainerLowest)
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (patient.baseline.hasAnyClinicalData()) {
                                    Text(
                                        text = "初态：${patient.baseline.formatCompactSummary()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (patient.retrospective.finalDiagnosis.isNotBlank()) {
                                    Text(
                                        text = "终诊：${patient.retrospective.finalDiagnosis}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = ExpressiveAccents.Indigo,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (patient.retrospective.keyTakeaway.isNotBlank()) {
                                    Text(
                                        text = "收获：${patient.retrospective.keyTakeaway}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // 该患者已录入的分块徽章一览
                        if (patient.blocks.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                patient.blocks.take(8).forEach { b ->
                                    val filled = b.content.isNotBlank()
                                    Surface(
                                        shape = CircleShape,
                                        color = if (!b.stage.sendableToHis) ExpressiveAccents.Indigo.copy(alpha = 0.14f)
                                        else if (filled) cs.secondaryContainer else cs.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = if (filled) "${b.title} · ${b.content.length}字" else "${b.title} (空)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (!b.stage.sendableToHis) ExpressiveAccents.Indigo
                                            else if (filled) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (patient.blocks.size > 8) {
                                    Surface(shape = CircleShape, color = cs.surfaceContainerHigh) {
                                        Text(
                                            text = "+${patient.blocks.size - 8} 块",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 底部快捷动作条：复盘详情 / 导出 .md / 去录入
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PatientCardPill("复盘", Icons.Rounded.Description, highlighted = false, modifier = Modifier.weight(1f)) {
                                onReviewPatient(patient)
                            }
                            PatientCardPill("导出 .md", Icons.Rounded.FileDownload, highlighted = false, modifier = Modifier.weight(1f)) {
                                onExportSingleMarkdown(patient)
                            }
                            PatientCardPill("去录入", Icons.Rounded.EditNote, highlighted = true, modifier = Modifier.weight(1f)) {
                                onSelectAndOpenWorkspace(patient)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiseaseFilterChip(
    label: String,
    selected: Boolean,
    highlightAccent: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val bg = when {
        selected && highlightAccent -> ExpressiveAccents.Caution.copy(alpha = 0.25f)
        selected -> cs.primaryContainer
        else -> cs.surfaceContainerHigh
    }
    val fg = when {
        selected && highlightAccent -> ExpressiveAccents.Caution
        selected -> cs.onPrimaryContainer
        highlightAccent -> ExpressiveAccents.Caution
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PatientCardPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = CircleShape,
        color = if (highlighted) cs.primaryContainer else cs.surfaceContainerHigh,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) cs.onPrimaryContainer else cs.primary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) cs.onPrimaryContainer else cs.onSurface,
                maxLines = 1
            )
        }
    }
}

/**
 * 患者临床复盘全屏视图：一屏纵览「入院初始态快照 → 全部住院文书块 → 最终诊断与复盘收获」。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PatientReviewScreen(
    patient: PatientRecord,
    outputProgress: OutputProgressState,
    onBack: () -> Unit,
    onEditMeta: () -> Unit,
    onEditBaseline: () -> Unit,
    onEditRetrospective: () -> Unit,
    onOpenInWorkspace: () -> Unit,
    onExportMarkdown: () -> Unit,
    onCopyMarkdown: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onCopyBlock: (PatientBlock) -> Unit,
    onSendBlock: (PatientBlock) -> Unit,
    onSendAllBlocks: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit
) {
    BackHandler { onBack() }

    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val timeFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val profile = remember(patient.diseaseProfileId) { DiseaseProfiles.byId(patient.diseaseProfileId) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 顶部栏
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        Text(patient.displayTitle, style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                        val notePart = if (patient.note.isNotBlank()) "${patient.note} · " else ""
                        Text(
                            text = "${profile.name} · ${notePart}${patient.totalChars} 字 · 更新于 ${timeFmt.format(Date(patient.updatedAtMs))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onEditMeta,
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "编辑患者信息")
                    }
                }
            }

            // 初始状态快照卡（对比复盘基石）
            item {
                val b = patient.baseline
                Surface(
                    onClick = onEditBaseline,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, ExpressiveAccents.Teal.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MonitorHeart, null, tint = ExpressiveAccents.Teal, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("入院初始状态快照", style = MaterialTheme.typography.titleSmall, color = ExpressiveAccents.Teal, modifier = Modifier.weight(1f))
                            Text("点击编辑", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        if (!b.hasAnyClinicalData()) {
                            Text("尚未录入初始生命体征与初检摘要，点击快速补充以便日后对比复盘。", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        } else {
                            if (b.admissionDate.isNotBlank()) {
                                Text("入院时间：${b.admissionDate}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            if (b.chiefComplaint.isNotBlank()) {
                                Text("主诉：${b.chiefComplaint}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            }
                            Text("生命体征：${b.formatVitalsSentence()}", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            if (b.keyExams.isNotBlank()) {
                                Text("关键初检：${b.keyExams}", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            }
                            if (b.initialDiagnosis.isNotBlank()) {
                                Text("入院初诊：${b.initialDiagnosis}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.primary)
                            }
                        }
                    }
                }
            }

            // 最终诊断与临床复盘摘要卡
            item {
                val r = patient.retrospective
                Surface(
                    onClick = onEditRetrospective,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = ExpressiveAccents.Indigo.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ExpressiveAccents.Indigo.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.School, null, tint = ExpressiveAccents.Indigo, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("临床复盘与最终结论", style = MaterialTheme.typography.titleSmall, color = ExpressiveAccents.Indigo, modifier = Modifier.weight(1f))
                            if (r.diagnosisChanged) {
                                Surface(shape = CircleShape, color = ExpressiveAccents.Caution.copy(alpha = 0.22f)) {
                                    Text(
                                        text = "诊断修正",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ExpressiveAccents.Caution,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("编辑", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        if (r.finalDiagnosis.isBlank() && r.keyTakeaway.isBlank()) {
                            Text("点击记录最终确诊、诊断修正原因与个人临床学习收获（绝不发入 HIS）。", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        } else {
                            if (r.finalDiagnosis.isNotBlank()) {
                                Text("最终诊断：${r.finalDiagnosis}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                            }
                            if (r.keyTakeaway.isNotBlank()) {
                                Text("核心收获：${r.keyTakeaway}", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            }
                        }
                    }
                }
            }

            // 快捷操作条：导出 .md / 复制 Markdown / 去首页录入
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrionActionButton(
                            text = "导出 Obsidian .md",
                            icon = Icons.Rounded.FileDownload,
                            onClick = onExportMarkdown,
                            modifier = Modifier.weight(1.25f)
                        )
                        OrionActionButton(
                            text = "复制 MD",
                            icon = Icons.Rounded.ContentCopy,
                            tonal = true,
                            onClick = onCopyMarkdown,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                    OrionActionButton(
                        text = "切回首页继续分块与套模录入",
                        icon = Icons.Rounded.EditNote,
                        tonal = true,
                        onClick = onOpenInWorkspace,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (outputProgress.active) {
                item {
                    ActiveSendingProgressCard(
                        outputProgress = outputProgress,
                        onTogglePause = onTogglePause,
                        onEmergencyStop = onEmergencyStop
                    )
                }
            }

            // 逐块完整复盘展示
            if (patient.blocks.isEmpty()) {
                item {
                    OrionEmptyState(
                        icon = Icons.Rounded.Description,
                        title = "这位患者还没有录入信息块",
                        body = "点上方「切回首页继续分块与套模录入」即可套用临床模板或自由建块"
                    )
                }
            } else {
                itemsIndexed(patient.blocks, key = { _, b -> b.id }) { index, block ->
                    val topCorner = if (index == 0) 28.dp else 6.dp
                    val bottomCorner = if (index == patient.blocks.lastIndex) 28.dp else 6.dp
                    val shape = RoundedCornerShape(
                        topStart = topCorner,
                        topEnd = topCorner,
                        bottomStart = bottomCorner,
                        bottomEnd = bottomCorner
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        color = cs.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (!block.stage.sendableToHis) ExpressiveAccents.Indigo.copy(alpha = 0.16f) else cs.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = block.stage.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!block.stage.sendableToHis) ExpressiveAccents.Indigo else cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${block.content.length} 字",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                text = block.content.ifBlank { "（尚未录入内容）" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (block.content.isBlank()) cs.onSurfaceVariant.copy(alpha = 0.6f) else cs.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PatientCardPill("放大编辑", Icons.Rounded.OpenInFull, highlighted = false, modifier = Modifier.weight(1f)) {
                                    onExpandBlock(block)
                                }
                                PatientCardPill("复制", Icons.Rounded.ContentCopy, highlighted = false, modifier = Modifier.weight(0.9f)) {
                                    onCopyBlock(block)
                                }
                                if (block.stage.sendableToHis) {
                                    PatientCardPill("发电脑", Icons.AutoMirrored.Rounded.Send, highlighted = true, modifier = Modifier.weight(1f)) {
                                        onSendBlock(block)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!outputProgress.active && patient.nonEmptySendableBlockCount > 0) {
                item {
                    Spacer(Modifier.height(4.dp))
                    OrionActionButton(
                        text = "发送全部 ${patient.nonEmptySendableBlockCount} 块医疗文书到电脑（带标题）",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        onClick = onSendAllBlocks,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/* ==================== 患者与信息块相关 Orion 底部抽屉 ==================== */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun BlockTitleSheet(
    isRename: Boolean,
    initialTitle: String,
    initialStage: RecordStage = RecordStage.ADMISSION,
    onConfirm: (title: String, stage: RecordStage) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialTitle, isRename) { mutableStateOf(initialTitle) }
    var stage by remember(initialStage, isRename) { mutableStateOf(initialStage) }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = if (isRename) "修改信息块标题与阶段" else "添加信息块",
                subtitle = "可自定义任意标题并调整归属阶段（复盘阶段不发电脑）",
                icon = Icons.Rounded.EditNote,
                accent = cs.primary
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
                    placeholder = { Text("例如：现病史、既往史、外院CT、家属沟通") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("所属阶段分组", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecordStage.entries.forEach { st ->
                        val active = stage == st
                        Surface(
                            onClick = { stage = st },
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
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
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
                        val active = title.trim() == preset
                        Surface(
                            onClick = { title = preset },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.dp, cs.primary) else null
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                OrionActionButton(
                    text = if (isRename) "保存修改" else "创建并放大录入",
                    icon = if (isRename) Icons.Rounded.Save else Icons.Rounded.Add,
                    enabled = title.trim().isNotEmpty(),
                    onClick = { onConfirm(title.trim(), stage) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun PatientMetaSheet(
    editingPatient: PatientRecord?,
    suggestedCode: String,
    suggestedBed: String,
    onConfirm: (code: String, bedNumber: String, note: String, diseaseProfileId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bedNumber by remember(editingPatient?.id, suggestedBed) {
        mutableStateOf(editingPatient?.bedNumber ?: suggestedBed)
    }
    var code by remember(editingPatient?.id, suggestedCode) {
        mutableStateOf(editingPatient?.code ?: suggestedCode)
    }
    var note by remember(editingPatient?.id) { mutableStateOf(editingPatient?.note.orEmpty()) }
    var diseaseId by remember(editingPatient?.id) {
        mutableStateOf(editingPatient?.diseaseProfileId ?: DiseaseProfiles.ID_ACS)
    }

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
                title = if (editingPatient == null) "新建患者档案" else "编辑患者信息",
                subtitle = "已自动生成默认床号与代号，可随时修改；为护隐私严禁填真实姓名/住院号",
                icon = Icons.Rounded.PersonAdd,
                accent = ExpressiveAccents.Teal
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = bedNumber,
                        onValueChange = { bedNumber = it },
                        label = { Text("床号（可改/清空）") },
                        placeholder = { Text("如 12床") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("脱敏代号") },
                        placeholder = { Text("如 患者 A") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Text("选择主疾病谱（套用模板时自动匹配，随时可换）", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    DiseaseProfiles.all.forEach { prof ->
                        val active = diseaseId == prof.id
                        Surface(
                            onClick = { diseaseId = prof.id },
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

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("简短备注（如性别年龄段 / 特征标签）") },
                    placeholder = { Text("例如：男·68岁 / 拟行造影") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OrionActionButton(
                    text = if (editingPatient == null) "新建并切换为当前患者" else "保存修改",
                    icon = Icons.Rounded.Save,
                    enabled = editingPatient == null || code.trim().isNotEmpty(),
                    onClick = { onConfirm(code.trim(), bedNumber.trim(), note.trim(), diseaseId) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickPatientSwitcherSheet(
    patients: List<PatientRecord>,
    activePatientId: String,
    onSelect: (PatientRecord) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "切换当前患者",
                subtitle = "每位患者独立保存初始态、文书分块与复盘笔记，互不串扰",
                icon = Icons.Rounded.FolderShared,
                accent = cs.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    patients.forEach { p ->
                        val active = p.id == activePatientId
                        val prof = DiseaseProfiles.byId(p.diseaseProfileId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) cs.primaryContainer else cs.surfaceContainerHigh)
                                .clickable { onSelect(p) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = p.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) cs.primary.copy(alpha = 0.16f) else cs.surfaceContainerLowest
                                    ) {
                                        Text(
                                            text = prof.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                val notePart = if (p.note.isNotBlank()) "${p.note} · " else ""
                                Text(
                                    text = "$notePart${p.blocks.size} 块 · ${p.totalChars} 字",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                                )
                            }
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = "当前", tint = cs.primary)
                            }
                        }
                    }
                }
                OrionActionButton(
                    text = "新建患者（自动生成床号与代号）",
                    icon = Icons.Rounded.PersonAdd,
                    onClick = onCreateNew,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ConfirmDangerDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
