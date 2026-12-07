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

sealed class PendingAiFillConfirm {
    data class AdmissionParse(
        val patientId: String,
        val deptDiseaseLabel: String,
        val rawCapture: String,
        val templates: List<BlockTemplateNode>,
        val filledCount: Int
    ) : PendingAiFillConfirm()

    data class FirstCourseGenerate(
        val patientId: String,
        val deptDiseaseLabel: String,
        val group: CourseNoteGroup,
        val admissionSummary: String,
        val filledCount: Int
    ) : PendingAiFillConfirm()

    data class GroupSingleBlockGenerate(
        val patientId: String,
        val deptDiseaseLabel: String,
        val group: CourseNoteGroup,
        val targetBlock: PatientBlock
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
            pendingAiFillConfirm != null ||
            pendingTemplateImportPreview != null ||
            showStopOutputBackDialog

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
    /** 仅在 AI 回填 / 撤销等外部修改分块正文时递增，供编辑器精准同步而不打断用户输入法光标 */
    var blockExternalSyncVersion by mutableLongStateOf(0L)
        private set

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
        blockExternalSyncVersion++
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
    }

    fun onPatientRemoved(patientId: String) {
        if (inspectingPatientId == patientId) inspectingPatientId = null
        if (expandedBlockTarget?.first == patientId) expandedBlockTarget = null
        if (preAiBackup?.first?.first == patientId) preAiBackup = null
        if (batchUndoPatch?.patientId == patientId) batchUndoPatch = null
        if (aiBatchErrorScope?.patientId == patientId) dismissBatchAiError()
        if (aiBatchBusyScope?.patientId == patientId) cancelBatchAi()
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
    }

    fun startQuickAiPolish(
        context: Context,
        rawText: String,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiPolishing) return
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!cfg.isConfigured) {
            openAiSettings(cfg.cachedModels)
            onToast("请先填入 DeepSeek / OpenAI 兼容 API Key", false)
            return
        }
        if (rawText.isBlank()) {
            onToast("输入框为空，请先输入或粘贴需要润色的文字", false)
            return
        }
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
                aiPolishing = false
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiPolishing) return
        if (isPatientAiBusy(patientId)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!cfg.isConfigured) {
            openAiSettings(cfg.cachedModels)
            onToast("请先填入 DeepSeek / OpenAI 兼容 API Key", false)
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
        val scopeKey = "$patientId:$blockId"
        val startedUpdatedAtMs = PatientNotesStore.state.value.patients
            .firstOrNull { it.id == patientId }
            ?.blocks?.firstOrNull { it.id == blockId }
            ?.updatedAtMs ?: -1L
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
                    // 撤销快照记录写回瞬间的真实内容，防止偏差
                    preAiBackup = (patientId to blockId) to latestBlock.content
                    PatientNotesStore.updateBlock(
                        context = app,
                        patientId = patientId,
                        blockId = blockId,
                        content = polished
                    )
                    blockExternalSyncVersion++
                    onToast("AI 处理完成，请核对临床事实后再发送", false)
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        aiPolishErrorScope = scopeKey
                        aiPolishErrorMessage = err.message ?: "AI 处理失败"
                    }
                }
            } finally {
                aiPolishing = false
                aiPolishTargetPatientId = null
            }
        }
    }

    fun requestAdmissionAiParse(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        disease: DiseaseNode,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!cfg.isConfigured) {
            openAiSettings(cfg.cachedModels)
            onToast("请先填入 DeepSeek / OpenAI 兼容 API Key", false)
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
                filledCount = existingFilled
            )
        } else {
            executeAdmissionAiParse(app, patient.id, deptDiseaseLabel, raw, templates, overwriteExisting = true, onToast = onToast)
        }
    }

    fun executeAdmissionAiParse(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        rawCapture: String,
        templates: List<BlockTemplateNode>,
        overwriteExisting: Boolean,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val scope = BatchAiScope(patientId = patientId, scopeTag = "admission")
        dismissBatchAiError()
        aiBatchBusyScope = scope
        aiBatchJob?.cancel()
        val targets = templates.map { tpl ->
            AdmissionTargetBlock(
                sectionKey = tpl.sectionKey.ifBlank { tpl.title },
                title = tpl.title,
                templateHint = tpl.promptText,
                isTemplateStandardized = tpl.sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS
            )
        }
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

    fun requestFirstCourseAiGenerate(
        context: Context,
        patient: PatientRecord,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!cfg.isConfigured) {
            openAiSettings(cfg.cachedModels)
            onToast("请先填入 DeepSeek / OpenAI 兼容 API Key", false)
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
                filledCount = existingFilled
            )
        } else {
            executeFirstCourseAiGenerate(app, patient.id, deptDiseaseLabel, group, admSummary, overwriteExisting = true, onToast = onToast)
        }
    }

    fun executeFirstCourseAiGenerate(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        admissionSummary: String,
        overwriteExisting: Boolean,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val scope = BatchAiScope(patientId = patientId, scopeTag = group.groupId)
        dismissBatchAiError()
        aiBatchBusyScope = scope
        aiBatchJob?.cancel()
        val summaryHint = group.blocks.firstOrNull { it.sectionKey == SectionKeys.CASE_SUMMARY }?.templateHint.orEmpty()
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
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        if (group.stage == RecordStage.COURSE) {
            requestFirstCourseAiGenerate(context, patient, deptDiseaseLabel, group, onToast)
            return
        }
        if (aiBatchBusyScope != null || isPatientAiBusy(patient.id)) {
            onToast("当前患者已有 AI 任务在进行中，请稍候或先取消", false)
            return
        }
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        if (!cfg.isConfigured) {
            openAiSettings(cfg.cachedModels, com.hidble.phonekeyboard.clinical.AiSceneModes.ASSESS_COMM)
            onToast("请先填入 DeepSeek / OpenAI 兼容 API Key", false)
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
                targetBlock = targetBlock
            )
        } else {
            executeGroupSingleBlockAiGenerate(app, patient.id, deptDiseaseLabel, group, targetBlock, onToast)
        }
    }

    /** 新建「入院首次谈话 / 出院前沟通」且开启自动生成开关时自动触发 AI（未配置或无前文时静默保留预设底稿） */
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
        if (!cfg.isConfigured) {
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
        executeGroupSingleBlockAiGenerate(app, patientId, deptDiseaseLabel, group, targetBlock, onToast)
    }

    fun executeGroupSingleBlockAiGenerate(
        context: Context,
        patientId: String,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        targetBlock: PatientBlock,
        onToast: (String, Boolean) -> Unit = ::emitToast
    ) {
        val app = context.applicationContext
        val cfg = AiPolishStore.current(app)
        val patient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId } ?: return
        val scope = BatchAiScope(patientId = patientId, scopeTag = group.groupId)
        dismissBatchAiError()
        aiBatchBusyScope = scope
        aiBatchJob?.cancel()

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
                    blockExternalSyncVersion++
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

    fun cancelBatchAi() {
        aiBatchJob?.cancel()
        aiBatchJob = null
        aiBatchBusyScope = null
    }

    fun undoBatchAi(context: Context, onToast: (String, Boolean) -> Unit = ::emitToast) {
        val patch = batchUndoPatch ?: return
        PatientNotesStore.applyBatchUndoPatch(context.applicationContext, patch)
        batchUndoPatch = null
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
        blockExternalSyncVersion++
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
                aiTestingConnection = false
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
                aiFetchingModels = false
            }
        }
    }

    override fun onCleared() {
        outputController.cancelAll()
        vmScope.cancel()
        super.onCleared()
    }
}
