package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hidble.phonekeyboard.BlockExternalSyncEvent
import com.hidble.phonekeyboard.PatientBlock
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.clinical.AiPolishClient
import com.hidble.phonekeyboard.clinical.AiSceneModes
import com.hidble.phonekeyboard.clinical.ClinicalQualityGuard
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.SectionKeys

/**
 * 临床信息块「上下分框沉浸编辑界面」：
 *  - 顶部可折叠「质控要点」提醒条；
 *  - 上框可折叠「模板参考提示」（附「填入正文」）；
 *  - 下框独立语音录入正文框，支持一键「AI 润色」（连同上方模板、质控要点与防幻觉提示词发给 DeepSeek/兼容 API）
 *    以及一键「撤销润色」还原原稿，确认后直发电脑 HIS。
 */
@Composable
fun ExpandedBlockEditorScreen(
    patientId: String,
    patientTitle: String,
    deptDiseaseLabel: String,
    block: PatientBlock,
    hasAdmissionContext: Boolean = false,
    hasPrelimDxContext: Boolean = false,
    hasFirstCourseContext: Boolean = false,
    hasSameGroupContext: Boolean = false,
    hasAllCoursesContext: Boolean = false,
    hasRecentCoursesContext: Boolean = false,
    hasDischargeRecordContext: Boolean = false,
    hasDischargeCourseContext: Boolean = false,
    quickImportLabel: String? = null,
    quickImportText: String = "",
    onQuickImportMissing: (() -> Unit)? = null,
    prevBlockTitle: String? = null,
    nextBlockTitle: String? = null,
    blockPositionLabel: String? = null,
    onNavigatePrev: (() -> Unit)? = null,
    onNavigateNext: (() -> Unit)? = null,
    onOpenInboxOrVision: (() -> Unit)? = null,
    attachedImages: List<ReceivedClipboardItem> = emptyList(),
    onRemoveAttachedImage: (Long) -> Unit = {},
    isMacHost: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    aiConfigured: Boolean,
    externalAiRelayTag: String? = null,
    aiPolishing: Boolean,
    aiError: String?,
    canUndoAiPolish: Boolean,
    externalSyncEvent: BlockExternalSyncEvent = BlockExternalSyncEvent(),
    onRegisterDraftFlusher: (String, () -> Unit) -> Unit = { _, _ -> },
    onUnregisterDraftFlusher: (String, () -> Unit) -> Unit = { _, _ -> },
    onUpdateContent: (patientId: String, blockId: String, text: String) -> Unit,
    onRenameTitle: () -> Unit,
    onAiPolish: (currentDraft: String, qcItems: List<String>) -> Unit,
    onAiExternalRelay: ((currentDraft: String, qcItems: List<String>) -> Unit)? = null,
    onCancelAiPolish: () -> Unit,
    onUndoAiPolish: () -> Unit,
    onOpenAiSettings: (sceneId: String?) -> Unit,
    onDismissAiError: () -> Unit,
    onReadClipboard: () -> String,
    onCopyBlock: (String) -> Unit,
    onSendThisBlock: (String) -> Unit,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onClose: () -> Unit
) {
    var tfv by remember(patientId, block.id) {
        mutableStateOf(TextFieldValue(text = block.content, selection = TextRange(block.content.length)))
    }
    var lastCommittedText by remember(patientId, block.id) { mutableStateOf(block.content) }
    val latestOnUpdateContent by rememberUpdatedState(onUpdateContent)
    val lifecycleOwner = LocalLifecycleOwner.current

    fun flushDraftNow() {
        val pending = tfv.text
        if (pending != lastCommittedText) {
            lastCommittedText = pending
            latestOnUpdateContent(patientId, block.id, pending)
        }
    }

    // 仅在外部 AI 回填/撤销精准命中本患者本分块时覆盖正文（直接消费事件载荷，消除 StateFlow 帧差与跨块回滚）
    LaunchedEffect(patientId, block.id, externalSyncEvent.version) {
        if (externalSyncEvent.version > 0L && externalSyncEvent.patientId == patientId) {
            val synced = externalSyncEvent.updatedBlocks[block.id]
            if (synced != null && synced != tfv.text) {
                tfv = TextFieldValue(text = synced, selection = TextRange(synced.length))
                lastCommittedText = synced
            }
        }
    }

    // 200ms 防抖写回 Store，消除逐字全树重组；ON_PAUSE / 离开 / AI / 发送前立即刷盘，显式携带 patientId/block.id 防切块串写
    LaunchedEffect(patientId, block.id, tfv.text) {
        val currentText = tfv.text
        if (currentText != lastCommittedText) {
            delay(200L)
            lastCommittedText = currentText
            latestOnUpdateContent(patientId, block.id, currentText)
        }
    }

    DisposableEffect(patientId, block.id, lifecycleOwner) {
        val flusherKey = "block_editor:$patientId:${block.id}"
        val flusher: () -> Unit = { flushDraftNow() }
        onRegisterDraftFlusher(flusherKey, flusher)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                flushDraftNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onUnregisterDraftFlusher(flusherKey, flusher)
            flushDraftNow()
        }
    }

    val resolvedPlan = remember(
        block.title,
        block.stage,
        block.sectionKey,
        block.courseTitle,
        block.aiSceneMode,
        block.aiContextFlags,
        tfv.text.isBlank(),
        hasAdmissionContext,
        hasPrelimDxContext,
        hasFirstCourseContext,
        hasSameGroupContext,
        hasAllCoursesContext,
        hasRecentCoursesContext,
        hasDischargeRecordContext,
        hasDischargeCourseContext,
        attachedImages.size
    ) {
        AiPolishClient.resolveBlockAiPlan(
            blockTitle = block.title,
            stage = block.stage,
            sectionKey = block.sectionKey,
            aiSceneMode = block.aiSceneMode,
            aiContextFlags = block.aiContextFlags,
            draftText = tfv.text,
            courseTitle = block.courseTitle,
            hasAdmission = hasAdmissionContext,
            hasPrelimDx = hasPrelimDxContext,
            hasFirstCourse = hasFirstCourseContext,
            hasSameGroupFindings = hasSameGroupContext,
            hasAllCourses = hasAllCoursesContext,
            hasRecentCourses = hasRecentCoursesContext,
            hasDischargeRecord = hasDischargeRecordContext,
            hasDischargeCourse = hasDischargeCourseContext,
            attachedImageCount = attachedImages.size
        )
    }

    val aiActionLabel = resolvedPlan.actionLabel
    val aiContextSummary = remember(resolvedPlan, block.templateHint.isNotBlank()) {
        if (resolvedPlan.contextStatuses.isNotEmpty()) {
            "关联：" + resolvedPlan.contextStatuses.joinToString(" · ") { (name, ready) ->
                if (ready) "$name✓" else "$name(待补)"
            }
        } else {
            val base = buildList {
                if (block.templateHint.isNotBlank()) add("模板参考")
                add("质控要点")
                add("当前正文")
            }
            "附带：" + base.joinToString(" · ")
        }
    }
    val smartPlaceholder = when {
        block.sectionKey == SectionKeys.PLAN ->
            "可留空直接点下方「$aiActionLabel」（自动结合初步诊断、入院病史与指南生成「保→查→治→盯」个体化首程计划），也可直接在此输入主诊断/医嘱要点或点「附照片/识图」挂载报告照后点 AI；若需通用底稿可点上方「填入正文」…"
        resolvedPlan.sceneId == AiSceneModes.DX_BASIS ->
            "修改或确认「初步诊断」后，点下方「$aiActionLabel」即可依据当前最新初步诊断与入院采集信息逐条生成诊断依据…"
        resolvedPlan.sceneId == AiSceneModes.COURSE_ANALYSIS_PLAN && (hasSameGroupContext || hasFirstCourseContext) ->
            "可在此填入今日新变化、主诊断补充或医嘱要点，或点「附照片/识图」直接拍患者症状/体征/检验/检查照片，点下方「$aiActionLabel」结合指南与病历一键生成…"
        resolvedPlan.sceneId == AiSceneModes.COURSE_ANALYSIS_PLAN ->
            "在此输入今日病情变化与新医嘱要点，或点「附照片/识图」拍症状/体征/检验/检查照片，点下方「$aiActionLabel」结合首程生成规范分析或计划…"
        block.sectionKey == SectionKeys.ROUND_LABS ->
            "此处默认留空，可直接粘贴或回传电脑 HIS 新回报的检验、影像或心电图结果…"
        resolvedPlan.sceneId == AiSceneModes.DDX && quickImportLabel != null ->
            "可点上方「$quickImportLabel」直接沿用首程鉴别后修改，或输入拟鉴别病名点「$aiActionLabel」…"
        resolvedPlan.sceneId == AiSceneModes.DDX ->
            "语音说出要鉴别的疾病名称（如：主动脉夹层、肺栓塞、心包炎），点「$aiActionLabel」即可结合入院记录自动展开鉴别要点…"
        resolvedPlan.sceneId == AiSceneModes.FIRST_COURSE ->
            "可直接点下方「$aiActionLabel」依据入院记录自动生成，也可在此语音输入后点 AI 润色…"
        resolvedPlan.sceneId == AiSceneModes.ASSESS_COMM ->
            "可直接点下方「$aiActionLabel」结合病历自动生成，也可先补充要点或修改预设话术后再润色…"
        resolvedPlan.sceneId == AiSceneModes.DISCHARGE_COURSE ->
            "可直接点下方「$aiActionLabel」自动汇总入院与住院全部病程时间轴生成规范诊疗经过，也可先补充关键检查或手术要点…"
        block.sectionKey == SectionKeys.DISCHARGE_ADMIT && quickImportLabel != null ->
            "可点上方「$quickImportLabel」直接引用首次病程「病例特点」，再核对入院/出院日期与诊断即可…"
        resolvedPlan.isCustomBound && resolvedPlan.allowEmptyDraft ->
            "本模板已配置自动带入前文上下文，可直接点「$aiActionLabel」生成，也可先补充要点后再由 AI 整理…"
        block.templateHint.isNotBlank() ->
            "对照上方模板提示，在此语音输入或打字录入「${block.title}」正文…\n说完后可点「$aiActionLabel」规范整理，再一键发送到电脑。"
        else ->
            "在此语音输入或打字录入「${block.title}」内容…\n支持「$aiActionLabel」或「粘贴」，内容自动本机离线保存。"
    }

    ImmersiveTextEditorCore(
        editorKey = "$patientId:${block.id}",
        title = block.title,
        subtitlePrefix = "$patientTitle · $deptDiseaseLabel",
        placeholder = smartPlaceholder,
        sendButtonLabel = "发送「${block.title}」到电脑",
        aiActionLabel = aiActionLabel,
        aiRuleLabel = resolvedPlan.ruleLabel,
        aiRuleContextSummary = aiContextSummary,
        aiRuleSceneId = resolvedPlan.sceneId,
        aiRuleCustomBound = resolvedPlan.isCustomBound,
        textValue = tfv,
        onTextValueChange = { next ->
            tfv = next
        },
        templateHint = block.templateHint,
        sectionKey = block.sectionKey,
        allowDestructiveLongPressPaste = false,
        quickImportLabel = quickImportLabel,
        quickImportText = quickImportText,
        onQuickImportMissing = onQuickImportMissing,
        prevBlockTitle = prevBlockTitle,
        nextBlockTitle = nextBlockTitle,
        blockPositionLabel = blockPositionLabel,
        onNavigatePrev = onNavigatePrev?.let { cb -> { flushDraftNow(); cb() } },
        onNavigateNext = onNavigateNext?.let { cb -> { flushDraftNow(); cb() } },
        onOpenInboxOrVision = onOpenInboxOrVision?.let { cb -> { flushDraftNow(); cb() } },
        attachedImages = attachedImages,
        onRemoveAttachedImage = onRemoveAttachedImage,
        isMacHost = isMacHost,
        phrases = phrases,
        outputProgress = outputProgress,
        aiConfigured = aiConfigured,
        externalAiRelayTag = externalAiRelayTag,
        aiPolishing = aiPolishing,
        aiError = aiError,
        canUndoAiPolish = canUndoAiPolish,
        onRenameTitle = {
            flushDraftNow()
            onRenameTitle()
        },
        onAiPolish = { draft, qc ->
            flushDraftNow()
            onAiPolish(draft, qc)
        },
        onAiExternalRelay = onAiExternalRelay?.let { relayCb ->
            { draft, qc ->
                flushDraftNow()
                relayCb(draft, qc)
            }
        },
        onCancelAiPolish = onCancelAiPolish,
        onUndoAiPolish = onUndoAiPolish,
        onOpenAiSettings = { sceneId ->
            flushDraftNow()
            onOpenAiSettings(sceneId)
        },
        onDismissAiError = onDismissAiError,
        onReadClipboard = onReadClipboard,
        onCopyText = onCopyBlock,
        onSendText = { txt ->
            flushDraftNow()
            onSendThisBlock(txt)
        },
        onSendQuickKey = onSendQuickKey,
        onSendQuickMod = onSendQuickMod,
        onLongPressPhrase = onLongPressPhrase,
        onAddPhrase = onAddPhrase,
        onTogglePause = onTogglePause,
        onEmergencyStop = onEmergencyStop,
        onClose = {
            flushDraftNow()
            onClose()
        }
    )
}

/**
 * 极简模式专属「沉浸放大输入界面」（同样支持一键 AI 润色与撤销还原）。
 */
@Composable
fun MinimalImmersiveEditorScreen(
    textValue: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    isMacHost: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    aiConfigured: Boolean,
    externalAiRelayTag: String? = null,
    aiPolishing: Boolean,
    aiError: String?,
    canUndoAiPolish: Boolean,
    onAiPolish: (String) -> Unit,
    onAiExternalRelay: ((String) -> Unit)? = null,
    onCancelAiPolish: () -> Unit,
    onUndoAiPolish: () -> Unit,
    onOpenAiSettings: (sceneId: String?) -> Unit,
    onDismissAiError: () -> Unit,
    onReadClipboard: () -> String,
    onCopyText: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onClose: () -> Unit
) {
    ImmersiveTextEditorCore(
        editorKey = "minimal_immersive",
        title = "沉浸输入",
        subtitlePrefix = "极简模式",
        placeholder = "在此全屏输入、语音听写或粘贴要键入电脑的文字…\n支持「AI 润色」整理，长按「粘贴」可直接粘贴并发送。",
        sendButtonLabel = "发送到电脑",
        aiActionLabel = "AI 润色",
        aiRuleLabel = "① 快速输入模式 · AI 润色",
        aiRuleContextSummary = "附带：仅当前输入文本（不附带患者病历上下文）",
        aiRuleSceneId = AiSceneModes.QUICK,
        aiRuleCustomBound = false,
        textValue = textValue,
        onTextValueChange = onTextChange,
        templateHint = "",
        sectionKey = SectionKeys.FREE,
        allowDestructiveLongPressPaste = true,
        quickImportLabel = null,
        quickImportText = "",
        onQuickImportMissing = null,
        isMacHost = isMacHost,
        phrases = phrases,
        outputProgress = outputProgress,
        aiConfigured = aiConfigured,
        externalAiRelayTag = externalAiRelayTag,
        aiPolishing = aiPolishing,
        aiError = aiError,
        canUndoAiPolish = canUndoAiPolish,
        onRenameTitle = null,
        onAiPolish = { draft, _ -> onAiPolish(draft) },
        onAiExternalRelay = onAiExternalRelay?.let { relayCb ->
            { draft, _ -> relayCb(draft) }
        },
        onCancelAiPolish = onCancelAiPolish,
        onUndoAiPolish = onUndoAiPolish,
        onOpenAiSettings = onOpenAiSettings,
        onDismissAiError = onDismissAiError,
        onReadClipboard = onReadClipboard,
        onCopyText = onCopyText,
        onSendText = onSendText,
        onSendQuickKey = onSendQuickKey,
        onSendQuickMod = onSendQuickMod,
        onLongPressPhrase = onLongPressPhrase,
        onAddPhrase = onAddPhrase,
        onTogglePause = onTogglePause,
        onEmergencyStop = onEmergencyStop,
        onClose = onClose
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ImmersiveTextEditorCore(
    editorKey: String,
    title: String,
    subtitlePrefix: String,
    placeholder: String,
    sendButtonLabel: String,
    aiActionLabel: String,
    aiRuleLabel: String,
    aiRuleContextSummary: String,
    aiRuleSceneId: String,
    aiRuleCustomBound: Boolean,
    textValue: TextFieldValue,
    onTextValueChange: (TextFieldValue) -> Unit,
    templateHint: String,
    sectionKey: String,
    allowDestructiveLongPressPaste: Boolean,
    quickImportLabel: String?,
    quickImportText: String,
    onQuickImportMissing: (() -> Unit)?,
    prevBlockTitle: String? = null,
    nextBlockTitle: String? = null,
    blockPositionLabel: String? = null,
    onNavigatePrev: (() -> Unit)? = null,
    onNavigateNext: (() -> Unit)? = null,
    onOpenInboxOrVision: (() -> Unit)? = null,
    attachedImages: List<ReceivedClipboardItem> = emptyList(),
    onRemoveAttachedImage: (Long) -> Unit = {},
    isMacHost: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    aiConfigured: Boolean,
    externalAiRelayTag: String? = null,
    aiPolishing: Boolean,
    aiError: String?,
    canUndoAiPolish: Boolean,
    onRenameTitle: (() -> Unit)?,
    onAiPolish: ((currentDraft: String, qcItems: List<String>) -> Unit)?,
    onAiExternalRelay: ((currentDraft: String, qcItems: List<String>) -> Unit)? = null,
    onCancelAiPolish: () -> Unit,
    onUndoAiPolish: () -> Unit,
    onOpenAiSettings: (sceneId: String?) -> Unit,
    onDismissAiError: () -> Unit,
    onReadClipboard: () -> String,
    onCopyText: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onClose: () -> Unit
) {
    var showClearConfirm by remember(editorKey) { mutableStateOf(false) }
    var showCancelAiOnBackDialog by remember(editorKey) { mutableStateOf(false) }
    var pendingPlaceholderSendText by remember(editorKey) { mutableStateOf<String?>(null) }

    val placeholderRanges = remember(textValue.text) {
        com.hidble.phonekeyboard.ClinicalContextAssembler.findPlaceholderRanges(textValue.text)
    }

    fun jumpToNextPlaceholder() {
        if (placeholderRanges.isEmpty()) return
        val cur = textValue.selection.end
        val next = placeholderRanges.firstOrNull { it.first >= cur } ?: placeholderRanges.first()
        onTextValueChange(
            textValue.copy(selection = TextRange(next.first, (next.last + 1).coerceAtMost(textValue.text.length)))
        )
    }

    fun requestSendWithPlaceholderCheck(txt: String) {
        if (placeholderRanges.isNotEmpty()) {
            pendingPlaceholderSendText = txt
        } else {
            onSendText(txt)
        }
    }

    fun requestCloseEditor() {
        if (aiPolishing) {
            showCancelAiOnBackDialog = true
        } else {
            onClose()
        }
    }

    fun requestClearText() {
        if (textValue.text.length >= 10) {
            showClearConfirm = true
        } else {
            onTextValueChange(TextFieldValue(""))
        }
    }

    BackHandler { requestCloseEditor() }

    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val haptic = LocalHapticFeedback.current
    val isMacShortcut = isMacHost
    val imeVisible = WindowInsets.isImeVisible
    val editorLocked = outputProgress.active || aiPolishing

    val qcChecklist = remember(sectionKey) {
        ClinicalQualityGuard.checklistFor(sectionKey)
    }
    var qcExpanded by remember(editorKey, sectionKey) { mutableStateOf(false) }

    var hintExpanded by remember(editorKey, templateHint) {
        mutableStateOf(templateHint.isNotBlank() && textValue.text.isBlank())
    }
    var pendingLongPressPasteClip by remember(editorKey) { mutableStateOf<String?>(null) }
    var pendingQuickImportText by remember(editorKey) { mutableStateOf<String?>(null) }

    fun handleLongPressPaste() {
        val clip = onReadClipboard()
        if (clip.isBlank()) return
        if (allowDestructiveLongPressPaste || textValue.text.isBlank()) {
            onTextValueChange(TextFieldValue(clip, TextRange(clip.length)))
            onSendText(clip)
        } else {
            pendingLongPressPasteClip = clip
        }
    }

    fun handleQuickImport() {
        if (quickImportText.isBlank()) {
            onQuickImportMissing?.invoke()
            return
        }
        if (textValue.text.isBlank()) {
            onTextValueChange(TextFieldValue(quickImportText, TextRange(quickImportText.length)))
        } else {
            pendingQuickImportText = quickImportText
        }
    }

    fun insertAtCursor(snippet: String, inline: Boolean = false) {
        val src = textValue.text
        val start = textValue.selection.start.coerceIn(0, src.length)
        val end = textValue.selection.end.coerceIn(0, src.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val replacingSelection = to > from
        val prefix = if (!inline && !replacingSelection && from > 0 && src[from - 1] != ' ' && src[from - 1] != '\n') "\n" else ""
        val merged = src.substring(0, from) + prefix + snippet + src.substring(to)
        val cursor = from + prefix.length + snippet.length
        onTextValueChange(TextFieldValue(text = merged, selection = TextRange(cursor)))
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. 顶部固定栏：返回 + 标题 + 键盘弹起时置顶紧凑「发送」 + 「完成」
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        requestCloseEditor()
                    },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(AirkeyIcons.ArrowBack, contentDescription = "返回")
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(if (onRenameTitle != null) Modifier.clickable { onRenameTitle() } else Modifier)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (onRenameTitle != null) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = AirkeyIcons.Edit,
                                contentDescription = "修改标题",
                                tint = cs.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "$subtitlePrefix · ${textValue.text.length} 字",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                if (imeVisible && !outputProgress.active) {
                    Surface(
                        onClick = {
                            if (textValue.text.isNotBlank() && !aiPolishing) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                requestSendWithPlaceholderCheck(textValue.text)
                            }
                        },
                        enabled = textValue.text.isNotBlank() && !aiPolishing,
                        shape = CircleShape,
                        color = if (textValue.text.isNotBlank() && !aiPolishing) cs.primary else cs.surfaceContainerHighest
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.Send,
                                contentDescription = "发送到电脑",
                                tint = if (textValue.text.isNotBlank() && !aiPolishing) cs.onPrimary else cs.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "发送",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (textValue.text.isNotBlank() && !aiPolishing) cs.onPrimary else cs.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        requestCloseEditor()
                    },
                    shape = CircleShape,
                    color = cs.primaryContainer
                ) {
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                    )
                }
            }

            // 2. 中部可滚动核心区（质控要点 + 上框参考提示 + AI 状态条 + 下框独立正文框）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 2.1 可折叠质控要点提醒条
                if (qcChecklist != null) {
                    val isCriticalChecklist = sectionKey == SectionKeys.DX_BASIS || sectionKey == SectionKeys.ROUND_ANALYSIS
                    val stripBg = if (isCriticalChecklist) cs.errorContainer.copy(alpha = 0.45f) else cs.secondaryContainer.copy(alpha = 0.52f)
                    val stripAccent = if (isCriticalChecklist) cs.error else cs.primary
                    Surface(
                        onClick = { qcExpanded = !qcExpanded },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = stripBg
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AirkeyIcons.Shield,
                                    contentDescription = null,
                                    tint = stripAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = qcChecklist.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = stripAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (qcExpanded) "收起" else "展开",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (qcExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            AnimatedVisibility(visible = qcExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 3.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    qcChecklist.items.forEachIndexed { i, tip ->
                                        Text(
                                            text = "${i + 1}. $tip",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2.2 上框：可折叠「模板参考提示」卡
                if (templateHint.isNotBlank()) {
                    val (insertActionLabel, insertableSnippet) = remember(templateHint) {
                        ClinicalTemplateCatalog.extractInsertableTemplateAction(templateHint)
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.22f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { hintExpanded = !hintExpanded },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.Description,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "模板参考提示",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.primaryContainer.copy(alpha = 0.85f))
                                        .clickable(enabled = !editorLocked && insertableSnippet.isNotBlank()) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            insertAtCursor(insertableSnippet)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.ContentPasteGo,
                                        contentDescription = insertActionLabel,
                                        tint = cs.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = insertActionLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = if (hintExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                    contentDescription = if (hintExpanded) "收起提示" else "展开提示",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            AnimatedVisibility(visible = hintExpanded) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = if (imeVisible) 92.dp else 155.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(cs.surfaceContainerLow)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = templateHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2.22 联动导入快捷条（如首程初步诊断同步入院、主治/主任查房从首程一键导入诊断依据或鉴别诊断）
                if (!quickImportLabel.isNullOrBlank()) {
                    val hasSource = quickImportText.isNotBlank()
                    Surface(
                        onClick = {
                            if (!editorLocked) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                handleQuickImport()
                            }
                        },
                        enabled = !editorLocked,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (hasSource) ExpressiveAccents.Teal.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (hasSource) ExpressiveAccents.Teal.copy(alpha = 0.3f) else cs.outlineVariant.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.ContentPasteGo,
                                contentDescription = quickImportLabel,
                                tint = if (hasSource) ExpressiveAccents.Teal else cs.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = quickImportLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (hasSource) ExpressiveAccents.Teal else cs.onSurfaceVariant
                                )
                                Text(
                                    text = if (hasSource) {
                                        "一键带入已有正文（${quickImportText.length} 字），可直接在此基础上修改"
                                    } else {
                                        "尚未在入院/首次病程中录入对应内容，录入后即可一键导入"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2.24 当前命中的 AI 规则与联动上下文提示条（一眼看清走 7 项中的哪条规则，点击直达对应规则查看/微调）
                if (onAiPolish != null) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAiSettings(aiRuleSceneId)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Indigo.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, ExpressiveAccents.Indigo.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = if (imeVisible) 5.dp else 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.AutoAwesome,
                                contentDescription = "当前 AI 规则",
                                tint = ExpressiveAccents.Indigo,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "AI 规则：$aiRuleLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ExpressiveAccents.Indigo,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (aiRuleCustomBound) {
                                        Spacer(Modifier.width(5.dp))
                                        Surface(shape = CircleShape, color = cs.primary.copy(alpha = 0.16f)) {
                                            Text(
                                                text = "自定义",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = cs.primary,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (!imeVisible && aiRuleContextSummary.isNotBlank()) {
                                    Text(
                                        text = aiRuleContextSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (aiConfigured) "查看规则 ›" else "去配置 ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ExpressiveAccents.Indigo
                            )
                        }
                    }
                }

                // 2.25 AI 润色进度 / 撤销还原 / 错误反馈条
                if (aiPolishing) {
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
                                text = "正在执行「$aiRuleLabel」…",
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
                                    .clickable { onCancelAiPolish() }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else if (aiError != null) {
                    AiInlineErrorBanner(
                        errorMessage = aiError,
                        onOpenSettings = { onOpenAiSettings(aiRuleSceneId) },
                        onDismiss = onDismissAiError
                    )
                } else if (canUndoAiPolish) {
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
                            Icon(
                                imageVector = AirkeyIcons.AutoAwesome,
                                contentDescription = null,
                                tint = safeFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "AI 已润色，请核对事实无误后再发送",
                                style = MaterialTheme.typography.labelSmall,
                                color = safeFg,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "撤销还原",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onUndoAiPolish() }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // 2.28 未填占位符（___ / 【待核对】）快捷定位条
                if (placeholderRanges.isNotEmpty() && !editorLocked) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            jumpToNextPlaceholder()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Caution.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ExpressiveAccents.Caution.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.Warning,
                                contentDescription = null,
                                tint = ExpressiveAccents.cautionText(cs.isLightSurface),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "检测到 ${placeholderRanges.size} 处「___ / 待核对」未填",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ExpressiveAccents.cautionText(cs.isLightSurface),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "跳下一处 ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary
                            )
                        }
                    }
                }

                // 2.29 单块已挂载现场照片缩略图条（支持随本块上下文一步发往手机 AI，不限张数）
                if (attachedImages.isNotEmpty() && onOpenInboxOrVision != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ExpressiveAccents.Teal.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ExpressiveAccents.Teal.copy(alpha = 0.24f))
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            AttachedReportImagesStrip(
                                images = attachedImages,
                                accent = ExpressiveAccents.Teal,
                                hintText = "已挂 ${attachedImages.size} 张照片 · 点 AI 将随本块上下文一步带图发手机 AI",
                                onRemove = onRemoveAttachedImage,
                                onAddMore = onOpenInboxOrVision
                            )
                        }
                    }
                }

                // 2.3 下框：独立宽敞正文录入框
                val minBoxHeight = if (imeVisible) 168.dp else 230.dp
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.2.dp, if (imeVisible) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = minBoxHeight)
                            .padding(14.dp)
                    ) {
                        if (textValue.text.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        BasicTextField(
                            value = textValue,
                            onValueChange = onTextValueChange,
                            enabled = !editorLocked,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                            cursorBrush = SolidColor(cs.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = minBoxHeight - 28.dp)
                        )
                    }
                }
            }

            // 3. 底部功能区：
            //    - 键盘弹起时：单行超紧凑横向工具栏（首枚即「✨ AI润色」+ 粘贴/复制/清空 + 微键 + 常用语）；
            //    - 键盘收起时：完整操作行 + 并排「AI 润色」与「发送到电脑」主按钮。
            if (outputProgress.active) {
                ActiveSendingProgressCard(
                    outputProgress = outputProgress,
                    onTogglePause = onTogglePause,
                    onEmergencyStop = onEmergencyStop
                )
            } else if (imeVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onAiPolish != null) {
                        val effectiveConfigured = aiConfigured || attachedImages.isNotEmpty()
                        val effectiveCompactLabel = when {
                            attachedImages.isNotEmpty() -> "带图(${attachedImages.size})"
                            !externalAiRelayTag.isNullOrBlank() -> externalAiRelayTag
                            else -> aiActionLabel
                        }
                        AiPolishCompactPill(
                            label = effectiveCompactLabel,
                            isExternalRelay = attachedImages.isNotEmpty() || !externalAiRelayTag.isNullOrBlank(),
                            configured = effectiveConfigured,
                            polishing = aiPolishing,
                            enabled = !outputProgress.active,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (aiPolishing) onCancelAiPolish()
                                else if (!effectiveConfigured) onOpenAiSettings(aiRuleSceneId)
                                else onAiPolish(textValue.text, qcChecklist?.items.orEmpty())
                            }
                        )
                    }
                    CompactPastePill(
                        enabled = !editorLocked,
                        onTapPaste = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val clip = onReadClipboard()
                            if (clip.isNotBlank()) insertAtCursor(clip, inline = true)
                        },
                        onLongPressPasteAndSend = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            handleLongPressPaste()
                        }
                    )
                    if (onOpenInboxOrVision != null && !editorLocked) {
                        CompactIconTextPill(
                            AirkeyIcons.Image,
                            if (attachedImages.isEmpty()) "附照片/识图" else "照片(${attachedImages.size})"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenInboxOrVision()
                        }
                    }
                    if (textValue.text.isNotBlank() && !aiPolishing) {
                        CompactIconTextPill(AirkeyIcons.ContentCopy, "复制") {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyText(textValue.text)
                        }
                        CompactIconTextPill(AirkeyIcons.Clear, "清空") {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            requestClearText()
                        }
                    }
                    if (onAiExternalRelay != null && !aiPolishing) {
                        val isRelayDefault = !externalAiRelayTag.isNullOrBlank()
                        CompactIconTextPill(
                            icon = if (isRelayDefault) AirkeyIcons.SyncAlt else AirkeyIcons.PhoneAndroid,
                            label = if (isRelayDefault) "换AI" else "手机AI"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAiExternalRelay(textValue.text, qcChecklist?.items.orEmpty())
                        }
                    }
                    EditorMicroKey("回车", AirkeyIcons.KeyboardReturn, !editorLocked) {
                        onSendQuickKey("ENTER", "回车")
                    }
                    EditorMicroKey("退格", AirkeyIcons.Backspace, !editorLocked) {
                        onSendQuickKey("BACKSPACE", "退格")
                    }
                    EditorMicroKey("Tab", AirkeyIcons.KeyboardTab, !editorLocked) {
                        onSendQuickKey("TAB", "Tab")
                    }
                    EditorMicroKey(if (isMacShortcut) "⌘Z" else "撤销", AirkeyIcons.Undo, !editorLocked) {
                        onSendQuickMod(if (isMacShortcut) "GUI+z" else "CTRL+z", if (isMacShortcut) "⌘Z 撤销" else "Ctrl+Z 撤销")
                    }
                    EditorMicroKey(if (isMacShortcut) "⌘A" else "全选", AirkeyIcons.SelectAll, !editorLocked) {
                        onSendQuickMod(if (isMacShortcut) "GUI+a" else "CTRL+a", if (isMacShortcut) "⌘A 全选" else "Ctrl+A 全选")
                    }
                    phrases.forEachIndexed { idx, phrase ->
                        val label = if (phrase.length > 8) phrase.take(8) + "…" else phrase
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHigh)
                                .combinedClickable(
                                    enabled = !editorLocked,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val src = textValue.text
                                        val s = textValue.selection.start.coerceIn(0, src.length)
                                        val e = textValue.selection.end.coerceIn(0, src.length)
                                        val from = minOf(s, e)
                                        val to = maxOf(s, e)
                                        val merged = src.substring(0, from) + phrase + src.substring(to)
                                        onTextValueChange(TextFieldValue(merged, TextRange(from + phrase.length)))
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPressPhrase(idx)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer.copy(alpha = 0.65f))
                            .clickable(enabled = !editorLocked) { onAddPhrase() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AirkeyIcons.Add, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("常用语", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onPrimaryContainer)
                    }
                }
            } else {
                // 键盘收起时的完整操作条
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CompactPastePill(
                        enabled = !editorLocked,
                        onTapPaste = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val clip = onReadClipboard()
                            if (clip.isNotBlank()) insertAtCursor(clip, inline = true)
                        },
                        onLongPressPasteAndSend = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            handleLongPressPaste()
                        }
                    )
                    if (onOpenInboxOrVision != null && !editorLocked) {
                        CompactIconTextPill(
                            AirkeyIcons.Image,
                            if (attachedImages.isEmpty()) "附照片/识图" else "照片(${attachedImages.size})"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenInboxOrVision()
                        }
                    }
                    if (textValue.text.isNotBlank() && !aiPolishing) {
                        CompactIconTextPill(AirkeyIcons.ContentCopy, "复制") {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyText(textValue.text)
                        }
                        CompactIconTextPill(AirkeyIcons.Clear, "清空") {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            requestClearText()
                        }
                    }
                    if (onAiPolish != null) {
                        CompactIconTextPill(AirkeyIcons.Settings, "AI配置") {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAiSettings(aiRuleSceneId)
                        }
                    }
                    EditorMicroKey("回车", AirkeyIcons.KeyboardReturn, !editorLocked) {
                        onSendQuickKey("ENTER", "回车")
                    }
                    EditorMicroKey("退格", AirkeyIcons.Backspace, !editorLocked) {
                        onSendQuickKey("BACKSPACE", "退格")
                    }
                    EditorMicroKey("Tab", AirkeyIcons.KeyboardTab, !editorLocked) {
                        onSendQuickKey("TAB", "Tab")
                    }
                    EditorMicroKey(if (isMacShortcut) "⌘Z 撤销" else "撤销", AirkeyIcons.Undo, !editorLocked) {
                        onSendQuickMod(if (isMacShortcut) "GUI+z" else "CTRL+z", if (isMacShortcut) "⌘Z 撤销" else "Ctrl+Z 撤销")
                    }
                    EditorMicroKey(if (isMacShortcut) "⌘A 全选" else "全选", AirkeyIcons.SelectAll, !editorLocked) {
                        onSendQuickMod(if (isMacShortcut) "GUI+a" else "CTRL+a", if (isMacShortcut) "⌘A 全选" else "Ctrl+A 全选")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    phrases.forEachIndexed { idx, phrase ->
                        val label = if (phrase.length > 10) phrase.take(10) + "…" else phrase
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHigh)
                                .combinedClickable(
                                    enabled = !editorLocked,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val src = textValue.text
                                        val s = textValue.selection.start.coerceIn(0, src.length)
                                        val e = textValue.selection.end.coerceIn(0, src.length)
                                        val from = minOf(s, e)
                                        val to = maxOf(s, e)
                                        val merged = src.substring(0, from) + phrase + src.substring(to)
                                        onTextValueChange(TextFieldValue(merged, TextRange(from + phrase.length)))
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPressPhrase(idx)
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer.copy(alpha = 0.65f))
                            .clickable(enabled = !editorLocked) { onAddPhrase() }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AirkeyIcons.Add, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("常用语", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onPrimaryContainer)
                    }
                }

                // 连续翻块条（‹ 上一块 | 3/8 | 下一块 ›，贴合 HIS 逐框粘贴节奏）
                if ((onNavigatePrev != null || onNavigateNext != null) && !aiPolishing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigatePrev?.invoke()
                            },
                            enabled = onNavigatePrev != null && !prevBlockTitle.isNullOrBlank(),
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (!prevBlockTitle.isNullOrBlank()) "‹ ${prevBlockTitle.take(6)}" else "‹ 已是首块",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (!prevBlockTitle.isNullOrBlank()) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.45f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        if (!blockPositionLabel.isNullOrBlank()) {
                            Text(
                                text = blockPositionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary
                            )
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigateNext?.invoke()
                            },
                            enabled = onNavigateNext != null && !nextBlockTitle.isNullOrBlank(),
                            shape = CircleShape,
                            color = if (!nextBlockTitle.isNullOrBlank()) cs.secondaryContainer else cs.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (!nextBlockTitle.isNullOrBlank()) "${nextBlockTitle.take(6)} ›" else "已是末块 ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (!nextBlockTitle.isNullOrBlank()) cs.onSecondaryContainer else cs.onSurfaceVariant.copy(alpha = 0.45f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (onAiPolish != null) {
                    val effectiveConfigured = aiConfigured || attachedImages.isNotEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrionAiSplitActionButton(
                            primaryLabel = if (attachedImages.isNotEmpty()) "带图生成" else aiActionLabel,
                            loadingLabel = "处理中…",
                            aiConfigured = effectiveConfigured,
                            externalAiRelayTag = externalAiRelayTag,
                            loading = aiPolishing,
                            enabled = !aiPolishing,
                            onPrimaryClick = {
                                if (!effectiveConfigured) onOpenAiSettings(aiRuleSceneId)
                                else onAiPolish(textValue.text, qcChecklist?.items.orEmpty())
                            },
                            onOpenPicker = onAiExternalRelay?.let { relayCb ->
                                { relayCb(textValue.text, qcChecklist?.items.orEmpty()) }
                            },
                            modifier = Modifier.weight(0.96f)
                        )
                        OrionActionButton(
                            text = "发送到电脑",
                            icon = AirkeyIcons.Send,
                            enabled = textValue.text.isNotBlank() && !aiPolishing,
                            onClick = { requestSendWithPlaceholderCheck(textValue.text) },
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier.weight(1.04f)
                        )
                    }
                } else {
                    OrionActionButton(
                        text = sendButtonLabel,
                        icon = AirkeyIcons.Send,
                        enabled = textValue.text.isNotBlank(),
                        onClick = { requestSendWithPlaceholderCheck(textValue.text) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    pendingPlaceholderSendText?.let { pendingTxt ->
        OrionConfirmDialog(
            title = "仍有 ${placeholderRanges.size} 处待填占位符",
            message = "正文中还包含「___」或「【待核对】」，建议补全后再发入医院 HIS；如确定现在发送也可直接继续。",
            confirmLabel = "去定位修改",
            onConfirm = {
                pendingPlaceholderSendText = null
                jumpToNextPlaceholder()
            },
            onDismiss = { pendingPlaceholderSendText = null },
            secondaryLabel = "仍要发送",
            onSecondary = {
                pendingPlaceholderSendText = null
                onSendText(pendingTxt)
            }
        )
    }

    if (showClearConfirm) {
        OrionConfirmDialog(
            title = "清空当前正文？",
            message = "当前已录入 ${textValue.text.length} 字，清空后无法直接恢复，确定要清空吗？",
            confirmLabel = "确认清空",
            dangerConfirm = true,
            onConfirm = {
                showClearConfirm = false
                onTextValueChange(TextFieldValue(""))
            },
            onDismiss = { showClearConfirm = false }
        )
    }

    if (showCancelAiOnBackDialog) {
        OrionConfirmDialog(
            title = "AI 正在处理中",
            message = "此时退出编辑页将中止本次 AI 生成。确定要中断并返回吗？",
            confirmLabel = "中断并返回",
            dismissLabel = "继续等待",
            dangerConfirm = true,
            onConfirm = {
                showCancelAiOnBackDialog = false
                onClose()
            },
            onDismiss = { showCancelAiOnBackDialog = false }
        )
    }

    pendingQuickImportText?.let { importContent ->
        OrionConfirmDialog(
            title = quickImportLabel ?: "导入内容",
            message = "当前信息块已有 ${textValue.text.length} 字，为防误覆盖请选择导入方式：",
            confirmLabel = "追加到末尾",
            onConfirm = {
                pendingQuickImportText = null
                val merged = "${textValue.text.trimEnd()}\n\n$importContent"
                onTextValueChange(TextFieldValue(merged, TextRange(merged.length)))
            },
            onDismiss = { pendingQuickImportText = null },
            secondaryLabel = "覆盖当前正文",
            secondaryDanger = true,
            onSecondary = {
                pendingQuickImportText = null
                onTextValueChange(TextFieldValue(importContent, TextRange(importContent.length)))
            }
        )
    }

    pendingLongPressPasteClip?.let { clip ->
        OrionConfirmDialog(
            title = "当前信息块已有正文",
            message = "检测到当前已录入 ${textValue.text.length} 字，为防误清空病历草稿，请选择长按粘贴后的操作：",
            confirmLabel = "追加并发送粘贴内容",
            onConfirm = {
                pendingLongPressPasteClip = null
                val merged = "${textValue.text.trimEnd()}\n$clip"
                onTextValueChange(TextFieldValue(merged, TextRange(merged.length)))
                onSendText(clip)
            },
            onDismiss = { pendingLongPressPasteClip = null },
            secondaryLabel = "覆盖并发送",
            secondaryDanger = true,
            onSecondary = {
                pendingLongPressPasteClip = null
                onTextValueChange(TextFieldValue(clip, TextRange(clip.length)))
                onSendText(clip)
            }
        )
    }
}

@Composable
private fun AiPolishCompactPill(
    label: String,
    isExternalRelay: Boolean = false,
    configured: Boolean,
    polishing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(ExpressiveAccents.Indigo.copy(alpha = 0.18f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (polishing) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 1.8.dp,
                color = ExpressiveAccents.Indigo
            )
        } else {
            Icon(
                imageVector = if (isExternalRelay) AirkeyIcons.PhoneAndroid else AirkeyIcons.AutoAwesome,
                contentDescription = label,
                tint = ExpressiveAccents.Indigo,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = when {
                polishing -> "取消"
                !configured -> "配置 AI"
                else -> label
            },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = ExpressiveAccents.Indigo
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactPastePill(
    enabled: Boolean,
    onTapPaste: () -> Unit,
    onLongPressPasteAndSend: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(cs.secondaryContainer)
            .combinedClickable(
                enabled = enabled,
                onClick = onTapPaste,
                onLongClick = onLongPressPasteAndSend
            )
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(AirkeyIcons.ContentPaste, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = "粘贴",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSecondaryContainer
        )
    }
}

@Composable
private fun CompactIconTextPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = cs.primary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
    }
}

@Composable
private fun EditorMicroKey(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = cs.primary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
        }
    }
}
