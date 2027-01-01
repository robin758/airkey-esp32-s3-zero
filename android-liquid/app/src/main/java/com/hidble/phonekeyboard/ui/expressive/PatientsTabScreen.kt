package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ClinicalContextAssembler
import com.hidble.phonekeyboard.CourseNoteGroup
import com.hidble.phonekeyboard.PatientBlock
import com.hidble.phonekeyboard.PatientCareLevel
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.clinical.DepartmentNode
import com.hidble.phonekeyboard.clinical.DiseaseNode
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

private fun resolveEffectiveDept(
    departments: List<DepartmentNode>,
    deptId: String
): DepartmentNode? = departments.firstOrNull { it.id == deptId } ?: departments.firstOrNull()

private fun resolveEffectiveDisease(
    dept: DepartmentNode?,
    diseaseId: String
): DiseaseNode? = dept?.diseases?.firstOrNull { it.id == diseaseId }
    ?: dept?.diseases?.firstOrNull { it.isGeneral }
    ?: dept?.diseases?.firstOrNull()

private fun resolveDeptAndDisease(
    departments: List<DepartmentNode>,
    deptId: String,
    diseaseId: String
): Pair<String, String> {
    val dept = resolveEffectiveDept(departments, deptId)
    val dis = resolveEffectiveDisease(dept, diseaseId)
    return (dept?.name ?: "默认科室") to (dis?.name ?: "通用模板")
}

/**
 * 底部第 2 Tab：「患者」档案库与标准 Markdown 导出页（极简清爽查房名单，去胶囊降噪）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientsTabScreen(
    patients: List<PatientRecord>,
    departments: List<DepartmentNode>,
    activePatientId: String,
    bottomPadding: PaddingValues,
    onCreatePatient: () -> Unit,
    onSelectAndOpenWorkspace: (PatientRecord) -> Unit,
    onOpenPatientDetail: (PatientRecord) -> Unit,
    onOpenCareLevelSheet: (PatientRecord) -> Unit = {},
    onQuickAddDailyCourse: (PatientRecord) -> Unit = {},
    onExportSingleMarkdown: (PatientRecord) -> Unit,
    onExportAllMarkdown: () -> Unit,
    onEditPatientMeta: (PatientRecord) -> Unit,
    onDeletePatient: (PatientRecord) -> Unit,
    onClearAllPatients: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val hazeState = rememberHazeState()
    val screenBackdrop = rememberAirkeyBackdrop(cs.background)
    val glassEnabled = LocalLiquidGlassEnabled.current
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val atTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 8
        }
    }
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }
    var query by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var headerMenuExpanded by remember { mutableStateOf(false) }
    var showArchivedTab by remember { mutableStateOf(false) }
    var dueOnlyFilter by remember { mutableStateOf(false) }
    var selectedDeptFilter by remember { mutableStateOf<String?>(null) }
    var selectedDiseaseFilter by remember { mutableStateOf<String?>(null) }

    val activeCount = remember(patients) { patients.count { !it.archived } }
    val archivedCount = remember(patients) { patients.count { it.archived } }
    val dueStatusMap = remember(patients) {
        patients.associate { p -> p.id to ClinicalContextAssembler.computeCourseDueStatus(p) }
    }
    val dueActiveCount = remember(patients, dueStatusMap) {
        patients.count { !it.archived && dueStatusMap[it.id]?.isDue == true }
    }
    val showSearchBar = patients.isNotEmpty() && (searchExpanded || patients.size >= 6 || query.isNotEmpty())
    val showDeptFilter = departments.size > 1 || selectedDeptFilter != null

    LaunchedEffect(departments, selectedDeptFilter, selectedDiseaseFilter) {
        val currentDept = selectedDeptFilter?.let { id -> departments.firstOrNull { it.id == id } }
        if (selectedDeptFilter != null && currentDept == null) {
            selectedDeptFilter = null
            selectedDiseaseFilter = null
        } else if (selectedDiseaseFilter != null && currentDept?.diseases?.none { it.id == selectedDiseaseFilter } == true) {
            selectedDiseaseFilter = null
        }
    }
    LaunchedEffect(dueActiveCount) {
        if (dueActiveCount == 0 && dueOnlyFilter) {
            dueOnlyFilter = false
        }
    }

    // 多科室两级联动筛选：单科室自动隐藏，避免无意义的「全部 / 通用科室」占屏
    val activeFilterDept = remember(departments, selectedDeptFilter) {
        selectedDeptFilter?.let { id -> departments.firstOrNull { it.id == id } }
    }
    val deptPatientCounts = remember(patients, departments) {
        val counts = HashMap<String, Int>()
        patients.forEach { p ->
            val effId = resolveEffectiveDept(departments, p.departmentId)?.id ?: return@forEach
            counts[effId] = (counts[effId] ?: 0) + 1
        }
        counts
    }
    val diseasePatientCounts = remember(patients, departments, activeFilterDept) {
        if (activeFilterDept == null) emptyMap()
        else {
            val counts = HashMap<String, Int>()
            patients.forEach { p ->
                val effDept = resolveEffectiveDept(departments, p.departmentId)
                if (effDept?.id == activeFilterDept.id) {
                    val disId = resolveEffectiveDisease(effDept, p.diseaseId)?.id ?: return@forEach
                    counts[disId] = (counts[disId] ?: 0) + 1
                }
            }
            counts
        }
    }

    val filtered = remember(patients, departments, query, showArchivedTab, dueOnlyFilter, dueStatusMap, selectedDeptFilter, selectedDiseaseFilter) {
        val byArchive = patients.filter { it.archived == showArchivedTab }
        val byDue = if (!showArchivedTab && dueOnlyFilter) {
            byArchive.filter { dueStatusMap[it.id]?.isDue == true }
        } else byArchive
        val byDept = if (selectedDeptFilter == null) {
            byDue
        } else {
            byDue.filter { resolveEffectiveDept(departments, it.departmentId)?.id == selectedDeptFilter }
        }
        val byDis = if (selectedDiseaseFilter == null) {
            byDept
        } else {
            byDept.filter { p ->
                val effDept = resolveEffectiveDept(departments, p.departmentId)
                resolveEffectiveDisease(effDept, p.diseaseId)?.id == selectedDiseaseFilter
            }
        }
        val q = query.trim()
        val matched = if (q.isEmpty()) byDis
        else byDis.filter { p ->
            val (deptName, disName) = resolveDeptAndDisease(departments, p.departmentId, p.diseaseId)
            p.displayTitle.contains(q, ignoreCase = true) ||
                p.code.contains(q, ignoreCase = true) ||
                p.bedNumber.contains(q, ignoreCase = true) ||
                p.note.contains(q, ignoreCase = true) ||
                deptName.contains(q, ignoreCase = true) ||
                disName.contains(q, ignoreCase = true) ||
                p.blocks.any { b ->
                    b.title.contains(q, ignoreCase = true) || b.content.contains(q, ignoreCase = true)
                }
        }
        if (showArchivedTab) matched.sortedByDescending { it.updatedAtMs }
        else ClinicalContextAssembler.sortPatientsForWard(matched)
    }

    val topSpacerDp = with(density) { topBarHeightPx.toDp() }
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientThemeGlow(
            tint = cs.primary,
            modifier = Modifier.graphicsLayer {
                val scrollPx = if (listState.firstVisibleItemIndex == 0) {
                    listState.firstVisibleItemScrollOffset.toFloat()
                } else {
                    size.height
                }
                translationY = -scrollPx.coerceAtMost(size.height)
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(screenBackdrop) else Modifier)
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = if (topBarHeightPx > 0) topSpacerDp + 4.dp else 74.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (patients.isNotEmpty()) {
            // 2. 按需展开的搜索栏（≤5 位默认收进 🔍 按钮，≥6 位自动常显）
            if (showSearchBar) {
                item(key = "patients_search") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        shape = CircleShape,
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.Search, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "搜索床号、代号、科室或病历正文…",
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
                                    imageVector = AirkeyIcons.Clear,
                                    contentDescription = "清除搜索",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(19.dp)
                                        .clip(CircleShape)
                                        .clickable { query = "" }
                                )
                            }
                        }
                    }
                }
            }

            // 2.5 M3 一体式分段栏：在院 / (有待补时增「待补」) / 已出院
            item(key = "patients_ward_tabs") {
                val segItems = remember(activeCount, dueActiveCount, archivedCount) {
                    buildList {
                        add("active" to "在院 ($activeCount)")
                        if (dueActiveCount > 0) add("due" to "待补 ($dueActiveCount)")
                        add("archived" to "已出院 ($archivedCount)")
                    }
                }
                val selectedSegKey = when {
                    showArchivedTab -> "archived"
                    dueOnlyFilter && dueActiveCount > 0 -> "due"
                    else -> "active"
                }
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (showDeptFilter) 8.dp else 12.dp)
                ) {
                    segItems.forEachIndexed { idx, (key, label) ->
                        SegmentedButton(
                            selected = selectedSegKey == key,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (key) {
                                    "active" -> {
                                        showArchivedTab = false
                                        dueOnlyFilter = false
                                    }
                                    "due" -> {
                                        showArchivedTab = false
                                        dueOnlyFilter = true
                                    }
                                    else -> {
                                        showArchivedTab = true
                                        dueOnlyFilter = false
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = segItems.size),
                            icon = {},
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            // 3. 多科室按需筛选条（单科室自动彻底隐藏，消灭无意义的「全部 / 通用科室」）
            if (showDeptFilter) {
                item(key = "filter_bar") {
                    Column(
                        modifier = Modifier.padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            FilterPillChip(
                                label = "全部科室 (${patients.size})",
                                selected = selectedDeptFilter == null
                            ) {
                                selectedDeptFilter = null
                                selectedDiseaseFilter = null
                            }
                            departments.forEach { dept ->
                                val cnt = deptPatientCounts[dept.id] ?: 0
                                FilterPillChip(
                                    label = if (cnt > 0) "${dept.name} ($cnt)" else dept.name,
                                    selected = selectedDeptFilter == dept.id
                                ) {
                                    selectedDeptFilter = dept.id
                                    selectedDiseaseFilter = null
                                }
                            }
                        }
                        if (activeFilterDept != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                val deptTotal = deptPatientCounts[activeFilterDept.id] ?: 0
                                FilterPillChip(
                                    label = "全部病种 ($deptTotal)",
                                    selected = selectedDiseaseFilter == null
                                ) { selectedDiseaseFilter = null }
                                activeFilterDept.diseases.forEach { dis ->
                                    val cnt = diseasePatientCounts[dis.id] ?: 0
                                    FilterPillChip(
                                        label = if (cnt > 0) "${dis.name} ($cnt)" else dis.name,
                                        selected = selectedDiseaseFilter == dis.id
                                    ) { selectedDiseaseFilter = dis.id }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. M3 单层分段患者列表（整行轻点直接进工作台，零灰胶囊堆砌，低频操作收进 ⋮）
        if (filtered.isEmpty()) {
            item(key = "patients_empty") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OrionEmptyState(
                        icon = AirkeyIcons.FolderShared,
                        title = if (patients.isEmpty()) {
                            "还没有患者档案"
                        } else {
                            "当前筛选下暂无病例"
                        },
                        body = if (patients.isEmpty()) {
                            "点击下方直接新建患者（自动生成可改床号与代号），按科室与疾病谱录入并导出 .md"
                        } else {
                            "可切换上方筛选条件或清空关键词查看全部患者"
                        }
                    )
                    if (patients.isEmpty()) {
                        OrionActionButton(
                            text = "新建患者档案",
                            icon = AirkeyIcons.PersonAdd,
                            onClick = onCreatePatient,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, p -> p.id }) { index, patient ->
                val isCurrent = patient.id == activePatientId
                val (deptName, disName) = resolveDeptAndDisease(departments, patient.departmentId, patient.diseaseId)
                val cardShape = segmentedCardShape(
                    index = index,
                    lastIndex = filtered.lastIndex,
                    outerCorner = 22.dp,
                    innerCorner = 4.dp
                )
                val dueInfo = dueStatusMap[patient.id]
                var rowMenuExpanded by remember(patient.id) { mutableStateOf(false) }

                val progressSummary = remember(patient.blocks) {
                    RecordStage.entries.mapNotNull { st ->
                        if (st.isDatedMultiRecord) {
                            val cnt = PatientNotesStore.extractDatedGroups(patient, st).size
                            if (cnt > 0) "${st.label} ${cnt}次" else null
                        } else {
                            val inStage = patient.blocks.filter { it.stage == st }
                            if (inStage.isEmpty()) null
                            else "${st.label} ${inStage.count { it.content.isNotBlank() }}/${inStage.size}"
                        }
                    }.joinToString(" · ")
                }

                val isCustomDept = deptName != "通用科室" && deptName != "默认科室"
                val isCustomDis = disName != "通用模板"
                val metaParts = buildList {
                    add(if (patient.archived) "已归档" else patient.careLevelBadgeText)
                    if (!patient.archived && dueInfo != null && !dueInfo.isDue && dueInfo.badgeText.isNotBlank()) {
                        add(dueInfo.badgeText)
                    }
                    if (isCustomDept || isCustomDis) {
                        add(listOfNotNull(deptName.takeIf { isCustomDept }, disName.takeIf { isCustomDis }).joinToString("·"))
                    }
                    add(timeFmt.format(Date(patient.updatedAtMs)))
                }.joinToString(" · ")

                Box(
                    modifier = Modifier.padding(
                        bottom = if (index < filtered.lastIndex) 2.dp else 12.dp
                    )
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectAndOpenWorkspace(patient)
                            },
                        shape = cardShape,
                        color = cs.surfaceContainerLowest,
                        border = if (isCurrent) BorderStroke(1.2.dp, cs.primary.copy(alpha = 0.40f)) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val badgeText = patient.bedNumber.filter { it.isDigit() }.take(2)
                                .ifEmpty { patient.code.trim().lastOrNull()?.toString() ?: "患" }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCurrent) cs.primaryContainer else cs.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCurrent) cs.onPrimaryContainer else cs.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                // 第 1 行：床号姓名 + 仅异常/当前状态轻量标注
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = patient.displayTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isCurrent) {
                                        Text(
                                            text = "当前",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.primary
                                        )
                                    }
                                    if (!patient.archived && patient.careLevel != PatientCareLevel.NORMAL) {
                                        val alertColor = if (patient.careLevel == PatientCareLevel.CRITICAL) cs.error else ExpressiveAccents.Orange
                                        Surface(shape = CircleShape, color = alertColor.copy(alpha = 0.14f)) {
                                            Text(
                                                text = if (patient.careLevel == PatientCareLevel.CRITICAL) "病危" else "病重",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = alertColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (!patient.archived && dueInfo != null && dueInfo.isDue) {
                                        val dueColor = if (dueInfo.isUrgent) cs.error else ExpressiveAccents.cautionText(cs.isLightSurface)
                                        Surface(
                                            shape = CircleShape,
                                            color = dueColor.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onQuickAddDailyCourse(patient)
                                                }
                                        ) {
                                            Text(
                                                text = dueInfo.badgeText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = dueColor,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                // 第 2 行：纯文本病历进度摘要（无灰色药丸堆砌）
                                if (progressSummary.isNotBlank()) {
                                    Text(
                                        text = progressSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface.copy(alpha = 0.80f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // 第 3 行：静默元数据 + 可选备注
                                val subLine = if (patient.note.isNotBlank()) "$metaParts · ${patient.note}" else metaParts
                                Text(
                                    text = subLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // 右侧 ⋮ 菜单：收纳查看汇总 / 补日常 / 分级 / 导出 / 编辑 / 删除
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            rowMenuExpanded = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.MoreVert,
                                        contentDescription = "患者更多操作",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = rowMenuExpanded,
                                    onDismissRequest = { rowMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("查看汇总病历") },
                                        leadingIcon = { Icon(AirkeyIcons.Description, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            rowMenuExpanded = false
                                            onOpenPatientDetail(patient)
                                        }
                                    )
                                    if (!patient.archived) {
                                        DropdownMenuItem(
                                            text = { Text("新建今日日常") },
                                            leadingIcon = { Icon(AirkeyIcons.Add, null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                rowMenuExpanded = false
                                                onQuickAddDailyCourse(patient)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("病情分级与周期") },
                                        leadingIcon = { Icon(AirkeyIcons.Tune, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            rowMenuExpanded = false
                                            onOpenCareLevelSheet(patient)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("导出 .md") },
                                        leadingIcon = { Icon(AirkeyIcons.FileDownload, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            rowMenuExpanded = false
                                            onExportSingleMarkdown(patient)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("修改患者信息") },
                                        leadingIcon = { Icon(AirkeyIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            rowMenuExpanded = false
                                            onEditPatientMeta(patient)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("删除患者", color = cs.error) },
                                        leadingIcon = { Icon(AirkeyIcons.DeleteOutline, null, tint = cs.error, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            rowMenuExpanded = false
                                            onDeletePatient(patient)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 悬浮 Haze 2.2 毛玻璃顶栏 + 局部圆形液态玻璃按钮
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "患者档案",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = "共 ${patients.size} 位",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }

                    if (patients.isNotEmpty()) {
                        LiquidGlassIconButton(
                            icon = AirkeyIcons.Search,
                            contentDescription = "搜索患者",
                            modifier = Modifier.size(38.dp),
                            iconSize = 19.dp,
                            tint = if (showSearchBar) cs.primary else cs.onSurface,
                            onClick = {
                                if (searchExpanded && query.isNotEmpty()) {
                                    query = ""
                                }
                                searchExpanded = !searchExpanded
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        Box {
                            LiquidGlassIconButton(
                                icon = AirkeyIcons.MoreVert,
                                contentDescription = "更多档案操作",
                                modifier = Modifier.size(38.dp),
                                iconSize = 19.dp,
                                onClick = { headerMenuExpanded = true }
                            )
                            DropdownMenu(
                                expanded = headerMenuExpanded,
                                onDismissRequest = { headerMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("导出全部 .md") },
                                    leadingIcon = { Icon(AirkeyIcons.FileDownload, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        headerMenuExpanded = false
                                        onExportAllMarkdown()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("清空全部患者", color = cs.error) },
                                    leadingIcon = { Icon(AirkeyIcons.DeleteSweep, null, tint = cs.error, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        headerMenuExpanded = false
                                        onClearAllPatients()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCreatePatient()
                        },
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier.heightIn(min = 38.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.PersonAdd,
                                contentDescription = "新建患者",
                                tint = cs.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "新建",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
        modifier = Modifier
            .clip(CircleShape)
            .selectable(
                selected = selected,
                role = Role.Tab
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/**
 * 患者病历全屏详情与 Markdown 导出视图（清爽汇总各模块正文，无多余复盘卡片）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PatientDetailScreen(
    patient: PatientRecord,
    departments: List<DepartmentNode>,
    outputProgress: OutputProgressState,
    onBack: () -> Unit,
    onEditMeta: () -> Unit,
    onOpenInWorkspace: () -> Unit,
    onExportMarkdown: () -> Unit,
    onCopyMarkdown: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onCopyBlock: (PatientBlock) -> Unit,
    onSendBlock: (PatientBlock) -> Unit,
    onSendCourseGroup: (CourseNoteGroup) -> Unit,
    onSendAllBlocks: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit
) {
    BackHandler { onBack() }

    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val hazeState = rememberHazeState()
    val screenBackdrop = rememberAirkeyBackdrop(cs.background)
    val glassEnabled = LocalLiquidGlassEnabled.current
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val atTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 8
        }
    }
    val timeFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    val (deptName, disName) = remember(departments, patient.departmentId, patient.diseaseId) {
        resolveDeptAndDisease(departments, patient.departmentId, patient.diseaseId)
    }
    var selectedStage by remember(patient.id) { mutableStateOf(RecordStage.ADMISSION) }
    var expandedCourseGroupId by remember(patient.id) { mutableStateOf<String?>(null) }
    var courseSortAscending by remember(patient.id) { mutableStateOf(true) }
    var headerMenuExpanded by remember { mutableStateOf(false) }
    val visibleBlocks = remember(patient.blocks, selectedStage) {
        patient.blocks.filter { it.stage == selectedStage }
    }
    val datedGroupsByStage = remember(patient.blocks, courseSortAscending) {
        RecordStage.entries
            .filter { it.isDatedMultiRecord }
            .associateWith { st ->
                PatientNotesStore.extractDatedGroups(patient, st, ascending = courseSortAscending)
            }
    }
    val activeDatedGroups = remember(selectedStage, datedGroupsByStage) {
        if (selectedStage.isDatedMultiRecord) {
            datedGroupsByStage[selectedStage].orEmpty()
        } else emptyList()
    }
    val notePart = if (patient.note.isNotBlank()) "${patient.note} · " else ""
    val detailSubtitle = "$deptName · $disName · ${notePart}${patient.totalChars} 字 · ${timeFmt.format(Date(patient.updatedAtMs))}"
    val topSpacerDp = with(density) { topBarHeightPx.toDp() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientThemeGlow(
                tint = cs.primary,
                modifier = Modifier.graphicsLayer {
                    val scrollPx = if (listState.firstVisibleItemIndex == 0) {
                        listState.firstVisibleItemScrollOffset.toFloat()
                    } else {
                        size.height
                    }
                    translationY = -scrollPx.coerceAtMost(size.height)
                }
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
                    .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(screenBackdrop) else Modifier)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = if (topBarHeightPx > 0) topSpacerDp + 6.dp else 82.dp,
                    bottom = 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // 单行紧凑快捷操作条（导出 .md + 去录入）
                item(key = "detail_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionActionButton(
                        text = "导出 .md",
                        icon = AirkeyIcons.FileDownload,
                        onClick = onExportMarkdown,
                        modifier = Modifier.weight(1f)
                    )
                    OrionActionButton(
                        text = "去录入",
                        icon = AirkeyIcons.EditNote,
                        tonal = true,
                        onClick = onOpenInWorkspace,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (outputProgress.active) {
                item(key = "detail_progress") {
                    Box(modifier = Modifier.padding(bottom = 12.dp)) {
                        ActiveSendingProgressCard(
                            outputProgress = outputProgress,
                            onTogglePause = onTogglePause,
                            onEmergencyStop = onEmergencyStop
                        )
                    }
                }
            }

            // 与首页完全一致的 M3 下划线 6 栏目切换条
            if (patient.blocks.isNotEmpty()) {
                item(key = "detail_stage_filter") {
                    Box(modifier = Modifier.padding(bottom = 10.dp)) {
                        ClinicalStageTabRow(
                            selectedStage = selectedStage,
                            countForStage = { st ->
                                if (st.isDatedMultiRecord) datedGroupsByStage[st]?.size ?: 0
                                else patient.blocks.count { it.stage == st }
                            },
                            onSelectStage = {
                                selectedStage = it
                                expandedCourseGroupId = null
                            }
                        )
                    }
                }
            }

            // 逐块病历正文展示
            if (selectedStage.isDatedMultiRecord) {
                val curStage = selectedStage
                val noun = curStage.recordNoun
                if (activeDatedGroups.isEmpty()) {
                    item(key = "detail_dated_empty") {
                        OrionEmptyState(
                            icon = AirkeyIcons.Description,
                            title = "「${curStage.label}」暂无按日期记录",
                            body = "点上方「去录入」即可多次添加按日期排序的${noun}记录"
                        )
                    }
                } else {
                    item(key = "detail_dated_toolbar_${curStage.id}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 2.dp, end = 2.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "共 ${activeDatedGroups.size} 次${noun}",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (courseSortAscending) "日期正序 ↑" else "日期倒序 ↓",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        courseSortAscending = !courseSortAscending
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    itemsIndexed(activeDatedGroups, key = { _, g -> g.groupId }) { gIdx, group ->
                        val isExpanded = expandedCourseGroupId == group.groupId
                        val accent = patientAvatarAccents[gIdx % patientAvatarAccents.size]
                        val (badgeBg, badgeFg) = expressiveTonalPair(accent)
                        val dateParts = group.dateText.trim().split(' ')
                        val mdPart = dateParts.getOrNull(0)?.let { d ->
                            if (d.length >= 10 && d[4] == '-') d.substring(5, 10) else d.take(6)
                        }.orEmpty().ifBlank { noun }
                        val hmPart = dateParts.getOrNull(1)?.take(5).orEmpty()

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (gIdx < activeDatedGroups.lastIndex) 8.dp else 0.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainerLowest,
                            border = if (isExpanded) BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)) else null
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            expandedCourseGroupId = if (isExpanded) null else group.groupId
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = mdPart,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = badgeFg
                                            )
                                            if (hmPart.isNotEmpty()) {
                                                Text(
                                                    text = hmPart,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = badgeFg.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = group.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${group.filledCount}/${group.blocks.size} 块 · ${group.totalChars} 字",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    if (!outputProgress.active && group.filledCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(cs.primaryContainer)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSendCourseGroup(group)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AirkeyIcons.Send,
                                                contentDescription = "发送整次病程",
                                                tint = cs.onPrimaryContainer,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                        contentDescription = if (isExpanded) "收起" else "展开",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        group.blocks.forEach { block ->
                                            HorizontalDivider(
                                                color = cs.outlineVariant.copy(alpha = 0.25f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                            val hasText = block.content.isNotBlank()
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onExpandBlock(block) }
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = block.title,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = cs.primary,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${block.content.length}字",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.onSurfaceVariant
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .clickable(enabled = hasText) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onCopyBlock(block)
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = AirkeyIcons.ContentCopy,
                                                            contentDescription = "复制",
                                                            tint = if (hasText) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.35f),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Spacer(Modifier.width(2.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(if (hasText) cs.primaryContainer else cs.surfaceContainerHigh)
                                                            .clickable(enabled = hasText && !outputProgress.active) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onSendBlock(block)
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = AirkeyIcons.Send,
                                                            contentDescription = "发电脑",
                                                            tint = if (hasText) cs.onPrimaryContainer else cs.onSurfaceVariant.copy(alpha = 0.38f),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = block.content.ifBlank { "（尚未录入，点击编辑）" },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (hasText) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.55f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (visibleBlocks.isEmpty()) {
                item(key = "detail_blocks_empty") {
                    OrionEmptyState(
                        icon = AirkeyIcons.Description,
                        title = "「${selectedStage.label}」暂无病历分块",
                        body = "点上方「去录入」即可套用临床模板或自由建块"
                    )
                }
            } else {
                itemsIndexed(visibleBlocks, key = { _, b -> b.id }) { index, block ->
                    val shape = segmentedCardShape(index, visibleBlocks.lastIndex, outerCorner = 22.dp, innerCorner = 4.dp)
                    val hasText = block.content.isNotBlank()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (index < visibleBlocks.lastIndex) 2.dp else 0.dp),
                        shape = shape,
                        color = cs.surfaceContainerLowest
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onExpandBlock(block) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${block.content.length}字",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = hasText) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCopyBlock(block)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.ContentCopy,
                                        contentDescription = "复制",
                                        tint = if (hasText) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (hasText) cs.primaryContainer else cs.surfaceContainerHigh)
                                        .clickable(enabled = hasText && !outputProgress.active) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSendBlock(block)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.Send,
                                        contentDescription = "发电脑",
                                        tint = if (hasText) cs.onPrimaryContainer else cs.onSurfaceVariant.copy(alpha = 0.38f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = block.content.ifBlank { "（尚未录入，点击编辑）" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasText) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }

            if (!outputProgress.active && patient.nonEmptyBlockCount > 0) {
                item(key = "detail_send_all") {
                    Spacer(Modifier.height(14.dp))
                    OrionActionButton(
                        text = "发送全部 ${patient.nonEmptyBlockCount} 块到电脑（带标题）",
                        icon = AirkeyIcons.Send,
                        onClick = onSendAllBlocks,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

            CompositionLocalProvider(
                LocalScreenBackdrop provides if (glassEnabled) screenBackdrop else null
            ) {
                GlassDetailTopBar(
                    title = patient.displayTitle,
                    subtitle = detailSubtitle,
                    hazeState = hazeState,
                    atTop = atTop,
                    onBack = onBack,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarHeightPx = it.height }
                ) {
                    Spacer(Modifier.width(6.dp))
                    Box {
                        LiquidGlassIconButton(
                            icon = AirkeyIcons.MoreVert,
                            contentDescription = "更多操作",
                            onClick = { headerMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = headerMenuExpanded,
                            onDismissRequest = { headerMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("编辑患者信息") },
                                leadingIcon = { Icon(AirkeyIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    headerMenuExpanded = false
                                    onEditMeta()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("复制 Markdown") },
                                leadingIcon = { Icon(AirkeyIcons.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    headerMenuExpanded = false
                                    onCopyMarkdown()
                                }
                            )
                        }
                    }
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
    lockedToCourseTitle: String? = null,
    onConfirm: (title: String, stage: RecordStage) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var title by remember(initialTitle, isRename) { mutableStateOf(initialTitle) }
    var stage by remember(initialStage, isRename) { mutableStateOf(initialStage) }
    val isCourseAdd = !isRename && !lockedToCourseTitle.isNullOrBlank()
    val effectiveStage = if (isCourseAdd) initialStage else stage
    val suggestions = when (effectiveStage) {
        RecordStage.COURSE -> PatientNotesStore.SUGGESTED_COURSE_BLOCK_TITLES
        RecordStage.ASSESSMENT -> listOf("评估要点", "辅助检查", "风险分层", "预后评估", "处理建议", "注意事项")
        RecordStage.COMMUNICATION -> listOf("谈话对象与时间", "病情及风险告知", "拟行方案说明", "家属意见与签字", "随访交代")
        RecordStage.OTHER -> listOf("会诊意见", "检验摘要", "操作记录", "备忘说明", "特殊医嘱")
        else -> PatientNotesStore.SUGGESTED_BLOCK_TITLES
    }

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true) {
        OrionSheetHeader(
            title = when {
                isRename -> "修改标题与阶段"
                isCourseAdd -> "为「$lockedToCourseTitle」加块"
                else -> "新建空白信息块"
            },
            subtitle = if (isCourseAdd) {
                "自由输入模块名或点选常用${initialStage.label}项"
            } else {
                "支持自定义标题并调整所属栏目"
            },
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
                label = { Text("模块名称") },
                placeholder = {
                    Text(
                        if (isCourseAdd) when (initialStage) {
                            RecordStage.ASSESSMENT -> "如：评估要点、风险分层"
                            RecordStage.COMMUNICATION -> "如：病情告知、家属意见"
                            RecordStage.OTHER -> "如：会诊意见、操作记录"
                            else -> "如：病例特点、会诊意见、心电图"
                        } else "如：现病史、既往史、外院CT"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (!isCourseAdd) {
                Text("归属栏目", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecordStage.entries.forEach { st ->
                        FilterPillChip(
                            label = st.label,
                            selected = stage == st,
                            onClick = { stage = st }
                        )
                    }
                }
            }
            Text("常用名称", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                suggestions.forEach { preset ->
                    FilterPillChip(
                        label = preset,
                        selected = title.trim() == preset,
                        onClick = { title = preset }
                    )
                }
            }
            OrionActionButton(
                text = if (isRename) "保存修改" else "创建并开始录入",
                icon = if (isRename) AirkeyIcons.Save else AirkeyIcons.Add,
                enabled = title.trim().isNotEmpty(),
                onClick = { onConfirm(title.trim(), if (isCourseAdd) initialStage else stage) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * 新建 / 编辑患者档案抽屉（支持先选科室 → 再选疾病谱[含通用模板]）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun PatientMetaSheet(
    editingPatient: PatientRecord?,
    departments: List<DepartmentNode>,
    suggestedCode: String,
    suggestedBed: String,
    onConfirm: (
        code: String,
        bedNumber: String,
        note: String,
        departmentId: String,
        diseaseId: String,
        careLevel: PatientCareLevel,
        archived: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var bedNumber by remember(editingPatient?.id, suggestedBed) {
        mutableStateOf(editingPatient?.bedNumber ?: suggestedBed)
    }
    var code by remember(editingPatient?.id, suggestedCode) {
        mutableStateOf(editingPatient?.code ?: suggestedCode)
    }
    var note by remember(editingPatient?.id) { mutableStateOf(editingPatient?.note.orEmpty()) }
    var careLevel by remember(editingPatient?.id) { mutableStateOf(editingPatient?.careLevel ?: PatientCareLevel.NORMAL) }
    var archived by remember(editingPatient?.id) { mutableStateOf(editingPatient?.archived ?: false) }

    val defaultDept = departments.firstOrNull { it.id == editingPatient?.departmentId } ?: departments.firstOrNull()
    var selectedDeptId by remember(editingPatient?.id, defaultDept?.id) {
        mutableStateOf(defaultDept?.id.orEmpty())
    }
    val currentDept = departments.firstOrNull { it.id == selectedDeptId } ?: departments.firstOrNull()
    val defaultDisease: DiseaseNode? = currentDept?.diseases?.firstOrNull { it.id == editingPatient?.diseaseId }
        ?: currentDept?.diseases?.firstOrNull { it.isGeneral }
        ?: currentDept?.diseases?.firstOrNull()
    var selectedDiseaseId by remember(editingPatient?.id, selectedDeptId) {
        mutableStateOf(
            currentDept?.diseases?.firstOrNull { it.id == editingPatient?.diseaseId }?.id
                ?: defaultDisease?.id.orEmpty()
        )
    }

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true, bottomPadding = 26.dp) {
        OrionSheetHeader(
            title = if (editingPatient == null) "新建患者档案" else "编辑患者信息",
            subtitle = "默认生成床号与脱敏代号，请勿填写真实姓名",
            icon = AirkeyIcons.PersonAdd,
            accent = cs.primary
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
                    label = { Text("床号") },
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

            // 仅当存在多个科室时展示科室选择，单科室默认自动命中
            if (departments.size > 1) {
                Text("所属科室", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    departments.forEach { dept ->
                        FilterPillChip(
                            label = dept.name,
                            selected = dept.id == currentDept?.id,
                            onClick = {
                                selectedDeptId = dept.id
                                selectedDiseaseId = (dept.diseases.firstOrNull { it.isGeneral } ?: dept.diseases.firstOrNull())?.id.orEmpty()
                            }
                        )
                    }
                }
            }

            if (currentDept != null && currentDept.diseases.size > 1) {
                Text("疾病谱模板（${currentDept.name}）", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    currentDept.diseases.forEach { dis ->
                        FilterPillChip(
                            label = dis.name,
                            selected = selectedDiseaseId == dis.id,
                            onClick = { selectedDiseaseId = dis.id }
                        )
                    }
                }
            }

            // 病情分级：M3 一体分段按钮
            Text("病情分级与病程周期", style = MaterialTheme.typography.labelMedium, color = cs.primary)
            val careLevels = PatientCareLevel.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                careLevels.forEachIndexed { idx, lvl ->
                    val dayText = if (lvl.defaultIntervalDays <= 1) "每日" else "${lvl.defaultIntervalDays}天"
                    SegmentedButton(
                        selected = careLevel == lvl,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            careLevel = lvl
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = careLevels.size),
                        icon = {},
                        label = {
                            Text(
                                text = "${lvl.label}·$dayText",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            if (editingPatient != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "已出院归档",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (archived) "停止日常提醒，历史记录完整保留" else "出院后开启以移出在院列表",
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

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("简短备注（选填）") },
                placeholder = { Text("例如：男·68岁") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OrionActionButton(
                text = if (editingPatient == null) "新建并设为当前患者" else "保存修改",
                icon = AirkeyIcons.Save,
                enabled = editingPatient == null || code.trim().isNotEmpty(),
                onClick = {
                    val finalDeptId = currentDept?.id.orEmpty()
                    val finalDisId = selectedDiseaseId.ifBlank {
                        (currentDept?.diseases?.firstOrNull { it.isGeneral } ?: currentDept?.diseases?.firstOrNull())?.id.orEmpty()
                    }
                    onConfirm(code.trim(), bedNumber.trim(), note.trim(), finalDeptId, finalDisId, careLevel, archived)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickPatientSwitcherSheet(
    patients: List<PatientRecord>,
    departments: List<DepartmentNode>,
    activePatientId: String,
    onSelect: (PatientRecord) -> Unit,
    onEditPatient: (PatientRecord) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var includeArchived by remember { mutableStateOf(false) }
    val archivedCount = remember(patients) { patients.count { it.archived } }
    val visiblePatients = remember(patients, search, includeArchived) {
        val base = if (includeArchived) patients else patients.filter { !it.archived }
        val q = search.trim()
        val matched = if (q.isEmpty()) base else base.filter { p ->
            p.displayTitle.contains(q, ignoreCase = true) ||
                p.bedNumber.contains(q, ignoreCase = true) ||
                p.code.contains(q, ignoreCase = true) ||
                p.note.contains(q, ignoreCase = true)
        }
        ClinicalContextAssembler.sortPatientsForWard(matched)
    }

    OrionModalSheet(onDismiss = onDismiss, scrollable = false) {
            OrionSheetHeader(
                title = "切换当前患者",
                subtitle = "按床号自然排序 · 点击右侧图标可编辑床号、病情分级与模板",
                icon = AirkeyIcons.FolderShared,
                accent = cs.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.Search, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.weight(1f)) {
                                if (search.isEmpty()) {
                                    Text("搜床号 / 代号 / 备注…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant.copy(alpha = 0.6f))
                                }
                                BasicTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface),
                                    cursorBrush = SolidColor(cs.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    if (archivedCount > 0) {
                        Surface(
                            onClick = { includeArchived = !includeArchived },
                            shape = CircleShape,
                            color = if (includeArchived) cs.primaryContainer else cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = if (includeArchived) "含归档($archivedCount)" else "含归档",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (includeArchived) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(visiblePatients, key = { it.id }) { p ->
                        val active = p.id == activePatientId
                        val (deptName, disName) = resolveDeptAndDisease(departments, p.departmentId, p.diseaseId)
                        val dueInfo = remember(p) { ClinicalContextAssembler.computeCourseDueStatus(p) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) cs.primaryContainer else cs.surfaceContainerLowest)
                                .clickable { onSelect(p) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = p.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    val showStatusPill = p.archived || p.careLevel != PatientCareLevel.NORMAL
                                    if (showStatusPill) {
                                        Spacer(Modifier.width(6.dp))
                                        val pillBg = when {
                                            p.archived -> cs.surfaceContainerHigh
                                            p.careLevel == PatientCareLevel.CRITICAL -> cs.errorContainer
                                            else -> ExpressiveAccents.Orange.copy(alpha = 0.16f)
                                        }
                                        val pillFg = when {
                                            p.archived -> cs.onSurfaceVariant
                                            p.careLevel == PatientCareLevel.CRITICAL -> cs.onErrorContainer
                                            else -> ExpressiveAccents.cautionText(cs.isLightSurface)
                                        }
                                        Surface(shape = CircleShape, color = pillBg) {
                                            Text(
                                                text = if (p.archived) "已归档" else p.careLevelBadgeText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = pillFg,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (dueInfo.isDue && !p.archived) {
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = dueInfo.badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (dueInfo.isUrgent) cs.error else ExpressiveAccents.cautionText(cs.isLightSurface),
                                            maxLines = 1
                                        )
                                    }
                                }
                                val notePart = if (p.note.isNotBlank()) "${p.note} · " else ""
                                val normalCarePart = if (!p.archived && p.careLevel == PatientCareLevel.NORMAL) "${p.careLevelBadgeText} · " else ""
                                Text(
                                    text = "$deptName · $disName · $normalCarePart$notePart${p.blocks.size}块",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = AirkeyIcons.Edit,
                                contentDescription = "编辑患者信息",
                                tint = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onEditPatient(p) }
                                    .padding(7.dp)
                            )
                            if (active) {
                                Spacer(Modifier.width(4.dp))
                                Icon(AirkeyIcons.Check, contentDescription = "当前", tint = cs.primary)
                            }
                        }
                    }
                }
                OrionActionButton(
                    text = "新建患者（自动生成床号与代号）",
                    icon = AirkeyIcons.PersonAdd,
                    onClick = onCreateNew,
                    modifier = Modifier.fillMaxWidth()
                )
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
) = OrionConfirmDialog(
    title = title,
    message = message,
    confirmLabel = confirmLabel,
    dangerConfirm = true,
    onConfirm = onConfirm,
    onDismiss = onDismiss
)
