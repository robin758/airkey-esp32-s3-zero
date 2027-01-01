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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.hidble.phonekeyboard.ui.liquid.foundation.AmbientThemeGlow
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassIconButton
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScreenBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.airkeyLayerBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled

private enum class EditorAuxPanel { TEMPLATE, QC }

/**
 * 临床信息块「上下分框沉浸编辑界面」：
 *  - 顶部单行多合一辅助胶囊（模板 / 质控 / 联动导入 / AI 规则，互斥展开且弹键盘自动收起，释放正文空间）；
 *  - 下框宽敞独立语音录入正文框，支持一键「AI 润色/生成」（含带图发手机 AI）与撤销还原；
 *  - 底部默认折叠低频微键与常用语，支持「连发 ▸」发完本块自动切到下一已填块。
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
    autoAdvanceAfterSend: Boolean = false,
    onToggleAutoAdvance: (() -> Unit)? = null,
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
            "留空点 AI 按指南生成计划，或输入主诊断/医嘱要点…"
        resolvedPlan.sceneId == AiSceneModes.DX_BASIS ->
            "核对初步诊断后点 AI，自动逐条生成诊断依据…"
        resolvedPlan.sceneId == AiSceneModes.COURSE_ANALYSIS_PLAN ->
            "输入今日变化/医嘱要点或附照片，点 AI 生成…"
        block.sectionKey == SectionKeys.ROUND_LABS ->
            "粘贴或回传新回报的检验、影像或心电图结果…"
        resolvedPlan.sceneId == AiSceneModes.DDX && quickImportLabel != null ->
            "输入拟鉴别疾病名点 AI，或点上方引用首程鉴别…"
        resolvedPlan.sceneId == AiSceneModes.DDX ->
            "输入要鉴别的疾病名（如：夹层、肺栓塞）点 AI 展开…"
        resolvedPlan.sceneId == AiSceneModes.FIRST_COURSE ->
            "可留空点 AI 依入院记录生成，或口述后润色…"
        resolvedPlan.sceneId == AiSceneModes.ASSESS_COMM ->
            "可留空点 AI 结合病历生成，或补充要点后润色…"
        resolvedPlan.sceneId == AiSceneModes.DISCHARGE_COURSE ->
            "点 AI 自动汇总住院病程与辅检生成诊疗经过…"
        block.sectionKey == SectionKeys.DISCHARGE_ADMIT && quickImportLabel != null ->
            "点上方一键引用首次病程「病例特点」后核对…"
        resolvedPlan.isCustomBound && resolvedPlan.allowEmptyDraft ->
            "可留空点 AI 结合前文生成，或补充要点后整理…"
        else ->
            "语音输入或打字录入「${block.title}」…"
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
        autoAdvanceAfterSend = autoAdvanceAfterSend,
        onToggleAutoAdvance = onToggleAutoAdvance,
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
    autoAdvanceAfterSend: Boolean = false,
    onToggleAutoAdvance: (() -> Unit)? = null,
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
    var activeAuxPanel by remember(editorKey) { mutableStateOf<EditorAuxPanel?>(null) }
    var toolsExpanded by remember(editorKey) { mutableStateOf(false) }
    var topMenuExpanded by remember(editorKey) { mutableStateOf(false) }

    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            activeAuxPanel = null
        }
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

    val editorBackdrop = rememberAirkeyBackdrop(cs.background)
    val glassEnabled = LocalLiquidGlassEnabled.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(editorBackdrop) else Modifier)
            ) {
                AmbientThemeGlow(
                    tint = if (aiPolishing) cs.tertiary else cs.primary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. 顶部固定栏：液态玻璃返回 + 标题 + 键盘弹起时紧凑「发送」 + 液态玻璃 ⋮ 溢出菜单
                CompositionLocalProvider(
                    LocalScreenBackdrop provides if (glassEnabled) editorBackdrop else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassIconButton(
                            icon = AirkeyIcons.ArrowBack,
                            contentDescription = "返回",
                            onClick = { requestCloseEditor() }
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .then(if (onRenameTitle != null) Modifier.clickable { onRenameTitle() } else Modifier)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$subtitlePrefix · ${textValue.text.length} 字",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(4.dp))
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
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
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
                        Box {
                            LiquidGlassIconButton(
                                icon = AirkeyIcons.MoreVert,
                                contentDescription = "更多编辑操作",
                                modifier = Modifier.size(38.dp),
                                iconSize = 19.dp,
                                onClick = { topMenuExpanded = true }
                            )
                            DropdownMenu(
                        expanded = topMenuExpanded,
                        onDismissRequest = { topMenuExpanded = false }
                    ) {
                        if (onRenameTitle != null) {
                            DropdownMenuItem(
                                text = { Text("修改标题") },
                                leadingIcon = { Icon(AirkeyIcons.Edit, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    topMenuExpanded = false
                                    onRenameTitle()
                                }
                            )
                        }
                        if (textValue.text.isNotBlank() && !aiPolishing) {
                            DropdownMenuItem(
                                text = { Text("复制全文") },
                                leadingIcon = { Icon(AirkeyIcons.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    topMenuExpanded = false
                                    onCopyText(textValue.text)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("清空内容", color = cs.error) },
                                leadingIcon = { Icon(AirkeyIcons.Clear, null, tint = cs.error, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    topMenuExpanded = false
                                    requestClearText()
                                }
                            )
                        }
                        if (onAiPolish != null) {
                            val ruleText = buildString {
                                append("AI 规则：")
                                append(aiRuleLabel)
                                if (aiRuleCustomBound) append("·自定义")
                            }
                            DropdownMenuItem(
                                text = { Text(ruleText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(AirkeyIcons.AutoAwesome, null, tint = cs.primary, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    topMenuExpanded = false
                                    onOpenAiSettings(aiRuleSceneId)
                                }
                            )
                        }
                    }
                }
            }
                }

            // 2. 中部可滚动核心区（轻量辅助条 + 按需展开槽 + 宽敞单层正文框）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 2.1 单行轻量辅助条（模板 / 质控 / 联动导入 / 规则轻链，无彩框描边干扰）
                val hasAuxPills = templateHint.isNotBlank() ||
                    qcChecklist != null ||
                    !quickImportLabel.isNullOrBlank() ||
                    onAiPolish != null
                if (hasAuxPills) {
                    val isCriticalChecklist = sectionKey == SectionKeys.DX_BASIS || sectionKey == SectionKeys.ROUND_ANALYSIS
                    val insertActionPair = remember(templateHint) {
                        if (templateHint.isNotBlank()) {
                            ClinicalTemplateCatalog.extractInsertableTemplateAction(templateHint)
                        } else null
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (templateHint.isNotBlank()) {
                            val selected = activeAuxPanel == EditorAuxPanel.TEMPLATE
                            EditorAuxPill(
                                icon = AirkeyIcons.Description,
                                label = "模板",
                                selected = selected,
                                accent = cs.primary,
                                showChevron = true,
                                expanded = selected,
                                onClick = {
                                    activeAuxPanel = if (selected) null else EditorAuxPanel.TEMPLATE
                                }
                            )
                        }
                        if (qcChecklist != null) {
                            val selected = activeAuxPanel == EditorAuxPanel.QC
                            EditorAuxPill(
                                icon = AirkeyIcons.Shield,
                                label = "质控",
                                selected = selected,
                                accent = if (isCriticalChecklist) cs.error else cs.primary,
                                showChevron = true,
                                expanded = selected,
                                onClick = {
                                    activeAuxPanel = if (selected) null else EditorAuxPanel.QC
                                }
                            )
                        }
                        if (!quickImportLabel.isNullOrBlank()) {
                            val hasSource = quickImportText.isNotBlank()
                            EditorAuxPill(
                                icon = AirkeyIcons.ContentPasteGo,
                                label = quickImportLabel,
                                selected = hasSource,
                                accent = if (hasSource) ExpressiveAccents.Teal else cs.onSurfaceVariant,
                                enabled = !editorLocked,
                                onClick = { handleQuickImport() }
                            )
                        }
                        if (onAiPolish != null) {
                            Text(
                                text = if (aiConfigured) "规则 ›" else "配 AI ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenAiSettings(aiRuleSceneId)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // 仅当存在跨块关联状态且键盘收起时，以单行轻提示呈现就绪项
                    if (!imeVisible && aiRuleContextSummary.startsWith("关联：")) {
                        Text(
                            text = aiRuleContextSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    // 2.2 互斥单展开槽（单层低噪，去套娃内框）
                    AnimatedVisibility(visible = activeAuxPanel != null) {
                        when (activeAuxPanel) {
                            EditorAuxPanel.TEMPLATE -> if (templateHint.isNotBlank()) {
                                val insertActionLabel = insertActionPair?.first.orEmpty()
                                val insertableSnippet = insertActionPair?.second.orEmpty()
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = cs.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "模板参考提示",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = cs.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (insertableSnippet.isNotBlank()) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(cs.primaryContainer.copy(alpha = 0.9f))
                                                        .clickable(enabled = !editorLocked) {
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
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = AirkeyIcons.Close,
                                                contentDescription = "收起模板",
                                                tint = cs.onSurfaceVariant,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .clickable { activeAuxPanel = null }
                                            )
                                        }
                                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = if (imeVisible) 90.dp else 145.dp)
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            Text(
                                                text = templateHint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurface.copy(alpha = 0.86f)
                                            )
                                        }
                                    }
                                }
                            }
                            EditorAuxPanel.QC -> if (qcChecklist != null) {
                                val stripBg = if (isCriticalChecklist) cs.errorContainer.copy(alpha = 0.45f) else cs.secondaryContainer.copy(alpha = 0.52f)
                                val stripAccent = if (isCriticalChecklist) cs.error else cs.primary
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = stripBg
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = AirkeyIcons.Shield,
                                                contentDescription = null,
                                                tint = stripAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = qcChecklist.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = stripAccent,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = AirkeyIcons.Close,
                                                contentDescription = "收起质控",
                                                tint = cs.onSurfaceVariant,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .clickable { activeAuxPanel = null }
                                            )
                                        }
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
                            null -> Unit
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

                // 2.28 未填占位符（___ / 【待核对】）快捷定位条（无外描边）
                if (placeholderRanges.isNotEmpty() && !editorLocked) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            jumpToNextPlaceholder()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Caution.copy(alpha = 0.13f)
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

                // 2.29 单块已挂载现场照片缩略图条（单层无边框）
                if (attachedImages.isNotEmpty() && onOpenInboxOrVision != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            AttachedReportImagesStrip(
                                images = attachedImages,
                                accent = ExpressiveAccents.Teal,
                                hintText = "已挂 ${attachedImages.size} 张照片 · 点 AI 将带图生成",
                                onRemove = onRemoveAttachedImage,
                                onAddMore = onOpenInboxOrVision
                            )
                        }
                    }
                }

                // 2.3 宽敞无框单层正文画布（仅聚焦弹键盘时亮主色细边）
                val minBoxHeight = if (imeVisible) 210.dp else 290.dp
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLowest,
                    border = if (imeVisible) BorderStroke(1.2.dp, cs.primary.copy(alpha = 0.45f)) else null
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

            // 3. 底部功能区（复制/清空已收进顶栏 ⋮，底栏大幅瘦身）
            if (outputProgress.active) {
                ActiveSendingProgressCard(
                    outputProgress = outputProgress,
                    onTogglePause = onTogglePause,
                    onEmergencyStop = onEmergencyStop
                )
            } else if (imeVisible) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                if (attachedImages.isEmpty()) "照片" else "照片(${attachedImages.size})"
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenInboxOrVision()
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
                        CompactIconTextPill(
                            icon = AirkeyIcons.Keyboard,
                            label = if (toolsExpanded) "收起" else "微键"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            toolsExpanded = !toolsExpanded
                        }
                    }
                    AnimatedVisibility(visible = toolsExpanded) {
                        EditorMicroKeysAndPhrasesTray(
                            isMacShortcut = isMacShortcut,
                            enabled = !editorLocked,
                            phrases = phrases,
                            onSendQuickKey = onSendQuickKey,
                            onSendQuickMod = onSendQuickMod,
                            onInsertPhrase = { phrase ->
                                val src = textValue.text
                                val s = textValue.selection.start.coerceIn(0, src.length)
                                val e = textValue.selection.end.coerceIn(0, src.length)
                                val from = minOf(s, e)
                                val to = maxOf(s, e)
                                val merged = src.substring(0, from) + phrase + src.substring(to)
                                onTextValueChange(TextFieldValue(merged, TextRange(from + phrase.length)))
                            },
                            onLongPressPhrase = onLongPressPhrase,
                            onAddPhrase = onAddPhrase
                        )
                    }
                }
            } else {
                // 键盘收起：轻量单行工具 + 翻块/连发无框轻行（3 行胶囊墙缩为极简 2 行）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            if (attachedImages.isEmpty()) "附照片" else "照片(${attachedImages.size})"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenInboxOrVision()
                        }
                    }
                    CompactIconTextPill(
                        icon = AirkeyIcons.Keyboard,
                        label = if (toolsExpanded) "收起微键 ▴" else "微键/常用语 ▾"
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        toolsExpanded = !toolsExpanded
                    }
                    if (onToggleAutoAdvance != null && (onNavigatePrev != null || onNavigateNext != null) && !aiPolishing) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoAdvance()
                            },
                            shape = CircleShape,
                            color = if (autoAdvanceAfterSend) ExpressiveAccents.Teal else cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = if (autoAdvanceAfterSend) "连发开" else "连发 ▸",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (autoAdvanceAfterSend) cs.onPrimary else cs.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = toolsExpanded) {
                    EditorMicroKeysAndPhrasesTray(
                        isMacShortcut = isMacShortcut,
                        enabled = !editorLocked,
                        phrases = phrases,
                        onSendQuickKey = onSendQuickKey,
                        onSendQuickMod = onSendQuickMod,
                        onInsertPhrase = { phrase ->
                            val src = textValue.text
                            val s = textValue.selection.start.coerceIn(0, src.length)
                            val e = textValue.selection.end.coerceIn(0, src.length)
                            val from = minOf(s, e)
                            val to = maxOf(s, e)
                            val merged = src.substring(0, from) + phrase + src.substring(to)
                            onTextValueChange(TextFieldValue(merged, TextRange(from + phrase.length)))
                        },
                        onLongPressPhrase = onLongPressPhrase,
                        onAddPhrase = onAddPhrase
                    )
                }

                // 无框极简连续翻块条（纯文字轻点，消除多余胶囊框）
                if ((onNavigatePrev != null || onNavigateNext != null) && !aiPolishing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasPrev = onNavigatePrev != null && !prevBlockTitle.isNullOrBlank()
                        Text(
                            text = if (hasPrev) "‹ ${prevBlockTitle!!.take(7)}" else "‹ 首块",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (hasPrev) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (hasPrev) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.35f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = hasPrev) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigatePrev?.invoke()
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        if (!blockPositionLabel.isNullOrBlank()) {
                            Text(
                                text = blockPositionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                        val hasNext = onNavigateNext != null && !nextBlockTitle.isNullOrBlank()
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = if (hasNext) "${nextBlockTitle!!.take(7)} ›" else "末块 ›",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (hasNext) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (hasNext) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.35f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = hasNext) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigateNext?.invoke()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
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
private fun EditorAuxPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    enabled: Boolean = true,
    showChevron: Boolean = false,
    expanded: Boolean = false,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val fgColor = if (selected) accent else cs.onSurfaceVariant
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.14f) else cs.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showChevron) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = if (expanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorMicroKeysAndPhrasesTray(
    isMacShortcut: Boolean,
    enabled: Boolean,
    phrases: List<String>,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onInsertPhrase: (String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorMicroKey("回车", AirkeyIcons.KeyboardReturn, enabled) {
                onSendQuickKey("ENTER", "回车")
            }
            EditorMicroKey("退格", AirkeyIcons.Backspace, enabled) {
                onSendQuickKey("BACKSPACE", "退格")
            }
            EditorMicroKey("Tab", AirkeyIcons.KeyboardTab, enabled) {
                onSendQuickKey("TAB", "Tab")
            }
            EditorMicroKey(if (isMacShortcut) "⌘Z 撤销" else "撤销", AirkeyIcons.Undo, enabled) {
                onSendQuickMod(if (isMacShortcut) "GUI+z" else "CTRL+z", if (isMacShortcut) "⌘Z 撤销" else "Ctrl+Z 撤销")
            }
            EditorMicroKey(if (isMacShortcut) "⌘A 全选" else "全选", AirkeyIcons.SelectAll, enabled) {
                onSendQuickMod(if (isMacShortcut) "GUI+a" else "CTRL+a", if (isMacShortcut) "⌘A 全选" else "Ctrl+A 全选")
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            phrases.forEachIndexed { idx, phrase ->
                val label = if (phrase.length > 10) phrase.take(10) + "…" else phrase
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .combinedClickable(
                            enabled = enabled,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onInsertPhrase(phrase)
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
                    .clickable(enabled = enabled) { onAddPhrase() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(AirkeyIcons.Add, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(2.dp))
                Text("常用语", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onPrimaryContainer)
            }
        }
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
