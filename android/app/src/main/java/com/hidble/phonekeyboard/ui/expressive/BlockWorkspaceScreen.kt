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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
 * 精简清爽的临床分块工作台（Tab 0「输入」）：
 * 顶部双链路药丸 → 无患者时直接引导新建；有患者时展示患者卡 + 6 栏目筛选胶囊（入院/病程/评估/沟通/出院/其他）+ 分块列表。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun BlockWorkspaceScreen(
    patient: PatientRecord?,
    departmentName: String,
    diseaseName: String,
    patientCount: Int,
    selectedStage: RecordStage?,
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
    onSelectStage: (RecordStage?) -> Unit,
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
    onOpenCareLevelSheet: () -> Unit = {},
    onOpenTemplatePicker: () -> Unit,
    onCreateBlankBlockQuick: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onRenameBlock: (PatientBlock) -> Unit,
    onPasteToBlock: (PatientBlock) -> Unit,
    onSendSingleBlock: (PatientBlock) -> Unit,
    onMoveBlock: (PatientBlock, Int, List<String>) -> Unit,
    onDeleteBlock: (PatientBlock) -> Unit,
    onSendBatchBlocks: (RecordStage?) -> Unit,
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
        val all = patient?.blocks.orEmpty()
        if (selectedStage == null) all
        else all.filter { it.stage == selectedStage }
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
        if (selectedStage != null && selectedStage.isDatedMultiRecord) {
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
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // 1. 顶部双药丸栏：左双链路状态，右模式/速度速切
        item(key = "top_bar") {
            TopDualLinkBar(
                dualLink = dualLink,
                unicodeMode = unicodeMode,
                speedLevel = speedLevel,
                pcPasteActive = boardState.connected && boardState.pcPasteReady && instantPasteEnabled,
                onOpenConnection = onOpenConnection,
                onOpenQuickModeSheet = onOpenQuickModeSheet
            )
        }

        if (showFirstUsePcGuide) {
            item(key = "first_use_pc_guide") {
                FirstUsePcGuideBanner(
                    detectedHostOs = detectedHostOs,
                    onOpenGuide = onOpenPcGuide,
                    onDismiss = onDismissPcGuide
                )
            }
        }

        if (patient == null) {
            // 无患者时的清爽初始态：不自动塞默认患者，直接引导医生自己新建
            item(key = "no_patient_hero") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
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

            item(key = "no_patient_status") {
                val statusColor = when (statusBanner.tone) {
                    StatusTone.SUCCESS -> ExpressiveAccents.Safe
                    StatusTone.WARN -> ExpressiveAccents.Caution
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
        } else {
            // 2. 当前患者卡（支持切换、直接编辑当前患者信息、打开模板库/加块）
            item(key = "patient_bar") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenPatientSwitcher()
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val badgeChar = patient.bedNumber.filter { it.isDigit() }.take(2)
                                .ifEmpty { patient.code.trim().lastOrNull()?.toString() ?: "患" }
                            val (bg, fg) = expressiveTonalPair(cs.primary)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(bg, ExpressiveShapes.Cookie6Sided),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = badgeChar,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = fg
                                )
                            }
                            Spacer(Modifier.width(10.dp))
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
                                    Icon(
                                        imageVector = AirkeyIcons.KeyboardArrowDown,
                                        contentDescription = "切换患者",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                val dueStatus = remember(patient) { ClinicalContextAssembler.computeCourseDueStatus(patient) }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    Surface(shape = CircleShape, color = cs.secondaryContainer) {
                                        Text(
                                            text = "$departmentName · $diseaseName",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                    val careAccent = when {
                                        patient.archived -> cs.onSurfaceVariant
                                        patient.careLevel == PatientCareLevel.CRITICAL -> cs.error
                                        patient.careLevel == PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange
                                        else -> ExpressiveAccents.Teal
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = careAccent.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenCareLevelSheet()
                                            }
                                    ) {
                                        Text(
                                            text = if (patient.archived) "已归档" else patient.careLevelBadgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = careAccent,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (dueStatus.isDue && !patient.archived) {
                                        val dueColor = if (dueStatus.isUrgent) cs.error else ExpressiveAccents.cautionText(cs.isLightSurface)
                                        Surface(
                                            shape = CircleShape,
                                            color = dueColor.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onQuickAddTodayDailyCourse()
                                                }
                                        ) {
                                            Text(
                                                text = dueStatus.badgeText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = dueColor,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "${patient.blocks.size}块 · 共${patientCount}位",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.width(4.dp))
                        // 直接编辑当前患者的基本信息、科室与疾病谱
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHigh)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onEditCurrentPatient()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.Edit,
                                contentDescription = "编辑当前患者信息",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenTemplatePicker()
                            },
                            shape = CircleShape,
                            color = cs.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.AutoAwesome,
                                    contentDescription = "套用模板或添加信息块",
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "模板/加块",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 3. 6 栏目阶段筛选条（吸顶固定，滑至任意分块随时一键切栏目）
            stickyHeader(key = "stage_filter_row") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cs.background
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        StageFilterPill(
                            label = "全部 (${patient.blocks.size})",
                            selected = selectedStage == null,
                            onClick = { onSelectStage(null) }
                        )
                        RecordStage.entries.forEach { st ->
                            val count = if (st.isDatedMultiRecord) {
                                datedGroupsByStage[st]?.size ?: 0
                            } else {
                                patient.blocks.count { it.stage == st }
                            }
                            StageFilterPill(
                                label = if (count > 0) "${st.label} ($count)" else st.label,
                                selected = selectedStage == st,
                                onClick = { onSelectStage(st) }
                            )
                        }
                    }
                }
            }

            // 4. 发送中全局波浪进度卡片
            if (outputProgress.active) {
                item(key = "active_progress") {
                    ActiveSendingProgressCard(
                        outputProgress = outputProgress,
                        onTogglePause = onTogglePause,
                        onEmergencyStop = onEmergencyStop
                    )
                }
            }

            // 4.5 入院栏目顶部：可折叠「入院病史统一语音采集框」（床边一口气语音采集 + 化验单识图 → AI 拆解）
            if (selectedStage == RecordStage.ADMISSION) {
                val hasFilledAdm = visibleBlocks.any { it.content.isNotBlank() }
                item(key = "admission_unified_capture") {
                    AdmissionUnifiedCaptureCard(
                        patientId = patient.id,
                        captureText = patient.admissionRawCapture,
                        attachedImages = admissionAttachedImages,
                        hasFilledAdmissionBlocks = hasFilledAdm,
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
                if (hasFilledAdm) {
                    item(key = "admission_next_first_course") {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickProceedToFirstCourse()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = ExpressiveAccents.Teal.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ExpressiveAccents.Teal.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.AutoAwesome,
                                    contentDescription = null,
                                    tint = ExpressiveAccents.Teal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (hasFirstCourse) "下一步：前往「首次病程记录」核对与生成" else "下一步：一键新建「首次病程」并 AI 生成",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ExpressiveAccents.Teal
                                    )
                                    Text(
                                        text = if (hasFirstCourse) "自动展开首次病程，核对病例特点、诊断依据与鉴别诊断" else "自动对齐入院初步诊断，一步完成首程核心块生成",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = AirkeyIcons.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = ExpressiveAccents.Teal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. 分块列表（病程 / 评估 / 沟通 / 其他 4 个多条记录栏目统一采用按日期排序的折叠时间轴，支持多次新建）
            if (selectedStage != null && selectedStage.isDatedMultiRecord) {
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
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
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
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "共 ${activeDatedGroups.size} 次${noun} · 点选展开分块",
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
                                color = cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = if (courseSortAscending) "正序 ↑" else "倒序 ↓",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                            if (selectedStage == RecordStage.COURSE) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickAddTodayDailyCourse()
                                    },
                                    shape = CircleShape,
                                    color = ExpressiveAccents.Teal.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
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
                        CourseNoteGroupCard(
                            group = group,
                            patientCareLevel = patient.careLevel,
                            careLevelBadge = patient.careLevelBadgeText,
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
            } else if (visibleBlocks.isEmpty()) {
                item(key = "empty_blocks") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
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
                            val stageTitle = selectedStage?.label ?: "当前患者"
                            Text(
                                text = "「$stageTitle」暂无病历分块",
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
                    val accent = blockPaletteAccents[index % blockPaletteAccents.size]
                    PatientBlockCard(
                        block = block,
                        index = index,
                        showStageTag = selectedStage == null,
                        canMoveUp = index > 0,
                        canMoveDown = index < visibleBlocks.lastIndex,
                        accent = accent,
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

            // 6. 底部整段发送按钮 + 状态提示
            item(key = "send_all_area") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedContent(
                        targetState = outputProgress.active,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "send_all_switch"
                    ) { busy ->
                        if (!busy) {
                            val sendableCount = visibleBlocks.count { it.content.isNotBlank() }
                            val sendableGroupCount = activeDatedGroups.count { it.filledCount > 0 }
                            val label = when {
                                selectedStage != null && selectedStage.isDatedMultiRecord && sendableGroupCount > 0 ->
                                    "按日期发送全部 $sendableGroupCount 次${selectedStage.recordNoun}到电脑"
                                selectedStage != null && sendableCount > 0 ->
                                    "发送「${selectedStage.label}」全部 $sendableCount 块到电脑"
                                selectedStage != null ->
                                    "发送「${selectedStage.label}」到电脑"
                                sendableCount <= 1 ->
                                    "发送到电脑"
                                else ->
                                    "发送全部 $sendableCount 块到电脑（带标题）"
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

                    val statusColor = when (statusBanner.tone) {
                        StatusTone.SUCCESS -> ExpressiveAccents.Safe
                        StatusTone.WARN -> ExpressiveAccents.Caution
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

@Composable
private fun StageFilterPill(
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, ExpressiveAccents.Indigo.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrionTonalIcon(
                    icon = AirkeyIcons.AutoAwesome,
                    accent = ExpressiveAccents.Indigo,
                    shape = ExpressiveShapes.SoftBurst,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(10.dp))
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
                            "一次性语音录入全部病史/查体，一键按模板拆填下方各块"
                        } else {
                            "已暂存 ${localCapture.length} 字 · 点开可继续语音补充或重新拆解"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!expanded && !parsing && canUndo) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "整批撤销",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer.copy(alpha = 0.7f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUndo()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = if (expanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded || parsing) {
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
    patientCareLevel: PatientCareLevel = PatientCareLevel.NORMAL,
    careLevelBadge: String = "普通·3天",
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

    val dateParts = group.dateText.trim().split(' ')
    val mdPart = dateParts.getOrNull(0)?.let { d ->
        if (d.length >= 10 && d[4] == '-') d.substring(5, 10) else d.take(6)
    }.orEmpty().ifBlank { "病程" }
    val hmPart = dateParts.getOrNull(1)?.take(5).orEmpty()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = if (expanded) cs.surfaceContainer else cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = 0.28f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 折叠标题头：左日期时间胶囊 · 中间病程名称与统计 · 右编辑/发整次/删除/展开箭头
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    }
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = badgeBg
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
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
                        text = "${group.filledCount}/${group.blocks.size} 块已填 · ${group.totalChars} 字",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (group.filledCount > 0) cs.primary else cs.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(4.dp))
                val noun = group.stage.recordNoun
                BlockIconTiny(
                    icon = AirkeyIcons.Edit,
                    desc = "修改${noun}日期与标题",
                    onClick = onEditMeta
                )
                Spacer(Modifier.width(4.dp))
                val canSendGroup = !sendingBusy && group.filledCount > 0
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (canSendGroup) cs.primaryContainer else cs.surfaceContainerHigh)
                        .clickable(enabled = canSendGroup) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSendWholeCourse()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AirkeyIcons.Send,
                        contentDescription = "发送整次${noun}到电脑",
                        tint = if (canSendGroup) cs.onPrimaryContainer else cs.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                BlockIconTiny(
                    icon = AirkeyIcons.DeleteOutline,
                    desc = "删除本次${noun}",
                    tint = cs.error.copy(alpha = 0.8f),
                    onClick = onDeleteWholeCourse
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = if (expanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                    contentDescription = if (expanded) "收起分块" else "展开分块",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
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
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "日常病程一句话口述 · AI 拆填 3 块",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ExpressiveAccents.Teal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!dailyVoiceExpanded) {
                                            Text(
                                                text = if (dailyVoiceDraft.isNotBlank()) {
                                                    "已暂存 ${dailyVoiceDraft.length} 字 · 点开继续补充或重新拆填"
                                                } else {
                                                    "已填 ${group.filledCount}/${group.blocks.size} 块 · 点开可语音补充拆填"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = when (patientCareLevel) {
                                            PatientCareLevel.CRITICAL -> cs.error.copy(alpha = 0.14f)
                                            PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange.copy(alpha = 0.16f)
                                            PatientCareLevel.NORMAL -> ExpressiveAccents.Teal.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = careLevelBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = when (patientCareLevel) {
                                                PatientCareLevel.CRITICAL -> cs.error
                                                PatientCareLevel.SERIOUS -> ExpressiveAccents.Orange
                                                PatientCareLevel.NORMAL -> ExpressiveAccents.Teal
                                            },
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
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

                    group.blocks.forEachIndexed { subIdx, block ->
                        val subAccent = blockPaletteAccents[subIdx % blockPaletteAccents.size]
                        PatientBlockCard(
                            block = block,
                            index = subIdx,
                            showStageTag = false,
                            canMoveUp = subIdx > 0,
                            canMoveDown = subIdx < group.blocks.lastIndex,
                            accent = subAccent,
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
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddSubBlock()
                        },
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.Add,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "为「${group.title}」新增一个分块",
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
    showStageTag: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    accent: Color,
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
    val (badgeBg, badgeFg) = expressiveTonalPair(accent)
    var moreMenuExpanded by remember(block.id) { mutableStateOf(false) }
    val isSentClean = block.sendStatus == BlockSendStatus.SENT_UP_TO_DATE

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onExpand()
            },
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (block.sendStatus == BlockSendStatus.MODIFIED_AFTER_SEND) {
                ExpressiveAccents.Caution.copy(alpha = 0.45f)
            } else {
                cs.outlineVariant.copy(alpha = 0.28f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 紧凑标题头：序号 + 标题与发送状态 + 单块直发 + ⋮ 更多菜单（低频改名/粘贴/调序/删除全收纳）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(badgeBg, ExpressiveShapes.Cookie6Sided),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = if (block.content.isBlank()) "待录入" else "${block.content.length} 字",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        when (block.sendStatus) {
                            BlockSendStatus.SENT_UP_TO_DATE -> {
                                val fg = ExpressiveAccents.safeText(cs.isLightSurface)
                                Surface(shape = CircleShape, color = ExpressiveAccents.Safe.copy(alpha = 0.16f)) {
                                    Text(
                                        text = "已发 ✓",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            BlockSendStatus.MODIFIED_AFTER_SEND -> {
                                val fg = ExpressiveAccents.cautionText(cs.isLightSurface)
                                Surface(shape = CircleShape, color = ExpressiveAccents.Caution.copy(alpha = 0.18f)) {
                                    Text(
                                        text = "改后未重发",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            BlockSendStatus.EMPTY_POSITIVE_OPTIONAL -> {
                                Surface(shape = CircleShape, color = ExpressiveAccents.Teal.copy(alpha = 0.12f)) {
                                    Text(
                                        text = "无阳性 · 免改 HIS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ExpressiveAccents.Teal,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            BlockSendStatus.UNSENT -> {
                                Surface(shape = CircleShape, color = cs.surfaceContainerHigh) {
                                    Text(
                                        text = "未发",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            BlockSendStatus.EMPTY -> Unit
                        }
                        if (showStageTag) {
                            val stageBadgeText = if (block.stage.isDatedMultiRecord && block.courseDate.isNotBlank()) {
                                val md = block.courseDate.trim().let { d ->
                                    if (d.length >= 10 && d[4] == '-') d.substring(5, 10) else d.take(5)
                                }
                                "$md · ${block.courseTitle.ifBlank { block.stage.shortLabel }}"
                            } else {
                                block.stage.shortLabel
                            }
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = stageBadgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))
                // 高频：单块直接发送按钮
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSendSingle()
                    },
                    enabled = !sendingBusy && block.content.isNotBlank(),
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                        disabledContainerColor = cs.surfaceContainerHighest,
                        disabledContentColor = cs.onSurfaceVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = AirkeyIcons.Send,
                        contentDescription = "发送此块到电脑",
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(Modifier.width(4.dp))
                // 低频管理收纳菜单（粘贴 / 改名 / 上移 / 下移 / 删除）
                Box {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                moreMenuExpanded = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.MoreVert,
                            contentDescription = "更多块操作",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("粘贴剪贴板") },
                            leadingIcon = { Icon(AirkeyIcons.ContentPaste, null, modifier = Modifier.size(18.dp)) },
                            enabled = !sendingBusy,
                            onClick = {
                                moreMenuExpanded = false
                                onPaste()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("修改标题") },
                            leadingIcon = { Icon(AirkeyIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                            enabled = !sendingBusy,
                            onClick = {
                                moreMenuExpanded = false
                                onRename()
                            }
                        )
                        if (canMoveUp) {
                            DropdownMenuItem(
                                text = { Text("上移一块") },
                                leadingIcon = { Icon(AirkeyIcons.ArrowUpward, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onMoveUp()
                                }
                            )
                        }
                        if (canMoveDown) {
                            DropdownMenuItem(
                                text = { Text("下移一块") },
                                leadingIcon = { Icon(AirkeyIcons.ArrowDownward, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onMoveDown()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("删除此块", color = cs.error) },
                            leadingIcon = { Icon(AirkeyIcons.DeleteOutline, null, tint = cs.error, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                moreMenuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            // 紧凑正文预览区（已完成块缩 2 行弱化，待发/修改块 3 行聚焦，空块单行轻提示）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceContainerLowest)
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                when {
                    block.content.isNotBlank() -> {
                        Text(
                            text = block.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSentClean) cs.onSurface.copy(alpha = 0.76f) else cs.onSurface,
                            maxLines = if (isSentClean) 2 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    block.templateHint.isNotBlank() -> {
                        Text(
                            text = "点击对照模板录入 · ${block.templateHint.replace('\n', ' ')}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant.copy(alpha = 0.76f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    else -> {
                        Text(
                            text = "点击录入「${block.title}」…",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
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

@Composable
private fun BlockIconTiny(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: Dp = 32.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(16.dp))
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
