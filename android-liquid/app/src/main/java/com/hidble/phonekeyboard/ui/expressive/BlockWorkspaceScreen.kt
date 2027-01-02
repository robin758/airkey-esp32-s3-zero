package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BlockSendStatus
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.ClinicalContextAssembler
import com.hidble.phonekeyboard.CourseNoteGroup
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.LiteConnectionMemory
import com.hidble.phonekeyboard.PatientBlock
import com.hidble.phonekeyboard.PatientCareLevel
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.ReceivedClipboardItem
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import com.hidble.phonekeyboard.ui.liquid.components.ElasticActionSpec
import com.hidble.phonekeyboard.ui.liquid.components.ElasticPushActionRow
import com.hidble.phonekeyboard.ui.liquid.components.LiquidPopupDivider
import com.hidble.phonekeyboard.ui.liquid.components.LiquidPopupMenu
import com.hidble.phonekeyboard.ui.liquid.components.LiquidPopupMenuItem
import com.hidble.phonekeyboard.ui.liquid.components.LiquidWavyProgressBar
import com.hidble.phonekeyboard.ui.liquid.components.RegisterSharedTopBar
import com.hidble.phonekeyboard.ui.liquid.components.glassGroupBackground
import com.hidble.phonekeyboard.ui.liquid.components.sharedTopBarInsetDp
import com.hidble.phonekeyboard.ui.liquid.foundation.AmbientThemeGlow
import com.hidble.phonekeyboard.ui.liquid.foundation.BindScrollInProgress
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalRenderingPolicy

private val blockPaletteAccents = listOf(
    ExpressiveAccents.Ocean,
    ExpressiveAccents.Teal,
    ExpressiveAccents.Indigo,
    ExpressiveAccents.Green,
    ExpressiveAccents.Orange,
    ExpressiveAccents.Purple
)

/**
 * 清爽低噪的临床分块工作台（Tab 0「输入」）：
 * 纤薄单行状态条 → 无框患者头 → 吸顶 M3 下划线 6 栏目（无「全部」）→ M3 单层分段分块列表。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun BlockWorkspaceScreen(
    patient: PatientRecord?,
    departmentName: String,
    diseaseName: String,
    patientCount: Int,
    selectedStage: RecordStage,
    expandedCourseGroupId: String?,
    courseSortAscending: Boolean,
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    remembered: LiteConnectionMemory.Device?,
    silentReconnecting: Boolean,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    unicodeMode: Int,
    speedLevel: Int,
    instantPasteEnabled: Boolean = true,
    outputProgress: OutputProgressState,
    statusBanner: StatusBannerState,
    aiConfigured: Boolean,
    externalAiRelayTag: String? = null,
    aiBatchBusyTag: String?,
    aiBatchErrorTag: String?,
    aiBatchErrorMessage: String?,
    canUndoBatchTag: String?,
    admissionAttachedImages: List<ReceivedClipboardItem> = emptyList(),
    dailyAttachedImagesByGroup: Map<String, List<ReceivedClipboardItem>> = emptyMap(),
    dailyVoiceDraftsByGroup: Map<String, String> = emptyMap(),
    bottomPadding: PaddingValues,
    onSelectStage: (RecordStage) -> Unit,
    onUpdateAdmissionCapture: (patientId: String, raw: String) -> Unit,
    onUpdateDailyVoiceDraft: (groupId: String, raw: String) -> Unit = { _, _ -> },
    onPasteAdmissionCapture: () -> Unit,
    onOpenAdmissionInboxOrVision: () -> Unit = {},
    onRemoveAdmissionAttachedImage: (Long) -> Unit = {},
    onRemoveDailyAttachedImage: (groupId: String, imageId: Long) -> Unit = { _, _ -> },
    onQuickProceedToFirstCourse: () -> Unit = {},
    onTriggerAdmissionAiParse: () -> Unit,
    onTriggerAdmissionExternalAi: () -> Unit = {},
    onTriggerFirstCourseAiGenerate: (CourseNoteGroup) -> Unit,
    onTriggerGroupExternalAi: (CourseNoteGroup) -> Unit = {},
    onTriggerDailyCourseAiSplit: (CourseNoteGroup, String) -> Unit = { _, _ -> },
    onTriggerDailyCourseExternalAi: (CourseNoteGroup, String) -> Unit = { _, _ -> },
    onOpenCourseLabsIntake: (CourseNoteGroup) -> Unit = {},
    onCancelBatchAi: () -> Unit,
    onUndoBatchAi: () -> Unit,
    onDismissBatchAiError: () -> Unit,
    onOpenAiSettings: (sceneId: String?) -> Unit,
    onToggleCourseExpand: (String) -> Unit,
    onToggleCourseSortOrder: () -> Unit,
    onAddDatedRecord: (RecordStage) -> Unit,
    onQuickAddTodayDailyCourse: () -> Unit = {},
    onEditCourseMeta: (CourseNoteGroup) -> Unit,
    onAddBlockToCourse: (CourseNoteGroup) -> Unit,
    onSendCourseGroup: (CourseNoteGroup) -> Unit,
    onDeleteCourseGroup: (CourseNoteGroup) -> Unit,
    onOpenConnection: () -> Unit,
    onOpenQuickModeSheet: () -> Unit,
    onCreateFirstPatient: () -> Unit,
    onOpenPatientSwitcher: () -> Unit,
    onEditCurrentPatient: () -> Unit,
    onOpenPatientDetail: () -> Unit = {},
    onOpenCareLevelSheet: () -> Unit = {},
    onOpenTemplatePicker: () -> Unit,
    onCreateBlankBlockQuick: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onRenameBlock: (PatientBlock) -> Unit,
    onPasteToBlock: (PatientBlock) -> Unit,
    onSendSingleBlock: (PatientBlock) -> Unit,
    onMoveBlock: (PatientBlock, Int, List<String>) -> Unit,
    onDeleteBlock: (PatientBlock) -> Unit,
    onSendBatchBlocks: (RecordStage) -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    showFirstUsePcGuide: Boolean = false,
    detectedHostOs: String? = null,
    onOpenPcGuide: () -> Unit = {},
    onDismissPcGuide: () -> Unit = {},
    onRegisterDraftFlusher: (String, () -> Unit) -> Unit = { _, _ -> },
    onUnregisterDraftFlusher: (String, () -> Unit) -> Unit = { _, _ -> }
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val atTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 8
        }
    }
    BindScrollInProgress(listState.isScrollInProgress)
    val topInsetDp = sharedTopBarInsetDp(key = "tab_input_blocks", extraGap = 4.dp, fallback = 72.dp)

    val visibleBlocks = remember(patient?.blocks, selectedStage) {
        patient?.blocks.orEmpty().filter { it.stage == selectedStage }
    }
    val visibleBlockIds = remember(visibleBlocks) { visibleBlocks.map { it.id } }
    val datedGroupsByStage = remember(patient?.blocks, courseSortAscending) {
        if (patient == null) {
            emptyMap()
        } else {
            RecordStage.entries
                .filter { it.isDatedMultiRecord }
                .associateWith { st ->
                    PatientNotesStore.extractDatedGroups(patient, st, ascending = courseSortAscending)
                }
        }
    }
    val activeDatedGroups = remember(selectedStage, datedGroupsByStage) {
        if (selectedStage.isDatedMultiRecord) {
            datedGroupsByStage[selectedStage].orEmpty()
        } else emptyList()
    }
    val hasFirstCourse = remember(patient?.blocks) {
        patient?.let { PatientNotesStore.findFirstCourseGroup(it) != null } ?: false
    }

    val dualLink = resolveDualLinkDisplay(
        boardState = boardState,
        phoneHidState = phoneHidState,
        remembered = remembered,
        silentReconnecting = silentReconnecting,
        cs = cs
    )
    val ambientTint = when {
        statusBanner.tone == StatusTone.DANGER -> cs.error
        aiBatchBusyTag != null -> cs.tertiary
        boardState.connected && boardState.usbMounted == false -> ExpressiveAccents.Caution
        boardState.connected && boardState.pcPasteReady && instantPasteEnabled -> ExpressiveAccents.Safe
        else -> cs.primary
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientThemeGlow(
            tint = ambientTint,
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
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topInsetDp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (showFirstUsePcGuide) {
            item(key = "first_use_pc_guide") {
                Box(modifier = Modifier.padding(bottom = 8.dp)) {
                    FirstUsePcGuideBanner(
                        detectedHostOs = detectedHostOs,
                        onOpenGuide = onOpenPcGuide,
                        onDismiss = onDismissPcGuide
                    )
                }
            }
        }

        if (patient == null) {
            // 无患者时的清爽初始态：不自动塞默认患者，直接引导医生自己新建
            item(key = "no_patient_hero") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrionTonalIcon(
                            icon = AirkeyIcons.PersonAdd,
                            accent = cs.primary,
                            shape = ExpressiveShapes.Cookie9Sided,
                            size = 56.dp,
                            iconSize = 26.dp
                        )
                        Text(
                            text = "还没有患者档案",
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface
                        )
                        Text(
                            text = "点击下方直接新建患者，先选科室再选疾病谱（或通用模板），即可按分块快速语音录入并发送到电脑。",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        OrionActionButton(
                            text = "新建患者档案",
                            icon = AirkeyIcons.PersonAdd,
                            onClick = onCreateFirstPatient,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (statusBanner.tone != StatusTone.NORMAL && statusBanner.message.isNotBlank()) {
                item(key = "no_patient_status") {
                    val statusColor = when (statusBanner.tone) {
                        StatusTone.SUCCESS -> ExpressiveAccents.safeText(cs.isLightSurface)
                        StatusTone.WARN -> ExpressiveAccents.cautionText(cs.isLightSurface)
                        StatusTone.DANGER -> cs.error
                        StatusTone.ACCENT -> cs.primary
                        StatusTone.NORMAL -> cs.onSurfaceVariant
                    }
                    Text(
                        text = statusBanner.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        } else {
            // 2. 临床工作台患者焦点卡：床号徽章 + 快速切患 + 当前阶段录入进度条 + 圆润操作按钮
            item(key = "patient_bar") {
                var headerMenuExpanded by remember(patient.id) { mutableStateOf(false) }
                val dueStatus = remember(patient) { ClinicalContextAssembler.computeCourseDueStatus(patient) }
                val careColor = when {
                    patient.archived -> cs.onSurfaceVariant
                    patient.careLevel == PatientCareLevel.CRITICAL -> cs.error
                    patient.careLevel == PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange
                    else -> cs.onSurfaceVariant
                }
                val careHighlight = !patient.archived && patient.careLevel != PatientCareLevel.NORMAL
                val isCustomTemplate = departmentName.isNotBlank() &&
                    departmentName != "通用科室" &&
                    departmentName != "默认科室"
                val isCustomDisease = diseaseName.isNotBlank() && diseaseName != "通用模板"
                val bedBadgeText = patient.bedNumber.filter { it.isDigit() }.take(2)
                    .ifEmpty { patient.code.trim().lastOrNull()?.toString() ?: "患" }

                val stageFilled = if (selectedStage.isDatedMultiRecord) {
                    activeDatedGroups.sumOf { it.filledCount }
                } else {
                    visibleBlocks.count { it.content.isNotBlank() }
                }
                val stageTotal = if (selectedStage.isDatedMultiRecord) {
                    activeDatedGroups.sumOf { it.blocks.size }
                } else {
                    visibleBlocks.size
                }
                val stageChars = if (selectedStage.isDatedMultiRecord) {
                    activeDatedGroups.sumOf { it.totalChars }
                } else {
                    visibleBlocks.sumOf { it.content.length }
                }
                val stageProgress = if (stageTotal > 0) (stageFilled.toFloat() / stageTotal.toFloat()).coerceIn(0f, 1f) else 0f

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 8.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = if (cs.isLightSurface) 0.55f else 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(cs.primaryContainer)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenPatientSwitcher()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = bedBadgeText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer
                                )
                            }

                            Spacer(Modifier.width(11.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenPatientSwitcher()
                                        }
                                        .padding(end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = patient.displayTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = AirkeyIcons.KeyboardArrowDown,
                                        contentDescription = "切换患者",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (patientCount > 1) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.surfaceContainer,
                                            modifier = Modifier.padding(start = 3.dp)
                                        ) {
                                            Text(
                                                text = "$patientCount 位",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = if (patient.archived) "已归档" else patient.careLevelBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (careHighlight) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = careColor,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenCareLevelSheet()
                                            }
                                            .padding(vertical = 1.dp)
                                    )
                                    if (!patient.archived && dueStatus.badgeText.isNotBlank()) {
                                        val dueColor = when {
                                            dueStatus.isUrgent -> cs.error
                                            dueStatus.isDue -> ExpressiveAccents.cautionText(cs.isLightSurface)
                                            else -> cs.onSurfaceVariant
                                        }
                                        Text(
                                            text = "·",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                                        )
                                        Text(
                                            text = dueStatus.badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (dueStatus.isDue) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = dueColor,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(enabled = dueStatus.isDue) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onQuickAddTodayDailyCourse()
                                                }
                                                .padding(vertical = 1.dp)
                                        )
                                    }
                                    if (isCustomTemplate || isCustomDisease) {
                                        val tplLabel = listOfNotNull(
                                            departmentName.takeIf { isCustomTemplate },
                                            diseaseName.takeIf { isCustomDisease }
                                        ).joinToString("·")
                                        Text(
                                            text = "· $tplLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary.copy(alpha = 0.10f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenTemplatePicker()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.Add,
                                    contentDescription = "套用模板或添加分块",
                                    tint = cs.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(Modifier.width(6.dp))
                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainer)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            headerMenuExpanded = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.MoreVert,
                                        contentDescription = "更多患者与模板操作",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                LiquidPopupMenu(
                                    expanded = headerMenuExpanded,
                                    onDismissRequest = { headerMenuExpanded = false }
                                ) {
                                    LiquidPopupMenuItem(
                                        text = "套用临床模板",
                                        icon = AirkeyIcons.AutoAwesome,
                                        accent = cs.primary,
                                        onClick = {
                                            headerMenuExpanded = false
                                            onOpenTemplatePicker()
                                        }
                                    )
                                    LiquidPopupMenuItem(
                                        text = "新建空白分块",
                                        icon = AirkeyIcons.Add,
                                        onClick = {
                                            headerMenuExpanded = false
                                            onCreateBlankBlockQuick()
                                        }
                                    )
                                    LiquidPopupMenuItem(
                                        text = "病情分级与病程周期",
                                        icon = AirkeyIcons.Tune,
                                        onClick = {
                                            headerMenuExpanded = false
                                            onOpenCareLevelSheet()
                                        }
                                    )
                                    LiquidPopupMenuItem(
                                        text = "编辑患者信息",
                                        icon = AirkeyIcons.Edit,
                                        onClick = {
                                            headerMenuExpanded = false
                                            onEditCurrentPatient()
                                        }
                                    )
                                    LiquidPopupDivider()
                                    LiquidPopupMenuItem(
                                        text = "查看汇总与导出 .md",
                                        icon = AirkeyIcons.Description,
                                        onClick = {
                                            headerMenuExpanded = false
                                            onOpenPatientDetail()
                                        }
                                    )
                                }
                            }
                        }

                        if (stageTotal > 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${selectedStage.label}进度 · 已录 $stageFilled/$stageTotal 块",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (stageChars > 0) "$stageChars 字" else "待录入",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (stageFilled > 0) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainer)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(stageProgress.coerceAtLeast(if (stageFilled > 0) 0.06f else 0f))
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(cs.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. 吸顶 M3 下划线 6 栏目切换条（彻底取消无意义的「全部」）
            stickyHeader(key = "stage_filter_row") {
                ClinicalStageTabRow(
                    selectedStage = selectedStage,
                    countForStage = { st ->
                        if (st.isDatedMultiRecord) datedGroupsByStage[st]?.size ?: 0
                        else patient.blocks.count { it.stage == st }
                    },
                    onSelectStage = onSelectStage,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            // 4. 发送中全局波浪进度卡片
            if (outputProgress.active) {
                item(key = "active_progress") {
                    Box(modifier = Modifier.padding(bottom = 10.dp)) {
                        ActiveSendingProgressCard(
                            outputProgress = outputProgress,
                            onTogglePause = onTogglePause,
                            onEmergencyStop = onEmergencyStop
                        )
                    }
                }
            }

            // 4.5 入院栏目顶部：折叠态合一为 40dp 轻量工具行（语音采集拆块 + 首次病程直达）；展开态呈现完整采集框
            if (selectedStage == RecordStage.ADMISSION) {
                val hasFilledAdm = visibleBlocks.any { it.content.isNotBlank() }
                item(key = "admission_unified_capture") {
                    Box(modifier = Modifier.padding(bottom = 10.dp)) {
                        AdmissionUnifiedCaptureCard(
                            patientId = patient.id,
                            captureText = patient.admissionRawCapture,
                            attachedImages = admissionAttachedImages,
                            hasFilledAdmissionBlocks = hasFilledAdm,
                            hasFirstCourse = hasFirstCourse,
                            aiConfigured = aiConfigured,
                            externalAiRelayTag = externalAiRelayTag,
                            parsing = aiBatchBusyTag == "admission",
                            otherAiBusy = aiBatchBusyTag != null && aiBatchBusyTag != "admission",
                            errorText = if (aiBatchBusyTag == null && aiBatchErrorTag == "admission") aiBatchErrorMessage else null,
                            canUndo = canUndoBatchTag == "admission",
                            onCaptureChange = onUpdateAdmissionCapture,
                            onPaste = onPasteAdmissionCapture,
                            onOpenInboxOrVision = onOpenAdmissionInboxOrVision,
                            onRemoveAttachedImage = onRemoveAdmissionAttachedImage,
                            onQuickProceedToFirstCourse = onQuickProceedToFirstCourse,
                            onClear = { onUpdateAdmissionCapture(patient.id, "") },
                            onTriggerParse = onTriggerAdmissionAiParse,
                            onTriggerExternalRelay = onTriggerAdmissionExternalAi,
                            onCancel = onCancelBatchAi,
                            onUndo = onUndoBatchAi,
                            onDismissError = onDismissBatchAiError,
                            onOpenAiSettings = onOpenAiSettings,
                            onRegisterDraftFlusher = onRegisterDraftFlusher,
                            onUnregisterDraftFlusher = onUnregisterDraftFlusher
                        )
                    }
                }
            }

            // 5. 分块列表（病程 / 评估 / 沟通 / 其他 4 个多条记录栏目统一采用按日期排序的折叠时间轴，支持多次新建）
            if (selectedStage.isDatedMultiRecord) {
                val noun = selectedStage.recordNoun
                val emptyBody = when (selectedStage) {
                    RecordStage.COURSE ->
                        "按住院顺位快速添加：首程 → 首次主治查房 → 首次主任查房 → 日常病程，自动按日期排序，点开编辑分块"
                    RecordStage.ASSESSMENT ->
                        "支持同一患者多次按日期归档评估：入院评估、病情变化评估、术前评估、出院评估，互不覆盖"
                    RecordStage.COMMUNICATION ->
                        "支持同一患者多次按日期记录医患沟通：入院谈话、结果回报、病情变化、操作手术及出院沟通，随时追加"
                    else ->
                        "支持按日期多次创建自定义文书（术前小结、阶段小结、转科记录、会诊记录或自建模板），自动折叠归档"
                }
                if (activeDatedGroups.isEmpty()) {
                    item(key = "empty_dated_groups_${selectedStage.id}") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OrionTonalIcon(
                                    icon = AirkeyIcons.EditNote,
                                    accent = cs.primary,
                                    shape = ExpressiveShapes.Cookie9Sided,
                                    size = 50.dp,
                                    iconSize = 24.dp
                                )
                                Text(
                                    text = "暂无按日期归档的${noun}记录",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = emptyBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OrionActionButton(
                                        text = "添加${noun}记录",
                                        icon = AirkeyIcons.Add,
                                        onClick = { onAddDatedRecord(selectedStage) },
                                        modifier = Modifier.weight(1.15f)
                                    )
                                    OrionActionButton(
                                        text = "套用模板",
                                        icon = AirkeyIcons.AutoAwesome,
                                        tonal = true,
                                        onClick = onOpenTemplatePicker,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "dated_toolbar_${selectedStage.id}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 2.dp, end = 2.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "共 ${activeDatedGroups.size} 次${noun}",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleCourseSortOrder()
                                },
                                shape = CircleShape,
                                color = cs.surfaceContainerLow,
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = if (courseSortAscending) "正序 ↑" else "倒序 ↓",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                            if (selectedStage == RecordStage.COURSE) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickAddTodayDailyCourse()
                                    },
                                    shape = CircleShape,
                                    color = cs.secondaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AirkeyIcons.Add,
                                            contentDescription = "今日日常病程",
                                            tint = cs.onSecondaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "今日日常",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddDatedRecord(selectedStage)
                                },
                                shape = CircleShape,
                                color = cs.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.Add,
                                        contentDescription = "添加${noun}",
                                        tint = cs.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "添加${noun}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(activeDatedGroups, key = { _, g -> g.groupId }) { groupIdx, group ->
                        val accent = blockPaletteAccents[groupIdx % blockPaletteAccents.size]
                        Box(modifier = Modifier.padding(bottom = if (groupIdx < activeDatedGroups.lastIndex) 8.dp else 12.dp)) {
                            CourseNoteGroupCard(
                                group = group,
                                expanded = expandedCourseGroupId == group.groupId,
                                accent = accent,
                                sendingBusy = outputProgress.active,
                                aiConfigured = aiConfigured,
                                externalAiRelayTag = externalAiRelayTag,
                                aiGeneratingThis = aiBatchBusyTag == group.groupId,
                                otherAiBusy = aiBatchBusyTag != null && aiBatchBusyTag != group.groupId,
                                aiErrorText = if (aiBatchBusyTag == null && aiBatchErrorTag == group.groupId) aiBatchErrorMessage else null,
                                canUndoThis = canUndoBatchTag == group.groupId,
                                onTriggerFirstCourseAi = { onTriggerFirstCourseAiGenerate(group) },
                                onTriggerExternalRelay = { onTriggerGroupExternalAi(group) },
                                onTriggerDailySplitAi = { rawText -> onTriggerDailyCourseAiSplit(group, rawText) },
                                onTriggerDailySplitExternal = { rawText -> onTriggerDailyCourseExternalAi(group, rawText) },
                                dailyVoiceDraft = dailyVoiceDraftsByGroup[group.groupId].orEmpty(),
                                onDailyVoiceDraftChange = { raw -> onUpdateDailyVoiceDraft(group.groupId, raw) },
                                dailyAttachedImages = dailyAttachedImagesByGroup[group.groupId].orEmpty(),
                                onRemoveDailyAttachedImage = { imgId -> onRemoveDailyAttachedImage(group.groupId, imgId) },
                                onOpenCourseLabsIntake = { onOpenCourseLabsIntake(group) },
                                onCancelBatchAi = onCancelBatchAi,
                                onUndoBatchAi = onUndoBatchAi,
                                onDismissBatchAiError = onDismissBatchAiError,
                                onOpenAiSettings = onOpenAiSettings,
                                onToggleExpand = { onToggleCourseExpand(group.groupId) },
                                onEditMeta = { onEditCourseMeta(group) },
                                onAddSubBlock = { onAddBlockToCourse(group) },
                                onSendWholeCourse = { onSendCourseGroup(group) },
                                onDeleteWholeCourse = { onDeleteCourseGroup(group) },
                                onExpandBlock = onExpandBlock,
                                onRenameBlock = onRenameBlock,
                                onPasteToBlock = onPasteToBlock,
                                onSendSingleBlock = onSendSingleBlock,
                                onMoveBlock = onMoveBlock,
                                onDeleteBlock = onDeleteBlock
                            )
                        }
                    }
                }
            } else if (visibleBlocks.isEmpty()) {
                item(key = "empty_blocks") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 26.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrionTonalIcon(
                                icon = AirkeyIcons.AutoAwesome,
                                accent = cs.primary,
                                shape = ExpressiveShapes.Cookie9Sided,
                                size = 50.dp,
                                iconSize = 24.dp
                            )
                            Text(
                                text = "「${selectedStage.label}」暂无病历分块",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = "点下方「套用模板」将直接跳至「$departmentName · $diseaseName」对应分类，或新建空白块",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OrionActionButton(
                                    text = "套用模板",
                                    icon = AirkeyIcons.AutoAwesome,
                                    onClick = onOpenTemplatePicker,
                                    modifier = Modifier.weight(1f)
                                )
                                OrionActionButton(
                                    text = "新建空白块",
                                    icon = AirkeyIcons.Add,
                                    tonal = true,
                                    onClick = onCreateBlankBlockQuick,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(visibleBlocks, key = { _, b -> b.id }) { index, block ->
                    val cardShape = if (block.content.isBlank()) {
                        RoundedCornerShape(16.dp)
                    } else {
                        RoundedCornerShape(20.dp)
                    }
                    Box(
                        modifier = Modifier.padding(
                            bottom = if (index < visibleBlocks.lastIndex) 8.dp else 14.dp
                        )
                    ) {
                        PatientBlockCard(
                            block = block,
                            index = index,
                            shape = cardShape,
                            canMoveUp = index > 0,
                            canMoveDown = index < visibleBlocks.lastIndex,
                            sendingBusy = outputProgress.active,
                            onExpand = { onExpandBlock(block) },
                            onRename = { onRenameBlock(block) },
                            onPaste = { onPasteToBlock(block) },
                            onSendSingle = { onSendSingleBlock(block) },
                            onMoveUp = { onMoveBlock(block, -1, visibleBlockIds) },
                            onMoveDown = { onMoveBlock(block, 1, visibleBlockIds) },
                            onDelete = { onDeleteBlock(block) }
                        )
                    }
                }
            }

            // 6. 底部整段发送按钮（仅存在可发送内容时显示）+ 非常态状态提示
            item(key = "send_all_area") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sendableCount = visibleBlocks.count { it.content.isNotBlank() }
                    val sendableGroupCount = activeDatedGroups.count { it.filledCount > 0 }
                    val hasSendable = if (selectedStage.isDatedMultiRecord) sendableGroupCount > 0 else sendableCount > 0
                    AnimatedContent(
                        targetState = !outputProgress.active && hasSendable,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "send_all_switch"
                    ) { showSendAll ->
                        if (showSendAll) {
                            val label = if (selectedStage.isDatedMultiRecord) {
                                "按日期发送全部 $sendableGroupCount 次${selectedStage.recordNoun}到电脑"
                            } else {
                                "发送「${selectedStage.label}」全部 $sendableCount 块到电脑"
                            }
                            OrionActionButton(
                                text = label,
                                icon = AirkeyIcons.Send,
                                onClick = { onSendBatchBlocks(selectedStage) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Spacer(Modifier.height(0.dp))
                        }
                    }

                    if (statusBanner.tone != StatusTone.NORMAL && statusBanner.message.isNotBlank()) {
                        val statusColor = when (statusBanner.tone) {
                            StatusTone.SUCCESS -> ExpressiveAccents.safeText(cs.isLightSurface)
                            StatusTone.WARN -> ExpressiveAccents.cautionText(cs.isLightSurface)
                            StatusTone.DANGER -> cs.error
                            StatusTone.ACCENT -> cs.primary
                            StatusTone.NORMAL -> cs.onSurfaceVariant
                        }
                        Text(
                            text = statusBanner.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
        }

        // 注册到根级单次捕获共享顶栏（复用 appBackdrop，0 额外 FBO）
        RegisterSharedTopBar(key = "tab_input_blocks", atTop = atTop) {
            TopDualLinkBar(
                dualLink = dualLink,
                unicodeMode = unicodeMode,
                speedLevel = speedLevel,
                pcPasteActive = boardState.connected && boardState.pcPasteReady && instantPasteEnabled,
                onOpenConnection = onOpenConnection,
                onOpenQuickModeSheet = onOpenQuickModeSheet,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
internal fun AttachedReportImagesStrip(
    images: List<ReceivedClipboardItem>,
    accent: Color,
    hintText: String? = null,
    onClearAll: (() -> Unit)? = null,
    onRemove: (Long) -> Unit,
    onAddMore: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(AirkeyIcons.Image, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = hintText ?: "已挂 ${images.size} 张报告图 · 点 AI 将连同口述一步带图拆填",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onClearAll != null) {
                Text(
                    text = "清空",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.error,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearAll()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(images, key = { _, img -> "att_${img.id}" }) { idx, img ->
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                ) {
                    InboxImageThumbnail(
                        item = img,
                        maxEdgePx = 200,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                            .size(17.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(cs.surface.copy(alpha = 0.9f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRemove(img.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Close,
                            contentDescription = "移除报告图",
                            tint = cs.onSurface,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
            if (onAddMore != null) {
                item(key = "att_add_more") {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = accent.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddMore()
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(AirkeyIcons.Add, contentDescription = "加报告图", tint = accent, modifier = Modifier.size(18.dp))
                            Text("加图", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdmissionUnifiedCaptureCard(
    patientId: String,
    captureText: String,
    attachedImages: List<ReceivedClipboardItem> = emptyList(),
    hasFilledAdmissionBlocks: Boolean,
    hasFirstCourse: Boolean,
    aiConfigured: Boolean,
    externalAiRelayTag: String? = null,
    parsing: Boolean,
    otherAiBusy: Boolean,
    errorText: String?,
    canUndo: Boolean,
    onCaptureChange: (patientId: String, raw: String) -> Unit,
    onPaste: () -> Unit,
    onOpenInboxOrVision: () -> Unit = {},
    onRemoveAttachedImage: (Long) -> Unit = {},
    onQuickProceedToFirstCourse: () -> Unit = {},
    onClear: () -> Unit,
    onTriggerParse: () -> Unit,
    onTriggerExternalRelay: () -> Unit = {},
    onCancel: () -> Unit,
    onUndo: () -> Unit,
    onDismissError: () -> Unit,
    onOpenAiSettings: (sceneId: String?) -> Unit,
    onRegisterDraftFlusher: (String, () -> Unit) -> Unit = { _, _ -> },
    onUnregisterDraftFlusher: (String, () -> Unit) -> Unit = { _, _ -> }
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var expanded by remember(patientId) { mutableStateOf(!hasFilledAdmissionBlocks) }
    var localCapture by remember(patientId) { mutableStateOf(captureText) }
    var lastCommittedCapture by remember(patientId) { mutableStateOf(captureText) }
    var showClearCaptureConfirm by remember(patientId) { mutableStateOf(false) }
    val latestOnCaptureChange by rememberUpdatedState(onCaptureChange)

    fun flushCaptureNow() {
        val pending = localCapture
        if (pending != lastCommittedCapture) {
            lastCommittedCapture = pending
            latestOnCaptureChange(patientId, pending)
        }
    }

    // 仅在外部粘贴/清空改变 captureText 时同步本地草稿，消除拼音输入跳光标与逐字重组
    LaunchedEffect(patientId, captureText) {
        if (captureText != lastCommittedCapture) {
            localCapture = captureText
            lastCommittedCapture = captureText
        }
    }

    LaunchedEffect(patientId, localCapture) {
        val current = localCapture
        if (current != lastCommittedCapture) {
            delay(200L)
            lastCommittedCapture = current
            latestOnCaptureChange(patientId, current)
        }
    }

    DisposableEffect(patientId, lifecycleOwner) {
        val flusherKey = "admission_capture:$patientId"
        val flusher: () -> Unit = { flushCaptureNow() }
        onRegisterDraftFlusher(flusherKey, flusher)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                flushCaptureNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onUnregisterDraftFlusher(flusherKey, flusher)
            flushCaptureNow()
        }
    }

    val isExpanded = expanded || parsing || errorText != null

    if (!isExpanded) {
        // 折叠态：单行 40dp 轻量工具栏（合并「语音采集拆块」与「下一步：首次病程」，彻底解放首屏正文）
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = true
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = if (cs.isLightSurface) 0.55f else 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AirkeyIcons.AutoAwesome,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    val summary = buildString {
                        append("语音采集拆块")
                        if (localCapture.isNotBlank()) append(" · ${localCapture.length}字")
                        if (attachedImages.isNotEmpty()) append(" · ${attachedImages.size}图")
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (canUndo) {
                        Text(
                            text = "撤销",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUndo()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = AirkeyIcons.ExpandMore,
                        contentDescription = "展开语音采集",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (hasFilledAdmissionBlocks) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickProceedToFirstCourse()
                    },
                    modifier = Modifier.heightIn(min = 42.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasFirstCourse) "首次病程" else "生成首程",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimaryContainer,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = AirkeyIcons.KeyboardArrowRight,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !parsing) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = false
                    }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AirkeyIcons.AutoAwesome,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "入院统一语音采集",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (localCapture.isBlank()) {
                            "口述全部病史与查体，按 HIS 阳性模式自动拆填"
                        } else {
                            "已暂存 ${localCapture.length} 字 · 点击收起"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "规则 ›",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAiSettings("admission")
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
                Icon(
                    imageVector = AirkeyIcons.ExpandLess,
                    contentDescription = "收起",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                    OutlinedTextField(
                        value = localCapture,
                        onValueChange = { localCapture = it },
                        enabled = !parsing,
                        placeholder = {
                            Text("一次性语音口述主诉、现病史、阳性既往/查体与辅检，或附报告图一步拆块…")
                        },
                        minLines = 3,
                        maxLines = 8,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (attachedImages.isNotEmpty()) {
                        AttachedReportImagesStrip(
                            images = attachedImages,
                            accent = cs.primary,
                            onRemove = onRemoveAttachedImage,
                            onAddMore = {
                                flushCaptureNow()
                                onOpenInboxOrVision()
                            }
                        )
                    }

                    if (parsing) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "AI 正在拆解病史并填入下方各块…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "取消",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.error,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onCancel() }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    } else if (errorText != null) {
                        AiInlineErrorBanner(
                            errorMessage = errorText,
                            onOpenSettings = { onOpenAiSettings("admission") },
                            onDismiss = onDismissError
                        )
                    } else if (canUndo) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = ExpressiveAccents.Safe.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AirkeyIcons.AutoAwesome, null, tint = safeFg, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "已填入下方入院各块，请点开核对后发送",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = safeFg,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "整批撤销",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onUndo() }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BlockTinyAction(AirkeyIcons.ContentPaste, "粘贴", enabled = !parsing, onClick = {
                            flushCaptureNow()
                            onPaste()
                        })
                        BlockTinyAction(
                            AirkeyIcons.Image,
                            if (attachedImages.isEmpty()) "报告图" else "报告图(${attachedImages.size})",
                            enabled = !parsing,
                            onClick = {
                                flushCaptureNow()
                                onOpenInboxOrVision()
                            }
                        )
                        if (localCapture.isNotEmpty() && !parsing) {
                            BlockTinyAction(AirkeyIcons.Clear, "清空", enabled = true, onClick = {
                                if (localCapture.length >= 10) {
                                    showClearCaptureConfirm = true
                                } else {
                                    localCapture = ""
                                    lastCommittedCapture = ""
                                    onClear()
                                }
                            })
                        }
                        Spacer(Modifier.weight(1f))
                        if (parsing) {
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 1.8.dp,
                                        color = cs.primary
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "拆解中…",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            OrionCompactAiSplitButton(
                                primaryLabel = if (attachedImages.isNotEmpty()) "带图拆块" else "AI 拆块",
                                aiConfigured = aiConfigured || attachedImages.isNotEmpty(),
                                externalAiRelayTag = externalAiRelayTag,
                                enabled = !otherAiBusy && (localCapture.isNotBlank() || attachedImages.isNotEmpty() || !aiConfigured),
                                pickerEnabled = !otherAiBusy && (localCapture.isNotBlank() || attachedImages.isNotEmpty()),
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                                unconfiguredLabel = "配置 AI",
                                onPrimaryClick = {
                                    flushCaptureNow()
                                    if (!aiConfigured && attachedImages.isEmpty()) onOpenAiSettings("admission") else onTriggerParse()
                                },
                                onOpenPicker = {
                                    flushCaptureNow()
                                    onTriggerExternalRelay()
                                }
                            )
                        }
                    }
            }
        }
    }

    if (showClearCaptureConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCaptureConfirm = false },
            title = { Text("清空采集内容？") },
            text = { Text("当前统一语音采集框已有 ${localCapture.length} 字，清空后无法恢复，确定清空吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showClearCaptureConfirm = false
                    localCapture = ""
                    lastCommittedCapture = ""
                    onClear()
                }) {
                    Text("确认清空", color = cs.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCaptureConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CourseNoteGroupCard(
    group: CourseNoteGroup,
    expanded: Boolean,
    accent: Color,
    sendingBusy: Boolean,
    aiConfigured: Boolean,
    externalAiRelayTag: String? = null,
    aiGeneratingThis: Boolean,
    otherAiBusy: Boolean,
    aiErrorText: String?,
    canUndoThis: Boolean,
    onTriggerFirstCourseAi: () -> Unit,
    onTriggerExternalRelay: () -> Unit = {},
    onTriggerDailySplitAi: (String) -> Unit = {},
    onTriggerDailySplitExternal: (String) -> Unit = {},
    dailyVoiceDraft: String = "",
    onDailyVoiceDraftChange: (String) -> Unit = {},
    dailyAttachedImages: List<ReceivedClipboardItem> = emptyList(),
    onRemoveDailyAttachedImage: (Long) -> Unit = {},
    onOpenCourseLabsIntake: () -> Unit = {},
    onCancelBatchAi: () -> Unit,
    onUndoBatchAi: () -> Unit,
    onDismissBatchAiError: () -> Unit,
    onOpenAiSettings: (sceneId: String?) -> Unit,
    onToggleExpand: () -> Unit,
    onEditMeta: () -> Unit,
    onAddSubBlock: () -> Unit,
    onSendWholeCourse: () -> Unit,
    onDeleteWholeCourse: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onRenameBlock: (PatientBlock) -> Unit,
    onPasteToBlock: (PatientBlock) -> Unit,
    onSendSingleBlock: (PatientBlock) -> Unit,
    onMoveBlock: (PatientBlock, Int, List<String>) -> Unit,
    onDeleteBlock: (PatientBlock) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = expressiveTonalPair(accent)
    val groupBlockIds = remember(group.blocks) { group.blocks.map { it.id } }
    var groupMenuExpanded by remember(group.groupId) { mutableStateOf(false) }

    val dateParts = group.dateText.trim().split(' ')
    val mdPart = dateParts.getOrNull(0)?.let { d ->
        if (d.length >= 10 && d[4] == '-') d.substring(5, 10) else d.take(6)
    }.orEmpty().ifBlank { "病程" }
    val hmPart = dateParts.getOrNull(1)?.take(5).orEmpty()
    val allFilledSent = group.filledCount > 0 && group.blocks.filter { it.content.isNotBlank() }.all {
        it.sendStatus == BlockSendStatus.SENT_UP_TO_DATE
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) cs.primary.copy(alpha = 0.30f) else cs.outlineVariant.copy(alpha = 0.24f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 折叠标题头：左日期标签 · 中间病程名与统计 · 右单发整次 + ⋮ 更多菜单 + 展开箭头
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = mdPart,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            maxLines = 1
                        )
                        if (hmPart.isNotEmpty()) {
                            Text(
                                text = hmPart,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${group.filledCount}/${group.blocks.size} 块 · ${group.totalChars} 字",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (group.filledCount > 0) cs.onSurfaceVariant
                        else cs.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(4.dp))
                val noun = group.stage.recordNoun
                val canSendGroup = !sendingBusy && group.filledCount > 0
                if (canSendGroup) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (allFilledSent) cs.surfaceContainer else cs.primary.copy(alpha = 0.12f))
                            .border(
                                BorderStroke(
                                    0.75.dp,
                                    if (allFilledSent) cs.outlineVariant.copy(alpha = 0.40f) else cs.primary.copy(alpha = 0.26f)
                                ),
                                CircleShape
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendWholeCourse()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Send,
                            contentDescription = "发送整次${noun}到电脑",
                            tint = if (allFilledSent) cs.onSurfaceVariant.copy(alpha = 0.72f) else cs.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                groupMenuExpanded = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.MoreVert,
                            contentDescription = "更多${noun}操作",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    LiquidPopupMenu(
                        expanded = groupMenuExpanded,
                        onDismissRequest = { groupMenuExpanded = false }
                    ) {
                        LiquidPopupMenuItem(
                            text = "修改日期与标题",
                            icon = AirkeyIcons.Edit,
                            onClick = {
                                groupMenuExpanded = false
                                onEditMeta()
                            }
                        )
                        LiquidPopupMenuItem(
                            text = "新增一个分块",
                            icon = AirkeyIcons.Add,
                            onClick = {
                                groupMenuExpanded = false
                                onAddSubBlock()
                            }
                        )
                        LiquidPopupDivider()
                        LiquidPopupMenuItem(
                            text = "删除本次${noun}",
                            icon = AirkeyIcons.DeleteOutline,
                            danger = true,
                            onClick = {
                                groupMenuExpanded = false
                                onDeleteWholeCourse()
                            }
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                    contentDescription = if (expanded) "收起分块" else "展开分块",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // 点开后呈现该次记录下的各个分块（首次病程、入院/出院评估及入院/出院沟通顶部均提供一键 AI 生成横幅）
            AnimatedVisibility(visible = expanded) {
                val isFirstCourse = group.stage == RecordStage.COURSE && (
                    group.title.contains("首次病程") ||
                        group.blocks.any { it.sectionKey == SectionKeys.CASE_SUMMARY || it.sectionKey == SectionKeys.DX_BASIS }
                    )
                val isDailyCourse = group.stage == RecordStage.COURSE && !isFirstCourse && (
                    group.title.contains("日常") ||
                        (group.blocks.any { it.sectionKey == SectionKeys.ROUND_SUBJ } &&
                            group.blocks.any { it.sectionKey == SectionKeys.ROUND_PLAN } &&
                            group.blocks.none { it.sectionKey == SectionKeys.ROUND_ANALYSIS })
                    )
                val isDischargeAssess = group.stage == RecordStage.ASSESSMENT && (
                    group.blocks.any { it.sectionKey == SectionKeys.DISCHARGE_ASSESS } ||
                        group.title.contains("出院")
                    )
                val isAdmissionAssess = group.stage == RecordStage.ASSESSMENT && !isDischargeAssess && (
                    group.title.contains("入院") ||
                        (!group.title.contains("变化") && !group.title.contains("术前") && !group.title.contains("操作"))
                    )
                val isMidStayAssess = group.stage == RecordStage.ASSESSMENT && !isDischargeAssess && !isAdmissionAssess
                val isDischargeComm = group.stage == RecordStage.COMMUNICATION && (
                    group.blocks.any { it.sectionKey == SectionKeys.COMM_DISCHARGE } ||
                        group.title.contains("出院")
                    )
                val isAdmissionComm = group.stage == RecordStage.COMMUNICATION && !isDischargeComm && (
                    group.blocks.any { it.sectionKey == SectionKeys.COMM_ADMIT } ||
                        group.title.contains("入院")
                    )
                val isMidStayComm = group.stage == RecordStage.COMMUNICATION && !isDischargeComm && !isAdmissionComm
                val groupAiBannerInfo: Pair<String, String>? = when {
                    isFirstCourse ->
                        "AI 生成首程核心块" to "依入院记录与初步诊断生成病例特点与依据"
                    isAdmissionAssess ->
                        "AI 生成入院评估" to "依首程/入院提炼四维评估"
                    isMidStayAssess ->
                        "AI 生成${group.title}" to "结合近期查房进展提炼四维评估"
                    isDischargeAssess ->
                        "AI 生成出院评估" to "依出院记录与病程提炼四维评估"
                    isAdmissionComm ->
                        "AI 生成入院首次谈话" to "扣紧拟诊、方案与主要风险"
                    isMidStayComm ->
                        "AI 生成病程沟通" to "结合近期新结果与病情变化直奔核心"
                    isDischargeComm ->
                        "AI 生成出院前沟通" to "提炼转归、带药复诊与急症警示"
                    else -> null
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isDailyCourse) {
                        var dailyVoiceExpanded by remember(group.groupId) {
                            mutableStateOf(
                                group.filledCount == 0 ||
                                    dailyVoiceDraft.isNotBlank() ||
                                    dailyAttachedImages.isNotEmpty()
                            )
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerLow
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dailyVoiceExpanded = !dailyVoiceExpanded
                                        }
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.AutoAwesome,
                                        contentDescription = null,
                                        tint = ExpressiveAccents.Teal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    val voiceSummary = buildString {
                                        append("口述拆填 3 块")
                                        if (!dailyVoiceExpanded && dailyVoiceDraft.isNotBlank()) append(" · ${dailyVoiceDraft.length}字")
                                        if (!dailyVoiceExpanded && dailyAttachedImages.isNotEmpty()) append(" · ${dailyAttachedImages.size}图")
                                    }
                                    Text(
                                        text = voiceSummary,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ExpressiveAccents.Teal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (dailyVoiceExpanded) {
                                        Text(
                                            text = "规则 ›",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onOpenAiSettings("course_analysis_plan")
                                                }
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (dailyVoiceExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                        contentDescription = if (dailyVoiceExpanded) "收起口述框" else "展开口述框",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(visible = dailyVoiceExpanded || aiGeneratingThis) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 11.dp, end = 11.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = dailyVoiceDraft,
                                            onValueChange = onDailyVoiceDraftChange,
                                            enabled = !aiGeneratingThis,
                                            placeholder = {
                                                Text("口述今日症状体征、新化验或医嘱调整，或附报告图…")
                                            },
                                            minLines = 2,
                                            maxLines = 5,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (dailyAttachedImages.isNotEmpty()) {
                                            AttachedReportImagesStrip(
                                                images = dailyAttachedImages,
                                                accent = ExpressiveAccents.Teal,
                                                onRemove = onRemoveDailyAttachedImage,
                                                onAddMore = onOpenCourseLabsIntake
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            BlockTinyAction(
                                                AirkeyIcons.Image,
                                                if (dailyAttachedImages.isEmpty()) "报告图" else "报告图(${dailyAttachedImages.size})",
                                                enabled = !aiGeneratingThis
                                            ) {
                                                onOpenCourseLabsIntake()
                                            }
                                            if (dailyVoiceDraft.isNotEmpty() && !aiGeneratingThis) {
                                                BlockTinyAction(AirkeyIcons.Clear, "清空", enabled = true) {
                                                    onDailyVoiceDraftChange("")
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            if (aiGeneratingThis) {
                                                Surface(
                                                    onClick = { onCancelBatchAi() },
                                                    shape = CircleShape,
                                                    color = cs.errorContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(13.dp),
                                                            strokeWidth = 1.8.dp,
                                                            color = cs.onErrorContainer
                                                        )
                                                        Spacer(Modifier.width(5.dp))
                                                        Text("取消", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onErrorContainer)
                                                    }
                                                }
                                            } else {
                                                OrionCompactAiSplitButton(
                                                    primaryLabel = if (dailyAttachedImages.isNotEmpty()) "带图拆3块" else "AI 拆填3块",
                                                    aiConfigured = aiConfigured || dailyAttachedImages.isNotEmpty(),
                                                    externalAiRelayTag = externalAiRelayTag,
                                                    enabled = !otherAiBusy && (dailyVoiceDraft.isNotBlank() || dailyAttachedImages.isNotEmpty() || !aiConfigured),
                                                    pickerEnabled = !otherAiBusy && (dailyVoiceDraft.isNotBlank() || dailyAttachedImages.isNotEmpty()),
                                                    containerColor = ExpressiveAccents.Teal,
                                                    contentColor = Color.White,
                                                    unconfiguredLabel = "配 AI",
                                                    onPrimaryClick = {
                                                        if (!aiConfigured && dailyAttachedImages.isEmpty()) {
                                                            onOpenAiSettings("course_analysis_plan")
                                                        } else {
                                                            onTriggerDailySplitAi(dailyVoiceDraft)
                                                        }
                                                    },
                                                    onOpenPicker = { onTriggerDailySplitExternal(dailyVoiceDraft) }
                                                )
                                            }
                                        }
                                        if (aiErrorText != null) {
                                            AiInlineErrorBanner(
                                                errorMessage = aiErrorText,
                                                onOpenSettings = { onOpenAiSettings("course_analysis_plan") },
                                                onDismiss = onDismissBatchAiError
                                            )
                                        } else if (canUndoThis) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "已拆填入下方 3 块，请核对后发送",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ExpressiveAccents.safeText(cs.isLightSurface),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "整批撤销",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = cs.primary,
                                                    modifier = Modifier.clip(CircleShape).clickable { onUndoBatchAi() }.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (groupAiBannerInfo != null) {
                        val (bannerTitle, bannerSub) = groupAiBannerInfo
                        val bannerSceneId = if (isFirstCourse) "first_course" else "assess_comm"
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = bannerTitle,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "规则 ›",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = cs.primary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onOpenAiSettings(bannerSceneId)
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = bannerSub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (aiGeneratingThis) {
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCancelBatchAi()
                                            },
                                            enabled = !otherAiBusy,
                                            shape = CircleShape,
                                            color = cs.errorContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(13.dp),
                                                    strokeWidth = 1.8.dp,
                                                    color = cs.onErrorContainer
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text("取消", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onErrorContainer)
                                            }
                                        }
                                    } else {
                                        OrionCompactAiSplitButton(
                                            primaryLabel = "AI 生成",
                                            aiConfigured = aiConfigured,
                                            externalAiRelayTag = externalAiRelayTag,
                                            enabled = !otherAiBusy,
                                            pickerEnabled = !otherAiBusy,
                                            containerColor = cs.primary,
                                            contentColor = cs.onPrimary,
                                            unconfiguredLabel = "配 AI",
                                            onPrimaryClick = {
                                                if (!aiConfigured) onOpenAiSettings(bannerSceneId) else onTriggerFirstCourseAi()
                                            },
                                            onOpenPicker = onTriggerExternalRelay
                                        )
                                    }
                                }
                                if (aiErrorText != null) {
                                    AiInlineErrorBanner(
                                        errorMessage = aiErrorText,
                                        onOpenSettings = { onOpenAiSettings(bannerSceneId) },
                                        onDismiss = onDismissBatchAiError
                                    )
                                } else if (canUndoThis) {
                                    val undoBannerText = when (group.stage) {
                                        RecordStage.COURSE -> "已依据入院记录填入首程，请核对后发送"
                                        RecordStage.ASSESSMENT -> "已自动生成评估正文，请核对后发送"
                                        RecordStage.COMMUNICATION -> "已自动生成沟通正文，请核对后发送"
                                        else -> "已由 AI 生成本组正文，请核对后发送"
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = undoBannerText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ExpressiveAccents.safeText(cs.isLightSurface),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "整批撤销",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.primary,
                                            modifier = Modifier.clip(CircleShape).clickable { onUndoBatchAi() }.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        group.blocks.forEachIndexed { subIdx, block ->
                            PatientBlockCard(
                                block = block,
                                index = subIdx,
                                shape = RoundedCornerShape(14.dp),
                                nestedInGroup = true,
                                canMoveUp = subIdx > 0,
                                canMoveDown = subIdx < group.blocks.lastIndex,
                                sendingBusy = sendingBusy,
                                onExpand = { onExpandBlock(block) },
                                onRename = { onRenameBlock(block) },
                                onPaste = { onPasteToBlock(block) },
                                onSendSingle = { onSendSingleBlock(block) },
                                onMoveUp = { onMoveBlock(block, -1, groupBlockIds) },
                                onMoveDown = { onMoveBlock(block, 1, groupBlockIds) },
                                onDelete = { onDeleteBlock(block) }
                            )
                        }
                    }
                    if (group.blocks.isEmpty()) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddSubBlock()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.Add,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "新增分块",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PatientBlockCard(
    block: PatientBlock,
    index: Int,
    shape: Shape,
    nestedInGroup: Boolean = false,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    sendingBusy: Boolean,
    onExpand: () -> Unit,
    onRename: () -> Unit,
    onPaste: () -> Unit,
    onSendSingle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var moreMenuExpanded by remember(block.id) { mutableStateOf(false) }
    val isSentClean = block.sendStatus == BlockSendStatus.SENT_UP_TO_DATE
    val isModified = block.sendStatus == BlockSendStatus.MODIFIED_AFTER_SEND
    val isEmptyBlock = block.content.isBlank()
    val containerColor = when {
        isEmptyBlock && nestedInGroup -> cs.surfaceContainer.copy(alpha = 0.55f)
        isEmptyBlock -> cs.surfaceContainerLow
        nestedInGroup -> cs.surfaceContainerLow
        else -> cs.surfaceContainerLowest
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onExpand()
            },
        shape = shape,
        color = containerColor,
        border = when {
            isModified -> BorderStroke(1.dp, ExpressiveAccents.Caution.copy(alpha = 0.50f))
            isEmptyBlock -> BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = if (cs.isLightSurface) 0.42f else 0.20f))
            else -> BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = if (cs.isLightSurface) 0.55f else 0.26f))
        }
    ) {
        if (isEmptyBlock) {
            // 空块 / 无阳性免改 HIS：视觉退居次级柔和灰卡，统一中性色标签（彻底告别刺眼青绿）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(start = 13.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = cs.onSurface.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = cs.surfaceContainer
                ) {
                    Text(
                        text = if (block.sendStatus == BlockSendStatus.EMPTY_POSITIVE_OPTIONAL) {
                            "免改 HIS"
                        } else {
                            "待录入"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(2.dp))
                BlockMoreMenuButton(
                    expanded = moreMenuExpanded,
                    sendingBusy = sendingBusy,
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        moreMenuExpanded = true
                    },
                    onDismiss = { moreMenuExpanded = false },
                    onPaste = onPaste,
                    onRename = onRename,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onDelete = onDelete
                )
            }
        } else {
            // 有内容分块：独立 20dp 纯白圆角卡 + 圆角序号徽章 + 状态驱动发送钮
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 13.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSentClean) cs.surfaceContainer else cs.primary.copy(alpha = 0.11f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSentClean) cs.onSurfaceVariant else cs.primary
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "${block.content.length}字",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.width(6.dp))
                    // 柔和浅底主色发送钮：降低右侧连排压迫感（底部整段发送保留实心主色）
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    sendingBusy -> cs.surfaceContainerHighest
                                    isSentClean -> cs.surfaceContainer
                                    else -> cs.primary.copy(alpha = 0.12f)
                                }
                            )
                            .border(
                                BorderStroke(
                                    0.75.dp,
                                    when {
                                        sendingBusy -> Color.Transparent
                                        isSentClean -> cs.outlineVariant.copy(alpha = 0.40f)
                                        else -> cs.primary.copy(alpha = 0.26f)
                                    }
                                ),
                                CircleShape
                            )
                            .clickable(enabled = !sendingBusy) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendSingle()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Send,
                            contentDescription = if (isSentClean) "重新发送此块到电脑" else "发送此块到电脑",
                            tint = when {
                                sendingBusy -> cs.onSurfaceVariant.copy(alpha = 0.4f)
                                isSentClean -> cs.onSurfaceVariant.copy(alpha = 0.72f)
                                else -> cs.primary
                            },
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Spacer(Modifier.width(2.dp))
                    BlockMoreMenuButton(
                        expanded = moreMenuExpanded,
                        sendingBusy = sendingBusy,
                        canMoveUp = canMoveUp,
                        canMoveDown = canMoveDown,
                        onToggle = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            moreMenuExpanded = true
                        },
                        onDismiss = { moreMenuExpanded = false },
                        onPaste = onPaste,
                        onRename = onRename,
                        onMoveUp = onMoveUp,
                        onMoveDown = onMoveDown,
                        onDelete = onDelete
                    )
                }

                Text(
                    text = block.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSentClean) cs.onSurfaceVariant else cs.onSurface.copy(alpha = 0.88f),
                    maxLines = if (isSentClean) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 33.dp, end = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun BlockMoreMenuButton(
    expanded: Boolean,
    sendingBusy: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    onPaste: () -> Unit,
    onRename: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Box {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AirkeyIcons.MoreVert,
                contentDescription = "更多块操作",
                tint = cs.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(17.dp)
            )
        }
        LiquidPopupMenu(
            expanded = expanded,
            onDismissRequest = onDismiss
        ) {
            LiquidPopupMenuItem(
                text = "粘贴剪贴板",
                icon = AirkeyIcons.ContentPaste,
                enabled = !sendingBusy,
                onClick = {
                    onDismiss()
                    onPaste()
                }
            )
            LiquidPopupMenuItem(
                text = "修改标题",
                icon = AirkeyIcons.Edit,
                enabled = !sendingBusy,
                onClick = {
                    onDismiss()
                    onRename()
                }
            )
            if (canMoveUp) {
                LiquidPopupMenuItem(
                    text = "上移一块",
                    icon = AirkeyIcons.ArrowUpward,
                    onClick = {
                        onDismiss()
                        onMoveUp()
                    }
                )
            }
            if (canMoveDown) {
                LiquidPopupMenuItem(
                    text = "下移一块",
                    icon = AirkeyIcons.ArrowDownward,
                    onClick = {
                        onDismiss()
                        onMoveDown()
                    }
                )
            }
            LiquidPopupDivider()
            LiquidPopupMenuItem(
                text = "删除此块",
                icon = AirkeyIcons.DeleteOutline,
                danger = true,
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun BlockTinyAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = cs.primary, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActiveSendingProgressCard(
    outputProgress: OutputProgressState,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = glassGroupBackground(),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val titleText = when {
                    outputProgress.countdownSec > 0 ->
                        "${outputProgress.taskTitle} · 请切到电脑目标窗口 ${outputProgress.countdownSec}s"
                    outputProgress.paused ->
                        "已暂停 · ${outputProgress.sent} / ${outputProgress.total} ${outputProgress.unitLabel}"
                    else ->
                        "${outputProgress.taskTitle} · ${outputProgress.sent} / ${outputProgress.total} ${outputProgress.unitLabel}"
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                val pct = if (outputProgress.total > 0) (outputProgress.sent * 100) / outputProgress.total else 0
                Text(
                    text = if (outputProgress.countdownSec > 0) "准备中" else "$pct%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )
            }

            val expressiveMotion = LocalRenderingPolicy.current.expressiveMotion
            if (outputProgress.countdownSec > 0) {
                if (expressiveMotion) {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = cs.primary,
                        trackColor = cs.surfaceContainerHighest
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = cs.primary,
                        trackColor = cs.surfaceContainerHighest
                    )
                }
            } else {
                val fraction = if (outputProgress.total > 0) {
                    (outputProgress.sent.toFloat() / outputProgress.total.toFloat()).coerceIn(0f, 1f)
                } else 0f
                LiquidWavyProgressBar(
                    progress = fraction,
                    active = !outputProgress.paused,
                    color = if (outputProgress.paused) ExpressiveAccents.Caution else cs.primary,
                    trackColor = cs.surfaceContainerHighest
                )
            }

            ElasticPushActionRow(
                items = listOf(
                    ElasticActionSpec(
                        label = if (outputProgress.paused) "继续" else "暂停",
                        icon = if (outputProgress.paused) AirkeyIcons.PlayArrow else AirkeyIcons.Pause,
                        containerColor = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer,
                        baseWeight = 1f,
                        onClick = onTogglePause
                    ),
                    ElasticActionSpec(
                        label = "急停",
                        icon = AirkeyIcons.Stop,
                        containerColor = cs.error,
                        contentColor = cs.onError,
                        baseWeight = 1f,
                        heavyHaptic = true,
                        onClick = onEmergencyStop
                    )
                ),
                height = 48.dp
            )
        }
    }
}
