package com.hidble.phonekeyboard.ui.expressive

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.CourseNoteGroup
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.clinical.AiPolishClient
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.DepartmentNode
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.DocCategoryNode
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.ThinkingEffort
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 全屏丝滑「三层可编辑临床模板库与管理页」：
 * 采用独立全屏 Surface + LazyColumn + 底部固定主动作栏，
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

    val categoryListState = rememberLazyListState()
    val activeCatIndex = currentDisease?.categories?.indexOfFirst { it.id == currentCategory?.id } ?: -1
    LaunchedEffect(currentDisease?.id, activeCatIndex) {
        if (activeCatIndex >= 0) {
            categoryListState.animateScrollToItem(activeCatIndex)
        }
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
                .imePadding()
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

            // 2. 中部丝滑滚动主体（纯 LazyColumn，无任何嵌套拖拽拦截）
            if (managementOnly || modeTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentDept != null && currentDisease != null) {
                        // 1. 科室选择区
                        item(key = "dept_section") {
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
                        }

                        // 2. 疾病谱选择区
                        item(key = "disease_section") {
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
                        }

                        // 3. 病历文书分类（横向自动滚入当前匹配项）
                        item(key = "category_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            }
                        }

                        // 4. 分块模板标题栏
                        if (currentCategory != null) {
                            item(key = "blocks_header") {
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
                            }

                            if (currentCategory.blocks.isEmpty()) {
                                item(key = "blocks_empty") {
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
                                }
                            } else {
                                items(currentCategory.blocks, key = { it.id }) { block ->
                                    val checked = block.id in checkedIds
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (!managementOnly && checked) {
                                            cs.primaryContainer.copy(alpha = 0.36f)
                                        } else {
                                            cs.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (!managementOnly && checked) cs.primary.copy(alpha = 0.32f)
                                            else cs.outlineVariant.copy(alpha = 0.25f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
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
                        }

                        // 管理模式底部 JSON 备份按钮（清晰短文案，绝不截断）
                        if (managementOnly) {
                            item(key = "backup_footer") {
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
                }

                // 3. 套用模式底部固定主操作栏（随时可点，无需滑到最底）
                if (!managementOnly && currentCategory != null) {
                    val chosenBlocks = currentCategory.blocks.filter { it.id in checkedIds }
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
                // 新建自由空白块页签
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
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

/**
 * 全屏「AI 病历润色设置页」（支持 DeepSeek 官方与任意 OpenAI 兼容接口）：
 *  - 一键拉取 `/models` 可用模型列表并手动点选（保留输入框兜底）；
 *  - 5 档思考强度选择（默认 / 关闭思考 / 轻度 / 中度 / 深度）；
 *  - 测试连接结果固定显示在底部按钮正上方，一眼可见。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun AiSettingsScreen(
    config: AiPolishConfig,
    availableModels: List<String>,
    fetchingModels: Boolean,
    modelsFetchStatus: Pair<Boolean, String>?,
    testing: Boolean,
    testStatus: Pair<Boolean, String>?,
    onFetchModels: (baseUrl: String, apiKey: String) -> Unit,
    onTestConnection: (AiPolishConfig) -> Unit,
    onSave: (AiPolishConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    // 关键修复：草稿编辑状态仅在进入页面时初始化一次，不绑定 remember(config)，
    // 彻底避免点「获取可用模型」更新缓存时把刚填还没保存的 API Key / Base URL 清空。
    var baseUrl by remember { mutableStateOf(config.baseUrl) }
    var apiKey by remember { mutableStateOf(config.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf(config.model) }
    var thinkingEffort by remember { mutableStateOf(config.thinkingEffort) }
    var systemPrompt by remember { mutableStateOf(config.systemPrompt) }
    var quickPolishPrompt by remember { mutableStateOf(config.quickPolishPrompt) }
    var blockPolishPrompt by remember { mutableStateOf(config.blockPolishPrompt) }
    var admissionSplitPrompt by remember { mutableStateOf(config.admissionSplitPrompt) }
    var firstCoursePrompt by remember { mutableStateOf(config.firstCoursePrompt) }
    var ddxPrompt by remember { mutableStateOf(config.ddxPrompt) }
    var expandedSceneId by remember { mutableStateOf<String?>(null) }

    // 合并动态拉取模型与常用推荐模型，方便直接点选
    val selectableModels = remember(availableModels, baseUrl) {
        if (availableModels.isNotEmpty()) {
            availableModels
        } else if (baseUrl.contains("deepseek.com", ignoreCase = true)) {
            listOf("deepseek-chat", "deepseek-reasoner")
        } else {
            emptyList()
        }
    }

    fun currentDraftConfig(): AiPolishConfig = AiPolishConfig(
        baseUrl = baseUrl.trim(),
        apiKey = apiKey.trim(),
        model = model.trim(),
        thinkingEffort = thinkingEffort,
        systemPrompt = systemPrompt.trim(),
        quickPolishPrompt = quickPolishPrompt.trim(),
        blockPolishPrompt = blockPolishPrompt.trim(),
        admissionSplitPrompt = admissionSplitPrompt.trim(),
        firstCoursePrompt = firstCoursePrompt.trim(),
        ddxPrompt = ddxPrompt.trim(),
        temperature = config.temperature,
        cachedModels = availableModels.ifEmpty { config.cachedModels }
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // 顶部栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("AI 配置", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    Text(
                        text = "接口、模型、思考强度与全部场景提示词/规则",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 隐私与安全说明卡
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "API Key 仅保存于本机私有目录，绝不上传第三方或写入运行日志；仅在您手动点击「AI 润色 / 获取模型 / 测试连接」时发起请求。临床使用请务必脱敏。",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface
                        )
                    }
                }

                // 1. 常用服务商预设
                Text("1. 服务商预设", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AiPolishStore.PRESETS.forEach { preset ->
                        val active = baseUrl.trim() == preset.baseUrl && model.trim() == preset.model
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                baseUrl = preset.baseUrl
                                model = preset.model
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = preset.label,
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
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("API Base URL") },
                    placeholder = { Text("https://api.deepseek.com") },
                    supportingText = { Text("接口：${AiPolishClient.resolveCompletionsUrl(baseUrl)}") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key（如 sk-...）") },
                    placeholder = { Text("填入 API Key") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "隐藏" else "显示", style = MaterialTheme.typography.labelMedium)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. 获取并手动点选可用模型
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2. 选择模型（点选或手动输入）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            if (!fetchingModels) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFetchModels(baseUrl.trim(), apiKey.trim())
                            }
                        },
                        enabled = !fetchingModels && apiKey.trim().isNotEmpty(),
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (fetchingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.8.dp,
                                    color = cs.onPrimaryContainer
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("获取中…", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("获取可用模型", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                            }
                        }
                    }
                }

                if (modelsFetchStatus != null) {
                    val (ok, msg) = modelsFetchStatus
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ok) ExpressiveAccents.Safe else cs.error
                    )
                }

                if (selectableModels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        selectableModels.take(24).forEach { m ->
                            val active = model.trim() == m
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    model = m
                                },
                                shape = CircleShape,
                                color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                            ) {
                                Text(
                                    text = m,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("当前选中模型 (Model)") },
                    placeholder = { Text("点上方「获取可用模型」后点选，或手填") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. 思考强度选择（支持 DeepSeek / OpenAI 兼容推理与混合思考模型）
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("3. 思考强度", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                    Text(
                        text = "${thinkingEffort.label}：${thinkingEffort.desc}（若服务端不支持将自动无感降级）",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ThinkingEffort.entries.forEach { eff ->
                        val active = thinkingEffort == eff
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                thinkingEffort = eff
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = eff.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // 4. 全局基础提示词（默认留空，适用全部 AI 场景；按需选用或自编）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4. 全局基础提示词（默认留空，适用全部场景）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (systemPrompt.isNotBlank()) {
                        Text(
                            text = "清空",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.error,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { systemPrompt = "" }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AiPolishStore.PROMPT_PRESETS.forEach { preset ->
                        val active = systemPrompt.trim() == preset.prompt.trim()
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                systemPrompt = preset.prompt
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = "选用：${preset.label}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                val matchedPreset = AiPolishStore.PROMPT_PRESETS.firstOrNull { it.prompt.trim() == systemPrompt.trim() }
                Text(
                    text = matchedPreset?.desc
                        ?: if (systemPrompt.isBlank()) "当前未设自定义提示词；可点上方「选用」快速填入预设，或在下方自由编写"
                        else "当前使用您的自定义提示词",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )

                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    placeholder = { Text("默认留空；可点上方预设一键填入，或输入适用于全部场景的通用文风与要求…") },
                    minLines = 3,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 5. 全部 5 处 AI 场景的专属提示词与规则（完全透明，点开即可查看/修改/恢复推荐/清空）
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "5. 各场景 AI 提示词与规则（点开查看/编辑）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary
                    )
                    Text(
                        text = "App 中所有用到 AI 的地方都在下方列出；可自由改写，改完点底部「保存配置」生效",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }

                ScenePromptAccordionCard(
                    title = "① 快速输入模式 · AI 润色",
                    contextSummary = "传入：上方规则 + 您在极简模式输入框里的文字；结果直接回填到输入框（支持撤销）。",
                    value = quickPolishPrompt,
                    defaultValue = AiPolishStore.DEFAULT_QUICK_POLISH_PROMPT,
                    expanded = expandedSceneId == "quick",
                    onToggle = { expandedSceneId = if (expandedSceneId == "quick") null else "quick" },
                    onValueChange = { quickPolishPrompt = it }
                )

                ScenePromptAccordionCard(
                    title = "② 单块病历编辑 · AI 润色（含诊疗计划）",
                    contextSummary = "传入：当前科室病种 + 分块标题 + 上方参考模板 + 质控要点 + 您的原始草稿 + 下方规则；结果回填当前分块正文（支持撤销）。",
                    value = blockPolishPrompt,
                    defaultValue = AiPolishStore.DEFAULT_BLOCK_POLISH_PROMPT,
                    expanded = expandedSceneId == "block",
                    onToggle = { expandedSceneId = if (expandedSceneId == "block") null else "block" },
                    onValueChange = { blockPolishPrompt = it }
                )

                ScenePromptAccordionCard(
                    title = "③ 入院大框 · AI 拆解填入各块",
                    contextSummary = "传入：顶部大框语音原文 + 模板库当前入院各块名称与参考模板 + 下方拆解规则 + 程序自动附加的回填格式协议；一次性解析后按块填入下方入院分块（支持防覆盖选择与整批撤销）。",
                    value = admissionSplitPrompt,
                    defaultValue = AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT,
                    expanded = expandedSceneId == "admission",
                    onToggle = { expandedSceneId = if (expandedSceneId == "admission") null else "admission" },
                    onValueChange = { admissionSplitPrompt = it }
                )

                ScenePromptAccordionCard(
                    title = "④ 首次病程 · 联动入院记录生成核心块",
                    contextSummary = "传入：该患者已录入的入院记录（或入院采集大框）+ 首次病程目标块模板 + 下方生成规则 + 回填格式协议；自动填入「病例特点 / 初步诊断 / 诊断依据」，诊疗计划保持留空（支持整批撤销）。",
                    value = firstCoursePrompt,
                    defaultValue = AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
                    expanded = expandedSceneId == "first_course",
                    onToggle = { expandedSceneId = if (expandedSceneId == "first_course") null else "first_course" },
                    onValueChange = { firstCoursePrompt = it }
                )

                ScenePromptAccordionCard(
                    title = "⑤ 鉴别诊断 · AI 润色 / 展开鉴别",
                    contextSummary = "传入：该患者入院记录 + 您在鉴别诊断框里语音口述的疾病名（留空时由 AI 依入院拟出常见鉴别）+ 下方规则；结果直接回填「鉴别诊断」块（支持撤销）。",
                    value = ddxPrompt,
                    defaultValue = AiPolishStore.DEFAULT_DDX_PROMPT,
                    expanded = expandedSceneId == "ddx",
                    onToggle = { expandedSceneId = if (expandedSceneId == "ddx") null else "ddx" },
                    onValueChange = { ddxPrompt = it }
                )
            }

            // 底部固定区：测试反馈横幅固定紧贴按钮上方（无需滚动，一眼看到！） + 测试连接 / 保存配置
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (testStatus != null) {
                        val (ok, msg) = testStatus
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (ok) ExpressiveAccents.Safe.copy(alpha = 0.16f) else cs.errorContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (ok) ExpressiveAccents.Safe else cs.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { if (!testing) onTestConnection(currentDraftConfig()) },
                            enabled = !testing && apiKey.trim().isNotEmpty(),
                            shape = CircleShape,
                            color = cs.secondaryContainer,
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 13.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = cs.onSecondaryContainer
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("测试中…", style = MaterialTheme.typography.labelLarge, color = cs.onSecondaryContainer)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("测试连接", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = cs.onSecondaryContainer)
                                }
                            }
                        }
                        OrionActionButton(
                            text = "保存配置",
                            icon = Icons.Rounded.Save,
                            onClick = { onSave(currentDraftConfig()) },
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }
            }
        }
    }
}

/** 折叠式分场景 AI 提示词与规则卡片（带自动上下文/填回说明、恢复推荐与清空） */
@Composable
private fun ScenePromptAccordionCard(
    title: String,
    contextSummary: String,
    value: String,
    defaultValue: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onValueChange: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val statusBadge = when {
        value.trim().isEmpty() -> "已留空"
        value.trim() == defaultValue.trim() -> "推荐规则"
        else -> "已自定义"
    }
    val badgeColor = when {
        value.trim().isEmpty() -> cs.onSurfaceVariant
        value.trim() == defaultValue.trim() -> cs.primary
        else -> ExpressiveAccents.Safe
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = 0.28f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    }
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.14f)) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 13.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = cs.secondaryContainer.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = contextSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        placeholder = { Text("留空时不附带此场景专属规则；可自行输入或点下方恢复推荐…") },
                        minLines = 3,
                        maxLines = 10,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (value.trim().isNotEmpty()) {
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.error,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onValueChange("") }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (value.trim() != defaultValue.trim()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "恢复推荐",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onValueChange(defaultValue) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 解析 yyyy-MM-dd HH:mm 到 Calendar，解析失败自动回退当前时间 */
private fun parseCourseDateTimeToCalendar(raw: String): Calendar {
    val cal = Calendar.getInstance()
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    val parsed = runCatching { fmt.parse(raw.trim()) }.getOrNull()
    if (parsed != null) cal.time = parsed
    return cal
}

/** 点选式病程日期时间选择器（日历弹窗 + 24小时时钟弹窗 + 今天/昨天/前天快选，无需手动打字） */
@Composable
private fun CourseDateTimePickerRow(
    dateTimeText: String,
    onDateTimeChange: (String) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val cal = remember(dateTimeText) { parseCourseDateTimeToCalendar(dateTimeText) }
    val fmtDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val fmtTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val fmtFull = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    val displayDate = fmtDate.format(cal.time)
    val displayTime = fmtTime.format(cal.time)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("病程日期时间（点选）", style = MaterialTheme.typography.titleSmall, color = cs.primary, modifier = Modifier.weight(1f))
            listOf(0 to "今天", -1 to "昨天", -2 to "前天").forEach { (offset, label) ->
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val target = Calendar.getInstance().apply {
                            if (offset != 0) add(Calendar.DAY_OF_YEAR, offset)
                            set(Calendar.HOUR_OF_DAY, cal.get(Calendar.HOUR_OF_DAY))
                            set(Calendar.MINUTE, cal.get(Calendar.MINUTE))
                        }
                        onDateTimeChange(fmtFull.format(target.time))
                    },
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val cur = parseCourseDateTimeToCalendar(dateTimeText)
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            cur.set(Calendar.YEAR, year)
                            cur.set(Calendar.MONTH, month)
                            cur.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                            onDateTimeChange(fmtFull.format(cur.time))
                        },
                        cur.get(Calendar.YEAR),
                        cur.get(Calendar.MONTH),
                        cur.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                shape = RoundedCornerShape(16.dp),
                color = cs.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                modifier = Modifier.weight(1.2f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DateRange, contentDescription = "选择日期", tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("日期", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(displayDate, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                }
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val cur = parseCourseDateTimeToCalendar(dateTimeText)
                    TimePickerDialog(
                        context,
                        { _, hourOfDay, minute ->
                            cur.set(Calendar.HOUR_OF_DAY, hourOfDay)
                            cur.set(Calendar.MINUTE, minute)
                            onDateTimeChange(fmtFull.format(cur.time))
                        },
                        cur.get(Calendar.HOUR_OF_DAY),
                        cur.get(Calendar.MINUTE),
                        true
                    ).show()
                },
                shape = RoundedCornerShape(16.dp),
                color = cs.secondaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.3f)),
                modifier = Modifier.weight(0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = "选择时间", tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("时间", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(displayTime, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                }
            }
        }
    }
}

/**
 * 新建按日期归档的「单次病程记录」抽屉：
 * - 临床标准 6 步顺位快选（首程 → 首次主治查房 → 首次主任查房 → 日常病程 → 主治查房 → 主任查房）；
 * - 点选式日历 + 24小时时钟选择日期时间；
 * - 勾选模板分块 + 支持直接输入新增自定义小病程模块名。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun AddCourseNoteSheet(
    patient: PatientRecord,
    disease: DiseaseNode,
    suggestedPreset: ClinicalTemplateCatalog.CourseTypePreset,
    onConfirm: (courseDate: String, courseTitle: String, templates: List<BlockTemplateNode>, customTitles: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedPreset by remember(suggestedPreset.id) { mutableStateOf(suggestedPreset) }
    var courseDate by remember { mutableStateOf(PatientNotesStore.currentCourseDateTimeString()) }
    var courseTitle by remember(suggestedPreset.id) { mutableStateOf(suggestedPreset.title) }

    val templateBlocks = remember(disease, selectedPreset) {
        ClinicalTemplateCatalog.blocksForCoursePreset(disease, selectedPreset)
    }
    var checkedIds by remember(templateBlocks) {
        mutableStateOf(templateBlocks.map { it.id }.toSet())
    }
    var customDraft by remember { mutableStateOf("") }
    var customTitles by remember { mutableStateOf<List<String>>(emptyList()) }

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
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            OrionSheetHeader(
                title = "添加按日期病程记录",
                subtitle = "${patient.displayTitle} · ${disease.name}（创建后默认折叠，点击展开小病程）",
                icon = Icons.Rounded.EditNote,
                accent = cs.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("1. 选择病程类型（按临床顺位快选）", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ClinicalTemplateCatalog.COURSE_TYPE_PRESETS.forEach { preset ->
                        val active = selectedPreset.id == preset.id
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedPreset = preset
                                courseTitle = preset.title
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // 2. 点选式日期时间 + 可改病程标题
                CourseDateTimePickerRow(
                    dateTimeText = courseDate,
                    onDateTimeChange = { courseDate = it }
                )

                OutlinedTextField(
                    value = courseTitle,
                    onValueChange = { courseTitle = it },
                    label = { Text("病程标题（可自由改名）") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. 勾选小病程分块 + 自定义新增小模块名
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. 包含的小病程模块（${checkedIds.size + customTitles.size} 块）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (checkedIds.isNotEmpty()) "取消模板" else "全选模板",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                checkedIds = if (checkedIds.isNotEmpty()) emptySet() else templateBlocks.map { it.id }.toSet()
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp)),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    templateBlocks.forEach { blk ->
                        val checked = blk.id in checkedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (checked) cs.primaryContainer.copy(alpha = 0.36f) else cs.surfaceContainerHigh)
                                .clickable {
                                    checkedIds = if (checked) checkedIds - blk.id else checkedIds + blk.id
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (checked) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = blk.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 自定义小病程名称输入框（支持自由添加）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDraft,
                        onValueChange = { customDraft = it },
                        placeholder = { Text("自定义小病程名称，如：会诊意见") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            val clean = customDraft.trim()
                            if (clean.isNotEmpty()) {
                                customTitles = customTitles + clean
                                customDraft = ""
                            }
                        },
                        enabled = customDraft.trim().isNotEmpty(),
                        shape = CircleShape,
                        color = if (customDraft.trim().isNotEmpty()) cs.primaryContainer else cs.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("添加", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                        }
                    }
                }

                if (customTitles.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customTitles.forEachIndexed { idx, ct ->
                            Surface(shape = CircleShape, color = cs.secondaryContainer) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ct, style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "移除",
                                        tint = cs.onSecondaryContainer,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                customTitles = customTitles.filterIndexed { i, _ -> i != idx }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                val chosenTemplates = templateBlocks.filter { it.id in checkedIds }
                val totalSelected = chosenTemplates.size + customTitles.size + if (customDraft.trim().isNotEmpty()) 1 else 0
                OrionActionButton(
                    text = if (totalSelected == 0) "创建空白病程记录" else "创建本次病程（$totalSelected 块）",
                    icon = Icons.Rounded.Add,
                    enabled = courseTitle.trim().isNotEmpty(),
                    onClick = {
                        val finalCustom = (customTitles + customDraft.trim()).filter { it.isNotEmpty() }
                        onConfirm(courseDate.trim(), courseTitle.trim(), chosenTemplates, finalCustom)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 修改单次病程的日期时间与名称（点选式日期时间） */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditCourseMetaSheet(
    group: CourseNoteGroup,
    onConfirm: (newDate: String, newTitle: String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dateText by remember(group.groupId) { mutableStateOf(group.dateText) }
    var titleText by remember(group.groupId) { mutableStateOf(group.title) }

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
                title = "修改病程日期与标题",
                subtitle = "点选日期与时间后将自动按时间轴排序",
                icon = Icons.Rounded.Edit,
                accent = cs.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CourseDateTimePickerRow(
                    dateTimeText = dateText,
                    onDateTimeChange = { dateText = it }
                )
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("病程标题") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OrionActionButton(
                    text = "保存修改",
                    icon = Icons.Rounded.Save,
                    enabled = titleText.trim().isNotEmpty(),
                    onClick = { onConfirm(dateText.trim(), titleText.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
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
                            d.diseases
                                .filterNot { d.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID && it.isGeneral }
                                .forEach { dis ->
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
