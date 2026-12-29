package com.hidble.phonekeyboard

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.clinical.AiSceneModes
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.ClinicalTemplateStore
import com.hidble.phonekeyboard.clinical.DepartmentNode
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.DocCategoryNode
import com.hidble.phonekeyboard.clinical.ExternalAiApp
import com.hidble.phonekeyboard.clinical.ExternalAiDispatchChoice
import com.hidble.phonekeyboard.clinical.ExternalAiRelayTarget
import com.hidble.phonekeyboard.clinical.ExternalAiReturnPreview
import com.hidble.phonekeyboard.clinical.PendingExternalAiRelay
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy
import com.hidble.phonekeyboard.clinical.TemplateImportPreview
import com.hidble.phonekeyboard.ui.expressive.LiteTabs
import com.hidble.phonekeyboard.ui.expressive.SettingsSubPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface WorkspaceUiEvent {
    data class ShowToast(val message: String, val isLong: Boolean = false) : WorkspaceUiEvent
    data class ApplyUnicodeMode(val mode: Int, val rememberWinPreferred: Boolean = false) : WorkspaceUiEvent
}

data class BatchAiScope(
    val patientId: String,
    val scopeTag: String
)

sealed class BlockTitleMode {
    data class Add(
        val patientId: String,
        val defaultStage: RecordStage,
        val courseGroupId: String = "",
        val courseDate: String = "",
        val courseTitle: String = ""
    ) : BlockTitleMode()

    data class Rename(
        val patientId: String,
        val blockId: String,
        val currentTitle: String,
        val currentStage: RecordStage
    ) : BlockTitleMode()
}

sealed class PatientMetaMode {
    data class Create(val switchToInputAfter: Boolean) : PatientMetaMode()
    data class Edit(val patient: PatientRecord) : PatientMetaMode()
}

sealed class DangerAction {
    data class DeleteBlock(val patientId: String, val block: PatientBlock) : DangerAction()
    data class DeleteCourseGroup(val patientId: String, val group: CourseNoteGroup) : DangerAction()
    data class DeletePatient(val patient: PatientRecord) : DangerAction()
    data object ClearAllPatients : DangerAction()
    data class DeleteDepartment(val dept: DepartmentNode) : DangerAction()
    data class DeleteDisease(val dept: DepartmentNode, val disease: DiseaseNode) : DangerAction()
    data class DeleteDocCategory(
        val dept: DepartmentNode,
        val disease: DiseaseNode,
        val category: DocCategoryNode
    ) : DangerAction()
}

enum class TemplatePickerMode { APPLY, MANAGE }

data class PendingExternalAiPickerRequest(
    val sceneLabel: String,
    val promptText: String,
    val expectJsonBlocks: Boolean,
    val target: ExternalAiRelayTarget,
    val apiFallbackAction: (() -> Unit)? = null,
    val attachedImages: List<ReceivedClipboardItem> = emptyList()
)

sealed class PendingAiFillConfirm {
    data class AdmissionParse(
        val patientId: String,
        val deptDiseaseLabel: String,
        val rawCapture: String,
        val templates: List<BlockTemplateNode>,
        val filledCount: Int,
        val forceExternalPicker: Boolean = false,
        val attachedImages: List<ReceivedClipboardItem> = emptyList()
    ) : PendingAiFillConfirm()

    data class FirstCourseGenerate(
        val patientId: String,
        val deptDiseaseLabel: String,
        val group: CourseNoteGroup,
        val admissionSummary: String,
        val filledCount: Int,
        val forceExternalPicker: Boolean = false
    ) : PendingAiFillConfirm()

    data class GroupSingleBlockGenerate(
        val patientId: String,
        val deptDiseaseLabel: String,
        val group: CourseNoteGroup,
        val targetBlock: PatientBlock,
        val forceExternalPicker: Boolean = false
    ) : PendingAiFillConfirm()

    /** AI 处理期间医生手动修改了同一分块，避免静默覆盖手改内容 */
    data class BlockConflict(
        val patientId: String,
        val blockId: String,
        val blockTitle: String,
        val manualContent: String,
        val aiResult: String,
        val batchScopeTag: String? = null
    ) : PendingAiFillConfirm()
}

sealed class TemplateSubSheet {
    data class EditDepartment(val dept: DepartmentNode?) : TemplateSubSheet()
    data class EditDisease(val dept: DepartmentNode, val disease: DiseaseNode?) : TemplateSubSheet()
    data class EditCategory(
        val dept: DepartmentNode,
        val disease: DiseaseNode,
        val editingCategory: DocCategoryNode?
    ) : TemplateSubSheet()

    data class EditBlock(
        val dept: DepartmentNode,
        val disease: DiseaseNode,
        val category: DocCategoryNode,
        val block: BlockTemplateNode?
    ) : TemplateSubSheet()
}

/** 发送前防乱码确认载荷：当无剪贴板助手在线且仍处于兜底「钩子模式」时先拦一道 */
data class PendingHookFallbackSend(
    val rawText: String,
    val taskTitle: String,
    val detectedOs: String?,
    val sentTrackPatientId: String? = null,
    val sentTrackBlockIds: List<String> = emptyList()
)

/** 精准携带目标患者、分块 ID 与最新正文的外部同步事件，消除 StateFlow 帧差与跨块回滚竞态 */
data class BlockExternalSyncEvent(
    val version: Long = 0L,
    val patientId: String = "",
    val updatedBlocks: Map<String, String> = emptyMap()
)

/**
 * Airkey 工作台状态协调 ViewModel：
 * - 跨越配置重建保留草稿输入、SAF 待导出载荷与导航状态；
 * - 临床 AI 与外部 AI 接力/识图编排已独立抽离至 ClinicalAiCoordinator，职责清晰易维护。
 */
class LiteWorkspaceViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val KEY_PENDING_EXPORT_TEMPLATES_PATH = "pending_export_templates_path"
        private const val KEY_PENDING_EXPORT_MARKDOWN_PATH = "pending_export_markdown_path"
        private const val KEY_PENDING_EXPORT_LOG_PATH = "pending_export_log_path"
    }

    private val vmScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiEvents = Channel<WorkspaceUiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    val outputController = OutputSessionController(vmScope)

    fun emitToast(message: String, isLong: Boolean = false) {
        _uiEvents.trySend(WorkspaceUiEvent.ShowToast(message, isLong))
    }

    fun emitApplyUnicodeMode(mode: Int, rememberWinPreferred: Boolean = false) {
        _uiEvents.trySend(WorkspaceUiEvent.ApplyUnicodeMode(mode, rememberWinPreferred))
    }

    // SAF 待导出临时文件路径
    var pendingExportTemplatesPath: String?
        get() = savedStateHandle[KEY_PENDING_EXPORT_TEMPLATES_PATH]
        set(value) { savedStateHandle[KEY_PENDING_EXPORT_TEMPLATES_PATH] = value }

    var pendingExportMarkdownPath: String?
        get() = savedStateHandle[KEY_PENDING_EXPORT_MARKDOWN_PATH]
        set(value) { savedStateHandle[KEY_PENDING_EXPORT_MARKDOWN_PATH] = value }

    var pendingExportLogPath: String?
        get() = savedStateHandle[KEY_PENDING_EXPORT_LOG_PATH]
        set(value) { savedStateHandle[KEY_PENDING_EXPORT_LOG_PATH] = value }

    // 主界面导航与极简草稿
    var selectedTab by mutableIntStateOf(LiteTabs.INPUT)
    var textValue by mutableStateOf(TextFieldValue(""))
    var lastSeenClipId by mutableLongStateOf(0L)

    // 全屏二级界面状态（默认直接落在「入院」，不再提供无意义的「全部」堆积视图）
    var selectedWorkspaceStage by mutableStateOf(RecordStage.ADMISSION)
    var expandedCourseGroupId by mutableStateOf<String?>(null)
    var courseSortAscending by mutableStateOf(true)
    var inspectingPatientId by mutableStateOf<String?>(null)
    var expandedBlockTarget by mutableStateOf<Pair<String, String>?>(null)
    var showMinimalFullscreenEditor by mutableStateOf(false)
    var showRuntimeLogScreen by mutableStateOf(false)
    var showAiSettingsScreen by mutableStateOf(false)
    var settingsSubPage by mutableStateOf<SettingsSubPage?>(null)

    // 弹窗 / 底部抽屉状态
    var showQuickModeSheet by mutableStateOf(false)
    var showOfflineDeploySheet by mutableStateOf(false)
    var offlineDeployInitialOptionId by mutableStateOf<String?>(null)
    var addDatedRecordStage by mutableStateOf<RecordStage?>(null)
    var editingCourseGroup by mutableStateOf<Pair<String, CourseNoteGroup>?>(null)
    var templatePickerMode by mutableStateOf<TemplatePickerMode?>(null)
    var pickerDeptId by mutableStateOf("")
    var pickerDiseaseId by mutableStateOf("")
    var pickerCategoryId by mutableStateOf("")
    var pickerPreferredStage by mutableStateOf<RecordStage?>(null)
    var templateSubSheet by mutableStateOf<TemplateSubSheet?>(null)
    var inspectingClipItem by mutableStateOf<ReceivedClipboardItem?>(null)
    var showClearInboxConfirm by mutableStateOf(false)
    var phraseEditorIndex by mutableStateOf<Int?>(null)
    var showPatientSwitcher by mutableStateOf(false)
    var blockTitleSheetMode by mutableStateOf<BlockTitleMode?>(null)
    var patientMetaSheetMode by mutableStateOf<PatientMetaMode?>(null)
    var pendingDangerAction by mutableStateOf<DangerAction?>(null)
    var pendingTemplateImportPreview by mutableStateOf<TemplateImportPreview?>(null)
    var showStopOutputBackDialog by mutableStateOf(false)
    var showDevlogDigestSheet by mutableStateOf(false)
    var pendingHookFallbackSend by mutableStateOf<PendingHookFallbackSend?>(null)
    var hookFallbackConfirmedThisSession by mutableStateOf(false)
    var clinicalInboxPickerTarget by mutableStateOf<ClinicalIntakeTarget?>(null)
    var clinicalIntakeStagedImages by mutableStateOf<List<ReceivedClipboardItem>>(emptyList())
    var admissionAttachedImages by mutableStateOf<Map<String, List<ReceivedClipboardItem>>>(emptyMap())
    var dailyCourseAttachedImages by mutableStateOf<Map<String, List<ReceivedClipboardItem>>>(emptyMap())
    var dailyCourseDrafts by mutableStateOf<Map<String, String>>(emptyMap())
    var blockAttachedImages by mutableStateOf<Map<String, List<ReceivedClipboardItem>>>(emptyMap())
    var autoAdvanceAfterBlockSend by mutableStateOf(false)
    var careLevelQuickSheetPatientId by mutableStateOf<String?>(null)
    var aiSettingsInitialSceneId by mutableStateOf<String?>(null)
        private set

    // 活跃编辑器的 200ms 防抖草稿强制落盘回调
    private val activeDraftFlushers = LinkedHashMap<String, () -> Unit>()

    fun registerDraftFlusher(key: String, flusher: () -> Unit) {
        activeDraftFlushers[key] = flusher
    }

    fun unregisterDraftFlusher(key: String, flusher: () -> Unit) {
        if (activeDraftFlushers[key] === flusher) {
            activeDraftFlushers.remove(key)
        }
    }

    fun updateDailyCourseDraft(groupId: String, raw: String) {
        if (groupId.isBlank()) return
        dailyCourseDrafts = if (raw.isEmpty()) dailyCourseDrafts - groupId else dailyCourseDrafts + (groupId to raw)
    }

    fun flushPendingDrafts() {
        activeDraftFlushers.values.toList().forEach { it.invoke() }
    }

    // 独立临床 AI 与外部接力编排协调器
    internal val aiCoordinator = ClinicalAiCoordinator(
        scope = vmScope,
        getQuickText = { textValue },
        setQuickText = { textValue = it },
        flushPendingDrafts = ::flushPendingDrafts,
        onEmitToast = ::emitToast,
        onOpenAiSettings = ::openAiSettings,
        onSwitchToInputTab = { selectedTab = LiteTabs.INPUT }
    )

    // AI 与接力兼容转发属性（保持调用方零破坏）
    var pendingVisionAiRelayImages: List<ReceivedClipboardItem>?
        get() = aiCoordinator.pendingVisionAiRelayImages
        set(value) { aiCoordinator.pendingVisionAiRelayImages = value }

    var pendingVisionIntakeTarget: ClinicalIntakeTarget?
        get() = aiCoordinator.pendingVisionIntakeTarget
        set(value) { aiCoordinator.pendingVisionIntakeTarget = value }

    var pendingExternalAiPickerRequest: PendingExternalAiPickerRequest?
        get() = aiCoordinator.pendingExternalAiPickerRequest
        set(value) { aiCoordinator.pendingExternalAiPickerRequest = value }

    val pendingExternalAiRelay: PendingExternalAiRelay?
        get() = aiCoordinator.pendingExternalAiRelay

    var pendingExternalAiReturn: ExternalAiReturnPreview?
        get() = aiCoordinator.pendingExternalAiReturn
        set(value) { aiCoordinator.pendingExternalAiReturn = value }

    var incomingStandaloneShareText: String?
        get() = aiCoordinator.incomingStandaloneShareText
        set(value) { aiCoordinator.incomingStandaloneShareText = value }

    var pendingAiFillConfirm: PendingAiFillConfirm?
        get() = aiCoordinator.pendingAiFillConfirm
        set(value) { aiCoordinator.pendingAiFillConfirm = value }

    val aiPolishing: Boolean get() = aiCoordinator.aiPolishing
    var preAiBackup: Pair<Pair<String, String>, String>?
        get() = aiCoordinator.preAiBackup
        set(value) { aiCoordinator.preAiBackup = value }
    var preQuickAiBackup: String?
        get() = aiCoordinator.preQuickAiBackup
        set(value) { aiCoordinator.preQuickAiBackup = value }
    val blockExternalSyncEvent: BlockExternalSyncEvent get() = aiCoordinator.blockExternalSyncEvent
    val aiBatchBusyScope: BatchAiScope? get() = aiCoordinator.aiBatchBusyScope
    val aiBatchErrorScope: BatchAiScope? get() = aiCoordinator.aiBatchErrorScope
    val aiBatchErrorMessage: String? get() = aiCoordinator.aiBatchErrorMessage
    val batchUndoPatch: BatchUndoPatch? get() = aiCoordinator.batchUndoPatch
    val aiTestingConnection: Boolean get() = aiCoordinator.aiTestingConnection
    var aiTestStatus: Pair<Boolean, String>?
        get() = aiCoordinator.aiTestStatus
        set(value) { aiCoordinator.aiTestStatus = value }
    val aiFetchingModels: Boolean get() = aiCoordinator.aiFetchingModels
    var aiModelsFetchStatus: Pair<Boolean, String>?
        get() = aiCoordinator.aiModelsFetchStatus
        set(value) { aiCoordinator.aiModelsFetchStatus = value }
    var aiFetchedModels: List<String>
        get() = aiCoordinator.aiFetchedModels
        set(value) { aiCoordinator.aiFetchedModels = value }

    /** 任意底部抽屉或确认对话框展开时为 true，供装饰性动效暂停省电 */
    val hasActiveModalOverlay: Boolean
        get() = showQuickModeSheet ||
            showOfflineDeploySheet ||
            outputController.debugReportState != null ||
            addDatedRecordStage != null ||
            editingCourseGroup != null ||
            templateSubSheet != null ||
            inspectingClipItem != null ||
            showClearInboxConfirm ||
            phraseEditorIndex != null ||
            showPatientSwitcher ||
            blockTitleSheetMode != null ||
            patientMetaSheetMode != null ||
            pendingDangerAction != null ||
            pendingTemplateImportPreview != null ||
            showStopOutputBackDialog ||
            showDevlogDigestSheet ||
            clinicalInboxPickerTarget != null ||
            careLevelQuickSheetPatientId != null ||
            aiCoordinator.hasActiveOverlay

    fun restorePersistedExternalAiRelay(context: Context) = aiCoordinator.restorePersistedExternalAiRelay(context)
    fun pruneExpiredExternalAiRelay(nowMs: Long = System.currentTimeMillis()): Boolean = aiCoordinator.pruneExpiredExternalAiRelay(nowMs)
    fun quickAiError(): String? = aiCoordinator.quickAiError()
    fun blockAiError(patientId: String, blockId: String): String? = aiCoordinator.blockAiError(patientId, blockId)
    fun isPatientAiBusy(patientId: String): Boolean = aiCoordinator.isPatientAiBusy(patientId)
    fun dismissAiPolishError() = aiCoordinator.dismissAiPolishError()
    fun dismissBatchAiError() = aiCoordinator.dismissBatchAiError()

    fun applyConflictAiBlockResult(
        context: Context,
        conflict: PendingAiFillConfirm.BlockConflict,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.applyConflictAiBlockResult(context, conflict, onToast)

    fun confirmTemplateImport(
        context: Context,
        policy: TemplateImportConflictPolicy,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val preview = pendingTemplateImportPreview ?: return
        pendingTemplateImportPreview = null
        val count = ClinicalTemplateStore.commitImport(context.applicationContext, preview.departments, policy)
        sanitizePickerSelection(ClinicalTemplateStore.departments.value)
        val suffix = if (policy == TemplateImportConflictPolicy.COPY_AS_NEW) "（冲突项已存为副本）" else ""
        onToast("已成功导入 $count 个科室模板库$suffix", true)
    }

    fun openAiSettings(cachedModels: List<String>, expandSceneId: String? = null) {
        aiCoordinator.aiTestStatus = null
        aiCoordinator.aiModelsFetchStatus = null
        aiCoordinator.aiFetchedModels = cachedModels
        aiSettingsInitialSceneId = expandSceneId
        showAiSettingsScreen = true
    }

    fun closeAiSettings() {
        aiCoordinator.cancelSettingsJobs()
        aiSettingsInitialSceneId = null
        showAiSettingsScreen = false
    }

    fun openTemplatePicker(
        mode: TemplatePickerMode,
        seedDeptId: String? = null,
        seedDiseaseId: String? = null,
        preferredStage: RecordStage? = null
    ) {
        val dept = ClinicalTemplateStore.findDepartment(seedDeptId)
        val dis = ClinicalTemplateStore.findDisease(dept.id, seedDiseaseId)
        pickerDeptId = dept.id
        pickerDiseaseId = dis.id
        pickerPreferredStage = preferredStage
        pickerCategoryId = preferredStage?.let { st ->
            dis.categories.firstOrNull { it.stage == st }?.id
        } ?: dis.categories.firstOrNull()?.id.orEmpty()
        templatePickerMode = mode
    }

    fun sanitizePickerSelection(departments: List<DepartmentNode>) {
        val dept = departments.firstOrNull { it.id == pickerDeptId } ?: departments.firstOrNull()
        val dis = dept?.diseases?.firstOrNull { it.id == pickerDiseaseId }
            ?: dept?.diseases?.firstOrNull { it.isGeneral }
            ?: dept?.diseases?.firstOrNull()
        val cat = dis?.categories?.firstOrNull { it.id == pickerCategoryId }
            ?: dis?.categories?.firstOrNull()
        pickerDeptId = dept?.id.orEmpty()
        pickerDiseaseId = dis?.id.orEmpty()
        pickerCategoryId = cat?.id.orEmpty()
    }

    fun onManualQuickTextChange(next: TextFieldValue) {
        if (next.text != textValue.text) {
            aiCoordinator.onManualQuickTextEdited()
        }
        textValue = next
    }

    fun onManualBlockContentEdited(patientId: String, blockId: String) =
        aiCoordinator.onManualBlockContentEdited(patientId, blockId)

    fun onBlocksRemoved(patientId: String, removedBlockIds: Set<String>) {
        if (expandedBlockTarget?.first == patientId && expandedBlockTarget?.second in removedBlockIds) {
            expandedBlockTarget = null
        }
        val removedKeys = removedBlockIds.map { "$patientId:$it" }.toSet()
        if (removedKeys.any { it in blockAttachedImages }) {
            blockAttachedImages = blockAttachedImages - removedKeys
        }
        aiCoordinator.onBlocksRemoved(patientId, removedBlockIds)
    }

    fun appendStagedIntakeImages(newItems: List<ReceivedClipboardItem>) {
        if (newItems.isEmpty()) return
        val existingIds = clinicalIntakeStagedImages.map { it.id }.toHashSet()
        val merged = clinicalIntakeStagedImages.toMutableList()
        for (item in newItems) {
            if (item.isImage && existingIds.add(item.id)) {
                merged.add(item)
            }
        }
        clinicalIntakeStagedImages = merged
    }

    fun toggleStagedIntakeImage(item: ReceivedClipboardItem) {
        if (!item.isImage) return
        val cur = clinicalIntakeStagedImages
        clinicalIntakeStagedImages = if (cur.any { it.id == item.id }) {
            cur.filterNot { it.id == item.id }
        } else {
            cur + item
        }
    }

    fun removeStagedIntakeImage(imageId: Long) {
        clinicalIntakeStagedImages = clinicalIntakeStagedImages.filterNot { it.id == imageId }
    }

    fun appendPendingVisionImages(newItems: List<ReceivedClipboardItem>) {
        val cur = pendingVisionAiRelayImages ?: return
        val existingIds = cur.map { it.id }.toHashSet()
        val merged = cur.toMutableList()
        for (item in newItems) {
            if (item.isImage && existingIds.add(item.id)) {
                merged.add(item)
            }
        }
        pendingVisionAiRelayImages = merged
    }

    fun setAdmissionAttachments(patientId: String, images: List<ReceivedClipboardItem>) {
        val clean = images.filter { it.isImage }.distinctBy { it.id }
        admissionAttachedImages = if (clean.isEmpty()) {
            admissionAttachedImages - patientId
        } else {
            admissionAttachedImages + (patientId to clean)
        }
    }

    fun removeAdmissionAttachment(patientId: String, imageId: Long) {
        val next = admissionAttachedImages[patientId].orEmpty().filterNot { it.id == imageId }
        setAdmissionAttachments(patientId, next)
    }

    fun setDailyCourseAttachments(groupId: String, images: List<ReceivedClipboardItem>) {
        val clean = images.filter { it.isImage }.distinctBy { it.id }
        dailyCourseAttachedImages = if (clean.isEmpty()) {
            dailyCourseAttachedImages - groupId
        } else {
            dailyCourseAttachedImages + (groupId to clean)
        }
    }

    fun removeDailyCourseAttachment(groupId: String, imageId: Long) {
        val next = dailyCourseAttachedImages[groupId].orEmpty().filterNot { it.id == imageId }
        setDailyCourseAttachments(groupId, next)
    }

    fun setBlockAttachments(patientId: String, blockId: String, images: List<ReceivedClipboardItem>) {
        val key = "$patientId:$blockId"
        val clean = images.filter { it.isImage }.distinctBy { it.id }
        blockAttachedImages = if (clean.isEmpty()) {
            blockAttachedImages - key
        } else {
            blockAttachedImages + (key to clean)
        }
    }

    fun removeBlockAttachment(patientId: String, blockId: String, imageId: Long) {
        val key = "$patientId:$blockId"
        val next = blockAttachedImages[key].orEmpty().filterNot { it.id == imageId }
        setBlockAttachments(patientId, blockId, next)
    }

    fun onPatientRemoved(patientId: String) {
        if (inspectingPatientId == patientId) inspectingPatientId = null
        if (expandedBlockTarget?.first == patientId) expandedBlockTarget = null
        if (careLevelQuickSheetPatientId == patientId) careLevelQuickSheetPatientId = null
        admissionAttachedImages = admissionAttachedImages - patientId
        blockAttachedImages = blockAttachedImages.filterKeys { !it.startsWith("$patientId:") }
        aiCoordinator.onPatientRemoved(patientId)
    }

    fun onAllPatientsCleared() {
        inspectingPatientId = null
        expandedBlockTarget = null
        selectedWorkspaceStage = RecordStage.ADMISSION
        expandedCourseGroupId = null
        careLevelQuickSheetPatientId = null
        admissionAttachedImages = emptyMap()
        dailyCourseAttachedImages = emptyMap()
        dailyCourseDrafts = emptyMap()
        blockAttachedImages = emptyMap()
        aiCoordinator.onAllPatientsCleared()
    }

    // AI / Relay 委托方法
    fun handleExternalAiPickerChoice(context: Context, choice: ExternalAiDispatchChoice, onToast: (String, Boolean) -> Unit = ::emitToast) =
        aiCoordinator.handleExternalAiPickerChoice(context, choice, onToast)

    fun tryAutoDetectExternalAiClipboardReply(clipboardText: String) =
        aiCoordinator.tryAutoDetectExternalAiClipboardReply(clipboardText)

    fun openExternalAiReturnFromClipboard(clipboardText: String, onToast: (String, Boolean) -> Unit = ::emitToast) =
        aiCoordinator.openExternalAiReturnFromClipboard(clipboardText, onToast)

    fun receiveSharedTextFromExternalApp(rawText: String, onToast: (String, Boolean) -> Unit = ::emitToast) =
        aiCoordinator.receiveSharedTextFromExternalApp(rawText)

    fun launchVisionAiRelay(
        context: Context,
        imageItems: List<ReceivedClipboardItem>,
        app: ExternalAiApp,
        promptText: String,
        copyOnly: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.launchVisionAiRelay(context, imageItems, app, promptText, copyOnly, onToast = onToast)

    fun relaunchPendingExternalAiRelay(
        context: Context,
        overrideApp: ExternalAiApp? = null,
        copyOnly: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.relaunchPendingExternalAiRelay(context, overrideApp, copyOnly, onToast)

    fun dismissExternalAiReturn(rememberClipAsDismissed: Boolean = true) =
        aiCoordinator.dismissExternalAiReturn(rememberClipAsDismissed)

    fun cancelPendingExternalAiRelay() = aiCoordinator.cancelPendingExternalAiRelay()

    fun applyIncomingSharedTextToBlock(
        context: Context,
        patientId: String,
        blockId: String,
        cleanedText: String,
        append: Boolean,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.applyIncomingSharedTextToBlock(context, patientId, blockId, cleanedText, append, onToast)

    fun applyVisionTextToClinicalDestination(
        context: Context,
        destinationKind: String,
        text: String,
        preferredPatientId: String = "",
        preferredBlockId: String = "",
        onToast: (String, Boolean) -> Unit = ::emitToast
    ): Boolean = aiCoordinator.applyVisionTextToClinicalDestination(
        context, destinationKind, text, preferredPatientId, preferredBlockId, onToast
    )

    fun applyExternalAiReturn(
        context: Context,
        editedPlainText: String,
        overwriteExistingOverride: Boolean? = null,
        minimalMode: Boolean = true,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.applyExternalAiReturn(context, editedPlainText, overwriteExistingOverride, minimalMode, onToast)

    fun startQuickAiPolish(context: Context, rawText: String, forceExternalPicker: Boolean = false, onToast: (String, Boolean) -> Unit = ::emitToast) =
        aiCoordinator.startQuickAiPolish(context, rawText, forceExternalPicker, onToast)

    fun undoQuickAiPolish(onToast: (String, Boolean) -> Unit = ::emitToast) =
        aiCoordinator.undoQuickAiPolish(onToast)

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
        attachedImages: List<ReceivedClipboardItem> = blockAttachedImages["$patientId:$blockId"].orEmpty(),
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.startAiPolishForBlock(
        context, patientId, blockId, deptDiseaseLabel, blockTitle, templateHint, qcItems, rawDraft,
        stage, sectionKey, aiSceneMode, aiContextFlags, admissionContext, prelimDxContext,
        firstCourseContext, firstCourseDdxContext, currentCourseFindings, allCoursesContext,
        recentCoursesContext, dischargeRecordContext, structuredFindingsContext, hasDischargeCourse,
        courseTitle, careLevel, forceExternalPicker, attachedImages, onToast
    )

    fun requestAdmissionAiParse(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        disease: DiseaseNode,
        forceExternalPicker: Boolean = false,
        attachedImages: List<ReceivedClipboardItem> = admissionAttachedImages[patient.id].orEmpty(),
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.requestAdmissionAiParse(context, patient, deptDiseaseLabel, disease, forceExternalPicker, attachedImages, onToast)

    fun executeAdmissionAiParse(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        rawCapture: String,
        templates: List<BlockTemplateNode>,
        overwriteExisting: Boolean,
        forceExternalPicker: Boolean = false,
        attachedImages: List<ReceivedClipboardItem> = admissionAttachedImages[patientId].orEmpty(),
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.executeAdmissionAiParse(context, patientId, deptDiseaseLabel, rawCapture, templates, overwriteExisting, forceExternalPicker, attachedImages, onToast)

    fun requestFirstCourseAiGenerate(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.requestFirstCourseAiGenerate(context, patient, deptDiseaseLabel, group, forceExternalPicker, onToast)

    fun executeFirstCourseAiGenerate(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        admissionSummary: String,
        overwriteExisting: Boolean,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.executeFirstCourseAiGenerate(context, patientId, deptDiseaseLabel, group, admissionSummary, overwriteExisting, forceExternalPicker, onToast)

    fun requestDailyCourseAiSplit(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        rawCapture: String,
        forceExternalPicker: Boolean = false,
        attachedImages: List<ReceivedClipboardItem> = dailyCourseAttachedImages[group.groupId].orEmpty(),
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.requestDailyCourseAiSplit(context, patient, deptDiseaseLabel, group, rawCapture, forceExternalPicker, attachedImages, onToast)

    fun requestDatedGroupAiGenerate(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.requestDatedGroupAiGenerate(context, patient, deptDiseaseLabel, group, forceExternalPicker, onToast)

    fun triggerAutoAiForNewCommGroup(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        groupId: String,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.triggerAutoAiForNewCommGroup(context, patientId, deptDiseaseLabel, groupId, onToast)

    fun executeGroupSingleBlockAiGenerate(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        targetBlock: PatientBlock,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) = aiCoordinator.executeGroupSingleBlockAiGenerate(context, patientId, deptDiseaseLabel, group, targetBlock, forceExternalPicker, onToast)

    fun cancelBatchAi() = aiCoordinator.cancelBatchAi()
    fun undoBatchAi(context: Context, onToast: (String, Boolean) -> Unit = ::emitToast) = aiCoordinator.undoBatchAi(context, onToast)
    fun cancelAiPolish() = aiCoordinator.cancelAiPolish()
    fun undoAiPolish(context: Context, onToast: (String, Boolean) -> Unit = ::emitToast) = aiCoordinator.undoAiPolish(context, onToast)
    fun testAiConnection(draftConfig: AiPolishConfig, onToast: (String, Boolean) -> Unit = ::emitToast) = aiCoordinator.testAiConnection(draftConfig, onToast)
    fun fetchAiModels(context: Context, baseUrl: String, apiKey: String, onToast: (String, Boolean) -> Unit = ::emitToast) = aiCoordinator.fetchAiModels(context, baseUrl, apiKey, onToast)

    override fun onCleared() {
        outputController.cancelAll()
        vmScope.cancel()
        super.onCleared()
    }
}
