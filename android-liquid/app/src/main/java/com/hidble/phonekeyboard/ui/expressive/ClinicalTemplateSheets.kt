package com.hidble.phonekeyboard.ui.expressive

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.hidble.phonekeyboard.ui.liquid.components.GlassDetailTopBar
import com.hidble.phonekeyboard.ui.liquid.components.GlassHazeTopBarContainer
import com.hidble.phonekeyboard.ui.liquid.foundation.AmbientThemeGlow
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassIconButton
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScreenBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.airkeyLayerBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * 全屏「三层可编辑临床模板库与管理页」：
 * - 套用态（!managementOnly）默认隐藏全部 CRUD 与导入导出按钮，顶栏提供「管理」一键切换；
 * - 模板块列表采用 M3 单层分段卡片，去掉行内多枚彩色胶囊与重复描边。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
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
    var manageControlsVisible by remember(managementOnly) { mutableStateOf(managementOnly) }
    val showCrud = managementOnly || manageControlsVisible

    val blockIds = remember(currentCategory) { currentCategory?.blocks?.map { it.id }.orEmpty() }
    var checkedIds by remember(currentCategory?.id, blockIds) { mutableStateOf(blockIds.toSet()) }

    var blankTitle by remember { mutableStateOf("") }
    var blankStage by remember(defaultStage) { mutableStateOf(defaultStage) }

    val listScrollState = rememberScrollState()
    val blankScrollState = rememberScrollState()
    val categoryListState = rememberLazyListState()
    val density = LocalDensity.current
    val hazeState = rememberHazeState()
    val screenBackdrop = rememberAirkeyBackdrop(cs.background)
    val glassEnabled = LocalLiquidGlassEnabled.current
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val activeScrollValue by remember {
        derivedStateOf { if (managementOnly || modeTab == 0) listScrollState.value else blankScrollState.value }
    }
    val atTop by remember { derivedStateOf { activeScrollValue <= 8 } }
    val topSpacerDp = with(density) { topBarHeightPx.toDp() }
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
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AmbientThemeGlow(
                    tint = cs.primary,
                    modifier = Modifier.graphicsLayer {
                        translationY = -activeScrollValue.toFloat().coerceAtMost(size.height)
                    }
                )

                // 2. 中部滚动主体
                if (managementOnly || modeTab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                            .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(screenBackdrop) else Modifier)
                            .verticalScroll(listScrollState)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = if (topBarHeightPx > 0) topSpacerDp + 8.dp else 132.dp,
                                bottom = 24.dp
                            ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentDept != null && currentDisease != null) {
                        // 科室选择区（非管理态仅 1 个科室时自动隐藏）
                        if (showCrud || departments.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                SectionActionHeader(
                                    title = "科室",
                                    addLabel = "科室",
                                    showCrud = showCrud,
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
                                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = dept.name,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 疾病谱选择区
                        if (showCrud || currentDept.diseases.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                SectionActionHeader(
                                    title = "疾病谱（${currentDept.name}）",
                                    addLabel = "病种",
                                    showCrud = showCrud,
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
                                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = dis.name,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 病历文书分类（横向卡片，去内部阶段胶囊，直接内联副标题）
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            SectionActionHeader(
                                title = "文书分类",
                                addLabel = "分类",
                                showCrud = showCrud,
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
                                    val catMeta = buildString {
                                        append(cat.stage.shortLabel)
                                        append(" · ")
                                        append(cat.deadlineHint.ifBlank { "${cat.blocks.size}块" })
                                    }
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectCategory(cat)
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (active) cs.primaryContainer else cs.surfaceContainerLowest,
                                        border = if (active) BorderStroke(1.dp, cs.primary.copy(alpha = 0.55f)) else null
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = cat.title,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (active) cs.onPrimaryContainer else cs.onSurface
                                            )
                                            Text(
                                                text = catMeta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) cs.onPrimaryContainer.copy(alpha = 0.78f) else cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 分块模板列表（M3 单层分段卡片）
                        if (currentCategory != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (managementOnly) {
                                        "模板块（${currentCategory.blocks.size}）"
                                    } else {
                                        "勾选套用（${checkedIds.size}/${currentCategory.blocks.size}）"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!managementOnly && currentCategory.blocks.isNotEmpty()) {
                                    Text(
                                        text = if (checkedIds.size == currentCategory.blocks.size) "全不选" else "全选",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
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
                                if (showCrud) {
                                    SmallPillAction(
                                        label = "模板块",
                                        icon = AirkeyIcons.Add,
                                        onClick = { onRequestAddBlockTemplate(currentDept, currentDisease, currentCategory) }
                                    )
                                }
                            }

                            if (currentCategory.blocks.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surfaceContainerLowest
                                ) {
                                    Text(
                                        text = if (showCrud) {
                                            "该分类暂无模板块，点击右上角「+ 模板块」添加。"
                                        } else {
                                            "该分类暂无模板块，可点右上角「管理」添加。"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    currentCategory.blocks.forEachIndexed { idx, block ->
                                        val checked = block.id in checkedIds
                                        TemplateBlockItemCard(
                                            block = block,
                                            checked = checked,
                                            managementOnly = managementOnly,
                                            showEditIcon = showCrud,
                                            shape = segmentedCardShape(idx, currentCategory.blocks.lastIndex, outerCorner = 20.dp, innerCorner = 4.dp),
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
                        }
                    }
                    }
                } else {
                    // 新建自由空白块页签
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                            .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(screenBackdrop) else Modifier)
                            .imePadding()
                            .verticalScroll(blankScrollState)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = if (topBarHeightPx > 0) topSpacerDp + 8.dp else 132.dp,
                                bottom = 16.dp
                            ),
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
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        RecordStage.entries.forEach { st ->
                            val active = blankStage == st
                            Surface(
                                onClick = { blankStage = st },
                                shape = CircleShape,
                                color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Text("常用标题", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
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
                                    color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f, fill = false))
                    OrionActionButton(
                        text = "创建空白块并录入",
                        icon = AirkeyIcons.Add,
                        enabled = blankTitle.trim().isNotEmpty(),
                        onClick = { onCreateBlankBlock(blankTitle.trim(), blankStage) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                }

                // 顶部悬浮 Haze 2.2 毛玻璃顶栏 + 圆形液态玻璃按钮
                GlassHazeTopBarContainer(
                    hazeState = hazeState,
                    atTop = atTop,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarHeightPx = it.height }
                ) {
                    CompositionLocalProvider(
                        LocalScreenBackdrop provides if (glassEnabled) screenBackdrop else null
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            GlassDetailTopBar(
                                title = if (managementOnly) "临床模板库管理" else "模板库 / 加块",
                                subtitle = if (managementOnly) {
                                    "${departments.size} 个科室 · 支持编辑与 JSON 备份"
                                } else {
                                    patient?.displayTitle.orEmpty().ifBlank { "选择模板套用或新建空白块" }
                                },
                                onBack = onDismiss
                            ) {
                                if (showCrud) {
                                    Spacer(Modifier.width(4.dp))
                                    LiquidGlassIconButton(
                                        icon = AirkeyIcons.FileUpload,
                                        contentDescription = "导入 JSON",
                                        modifier = Modifier.size(36.dp),
                                        iconSize = 17.dp,
                                        onClick = onImportTemplatesJson
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    LiquidGlassIconButton(
                                        icon = AirkeyIcons.FileDownload,
                                        contentDescription = "导出 JSON",
                                        modifier = Modifier.size(36.dp),
                                        iconSize = 17.dp,
                                        onClick = onExportTemplatesJson
                                    )
                                }
                                if (!managementOnly && modeTab == 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            manageControlsVisible = !manageControlsVisible
                                        },
                                        shape = CircleShape,
                                        color = if (manageControlsVisible) cs.primaryContainer else cs.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = if (manageControlsVisible) "完成" else "管理",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (manageControlsVisible) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            if (!managementOnly) {
                                val tabOptions = listOf("临床模板库", "新建空白块")
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                                ) {
                                    tabOptions.forEachIndexed { idx, label ->
                                        SegmentedButton(
                                            selected = modeTab == idx,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                modeTab = idx
                                            },
                                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabOptions.size),
                                            icon = {},
                                            label = { Text(label, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. 套用模式底部固定主操作栏
            if ((managementOnly || modeTab == 0) && !managementOnly && currentCategory != null) {
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cs.surfaceContainerLow
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        OrionActionButton(
                            text = if (chosenBlocks.size <= 1) "套用并开始录入" else "套用选中的 ${chosenBlocks.size} 块",
                            icon = AirkeyIcons.AutoAwesome,
                            enabled = chosenBlocks.isNotEmpty(),
                            onClick = { onApplyTemplates(currentCategory.title, chosenBlocks) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/** O(1) 截断模板预览文本：最多扫描前 maxChars 个非冗余字符 */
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
    showEditIcon: Boolean,
    shape: Shape,
    onToggleOrOpen: () -> Unit,
    onEdit: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val previewText = remember(block.id, block.promptText) {
        compactTemplatePreview(block.promptText)
    }
    val metaHint = remember(block.prefillContent, block.aiSceneMode, block.aiContextFlags) {
        buildList {
            if (block.prefillContent) add("直填")
            if (block.aiSceneMode != AiSceneModes.AUTO) {
                add(AiSceneModes.shortLabelOf(block.aiSceneMode))
            } else if (block.aiContextFlags.isNotEmpty()) {
                add("AI+${block.aiContextFlags.size}项")
            }
        }.joinToString(" · ")
    }
    val bgColor = if (!managementOnly && checked) {
        cs.primaryContainer.copy(alpha = 0.30f)
    } else {
        cs.surfaceContainerLowest
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = bgColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleOrOpen)
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!managementOnly) {
                Icon(
                    imageVector = if (checked) AirkeyIcons.CheckBox else AirkeyIcons.CheckBoxOutlineBlank,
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
                    if (metaHint.isNotEmpty()) {
                        Text(
                            text = metaHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                            maxLines = 1
                        )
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
            if (showEditIcon) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEdit),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AirkeyIcons.Edit,
                        contentDescription = "编辑模板内容",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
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
    showCrud: Boolean,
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
        if (showCrud) {
            if (canRename) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .clickable(onClick = onRename),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(AirkeyIcons.Edit, contentDescription = "重命名", tint = cs.onSurfaceVariant, modifier = Modifier.size(14.dp))
                }
            }
            if (canDelete) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(AirkeyIcons.DeleteOutline, contentDescription = "删除", tint = cs.error.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                }
            }
            SmallPillAction(label = addLabel, icon = AirkeyIcons.Add, onClick = onAdd)
        }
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

/** 新建 / 重命名科室抽屉 */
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
    var name by remember(editingDept?.id) { mutableStateOf(editingDept?.name.orEmpty()) }
    var cloneSourceId by remember(editingDept?.id) { mutableStateOf<String?>(null) }

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true, spacedBy = 14.dp, bottomPadding = 26.dp) {
        OrionSheetHeader(
            title = if (editingDept == null) "新建科室" else "重命名科室",
            subtitle = if (editingDept == null) {
                "可从通用模板起步，或复制已有科室模板"
            } else {
                "修改显示名称，不影响其下已存模板"
            },
            icon = AirkeyIcons.Description,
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
                placeholder = { Text("如：呼吸内科、消化内科") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (editingDept == null) {
                Text("模板起步方式", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val blankActive = cloneSourceId == null
                    Surface(
                        onClick = { cloneSourceId = null },
                        shape = CircleShape,
                        color = if (blankActive) cs.primaryContainer else cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = "通用模板起步",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (blankActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (blankActive) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    departments.filterNot { it.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID }.forEach { src ->
                        val active = cloneSourceId == src.id
                        Surface(
                            onClick = { cloneSourceId = src.id },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AirkeyIcons.ContentCopy, null, tint = if (active) cs.onPrimaryContainer else cs.primary, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "复制「${src.name}」",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            OrionActionButton(
                text = if (editingDept == null) "创建科室" else "保存名称",
                icon = AirkeyIcons.Save,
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

/** 新建 / 重命名疾病谱抽屉 */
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
    var name by remember(editingDisease?.id) { mutableStateOf(editingDisease?.name.orEmpty()) }
    var cloneSource by remember(editingDisease?.id, targetDept.id) {
        mutableStateOf<Pair<String, String>?>(
            targetDept.diseases.firstOrNull { it.isGeneral }?.let { targetDept.id to it.id }
        )
    }
    var blueprintDeptId by remember(editingDisease?.id, targetDept.id) { mutableStateOf(targetDept.id) }
    val blueprintDept = allDepartments.firstOrNull { it.id == blueprintDeptId } ?: targetDept

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true, spacedBy = 14.dp, bottomPadding = 26.dp) {
        OrionSheetHeader(
            title = if (editingDisease == null) "新增疾病谱（${targetDept.name}）" else "重命名疾病谱",
            subtitle = if (editingDisease == null) "可基于已有病种模板复制生成" else "修改显示名称",
            icon = AirkeyIcons.AutoAwesome,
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
                label = { Text("疾病谱名称") },
                placeholder = { Text("如：冠心病术后、肺炎、脑梗死") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (editingDisease == null) {
                Text("复制蓝本", style = MaterialTheme.typography.labelMedium, color = cs.primary)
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
                                color = if (activeDept) cs.secondaryContainer else cs.surfaceContainerHigh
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
                        color = if (blankSelected) cs.primaryContainer else cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = "默认通用骨架",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (blankSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (blankSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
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
                                color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = dis.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                }
            }
            OrionActionButton(
                text = if (editingDisease == null) "创建疾病谱" else "保存名称",
                icon = AirkeyIcons.Save,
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
    var title by remember(editingCategory?.id) { mutableStateOf(editingCategory?.title.orEmpty()) }
    var deadlineHint by remember(editingCategory?.id) { mutableStateOf(editingCategory?.deadlineHint.orEmpty()) }
    var stage by remember(editingCategory?.id) { mutableStateOf(editingCategory?.stage ?: RecordStage.COURSE) }

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true, spacedBy = 14.dp, bottomPadding = 26.dp) {
        OrionSheetHeader(
            title = if (editingCategory == null) "新增文书分类" else "重命名文书分类",
            subtitle = "$deptName · $diseaseName",
            icon = AirkeyIcons.EditNote,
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
                label = { Text("分类名称") },
                placeholder = { Text("如：术前小结、转科记录") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = deadlineHint,
                onValueChange = { deadlineHint = it },
                label = { Text("时限或说明（选填）") },
                placeholder = { Text("如：术前1天") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (editingCategory == null) {
                Text("默认归属栏目", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
            OrionActionButton(
                text = if (editingCategory == null) "创建文书分类" else "保存修改",
                icon = if (editingCategory == null) AirkeyIcons.Add else AirkeyIcons.Save,
                enabled = title.trim().isNotEmpty(),
                onClick = { onConfirm(title.trim(), deadlineHint.trim(), stage) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** 新增 / 编辑具体分块模板内容 */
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

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true, spacedBy = 14.dp, bottomPadding = 26.dp) {
        OrionSheetHeader(
            title = if (editingBlock == null) "新增模板块" else "编辑模板块",
            subtitle = "文书分类：$categoryTitle",
            icon = AirkeyIcons.EditNote,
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
                placeholder = { Text("如：现病史、既往史、体格检查") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("所属栏目", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("模板参考提示 / 正文") },
                placeholder = { Text("书写要点、参考模板或固定宣教文本…") },
                minLines = 4,
                maxLines = 9,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 预填与 AI 规则绑定合并为一组 2 项分段卡
            val hasCustomAiBinding = aiSceneMode != AiSceneModes.AUTO || aiContextFlags.isNotEmpty()
            val aiBindingSummary = buildString {
                if (aiSceneMode != AiSceneModes.AUTO) append(AiSceneModes.shortLabelOf(aiSceneMode))
                else append("自动识别")
                if (aiContextFlags.isNotEmpty()) append(" · +${aiContextFlags.size} 项上下文")
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedCardShape(0, 1, outerCorner = 18.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = prefillContent,
                                role = Role.Switch,
                                onValueChange = { prefillContent = it }
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("套用时预填正文", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text(
                                "关闭仅作参考提示；开启直接填入正文框",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = prefillContent, onCheckedChange = null)
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedCardShape(1, 1, outerCorner = 18.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest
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
                                imageVector = AirkeyIcons.AutoAwesome,
                                contentDescription = null,
                                tint = if (hasCustomAiBinding) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "AI 规则与自动上下文",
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
                                imageVector = if (aiBindingExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                contentDescription = if (aiBindingExpanded) "收起" else "展开",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        AnimatedVisibility(visible = aiBindingExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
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
                                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = opt.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Text("自动带入患者上下文", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.primary)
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
                                            color = if (checked) cs.secondaryContainer else cs.surfaceContainerHigh
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (checked) AirkeyIcons.CheckBox else AirkeyIcons.CheckBoxOutlineBlank,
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
                                                    color = if (checked) cs.onSecondaryContainer else cs.onSurfaceVariant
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
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onDelete != null) {
                    OrionActionButton(
                        text = "删除",
                        icon = AirkeyIcons.DeleteOutline,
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
                    icon = AirkeyIcons.Save,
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
