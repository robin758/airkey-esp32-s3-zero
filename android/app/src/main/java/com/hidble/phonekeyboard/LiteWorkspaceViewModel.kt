package com.hidble.phonekeyboard

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.hidble.phonekeyboard.clinical.AdmissionTargetBlock
import com.hidble.phonekeyboard.clinical.AiExecutionMode
import com.hidble.phonekeyboard.clinical.AiPolishClient
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.ClinicalTemplateStore
import com.hidble.phonekeyboard.clinical.CourseTargetBlock
import com.hidble.phonekeyboard.clinical.DepartmentNode
import com.hidble.phonekeyboard.clinical.DiseaseNode
import com.hidble.phonekeyboard.clinical.DocCategoryNode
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
import com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy
import com.hidble.phonekeyboard.clinical.TemplateImportPreview
import com.hidble.phonekeyboard.ui.expressive.LiteTabs
import com.hidble.phonekeyboard.ui.expressive.SettingsSubPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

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
    val apiFallbackAction: (() -> Unit)? = null
)

sealed class PendingAiFillConfirm {
    data class AdmissionParse(
        val patientId: String,
        val deptDiseaseLabel: String,
        val rawCapture: String,
        val templates: List<BlockTemplateNode>,
        val filledCount: Int,
        val forceExternalPicker: Boolean = false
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

/**
 * Airkey 工作台状态与 AI 协程管理 ViewModel：
 * - 跨越配置重建保留草稿输入、SAF 待导出载荷、导航状态与进行中的输出/AI 会话；
 * - 严格按 (patientId, scopeTag) 隔离批量 AI 状态与报错，防止跨患者/跨病程误显；
 * - 自动在手动编辑/删块/删患者时失效对应撤销快照，并用增量 BatchUndoPatch 保护后续编辑。
 */
/** 发送前防乱码确认载荷：当无剪贴板助手在线且仍处于兜底「钩子模式」时先拦一道 */
data class PendingHookFallbackSend(
    val rawText: String,
    val taskTitle: String,
    val detectedOs: String?
)

/** 精准携带目标患者、分块 ID 与最新正文的外部同步事件，消除 StateFlow 帧差与跨块回滚竞态 */
data class BlockExternalSyncEvent(
    val version: Long = 0L,
    val patientId: String = "",
    val updatedBlocks: Map<String, String> = emptyMap()
)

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

    // SAF 待导出临时文件路径（通过 SavedStateHandle 持久化，防止拉起系统文件选择器期间进程被杀导致静默留空文件）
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

    // 全屏二级界面状态
    var selectedWorkspaceStage by mutableStateOf<RecordStage?>(null)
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
    var phraseEditorIndex by mutableStateOf<Int?>(null) // null=关闭, -1=新增, >=0=编辑
    var showPatientSwitcher by mutableStateOf(false)
    var blockTitleSheetMode by mutableStateOf<BlockTitleMode?>(null)
    var patientMetaSheetMode by mutableStateOf<PatientMetaMode?>(null)
    var pendingDangerAction by mutableStateOf<DangerAction?>(null)
    var pendingAiFillConfirm by mutableStateOf<PendingAiFillConfirm?>(null)
    var pendingTemplateImportPreview by mutableStateOf<TemplateImportPreview?>(null)
    var showStopOutputBackDialog by mutableStateOf(false)
    var showDevlogDigestSheet by mutableStateOf(false)
    var pendingHookFallbackSend by mutableStateOf<PendingHookFallbackSend?>(null)
    var hookFallbackConfirmedThisSession by mutableStateOf(false)
    var pendingVisionAiRelayImages by mutableStateOf<List<ReceivedClipboardItem>?>(null)

    // 外部 AI App 接力状态（快捷选 App 面板 / 等待回程任务 / 回程预览确认 / 无挂起接力时的系统分享接收）
    private var relayAppContext: Context? = null
    var pendingExternalAiPickerRequest by mutableStateOf<PendingExternalAiPickerRequest?>(null)
    var pendingExternalAiRelay by mutableStateOf<PendingExternalAiRelay?>(null)
        private set
    var pendingExternalAiReturn by mutableStateOf<ExternalAiReturnPreview?>(null)
    var incomingStandaloneShareText by mutableStateOf<String?>(null)

    private fun updatePendingExternalAiRelay(context: Context?, next: PendingExternalAiRelay?) {
        val app = context?.applicationContext ?: relayAppContext
        if (app != null) relayAppContext = app
        pendingExternalAiRelay = next
        if (app != null) {
            if (next != null) ExternalAiRelayPersistence.save(app, next)
            else ExternalAiRelayPersistence.clear(app)
        }
    }

    /** 冷启动/重建后恢复磁盘暂存的未过期接力任务，防止国产 ROM 杀后台丢失 JSON 拆块上下文 */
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

    /** 清理超过 30 分钟的过期挂起接力，避免顶部悬浮条永久驻留或继续读取剪贴板 */
    fun pruneExpiredExternalAiRelay(nowMs: Long = System.currentTimeMillis()): Boolean {
        val relay = pendingExternalAiRelay ?: return false
        if (nowMs - relay.createdAtMs > ExternalAiRelayHelper.AUTO_DETECT_MAX_AGE_MS) {
            cancelPendingExternalAiRelay()
            return true
        }
        return false
    }

    /** 任意底部抽屉或确认对话框展开时为 true，供装饰性动效暂停省电 */
    val hasActiveModalOverlay: Boolean
        get() = showQuickModeSheet ||
            showOfflineDeploySheet ||
            outputController.debugReportState != null ||
            addDatedRecordStage != null ||
            editingCourseGroup != null ||
            templateSubSheet != null ||
            inspectingClipItem != null ||
            pendingVisionAiRelayImages != null ||
            showClearInboxConfirm ||
            phraseEditorIndex != null ||
            showPatientSwitcher ||
            blockTitleSheetMode != null ||
            patientMetaSheetMode != null ||
            pendingDangerAction != null ||
            pendingAiFillConfirm != null ||
            pendingTemplateImportPreview != null ||
            showStopOutputBackDialog ||
            showDevlogDigestSheet ||
            pendingExternalAiPickerRequest != null ||
            pendingExternalAiReturn != null ||
            incomingStandaloneShareText != null

    // AI 单块/极简润色状态（按目标作用域隔离）
    var aiPolishing by mutableStateOf(false)
        private set
    private var aiPolishTargetPatientId: String? = null
    var aiPolishErrorScope by mutableStateOf<String?>(null)
        private set
    var aiPolishErrorMessage by mutableStateOf<String?>(null)
        private set
    var preAiBackup by mutableStateOf<Pair<Pair<String, String>, String>?>(null)
    var preQuickAiBackup by mutableStateOf<String?>(null)
    /** 仅在 AI 回填 / 撤销等外部修改分块正文时精准下发目标正文，消除 StateFlow 帧差与跨块回滚 */
    var blockExternalSyncEvent by mutableStateOf(BlockExternalSyncEvent())
        private set

    // 活跃编辑器的 200ms 防抖草稿强制落盘回调（在 onPause / 外部 AI 回填 / 分享覆盖前统一刷盘）
    private val activeDraftFlushers = LinkedHashMap<String, () -> Unit>()

    fun registerDraftFlusher(key: String, flusher: () -> Unit) {
        activeDraftFlushers[key] = flusher
    }

    fun unregisterDraftFlusher(key: String, flusher: () -> Unit) {
        if (activeDraftFlushers[key] === flusher) {
            activeDraftFlushers.remove(key)
        }
    }

    fun flushPendingDrafts() {
        activeDraftFlushers.values.toList().forEach { it.invoke() }
    }

    private fun emitBlockExternalSync(patientId: String, updatedBlocks: Map<String, String>) {
        if (updatedBlocks.isEmpty()) return
        blockExternalSyncEvent = BlockExternalSyncEvent(
            version = blockExternalSyncEvent.version + 1L,
            patientId = patientId,
            updatedBlocks = updatedBlocks
        )
    }

    private fun emitBlockExternalSyncFromStore(patientId: String, blockIds: Collection<String>) {
        if (blockIds.isEmpty()) return
        val patient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId } ?: return
        val idSet = blockIds.toSet()
        val updated = LinkedHashMap<String, String>(idSet.size)
        patient.blocks.forEach { blk ->
            if (blk.id in idSet) updated[blk.id] = blk.content
        }
        emitBlockExternalSync(patientId, updated)
    }

    // 批量 AI（入院拆块 / 首程生成）状态（严格绑定 patientId + scopeTag）
    var aiBatchBusyScope by mutableStateOf<BatchAiScope?>(null)
        private set
    var aiBatchErrorScope by mutableStateOf<BatchAiScope?>(null)
        private set
    var aiBatchErrorMessage by mutableStateOf<String?>(null)
        private set
    var batchUndoPatch by mutableStateOf<BatchUndoPatch?>(null)
        private set

    // AI 设置页状态
    var aiTestingConnection by mutableStateOf(false)
        private set
    var aiTestStatus by mutableStateOf<Pair<Boolean, String>?>(null)
    var aiFetchingModels by mutableStateOf(false)
        private set
    var aiModelsFetchStatus by mutableStateOf<Pair<Boolean, String>?>(null)
    var aiFetchedModels by mutableStateOf<List<String>>(emptyList())
    var aiSettingsInitialSceneId by mutableStateOf<String?>(null)
        private set

    private var aiPolishJob: Job? = null
    private var aiBatchJob: Job? = null
    private var aiTestJob: Job? = null
    private var aiFetchModelsJob: Job? = null

    fun quickAiError(): String? = if (aiPolishErrorScope == "quick") aiPolishErrorMessage else null

    /** 统一单块与批量 AI 按 patientId 互斥，避免同一患者并发覆盖写回 */
    fun isPatientAiBusy(patientId: String): Boolean =
        (aiPolishing && aiPolishTargetPatientId == patientId) ||
            aiBatchBusyScope?.patientId == patientId

    fun applyConflictAiBlockResult(
        context: Context,
        conflict: PendingAiFillConfirm.BlockConflict,
        onToast: (String, Boolean) -> Unit = ::emitToast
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

    fun blockAiError(patientId: String, blockId: String): String? =
        if (aiPolishErrorScope == "$patientId:$blockId") aiPolishErrorMessage else null

    fun dismissAiPolishError() {
        aiPolishErrorScope = null
        aiPolishErrorMessage = null
    }

    fun dismissBatchAiError() {
        aiBatchErrorScope = null
        aiBatchErrorMessage = null
    }

    fun openAiSettings(cachedModels: List<String>, expandSceneId: String? = null) {
        aiTestStatus = null
        aiModelsFetchStatus = null
        aiFetchedModels = cachedModels
        aiSettingsInitialSceneId = expandSceneId
        showAiSettingsScreen = true
    }

    fun closeAiSettings() {
        aiTestJob?.cancel()
        aiFetchModelsJob?.cancel()
        aiTestingConnection = false
        aiFetchingModels = false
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
            preQuickAiBackup = null
        }
        textValue = next
    }

    fun onManualBlockContentEdited(patientId: String, blockId: String) {
        if (preAiBackup?.first == (patientId to blockId)) {
            preAiBackup = null
        }
        val patch = batchUndoPatch
        if (patch != null && patch.patientId == patientId &&
            (blockId in patch.previousContents || blockId in patch.addedBlockIds)
        ) {
            batchUndoPatch = null
        }
    }

    fun onBlocksRemoved(patientId: String, removedBlockIds: Set<String>) {
        if (expandedBlockTarget?.first == patientId && expandedBlockTarget?.second in removedBlockIds) {
            expandedBlockTarget = null
        }
        if (preAiBackup?.first?.first == patientId && preAiBackup?.first?.second in removedBlockIds) {
            preAiBackup = null
        }
        val patch = batchUndoPatch
        if (patch != null && patch.patientId == patientId &&
            (removedBlockIds.any { it in patch.previousContents || it in patch.addedBlockIds })
        ) {
            batchUndoPatch = null
        }
        val activeRelayTarget = pendingExternalAiRelay?.target
        if (activeRelayTarget is ExternalAiRelayTarget.SingleBlock &&
            activeRelayTarget.patientId == patientId &&
            activeRelayTarget.blockId in removedBlockIds
        ) {
            cancelPendingExternalAiRelay()
        } else if (activeRelayTarget is ExternalAiRelayTarget.FirstCourseGenerate &&
            activeRelayTarget.patientId == patientId
        ) {
            val stillHasGroup = PatientNotesStore.state.value.patients
                .firstOrNull { it.id == patientId }
                ?.blocks?.any { it.courseGroupId == activeRelayTarget.groupId } == true
            if (!stillHasGroup) {
                cancelPendingExternalAiRelay()
            }
        }
    }

    fun onPatientRemoved(patientId: String) {
        if (inspectingPatientId == patientId) inspectingPatientId = null
        if (expandedBlockTarget?.first == patientId) expandedBlockTarget = null
        if (preAiBackup?.first?.first == patientId) preAiBackup = null
        if (batchUndoPatch?.patientId == patientId) batchUndoPatch = null
        if (aiBatchErrorScope?.patientId == patientId) dismissBatchAiError()
        if (aiBatchBusyScope?.patientId == patientId) cancelBatchAi()
        if (relayBelongsToPatient(pendingExternalAiRelay?.target, patientId)) {
            cancelPendingExternalAiRelay()
        }
    }

    fun onAllPatientsCleared() {
        inspectingPatientId = null
        expandedBlockTarget = null
        selectedWorkspaceStage = null
        expandedCourseGroupId = null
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
        is ExternalAiRelayTarget.QuickInput,
        is ExternalAiRelayTarget.VisionExtract,
        null -> false
    }

    private fun routeExternalAiRequest(
        context: Context,
        cfg: AiPolishConfig,
        request: PendingExternalAiPickerRequest,
        forcePicker: Boolean,
        onToast: (String, Boolean) -> Unit = ::emitToast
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

    /** 处理用户在「手机 AI 接力快捷面板」中的选择 */
    fun handleExternalAiPickerChoice(
        context: Context,
        choice: ExternalAiDispatchChoice,
        onToast: (String, Boolean) -> Unit = ::emitToast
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
                    openAiSettings(cfg.cachedModels)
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val cfg = AiPolishStore.current(context.applicationContext)
        val relay = PendingExternalAiRelay(
            targetApp = app,
            targetAppLabel = if (copyOnly) "外部 AI" else app.label,
            sceneLabel = request.sceneLabel,
            promptText = request.promptText,
            promptFingerprint = ExternalAiRelayHelper.computeTextFingerprint(request.promptText),
            expectJsonBlocks = request.expectJsonBlocks,
            target = request.target
        )
        val launchRes = ExternalAiRelayHelper.launchExternalApp(
            context = context,
            app = app,
            promptText = request.promptText,
            preferShareIntent = cfg.preferShareIntentForRelay,
            copyOnly = copyOnly
        )
        when (launchRes) {
            is ExternalAiLaunchResult.ClipboardFailed -> {
                onToast(launchRes.reason, true)
                return
            }

            is ExternalAiLaunchResult.LaunchedViaShare -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                onToast("已复制并发送至 ${launchRes.appLabel}，生成后点「复制」或「分享回 Airkey」", true)
            }

            is ExternalAiLaunchResult.LaunchedViaAppMain -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                onToast("提示词已复制并打开 ${launchRes.appLabel}，粘贴发送后复制回复切回即可", true)
            }

            is ExternalAiLaunchResult.OpenedSystemChooser -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                val msg = if (launchRes.fallbackFromAppLabel != null) {
                    "未检测到本机安装 ${launchRes.fallbackFromAppLabel}，已复制提示词并打开系统分享"
                } else {
                    "提示词已复制，请选择 AI App 发送，生成后复制或分享回 Airkey"
                }
                onToast(msg, true)
            }

            ExternalAiLaunchResult.CopiedOnly -> {
                updatePendingExternalAiRelay(context, relay)
                pendingExternalAiReturn = null
                onToast("提示词已复制（${request.promptText.length} 字），粘贴到任意 AI App 后复制回复切回即可", true)
            }
        }
    }

    /** 切回前台获得窗口焦点时，静默检查剪贴板是否已有新的外部 AI 回复（排除自身与电脑回传剪贴板） */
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

    /** 用户手动点击顶部横幅「从剪贴板回填」或预览页「重新读取剪贴板」 */
    fun openExternalAiReturnFromClipboard(
        clipboardText: String,
        onToast: (String, Boolean) -> Unit = ::emitToast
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

    /** 接收通过 Android 系统「分享 → 回填到 Airkey 病历」回传的文本 */
    fun receiveSharedTextFromExternalApp(
        rawText: String,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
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

    /** 发起单图或多图「手机 AI 接力识图」，并持久化挂起接力任务以便复制回复后自动回填 */
    fun launchVisionAiRelay(
        context: Context,
        imageItems: List<ReceivedClipboardItem>,
        app: ExternalAiApp,
        promptText: String,
        copyOnly: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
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
        val relay = PendingExternalAiRelay(
            targetApp = app,
            targetAppLabel = appLabel,
            sceneLabel = if (count == 1) "识图提取（1 张图）" else "多图识图提取（${count} 张图）",
            promptText = effectivePrompt,
            promptFingerprint = ExternalAiRelayHelper.computeTextFingerprint(effectivePrompt),
            expectJsonBlocks = false,
            target = ExternalAiRelayTarget.VisionExtract(
                imageCount = count,
                imageIds = validImages.map { it.id }
            )
        )
        updatePendingExternalAiRelay(context, relay)
        pendingExternalAiReturn = null
        pendingVisionAiRelayImages = null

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

    /** 重新复制并再次唤起挂起的接力任务 */
    fun relaunchPendingExternalAiRelay(
        context: Context,
        overrideApp: ExternalAiApp? = null,
        copyOnly: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val relay = pendingExternalAiRelay ?: return
        val targetApp = overrideApp ?: relay.targetApp
        val visionTarget = relay.target as? ExternalAiRelayTarget.VisionExtract
        if (visionTarget != null && visionTarget.imageIds.isNotEmpty()) {
            val imgs = visionTarget.imageIds.mapNotNull { PcClipboardStore.findById(it) }.filter { it.isImage }
            if (imgs.isNotEmpty()) {
                launchVisionAiRelay(
                    context = context,
                    imageItems = imgs,
                    app = targetApp,
                    promptText = relay.promptText,
                    copyOnly = copyOnly,
                    onToast = onToast
                )
                return
            }
        }
        val request = PendingExternalAiPickerRequest(
            sceneLabel = relay.sceneLabel,
            promptText = relay.promptText,
            expectJsonBlocks = relay.expectJsonBlocks,
            target = relay.target,
            apiFallbackAction = null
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

    /** 将独立通过系统分享发回 Airkey 的文本写入指定信息块（支持一键撤销与编辑器光标同步） */
    fun applyIncomingSharedTextToBlock(
        context: Context,
        patientId: String,
        blockId: String,
        cleanedText: String,
        append: Boolean,
        onToast: (String, Boolean) -> Unit = ::emitToast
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

    /** 确认将外部 AI 回复正式回填到目标输入框或病历分块（保留全部冲突校验与撤销能力） */
    fun applyExternalAiReturn(
        context: Context,
        editedPlainText: String,
        overwriteExistingOverride: Boolean? = null,
        onToast: (String, Boolean) -> Unit = ::emitToast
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
                preQuickAiBackup = textValue.text.ifBlank { target.backupText }
                textValue = TextFieldValue(finalText, TextRange(finalText.length))
                cancelPendingExternalAiRelay()
                onToast("已回填 ${relay.targetAppLabel} 结果，可核对后发送到电脑", false)
            }

            is ExternalAiRelayTarget.VisionExtract -> {
                val finalText = editedPlainText.trim()
                if (finalText.isEmpty()) {
                    onToast("提取内容为空，请重新复制或编辑", false)
                    return
                }
                preQuickAiBackup = textValue.text
                textValue = TextFieldValue(finalText, TextRange(finalText.length))
                selectedTab = LiteTabs.INPUT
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
        }
    }

    private fun invalidateOverlappingBatchUndo(patientId: String, blockId: String) {
        val patch = batchUndoPatch ?: return
        if (patch.patientId == patientId &&
            (blockId in patch.previousContents || blockId in patch.addedBlockIds)
        ) {
            batchUndoPatch = null
        }
    }

    fun startQuickAiPolish(
        context: Context,
        rawText: String,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiPolishing) return
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!forceExternalPicker && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            openAiSettings(cfg.cachedModels)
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
                    { executeQuickAiPolishViaApi(app, cfg, rawText, onToast) }
                } else null
            )
            routeExternalAiRequest(context, cfg, request, forcePicker = forceExternalPicker, onToast = onToast)
            return
        }
        executeQuickAiPolishViaApi(app, cfg, rawText, onToast)
    }

    private fun executeQuickAiPolishViaApi(
        app: Context,
        cfg: AiPolishConfig,
        rawText: String,
        onToast: (String, Boolean) -> Unit
    ) {
        dismissAiPolishError()
        aiPolishing = true
        val backup = rawText
        aiPolishJob?.cancel()
        aiPolishJob = vmScope.launch {
            try {
                val result = AiPolishClient.polishQuickText(cfg, rawText)
                result.onSuccess { polished ->
                    preQuickAiBackup = backup
                    textValue = TextFieldValue(polished, TextRange(polished.length))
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

    fun undoQuickAiPolish(onToast: (String, Boolean) -> Unit = ::emitToast) {
        val old = preQuickAiBackup ?: return
        textValue = TextFieldValue(old, TextRange(old.length))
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
        aiSceneMode: String = com.hidble.phonekeyboard.clinical.AiSceneModes.AUTO,
        aiContextFlags: List<String> = emptyList(),
        admissionContext: String = "",
        prelimDxContext: String = "",
        firstCourseContext: String = "",
        firstCourseDdxContext: String = "",
        currentCourseFindings: String = "",
        allCoursesContext: String = "",
        recentCoursesContext: String = "",
        dischargeRecordContext: String = "",
        hasDischargeCourse: Boolean = false,
        courseTitle: String = "",
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiPolishing) return
        if (isPatientAiBusy(patientId)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!forceExternalPicker && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            openAiSettings(cfg.cachedModels)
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
            hasAllCourses = allCoursesContext.isNotBlank() || recentCoursesContext.isNotBlank(),
            hasDischargeRecord = dischargeRecordContext.isNotBlank(),
            hasDischargeCourse = hasDischargeCourse
        )
        if (!resolvedPlan.allowEmptyDraft && rawDraft.isBlank()) {
            onToast(resolvedPlan.missingInputTip ?: "请先在下方正文框输入内容后再点击 AI", false)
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
                hasDischargeCourse = hasDischargeCourse,
                courseTitle = courseTitle,
                onToast = onToast
            )
        }

        if (forceExternalPicker || cfg.isExternalRelayMode) {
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
                hasDischargeCourse = hasDischargeCourse,
                courseTitle = courseTitle
            ).getOrElse { err ->
                onToast(err.message ?: "生成病历提示词失败", false)
                return
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = "病历块 · $blockTitle",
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
                apiFallbackAction = if (cfg.isApiConfigured) runViaApi else null
            )
            routeExternalAiRequest(context, cfg, request, forcePicker = forceExternalPicker, onToast = onToast)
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
        hasDischargeCourse: Boolean,
        courseTitle: String,
        onToast: (String, Boolean) -> Unit
    ) {
        val scopeKey = "$patientId:$blockId"
        dismissAiPolishError()
        aiPolishing = true
        aiPolishTargetPatientId = patientId
        aiPolishJob?.cancel()
        aiPolishJob = vmScope.launch {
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
                    hasDischargeCourse = hasDischargeCourse,
                    courseTitle = courseTitle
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
                    // 撤销快照记录写回瞬间的真实内容，防止偏差；同时作废重叠的整批撤销防回滚覆盖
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

    fun requestAdmissionAiParse(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        disease: DiseaseNode,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!forceExternalPicker && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            openAiSettings(cfg.cachedModels)
            onToast("请先配置 API Key，或切换为「手机 AI 接力」模式", false)
            return
        }
        val raw = patient.admissionRawCapture.trim()
        if (raw.isEmpty()) {
            onToast("请先在上方统一语音采集框录入或粘贴病史内容", false)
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
                forceExternalPicker = forceExternalPicker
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val targets = templates.map { tpl ->
            AdmissionTargetBlock(
                sectionKey = tpl.sectionKey.ifBlank { tpl.title },
                title = tpl.title,
                templateHint = tpl.promptText,
                isTemplateStandardized = tpl.sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS
            )
        }
        val runViaApi: () -> Unit = {
            val scope = BatchAiScope(patientId = patientId, scopeTag = "admission")
            dismissBatchAiError()
            aiBatchBusyScope = scope
            aiBatchJob?.cancel()
            aiBatchJob = vmScope.launch {
                try {
                    val res = AiPolishClient.parseAdmissionCapture(
                        config = cfg,
                        deptDiseaseLabel = deptDiseaseLabel,
                        rawCapture = rawCapture,
                        targets = targets
                    )
                    res.onSuccess { parsedMap ->
                        if (PatientNotesStore.state.value.patients.none { it.id == patientId }) {
                            onToast("原患者档案已删除，已取消回填", false)
                            return@onSuccess
                        }
                        val (patch, updated) = PatientNotesStore.applyParsedAdmissionBlocks(
                            context = app,
                            patientId = patientId,
                            templates = templates,
                            parsedByKeyOrTitle = parsedMap,
                            overwriteExisting = overwriteExisting
                        )
                        batchUndoPatch = patch
                        if (patch != null) {
                            emitBlockExternalSyncFromStore(
                                patientId,
                                patch.previousContents.keys + patch.addedBlockIds
                            )
                        }
                        onToast("已自动拆解填入 $updated 个入院分块，请逐块核对后发送", true)
                    }.onFailure { err ->
                        if (err !is CancellationException) {
                            aiBatchErrorScope = scope
                            aiBatchErrorMessage = err.message ?: "入院病史拆解失败"
                        }
                    }
                } finally {
                    if (aiBatchBusyScope == scope) {
                        aiBatchBusyScope = null
                    }
                }
            }
        }

        if (forceExternalPicker || cfg.isExternalRelayMode) {
            val payload = AiPolishClient.buildAdmissionSplitPrompt(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                rawCapture = rawCapture,
                targets = targets
            ).getOrElse { err ->
                onToast(err.message ?: "生成入院拆块提示词失败", false)
                return
            }
            val request = PendingExternalAiPickerRequest(
                sceneLabel = "入院大框拆解（JSON 多块）",
                promptText = payload.toExternalSingleMessage(),
                expectJsonBlocks = true,
                target = ExternalAiRelayTarget.AdmissionSplit(
                    patientId = patientId,
                    templates = templates,
                    targets = targets,
                    overwriteExisting = overwriteExisting
                ),
                apiFallbackAction = if (cfg.isApiConfigured) runViaApi else null
            )
            routeExternalAiRequest(context, cfg, request, forcePicker = forceExternalPicker, onToast = onToast)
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!forceExternalPicker && !cfg.isExternalRelayMode && !cfg.isApiConfigured) {
            openAiSettings(cfg.cachedModels)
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
        onToast: (String, Boolean) -> Unit = ::emitToast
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
            val scope = BatchAiScope(patientId = patientId, scopeTag = group.groupId)
            dismissBatchAiError()
            aiBatchBusyScope = scope
            aiBatchJob?.cancel()
            aiBatchJob = vmScope.launch {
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
                            aiBatchErrorScope = scope
                            aiBatchErrorMessage = err.message ?: "首程核心块生成失败"
                        }
                    }
                } finally {
                    if (aiBatchBusyScope == scope) {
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

    /**
     * 折叠卡片顶部统一 AI 生成入口：
     * - 首次病程记录 → 联动入院批量生成核心块；
     * - 入院/出院评估、入院/出院医患沟通 → 自动按场景 ⑧ 结合首程或出院记录+全病程生成并支持增量撤销。
     */
    fun requestDatedGroupAiGenerate(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        forceExternalPicker: Boolean = false,
        onToast: (String, Boolean) -> Unit = ::emitToast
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
            openAiSettings(cfg.cachedModels, com.hidble.phonekeyboard.clinical.AiSceneModes.ASSESS_COMM)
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

    /** 新建「入院首次谈话 / 出院前沟通」且开启自动生成开关时自动触发 AI（仅在 API 直连且已配 Key 时自动执行，接力模式不突兀跳出） */
    fun triggerAutoAiForNewCommGroup(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        groupId: String,
        onToast: (String, Boolean) -> Unit = ::emitToast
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val patient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId } ?: return

        val admSummary = PatientNotesStore.buildCompactAdmissionContextSummary(patient, includePrelimDx = true)
        val prelimDx = PatientNotesStore.findFirstCoursePrelimDx(patient)
        val hasRealFirstCourse = PatientNotesStore.hasSubstantiveFirstCourse(patient)
        val firstCourseSummary = if (hasRealFirstCourse) {
            PatientNotesStore.buildFirstCourseContextSummary(patient)
        } else ""
        val firstCourseDdxSummary = if (hasRealFirstCourse) {
            PatientNotesStore.buildFirstCourseDdxBaselineSummary(patient)
        } else ""
        val sameGroupFindings = PatientNotesStore.buildCurrentCourseFindingsSummary(
            patient = patient,
            courseGroupId = group.groupId,
            excludeBlockId = targetBlock.id,
            stage = group.stage
        )
        val allCoursesSummary = PatientNotesStore.buildAllCoursesTimelineSummary(patient)
        val recentCoursesSummary = PatientNotesStore.buildRecentCoursesSummary(patient)
        val dischargeSummary = PatientNotesStore.buildDischargeRecordSummary(patient)
        val hasDischargeCourse = PatientNotesStore.hasFilledDischargeCourse(patient)
        val qcItems = com.hidble.phonekeyboard.clinical.ClinicalQualityGuard.checklistFor(
            sectionKey = targetBlock.sectionKey
        )?.items.orEmpty()
        val previousContent = targetBlock.content
        val startedUpdatedAtMs = targetBlock.updatedAtMs

        val runViaApi: () -> Unit = {
            val scope = BatchAiScope(patientId = patientId, scopeTag = group.groupId)
            dismissBatchAiError()
            aiBatchBusyScope = scope
            aiBatchJob?.cancel()
            aiBatchJob = vmScope.launch {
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
                        admissionContext = admSummary,
                        prelimDxContext = prelimDx,
                        firstCourseContext = firstCourseSummary,
                        firstCourseDdxContext = firstCourseDdxSummary,
                        currentCourseFindings = sameGroupFindings,
                        allCoursesContext = allCoursesSummary,
                        recentCoursesContext = recentCoursesSummary,
                        dischargeRecordContext = dischargeSummary,
                        hasDischargeCourse = hasDischargeCourse,
                        courseTitle = group.title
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
                            aiBatchErrorScope = scope
                            aiBatchErrorMessage = err.message ?: "生成失败"
                        }
                    }
                } finally {
                    if (aiBatchBusyScope == scope) {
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
                admissionContext = admSummary,
                prelimDxContext = prelimDx,
                firstCourseContext = firstCourseSummary,
                firstCourseDdxContext = firstCourseDdxSummary,
                currentCourseFindings = sameGroupFindings,
                allCoursesContext = allCoursesSummary,
                recentCoursesContext = recentCoursesSummary,
                dischargeRecordContext = dischargeSummary,
                hasDischargeCourse = hasDischargeCourse,
                courseTitle = group.title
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

    fun undoBatchAi(context: Context, onToast: (String, Boolean) -> Unit = ::emitToast) {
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

    fun undoAiPolish(context: Context, onToast: (String, Boolean) -> Unit = ::emitToast) {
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        aiTestJob?.cancel()
        aiTestingConnection = true
        aiTestStatus = null
        aiTestJob = vmScope.launch {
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val app = context.applicationContext
        aiFetchModelsJob?.cancel()
        aiFetchingModels = true
        aiModelsFetchStatus = null
        aiFetchModelsJob = vmScope.launch {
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

    override fun onCleared() {
        outputController.cancelAll()
        vmScope.cancel()
        super.onCleared()
    }
}
