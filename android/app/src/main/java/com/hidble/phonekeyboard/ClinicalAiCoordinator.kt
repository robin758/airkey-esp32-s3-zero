package com.hidble.phonekeyboard

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.hidble.phonekeyboard.clinical.AdmissionTargetBlock
import com.hidble.phonekeyboard.clinical.AiPolishClient
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.AiSceneModes
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.ClinicalQualityGuard
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.CourseTargetBlock
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.ExternalAiApp
import com.hidble.phonekeyboard.clinical.ExternalAiDispatchChoice
import com.hidble.phonekeyboard.clinical.ExternalAiLaunchResult
import com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper
import com.hidble.phonekeyboard.clinical.ExternalAiRelayPersistence
import com.hidble.phonekeyboard.clinical.ExternalAiRelayTarget
import com.hidble.phonekeyboard.clinical.ExternalAiReturnPreview
import com.hidble.phonekeyboard.clinical.PendingExternalAiRelay
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch

/** 临床收件箱/拍照/识图快捷采集目标描述（记住从哪个位置发起，回程一步精准追加） */
data class ClinicalIntakeTarget(
    val patientId: String,
    val targetKind: String, // "admission_capture" | "block" | "course_labs"
    val blockId: String = "",
    val courseGroupId: String = "",
    val label: String = ""
)

/**
 * 临床 AI 与外部 AI 接力编排协调器（从 LiteWorkspaceViewModel 独立拆出）：
 * - 统一管理单块润色、入院大框拆块（支持覆盖清空转阴块）、首程生成、日常病程 3 块拆填、评估/沟通自动生成；
 * - 统一管理手机 AI 接力与多图/拍照识图回填（含临床目标精准追加与离线持久化恢复）；
 * - 严格按 (patientId, scopeTag) 互斥与隔离报错，采用增量 BatchUndoPatch 保护手改病历。
 */
internal class ClinicalAiCoordinator(
    private val scope: CoroutineScope,
    private val getQuickText: () -> TextFieldValue,
    private val setQuickText: (TextFieldValue) -> Unit,
    private val flushPendingDrafts: () -> Unit,
    private val onEmitToast: (String, Boolean) -> Unit,
    private val onOpenAiSettings: (cachedModels: List<String>, sceneId: String?) -> Unit,
    private val onSwitchToInputTab: () -> Unit
) {
    private var relayAppContext: Context? = null

    // 外部 AI 接力 & 识图状态
    var pendingVisionAiRelayImages by mutableStateOf<List<ReceivedClipboardItem>?>(null)
    var pendingVisionIntakeTarget by mutableStateOf<ClinicalIntakeTarget?>(null)
    var pendingExternalAiPickerRequest by mutableStateOf<PendingExternalAiPickerRequest?>(null)
    var pendingExternalAiRelay by mutableStateOf<PendingExternalAiRelay?>(null)
        private set
    var pendingExternalAiReturn by mutableStateOf<ExternalAiReturnPreview?>(null)
    var incomingStandaloneShareText by mutableStateOf<String?>(null)
    var pendingAiFillConfirm by mutableStateOf<PendingAiFillConfirm?>(null)

    // 单块/极简润色状态
    var aiPolishing by mutableStateOf(false)
        private set
    private var aiPolishTargetPatientId: String? = null
    var aiPolishErrorScope by mutableStateOf<String?>(null)
        private set
    var aiPolishErrorMessage by mutableStateOf<String?>(null)
        private set
    var preAiBackup by mutableStateOf<Pair<Pair<String, String>, String>?>(null)
    var preQuickAiBackup by mutableStateOf<String?>(null)
    var blockExternalSyncEvent by mutableStateOf(BlockExternalSyncEvent())
        private set

    // 批量 AI（入院拆块 / 首程生成 / 日常病程 3 块拆填 / 评估沟通）状态
    var aiBatchBusyScope by mutableStateOf<BatchAiScope?>(null)
        private set
    var aiBatchErrorScope by mutableStateOf<BatchAiScope?>(null)
        private set
    var aiBatchErrorMessage by mutableStateOf<String?>(null)
        private set
    var batchUndoPatch by mutableStateOf<BatchUndoPatch?>(null)
        private set

    // AI 设置页测试与模型拉取状态
    var aiTestingConnection by mutableStateOf(false)
        private set
    var aiTestStatus by mutableStateOf<Pair<Boolean, String>?>(null)
    var aiFetchingModels by mutableStateOf(false)
        private set
    var aiModelsFetchStatus by mutableStateOf<Pair<Boolean, String>?>(null)
    var aiFetchedModels by mutableStateOf<List<String>>(emptyList())

    private var aiPolishJob: Job? = null
    private var aiBatchJob: Job? = null
    private var aiTestJob: Job? = null
    private var aiFetchModelsJob: Job? = null

    val hasActiveOverlay: Boolean
        get() = pendingVisionAiRelayImages != null ||
            pendingAiFillConfirm != null ||
            pendingExternalAiPickerRequest != null ||
            pendingExternalAiReturn != null ||
            incomingStandaloneShareText != null

    private fun updatePendingExternalAiRelay(context: Context?, next: PendingExternalAiRelay?) {
        val app = context?.applicationContext ?: relayAppContext
        if (app != null) relayAppContext = app
        pendingExternalAiRelay = next
        if (app != null) {
            if (next != null) ExternalAiRelayPersistence.save(app, next)
            else ExternalAiRelayPersistence.clear(app)
        }
    }

    fun restorePersistedExternalAiRelay(context: Context) {
        val app = context.applicationContext
        relayAppContext = app
        if (pendingExternalAiRelay == null) {
            val restored = ExternalAiRelayPersistence.loadValid(app)
            if (restored != null) {
                pendingExternalAiRelay = restored
            }
        }
    }

    fun pruneExpiredExternalAiRelay(nowMs: Long = System.currentTimeMillis()): Boolean {
        val relay = pendingExternalAiRelay ?: return false
        if (nowMs - relay.createdAtMs > ExternalAiRelayHelper.AUTO_DETECT_MAX_AGE_MS) {
            cancelPendingExternalAiRelay()
            return true
        }
        return false
    }

    fun emitBlockExternalSync(patientId: String, updatedBlocks: Map<String, String>) {
        if (updatedBlocks.isEmpty()) return
        blockExternalSyncEvent = BlockExternalSyncEvent(
            version = blockExternalSyncEvent.version + 1L,
            patientId = patientId,
            updatedBlocks = updatedBlocks
        )
    }

    fun emitBlockExternalSyncFromStore(patientId: String, blockIds: Collection<String>) {
        if (blockIds.isEmpty()) return
        val patient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId } ?: return
        val idSet = blockIds.toSet()
        val updated = LinkedHashMap<String, String>(idSet.size)
        patient.blocks.forEach { blk ->
            if (blk.id in idSet) updated[blk.id] = blk.content
        }
        emitBlockExternalSync(patientId, updated)
    }

    fun quickAiError(): String? = if (aiPolishErrorScope == "quick") aiPolishErrorMessage else null

    fun blockAiError(patientId: String, blockId: String): String? =
        if (aiPolishErrorScope == "$patientId:$blockId") aiPolishErrorMessage else null

    fun isPatientAiBusy(patientId: String): Boolean =
        (aiPolishing && aiPolishTargetPatientId == patientId) ||
            aiBatchBusyScope?.patientId == patientId

    fun dismissAiPolishError() {
        aiPolishErrorScope = null
        aiPolishErrorMessage = null
    }

    fun dismissBatchAiError() {
        aiBatchErrorScope = null
        aiBatchErrorMessage = null
    }

    fun cancelSettingsJobs() {
        aiTestJob?.cancel()
        aiFetchModelsJob?.cancel()
        aiTestingConnection = false
        aiFetchingModels = false
    }

    fun onManualQuickTextEdited() {
        preQuickAiBackup = null
    }

    fun onManualBlockContentEdited(patientId: String, blockId: String) {
        if (preAiBackup?.first == (patientId to blockId)) {
            preAiBackup = null
        }
        invalidateOverlappingBatchUndo(patientId, blockId)
    }

    fun onBlocksRemoved(patientId: String, removedBlockIds: Set<String>) {
        if (preAiBackup?.first?.first == patientId && preAiBackup?.first?.second in removedBlockIds) {
            preAiBackup = null
        }
        val patch = batchUndoPatch
        if (patch != null && patch.patientId == patientId &&
            removedBlockIds.any { it in patch.previousContents || it in patch.addedBlockIds }
        ) {
            batchUndoPatch = null
        }
        val activeRelayTarget = pendingExternalAiRelay?.target
        when {
            activeRelayTarget is ExternalAiRelayTarget.SingleBlock &&
                activeRelayTarget.patientId == patientId &&
                activeRelayTarget.blockId in removedBlockIds -> cancelPendingExternalAiRelay()
            activeRelayTarget is ExternalAiRelayTarget.FirstCourseGenerate &&
                activeRelayTarget.patientId == patientId -> {
                val stillHas = PatientNotesStore.state.value.patients
                    .firstOrNull { it.id == patientId }
                    ?.blocks?.any { it.courseGroupId == activeRelayTarget.groupId } == true
                if (!stillHas) cancelPendingExternalAiRelay()
            }
            activeRelayTarget is ExternalAiRelayTarget.DailyCourseSplit &&
                activeRelayTarget.patientId == patientId -> {
                val stillHas = PatientNotesStore.state.value.patients
                    .firstOrNull { it.id == patientId }
                    ?.blocks?.any { it.courseGroupId == activeRelayTarget.groupId } == true
                if (!stillHas) cancelPendingExternalAiRelay()
            }
        }
    }

    fun onPatientRemoved(patientId: String) {
        if (preAiBackup?.first?.first == patientId) preAiBackup = null
        if (batchUndoPatch?.patientId == patientId) batchUndoPatch = null
        if (aiBatchErrorScope?.patientId == patientId) dismissBatchAiError()
        if (aiBatchBusyScope?.patientId == patientId) cancelBatchAi()
        if (relayBelongsToPatient(pendingExternalAiRelay?.target, patientId)) {
            cancelPendingExternalAiRelay()
        }
    }

    fun onAllPatientsCleared() {
        preAiBackup = null
        batchUndoPatch = null
        dismissBatchAiError()
        cancelBatchAi()
        if (pendingExternalAiRelay?.target !is ExternalAiRelayTarget.QuickInput) {
            cancelPendingExternalAiRelay()
        }
    }

    private fun relayBelongsToPatient(target: ExternalAiRelayTarget?, patientId: String): Boolean = when (target) {
        is ExternalAiRelayTarget.SingleBlock -> target.patientId == patientId
        is ExternalAiRelayTarget.AdmissionSplit -> target.patientId == patientId
        is ExternalAiRelayTarget.FirstCourseGenerate -> target.patientId == patientId
        is ExternalAiRelayTarget.DailyCourseSplit -> target.patientId == patientId
        is ExternalAiRelayTarget.VisionExtract -> target.preferredPatientId == patientId
        is ExternalAiRelayTarget.QuickInput, null -> false
    }

    private fun invalidateOverlappingBatchUndo(patientId: String, blockId: String) {
        val patch = batchUndoPatch ?: return
        if (patch.patientId == patientId &&
            (blockId in patch.previousContents || blockId in patch.addedBlockIds)
        ) {
            batchUndoPatch = null
        }
    }

    fun applyConflictAiBlockResult(
        context: Context,
        conflict: PendingAiFillConfirm.BlockConflict,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val app = context.applicationContext
        val latest = PatientNotesStore.state.value.patients
            .firstOrNull { it.id == conflict.patientId }
            ?.blocks?.firstOrNull { it.id == conflict.blockId }
        if (latest == null) {
            onToast("目标信息块已不存在，已取消替换", false)
            return
        }
        val realBefore = latest.content
        if (conflict.batchScopeTag != null) {
            batchUndoPatch = BatchUndoPatch(
                patientId = conflict.patientId,
                scopeTag = conflict.batchScopeTag,
                previousContents = mapOf(conflict.blockId to realBefore)
            )
        } else {
            preAiBackup = (conflict.patientId to conflict.blockId) to realBefore
        }
        PatientNotesStore.updateBlock(
            context = app,
            patientId = conflict.patientId,
            blockId = conflict.blockId,
            content = conflict.aiResult
        )
        emitBlockExternalSync(conflict.patientId, mapOf(conflict.blockId to conflict.aiResult))
        onToast("已采用 AI 结果（支持一键撤销恢复手改）", false)
    }

    // ==================== 外部 AI 接力 & 识图回填 ====================

    private fun routeExternalAiRequest(
        context: Context,
        cfg: AiPolishConfig,
        request: PendingExternalAiPickerRequest,
        forcePicker: Boolean,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (forcePicker || cfg.externalAiApp == ExternalAiApp.ASK_EVERY_TIME) {
            pendingExternalAiPickerRequest = request
        } else {
            dispatchExternalAiRelay(
                context = context,
                app = cfg.externalAiApp,
                request = request,
                copyOnly = false,
                onToast = onToast
            )
        }
    }

    fun handleExternalAiPickerChoice(
        context: Context,
        choice: ExternalAiDispatchChoice,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val request = pendingExternalAiPickerRequest ?: return
        pendingExternalAiPickerRequest = null
        when (choice) {
            ExternalAiDispatchChoice.UseConfiguredApi -> {
                val apiAction = request.apiFallbackAction
                if (apiAction != null) {
                    apiAction.invoke()
                } else {
                    val cfg = AiPolishStore.current(context.applicationContext)
                    onOpenAiSettings(cfg.cachedModels, null)
                    onToast("请先在 AI 配置中填入 API Key", false)
                }
            }

            is ExternalAiDispatchChoice.UseExternalApp -> {
                dispatchExternalAiRelay(
                    context = context,
                    app = choice.app,
                    request = request,
                    copyOnly = false,
                    onToast = onToast
                )
            }

            ExternalAiDispatchChoice.CopyPromptOnly -> {
                dispatchExternalAiRelay(
                    context = context,
                    app = ExternalAiApp.SYSTEM_SHARE,
                    request = request,
                    copyOnly = true,
                    onToast = onToast
                )
            }
        }
    }

    private fun dispatchExternalAiRelay(
        context: Context,
        app: ExternalAiApp,
        request: PendingExternalAiPickerRequest,
        copyOnly: Boolean,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val cfg = AiPolishStore.current(context.applicationContext)
        val validImages = request.attachedImages.filter { it.isImage }
        val relay = PendingExternalAiRelay(
            targetApp = app,
            targetAppLabel = if (copyOnly) "外部 AI" else app.label,
            sceneLabel = request.sceneLabel,
            promptText = request.promptText,
            promptFingerprint = ExternalAiRelayHelper.computeTextFingerprint(request.promptText),
            expectJsonBlocks = request.expectJsonBlocks,
            target = request.target,
            attachedImageIds = validImages.map { it.id }
        )
        val launchRes = if (validImages.isNotEmpty()) {
            ExternalAiRelayHelper.launchExternalAppWithImages(
                context = context,
                app = app,
                imageItems = validImages,
                promptText = request.promptText,
                copyOnly = copyOnly
            )
        } else {
            ExternalAiRelayHelper.launchExternalApp(
                context = context,
                app = app,
                promptText = request.promptText,
                preferShareIntent = cfg.preferShareIntentForRelay,
                copyOnly = copyOnly
            )
        }
        val imgTip = if (validImages.isNotEmpty()) "（含 ${validImages.size} 张报告图）" else ""
        when (launchRes) {
            is ExternalAiLaunchResult.ClipboardFailed -> {
                onToast(launchRes.reason, true)
                return
            }

            is ExternalAiLaunchResult.LaunchedViaShare -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                val doneVerb = if (request.expectJsonBlocks) "自动拆填" else "自动回填"
                onToast(
                    if (validImages.isNotEmpty()) {
                        "已附带 ${validImages.size} 张图并复制提示词发往 ${launchRes.appLabel}；若框内无字直接粘贴即可，生成后复制切回即$doneVerb"
                    } else {
                        "已复制并发送至 ${launchRes.appLabel}，生成后点「复制」或「分享回 Airkey」"
                    },
                    true
                )
            }

            is ExternalAiLaunchResult.LaunchedViaAppMain -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                onToast("提示词$imgTip 已复制并打开 ${launchRes.appLabel}，粘贴发送后复制回复切回即可", true)
            }

            is ExternalAiLaunchResult.OpenedSystemChooser -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                val msg = if (launchRes.fallbackFromAppLabel != null) {
                    "未检测到本机安装 ${launchRes.fallbackFromAppLabel}，已复制提示词$imgTip 并打开系统分享"
                } else {
                    "提示词$imgTip 已复制，请选择 AI App 发送，生成后复制或分享回 Airkey"
                }
                onToast(msg, true)
            }

            ExternalAiLaunchResult.CopiedOnly -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                onToast("提示词$imgTip 已复制（${request.promptText.length} 字），粘贴到任意 AI App 后复制回复切回即可", true)
            }
        }
    }

    fun tryAutoDetectExternalAiClipboardReply(clipboardText: String) {
        if (pendingExternalAiReturn != null) return
        if (pruneExpiredExternalAiRelay()) return
        val relay = pendingExternalAiRelay ?: return
        val fp = ExternalAiRelayHelper.computeTextFingerprint(clipboardText)
        if (fp == PcClipboardStore.lastAutoCopiedFingerprint) return
        if (!ExternalAiRelayHelper.shouldAutoPromptClipboardReply(relay, clipboardText)) return
        pendingExternalAiReturn = ExternalAiRelayHelper.buildReturnPreview(
            relay = relay,
            rawReply = clipboardText,
            sourceLabel = "剪贴板"
        )
    }

    fun openExternalAiReturnFromClipboard(
        clipboardText: String,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val relay = pendingExternalAiRelay ?: return
        val trimmed = clipboardText.trim()
        if (trimmed.isEmpty()) {
            onToast("手机剪贴板为空，请先在 ${relay.targetAppLabel} 中复制 AI 回复", false)
            return
        }
        if (ExternalAiRelayHelper.computeTextFingerprint(trimmed) == relay.promptFingerprint) {
            onToast("剪贴板里仍是刚发出的提示词，请先在 ${relay.targetAppLabel} 复制 AI 生成的回复", true)
            return
        }
        pendingExternalAiReturn = ExternalAiRelayHelper.buildReturnPreview(
            relay = relay,
            rawReply = trimmed,
            sourceLabel = "剪贴板"
        )
    }

    fun receiveSharedTextFromExternalApp(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        val relay = pendingExternalAiRelay
        if (relay != null) {
            pendingExternalAiReturn = ExternalAiRelayHelper.buildReturnPreview(
                relay = relay,
                rawReply = trimmed,
                sourceLabel = "系统分享"
            )
        } else {
            incomingStandaloneShareText = trimmed
        }
    }

    fun launchVisionAiRelay(
        context: Context,
        imageItems: List<ReceivedClipboardItem>,
        app: ExternalAiApp,
        promptText: String,
        copyOnly: Boolean = false,
        intakeTarget: ClinicalIntakeTarget? = pendingVisionIntakeTarget,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val validImages = imageItems.filter { it.isImage }
        if (validImages.isEmpty()) {
            onToast("请先选择至少一张图片", false)
            return
        }
        val cleanPrompt = promptText.trim()
        val effectivePrompt = cleanPrompt.ifEmpty {
            "请精准提取图片中的全部文字与关键信息，直接输出纯文本结果。"
        }
        val result = ExternalAiRelayHelper.launchExternalAppWithImages(
            context = context,
            app = app,
            imageItems = validImages,
            promptText = effectivePrompt,
            copyOnly = copyOnly
        )
        if (result is ExternalAiLaunchResult.ClipboardFailed) {
            onToast(result.reason, true)
            return
        }
        val appLabel = when (result) {
            is ExternalAiLaunchResult.LaunchedViaShare -> result.appLabel
            is ExternalAiLaunchResult.LaunchedViaAppMain -> result.appLabel
            is ExternalAiLaunchResult.OpenedSystemChooser -> "外部 AI App"
            ExternalAiLaunchResult.CopiedOnly -> "外部 AI App"
            is ExternalAiLaunchResult.ClipboardFailed -> app.label
        }
        val count = validImages.size
        val targetSuffix = intakeTarget?.label?.takeIf { it.isNotBlank() }?.let { " → $it" }.orEmpty()
        val relay = PendingExternalAiRelay(
            targetApp = app,
            targetAppLabel = appLabel,
            sceneLabel = (if (count == 1) "识图提取（1 张图）" else "多图识图提取（${count} 张图）") + targetSuffix,
            promptText = effectivePrompt,
            promptFingerprint = ExternalAiRelayHelper.computeTextFingerprint(effectivePrompt),
            expectJsonBlocks = false,
            target = ExternalAiRelayTarget.VisionExtract(
                imageCount = count,
                imageIds = validImages.map { it.id },
                preferredPatientId = intakeTarget?.patientId.orEmpty(),
                preferredBlockId = intakeTarget?.blockId.orEmpty(),
                preferredTargetKind = intakeTarget?.targetKind.orEmpty(),
                preferredTargetLabel = intakeTarget?.label.orEmpty()
            )
        )
        updatePendingExternalAiRelay(context, relay)
        pendingExternalAiReturn = null
        pendingVisionAiRelayImages = null
        pendingVisionIntakeTarget = null

        val imgLabel = if (count == 1) "1 张图片" else "$count 张图片"
        val tip = when (result) {
            is ExternalAiLaunchResult.LaunchedViaShare ->
                "提示词已复制并附带 $imgLabel 发往 ${result.appLabel}；若输入框无文字直接粘贴即可，复制 AI 回复切回即自动回填"
            is ExternalAiLaunchResult.LaunchedViaAppMain ->
                "提示词已复制并打开 ${result.appLabel}；发送图片后复制回复切回即自动回填"
            is ExternalAiLaunchResult.OpenedSystemChooser ->
                if (result.fallbackFromAppLabel != null) {
                    "已打开系统分享（附带 $imgLabel，提示词已复制）；在目标 AI 回复后复制切回即自动回填"
                } else {
                    "请选择要接收 $imgLabel 的 AI App（提示词已复制），复制 AI 回复切回即自动回填"
                }
            ExternalAiLaunchResult.CopiedOnly ->
                "识图提示词已复制；切到 AI App 发送图片并复制回复，切回 Airkey 即自动弹出回填"
            is ExternalAiLaunchResult.ClipboardFailed -> result.reason
        }
        onToast(tip, true)
    }

    fun relaunchPendingExternalAiRelay(
        context: Context,
        overrideApp: ExternalAiApp? = null,
        copyOnly: Boolean = false,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val relay = pendingExternalAiRelay ?: return
        val targetApp = overrideApp ?: relay.targetApp
        val visionTarget = relay.target as? ExternalAiRelayTarget.VisionExtract
        if (visionTarget != null && visionTarget.imageIds.isNotEmpty()) {
            val imgs = visionTarget.imageIds.mapNotNull { PcClipboardStore.findById(it) }.filter { it.isImage }
            if (imgs.isNotEmpty()) {
                val restoredIntake = if (visionTarget.preferredPatientId.isNotBlank() && visionTarget.preferredTargetKind.isNotBlank()) {
                    ClinicalIntakeTarget(
                        patientId = visionTarget.preferredPatientId,
                        targetKind = visionTarget.preferredTargetKind,
                        blockId = visionTarget.preferredBlockId,
                        label = visionTarget.preferredTargetLabel
                    )
                } else null
                launchVisionAiRelay(
                    context = context,
                    imageItems = imgs,
                    app = targetApp,
                    promptText = relay.promptText,
                    copyOnly = copyOnly,
                    intakeTarget = restoredIntake,
                    onToast = onToast
                )
                return
            }
        }
        val restoredAttached = if (relay.attachedImageIds.isNotEmpty()) {
            relay.attachedImageIds.mapNotNull { PcClipboardStore.findById(it) }.filter { it.isImage }
        } else emptyList()
        val request = PendingExternalAiPickerRequest(
            sceneLabel = relay.sceneLabel,
            promptText = relay.promptText,
            expectJsonBlocks = relay.expectJsonBlocks,
            target = relay.target,
            apiFallbackAction = null,
            attachedImages = restoredAttached
        )
        dispatchExternalAiRelay(
            context = context,
            app = targetApp,
            request = request,
            copyOnly = copyOnly,
            onToast = onToast
        )
    }

    fun dismissExternalAiReturn(rememberClipAsDismissed: Boolean = true) {
        val preview = pendingExternalAiReturn
        if (rememberClipAsDismissed && preview != null) {
            val updated = pendingExternalAiRelay?.copy(
                dismissedClipFingerprint = preview.replyFingerprint
            )
            updatePendingExternalAiRelay(null, updated)
        }
        pendingExternalAiReturn = null
    }

    fun cancelPendingExternalAiRelay() {
        updatePendingExternalAiRelay(null, null)
        pendingExternalAiReturn = null
    }

    fun applyIncomingSharedTextToBlock(
        context: Context,
        patientId: String,
        blockId: String,
        cleanedText: String,
        append: Boolean,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        flushPendingDrafts()
        val text = cleanedText.trim()
        if (text.isEmpty()) return
        val block = PatientNotesStore.state.value.patients
            .firstOrNull { it.id == patientId }
            ?.blocks?.firstOrNull { it.id == blockId }
        if (block == null) {
            onToast("目标信息块已不存在", false)
            return
        }
        preAiBackup = (patientId to blockId) to block.content
        invalidateOverlappingBatchUndo(patientId, blockId)
        val nextContent = if (append && block.content.isNotBlank()) {
            "${block.content.trimEnd()}\n\n$text"
        } else {
            text
        }
        PatientNotesStore.updateBlock(
            context = context.applicationContext,
            patientId = patientId,
            blockId = blockId,
            content = nextContent
        )
        emitBlockExternalSync(patientId, mapOf(blockId to nextContent))
        onToast(
            if (append) "已追加到「${block.title}」（支持一键撤销）"
            else "已回填到「${block.title}」（支持一键撤销）",
            false
        )
    }

    /** 将识图结果精准追加到临床目标（入院采集框 / 指定分块 / 当前患者辅助检查） */
    fun applyVisionTextToClinicalDestination(
        context: Context,
        destinationKind: String,
        text: String,
        preferredPatientId: String = "",
        preferredBlockId: String = "",
        onToast: (String, Boolean) -> Unit = onEmitToast
    ): Boolean {
        flushPendingDrafts()
        val clean = text.trim()
        if (clean.isEmpty()) {
            onToast("提取内容为空，请重新复制或编辑", false)
            return false
        }
        val app = context.applicationContext
        val state = PatientNotesStore.state.value
        val patient = state.patients.firstOrNull { it.id == preferredPatientId } ?: state.activePatient
        if (patient == null) {
            onToast("当前没有活跃患者档案，请先新建患者", true)
            return false
        }
        when (destinationKind) {
            "admission_capture" -> {
                PatientNotesStore.appendToAdmissionCapture(app, patient.id, clean)
                cancelPendingExternalAiRelay()
                onSwitchToInputTab()
                onToast("已追加到「${patient.displayTitle}」入院统一采集框（${clean.length} 字）", false)
                return true
            }
            "block", "course_labs" -> {
                val targetBlock = patient.blocks.firstOrNull { it.id == preferredBlockId }
                if (targetBlock != null) {
                    preAiBackup = (patient.id to targetBlock.id) to targetBlock.content
                    invalidateOverlappingBatchUndo(patient.id, targetBlock.id)
                    val merged = PatientNotesStore.appendToBlock(app, patient.id, targetBlock.id, clean)
                    if (merged != null) {
                        emitBlockExternalSync(patient.id, mapOf(targetBlock.id to merged))
                    }
                    cancelPendingExternalAiRelay()
                    onToast("已追加到「${targetBlock.title}」（${clean.length} 字，支持一键撤销）", false)
                    return true
                }
                // 回退到该患者入院辅助检查块或新建
                val admLabs = patient.blocks.firstOrNull {
                    it.stage == RecordStage.ADMISSION && (it.sectionKey == SectionKeys.LABS || it.title.contains("检查"))
                }
                if (admLabs != null) {
                    preAiBackup = (patient.id to admLabs.id) to admLabs.content
                    val merged = PatientNotesStore.appendToBlock(app, patient.id, admLabs.id, clean)
                    if (merged != null) emitBlockExternalSync(patient.id, mapOf(admLabs.id to merged))
                    cancelPendingExternalAiRelay()
                    onToast("原分块已变更，已追加到「${admLabs.title}」", false)
                    return true
                }
                return false
            }
            "admission_labs" -> {
                val admLabs = patient.blocks.firstOrNull {
                    it.stage == RecordStage.ADMISSION && (it.sectionKey == SectionKeys.LABS || it.title.contains("检查"))
                }
                if (admLabs != null) {
                    preAiBackup = (patient.id to admLabs.id) to admLabs.content
                    val merged = PatientNotesStore.appendToBlock(app, patient.id, admLabs.id, clean)
                    if (merged != null) emitBlockExternalSync(patient.id, mapOf(admLabs.id to merged))
                    cancelPendingExternalAiRelay()
                    onSwitchToInputTab()
                    onToast("已追加到「${admLabs.title}」（${clean.length} 字）", false)
                    return true
                }
                val created = PatientNotesStore.addBlock(
                    context = app,
                    patientId = patient.id,
                    title = "实验室及器械检查",
                    initialContent = clean,
                    stage = RecordStage.ADMISSION,
                    sectionKey = SectionKeys.LABS
                )
                emitBlockExternalSync(patient.id, mapOf(created.id to clean))
                cancelPendingExternalAiRelay()
                onSwitchToInputTab()
                onToast("已写入「${patient.displayTitle}」实验室及器械检查（${clean.length} 字）", false)
                return true
            }
            else -> return false
        }
    }

    fun applyExternalAiReturn(
        context: Context,
        editedPlainText: String,
        overwriteExistingOverride: Boolean? = null,
        minimalMode: Boolean = true,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        flushPendingDrafts()
        val preview = pendingExternalAiReturn ?: return
        val relay = preview.relay
        val app = context.applicationContext
        when (val target = relay.target) {
            is ExternalAiRelayTarget.QuickInput -> {
                val finalText = editedPlainText.trim()
                if (finalText.isEmpty()) {
                    onToast("回填内容为空，请重新复制或编辑", false)
                    return
                }
                preQuickAiBackup = getQuickText().text.ifBlank { target.backupText }
                setQuickText(TextFieldValue(finalText, TextRange(finalText.length)))
                cancelPendingExternalAiRelay()
                onToast("已回填 ${relay.targetAppLabel} 结果，可核对后发送到电脑", false)
            }

            is ExternalAiRelayTarget.VisionExtract -> {
                val finalText = editedPlainText.trim()
                if (finalText.isEmpty()) {
                    onToast("提取内容为空，请重新复制或编辑", false)
                    return
                }
                // 若从临床目标发起，优先精准追加到原目标；否则临床模式下默认写入当前患者入院采集框/辅助检查
                if (!minimalMode && target.preferredTargetKind.isNotBlank()) {
                    val ok = applyVisionTextToClinicalDestination(
                        context = app,
                        destinationKind = target.preferredTargetKind,
                        text = finalText,
                        preferredPatientId = target.preferredPatientId,
                        preferredBlockId = target.preferredBlockId,
                        onToast = onToast
                    )
                    if (ok) return
                }
                if (!minimalMode) {
                    val ok = applyVisionTextToClinicalDestination(
                        context = app,
                        destinationKind = "admission_capture",
                        text = finalText,
                        onToast = onToast
                    )
                    if (ok) return
                }
                preQuickAiBackup = getQuickText().text
                setQuickText(TextFieldValue(finalText, TextRange(finalText.length)))
                onSwitchToInputTab()
                cancelPendingExternalAiRelay()
                onToast("已将识图结果填入输入框（${finalText.length} 字），可直接发送到电脑", false)
            }

            is ExternalAiRelayTarget.SingleBlock -> {
                val finalText = editedPlainText.trim()
                if (finalText.isEmpty()) {
                    onToast("回填内容为空，请重新复制或编辑", false)
                    return
                }
                val latestBlock = PatientNotesStore.state.value.patients
                    .firstOrNull { it.id == target.patientId }
                    ?.blocks?.firstOrNull { it.id == target.blockId }
                if (latestBlock == null) {
                    cancelPendingExternalAiRelay()
                    onToast("目标信息块已不存在，已取消回填", false)
                    return
                }
                if (target.startedUpdatedAtMs >= 0L &&
                    latestBlock.updatedAtMs != target.startedUpdatedAtMs &&
                    latestBlock.content != target.originalDraft
                ) {
                    cancelPendingExternalAiRelay()
                    pendingAiFillConfirm = PendingAiFillConfirm.BlockConflict(
                        patientId = target.patientId,
                        blockId = target.blockId,
                        blockTitle = latestBlock.title,
                        manualContent = latestBlock.content,
                        aiResult = finalText,
                        batchScopeTag = target.batchScopeTag
                    )
                    onToast("期间检测到您手改了正文，请确认是否替换", true)
                    return
                }
                if (target.batchScopeTag != null) {
                    batchUndoPatch = BatchUndoPatch(
                        patientId = target.patientId,
                        scopeTag = target.batchScopeTag,
                        previousContents = mapOf(target.blockId to latestBlock.content)
                    )
                } else {
                    preAiBackup = (target.patientId to target.blockId) to latestBlock.content
                    invalidateOverlappingBatchUndo(target.patientId, target.blockId)
                }
                PatientNotesStore.updateBlock(
                    context = app,
                    patientId = target.patientId,
                    blockId = target.blockId,
                    content = finalText
                )
                emitBlockExternalSync(target.patientId, mapOf(target.blockId to finalText))
                cancelPendingExternalAiRelay()
                onToast("已回填「${latestBlock.title}」（支持一键撤销）", false)
            }

            is ExternalAiRelayTarget.AdmissionSplit -> {
                if (PatientNotesStore.state.value.patients.none { it.id == target.patientId }) {
                    cancelPendingExternalAiRelay()
                    onToast("原患者档案已删除，已取消回填", false)
                    return
                }
                val parsedMap = preview.parsedBlockMap
                if (parsedMap.isEmpty()) {
                    onToast("未能从回复中解析出 JSON 入院分块，请确认外部 AI 完整输出了 JSON 代码块", true)
                    return
                }
                val overwrite = overwriteExistingOverride ?: target.overwriteExisting
                val (patch, updated) = PatientNotesStore.applyParsedAdmissionBlocks(
                    context = app,
                    patientId = target.patientId,
                    templates = target.templates,
                    parsedByKeyOrTitle = parsedMap,
                    overwriteExisting = overwrite,
                    explicitEmptyKeys = preview.explicitEmptyKeys
                )
                if (patch != null) {
                    batchUndoPatch = patch
                    emitBlockExternalSyncFromStore(
                        target.patientId,
                        patch.previousContents.keys + patch.addedBlockIds
                    )
                }
                cancelPendingExternalAiRelay()
                onToast("已从 ${relay.targetAppLabel} 解析填入 $updated 个入院分块，请逐块核对", true)
            }

            is ExternalAiRelayTarget.FirstCourseGenerate -> {
                if (PatientNotesStore.state.value.patients.none { it.id == target.patientId }) {
                    cancelPendingExternalAiRelay()
                    onToast("原患者档案已删除，已取消回填", false)
                    return
                }
                val parsedMap = preview.parsedBlockMap
                if (parsedMap.isEmpty()) {
                    onToast("未能从回复中解析出 JSON 首程分块，请确认外部 AI 完整输出了 JSON 代码块", true)
                    return
                }
                val overwrite = overwriteExistingOverride ?: target.overwriteExisting
                val (patch, updated) = PatientNotesStore.applyGeneratedFirstCourseBlocks(
                    context = app,
                    patientId = target.patientId,
                    courseGroupId = target.groupId,
                    generatedByKeyOrTitle = parsedMap,
                    overwriteExisting = overwrite
                )
                if (patch != null) {
                    batchUndoPatch = patch
                    emitBlockExternalSyncFromStore(
                        target.patientId,
                        patch.previousContents.keys + patch.addedBlockIds
                    )
                }
                cancelPendingExternalAiRelay()
                if (updated == 0 && patch == null) {
                    onToast("目标首程记录已不存在或均已保留现有内容", true)
                } else {
                    val syncTip = if (target.fixedPrelimDx.isNotBlank()) "（初步诊断已与入院记录对齐）" else ""
                    onToast("已从 ${relay.targetAppLabel} 解析填入 $updated 项首程核心块$syncTip", true)
                }
            }

            is ExternalAiRelayTarget.DailyCourseSplit -> {
                if (PatientNotesStore.state.value.patients.none { it.id == target.patientId }) {
                    cancelPendingExternalAiRelay()
                    onToast("原患者档案已删除，已取消回填", false)
                    return
                }
                val parsedMap = preview.parsedBlockMap
                if (parsedMap.isEmpty()) {
                    onToast("未能从回复中解析出日常病程 3 块 JSON，请重试", true)
                    return
                }
                val overwrite = overwriteExistingOverride ?: target.overwriteExisting
                val (patch, updated) = PatientNotesStore.applyParsedDailyCourseBlocks(
                    context = app,
                    patientId = target.patientId,
                    courseGroupId = target.groupId,
                    parsedByKeyOrTitle = parsedMap,
                    overwriteExisting = overwrite
                )
                if (patch != null) {
                    batchUndoPatch = patch
                    emitBlockExternalSyncFromStore(target.patientId, patch.previousContents.keys)
                }
                cancelPendingExternalAiRelay()
                onToast("已从 ${relay.targetAppLabel} 拆填入 $updated 个日常病程分块（支持整批撤销）", true)
            }
        }
    }

    // ==================== 极简输入 / 单块润色 ====================

    fun startQuickAiPolish(
        context: Context,
        rawText: String,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (aiPolishing) return
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!forceExternalPicker && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            onOpenAiSettings(cfg.cachedModels, null)
            onToast("请先配置 API Key，或切换为「手机 AI 接力」模式", false)
            return
        }
        if (rawText.isBlank()) {
            onToast("输入框为空，请先输入或粘贴需要润色的文字", false)
            return
        }
        if (forceExternalPicker || cfg.isExternalRelayMode) {
            val payload = AiPolishClient.buildQuickPolishPrompt(cfg, rawText).getOrElse { err ->
                onToast(err.message ?: "生成提示词失败", false)
                return
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = "快速输入润色",
                promptText = payload.toExternalSingleMessage(),
                expectJsonBlocks = false,
                target = ExternalAiRelayTarget.QuickInput(backupText = rawText),
                apiFallbackAction = if (cfg.isApiConfigured) {
                    { executeQuickAiPolishViaApi(cfg, rawText, onToast) }
                } else null
            )
            routeExternalAiRequest(context, cfg, request, forcePicker = forceExternalPicker, onToast = onToast)
            return
        }
        executeQuickAiPolishViaApi(cfg, rawText, onToast)
    }

    private fun executeQuickAiPolishViaApi(
        cfg: AiPolishConfig,
        rawText: String,
        onToast: (String, Boolean) -> Unit
    ) {
        dismissAiPolishError()
        aiPolishing = true
        val backup = rawText
        aiPolishJob?.cancel()
        aiPolishJob = scope.launch {
            try {
                val result = AiPolishClient.polishQuickText(cfg, rawText)
                result.onSuccess { polished ->
                    preQuickAiBackup = backup
                    setQuickText(TextFieldValue(polished, TextRange(polished.length)))
                    onToast("AI 润色完成，可核对后发送到电脑", false)
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        aiPolishErrorScope = "quick"
                        aiPolishErrorMessage = err.message ?: "AI 润色失败"
                    }
                }
            } finally {
                if (aiPolishJob === currentCoroutineContext()[Job]) {
                    aiPolishJob = null
                    aiPolishing = false
                }
            }
        }
    }

    fun undoQuickAiPolish(onToast: (String, Boolean) -> Unit = onEmitToast) {
        val old = preQuickAiBackup ?: return
        setQuickText(TextFieldValue(old, TextRange(old.length)))
        preQuickAiBackup = null
        onToast("已恢复 AI 润色前内容", false)
    }

    fun startAiPolishForBlock(
        context: Context,
        patientId: String,
        blockId: String,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String,
        stage: RecordStage = RecordStage.ADMISSION,
        sectionKey: String = SectionKeys.FREE,
        aiSceneMode: String = AiSceneModes.AUTO,
        aiContextFlags: List<String> = emptyList(),
        admissionContext: String = "",
        prelimDxContext: String = "",
        firstCourseContext: String = "",
        firstCourseDdxContext: String = "",
        currentCourseFindings: String = "",
        allCoursesContext: String = "",
        recentCoursesContext: String = "",
        dischargeRecordContext: String = "",
        structuredFindingsContext: String = "",
        hasDischargeCourse: Boolean = false,
        courseTitle: String = "",
        careLevel: PatientCareLevel = PatientCareLevel.NORMAL,
        forceExternalPicker: Boolean = false,
        attachedImages: List<ReceivedClipboardItem> = emptyList(),
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (aiPolishing) return
        if (isPatientAiBusy(patientId)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val validImages = attachedImages.filter { it.isImage }
        if (!forceExternalPicker && validImages.isEmpty() && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            onOpenAiSettings(cfg.cachedModels, null)
            onToast("请先配置 API Key，或切换为「手机 AI 接力」模式", false)
            return
        }
        val resolvedPlan = AiPolishClient.resolveBlockAiPlan(
            blockTitle = blockTitle,
            stage = stage,
            sectionKey = sectionKey,
            aiSceneMode = aiSceneMode,
            aiContextFlags = aiContextFlags,
            draftText = rawDraft,
            courseTitle = courseTitle,
            hasAdmission = admissionContext.isNotBlank(),
            hasPrelimDx = prelimDxContext.isNotBlank(),
            hasFirstCourse = firstCourseContext.isNotBlank(),
            hasSameGroupFindings = currentCourseFindings.isNotBlank(),
            hasAllCourses = allCoursesContext.isNotBlank() || recentCoursesContext.isNotBlank() || structuredFindingsContext.isNotBlank(),
            hasRecentCourses = recentCoursesContext.isNotBlank(),
            hasDischargeRecord = dischargeRecordContext.isNotBlank(),
            hasDischargeCourse = hasDischargeCourse,
            attachedImageCount = validImages.size
        )
        if (!resolvedPlan.allowEmptyDraft && rawDraft.isBlank() && validImages.isEmpty()) {
            onToast(resolvedPlan.missingInputTip ?: "请先在下方正文框输入内容或挂载照片后再点击 AI", false)
            return
        }
        val startedUpdatedAtMs = PatientNotesStore.state.value.patients
            .firstOrNull { it.id == patientId }
            ?.blocks?.firstOrNull { it.id == blockId }
            ?.updatedAtMs ?: -1L

        val runViaApi: () -> Unit = {
            executeBlockAiViaApi(
                app = app,
                cfg = cfg,
                patientId = patientId,
                blockId = blockId,
                startedUpdatedAtMs = startedUpdatedAtMs,
                deptDiseaseLabel = deptDiseaseLabel,
                blockTitle = blockTitle,
                templateHint = templateHint,
                qcItems = qcItems,
                rawDraft = rawDraft,
                stage = stage,
                sectionKey = sectionKey,
                aiSceneMode = aiSceneMode,
                aiContextFlags = aiContextFlags,
                admissionContext = admissionContext,
                prelimDxContext = prelimDxContext,
                firstCourseContext = firstCourseContext,
                firstCourseDdxContext = firstCourseDdxContext,
                currentCourseFindings = currentCourseFindings,
                allCoursesContext = allCoursesContext,
                recentCoursesContext = recentCoursesContext,
                dischargeRecordContext = dischargeRecordContext,
                structuredFindingsContext = structuredFindingsContext,
                hasDischargeCourse = hasDischargeCourse,
                courseTitle = courseTitle,
                careLevel = careLevel,
                onToast = onToast
            )
        }

        if (forceExternalPicker || cfg.isExternalRelayMode || validImages.isNotEmpty()) {
            val payload = AiPolishClient.buildClinicalBlockPrompt(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                blockTitle = blockTitle,
                templateHint = templateHint,
                qcItems = qcItems,
                rawDraft = rawDraft,
                stage = stage,
                sectionKey = sectionKey,
                aiSceneMode = aiSceneMode,
                aiContextFlags = aiContextFlags,
                admissionContext = admissionContext,
                prelimDxContext = prelimDxContext,
                firstCourseContext = firstCourseContext,
                firstCourseDdxContext = firstCourseDdxContext,
                currentCourseFindings = currentCourseFindings,
                allCoursesContext = allCoursesContext,
                recentCoursesContext = recentCoursesContext,
                dischargeRecordContext = dischargeRecordContext,
                structuredFindingsContext = structuredFindingsContext,
                hasDischargeCourse = hasDischargeCourse,
                courseTitle = courseTitle,
                careLevel = careLevel,
                attachedImageCount = validImages.size
            ).getOrElse { err ->
                onToast(err.message ?: "生成病历提示词失败", false)
                return
            }
            val sceneTag = if (validImages.isNotEmpty()) {
                "病历块 · $blockTitle（附 ${validImages.size} 张照片）"
            } else {
                "病历块 · $blockTitle"
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = sceneTag,
                promptText = payload.toExternalSingleMessage(),
                expectJsonBlocks = false,
                target = ExternalAiRelayTarget.SingleBlock(
                    patientId = patientId,
                    blockId = blockId,
                    blockTitle = blockTitle,
                    startedUpdatedAtMs = startedUpdatedAtMs,
                    originalDraft = rawDraft,
                    batchScopeTag = null
                ),
                apiFallbackAction = if (cfg.isApiConfigured && validImages.isEmpty()) runViaApi else null,
                attachedImages = validImages
            )
            val mustShowPicker = forceExternalPicker || (validImages.isNotEmpty() && !cfg.isExternalRelayMode)
            routeExternalAiRequest(context, cfg, request, forcePicker = mustShowPicker, onToast = onToast)
            return
        }

        runViaApi()
    }

    private fun executeBlockAiViaApi(
        app: Context,
        cfg: AiPolishConfig,
        patientId: String,
        blockId: String,
        startedUpdatedAtMs: Long,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String,
        stage: RecordStage,
        sectionKey: String,
        aiSceneMode: String,
        aiContextFlags: List<String>,
        admissionContext: String,
        prelimDxContext: String,
        firstCourseContext: String,
        firstCourseDdxContext: String,
        currentCourseFindings: String,
        allCoursesContext: String,
        recentCoursesContext: String,
        dischargeRecordContext: String,
        structuredFindingsContext: String,
        hasDischargeCourse: Boolean,
        courseTitle: String,
        careLevel: PatientCareLevel,
        onToast: (String, Boolean) -> Unit
    ) {
        val scopeKey = "$patientId:$blockId"
        dismissAiPolishError()
        aiPolishing = true
        aiPolishTargetPatientId = patientId
        aiPolishJob?.cancel()
        aiPolishJob = scope.launch {
            try {
                val result = AiPolishClient.polishClinicalBlock(
                    config = cfg,
                    deptDiseaseLabel = deptDiseaseLabel,
                    blockTitle = blockTitle,
                    templateHint = templateHint,
                    qcItems = qcItems,
                    rawDraft = rawDraft,
                    stage = stage,
                    sectionKey = sectionKey,
                    aiSceneMode = aiSceneMode,
                    aiContextFlags = aiContextFlags,
                    admissionContext = admissionContext,
                    prelimDxContext = prelimDxContext,
                    firstCourseContext = firstCourseContext,
                    firstCourseDdxContext = firstCourseDdxContext,
                    currentCourseFindings = currentCourseFindings,
                    allCoursesContext = allCoursesContext,
                    recentCoursesContext = recentCoursesContext,
                    dischargeRecordContext = dischargeRecordContext,
                    structuredFindingsContext = structuredFindingsContext,
                    hasDischargeCourse = hasDischargeCourse,
                    courseTitle = courseTitle,
                    careLevel = careLevel
                )
                result.onSuccess { polished ->
                    val latestBlock = PatientNotesStore.state.value.patients
                        .firstOrNull { it.id == patientId }
                        ?.blocks?.firstOrNull { it.id == blockId }
                    if (latestBlock == null) {
                        onToast("目标信息块已不存在，已跳过回填", false)
                        return@onSuccess
                    }
                    if (startedUpdatedAtMs >= 0L &&
                        latestBlock.updatedAtMs != startedUpdatedAtMs &&
                        latestBlock.content != rawDraft
                    ) {
                        pendingAiFillConfirm = PendingAiFillConfirm.BlockConflict(
                            patientId = patientId,
                            blockId = blockId,
                            blockTitle = latestBlock.title,
                            manualContent = latestBlock.content,
                            aiResult = polished
                        )
                        onToast("AI 已完成，但期间检测到您手改了正文，请确认是否替换", true)
                        return@onSuccess
                    }
                    invalidateOverlappingBatchUndo(patientId, blockId)
                    preAiBackup = (patientId to blockId) to latestBlock.content
                    PatientNotesStore.updateBlock(
                        context = app,
                        patientId = patientId,
                        blockId = blockId,
                        content = polished
                    )
                    emitBlockExternalSync(patientId, mapOf(blockId to polished))
                    onToast("AI 处理完成，请核对临床事实后再发送", false)
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        aiPolishErrorScope = scopeKey
                        aiPolishErrorMessage = err.message ?: "AI 处理失败"
                    }
                }
            } finally {
                if (aiPolishJob === currentCoroutineContext()[Job]) {
                    aiPolishJob = null
                    aiPolishing = false
                    aiPolishTargetPatientId = null
                }
            }
        }
    }

    // ==================== 入院大框拆块 / 首程生成 / 日常病程 3 块拆填 ====================

    fun requestAdmissionAiParse(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        disease: DiseaseNode,
        forceExternalPicker: Boolean = false,
        attachedImages: List<ReceivedClipboardItem> = emptyList(),
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val validImages = attachedImages.filter { it.isImage }
        if (!forceExternalPicker && validImages.isEmpty() && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            onOpenAiSettings(cfg.cachedModels, "admission")
            onToast("请先配置 API Key，或切换为「手机 AI 接力」模式", false)
            return
        }
        val raw = patient.admissionRawCapture.trim()
        if (raw.isEmpty() && validImages.isEmpty()) {
            onToast("请先在上方统一语音采集框录入病史，或挂载报告图片", false)
            return
        }
        val templates = ClinicalTemplateCatalog.admissionBlocksForDisease(disease)
        val existingFilled = patient.blocks.count { it.stage == RecordStage.ADMISSION && it.content.isNotBlank() }
        if (existingFilled > 0) {
            pendingAiFillConfirm = PendingAiFillConfirm.AdmissionParse(
                patientId = patient.id,
                deptDiseaseLabel = deptDiseaseLabel,
                rawCapture = raw,
                templates = templates,
                filledCount = existingFilled,
                forceExternalPicker = forceExternalPicker,
                attachedImages = validImages
            )
        } else {
            executeAdmissionAiParse(
                context = context,
                patientId = patient.id,
                deptDiseaseLabel = deptDiseaseLabel,
                rawCapture = raw,
                templates = templates,
                overwriteExisting = true,
                forceExternalPicker = forceExternalPicker,
                attachedImages = validImages,
                onToast = onToast
            )
        }
    }

    fun executeAdmissionAiParse(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        rawCapture: String,
        templates: List<BlockTemplateNode>,
        overwriteExisting: Boolean,
        forceExternalPicker: Boolean = false,
        attachedImages: List<ReceivedClipboardItem> = emptyList(),
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val validImages = attachedImages.filter { it.isImage }
        val targets = templates.map { tpl ->
            AdmissionTargetBlock(
                sectionKey = tpl.sectionKey.ifBlank { tpl.title },
                title = tpl.title,
                templateHint = tpl.promptText,
                isTemplateStandardized = tpl.sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS
            )
        }
        val runViaApi: () -> Unit = {
            val batchScope = BatchAiScope(patientId = patientId, scopeTag = "admission")
            dismissBatchAiError()
            aiBatchBusyScope = batchScope
            aiBatchJob?.cancel()
            aiBatchJob = scope.launch {
                try {
                    val res = AiPolishClient.parseAdmissionCaptureDetailed(
                        config = cfg,
                        deptDiseaseLabel = deptDiseaseLabel,
                        rawCapture = rawCapture,
                        targets = targets
                    )
                    res.onSuccess { parsed ->
                        if (PatientNotesStore.state.value.patients.none { it.id == patientId }) {
                            onToast("原患者档案已删除，已取消回填", false)
                            return@onSuccess
                        }
                        val (patch, updated) = PatientNotesStore.applyParsedAdmissionBlocks(
                            context = app,
                            patientId = patientId,
                            templates = templates,
                            parsedByKeyOrTitle = parsed.values,
                            overwriteExisting = overwriteExisting,
                            explicitEmptyKeys = parsed.explicitEmptyKeys
                        )
                        batchUndoPatch = patch
                        if (patch != null) {
                            emitBlockExternalSyncFromStore(
                                patientId,
                                patch.previousContents.keys + patch.addedBlockIds
                            )
                        }
                        onToast("已自动拆解更新 $updated 个入院分块，请逐块核对后发送", true)
                    }.onFailure { err ->
                        if (err !is CancellationException) {
                            aiBatchErrorScope = batchScope
                            aiBatchErrorMessage = err.message ?: "入院病史拆解失败"
                        }
                    }
                } finally {
                    if (aiBatchBusyScope == batchScope) {
                        aiBatchBusyScope = null
                    }
                }
            }
        }

        if (forceExternalPicker || cfg.isExternalRelayMode || validImages.isNotEmpty()) {
            val payload = AiPolishClient.buildAdmissionSplitPrompt(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                rawCapture = rawCapture,
                targets = targets,
                attachedImageCount = validImages.size
            ).getOrElse { err ->
                onToast(err.message ?: "生成入院拆块提示词失败", false)
                return
            }
            val sceneTag = if (validImages.isNotEmpty()) {
                "规则③ 入院拆解（口述 + ${validImages.size} 张报告图 · JSON）"
            } else {
                "规则③ 入院大框拆解（JSON 多块）"
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = sceneTag,
                promptText = payload.toExternalSingleMessage(),
                expectJsonBlocks = true,
                target = ExternalAiRelayTarget.AdmissionSplit(
                    patientId = patientId,
                    templates = templates,
                    targets = targets,
                    overwriteExisting = overwriteExisting
                ),
                // 挂载了图片时纯文本 API 无法读图，直接引导通过手机 AI App（Gemini/GPT/DeepSeek/豆包）一步带图拆填
                apiFallbackAction = if (cfg.isApiConfigured && validImages.isEmpty()) runViaApi else null,
                attachedImages = validImages
            )
            val mustShowPicker = forceExternalPicker || (validImages.isNotEmpty() && !cfg.isExternalRelayMode)
            routeExternalAiRequest(context, cfg, request, forcePicker = mustShowPicker, onToast = onToast)
            return
        }

        runViaApi()
    }

    fun requestFirstCourseAiGenerate(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!forceExternalPicker && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            onOpenAiSettings(cfg.cachedModels, null)
            onToast("请先配置 API Key，或切换为「手机 AI 接力」模式", false)
            return
        }
        val admSummary = PatientNotesStore.buildAdmissionContextSummary(patient)
        if (admSummary.isBlank()) {
            onToast("请先在「入院」栏目完善入院记录（或入院统一采集框）后再生成首程", true)
            return
        }
        val targetKeys = setOf(SectionKeys.CASE_SUMMARY, SectionKeys.PRELIM_DX, SectionKeys.DX_BASIS)
        val existingFilled = group.blocks.count { b ->
            val matches = b.sectionKey in targetKeys ||
                b.title.contains("病例特点") ||
                b.title == "初步诊断" ||
                b.title.contains("诊断依据")
            matches && b.content.isNotBlank()
        }
        if (existingFilled > 0) {
            pendingAiFillConfirm = PendingAiFillConfirm.FirstCourseGenerate(
                patientId = patient.id,
                deptDiseaseLabel = deptDiseaseLabel,
                group = group,
                admissionSummary = admSummary,
                filledCount = existingFilled,
                forceExternalPicker = forceExternalPicker
            )
        } else {
            executeFirstCourseAiGenerate(
                context = context,
                patientId = patient.id,
                deptDiseaseLabel = deptDiseaseLabel,
                group = group,
                admissionSummary = admSummary,
                overwriteExisting = true,
                forceExternalPicker = forceExternalPicker,
                onToast = onToast
            )
        }
    }

    fun executeFirstCourseAiGenerate(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        admissionSummary: String,
        overwriteExisting: Boolean,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val summaryHint = group.blocks.firstOrNull { it.sectionKey == SectionKeys.CASE_SUMMARY }
            ?.templateHint.orEmpty()
            .ifBlank { ClinicalTemplateCatalog.DEFAULT_CASE_SUMMARY_PROMPT }
        val prelimHint = group.blocks.firstOrNull { it.sectionKey == SectionKeys.PRELIM_DX }?.templateHint.orEmpty()
        val dxHint = group.blocks.firstOrNull { it.sectionKey == SectionKeys.DX_BASIS }?.templateHint.orEmpty()
        val targets = listOf(
            CourseTargetBlock(SectionKeys.CASE_SUMMARY, "病例特点", summaryHint),
            CourseTargetBlock(SectionKeys.PRELIM_DX, "初步诊断", prelimHint),
            CourseTargetBlock(SectionKeys.DX_BASIS, "诊断依据", dxHint)
        )
        val targetPatient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId }
        val fixedPrelimDx = targetPatient?.let { PatientNotesStore.findAdmissionPrelimDx(it) }.orEmpty()
        val effectiveAdmSummary = if (targetPatient != null && fixedPrelimDx.isNotBlank()) {
            PatientNotesStore.buildCompactAdmissionContextSummary(targetPatient, includePrelimDx = false)
                .ifBlank { admissionSummary }
        } else {
            admissionSummary
        }

        val runViaApi: () -> Unit = {
            val batchScope = BatchAiScope(patientId = patientId, scopeTag = group.groupId)
            dismissBatchAiError()
            aiBatchBusyScope = batchScope
            aiBatchJob?.cancel()
            aiBatchJob = scope.launch {
                try {
                    val res = AiPolishClient.generateFirstCourseFromAdmission(
                        config = cfg,
                        deptDiseaseLabel = deptDiseaseLabel,
                        admissionSummary = effectiveAdmSummary,
                        targets = targets,
                        fixedPrelimDx = fixedPrelimDx
                    )
                    res.onSuccess { generatedMap ->
                        if (PatientNotesStore.state.value.patients.none { it.id == patientId }) {
                            onToast("原患者档案已删除，已取消回填", false)
                            return@onSuccess
                        }
                        val (patch, updated) = PatientNotesStore.applyGeneratedFirstCourseBlocks(
                            context = app,
                            patientId = patientId,
                            courseGroupId = group.groupId,
                            generatedByKeyOrTitle = generatedMap,
                            overwriteExisting = overwriteExisting
                        )
                        batchUndoPatch = patch
                        if (patch != null) {
                            emitBlockExternalSyncFromStore(
                                patientId,
                                patch.previousContents.keys + patch.addedBlockIds
                            )
                        }
                        val syncTip = if (fixedPrelimDx.isNotBlank()) "（初步诊断已与入院记录对齐）" else ""
                        onToast("已依据入院记录生成 $updated 项首程核心块$syncTip", true)
                    }.onFailure { err ->
                        if (err !is CancellationException) {
                            aiBatchErrorScope = batchScope
                            aiBatchErrorMessage = err.message ?: "首程核心块生成失败"
                        }
                    }
                } finally {
                    if (aiBatchBusyScope == batchScope) {
                        aiBatchBusyScope = null
                    }
                }
            }
        }

        if (forceExternalPicker || cfg.isExternalRelayMode) {
            val payload = AiPolishClient.buildFirstCoursePrompt(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                admissionSummary = effectiveAdmSummary,
                targets = targets,
                fixedPrelimDx = fixedPrelimDx
            ).getOrElse { err ->
                onToast(err.message ?: "生成首程提示词失败", false)
                return
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = "首次病程生成（JSON 多块）",
                promptText = payload.toExternalSingleMessage(),
                expectJsonBlocks = true,
                target = ExternalAiRelayTarget.FirstCourseGenerate(
                    patientId = patientId,
                    groupId = group.groupId,
                    groupTitle = group.title,
                    targets = targets,
                    fixedPrelimDx = fixedPrelimDx,
                    overwriteExisting = overwriteExisting
                ),
                apiFallbackAction = if (cfg.isApiConfigured) runViaApi else null
            )
            routeExternalAiRequest(context, cfg, request, forcePicker = forceExternalPicker, onToast = onToast)
            return
        }

        runViaApi()
    }

    /** 日常病程「一句话口述（可选挂载报告图） → AI 自动拆填 3 个独立分块（症状与体征 / 辅助检查 / 病情分析与诊疗计划）」 */
    fun requestDailyCourseAiSplit(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        rawCapture: String,
        forceExternalPicker: Boolean = false,
        attachedImages: List<ReceivedClipboardItem> = emptyList(),
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val validImages = attachedImages.filter { it.isImage }
        if (!forceExternalPicker && validImages.isEmpty() && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            onOpenAiSettings(cfg.cachedModels, AiSceneModes.COURSE_ANALYSIS_PLAN)
            onToast("请先配置 API Key，或切换为「手机 AI 接力」模式", false)
            return
        }
        val cleanCapture = rawCapture.trim()
        if (cleanCapture.isEmpty() && validImages.isEmpty()) {
            onToast("请先口述今日症状变化、查体或调药要点，或挂载报告图片", false)
            return
        }
        val targets = listOf(
            CourseTargetBlock(SectionKeys.ROUND_SUBJ, "症状与体征", ""),
            CourseTargetBlock(SectionKeys.ROUND_LABS, "辅助检查", ""),
            CourseTargetBlock(SectionKeys.ROUND_PLAN, "病情分析与诊疗计划", "")
        )
        val firstCourseSummary = PatientNotesStore.buildFirstCourseContextSummary(patient)
        val recentCoursesSummary = PatientNotesStore.buildRecentCoursesSummary(
            patient = patient,
            maxCount = 2,
            excludeGroupId = group.groupId
        )
        val existingLabs = group.blocks
            .firstOrNull { it.sectionKey == SectionKeys.ROUND_LABS || it.title.contains("辅助检查") }
            ?.content?.trim().orEmpty()

        val runViaApi: () -> Unit = {
            val batchScope = BatchAiScope(patientId = patient.id, scopeTag = group.groupId)
            dismissBatchAiError()
            aiBatchBusyScope = batchScope
            aiBatchJob?.cancel()
            aiBatchJob = scope.launch {
                try {
                    val res = AiPolishClient.parseDailyCourseCapture(
                        config = cfg,
                        deptDiseaseLabel = deptDiseaseLabel,
                        careLevel = patient.careLevel,
                        rawCapture = cleanCapture,
                        firstCourseContext = firstCourseSummary,
                        recentCoursesContext = recentCoursesSummary,
                        existingLabsContext = existingLabs,
                        targets = targets
                    )
                    res.onSuccess { parsedMap ->
                        if (PatientNotesStore.state.value.patients.none { it.id == patient.id }) {
                            onToast("原患者档案已删除，已取消回填", false)
                            return@onSuccess
                        }
                        val (patch, updated) = PatientNotesStore.applyParsedDailyCourseBlocks(
                            context = app,
                            patientId = patient.id,
                            courseGroupId = group.groupId,
                            parsedByKeyOrTitle = parsedMap,
                            overwriteExisting = true
                        )
                        batchUndoPatch = patch
                        if (patch != null) {
                            emitBlockExternalSyncFromStore(patient.id, patch.previousContents.keys)
                        }
                        onToast("已按「${patient.careLevel.label}」档拆填入 $updated 个日常病程分块（支持整批撤销）", true)
                    }.onFailure { err ->
                        if (err !is CancellationException) {
                            aiBatchErrorScope = batchScope
                            aiBatchErrorMessage = err.message ?: "日常病程拆填失败"
                        }
                    }
                } finally {
                    if (aiBatchBusyScope == batchScope) {
                        aiBatchBusyScope = null
                    }
                }
            }
        }

        if (forceExternalPicker || cfg.isExternalRelayMode || validImages.isNotEmpty()) {
            val payload = AiPolishClient.buildDailyCourseSplitPrompt(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                careLevel = patient.careLevel,
                rawCapture = cleanCapture,
                firstCourseContext = firstCourseSummary,
                recentCoursesContext = recentCoursesSummary,
                existingLabsContext = existingLabs,
                targets = targets,
                attachedImageCount = validImages.size
            ).getOrElse { err ->
                onToast(err.message ?: "生成日常病程拆块提示词失败", false)
                return
            }
            val sceneTag = if (validImages.isNotEmpty()) {
                "规则⑦ 日常病程拆填 3 块（口述 + ${validImages.size} 张报告图 · ${patient.careLevel.shortLabel}档）"
            } else {
                "规则⑦ 日常病程拆填 3 块（${patient.careLevel.shortLabel}档）"
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = sceneTag,
                promptText = payload.toExternalSingleMessage(),
                expectJsonBlocks = true,
                target = ExternalAiRelayTarget.DailyCourseSplit(
                    patientId = patient.id,
                    groupId = group.groupId,
                    groupTitle = group.title,
                    targets = targets,
                    overwriteExisting = true
                ),
                apiFallbackAction = if (cfg.isApiConfigured && validImages.isEmpty()) runViaApi else null,
                attachedImages = validImages
            )
            val mustShowPicker = forceExternalPicker || (validImages.isNotEmpty() && !cfg.isExternalRelayMode)
            routeExternalAiRequest(context, cfg, request, forcePicker = mustShowPicker, onToast = onToast)
            return
        }

        runViaApi()
    }

    fun requestDatedGroupAiGenerate(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (group.stage == RecordStage.COURSE) {
            requestFirstCourseAiGenerate(
                context = context,
                patient = patient,
                deptDiseaseLabel = deptDiseaseLabel,
                group = group,
                forceExternalPicker = forceExternalPicker,
                onToast = onToast
            )
            return
        }
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!forceExternalPicker && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            onOpenAiSettings(cfg.cachedModels, AiSceneModes.ASSESS_COMM)
            onToast("请先配置 API Key，或切换为「手机 AI 接力」模式", false)
            return
        }
        val targetBlock = group.blocks.firstOrNull() ?: return
        val admSummary = PatientNotesStore.buildAdmissionContextSummary(patient)
        val firstCourseSummary = PatientNotesStore.buildFirstCourseContextSummary(patient)
        val allCoursesSummary = PatientNotesStore.buildAllCoursesTimelineSummary(patient)
        val dischargeSummary = PatientNotesStore.buildDischargeRecordSummary(patient)
        val isDischargeScoped = group.title.contains("出院") ||
            targetBlock.sectionKey in setOf(SectionKeys.DISCHARGE_ASSESS, SectionKeys.COMM_DISCHARGE) ||
            targetBlock.title.contains("出院")

        val hasUpstream = if (isDischargeScoped) {
            dischargeSummary.isNotBlank() || allCoursesSummary.isNotBlank() || admSummary.isNotBlank()
        } else {
            firstCourseSummary.isNotBlank() || admSummary.isNotBlank()
        }
        if (!hasUpstream) {
            val tip = if (isDischargeScoped) {
                "请先完善出院记录、住院病程或入院记录后再点击 AI 生成"
            } else {
                "请先完善首次病程或入院记录后再点击 AI 生成"
            }
            onToast(tip, true)
            return
        }
        val hasCustomEditedText = targetBlock.content.isNotBlank() &&
            targetBlock.content.trim() != targetBlock.templateHint.trim()
        if (hasCustomEditedText) {
            pendingAiFillConfirm = PendingAiFillConfirm.GroupSingleBlockGenerate(
                patientId = patient.id,
                deptDiseaseLabel = deptDiseaseLabel,
                group = group,
                targetBlock = targetBlock,
                forceExternalPicker = forceExternalPicker
            )
        } else {
            executeGroupSingleBlockAiGenerate(
                context = context,
                patientId = patient.id,
                deptDiseaseLabel = deptDiseaseLabel,
                group = group,
                targetBlock = targetBlock,
                forceExternalPicker = forceExternalPicker,
                onToast = onToast
            )
        }
    }

    fun triggerAutoAiForNewCommGroup(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        groupId: String,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patientId)) return
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (cfg.isExternalRelayMode) {
            onToast("已套用预设沟通底稿，可点击卡片「AI 生成」接力至手机 AI", false)
            return
        }
        if (!cfg.isApiConfigured) {
            onToast("已套用预设沟通底稿（配置 AI Key 后可自动结合病历生成）", false)
            return
        }
        val patient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId } ?: return
        val group = PatientNotesStore.extractDatedGroups(patient, RecordStage.COMMUNICATION, ascending = true)
            .firstOrNull { it.groupId == groupId } ?: return
        val targetBlock = group.blocks.firstOrNull() ?: return
        val isDischargeScoped = group.title.contains("出院") ||
            targetBlock.sectionKey == SectionKeys.COMM_DISCHARGE ||
            targetBlock.title.contains("出院")
        val hasUpstream = if (isDischargeScoped) {
            PatientNotesStore.buildDischargeRecordSummary(patient).isNotBlank() ||
                PatientNotesStore.buildAllCoursesTimelineSummary(patient).isNotBlank() ||
                PatientNotesStore.buildAdmissionContextSummary(patient).isNotBlank()
        } else {
            PatientNotesStore.buildFirstCourseContextSummary(patient).isNotBlank() ||
                PatientNotesStore.buildAdmissionContextSummary(patient).isNotBlank()
        }
        if (!hasUpstream) {
            onToast("尚未录入前文病历，已保留标准沟通底稿供直接编辑", false)
            return
        }
        executeGroupSingleBlockAiGenerate(
            context = context,
            patientId = patientId,
            deptDiseaseLabel = deptDiseaseLabel,
            group = group,
            targetBlock = targetBlock,
            forceExternalPicker = false,
            onToast = onToast
        )
    }

    fun executeGroupSingleBlockAiGenerate(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        targetBlock: PatientBlock,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val patient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId } ?: return
        val aiPayload = PatientNotesStore.buildBlockAiContextPayload(patient, targetBlock)
        val qcItems = ClinicalQualityGuard.checklistFor(sectionKey = targetBlock.sectionKey)?.items.orEmpty()
        val previousContent = targetBlock.content
        val startedUpdatedAtMs = targetBlock.updatedAtMs

        val runViaApi: () -> Unit = {
            val batchScope = BatchAiScope(patientId = patientId, scopeTag = group.groupId)
            dismissBatchAiError()
            aiBatchBusyScope = batchScope
            aiBatchJob?.cancel()
            aiBatchJob = scope.launch {
                try {
                    val res = AiPolishClient.polishClinicalBlock(
                        config = cfg,
                        deptDiseaseLabel = deptDiseaseLabel,
                        blockTitle = targetBlock.title,
                        templateHint = targetBlock.templateHint,
                        qcItems = qcItems,
                        rawDraft = targetBlock.content,
                        stage = targetBlock.stage,
                        sectionKey = targetBlock.sectionKey,
                        aiSceneMode = targetBlock.aiSceneMode,
                        aiContextFlags = targetBlock.aiContextFlags,
                        admissionContext = aiPayload.admissionContext,
                        prelimDxContext = aiPayload.prelimDxContext,
                        firstCourseContext = aiPayload.firstCourseContext,
                        firstCourseDdxContext = aiPayload.firstCourseDdxContext,
                        currentCourseFindings = aiPayload.currentCourseFindings,
                        allCoursesContext = aiPayload.allCoursesContext,
                        recentCoursesContext = aiPayload.recentCoursesContext,
                        dischargeRecordContext = aiPayload.dischargeRecordContext,
                        structuredFindingsContext = aiPayload.structuredFindingsContext,
                        hasDischargeCourse = aiPayload.hasDischargeCourse,
                        courseTitle = group.title,
                        careLevel = aiPayload.careLevel
                    )
                    res.onSuccess { generated ->
                        val latestBlock = PatientNotesStore.state.value.patients
                            .firstOrNull { it.id == patientId }
                            ?.blocks?.firstOrNull { it.id == targetBlock.id }
                        if (latestBlock == null) {
                            onToast("目标记录已不存在，已跳过回填", false)
                            return@onSuccess
                        }
                        if (latestBlock.updatedAtMs != startedUpdatedAtMs && latestBlock.content != previousContent) {
                            pendingAiFillConfirm = PendingAiFillConfirm.BlockConflict(
                                patientId = patientId,
                                blockId = targetBlock.id,
                                blockTitle = group.title,
                                manualContent = latestBlock.content,
                                aiResult = generated,
                                batchScopeTag = group.groupId
                            )
                            onToast("「${group.title}」AI 已完成，但期间检测到手改内容，请确认是否替换", true)
                            return@onSuccess
                        }
                        batchUndoPatch = BatchUndoPatch(
                            patientId = patientId,
                            scopeTag = group.groupId,
                            previousContents = mapOf(targetBlock.id to latestBlock.content)
                        )
                        PatientNotesStore.updateBlock(
                            context = app,
                            patientId = patientId,
                            blockId = targetBlock.id,
                            content = generated
                        )
                        emitBlockExternalSync(patientId, mapOf(targetBlock.id to generated))
                        onToast("已自动生成「${group.title}」，请核对临床事实后再发送", true)
                    }.onFailure { err ->
                        if (err !is CancellationException) {
                            aiBatchErrorScope = batchScope
                            aiBatchErrorMessage = err.message ?: "生成失败"
                        }
                    }
                } finally {
                    if (aiBatchBusyScope == batchScope) {
                        aiBatchBusyScope = null
                    }
                }
            }
        }

        if (forceExternalPicker || cfg.isExternalRelayMode) {
            val payload = AiPolishClient.buildClinicalBlockPrompt(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                blockTitle = targetBlock.title,
                templateHint = targetBlock.templateHint,
                qcItems = qcItems,
                rawDraft = targetBlock.content,
                stage = targetBlock.stage,
                sectionKey = targetBlock.sectionKey,
                aiSceneMode = targetBlock.aiSceneMode,
                aiContextFlags = targetBlock.aiContextFlags,
                admissionContext = aiPayload.admissionContext,
                prelimDxContext = aiPayload.prelimDxContext,
                firstCourseContext = aiPayload.firstCourseContext,
                firstCourseDdxContext = aiPayload.firstCourseDdxContext,
                currentCourseFindings = aiPayload.currentCourseFindings,
                allCoursesContext = aiPayload.allCoursesContext,
                recentCoursesContext = aiPayload.recentCoursesContext,
                dischargeRecordContext = aiPayload.dischargeRecordContext,
                structuredFindingsContext = aiPayload.structuredFindingsContext,
                hasDischargeCourse = aiPayload.hasDischargeCourse,
                courseTitle = group.title,
                careLevel = aiPayload.careLevel
            ).getOrElse { err ->
                onToast(err.message ?: "生成提示词失败", false)
                return
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = "记录 · ${group.title}",
                promptText = payload.toExternalSingleMessage(),
                expectJsonBlocks = false,
                target = ExternalAiRelayTarget.SingleBlock(
                    patientId = patientId,
                    blockId = targetBlock.id,
                    blockTitle = group.title,
                    startedUpdatedAtMs = startedUpdatedAtMs,
                    originalDraft = previousContent,
                    batchScopeTag = group.groupId
                ),
                apiFallbackAction = if (cfg.isApiConfigured) runViaApi else null
            )
            routeExternalAiRequest(context, cfg, request, forcePicker = forceExternalPicker, onToast = onToast)
            return
        }

        runViaApi()
    }

    fun cancelBatchAi() {
        aiBatchJob?.cancel()
        aiBatchJob = null
        aiBatchBusyScope = null
    }

    fun undoBatchAi(context: Context, onToast: (String, Boolean) -> Unit = onEmitToast) {
        val patch = batchUndoPatch ?: return
        PatientNotesStore.applyBatchUndoPatch(context.applicationContext, patch)
        batchUndoPatch = null
        emitBlockExternalSync(patch.patientId, patch.previousContents)
        onToast("已增量撤销本次 AI 写入，其余手动修改已保留", false)
    }

    fun cancelAiPolish() {
        aiPolishJob?.cancel()
        aiPolishJob = null
        aiPolishing = false
        aiPolishTargetPatientId = null
    }

    fun undoAiPolish(context: Context, onToast: (String, Boolean) -> Unit = onEmitToast) {
        val backup = preAiBackup ?: return
        val (target, oldText) = backup
        PatientNotesStore.updateBlock(
            context = context.applicationContext,
            patientId = target.first,
            blockId = target.second,
            content = oldText
        )
        emitBlockExternalSync(target.first, mapOf(target.second to oldText))
        preAiBackup = null
        onToast("已恢复 AI 润色前原稿", false)
    }

    fun testAiConnection(
        draftConfig: AiPolishConfig,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        aiTestJob?.cancel()
        aiTestingConnection = true
        aiTestStatus = null
        aiTestJob = scope.launch {
            try {
                val result = AiPolishClient.testConnection(draftConfig)
                result.onSuccess { msg ->
                    aiTestStatus = true to msg
                    onToast(msg, false)
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        val msg = err.message ?: "连接测试失败"
                        aiTestStatus = false to msg
                        onToast(msg, false)
                    }
                }
            } finally {
                if (aiTestJob === currentCoroutineContext()[Job]) {
                    aiTestJob = null
                    aiTestingConnection = false
                }
            }
        }
    }

    fun fetchAiModels(
        context: Context,
        baseUrl: String,
        apiKey: String,
        onToast: (String, Boolean) -> Unit = onEmitToast
    ) {
        val app = context.applicationContext
        aiFetchModelsJob?.cancel()
        aiFetchingModels = true
        aiModelsFetchStatus = null
        aiFetchModelsJob = scope.launch {
            try {
                val result = AiPolishClient.fetchModels(baseUrl, apiKey)
                result.onSuccess { models ->
                    aiFetchedModels = models
                    AiPolishStore.updateCachedModels(app, models)
                    val msg = "已获取 ${models.size} 个可用模型，点击上方芯片即可选用"
                    aiModelsFetchStatus = true to msg
                    onToast(msg, false)
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        val msg = err.message ?: "获取模型列表失败"
                        aiModelsFetchStatus = false to msg
                        onToast(msg, false)
                    }
                }
            } finally {
                if (aiFetchModelsJob === currentCoroutineContext()[Job]) {
                    aiFetchModelsJob = null
                    aiFetchingModels = false
                }
            }
        }
    }
}
