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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // 1. 顶部纤薄单行状态栏：左连接状态，右模式/速度速切
        item(key = "top_bar") {
            TopDualLinkBar(
                dualLink = dualLink,
                unicodeMode = unicodeMode,
                speedLevel = speedLevel,
                pcPasteActive = boardState.connected && boardState.pcPasteReady && instantPasteEnabled,
                onOpenConnection = onOpenConnection,
                onOpenQuickModeSheet = onOpenQuickModeSheet,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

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
            // 2. 无框清爽患者页头：左床号/患者名下拉 + 单行纯文本分级/到期，右 + 与 ⋮ 溢出菜单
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                                .padding(end = 6.dp, top = 2.dp, bottom = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = patient.displayTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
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
                                modifier = Modifier.size(19.dp)
                            )
                            if (patientCount > 1) {
                                Text(
                                    text = "$patientCount 位",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(start = 2.dp)
                                )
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

                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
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
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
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
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = headerMenuExpanded,
                            onDismissRequest = { headerMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("套用临床模板") },
                                leadingIcon = { Icon(AirkeyIcons.AutoAwesome, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    headerMenuExpanded = false
                                    onOpenTemplatePicker()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("新建空白分块") },
                                leadingIcon = { Icon(AirkeyIcons.Add, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    headerMenuExpanded = false
                                    onCreateBlankBlockQuick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("病情分级与病程周期") },
                                leadingIcon = { Icon(AirkeyIcons.Tune, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    headerMenuExpanded = false
                                    onOpenCareLevelSheet()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("编辑患者信息") },
                                leadingIcon = { Icon(AirkeyIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    headerMenuExpanded = false
                                    onEditCurrentPatient()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("查看汇总与导出 .md") },
                                leadingIcon = { Icon(AirkeyIcons.Description, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    headerMenuExpanded = false
                                    onOpenPatientDetail()
                                }
                            )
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
                                    color = ExpressiveAccents.Teal.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AirkeyIcons.Add,
                                            contentDescription = "今日日常病程",
                                            tint = ExpressiveAccents.Teal,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "今日日常",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ExpressiveAccents.Teal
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
                    val segShape = segmentedCardShape(
                        index = index,
                        lastIndex = visibleBlocks.lastIndex,
                        outerCorner = 22.dp,
                        innerCorner = 4.dp
                    )
                    Box(
                        modifier = Modifier.padding(
                            bottom = if (index < visibleBlocks.lastIndex) 2.dp else 12.dp
                        )
                    ) {
                        PatientBlockCard(
                            block = block,
                            index = index,
                            shape = segShape,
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
}

@Composable
internal fun AttachedReportImagesStrip(
    images: List<ReceivedClipboardItem>,
    accent: Color,
    hintText: String? = null,
    onRemove: (Long) -> Unit,
    onAddMore: () -> Unit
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
                    .heightIn(min = 40.dp),
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AirkeyIcons.AutoAwesome,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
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
                    modifier = Modifier.heightIn(min = 40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = ExpressiveAccents.Teal.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ExpressiveAccents.Teal.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasFirstCourse) "首次病程" else "生成首程",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ExpressiveAccents.Teal,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = AirkeyIcons.KeyboardArrowRight,
                            contentDescription = null,
                            tint = ExpressiveAccents.Teal,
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
                        text = "入院病史统一语音采集（AI 自动拆块）",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (localCapture.isBlank()) {
                            "一次性语音口述全部病史/查体，一键按模板拆填下方各块"
                        } else {
                            "已暂存 ${localCapture.length} 字 · 点击标题收起"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                            Text("对照纸质笔记与化验单一次性语音口述主诉、现病史、阳性既往/个人/家族史、查体与辅检；也可直接点下方「附报告图/识图」连拍或混选多张化验影像单一起发给手机 AI 一步拆填…")
                        },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (attachedImages.isNotEmpty()) {
                        AttachedReportImagesStrip(
                            images = attachedImages,
                            accent = ExpressiveAccents.Indigo,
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
                            color = ExpressiveAccents.Indigo.copy(alpha = 0.14f)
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
                                    color = ExpressiveAccents.Indigo
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "AI 正在拆解病史并按模板生成入院各块…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ExpressiveAccents.Indigo,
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.errorContainer.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = errorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "去配置",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            onDismissError()
                                            onOpenAiSettings("admission")
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onDismissError() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.Clear,
                                        contentDescription = "关闭错误",
                                        tint = cs.onErrorContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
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
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        BlockTinyAction(AirkeyIcons.ContentPaste, "粘贴", enabled = !parsing, onClick = {
                            flushCaptureNow()
                            onPaste()
                        })
                        BlockTinyAction(
                            AirkeyIcons.Image,
                            if (attachedImages.isEmpty()) "附报告图/识图" else "报告图(${attachedImages.size})",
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

                    AiRuleDirectBadge(
                        ruleLabel = "③ 入院大框 · AI 拆解填入各块（HIS 增量阳性模式）",
                        accent = ExpressiveAccents.Indigo,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAiSettings("admission")
                        }
                    )

                    Text(
                        text = "提示：HIS 增量阳性模式——既往/个人/婚育/家族史及查体仅提炼阳性与异常项，无阳性自动留空免改 HIS；点「识图/收件箱」可拍纸质化验单或拉电脑截图并入采集。",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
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
                    val sentSuffix = if (allFilledSent) " · ✓ 已发" else ""
                    Text(
                        text = "${group.filledCount}/${group.blocks.size} 块 · ${group.totalChars} 字$sentSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (allFilledSent) ExpressiveAccents.safeText(cs.isLightSurface)
                        else if (group.filledCount > 0) cs.onSurfaceVariant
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
                            .background(if (allFilledSent) cs.surfaceContainerHigh else cs.primary)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendWholeCourse()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Send,
                            contentDescription = "发送整次${noun}到电脑",
                            tint = if (allFilledSent) cs.onSurfaceVariant else cs.onPrimary,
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
                    DropdownMenu(
                        expanded = groupMenuExpanded,
                        onDismissRequest = { groupMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("修改日期与标题") },
                            leadingIcon = { Icon(AirkeyIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                groupMenuExpanded = false
                                onEditMeta()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("新增一个分块") },
                            leadingIcon = { Icon(AirkeyIcons.Add, null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                groupMenuExpanded = false
                                onAddSubBlock()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("删除本次${noun}", color = cs.error) },
                            leadingIcon = { Icon(AirkeyIcons.DeleteOutline, null, tint = cs.error, modifier = Modifier.size(18.dp)) },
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
                        "联动入院记录精炼生成首程核心块" to
                            "对齐入院初步诊断，精炼生成「病例特点 / 诊断依据」（支持一键撤销）"
                    isAdmissionAssess ->
                        "依据首程精炼生成入院评估（四维）" to
                            "读取首程精简基线（无首程退入院）提炼四维评估，约220–320字，支持一键撤销"
                    isMidStayAssess ->
                        "依据近期病程精炼生成${group.title}" to
                            "结合首程基线与近期查房进展提炼四维风险/疗效评估，约200–300字"
                    isDischargeAssess ->
                        "依据出院记录精炼生成出院评估（四维）" to
                            "优先读取出院记录与初步诊断（未填诊疗经过时补精简病程），约220–320字"
                    isAdmissionComm ->
                        "依据首程精炼生成入院首次谈话" to
                            "紧扣拟诊、核心方案与主要风险精炼生成（约220–350字），未提项保留「___」"
                    isMidStayComm ->
                        "依据近期进展精炼生成病程沟通" to
                            "结合首程与近期新结果/病情变化直奔核心（约120–220字），未提项保留「___」"
                    isDischargeComm ->
                        "依据出院记录精炼生成出院前沟通" to
                            "优先提取出院记录中的转归、带药复诊与急症警示（约220–350字），支持一键撤销"
                    else -> null
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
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
                            shape = RoundedCornerShape(18.dp),
                            color = ExpressiveAccents.Teal.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, ExpressiveAccents.Teal.copy(alpha = 0.24f))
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
                                    Icon(
                                        imageVector = if (dailyVoiceExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                        contentDescription = if (dailyVoiceExpanded) "收起口述框" else "展开口述框",
                                        tint = ExpressiveAccents.Teal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(visible = dailyVoiceExpanded || aiGeneratingThis) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = dailyVoiceDraft,
                                            onValueChange = onDailyVoiceDraftChange,
                                            enabled = !aiGeneratingThis,
                                            placeholder = {
                                                Text("例：今天胸闷好转能平卧，昨夜尿量1800，BP 126/74 HR 68齐，双肺啰音消，复查BNP 420钾4.1，呋塞米改口服20mg qd…")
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
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            BlockTinyAction(
                                                AirkeyIcons.Image,
                                                if (dailyAttachedImages.isEmpty()) "附报告图/辅检" else "报告图(${dailyAttachedImages.size})",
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
                                        AiRuleDirectBadge(
                                            ruleLabel = "⑦ 查房与日常病程 · 病情分级 3 块拆填",
                                            accent = ExpressiveAccents.Teal,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenAiSettings("course_analysis_plan")
                                            }
                                        )
                                        if (aiErrorText != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(aiErrorText, style = MaterialTheme.typography.labelSmall, color = cs.error, modifier = Modifier.weight(1f))
                                                Text(
                                                    text = "关闭",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = cs.primary,
                                                    modifier = Modifier.clickable { onDismissBatchAiError() }.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        } else if (canUndoThis) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "已拆填入下方 3 块，请核对后逐块发电脑",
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
                        val bannerRuleLabel = when {
                            isFirstCourse -> "④ 首次病程 · 联动入院生成核心块"
                            isAdmissionAssess -> "⑧ 评估与医患沟通 · 入院四维评估"
                            isMidStayAssess -> "⑧ 评估与医患沟通 · 病情/术前四维评估"
                            isDischargeAssess -> "⑧ 评估与医患沟通 · 出院四维评估"
                            isAdmissionComm -> "⑧ 评估与医患沟通 · 入院首次谈话"
                            isMidStayComm -> "⑧ 评估与医患沟通 · 结果回报/变化沟通"
                            isDischargeComm -> "⑧ 评估与医患沟通 · 出院前谈话"
                            else -> "⑧ 评估与医患沟通"
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = ExpressiveAccents.Indigo.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, ExpressiveAccents.Indigo.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = bannerTitle,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ExpressiveAccents.Indigo
                                        )
                                        Text(
                                            text = bannerSub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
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
                                            containerColor = ExpressiveAccents.Indigo,
                                            contentColor = Color.White,
                                            unconfiguredLabel = "配 AI",
                                            onPrimaryClick = {
                                                if (!aiConfigured) onOpenAiSettings(bannerSceneId) else onTriggerFirstCourseAi()
                                            },
                                            onOpenPicker = onTriggerExternalRelay
                                        )
                                    }
                                }
                                AiRuleDirectBadge(
                                    ruleLabel = bannerRuleLabel,
                                    accent = ExpressiveAccents.Indigo,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenAiSettings(bannerSceneId)
                                    }
                                )
                                if (aiErrorText != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(aiErrorText, style = MaterialTheme.typography.labelSmall, color = cs.error, modifier = Modifier.weight(1f))
                                        Text(
                                            text = "去配置",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.primary,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    onDismissBatchAiError()
                                                    onOpenAiSettings(bannerSceneId)
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable { onDismissBatchAiError() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AirkeyIcons.Clear,
                                                contentDescription = "关闭",
                                                tint = cs.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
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

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        group.blocks.forEachIndexed { subIdx, block ->
                            val subShape = segmentedCardShape(
                                index = subIdx,
                                lastIndex = group.blocks.lastIndex,
                                outerCorner = 16.dp,
                                innerCorner = 4.dp
                            )
                            PatientBlockCard(
                                block = block,
                                index = subIdx,
                                shape = subShape,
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
    val containerColor = if (nestedInGroup) cs.surfaceContainerLow else cs.surfaceContainerLowest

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
        border = if (isModified) {
            BorderStroke(1.dp, ExpressiveAccents.Caution.copy(alpha = 0.50f))
        } else null
    ) {
        if (isEmptyBlock) {
            // 空块 / 无阳性免改 HIS：压缩为 46dp 极简单行灰条（点任意处照常进入编辑）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.width(20.dp)
                )
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = cs.onSurface.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (block.sendStatus == BlockSendStatus.EMPTY_POSITIVE_OPTIONAL) {
                        "无阳性·免改 HIS"
                    } else {
                        "待录入"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (block.sendStatus == BlockSendStatus.EMPTY_POSITIVE_OPTIONAL) {
                        ExpressiveAccents.Teal.copy(alpha = 0.85f)
                    } else {
                        cs.onSurfaceVariant.copy(alpha = 0.55f)
                    },
                    maxLines = 1
                )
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
            // 有内容分块：单层干净排版（零外框套白框）+ 单行标题状态 + 状态驱动发送钮
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSentClean) cs.onSurfaceVariant.copy(alpha = 0.6f) else cs.primary,
                        modifier = Modifier.width(20.dp)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                            color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                        when (block.sendStatus) {
                            BlockSendStatus.SENT_UP_TO_DATE -> Text(
                                text = "· ✓ 已发",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = ExpressiveAccents.safeText(cs.isLightSurface),
                                maxLines = 1
                            )
                            BlockSendStatus.MODIFIED_AFTER_SEND -> Text(
                                text = "· 改后未重发",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ExpressiveAccents.cautionText(cs.isLightSurface),
                                maxLines = 1
                            )
                            BlockSendStatus.UNSENT -> Text(
                                text = "· 未发",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                                maxLines = 1
                            )
                            else -> Unit
                        }
                    }

                    Spacer(Modifier.width(6.dp))
                    // 状态驱动发送钮：待发/改后未重发亮主色实心；已发最新退为浅灰低对比轻图标（仍可一键重发）
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    sendingBusy -> cs.surfaceContainerHighest
                                    isSentClean -> cs.surfaceContainerHigh
                                    else -> cs.primary
                                }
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
                                isSentClean -> cs.onSurfaceVariant
                                else -> cs.onPrimary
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

                // 无套娃内框：正文直接与标题左对齐干净呈现
                Text(
                    text = block.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSentClean) cs.onSurfaceVariant else cs.onSurface,
                    maxLines = if (isSentClean) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 20.dp, end = 6.dp)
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
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss
        ) {
            DropdownMenuItem(
                text = { Text("粘贴剪贴板") },
                leadingIcon = { Icon(AirkeyIcons.ContentPaste, null, modifier = Modifier.size(18.dp)) },
                enabled = !sendingBusy,
                onClick = {
                    onDismiss()
                    onPaste()
                }
            )
            DropdownMenuItem(
                text = { Text("修改标题") },
                leadingIcon = { Icon(AirkeyIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                enabled = !sendingBusy,
                onClick = {
                    onDismiss()
                    onRename()
                }
            )
            if (canMoveUp) {
                DropdownMenuItem(
                    text = { Text("上移一块") },
                    leadingIcon = { Icon(AirkeyIcons.ArrowUpward, null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        onDismiss()
                        onMoveUp()
                    }
                )
            }
            if (canMoveDown) {
                DropdownMenuItem(
                    text = { Text("下移一块") },
                    leadingIcon = { Icon(AirkeyIcons.ArrowDownward, null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        onDismiss()
                        onMoveDown()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("删除此块", color = cs.error) },
                leadingIcon = { Icon(AirkeyIcons.DeleteOutline, null, tint = cs.error, modifier = Modifier.size(18.dp)) },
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
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f))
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

            if (outputProgress.countdownSec > 0) {
                LinearWavyProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = cs.primary,
                    trackColor = cs.surfaceContainerHighest
                )
            } else {
                val fraction = if (outputProgress.total > 0) {
                    (outputProgress.sent.toFloat() / outputProgress.total.toFloat()).coerceIn(0f, 1f)
                } else 0f
                LinearWavyProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (outputProgress.paused) ExpressiveAccents.Caution else cs.primary,
                    trackColor = cs.surfaceContainerHighest
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrionActionButton(
                    text = if (outputProgress.paused) "继续" else "暂停",
                    icon = if (outputProgress.paused) AirkeyIcons.PlayArrow else AirkeyIcons.Pause,
                    tonal = true,
                    onClick = onTogglePause,
                    modifier = Modifier.weight(1f)
                )
                OrionActionButton(
                    text = "急停",
                    icon = AirkeyIcons.Stop,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEmergencyStop()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.error,
                        contentColor = cs.onError
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
