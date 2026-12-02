package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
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

/**
 * 底部第 2 Tab：「患者」档案库、临床复盘与 Obsidian .md 导出页。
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

    val filtered = remember(patients, query) {
        val q = query.trim()
        if (q.isEmpty()) patients
        else patients.filter { p ->
            p.name.contains(q, ignoreCase = true) ||
                p.note.contains(q, ignoreCase = true) ||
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
        // 1. 顶部大标题 + 导出全部 .md + 新建患者 + 清空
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
                        text = "共 ${patients.size} 位 · 纯离线本地存储，支持导出 Obsidian .md",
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

        // 2. 临床复盘搜索条（支持搜患者代号/备注及任意分块正文关键词）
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
                                text = "搜索患者代号、床号、症状或检查关键词…",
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

        // 3. 患者分段卡片列表
        if (filtered.isEmpty()) {
            item(key = "patients_empty") {
                OrionEmptyState(
                    icon = Icons.Rounded.FolderShared,
                    title = if (query.isBlank()) "还没有患者档案" else "未搜到匹配记录",
                    body = if (query.isBlank()) "点击右上角新增患者，每位患者的信息块会自动归档在此方便复盘与导出 Markdown" else "换个患者名称或病史关键词试试"
                )
            }
        } else {
            itemsIndexed(filtered, key = { _, p -> p.id }) { index, patient ->
                val isCurrent = patient.id == activePatientId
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(avatarBg, MaterialShapes.Cookie6Sided.toShape()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = patient.name.trim().lastOrNull()?.toString() ?: "患",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = avatarFg
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = patient.name,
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
                                                text = "当前工作台",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onPrimary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                val notePart = if (patient.note.isNotBlank()) "${patient.note} · " else ""
                                Text(
                                    text = "$notePart${patient.blocks.size} 块 · ${patient.totalChars} 字 · ${timeFmt.format(Date(patient.updatedAtMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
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

                        // 该患者已录入的分块徽章一览
                        if (patient.blocks.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                patient.blocks.forEach { b ->
                                    val filled = b.content.isNotBlank()
                                    Surface(
                                        shape = CircleShape,
                                        color = if (filled) cs.secondaryContainer else cs.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = if (filled) "${b.title} · ${b.content.length}字" else "${b.title} (空)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (filled) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 底部快捷动作条：复盘详情 / 导出 .md / 切回首页录入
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
 * 患者临床复盘全屏视图：一屏纵览全部信息块，支持单块放大编辑、单块发电脑、导出 Obsidian .md 与复制 Markdown。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PatientReviewScreen(
    patient: PatientRecord,
    outputProgress: OutputProgressState,
    onBack: () -> Unit,
    onEditMeta: () -> Unit,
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
                        Text(patient.name, style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                        val notePart = if (patient.note.isNotBlank()) "${patient.note} · " else ""
                        Text(
                            text = "${notePart}更新于 ${timeFmt.format(Date(patient.updatedAtMs))} · ${patient.totalChars} 字",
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

            // 快捷操作条：导出 .md / 复制 Markdown / 去首页录入
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrionActionButton(
                            text = "导出 .md 文件",
                            icon = Icons.Rounded.FileDownload,
                            onClick = onExportMarkdown,
                            modifier = Modifier.weight(1.2f)
                        )
                        OrionActionButton(
                            text = "复制 MD",
                            icon = Icons.Rounded.ContentCopy,
                            tonal = true,
                            onClick = onCopyMarkdown,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    OrionActionButton(
                        text = "切回首页继续分块录入",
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
                        body = "点上方「切回首页继续分块录入」即可自由添加现病史、既往史、体格检查或检验报告"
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
                                PatientCardPill("发电脑", Icons.AutoMirrored.Rounded.Send, highlighted = true, modifier = Modifier.weight(1f)) {
                                    onSendBlock(block)
                                }
                            }
                        }
                    }
                }
            }

            if (!outputProgress.active && patient.nonEmptyBlockCount > 0) {
                item {
                    Spacer(Modifier.height(4.dp))
                    OrionActionButton(
                        text = "发送全部 ${patient.nonEmptyBlockCount} 块到电脑（带标题）",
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
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialTitle, isRename) { mutableStateOf(initialTitle) }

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
                title = if (isRename) "修改信息块标题" else "添加信息块",
                subtitle = "可自定义任意标题，也可轻点下方临床快捷标签",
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
                    text = if (isRename) "保存标题" else "创建并放大录入",
                    icon = if (isRename) Icons.Rounded.Save else Icons.Rounded.Add,
                    enabled = title.trim().isNotEmpty(),
                    onClick = { onConfirm(title.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PatientMetaSheet(
    editingPatient: PatientRecord?,
    onConfirm: (name: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingPatient?.id) { mutableStateOf(editingPatient?.name.orEmpty()) }
    var note by remember(editingPatient?.id) { mutableStateOf(editingPatient?.note.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = if (editingPatient == null) "新建患者档案" else "编辑患者信息",
                subtitle = "新建后默认附带 1 个空白块；为护隐私建议用代号或床号",
                icon = Icons.Rounded.PersonAdd,
                accent = ExpressiveAccents.Teal
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("患者标识（留空自动命名为 患者 A/B/C…）") },
                    placeholder = { Text("例如：患者 A、12床、门诊-腹痛") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("可选备注（科室 / 简短标签）") },
                    placeholder = { Text("例如：心内科 / 入院首程") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OrionActionButton(
                    text = if (editingPatient == null) "新建并切换为当前患者" else "保存修改",
                    icon = Icons.Rounded.Save,
                    enabled = editingPatient == null || name.trim().isNotEmpty(),
                    onClick = { onConfirm(name.trim(), note.trim()) },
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
                subtitle = "每位患者独立保存各自的信息块，互不串扰",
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
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) cs.onPrimaryContainer else cs.onSurface
                                )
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
                    text = "新建患者",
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
