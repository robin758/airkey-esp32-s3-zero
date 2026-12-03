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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.DepartmentNode
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.DocCategoryNode
import com.hidble.phonekeyboard.clinical.RecordStage

/**
 * 统一三层可编辑临床模板选择与管理抽屉：
 *   科室 → 疾病谱（首位为通用模板） → 病历文书分类 → 分块模板
 * 支持套用（同时提供「空白块」页签）以及在「设置」中以管理模式打开增删改、复制衍生与 JSON 备份。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateTreePickerSheet(
    patient: PatientRecord?,
    departments: List<DepartmentNode>,
    selectedDeptId: String,
    selectedDiseaseId: String,
    selectedCategoryId: String,
    defaultStage: RecordStage,
    managementOnly: Boolean = false,
    onSelectDept: (DepartmentNode) -> Unit,
    onSelectDisease: (DiseaseNode) -> Unit,
    onSelectCategory: (DocCategoryNode) -> Unit,
    onApplyTemplates: (docCategoryTitle: String, blocks: List<BlockTemplateNode>) -> Unit,
    onCreateBlankBlock: (title: String, stage: RecordStage) -> Unit,
    onRequestCreateDepartment: () -> Unit,
    onRequestRenameDepartment: (DepartmentNode) -> Unit,
    onRequestDeleteDepartment: (DepartmentNode) -> Unit,
    onRequestCreateDisease: (DepartmentNode) -> Unit,
    onRequestRenameDisease: (DepartmentNode, DiseaseNode) -> Unit,
    onRequestDeleteDisease: (DepartmentNode, DiseaseNode) -> Unit,
    onRequestCreateDocCategory: (DepartmentNode, DiseaseNode) -> Unit,
    onRequestDeleteDocCategory: (DepartmentNode, DiseaseNode, DocCategoryNode) -> Unit,
    onRequestAddBlockTemplate: (DepartmentNode, DiseaseNode, DocCategoryNode) -> Unit,
    onRequestEditBlockTemplate: (DepartmentNode, DiseaseNode, DocCategoryNode, BlockTemplateNode) -> Unit,
    onExportTemplatesJson: () -> Unit,
    onImportTemplatesJson: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentDept = departments.firstOrNull { it.id == selectedDeptId } ?: departments.firstOrNull()
    val currentDisease = currentDept?.diseases?.firstOrNull { it.id == selectedDiseaseId }
        ?: currentDept?.diseases?.firstOrNull { it.isGeneral }
        ?: currentDept?.diseases?.firstOrNull()
    val currentCategory = currentDisease?.categories?.firstOrNull { it.id == selectedCategoryId }
        ?: currentDisease?.categories?.firstOrNull()

    // 0 = 模板库, 1 = 空白块（管理模式下仅显示模板库）
    var modeTab by remember(managementOnly) { mutableIntStateOf(0) }

    val blockIds = remember(currentCategory) { currentCategory?.blocks?.map { it.id }.orEmpty() }
    var checkedIds by remember(currentCategory?.id, blockIds) { mutableStateOf(blockIds.toSet()) }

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
                title = if (managementOnly) "临床模板库管理" else "模板库 / 添加信息块",
                subtitle = if (managementOnly) {
                    "按 科室 → 疾病谱 → 文书分类 自由增删改模板，支持以已有模板为基础复制衍生"
                } else {
                    "当前：${patient?.displayTitle.orEmpty()} · 套用后上方显示参考提示，下方空白框供语音录入"
                },
                icon = Icons.Rounded.AutoAwesome,
                accent = cs.primary
            )

            // 非管理模式下提供极简 2 选 1 切换：模板库 / 空白块
            if (!managementOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("临床模板库", "新建空白块").forEachIndexed { idx, label ->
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
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                if (managementOnly || modeTab == 0) {
                    if (currentDept != null && currentDisease != null) {
                        // 1. 科室
                        SectionActionHeader(
                            title = "1. 选择科室",
                            addLabel = "科室",
                            canRename = true,
                            canDelete = departments.size > 1,
                            onAdd = onRequestCreateDepartment,
                            onRename = { onRequestRenameDepartment(currentDept) },
                            onDelete = { onRequestDeleteDepartment(currentDept) }
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            departments.forEach { dept ->
                                val active = dept.id == currentDept.id
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectDept(dept)
                                    },
                                    shape = CircleShape,
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Text(
                                        text = dept.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // 2. 疾病谱（首位为通用模板）
                        SectionActionHeader(
                            title = "2. 选择疾病谱（${currentDept.name}）",
                            addLabel = "病种",
                            canRename = true,
                            canDelete = currentDept.diseases.size > 1,
                            onAdd = { onRequestCreateDisease(currentDept) },
                            onRename = { onRequestRenameDisease(currentDept, currentDisease) },
                            onDelete = { onRequestDeleteDisease(currentDept, currentDisease) }
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            currentDept.diseases.forEach { dis ->
                                val active = dis.id == currentDisease.id
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectDisease(dis)
                                    },
                                    shape = CircleShape,
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Text(
                                        text = dis.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // 3. 病历文书分类（严格对应 6 栏目，点入时自动滚动并锁定到对应文书分类）
                        SectionActionHeader(
                            title = "3. 病历文书分类",
                            addLabel = "分类",
                            canRename = false,
                            canDelete = currentCategory != null && currentDisease.categories.size > 1,
                            onAdd = { onRequestCreateDocCategory(currentDept, currentDisease) },
                            onRename = {},
                            onDelete = {
                                if (currentCategory != null) {
                                    onRequestDeleteDocCategory(currentDept, currentDisease, currentCategory)
                                }
                            }
                        )
                        val categoryListState = rememberLazyListState()
                        val activeCatIndex = currentDisease.categories.indexOfFirst { it.id == currentCategory?.id }
                        LaunchedEffect(currentDisease.id, activeCatIndex) {
                            if (activeCatIndex >= 0) {
                                categoryListState.animateScrollToItem(activeCatIndex)
                            }
                        }
                        LazyRow(
                            state = categoryListState,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(currentDisease.categories, key = { it.id }) { cat ->
                                val active = cat.id == currentCategory?.id
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectCategory(cat)
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = cat.title,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (active) cs.onPrimaryContainer else cs.onSurface
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = if (active) cs.primary.copy(alpha = 0.16f) else cs.surfaceContainerLowest
                                            ) {
                                                Text(
                                                    text = cat.stage.shortLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = cat.deadlineHint.ifBlank { "${cat.blocks.size} 个模板块" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // 4. 该文书分类下的分块模板列表
                        if (currentCategory != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (managementOnly) {
                                        "4. 预存模板块（共 ${currentCategory.blocks.size} 块）"
                                    } else {
                                        "4. 勾选套用分块（${checkedIds.size}/${currentCategory.blocks.size}）"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!managementOnly && currentCategory.blocks.isNotEmpty()) {
                                    Text(
                                        text = if (checkedIds.size == currentCategory.blocks.size) "取消全选" else "全选",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.primary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                checkedIds = if (checkedIds.size == currentCategory.blocks.size) {
                                                    emptySet()
                                                } else {
                                                    currentCategory.blocks.map { it.id }.toSet()
                                                }
                                            }
                                            .padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                                SmallPillAction(
                                    label = "模板块",
                                    icon = Icons.Rounded.Add,
                                    onClick = { onRequestAddBlockTemplate(currentDept, currentDisease, currentCategory) }
                                )
                            }

                            if (currentCategory.blocks.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "该文书分类下暂无模板块，点击右上角「+ 模板块」即可添加。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp)),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    currentCategory.blocks.forEach { block ->
                                        val checked = block.id in checkedIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    if (!managementOnly && checked) {
                                                        cs.primaryContainer.copy(alpha = 0.36f)
                                                    } else {
                                                        cs.surfaceContainerHigh
                                                    }
                                                )
                                                .clickable {
                                                    if (managementOnly) {
                                                        onRequestEditBlockTemplate(currentDept, currentDisease, currentCategory, block)
                                                    } else {
                                                        checkedIds = if (checked) checkedIds - block.id else checkedIds + block.id
                                                    }
                                                }
                                                .padding(horizontal = 13.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!managementOnly) {
                                                Icon(
                                                    imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                    contentDescription = null,
                                                    tint = if (checked) cs.primary else cs.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                            }
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = block.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = cs.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (block.prefillContent) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = ExpressiveAccents.Teal.copy(alpha = 0.16f)
                                                        ) {
                                                            Text(
                                                                text = "直填正文",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                                color = ExpressiveAccents.Teal,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (block.promptText.isNotBlank()) {
                                                    Text(
                                                        text = block.promptText.replace('\n', ' '),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = cs.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(cs.surfaceContainerLowest)
                                                    .clickable {
                                                        onRequestEditBlockTemplate(currentDept, currentDisease, currentCategory, block)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "编辑模板内容",
                                                    tint = cs.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (!managementOnly) {
                                val chosenBlocks = currentCategory.blocks.filter { it.id in checkedIds }
                                OrionActionButton(
                                    text = if (chosenBlocks.size <= 1) "套用并开始录入" else "套用选中的 ${chosenBlocks.size} 个模块",
                                    icon = Icons.Rounded.AutoAwesome,
                                    enabled = chosenBlocks.isNotEmpty(),
                                    onClick = { onApplyTemplates(currentCategory.title, chosenBlocks) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // 底部轻量 JSON 导入/导出备份行
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OrionActionButton(
                                text = "导入模板库 JSON",
                                icon = Icons.Rounded.FileUpload,
                                tonal = true,
                                onClick = onImportTemplatesJson,
                                modifier = Modifier.weight(1f)
                            )
                            OrionActionButton(
                                text = "导出备份 JSON",
                                icon = Icons.Rounded.FileDownload,
                                tonal = true,
                                onClick = onExportTemplatesJson,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    // 自由空白块页签
                    OutlinedTextField(
                        value = blankTitle,
                        onValueChange = { blankTitle = it },
                        placeholder = { Text("例如：现病史、外院CT、家属沟通") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("归属阶段", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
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
                                    text = st.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Text("常用块标题（点选）", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PatientNotesStore.SUGGESTED_BLOCK_TITLES.forEach { preset ->
                            val active = blankTitle.trim() == preset
                            Surface(
                                onClick = { blankTitle = preset },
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
                        text = "创建空白块并录入",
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

@Composable
private fun SectionActionHeader(
    title: String,
    addLabel: String,
    canRename: Boolean,
    canDelete: Boolean,
    onAdd: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = cs.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (canRename) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHigh)
                    .clickable(onClick = onRename),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "重命名", tint = cs.onSurfaceVariant, modifier = Modifier.size(14.dp))
            }
        }
        if (canDelete) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHigh)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = cs.error.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
            }
        }
        SmallPillAction(label = addLabel, icon = Icons.Rounded.Add, onClick = onAdd)
    }
}

@Composable
private fun SmallPillAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(cs.primaryContainer.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = cs.onPrimaryContainer
        )
    }
}

/** 新建 / 重命名科室抽屉（新建时支持以任意已有科室模板为基础复制衍生） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun DepartmentEditSheet(
    editingDept: DepartmentNode?,
    departments: List<DepartmentNode>,
    onConfirmCreate: (name: String, cloneFromDeptId: String?) -> Unit,
    onConfirmRename: (deptId: String, newName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingDept?.id) { mutableStateOf(editingDept?.name.orEmpty()) }
    var cloneSourceId by remember(editingDept?.id) { mutableStateOf<String?>(null) }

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
                title = if (editingDept == null) "新建科室" else "重命名科室",
                subtitle = if (editingDept == null) {
                    "可从空白通用模板起步，或直接复制已有科室全部模板再修改"
                } else {
                    "修改当前科室显示名称，不影响其下已存模板"
                },
                icon = Icons.Rounded.Description,
                accent = cs.primary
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
                    label = { Text("科室名称") },
                    placeholder = { Text("例如：呼吸内科、消化内科、神经内科") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (editingDept == null) {
                    Text("模板起步方式（可基于已有科室复制衍生）", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val blankActive = cloneSourceId == null
                        Surface(
                            onClick = { cloneSourceId = null },
                            shape = CircleShape,
                            color = if (blankActive) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (blankActive) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = "仅带「通用模板」起步",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (blankActive) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (blankActive) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        departments.forEach { src ->
                            val active = cloneSourceId == src.id
                            Surface(
                                onClick = { cloneSourceId = src.id },
                                shape = CircleShape,
                                color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, tint = if (active) cs.onPrimaryContainer else cs.primary, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "复制「${src.name}」模板",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                OrionActionButton(
                    text = if (editingDept == null) "创建科室" else "保存名称",
                    icon = Icons.Rounded.Save,
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        if (editingDept == null) onConfirmCreate(name.trim(), cloneSourceId)
                        else onConfirmRename(editingDept.id, name.trim())
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 新建 / 重命名疾病谱抽屉（新建时支持选择任意科室任意已有病种深拷贝衍生） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun DiseaseEditSheet(
    targetDept: DepartmentNode,
    editingDisease: DiseaseNode?,
    allDepartments: List<DepartmentNode>,
    onConfirmCreate: (name: String, cloneDeptId: String?, cloneDiseaseId: String?) -> Unit,
    onConfirmRename: (newName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingDisease?.id) { mutableStateOf(editingDisease?.name.orEmpty()) }
    var cloneSource by remember(editingDisease?.id, targetDept.id) {
        mutableStateOf<Pair<String, String>?>(
            targetDept.diseases.firstOrNull { it.isGeneral }?.let { targetDept.id to it.id }
        )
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
                title = if (editingDisease == null) "新增疾病谱（${targetDept.name}）" else "重命名疾病谱",
                subtitle = if (editingDisease == null) {
                    "可以基于任意已有病种模板一键复制生成，后续逐块按需微调"
                } else {
                    "修改疾病谱显示名称"
                },
                icon = Icons.Rounded.AutoAwesome,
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
                    label = { Text("疾病谱名称") },
                    placeholder = { Text("例如：冠心病术后、肺炎、脑梗死、消化道出血") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (editingDisease == null) {
                    Text("基于已有模板复制衍生（点选蓝本）", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val blankSelected = cloneSource == null
                        Surface(
                            onClick = { cloneSource = null },
                            shape = CircleShape,
                            color = if (blankSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (blankSelected) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = "默认通用骨架",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (blankSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (blankSelected) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                        allDepartments.forEach { d ->
                            d.diseases.forEach { dis ->
                                val pair = d.id to dis.id
                                val active = cloneSource == pair
                                val label = if (allDepartments.size > 1) "${d.name} · ${dis.name}" else dis.name
                                Surface(
                                    onClick = { cloneSource = pair },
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
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                OrionActionButton(
                    text = if (editingDisease == null) "创建疾病谱模板" else "保存名称",
                    icon = Icons.Rounded.Save,
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        if (editingDisease == null) {
                            onConfirmCreate(name.trim(), cloneSource?.first, cloneSource?.second)
                        } else {
                            onConfirmRename(name.trim())
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 在指定疾病谱下新增病历文书分类 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun CreateDocCategorySheet(
    deptName: String,
    diseaseName: String,
    onConfirm: (title: String, deadlineHint: String, stage: RecordStage) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var deadlineHint by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(RecordStage.COURSE) }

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
                title = "新增病历文书分类",
                subtitle = "$deptName · $diseaseName",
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
                    label = { Text("文书分类名称") },
                    placeholder = { Text("例如：术前小结、转科记录、阶段小结") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deadlineHint,
                    onValueChange = { deadlineHint = it },
                    label = { Text("时限或简短说明（选填）") },
                    placeholder = { Text("例如：术前1天完成") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("默认归属阶段", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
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
                                text = st.label,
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
                    text = "创建文书分类",
                    icon = Icons.Rounded.Add,
                    enabled = title.trim().isNotEmpty(),
                    onClick = { onConfirm(title.trim(), deadlineHint.trim(), stage) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 新增 / 编辑具体分块模板内容（可编辑上方参考提示文本与是否直填正文） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun EditBlockTemplateSheet(
    categoryTitle: String,
    defaultStage: RecordStage,
    editingBlock: BlockTemplateNode?,
    onSave: (title: String, stage: RecordStage, promptText: String, prefillContent: Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingBlock?.id) { mutableStateOf(editingBlock?.title.orEmpty()) }
    var stage by remember(editingBlock?.id, defaultStage) { mutableStateOf(editingBlock?.stage ?: defaultStage) }
    var promptText by remember(editingBlock?.id) { mutableStateOf(editingBlock?.promptText.orEmpty()) }
    var prefillContent by remember(editingBlock?.id) { mutableStateOf(editingBlock?.prefillContent ?: false) }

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
                title = if (editingBlock == null) "新增模板块" else "编辑模板块",
                subtitle = "所属文书分类：$categoryTitle",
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
                    label = { Text("分块标题") },
                    placeholder = { Text("例如：现病史、既往史、体格检查") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("所属阶段", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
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
                                text = st.label,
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
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("模板参考提示 / 正文内容") },
                    placeholder = { Text("输入该模块的书写要点、参考模板或固定宣教文本…") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("套用时直接预填到正文框", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text(
                                "关闭：仅作上方提示，正文框保持空白方便语音输入；开启：直接填入正文（适合健康宣教）",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = prefillContent, onCheckedChange = { prefillContent = it })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onDelete != null) {
                        OrionActionButton(
                            text = "删除",
                            icon = Icons.Rounded.DeleteOutline,
                            onClick = onDelete,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.errorContainer,
                                contentColor = cs.onErrorContainer
                            ),
                            modifier = Modifier.weight(0.42f)
                        )
                    }
                    OrionActionButton(
                        text = if (editingBlock == null) "添加到模板库" else "保存修改",
                        icon = Icons.Rounded.Save,
                        enabled = title.trim().isNotEmpty(),
                        onClick = { onSave(title.trim(), stage, promptText, prefillContent) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
