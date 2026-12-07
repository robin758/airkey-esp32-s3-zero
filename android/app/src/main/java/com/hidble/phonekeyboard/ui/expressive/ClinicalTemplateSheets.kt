package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.clinical.AiContextFlags
import com.hidble.phonekeyboard.clinical.AiSceneModes
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.DepartmentNode
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.DocCategoryNode
import com.hidble.phonekeyboard.clinical.RecordStage

/**
 * 全屏丝滑「三层可编辑临床模板库与管理页」：
 * 采用独立全屏 Surface + 轻量单次布局 verticalScroll + 底部固定主动作栏，
 * 彻底消除 ModalBottomSheet 拖拽手势冲突导致的滑顶/滑底顿挫，
 * 同时无缝服务「首页套用模板/加块」与「设置 → 临床模板库管理」。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateLibraryScreen(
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
    onRequestRenameDocCategory: (DepartmentNode, DiseaseNode, DocCategoryNode) -> Unit,
    onRequestDeleteDocCategory: (DepartmentNode, DiseaseNode, DocCategoryNode) -> Unit,
    onRequestAddBlockTemplate: (DepartmentNode, DiseaseNode, DocCategoryNode) -> Unit,
    onRequestEditBlockTemplate: (DepartmentNode, DiseaseNode, DocCategoryNode, BlockTemplateNode) -> Unit,
    onExportTemplatesJson: () -> Unit,
    onImportTemplatesJson: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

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

    val listScrollState = rememberScrollState()
    val categoryListState = rememberLazyListState()
    val activeCatIndex = currentDisease?.categories?.indexOfFirst { it.id == currentCategory?.id } ?: -1
    LaunchedEffect(currentDisease?.id, activeCatIndex) {
        if (activeCatIndex >= 0) {
            categoryListState.animateScrollToItem(activeCatIndex)
        }
    }

    val chosenBlocks = remember(currentCategory, checkedIds) {
        currentCategory?.blocks?.filter { it.id in checkedIds }.orEmpty()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. 顶部固定导航栏（返回 + 标题 + 紧凑导入/导出 JSON）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (managementOnly) "临床模板库管理" else "模板库 / 添加信息块",
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (managementOnly) {
                            "共 ${departments.size} 个科室 · 支持增删改与复制衍生"
                        } else {
                            "当前：${patient?.displayTitle.orEmpty()} · 上框提示，下框语音录入"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                FilledTonalIconButton(
                    onClick = onImportTemplatesJson,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = "导入 JSON", modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                FilledTonalIconButton(
                    onClick = onExportTemplatesJson,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = "导出 JSON", modifier = Modifier.size(18.dp))
                }
            }

            // 非管理模式下提供极简 2 选 1 切换：临床模板库 / 新建空白块
            if (!managementOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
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

            // 2. 中部丝滑滚动主体（采用预截断轻量卡片 + 单次布局 verticalScroll，避免 LazyColumn 滑底冷加载长模板文本与顶部 LazyRow 反复回收掉帧）
            if (managementOnly || modeTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(listScrollState)
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentDept != null && currentDisease != null) {
                        // 1. 科室选择区
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        }

                        // 2. 疾病谱选择区
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        }

                        // 3. 病历文书分类（横向自动滚入当前匹配项）
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionActionHeader(
                                title = "3. 病历文书分类",
                                addLabel = "分类",
                                canRename = currentCategory != null,
                                canDelete = currentCategory != null && currentDisease.categories.size > 1,
                                onAdd = { onRequestCreateDocCategory(currentDept, currentDisease) },
                                onRename = {
                                    if (currentCategory != null) {
                                        onRequestRenameDocCategory(currentDept, currentDisease, currentCategory)
                                    }
                                },
                                onDelete = {
                                    if (currentCategory != null) {
                                        onRequestDeleteDocCategory(currentDept, currentDisease, currentCategory)
                                    }
                                }
                            )
                            LazyRow(
                                state = categoryListState,
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = currentDisease.categories,
                                    key = { cat -> cat.id },
                                    contentType = { "doc_category_chip" }
                                ) { cat ->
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
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (active) cs.primary.copy(alpha = 0.16f) else cs.surfaceContainerLowest)
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = cat.stage.shortLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant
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
                        }

                        // 4. 分块模板标题栏与轻量卡片列表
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
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cs.surfaceContainerHigh)
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        text = "该文书分类下暂无模板块，点击右上角「+ 模板块」即可添加。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            } else {
                                currentCategory.blocks.forEach { block ->
                                    val checked = block.id in checkedIds
                                    TemplateBlockItemCard(
                                        block = block,
                                        checked = checked,
                                        managementOnly = managementOnly,
                                        onToggleOrOpen = {
                                            if (managementOnly) {
                                                onRequestEditBlockTemplate(currentDept, currentDisease, currentCategory, block)
                                            } else {
                                                checkedIds = if (checked) checkedIds - block.id else checkedIds + block.id
                                            }
                                        },
                                        onEdit = {
                                            onRequestEditBlockTemplate(currentDept, currentDisease, currentCategory, block)
                                        }
                                    )
                                }
                            }
                        }

                        // 管理模式底部 JSON 备份按钮（清晰短文案，绝不截断）
                        if (managementOnly) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OrionActionButton(
                                    text = "导入 JSON",
                                    icon = Icons.Rounded.FileUpload,
                                    tonal = true,
                                    onClick = onImportTemplatesJson,
                                    modifier = Modifier.weight(1f)
                                )
                                OrionActionButton(
                                    text = "导出 JSON",
                                    icon = Icons.Rounded.FileDownload,
                                    tonal = true,
                                    onClick = onExportTemplatesJson,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 3. 套用模式底部固定主操作栏（随时可点，无需滑到最底）
                if (!managementOnly && currentCategory != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            OrionActionButton(
                                text = if (chosenBlocks.size <= 1) "套用并开始录入" else "套用选中的 ${chosenBlocks.size} 个模块",
                                icon = Icons.Rounded.AutoAwesome,
                                enabled = chosenBlocks.isNotEmpty(),
                                onClick = { onApplyTemplates(currentCategory.title, chosenBlocks) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                // 新建自由空白块页签（仅含输入框的页签启用 imePadding，避免模板列表态产生多余 Insets 重测）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = blankTitle,
                        onValueChange = { blankTitle = it },
                        label = { Text("信息块标题") },
                        placeholder = { Text("例如：现病史、外院CT、家属沟通") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("归属栏目", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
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
                    Spacer(Modifier.weight(1f, fill = false))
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

/** O(1) 截断模板预览文本：最多扫描前 maxChars 个非冗余字符，避免对 500–800 字长模板做全量断行排版引起滚底卡顿 */
private fun compactTemplatePreview(raw: String, maxChars: Int = 88): String {
    if (raw.isBlank()) return ""
    val sb = StringBuilder(minOf(raw.length, maxChars + 1))
    var prevSpace = true
    var truncated = false
    for (i in raw.indices) {
        val ch = raw[i]
        if (ch == '\n' || ch == '\r' || ch == '\t' || ch == ' ') {
            if (!prevSpace && sb.isNotEmpty()) {
                sb.append(' ')
                prevSpace = true
            }
        } else {
            if (sb.length >= maxChars) {
                truncated = true
                break
            }
            sb.append(ch)
            prevSpace = false
        }
    }
    val out = sb.toString().trimEnd()
    return if (truncated) "$out…" else out
}

@Composable
private fun TemplateBlockItemCard(
    block: BlockTemplateNode,
    checked: Boolean,
    managementOnly: Boolean,
    onToggleOrOpen: () -> Unit,
    onEdit: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val previewText = remember(block.id, block.promptText) {
        compactTemplatePreview(block.promptText)
    }
    val cardShape = RoundedCornerShape(18.dp)
    val bgColor = if (!managementOnly && checked) {
        cs.primaryContainer.copy(alpha = 0.36f)
    } else {
        cs.surfaceContainerLow
    }
    val borderColor = if (!managementOnly && checked) {
        cs.primary.copy(alpha = 0.32f)
    } else {
        cs.outlineVariant.copy(alpha = 0.25f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(bgColor)
            .border(1.dp, borderColor, cardShape)
            .clickable(onClick = onToggleOrOpen)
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
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ExpressiveAccents.Teal.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "直填正文",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ExpressiveAccents.Teal
                        )
                    }
                }
                if (block.aiSceneMode != AiSceneModes.AUTO || block.aiContextFlags.isNotEmpty()) {
                    val aiBadge = remember(block.aiSceneMode, block.aiContextFlags) {
                        if (block.aiSceneMode != AiSceneModes.AUTO) {
                            AiSceneModes.shortLabelOf(block.aiSceneMode)
                        } else {
                            "AI+${block.aiContextFlags.size}项"
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ExpressiveAccents.Indigo.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = aiBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ExpressiveAccents.Indigo
                        )
                    }
                }
            }
            if (previewText.isNotEmpty()) {
                Text(
                    text = previewText,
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
                .size(36.dp)
                .clip(CircleShape)
                .background(cs.surfaceContainerLowest)
                .clickable(onClick = onEdit),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "编辑模板内容",
                tint = cs.primary,
                modifier = Modifier.size(16.dp)
            )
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
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHigh)
                    .clickable(onClick = onRename),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "重命名", tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
            }
        }
        if (canDelete) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHigh)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = cs.error.copy(alpha = 0.8f), modifier = Modifier.size(15.dp))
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
                .imePadding()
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
                                text = "基于「通用模板」起步",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (blankActive) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (blankActive) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        departments.filterNot { it.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID }.forEach { src ->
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
    var blueprintDeptId by remember(editingDisease?.id, targetDept.id) { mutableStateOf(targetDept.id) }
    val blueprintDept = allDepartments.firstOrNull { it.id == blueprintDeptId } ?: targetDept

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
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
                    if (allDepartments.size > 1) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(allDepartments, key = { it.id }) { d ->
                                val activeDept = d.id == blueprintDept.id
                                Surface(
                                    onClick = { blueprintDeptId = d.id },
                                    shape = CircleShape,
                                    color = if (activeDept) cs.secondaryContainer else cs.surfaceContainerHigh,
                                    border = if (activeDept) BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)) else null
                                ) {
                                    Text(
                                        text = d.name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (activeDept) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (activeDept) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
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
                        blueprintDept.diseases
                            .filterNot { blueprintDept.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID && it.isGeneral }
                            .forEach { dis ->
                                val pair = blueprintDept.id to dis.id
                                val active = cloneSource == pair
                                Surface(
                                    onClick = { cloneSource = pair },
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
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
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

/** 在指定疾病谱下新增 / 重命名病历文书分类 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun CreateDocCategorySheet(
    deptName: String,
    diseaseName: String,
    editingCategory: DocCategoryNode? = null,
    onConfirm: (title: String, deadlineHint: String, stage: RecordStage) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingCategory?.id) { mutableStateOf(editingCategory?.title.orEmpty()) }
    var deadlineHint by remember(editingCategory?.id) { mutableStateOf(editingCategory?.deadlineHint.orEmpty()) }
    var stage by remember(editingCategory?.id) { mutableStateOf(editingCategory?.stage ?: RecordStage.COURSE) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = if (editingCategory == null) "新增病历文书分类" else "重命名病历文书分类",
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
                if (editingCategory == null) {
                    Text("默认归属栏目", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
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
                }
                OrionActionButton(
                    text = if (editingCategory == null) "创建文书分类" else "保存修改",
                    icon = if (editingCategory == null) Icons.Rounded.Add else Icons.Rounded.Save,
                    enabled = title.trim().isNotEmpty(),
                    onClick = { onConfirm(title.trim(), deadlineHint.trim(), stage) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 新增 / 编辑具体分块模板内容（可编辑上方参考提示文本、是否直填正文与可选 AI 角色/上下文绑定） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun EditBlockTemplateSheet(
    categoryTitle: String,
    defaultStage: RecordStage,
    editingBlock: BlockTemplateNode?,
    onSave: (
        title: String,
        stage: RecordStage,
        promptText: String,
        prefillContent: Boolean,
        aiSceneMode: String,
        aiContextFlags: List<String>
    ) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingBlock?.id) { mutableStateOf(editingBlock?.title.orEmpty()) }
    var stage by remember(editingBlock?.id, defaultStage) { mutableStateOf(editingBlock?.stage ?: defaultStage) }
    var promptText by remember(editingBlock?.id) { mutableStateOf(editingBlock?.promptText.orEmpty()) }
    var prefillContent by remember(editingBlock?.id) { mutableStateOf(editingBlock?.prefillContent ?: false) }
    var aiSceneMode by remember(editingBlock?.id) {
        mutableStateOf(AiSceneModes.normalize(editingBlock?.aiSceneMode))
    }
    var aiContextFlags by remember(editingBlock?.id) {
        mutableStateOf(AiContextFlags.sanitize(editingBlock?.aiContextFlags.orEmpty()).toSet())
    }
    var aiBindingExpanded by remember(editingBlock?.id) {
        mutableStateOf(
            AiSceneModes.normalize(editingBlock?.aiSceneMode) != AiSceneModes.AUTO ||
                editingBlock?.aiContextFlags.orEmpty().isNotEmpty()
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
                .imePadding()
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
                Text("所属栏目", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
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
                            .toggleable(
                                value = prefillContent,
                                role = Role.Switch,
                                onValueChange = { prefillContent = it }
                            )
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
                        Switch(checked = prefillContent, onCheckedChange = null)
                    }
                }
                val hasCustomAiBinding = aiSceneMode != AiSceneModes.AUTO || aiContextFlags.isNotEmpty()
                val aiBindingSummary = buildString {
                    if (aiSceneMode != AiSceneModes.AUTO) {
                        append(AiSceneModes.shortLabelOf(aiSceneMode))
                    } else {
                        append("默认自动识别")
                    }
                    if (aiContextFlags.isNotEmpty()) {
                        append(" · 额外带入 ${aiContextFlags.size} 项上下文")
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    border = if (hasCustomAiBinding) BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)) else null
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { aiBindingExpanded = !aiBindingExpanded }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (hasCustomAiBinding) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "AI 规则与自动上下文（选填）",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = aiBindingSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasCustomAiBinding) cs.primary else cs.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (aiBindingExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (aiBindingExpanded) "收起" else "展开",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        AnimatedVisibility(visible = aiBindingExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "一般常规分块保持「自动识别」即可；「其他」栏目自建新文书（如术前小结、转科记录、阶段小结）可按需指定 AI 规则并勾选要自动带入的前文。",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text("指定 AI 规则", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.primary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    AiSceneModes.BLOCK_OPTIONS.forEach { opt ->
                                        val active = aiSceneMode == opt.id
                                        Surface(
                                            onClick = { aiSceneMode = opt.id },
                                            shape = CircleShape,
                                            color = if (active) cs.primaryContainer else cs.surfaceContainerLow,
                                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                        ) {
                                            Text(
                                                text = opt.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Text("自动带入患者上下文（可多选）", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.primary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    AiContextFlags.ALL_OPTIONS.forEach { ctxOpt ->
                                        val checked = ctxOpt.id in aiContextFlags
                                        Surface(
                                            onClick = {
                                                aiContextFlags = if (checked) aiContextFlags - ctxOpt.id else aiContextFlags + ctxOpt.id
                                            },
                                            shape = CircleShape,
                                            color = if (checked) cs.secondaryContainer else cs.surfaceContainerLow,
                                            border = if (checked) BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)) else null
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                    contentDescription = null,
                                                    tint = if (checked) cs.primary else cs.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = ctxOpt.label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (checked) cs.onSecondaryContainer else cs.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                                if (hasCustomAiBinding) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Text(
                                            text = "恢复默认自动",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.primary,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    aiSceneMode = AiSceneModes.AUTO
                                                    aiContextFlags = emptySet()
                                                }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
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
                        onClick = {
                            onSave(
                                title.trim(),
                                stage,
                                promptText,
                                prefillContent,
                                aiSceneMode,
                                aiContextFlags.toList()
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
