package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.CourseNoteGroup
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.LiteConnectionMemory
import com.hidble.phonekeyboard.PatientBlock
import com.hidble.phonekeyboard.PatientNotesStore
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.TypingEngine
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    macHexEnabled: Boolean,
    outputProgress: OutputProgressState,
    statusBanner: StatusBannerState,
    aiConfigured: Boolean,
    aiBatchBusyTag: String?,
    aiBatchError: String?,
    canUndoBatchTag: String?,
    latestClip: ReceivedClipboardItem?,
    totalClipCount: Int,
    clipError: String?,
    bottomPadding: PaddingValues,
    onSelectStage: (RecordStage?) -> Unit,
    onUpdateAdmissionCapture: (String) -> Unit,
    onPasteAdmissionCapture: () -> Unit,
    onTriggerAdmissionAiParse: () -> Unit,
    onTriggerFirstCourseAiGenerate: (CourseNoteGroup) -> Unit,
    onCancelBatchAi: () -> Unit,
    onUndoBatchAi: () -> Unit,
    onDismissBatchAiError: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onToggleCourseExpand: (String) -> Unit,
    onToggleCourseSortOrder: () -> Unit,
    onAddCourseNote: () -> Unit,
    onEditCourseMeta: (CourseNoteGroup) -> Unit,
    onAddBlockToCourse: (CourseNoteGroup) -> Unit,
    onSendCourseGroup: (CourseNoteGroup) -> Unit,
    onDeleteCourseGroup: (CourseNoteGroup) -> Unit,
    onOpenConnection: () -> Unit,
    onOpenQuickModeSheet: () -> Unit,
    onCreateFirstPatient: () -> Unit,
    onOpenPatientSwitcher: () -> Unit,
    onEditCurrentPatient: () -> Unit,
    onOpenTemplatePicker: () -> Unit,
    onCreateBlankBlockQuick: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onRenameBlock: (PatientBlock) -> Unit,
    onPasteToBlock: (PatientBlock) -> Unit,
    onSendSingleBlock: (PatientBlock) -> Unit,
    onMoveBlock: (PatientBlock, Int) -> Unit,
    onDeleteBlock: (PatientBlock) -> Unit,
    onSendBatchBlocks: (RecordStage?) -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onOpenInbox: () -> Unit,
    onCopyLatestClip: () -> Unit,
    onImportLatestClipAsBlock: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    val visibleBlocks = remember(patient?.blocks, selectedStage) {
        val all = patient?.blocks.orEmpty()
        if (selectedStage == null) all
        else all.filter { it.stage == selectedStage }
    }
    val courseGroups = remember(patient?.blocks, courseSortAscending) {
        patient?.let { PatientNotesStore.extractCourseGroups(it, ascending = courseSortAscending) }.orEmpty()
    }

    val dualLink = resolveDualLinkDisplay(
        boardState = boardState,
        phoneHidState = phoneHidState,
        remembered = remembered,
        silentReconnecting = silentReconnecting,
        cs = cs
    )

    val modeShort = when (unicodeMode) {
        TypingEngine.MODE_GBK -> "GBK"
        TypingEngine.MODE_HEX -> if (macHexEnabled) "Mac十六" else "Win十六"
        TypingEngine.MODE_DECIMAL -> "十进制"
        else -> "Alt+X"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DualLinkStatusPill(
                    display = dualLink,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenConnection()
                    },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenQuickModeSheet()
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "快速切换模式与速度",
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$modeShort·${speedLevel}档",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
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
                            icon = Icons.Rounded.PersonAdd,
                            accent = cs.primary,
                            shape = MaterialShapes.Cookie9Sided.toShape(),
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
                            icon = Icons.Rounded.PersonAdd,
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
                                    .background(bg, MaterialShapes.Cookie6Sided.toShape()),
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
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "切换患者",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(top = 2.dp)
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
                                    Text(
                                        text = "${patient.blocks.size}块 · 共${patientCount}位",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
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
                                imageVector = Icons.Rounded.Edit,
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
                                    imageVector = Icons.Rounded.AutoAwesome,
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

            // 3. 6 栏目阶段筛选条（全部 / 入院 / 病程 / 评估 / 沟通 / 出院 / 其他）
            item(key = "stage_filter_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    StageFilterPill(
                        label = "全部 (${patient.blocks.size})",
                        selected = selectedStage == null,
                        onClick = { onSelectStage(null) }
                    )
                    RecordStage.entries.forEach { st ->
                        val count = if (st == RecordStage.COURSE) {
                            courseGroups.size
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

            // 4.5 入院栏目顶部：可折叠「入院病史统一语音采集框」（床边一口气语音采集 → AI 自动拆解并按模板填入下方各独立分块）
            if (selectedStage == RecordStage.ADMISSION) {
                item(key = "admission_unified_capture") {
                    AdmissionUnifiedCaptureCard(
                        patientId = patient.id,
                        captureText = patient.admissionRawCapture,
                        hasFilledAdmissionBlocks = visibleBlocks.any { it.content.isNotBlank() },
                        aiConfigured = aiConfigured,
                        parsing = aiBatchBusyTag == "admission",
                        otherAiBusy = aiBatchBusyTag != null && aiBatchBusyTag != "admission",
                        errorText = if (aiBatchBusyTag == null) aiBatchError else null,
                        canUndo = canUndoBatchTag == "admission",
                        onCaptureChange = onUpdateAdmissionCapture,
                        onPaste = onPasteAdmissionCapture,
                        onClear = { onUpdateAdmissionCapture("") },
                        onTriggerParse = onTriggerAdmissionAiParse,
                        onCancel = onCancelBatchAi,
                        onUndo = onUndoBatchAi,
                        onDismissError = onDismissBatchAiError,
                        onOpenAiSettings = onOpenAiSettings
                    )
                }
            }

            // 5. 分块列表（其中「病程」栏目采用按日期排序的折叠时间轴，点开才展开小病程分块）
            if (selectedStage == RecordStage.COURSE) {
                if (courseGroups.isEmpty()) {
                    item(key = "empty_course_groups") {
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
                                    icon = Icons.Rounded.EditNote,
                                    accent = cs.primary,
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    size = 50.dp,
                                    iconSize = 24.dp
                                )
                                Text(
                                    text = "暂无按日期归档的病程记录",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "按住院顺位快速添加：首程 → 首次主治查房 → 首次主任查房 → 日常病程，自动按日期排序，点开编辑小病程",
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
                                        text = "添加按日期病程",
                                        icon = Icons.Rounded.Add,
                                        onClick = onAddCourseNote,
                                        modifier = Modifier.weight(1.15f)
                                    )
                                    OrionActionButton(
                                        text = "套用模板",
                                        icon = Icons.Rounded.AutoAwesome,
                                        tonal = true,
                                        onClick = onOpenTemplatePicker,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "course_toolbar") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "共 ${courseGroups.size} 次病程 · 点选展开小病程",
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
                                    text = if (courseSortAscending) "日期正序 ↑" else "日期倒序 ↓",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddCourseNote()
                                },
                                shape = CircleShape,
                                color = cs.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "添加病程",
                                        tint = cs.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "添加病程",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(courseGroups, key = { _, g -> g.groupId }) { groupIdx, group ->
                        val accent = blockPaletteAccents[groupIdx % blockPaletteAccents.size]
                        CourseNoteGroupCard(
                            group = group,
                            patientBlocks = patient.blocks,
                            expanded = expandedCourseGroupId == group.groupId,
                            accent = accent,
                            sendingBusy = outputProgress.active,
                            aiConfigured = aiConfigured,
                            aiGeneratingThis = aiBatchBusyTag == group.groupId,
                            otherAiBusy = aiBatchBusyTag != null && aiBatchBusyTag != group.groupId,
                            aiErrorText = if (expandedCourseGroupId == group.groupId && aiBatchBusyTag == null) aiBatchError else null,
                            canUndoThis = canUndoBatchTag == group.groupId,
                            onTriggerFirstCourseAi = { onTriggerFirstCourseAiGenerate(group) },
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
                                icon = Icons.Rounded.AutoAwesome,
                                accent = cs.primary,
                                shape = MaterialShapes.Cookie9Sided.toShape(),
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
                                    icon = Icons.Rounded.AutoAwesome,
                                    onClick = onOpenTemplatePicker,
                                    modifier = Modifier.weight(1f)
                                )
                                OrionActionButton(
                                    text = "新建空白块",
                                    icon = Icons.Rounded.Add,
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
                    val fullIdx = patient.blocks.indexOfFirst { it.id == block.id }
                    PatientBlockCard(
                        block = block,
                        index = index,
                        showStageTag = selectedStage == null,
                        canMoveUp = fullIdx > 0,
                        canMoveDown = fullIdx in 0 until patient.blocks.lastIndex,
                        accent = accent,
                        sendingBusy = outputProgress.active,
                        onExpand = { onExpandBlock(block) },
                        onRename = { onRenameBlock(block) },
                        onPaste = { onPasteToBlock(block) },
                        onSendSingle = { onSendSingleBlock(block) },
                        onMoveUp = { onMoveBlock(block, -1) },
                        onMoveDown = { onMoveBlock(block, 1) },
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
                            val sendableCourseCount = courseGroups.count { it.filledCount > 0 }
                            val label = when {
                                selectedStage == RecordStage.COURSE && sendableCourseCount > 0 ->
                                    "按日期发送全部 $sendableCourseCount 次病程到电脑"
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
                                icon = Icons.AutoMirrored.Rounded.Send,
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

        // 7. 电脑剪贴板速览卡（点「存为新块」直接导入到当前患者）
        item(key = "latest_clip") {
            BlockWorkspaceClipMiniCard(
                boardState = boardState,
                receiveEnabled = receiveEnabled,
                autoCopyEnabled = autoCopyEnabled,
                latest = latestClip,
                totalCount = totalClipCount,
                errorText = clipError,
                onCardClick = onOpenInbox,
                onCopy = onCopyLatestClip,
                onImportAsBlock = onImportLatestClipAsBlock
            )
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
            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdmissionUnifiedCaptureCard(
    patientId: String,
    captureText: String,
    hasFilledAdmissionBlocks: Boolean,
    aiConfigured: Boolean,
    parsing: Boolean,
    otherAiBusy: Boolean,
    errorText: String?,
    canUndo: Boolean,
    onCaptureChange: (String) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    onTriggerParse: () -> Unit,
    onCancel: () -> Unit,
    onUndo: () -> Unit,
    onDismissError: () -> Unit,
    onOpenAiSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var expanded by remember(patientId) { mutableStateOf(!hasFilledAdmissionBlocks) }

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
                    icon = Icons.Rounded.AutoAwesome,
                    accent = ExpressiveAccents.Indigo,
                    shape = MaterialShapes.SoftBurst.toShape(),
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
                        text = if (captureText.isBlank()) {
                            "一次性语音录入全部病史/查体，一键按模板拆填下方各块"
                        } else {
                            "已暂存 ${captureText.length} 字 · 点开可继续语音补充或重新拆解"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded || parsing || canUndo) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    OutlinedTextField(
                        value = captureText,
                        onValueChange = onCaptureChange,
                        enabled = !parsing,
                        placeholder = {
                            Text("床边一次性语音录入主诉、现病史、既往/个人/婚育/家族史、体格检查与辅助检查；AI 拆块时会自动把阳性特异性发现放在最前面，后面按标准模板去冲突补全…")
                        },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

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
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "关闭错误",
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable { onDismissError() }
                                )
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
                                Icon(Icons.Rounded.AutoAwesome, null, tint = ExpressiveAccents.Safe, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "已填入下方入院各块，请点开核对后发送",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ExpressiveAccents.Safe,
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
                        BlockTinyAction(Icons.Rounded.ContentPaste, "粘贴", enabled = !parsing, onClick = onPaste)
                        if (captureText.isNotEmpty() && !parsing) {
                            BlockTinyAction(Icons.Rounded.Clear, "清空", enabled = true, onClick = onClear)
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!aiConfigured) onOpenAiSettings() else onTriggerParse()
                            },
                            enabled = !parsing && !otherAiBusy && (captureText.isNotBlank() || !aiConfigured),
                            shape = CircleShape,
                            color = if (!parsing && (captureText.isNotBlank() || !aiConfigured)) cs.primary else cs.surfaceContainerHighest
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (!parsing && (captureText.isNotBlank() || !aiConfigured)) cs.onPrimary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = when {
                                        parsing -> "拆解中…"
                                        !aiConfigured -> "先配置 AI"
                                        else -> "AI 拆解填入各块"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (!parsing && (captureText.isNotBlank() || !aiConfigured)) cs.onPrimary else cs.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = "提示：既往/个人/婚育/家族史及体格检查会自动「阳性特异性前置 + 常规模板去冲突补全」，填完可点进任意块微调。",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CourseNoteGroupCard(
    group: CourseNoteGroup,
    patientBlocks: List<PatientBlock>,
    expanded: Boolean,
    accent: Color,
    sendingBusy: Boolean,
    aiConfigured: Boolean,
    aiGeneratingThis: Boolean,
    otherAiBusy: Boolean,
    aiErrorText: String?,
    canUndoThis: Boolean,
    onTriggerFirstCourseAi: () -> Unit,
    onCancelBatchAi: () -> Unit,
    onUndoBatchAi: () -> Unit,
    onDismissBatchAiError: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onToggleExpand: () -> Unit,
    onEditMeta: () -> Unit,
    onAddSubBlock: () -> Unit,
    onSendWholeCourse: () -> Unit,
    onDeleteWholeCourse: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onRenameBlock: (PatientBlock) -> Unit,
    onPasteToBlock: (PatientBlock) -> Unit,
    onSendSingleBlock: (PatientBlock) -> Unit,
    onMoveBlock: (PatientBlock, Int) -> Unit,
    onDeleteBlock: (PatientBlock) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = expressiveTonalPair(accent)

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
                BlockIconTiny(
                    icon = Icons.Rounded.Edit,
                    desc = "修改病程日期与标题",
                    onClick = onEditMeta
                )
                Spacer(Modifier.width(4.dp))
                val canSendGroup = !sendingBusy && group.filledCount > 0
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (canSendGroup) cs.primaryContainer else cs.surfaceContainerHigh)
                        .clickable(enabled = canSendGroup) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSendWholeCourse()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "发送整次病程到电脑",
                        tint = if (canSendGroup) cs.onPrimaryContainer else cs.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                BlockIconTiny(
                    icon = Icons.Rounded.DeleteOutline,
                    desc = "删除本次病程",
                    tint = cs.error.copy(alpha = 0.8f),
                    onClick = onDeleteWholeCourse
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起小病程" else "展开小病程",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            // 点开后呈现该次病程下的各个小病程分块（首次病程顶部额外提供「依据入院记录 AI 生成」入口）
            AnimatedVisibility(visible = expanded) {
                val isFirstCourse = group.title.contains("首次病程") ||
                    group.blocks.any { it.sectionKey == SectionKeys.CASE_SUMMARY || it.sectionKey == SectionKeys.DX_BASIS }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (isFirstCourse) {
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
                                            text = "联动入院记录生成首程核心块",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ExpressiveAccents.Indigo
                                        )
                                        Text(
                                            text = "自动填入「病例特点 / 初步诊断 / 诊断依据」，诊疗计划留空",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            when {
                                                aiGeneratingThis -> onCancelBatchAi()
                                                !aiConfigured -> onOpenAiSettings()
                                                else -> onTriggerFirstCourseAi()
                                            }
                                        },
                                        enabled = !otherAiBusy,
                                        shape = CircleShape,
                                        color = if (aiGeneratingThis) cs.errorContainer else ExpressiveAccents.Indigo
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (aiGeneratingThis) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(13.dp),
                                                    strokeWidth = 1.8.dp,
                                                    color = cs.onErrorContainer
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text("取消", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onErrorContainer)
                                            } else {
                                                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (aiConfigured) "AI 生成" else "配 AI",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                                if (aiErrorText != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(aiErrorText, style = MaterialTheme.typography.labelSmall, color = cs.error, modifier = Modifier.weight(1f))
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "关闭",
                                            tint = cs.error,
                                            modifier = Modifier.size(16.dp).clickable { onDismissBatchAiError() }
                                        )
                                    }
                                } else if (canUndoThis) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("已依据入院记录填入，请核对后发送", style = MaterialTheme.typography.labelSmall, color = ExpressiveAccents.Safe, modifier = Modifier.weight(1f))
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
                        val fullIdx = patientBlocks.indexOfFirst { it.id == block.id }
                        PatientBlockCard(
                            block = block,
                            index = subIdx,
                            showStageTag = false,
                            canMoveUp = fullIdx > 0,
                            canMoveDown = fullIdx in 0 until patientBlocks.lastIndex,
                            accent = subAccent,
                            sendingBusy = sendingBusy,
                            onExpand = { onExpandBlock(block) },
                            onRename = { onRenameBlock(block) },
                            onPaste = { onPasteToBlock(block) },
                            onSendSingle = { onSendSingleBlock(block) },
                            onMoveUp = { onMoveBlock(block, -1) },
                            onMoveDown = { onMoveBlock(block, 1) },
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
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "为「${group.title}」新增一个小病程块",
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 块标题头：序号 + 标题 + 字数/阶段 + 放大 + 单块直发电脑
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(badgeBg, MaterialShapes.Cookie6Sided.toShape()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onRename() }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (block.content.isBlank()) "待录入" else "${block.content.length} 字",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        if (showStageTag) {
                            val stageBadgeText = if (block.stage == RecordStage.COURSE && block.courseDate.isNotBlank()) {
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

                // 放大录入按钮
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExpand()
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "放大录入",
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(6.dp))
                // 单块直接发送按钮（无弹窗打断）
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
                        disabledContentColor = cs.onSurfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "发送此块到电脑",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // 内容预览区（空正文但带模板提示时，轻柔展示提示预览；点击即进入上下分框录入界面）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(cs.surfaceContainerLowest)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExpand()
                    }
                    .padding(horizontal = 13.dp, vertical = 11.dp)
            ) {
                when {
                    block.content.isNotBlank() -> {
                        Text(
                            text = block.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    block.templateHint.isNotBlank() -> {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "点击打开对照模板语音录入「${block.title}」…",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = cs.primary
                            )
                            Text(
                                text = "提示：${block.templateHint.replace('\n', ' ')}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "点击放大录入「${block.title}」内容…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }

            // 轻量底部操作条：粘贴 / 改名 / 调序 / 删除
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BlockTinyAction(Icons.Rounded.ContentPaste, "粘贴", enabled = !sendingBusy, onClick = onPaste)
                BlockTinyAction(Icons.Rounded.Edit, "改名", enabled = !sendingBusy, onClick = onRename)
                Spacer(Modifier.weight(1f))
                if (canMoveUp) {
                    BlockIconTiny(Icons.Rounded.ArrowUpward, "上移", onClick = onMoveUp)
                }
                if (canMoveDown) {
                    BlockIconTiny(Icons.Rounded.ArrowDownward, "下移", onClick = onMoveDown)
                }
                BlockIconTiny(Icons.Rounded.DeleteOutline, "删除块", tint = cs.error.copy(alpha = 0.8f), onClick = onDelete)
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
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(15.dp))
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
                        "请将电脑光标点入空白记事本… ${outputProgress.countdownSec}s"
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
                    icon = if (outputProgress.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    tonal = true,
                    onClick = onTogglePause,
                    modifier = Modifier.weight(1f)
                )
                OrionActionButton(
                    text = "急停",
                    icon = Icons.Rounded.Stop,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BlockWorkspaceClipMiniCard(
    boardState: BoardLinkSnapshot,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    latest: ReceivedClipboardItem?,
    totalCount: Int,
    errorText: String?,
    onCardClick: () -> Unit,
    onCopy: () -> Unit,
    onImportAsBlock: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val (badgeText, badgeColor) = when {
        boardState.clipboardSubscribed -> (if (autoCopyEnabled) "自动复制" else "双向就绪") to ExpressiveAccents.Safe
        boardState.connected && !receiveEnabled -> "已关接收" to ExpressiveAccents.Caution
        boardState.connected -> "单向固件" to cs.onSurfaceVariant
        else -> (if (receiveEnabled) "待连接" else "已关闭") to cs.onSurfaceVariant
    }

    Surface(
        onClick = onCardClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrionTonalIcon(
                    icon = Icons.Rounded.ContentCopy,
                    accent = if (boardState.clipboardSubscribed) ExpressiveAccents.Teal else cs.primary,
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    val timeLabel = latest?.timestampMs?.takeIf { it > 0L }?.let {
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
                    }
                    Text(
                        text = if (timeLabel != null) "来自电脑 · $timeLabel" else "来自电脑剪贴板",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = errorText ?: if (latest != null) {
                            "${latest.text.length} 字 · 共 $totalCount 条历史"
                        } else {
                            "电脑按 Ctrl+Alt+C（Mac 按 Control+Option+C）即传至此"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (errorText != null) cs.error else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.14f)) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (latest != null) {
                Text(
                    text = latest.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainerLowest)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onCopy,
                        shape = CircleShape,
                        color = cs.primaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("复制", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onPrimaryContainer)
                        }
                    }
                    Surface(
                        onClick = onImportAsBlock,
                        shape = CircleShape,
                        color = cs.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EditNote, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("存为新块", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}
