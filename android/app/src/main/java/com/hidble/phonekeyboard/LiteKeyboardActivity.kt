package com.hidble.phonekeyboard

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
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
import com.hidble.phonekeyboard.ui.expressive.AddCourseNoteSheet
import com.hidble.phonekeyboard.ui.expressive.AiSettingsScreen
import com.hidble.phonekeyboard.ui.expressive.BlockTitleSheet
import com.hidble.phonekeyboard.ui.expressive.BlockWorkspaceScreen
import com.hidble.phonekeyboard.ui.expressive.CareKeyExpressiveTheme
import com.hidble.phonekeyboard.ui.expressive.ClearInboxConfirmDialog
import com.hidble.phonekeyboard.ui.expressive.ClipboardDetailSheet
import com.hidble.phonekeyboard.ui.expressive.ConfirmDangerDialog
import com.hidble.phonekeyboard.ui.expressive.CreateDocCategorySheet
import com.hidble.phonekeyboard.ui.expressive.DebugDiagnosticsSheet
import com.hidble.phonekeyboard.ui.expressive.DebugReportState
import com.hidble.phonekeyboard.ui.expressive.DepartmentEditSheet
import com.hidble.phonekeyboard.ui.expressive.DiseaseEditSheet
import com.hidble.phonekeyboard.ui.expressive.EditBlockTemplateSheet
import com.hidble.phonekeyboard.ui.expressive.EditCourseMetaSheet
import com.hidble.phonekeyboard.ui.expressive.ExpandedBlockEditorScreen
import com.hidble.phonekeyboard.ui.expressive.InboxTabScreen
import com.hidble.phonekeyboard.ui.expressive.KeyboardTabScreen
import com.hidble.phonekeyboard.ui.expressive.LiteTabs
import com.hidble.phonekeyboard.ui.expressive.MinimalImmersiveEditorScreen
import com.hidble.phonekeyboard.ui.expressive.OfflineScriptDeploySheet
import com.hidble.phonekeyboard.ui.expressive.OfflineScriptOption
import com.hidble.phonekeyboard.ui.expressive.OrionFloatingPillDock
import com.hidble.phonekeyboard.ui.expressive.OutputProgressState
import com.hidble.phonekeyboard.ui.expressive.PatientDetailScreen
import com.hidble.phonekeyboard.ui.expressive.PatientMetaSheet
import com.hidble.phonekeyboard.ui.expressive.PatientsTabScreen
import com.hidble.phonekeyboard.ui.expressive.PhraseEditorSheet
import com.hidble.phonekeyboard.ui.expressive.QuickModeSpeedSheet
import com.hidble.phonekeyboard.ui.expressive.QuickPatientSwitcherSheet
import com.hidble.phonekeyboard.ui.expressive.RuntimeLogScreen
import com.hidble.phonekeyboard.ui.expressive.SettingsTabScreen
import com.hidble.phonekeyboard.ui.expressive.StatusBannerState
import com.hidble.phonekeyboard.ui.expressive.StatusTone
import com.hidble.phonekeyboard.ui.expressive.TemplateLibraryScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LiteKeyboardActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "hidble_prefs"
        private const val KEY_SPEED_LEVEL = "speed_level"
        private const val KEY_UNICODE_MODE = "unicode_mode"
        private const val KEY_PHRASES = "phrases"
        private const val PERMISSION_REQUEST_CODE = 3101

        private const val ASSET_WIN_BOOTSTRAP = "pc_scripts/Deploy_CareKey_Win.bat"
        private const val ASSET_MAC_BOOTSTRAP = "pc_scripts/Deploy_CareKey_Mac.command"
    }

    private sealed class BlockTitleMode {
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

    private sealed class PatientMetaMode {
        data class Create(val switchToInputAfter: Boolean) : PatientMetaMode()
        data class Edit(val patient: PatientRecord) : PatientMetaMode()
    }

    private sealed class DangerAction {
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

    private enum class TemplatePickerMode { APPLY, MANAGE }

    private sealed class PendingAiFillConfirm {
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
    }

    private sealed class TemplateSubSheet {
        data class EditDepartment(val dept: DepartmentNode?) : TemplateSubSheet()
        data class EditDisease(val dept: DepartmentNode, val disease: DiseaseNode?) : TemplateSubSheet()
        data class CreateCategory(val dept: DepartmentNode, val disease: DiseaseNode) : TemplateSubSheet()
        data class EditBlock(
            val dept: DepartmentNode,
            val disease: DiseaseNode,
            val category: DocCategoryNode,
            val block: BlockTemplateNode?
        ) : TemplateSubSheet()
    }

    private lateinit var prefs: android.content.SharedPreferences

    // Android SAF 零权限临床模板库 (.json) 导出/导入器（方便跨科室沉淀与换机备份）
    private var pendingExportTemplatesJson: String? = null
    private val exportTemplatesLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingExportTemplatesJson
        pendingExportTemplatesJson = null
        if (uri == null || payload == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("无法打开目标文件写入流")
        }.onSuccess {
            Toast.makeText(this, "已导出临床模板库备份 (.json)", Toast.LENGTH_LONG).show()
        }.onFailure { err ->
            Toast.makeText(this, "模板导出失败：${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    private val importTemplatesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("无法读取所选模板文件")
            ClinicalTemplateStore.importFromJson(this, raw)
        }.onSuccess { count ->
            val msg = if (count > 0) "已成功导入 $count 个科室模板库" else "未在文件中识别到有效模板库"
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }.onFailure { err ->
            Toast.makeText(this, "模板导入失败：${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Android SAF 零权限 Markdown (.md) 导出器（可直接存入本地 Obsidian 仓库目录）
    private var pendingExportMarkdown: String? = null
    private val exportMarkdownLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val md = pendingExportMarkdown
        pendingExportMarkdown = null
        if (uri == null || md == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(md.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("无法打开目标文件写入流")
        }.onSuccess {
            Toast.makeText(this, "已导出 .md 文件，可直接导入 Obsidian", Toast.LENGTH_LONG).show()
        }.onFailure { err ->
            Toast.makeText(this, "导出失败：${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Android SAF 零权限运行日志 (.txt) 导出器
    private var pendingExportLog: String? = null
    private val exportLogLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val txt = pendingExportLog
        pendingExportLog = null
        if (uri == null || txt == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(txt.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("无法打开目标文件写入流")
        }.onSuccess {
            Toast.makeText(this, "已导出运行诊断日志 (.txt)", Toast.LENGTH_LONG).show()
        }.onFailure { err ->
            Toast.makeText(this, "日志导出失败：${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    // 响应式 UI 状态
    private var selectedTab by mutableIntStateOf(LiteTabs.INPUT)
    private var minimalMode by mutableStateOf(false)
    private var textValue by mutableStateOf(TextFieldValue(""))
    private var phrases by mutableStateOf<List<String>>(emptyList())
    private var unicodeMode by mutableIntStateOf(TypingEngine.MODE_GBK)
    private var speedLevel by mutableIntStateOf(5)
    private var asciiAltEnabled by mutableStateOf(false)
    private var macHexEnabled by mutableStateOf(true)
    private var receiveEnabled by mutableStateOf(true)
    private var autoCopyEnabled by mutableStateOf(true)
    private var themeMode by mutableIntStateOf(PcClipboardStore.THEME_LIGHT)
    private var paletteId by mutableStateOf(PcClipboardStore.DEFAULT_PALETTE_ID)
    private var dynamicColor by mutableStateOf(false)

    private var phoneHidState by mutableStateOf(KeyboardSnapshot())
    private var rememberedDevice by mutableStateOf<LiteConnectionMemory.Device?>(null)
    private var silentReconnecting by mutableStateOf(false)
    private var clipboardItems by mutableStateOf<List<ReceivedClipboardItem>>(emptyList())
    private var clipboardLastError by mutableStateOf<String?>(null)
    private var lastSeenClipId by mutableLongStateOf(0L)

    private var outputProgress by mutableStateOf(OutputProgressState())
    private var customStatusBanner by mutableStateOf<StatusBannerState?>(null)

    // 全屏二级界面状态（患者病历详情、信息块放大编辑、极简沉浸输入、模板库全屏、AI 设置、运行日志）
    private var selectedWorkspaceStage by mutableStateOf<RecordStage?>(null)
    private var expandedCourseGroupId by mutableStateOf<String?>(null)
    private var courseSortAscending by mutableStateOf(true)
    private var inspectingPatientId by mutableStateOf<String?>(null)
    private var expandedBlockTarget by mutableStateOf<Pair<String, String>?>(null)
    private var showMinimalFullscreenEditor by mutableStateOf(false)
    private var showRuntimeLogScreen by mutableStateOf(false)
    private var showAiSettingsScreen by mutableStateOf(false)

    // AI 润色、整批入院拆块与首程生成运行状态
    private var aiPolishing by mutableStateOf(false)
    private var aiPolishError by mutableStateOf<String?>(null)
    private var preAiBackup by mutableStateOf<Pair<Pair<String, String>, String>?>(null)
    private var preQuickAiBackup by mutableStateOf<String?>(null)
    private var aiBatchBusyTag by mutableStateOf<String?>(null)
    private var aiBatchError by mutableStateOf<String?>(null)
    private var preBatchBlocksBackup by mutableStateOf<Triple<String, String, List<PatientBlock>>?>(null)
    private var pendingAiFillConfirm by mutableStateOf<PendingAiFillConfirm?>(null)
    private var aiTestingConnection by mutableStateOf(false)
    private var aiTestStatus by mutableStateOf<Pair<Boolean, String>?>(null)
    private var aiFetchingModels by mutableStateOf(false)
    private var aiModelsFetchStatus by mutableStateOf<Pair<Boolean, String>?>(null)
    private var aiFetchedModels by mutableStateOf<List<String>>(emptyList())
    private var aiPolishJob: Job? = null
    private var aiBatchJob: Job? = null
    private var aiTestJob: Job? = null
    private var aiFetchModelsJob: Job? = null

    // 弹窗 / 底部抽屉状态
    private var showQuickModeSheet by mutableStateOf(false)
    private var showOfflineDeploySheet by mutableStateOf(false)
    private var showAddCourseSheet by mutableStateOf(false)
    private var editingCourseGroup by mutableStateOf<Pair<String, CourseNoteGroup>?>(null)
    private var templatePickerMode by mutableStateOf<TemplatePickerMode?>(null)
    private var pickerDeptId by mutableStateOf("")
    private var pickerDiseaseId by mutableStateOf("")
    private var pickerCategoryId by mutableStateOf("")
    private var pickerPreferredStage by mutableStateOf<RecordStage?>(null)
    private var templateSubSheet by mutableStateOf<TemplateSubSheet?>(null)
    private var debugReportState by mutableStateOf<DebugReportState?>(null)
    private var inspectingClipItem by mutableStateOf<ReceivedClipboardItem?>(null)
    private var showClearInboxConfirm by mutableStateOf(false)
    private var phraseEditorIndex by mutableStateOf<Int?>(null) // null=关闭, -1=新增, >=0=编辑
    private var showPatientSwitcher by mutableStateOf(false)
    private var blockTitleSheetMode by mutableStateOf<BlockTitleMode?>(null)
    private var patientMetaSheetMode by mutableStateOf<PatientMetaMode?>(null)
    private var pendingDangerAction by mutableStateOf<DangerAction?>(null)

    // 运行期任务与会话
    private var silentReconnectAttempted = false
    private var silentReconnectJob: Job? = null
    private var outputControl: TextOutputControl? = null
    private var sendJob: Job? = null
    private var outputGeneration = 0
    private var activeOutputIsBoard = false

    private val offlineOptions: List<OfflineScriptOption> = listOf(
        OfflineScriptOption(
            id = "win",
            title = "Windows 10/11",
            subtitle = "约 12.7 KB · 163 行",
            assetPath = ASSET_WIN_BOOTSTRAP,
            targetFileName = "Deploy_CareKey_Win.bat",
            steps = listOf(
                "将 Windows 电脑切换为【英文输入法】；",
                "桌面新建文本文档并打开，鼠标点进空白编辑区；",
                "点下方「3秒后开始输出」，打完保存并将 .txt 改名为 Deploy_CareKey_Win.bat；",
                "双击运行，自动校验 SHA-256 并在同目录还原出 CareKey_Clipboard_Win.bat！"
            )
        ),
        OfflineScriptOption(
            id = "mac",
            title = "macOS",
            subtitle = "约 9.9 KB · 141 行",
            assetPath = ASSET_MAC_BOOTSTRAP,
            targetFileName = "Deploy_CareKey_Mac.command",
            steps = listOf(
                "将 Mac 切换为【英文输入法】；",
                "打开「文本编辑」按 Shift+Cmd+T 切为纯文本（或终端运行 cat > ~/Desktop/Deploy_CareKey_Mac.command）；",
                "点下方「3秒后开始输出」，打完保存（终端按 Ctrl+D）后执行 chmod +x 并双击；",
                "自动校验 SHA-256 并在同目录还原出 CareKey_Clipboard_Mac.command！"
            )
        )
    )

    private val phoneStateListener: (KeyboardSnapshot) -> Unit = { snapshot ->
        runOnUiThread {
            phoneHidState = snapshot
            if (snapshot.connected && !BoardLink.isConnected()) {
                TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.PHONE_HID))
            }
        }
    }

    private val pcClipboardListener: () -> Unit = {
        runOnUiThread { syncStoreState() }
    }

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KeyboardRuntime.initialize(this)
        PcClipboardStore.initialize(this)
        ClinicalTemplateStore.initialize(this)
        AiPolishStore.initialize(this)
        PatientNotesStore.initialize(this)
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        loadInitialPreferences()
        lastSeenClipId = PcClipboardStore.latest()?.id ?: 0L
        handleIncomingClipboardIntent(intent)
        requestRuntimePermissions()

        setContent {
            val boardState by BoardLink.stateFlow(this@LiteKeyboardActivity).collectAsState()
            val patientState by PatientNotesStore.state.collectAsState()
            val departments by ClinicalTemplateStore.departments.collectAsState()
            val aiConfig by AiPolishStore.config.collectAsState()
            val runtimeLogs by LogStore.entries.collectAsState()
            val activePatient = patientState.activePatient
            val activeDept = activePatient?.let { p ->
                departments.firstOrNull { it.id == p.departmentId }
                    ?: ClinicalTemplateStore.findDepartment(p.departmentId)
            }
            val activeDisease = if (activePatient != null && activeDept != null) {
                activeDept.diseases.firstOrNull { it.id == activePatient.diseaseId }
                    ?: activeDept.diseases.firstOrNull { it.isGeneral }
                    ?: activeDept.diseases.firstOrNull()
                    ?: ClinicalTemplateStore.findDisease(activeDept.id, activePatient.diseaseId)
            } else null
            val imeVisible = WindowInsets.isImeVisible

            val latestClip = clipboardItems.firstOrNull()
            val hasUnreadInbox = selectedTab != LiteTabs.INBOX && latestClip != null && latestClip.id > lastSeenClipId
            val banner = customStatusBanner ?: computeDefaultBanner(boardState)

            val inspectingPatient = inspectingPatientId?.let { pid ->
                patientState.patients.firstOrNull { it.id == pid }
            }
            val expandedPair = expandedBlockTarget?.let { (pid, bid) ->
                val p = patientState.patients.firstOrNull { it.id == pid }
                val b = p?.blocks?.firstOrNull { it.id == bid }
                if (p != null && b != null) p to b else null
            }
            val hasFullscreenOverlay = inspectingPatient != null ||
                expandedPair != null ||
                templatePickerMode != null ||
                showAiSettingsScreen ||
                showMinimalFullscreenEditor ||
                showRuntimeLogScreen

            CareKeyExpressiveTheme(
                themeMode = themeMode,
                paletteId = paletteId,
                dynamicColor = dynamicColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(Modifier.fillMaxSize()) {
                        val dockBottomPadding = PaddingValues(bottom = if (imeVisible) 12.dp else 92.dp)

                        // 第一层：主 Tab 内容
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "main_tab_content"
                        ) { tab ->
                            when (tab) {
                                LiteTabs.INPUT -> if (minimalMode) {
                                    KeyboardTabScreen(
                                        textValue = textValue,
                                        onTextChange = { textValue = it },
                                        boardState = boardState,
                                        phoneHidState = phoneHidState,
                                        remembered = rememberedDevice,
                                        silentReconnecting = silentReconnecting,
                                        receiveEnabled = receiveEnabled,
                                        autoCopyEnabled = autoCopyEnabled,
                                        unicodeMode = unicodeMode,
                                        speedLevel = speedLevel,
                                        macHexEnabled = macHexEnabled,
                                        phrases = phrases,
                                        outputProgress = outputProgress,
                                        statusBanner = banner,
                                        aiConfigured = aiConfig.isConfigured,
                                        aiPolishing = aiPolishing,
                                        aiError = aiPolishError,
                                        canUndoAiPolish = preQuickAiBackup != null,
                                        latestClip = latestClip,
                                        totalClipCount = clipboardItems.size,
                                        clipError = clipboardLastError,
                                        bottomPadding = dockBottomPadding,
                                        onOpenConnection = {
                                            startActivity(Intent(this@LiteKeyboardActivity, LiteConnectionActivity::class.java))
                                        },
                                        onOpenQuickModeSheet = { showQuickModeSheet = true },
                                        onOpenFullscreenEditor = { showMinimalFullscreenEditor = true },
                                        onAiPolish = { startQuickAiPolish(textValue.text) },
                                        onCancelAiPolish = { cancelAiPolish() },
                                        onUndoAiPolish = { undoQuickAiPolish() },
                                        onOpenAiSettings = {
                                            aiTestStatus = null
                                            aiModelsFetchStatus = null
                                            aiFetchedModels = aiConfig.cachedModels
                                            showAiSettingsScreen = true
                                        },
                                        onDismissAiError = { aiPolishError = null },
                                        onPasteTap = { pasteFromSystemClipboard(autoSend = false) },
                                        onPasteLongPress = { pasteFromSystemClipboard(autoSend = true) },
                                        onClearInput = { clearInput() },
                                        onSendQuickKey = { key, label -> sendQuickControlKey(key, label) },
                                        onSendQuickMod = { combo, label -> sendQuickModCombo(combo, label) },
                                        onInsertPhrase = { insertPhraseAtCursor(it) },
                                        onLongPressPhrase = { idx -> phraseEditorIndex = idx },
                                        onAddPhrase = { phraseEditorIndex = -1 },
                                        onSendPrimary = { startOutputFromBeginning() },
                                        onTogglePause = { togglePauseOutput() },
                                        onEmergencyStop = { stopOutput("已急停，所有按键已松开") },
                                        onOpenInbox = { switchToTab(LiteTabs.INBOX) },
                                        onCopyLatestClip = { latestClip?.let { copyItemToClipboard(it) } },
                                        onFillLatestClip = { latestClip?.let { fillTextToInput(it.text) } }
                                    )
                                } else {
                                    BlockWorkspaceScreen(
                                        patient = activePatient,
                                        departmentName = activeDept?.name.orEmpty(),
                                        diseaseName = activeDisease?.name.orEmpty(),
                                        patientCount = patientState.patients.size,
                                        selectedStage = selectedWorkspaceStage,
                                        expandedCourseGroupId = expandedCourseGroupId,
                                        courseSortAscending = courseSortAscending,
                                        boardState = boardState,
                                        phoneHidState = phoneHidState,
                                        remembered = rememberedDevice,
                                        silentReconnecting = silentReconnecting,
                                        receiveEnabled = receiveEnabled,
                                        autoCopyEnabled = autoCopyEnabled,
                                        unicodeMode = unicodeMode,
                                        speedLevel = speedLevel,
                                        macHexEnabled = macHexEnabled,
                                        outputProgress = outputProgress,
                                        statusBanner = banner,
                                        aiConfigured = aiConfig.isConfigured,
                                        aiBatchBusyTag = aiBatchBusyTag,
                                        aiBatchError = aiBatchError,
                                        canUndoBatchTag = if (preBatchBlocksBackup?.first == activePatient?.id) {
                                            preBatchBlocksBackup?.second
                                        } else null,
                                        latestClip = latestClip,
                                        totalClipCount = clipboardItems.size,
                                        clipError = clipboardLastError,
                                        bottomPadding = dockBottomPadding,
                                        onSelectStage = {
                                            selectedWorkspaceStage = it
                                            expandedCourseGroupId = null
                                        },
                                        onUpdateAdmissionCapture = { raw ->
                                            activePatient?.let { p ->
                                                PatientNotesStore.updateAdmissionRawCapture(this@LiteKeyboardActivity, p.id, raw)
                                            }
                                        },
                                        onPasteAdmissionCapture = {
                                            activePatient?.let { p ->
                                                val clip = readSystemClipboardText(toastIfEmpty = true)
                                                if (clip.isNotBlank()) {
                                                    val merged = if (p.admissionRawCapture.isBlank()) clip else "${p.admissionRawCapture.trimEnd()}\n$clip"
                                                    PatientNotesStore.updateAdmissionRawCapture(this@LiteKeyboardActivity, p.id, merged)
                                                    Toast.makeText(this@LiteKeyboardActivity, "已粘贴 ${clip.length} 字到入院采集框", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        onTriggerAdmissionAiParse = {
                                            if (activePatient != null && activeDept != null && activeDisease != null) {
                                                requestAdmissionAiParse(activePatient, "${activeDept.name} · ${activeDisease.name}", activeDisease)
                                            }
                                        },
                                        onTriggerFirstCourseAiGenerate = { grp ->
                                            if (activePatient != null && activeDept != null && activeDisease != null) {
                                                requestFirstCourseAiGenerate(activePatient, "${activeDept.name} · ${activeDisease.name}", grp)
                                            }
                                        },
                                        onCancelBatchAi = { cancelBatchAi() },
                                        onUndoBatchAi = { undoBatchAi() },
                                        onDismissBatchAiError = { aiBatchError = null },
                                        onOpenAiSettings = {
                                            aiTestStatus = null
                                            aiModelsFetchStatus = null
                                            aiFetchedModels = aiConfig.cachedModels
                                            showAiSettingsScreen = true
                                        },
                                        onToggleCourseExpand = { gid ->
                                            expandedCourseGroupId = if (expandedCourseGroupId == gid) null else gid
                                        },
                                        onToggleCourseSortOrder = {
                                            courseSortAscending = !courseSortAscending
                                        },
                                        onAddCourseNote = { showAddCourseSheet = true },
                                        onEditCourseMeta = { grp ->
                                            activePatient?.let { p -> editingCourseGroup = p.id to grp }
                                        },
                                        onAddBlockToCourse = { grp ->
                                            activePatient?.let { p ->
                                                blockTitleSheetMode = BlockTitleMode.Add(
                                                    patientId = p.id,
                                                    defaultStage = RecordStage.COURSE,
                                                    courseGroupId = grp.groupId,
                                                    courseDate = grp.dateText,
                                                    courseTitle = grp.title
                                                )
                                            }
                                        },
                                        onSendCourseGroup = { grp -> sendCourseGroupToPc(grp) },
                                        onDeleteCourseGroup = { grp ->
                                            activePatient?.let { p -> requestDeleteCourseGroup(p.id, grp) }
                                        },
                                        onOpenConnection = {
                                            startActivity(Intent(this@LiteKeyboardActivity, LiteConnectionActivity::class.java))
                                        },
                                        onOpenQuickModeSheet = { showQuickModeSheet = true },
                                        onCreateFirstPatient = {
                                            patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
                                        },
                                        onOpenPatientSwitcher = { showPatientSwitcher = true },
                                        onEditCurrentPatient = {
                                            activePatient?.let { patientMetaSheetMode = PatientMetaMode.Edit(it) }
                                        },
                                        onOpenTemplatePicker = {
                                            activePatient?.let { p ->
                                                openTemplatePicker(
                                                    mode = TemplatePickerMode.APPLY,
                                                    seedDeptId = p.departmentId,
                                                    seedDiseaseId = p.diseaseId,
                                                    preferredStage = selectedWorkspaceStage
                                                )
                                            }
                                        },
                                        onCreateBlankBlockQuick = {
                                            activePatient?.let { p ->
                                                blockTitleSheetMode = BlockTitleMode.Add(
                                                    patientId = p.id,
                                                    defaultStage = selectedWorkspaceStage ?: RecordStage.ADMISSION
                                                )
                                            }
                                        },
                                        onExpandBlock = { block ->
                                            activePatient?.let { p -> expandedBlockTarget = p.id to block.id }
                                        },
                                        onRenameBlock = { block ->
                                            activePatient?.let { p ->
                                                blockTitleSheetMode = BlockTitleMode.Rename(
                                                    patientId = p.id,
                                                    blockId = block.id,
                                                    currentTitle = block.title,
                                                    currentStage = block.stage
                                                )
                                            }
                                        },
                                        onPasteToBlock = { block ->
                                            activePatient?.let { p -> pasteClipboardIntoBlock(p.id, block) }
                                        },
                                        onSendSingleBlock = { block -> sendBlockToPc(block) },
                                        onMoveBlock = { block, delta ->
                                            activePatient?.let { p ->
                                                PatientNotesStore.moveBlock(this@LiteKeyboardActivity, p.id, block.id, delta)
                                            }
                                        },
                                        onDeleteBlock = { block ->
                                            activePatient?.let { p -> requestDeleteBlock(p.id, block) }
                                        },
                                        onSendBatchBlocks = { stage ->
                                            activePatient?.let { p -> sendBatchBlocksOfPatient(p, stage) }
                                        },
                                        onTogglePause = { togglePauseOutput() },
                                        onEmergencyStop = { stopOutput("已急停，所有按键已松开") },
                                        onOpenInbox = { switchToTab(LiteTabs.INBOX) },
                                        onCopyLatestClip = { latestClip?.let { copyItemToClipboard(it) } },
                                        onImportLatestClipAsBlock = {
                                            latestClip?.let { importClipboardTextAsNewBlock(it.text) }
                                        }
                                    )
                                }

                                LiteTabs.PATIENTS -> PatientsTabScreen(
                                    patients = patientState.patients,
                                    departments = departments,
                                    activePatientId = activePatient?.id.orEmpty(),
                                    bottomPadding = dockBottomPadding,
                                    onCreatePatient = {
                                        patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
                                    },
                                    onSelectAndOpenWorkspace = { patient ->
                                        PatientNotesStore.selectPatient(this@LiteKeyboardActivity, patient.id)
                                        expandedCourseGroupId = null
                                        switchToTab(LiteTabs.INPUT)
                                    },
                                    onOpenPatientDetail = { patient -> inspectingPatientId = patient.id },
                                    onExportSingleMarkdown = { patient ->
                                        launchExportMarkdown(
                                            fileName = PatientNotesStore.suggestedMarkdownFileName(patient),
                                            markdownContent = PatientNotesStore.exportPatientToMarkdown(patient)
                                        )
                                    },
                                    onExportAllMarkdown = {
                                        if (patientState.patients.isNotEmpty()) {
                                            launchExportMarkdown(
                                                fileName = PatientNotesStore.suggestedMarkdownFileName(null),
                                                markdownContent = PatientNotesStore.exportAllPatientsToMarkdown(patientState.patients)
                                            )
                                        }
                                    },
                                    onEditPatientMeta = { patient ->
                                        patientMetaSheetMode = PatientMetaMode.Edit(patient)
                                    },
                                    onDeletePatient = { patient ->
                                        pendingDangerAction = DangerAction.DeletePatient(patient)
                                    },
                                    onClearAllPatients = {
                                        pendingDangerAction = DangerAction.ClearAllPatients
                                    }
                                )

                                LiteTabs.INBOX -> InboxTabScreen(
                                    boardState = boardState,
                                    minimalMode = minimalMode,
                                    receiveEnabled = receiveEnabled,
                                    autoCopyEnabled = autoCopyEnabled,
                                    items = clipboardItems,
                                    lastError = clipboardLastError,
                                    bottomPadding = dockBottomPadding,
                                    onCopyItem = { copyItemToClipboard(it) },
                                    onFillItem = { handleInboxFillAction(it) },
                                    onDeleteItem = {
                                        PcClipboardStore.deleteItem(this@LiteKeyboardActivity, it.id)
                                        Toast.makeText(this@LiteKeyboardActivity, "已删除记录", Toast.LENGTH_SHORT).show()
                                    },
                                    onInspectItem = { inspectingClipItem = it },
                                    onClearAll = { showClearInboxConfirm = true },
                                    onOpenSettings = { switchToTab(LiteTabs.SETTINGS) }
                                )

                                else -> SettingsTabScreen(
                                    boardState = boardState,
                                    phoneHidState = phoneHidState,
                                    minimalMode = minimalMode,
                                    unicodeMode = unicodeMode,
                                    speedLevel = speedLevel,
                                    asciiAltEnabled = asciiAltEnabled,
                                    macHexEnabled = macHexEnabled,
                                    receiveEnabled = receiveEnabled,
                                    autoCopyEnabled = autoCopyEnabled,
                                    themeMode = themeMode,
                                    paletteId = paletteId,
                                    dynamicColor = dynamicColor,
                                    logCount = runtimeLogs.size,
                                    logErrorCount = runtimeLogs.count { it.level == LogLevel.ERROR },
                                    templateDeptCount = departments.size,
                                    templateDiseaseCount = departments.sumOf { it.diseases.size },
                                    aiConfig = aiConfig,
                                    bottomPadding = dockBottomPadding,
                                    onToggleMinimalMode = { applyMinimalMode(it) },
                                    onOpenTemplateManager = {
                                        openTemplatePicker(
                                            mode = TemplatePickerMode.MANAGE,
                                            seedDeptId = activePatient?.departmentId,
                                            seedDiseaseId = activePatient?.diseaseId,
                                            preferredStage = null
                                        )
                                    },
                                    onOpenAiSettings = {
                                        aiTestStatus = null
                                        aiModelsFetchStatus = null
                                        aiFetchedModels = aiConfig.cachedModels
                                        showAiSettingsScreen = true
                                    },
                                    onOpenConnection = {
                                        startActivity(Intent(this@LiteKeyboardActivity, LiteConnectionActivity::class.java))
                                    },
                                    onRunDiagnostics = { runBoardDiagnostics() },
                                    onOpenRuntimeLog = { showRuntimeLogScreen = true },
                                    onSelectUnicodeMode = { applyUnicodeMode(it) },
                                    onChangeSpeed = { applySpeed(it) },
                                    onToggleAsciiAlt = { applyAsciiAlt(it) },
                                    onToggleMacHex = { applyMacHex(it) },
                                    onToggleReceive = { applyReceiveEnabled(it) },
                                    onToggleAutoCopy = { applyAutoCopyEnabled(it) },
                                    onOpenOfflineScriptDeploy = { showOfflineDeploySheet = true },
                                    onSelectThemeMode = { applyThemeMode(it) },
                                    onToggleDynamicColor = { applyDynamicColor(it) },
                                    onSelectPalette = { applyPalette(it) }
                                )
                            }
                        }

                        // Orion 悬浮药丸导航栏（输入法弹起或进入全屏编辑/查看时隐藏）
                        AnimatedVisibility(
                            visible = !imeVisible && !hasFullscreenOverlay,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            OrionFloatingPillDock(
                                selectedTab = selectedTab,
                                minimalMode = minimalMode,
                                hasUnreadInbox = hasUnreadInbox,
                                onSelectTab = { switchToTab(it) }
                            )
                        }

                        // 第二层：患者全屏病历详情与标准 Markdown 导出界面
                        if (inspectingPatient != null) {
                            PatientDetailScreen(
                                patient = inspectingPatient,
                                departments = departments,
                                outputProgress = outputProgress,
                                onBack = { inspectingPatientId = null },
                                onEditMeta = { patientMetaSheetMode = PatientMetaMode.Edit(inspectingPatient) },
                                onOpenInWorkspace = {
                                    PatientNotesStore.selectPatient(this@LiteKeyboardActivity, inspectingPatient.id)
                                    expandedCourseGroupId = null
                                    inspectingPatientId = null
                                    switchToTab(LiteTabs.INPUT)
                                },
                                onExportMarkdown = {
                                    launchExportMarkdown(
                                        fileName = PatientNotesStore.suggestedMarkdownFileName(inspectingPatient),
                                        markdownContent = PatientNotesStore.exportPatientToMarkdown(inspectingPatient)
                                    )
                                },
                                onCopyMarkdown = {
                                    val md = PatientNotesStore.exportPatientToMarkdown(inspectingPatient)
                                    PcClipboardStore.copyToSystemClipboard(this@LiteKeyboardActivity, md)
                                    Toast.makeText(
                                        this@LiteKeyboardActivity,
                                        "已复制标准 Markdown（${md.length} 字）",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onExpandBlock = { block ->
                                    expandedBlockTarget = inspectingPatient.id to block.id
                                },
                                onCopyBlock = { block -> copyPlainText(block.content, block.title) },
                                onSendBlock = { block -> sendBlockToPc(block) },
                                onSendCourseGroup = { grp -> sendCourseGroupToPc(grp) },
                                onSendAllBlocks = { sendBatchBlocksOfPatient(inspectingPatient, null) },
                                onTogglePause = { togglePauseOutput() },
                                onEmergencyStop = { stopOutput("已急停，所有按键已松开") }
                            )
                        }

                        // 第三层：信息块上下分框沉浸编辑界面（上方参考提示 + 下方独立语音录入框 + AI 润色）
                        if (expandedPair != null) {
                            val (expPatient, expBlock) = expandedPair
                            val expDept = departments.firstOrNull { it.id == expPatient.departmentId }
                                ?: ClinicalTemplateStore.findDepartment(expPatient.departmentId)
                            val expDis = expDept.diseases.firstOrNull { it.id == expPatient.diseaseId }
                                ?: expDept.diseases.firstOrNull { it.isGeneral }
                                ?: expDept.diseases.firstOrNull()
                                ?: ClinicalTemplateStore.findDisease(expDept.id, expPatient.diseaseId)
                            val deptDisLabel = "${expDept.name} · ${expDis.name}"
                            val admContextSummary = PatientNotesStore.buildAdmissionContextSummary(expPatient)
                            ExpandedBlockEditorScreen(
                                patientTitle = expPatient.displayTitle,
                                deptDiseaseLabel = deptDisLabel,
                                block = expBlock,
                                hasAdmissionContext = admContextSummary.isNotBlank(),
                                unicodeMode = unicodeMode,
                                macHexEnabled = macHexEnabled,
                                phrases = phrases,
                                outputProgress = outputProgress,
                                aiConfigured = aiConfig.isConfigured,
                                aiPolishing = aiPolishing,
                                aiError = aiPolishError,
                                canUndoAiPolish = preAiBackup?.first == (expPatient.id to expBlock.id),
                                onUpdateContent = { nextText ->
                                    PatientNotesStore.updateBlock(
                                        context = this@LiteKeyboardActivity,
                                        patientId = expPatient.id,
                                        blockId = expBlock.id,
                                        content = nextText
                                    )
                                },
                                onRenameTitle = {
                                    blockTitleSheetMode = BlockTitleMode.Rename(
                                        patientId = expPatient.id,
                                        blockId = expBlock.id,
                                        currentTitle = expBlock.title,
                                        currentStage = expBlock.stage
                                    )
                                },
                                onAiPolish = { draftText, qcItems ->
                                    startAiPolishForBlock(
                                        patientId = expPatient.id,
                                        blockId = expBlock.id,
                                        deptDiseaseLabel = deptDisLabel,
                                        blockTitle = expBlock.title,
                                        templateHint = expBlock.templateHint,
                                        qcItems = qcItems,
                                        rawDraft = draftText,
                                        sectionKey = expBlock.sectionKey,
                                        admissionContext = admContextSummary
                                    )
                                },
                                onCancelAiPolish = { cancelAiPolish() },
                                onUndoAiPolish = { undoAiPolish() },
                                onOpenAiSettings = {
                                    aiTestStatus = null
                                    aiModelsFetchStatus = null
                                    aiFetchedModels = aiConfig.cachedModels
                                    showAiSettingsScreen = true
                                },
                                onDismissAiError = { aiPolishError = null },
                                onReadClipboard = { readSystemClipboardText(toastIfEmpty = true) },
                                onCopyBlock = { txt -> copyPlainText(txt, expBlock.title) },
                                onSendThisBlock = { txt ->
                                    startOutputWithText(txt, taskTitle = "发送「${expBlock.title}」")
                                },
                                onSendQuickKey = { key, label -> sendQuickControlKey(key, label) },
                                onSendQuickMod = { combo, label -> sendQuickModCombo(combo, label) },
                                onLongPressPhrase = { idx -> phraseEditorIndex = idx },
                                onAddPhrase = { phraseEditorIndex = -1 },
                                onTogglePause = { togglePauseOutput() },
                                onEmergencyStop = { stopOutput("已急停，所有按键已松开") },
                                onClose = {
                                    cancelAiPolish()
                                    aiPolishError = null
                                    preAiBackup = null
                                    expandedBlockTarget = null
                                }
                            )
                        }

                        // 第三点五层：全屏丝滑临床模板库（彻底告别底部抽屉滑动卡顿）
                        templatePickerMode?.let { mode ->
                            TemplateLibraryScreen(
                                patient = if (mode == TemplatePickerMode.APPLY) activePatient else null,
                                departments = departments,
                                selectedDeptId = pickerDeptId,
                                selectedDiseaseId = pickerDiseaseId,
                                selectedCategoryId = pickerCategoryId,
                                defaultStage = selectedWorkspaceStage ?: RecordStage.ADMISSION,
                                managementOnly = mode == TemplatePickerMode.MANAGE || activePatient == null,
                                onSelectDept = { dept ->
                                    pickerDeptId = dept.id
                                    val firstDis = dept.diseases.firstOrNull { it.isGeneral } ?: dept.diseases.firstOrNull()
                                    pickerDiseaseId = firstDis?.id.orEmpty()
                                    pickerCategoryId = firstDis?.let { dis ->
                                        pickerPreferredStage?.let { st -> dis.categories.firstOrNull { it.stage == st }?.id }
                                            ?: dis.categories.firstOrNull()?.id
                                    }.orEmpty()
                                },
                                onSelectDisease = { dis ->
                                    pickerDiseaseId = dis.id
                                    pickerCategoryId = pickerPreferredStage?.let { st ->
                                        dis.categories.firstOrNull { it.stage == st }?.id
                                    } ?: dis.categories.firstOrNull()?.id.orEmpty()
                                },
                                onSelectCategory = { cat ->
                                    pickerCategoryId = cat.id
                                },
                                onApplyTemplates = { docCategoryTitle, blocks ->
                                    val target = activePatient ?: return@TemplateLibraryScreen
                                    val created = PatientNotesStore.addTemplateBlocks(
                                        context = this@LiteKeyboardActivity,
                                        patientId = target.id,
                                        docCategoryTitle = docCategoryTitle,
                                        templates = blocks
                                    )
                                    templatePickerMode = null
                                    if (created.isNotEmpty() && created.first().stage == RecordStage.COURSE) {
                                        // 病程默认保持折叠，点击某条再打开
                                        expandedCourseGroupId = null
                                        selectedWorkspaceStage = RecordStage.COURSE
                                        Toast.makeText(
                                            this@LiteKeyboardActivity,
                                            "已新增病程「$docCategoryTitle」（${created.size} 块），点击折叠卡片展开录入",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else if (created.size == 1) {
                                        expandedBlockTarget = target.id to created.first().id
                                    } else if (created.isNotEmpty()) {
                                        selectedWorkspaceStage = created.first().stage
                                        Toast.makeText(
                                            this@LiteKeyboardActivity,
                                            "已生成 ${created.size} 个分块，点任意块对照提示语音录入",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onCreateBlankBlock = { title, stage ->
                                    val target = activePatient ?: return@TemplateLibraryScreen
                                    val created = PatientNotesStore.addBlock(
                                        context = this@LiteKeyboardActivity,
                                        patientId = target.id,
                                        title = title,
                                        stage = stage
                                    )
                                    templatePickerMode = null
                                    expandedBlockTarget = target.id to created.id
                                },
                                onRequestCreateDepartment = {
                                    templateSubSheet = TemplateSubSheet.EditDepartment(dept = null)
                                },
                                onRequestRenameDepartment = { dept ->
                                    templateSubSheet = TemplateSubSheet.EditDepartment(dept = dept)
                                },
                                onRequestDeleteDepartment = { dept ->
                                    pendingDangerAction = DangerAction.DeleteDepartment(dept)
                                },
                                onRequestCreateDisease = { dept ->
                                    templateSubSheet = TemplateSubSheet.EditDisease(dept = dept, disease = null)
                                },
                                onRequestRenameDisease = { dept, dis ->
                                    templateSubSheet = TemplateSubSheet.EditDisease(dept = dept, disease = dis)
                                },
                                onRequestDeleteDisease = { dept, dis ->
                                    pendingDangerAction = DangerAction.DeleteDisease(dept, dis)
                                },
                                onRequestCreateDocCategory = { dept, dis ->
                                    templateSubSheet = TemplateSubSheet.CreateCategory(dept = dept, disease = dis)
                                },
                                onRequestDeleteDocCategory = { dept, dis, cat ->
                                    pendingDangerAction = DangerAction.DeleteDocCategory(dept, dis, cat)
                                },
                                onRequestAddBlockTemplate = { dept, dis, cat ->
                                    templateSubSheet = TemplateSubSheet.EditBlock(dept, dis, cat, block = null)
                                },
                                onRequestEditBlockTemplate = { dept, dis, cat, block ->
                                    templateSubSheet = TemplateSubSheet.EditBlock(dept, dis, cat, block = block)
                                },
                                onExportTemplatesJson = { launchExportTemplateTree() },
                                onImportTemplatesJson = { launchImportTemplateTree() },
                                onDismiss = { templatePickerMode = null }
                            )
                        }

                        // 第四层：极简模式全屏沉浸输入界面（已接入 AI 润色与撤销还原）
                        if (showMinimalFullscreenEditor) {
                            MinimalImmersiveEditorScreen(
                                textValue = textValue,
                                onTextChange = { textValue = it },
                                unicodeMode = unicodeMode,
                                macHexEnabled = macHexEnabled,
                                phrases = phrases,
                                outputProgress = outputProgress,
                                aiConfigured = aiConfig.isConfigured,
                                aiPolishing = aiPolishing,
                                aiError = aiPolishError,
                                canUndoAiPolish = preQuickAiBackup != null,
                                onAiPolish = { draft -> startQuickAiPolish(draft) },
                                onCancelAiPolish = { cancelAiPolish() },
                                onUndoAiPolish = { undoQuickAiPolish() },
                                onOpenAiSettings = {
                                    aiTestStatus = null
                                    aiModelsFetchStatus = null
                                    aiFetchedModels = aiConfig.cachedModels
                                    showAiSettingsScreen = true
                                },
                                onDismissAiError = { aiPolishError = null },
                                onReadClipboard = { readSystemClipboardText(toastIfEmpty = true) },
                                onCopyText = { txt -> copyPlainText(txt, "输入内容") },
                                onSendText = { txt ->
                                    startOutputWithText(txt, taskTitle = "正在输入到电脑")
                                },
                                onSendQuickKey = { key, label -> sendQuickControlKey(key, label) },
                                onSendQuickMod = { combo, label -> sendQuickModCombo(combo, label) },
                                onLongPressPhrase = { idx -> phraseEditorIndex = idx },
                                onAddPhrase = { phraseEditorIndex = -1 },
                                onTogglePause = { togglePauseOutput() },
                                onEmergencyStop = { stopOutput("已急停，所有按键已松开") },
                                onClose = {
                                    cancelAiPolish()
                                    aiPolishError = null
                                    showMinimalFullscreenEditor = false
                                }
                            )
                        }

                        // 第五层：运行诊断日志全屏页
                        if (showRuntimeLogScreen) {
                            RuntimeLogScreen(
                                entries = runtimeLogs,
                                onCopyLog = {
                                    val report = buildRuntimeLogReport(boardState)
                                    PcClipboardStore.copyToSystemClipboard(this@LiteKeyboardActivity, report)
                                    Toast.makeText(
                                        this@LiteKeyboardActivity,
                                        "已复制运行诊断日志（${runtimeLogs.size} 条）",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onExportLog = {
                                    launchExportRuntimeLog(buildRuntimeLogReport(boardState))
                                },
                                onClearLog = {
                                    LogStore.clear()
                                    Toast.makeText(this@LiteKeyboardActivity, "已清空运行日志", Toast.LENGTH_SHORT).show()
                                },
                                onBack = { showRuntimeLogScreen = false }
                            )
                        }
                        // 第六层：AI 病历润色设置全屏页（可从设置页或编辑器内直接唤起）
                        if (showAiSettingsScreen) {
                            AiSettingsScreen(
                                config = aiConfig,
                                availableModels = aiFetchedModels.ifEmpty { aiConfig.cachedModels },
                                fetchingModels = aiFetchingModels,
                                modelsFetchStatus = aiModelsFetchStatus,
                                testing = aiTestingConnection,
                                testStatus = aiTestStatus,
                                onFetchModels = { url, key -> fetchAiModels(url, key) },
                                onTestConnection = { draftCfg -> testAiConnection(draftCfg) },
                                onSave = { savedCfg ->
                                    AiPolishStore.save(this@LiteKeyboardActivity, savedCfg)
                                    aiTestStatus = null
                                    aiModelsFetchStatus = null
                                    showAiSettingsScreen = false
                                    Toast.makeText(this@LiteKeyboardActivity, "AI 润色配置已保存", Toast.LENGTH_SHORT).show()
                                },
                                onBack = {
                                    aiTestJob?.cancel()
                                    aiFetchModelsJob?.cancel()
                                    aiTestingConnection = false
                                    aiFetchingModels = false
                                    showAiSettingsScreen = false
                                }
                            )
                        }
                    }

                    // ==================== 各类 Orion 底部抽屉与确认对话框 ====================

                    if (showQuickModeSheet) {
                        QuickModeSpeedSheet(
                            unicodeMode = unicodeMode,
                            speedLevel = speedLevel,
                            macHexEnabled = macHexEnabled,
                            onSelectUnicodeMode = { applyUnicodeMode(it) },
                            onChangeSpeed = { applySpeed(it) },
                            onDismiss = { showQuickModeSheet = false }
                        )
                    }

                    if (showOfflineDeploySheet) {
                        OfflineScriptDeploySheet(
                            options = offlineOptions,
                            speedLevel = speedLevel,
                            onStartDeploy = { opt ->
                                showOfflineDeploySheet = false
                                launchOfflineScriptDeploy(opt)
                            },
                            onCopySource = { opt ->
                                copyOfflineScriptSource(opt)
                                showOfflineDeploySheet = false
                            },
                            onDismiss = { showOfflineDeploySheet = false }
                        )
                    }

                    debugReportState?.let { report ->
                        DebugDiagnosticsSheet(
                            report = report,
                            onCopyReport = {
                                PcClipboardStore.copyToSystemClipboard(
                                    this@LiteKeyboardActivity,
                                    "${report.formattedText}\n\nRAW: ${report.raw}"
                                )
                                Toast.makeText(this@LiteKeyboardActivity, "已复制硬件诊断报告", Toast.LENGTH_SHORT).show()
                            },
                            onDismiss = { debugReportState = null }
                        )
                    }

                    inspectingClipItem?.let { item ->
                        ClipboardDetailSheet(
                            item = item,
                            fillLabel = if (minimalMode) "填入输入" else "存为新块",
                            onCopy = {
                                copyItemToClipboard(item)
                                inspectingClipItem = null
                            },
                            onFill = {
                                inspectingClipItem = null
                                handleInboxFillAction(item)
                            },
                            onDelete = {
                                PcClipboardStore.deleteItem(this@LiteKeyboardActivity, item.id)
                                inspectingClipItem = null
                                Toast.makeText(this@LiteKeyboardActivity, "已删除记录", Toast.LENGTH_SHORT).show()
                            },
                            onDismiss = { inspectingClipItem = null }
                        )
                    }

                    phraseEditorIndex?.let { idx ->
                        PhraseEditorSheet(
                            editingIndex = idx,
                            initialText = if (idx >= 0) phrases.getOrNull(idx).orEmpty() else "",
                            onSave = { saved ->
                                val next = phrases.toMutableList()
                                if (idx in next.indices) next[idx] = saved else next.add(saved)
                                savePhrases(next)
                                phraseEditorIndex = null
                                Toast.makeText(this@LiteKeyboardActivity, "常用语已保存", Toast.LENGTH_SHORT).show()
                            },
                            onDelete = if (idx in phrases.indices) {
                                {
                                    val next = phrases.toMutableList()
                                    next.removeAt(idx)
                                    savePhrases(next)
                                    phraseEditorIndex = null
                                    Toast.makeText(this@LiteKeyboardActivity, "常用语已删除", Toast.LENGTH_SHORT).show()
                                }
                            } else null,
                            onDismiss = { phraseEditorIndex = null }
                        )
                    }

                    if (showPatientSwitcher) {
                        QuickPatientSwitcherSheet(
                            patients = patientState.patients,
                            departments = departments,
                            activePatientId = activePatient?.id.orEmpty(),
                            onSelect = { chosen ->
                                PatientNotesStore.selectPatient(this@LiteKeyboardActivity, chosen.id)
                                expandedCourseGroupId = null
                                showPatientSwitcher = false
                            },
                            onEditPatient = { target ->
                                showPatientSwitcher = false
                                patientMetaSheetMode = PatientMetaMode.Edit(target)
                            },
                            onCreateNew = {
                                showPatientSwitcher = false
                                patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
                            },
                            onDismiss = { showPatientSwitcher = false }
                        )
                    }

                    templateSubSheet?.let { sub ->
                        when (sub) {
                            is TemplateSubSheet.EditDepartment -> DepartmentEditSheet(
                                editingDept = sub.dept,
                                departments = departments,
                                onConfirmCreate = { name, cloneFromId ->
                                    val created = ClinicalTemplateStore.createDepartment(
                                        context = this@LiteKeyboardActivity,
                                        name = name,
                                        cloneFromDepartmentId = cloneFromId
                                    )
                                    pickerDeptId = created.id
                                    val firstDis = created.diseases.firstOrNull { it.isGeneral } ?: created.diseases.firstOrNull()
                                    pickerDiseaseId = firstDis?.id.orEmpty()
                                    pickerCategoryId = firstDis?.categories?.firstOrNull()?.id.orEmpty()
                                    templateSubSheet = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已创建科室「${created.name}」", Toast.LENGTH_SHORT).show()
                                },
                                onConfirmRename = { deptId, newName ->
                                    ClinicalTemplateStore.renameDepartment(this@LiteKeyboardActivity, deptId, newName)
                                    templateSubSheet = null
                                    Toast.makeText(this@LiteKeyboardActivity, "科室已更名为「$newName」", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { templateSubSheet = null }
                            )

                            is TemplateSubSheet.EditDisease -> DiseaseEditSheet(
                                targetDept = sub.dept,
                                editingDisease = sub.disease,
                                allDepartments = departments,
                                onConfirmCreate = { name, cloneDeptId, cloneDiseaseId ->
                                    val created = ClinicalTemplateStore.createDisease(
                                        context = this@LiteKeyboardActivity,
                                        targetDeptId = sub.dept.id,
                                        diseaseName = name,
                                        cloneFromDeptId = cloneDeptId,
                                        cloneFromDiseaseId = cloneDiseaseId
                                    )
                                    pickerDeptId = sub.dept.id
                                    pickerDiseaseId = created.id
                                    pickerCategoryId = created.categories.firstOrNull()?.id.orEmpty()
                                    templateSubSheet = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已新增疾病谱「${created.name}」", Toast.LENGTH_SHORT).show()
                                },
                                onConfirmRename = { newName ->
                                    val target = sub.disease
                                    if (target != null) {
                                        ClinicalTemplateStore.renameDisease(
                                            this@LiteKeyboardActivity,
                                            sub.dept.id,
                                            target.id,
                                            newName
                                        )
                                        Toast.makeText(this@LiteKeyboardActivity, "疾病谱已更名为「$newName」", Toast.LENGTH_SHORT).show()
                                    }
                                    templateSubSheet = null
                                },
                                onDismiss = { templateSubSheet = null }
                            )

                            is TemplateSubSheet.CreateCategory -> CreateDocCategorySheet(
                                deptName = sub.dept.name,
                                diseaseName = sub.disease.name,
                                onConfirm = { title, deadlineHint, stage ->
                                    val created = ClinicalTemplateStore.createDocCategory(
                                        context = this@LiteKeyboardActivity,
                                        deptId = sub.dept.id,
                                        diseaseId = sub.disease.id,
                                        title = title,
                                        deadlineHint = deadlineHint,
                                        stage = stage
                                    )
                                    pickerCategoryId = created.id
                                    templateSubSheet = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已新增文书分类「${created.title}」", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { templateSubSheet = null }
                            )

                            is TemplateSubSheet.EditBlock -> EditBlockTemplateSheet(
                                categoryTitle = sub.category.title,
                                defaultStage = sub.category.stage,
                                editingBlock = sub.block,
                                onSave = { title, stage, promptText, prefillContent ->
                                    ClinicalTemplateStore.upsertBlockTemplate(
                                        context = this@LiteKeyboardActivity,
                                        deptId = sub.dept.id,
                                        diseaseId = sub.disease.id,
                                        categoryId = sub.category.id,
                                        blockId = sub.block?.id,
                                        title = title,
                                        stage = stage,
                                        promptText = promptText,
                                        prefillContent = prefillContent
                                    )
                                    templateSubSheet = null
                                    Toast.makeText(this@LiteKeyboardActivity, "模板块「$title」已保存", Toast.LENGTH_SHORT).show()
                                },
                                onDelete = sub.block?.let { existing ->
                                    {
                                        ClinicalTemplateStore.deleteBlockTemplate(
                                            context = this@LiteKeyboardActivity,
                                            deptId = sub.dept.id,
                                            diseaseId = sub.disease.id,
                                            categoryId = sub.category.id,
                                            blockId = existing.id
                                        )
                                        templateSubSheet = null
                                        Toast.makeText(this@LiteKeyboardActivity, "已删除模板块「${existing.title}」", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDismiss = { templateSubSheet = null }
                            )
                        }
                    }

                    if (showAddCourseSheet && activePatient != null && activeDisease != null) {
                        AddCourseNoteSheet(
                            patient = activePatient,
                            disease = activeDisease,
                            suggestedPreset = PatientNotesStore.nextSuggestedCoursePreset(activePatient),
                            onConfirm = { courseDate, courseTitle, templates, customTitles ->
                                val (_, created) = PatientNotesStore.addCourseNote(
                                    context = this@LiteKeyboardActivity,
                                    patientId = activePatient.id,
                                    courseDate = courseDate,
                                    courseTitle = courseTitle,
                                    templates = templates,
                                    customTitles = customTitles
                                )
                                showAddCourseSheet = false
                                selectedWorkspaceStage = RecordStage.COURSE
                                // 按用户要求：新建病程后默认保持折叠，点击卡片再展开小病程
                                expandedCourseGroupId = null
                                Toast.makeText(
                                    this@LiteKeyboardActivity,
                                    "已添加「$courseTitle」（${created.size} 块），点击折叠卡片即可展开录入",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onDismiss = { showAddCourseSheet = false }
                        )
                    }

                    editingCourseGroup?.let { (pid, grp) ->
                        EditCourseMetaSheet(
                            group = grp,
                            onConfirm = { newDate, newTitle ->
                                PatientNotesStore.updateCourseMeta(
                                    context = this@LiteKeyboardActivity,
                                    patientId = pid,
                                    courseGroupId = grp.groupId,
                                    newDate = newDate,
                                    newTitle = newTitle
                                )
                                editingCourseGroup = null
                                Toast.makeText(this@LiteKeyboardActivity, "病程日期与标题已更新", Toast.LENGTH_SHORT).show()
                            },
                            onDismiss = { editingCourseGroup = null }
                        )
                    }

                    blockTitleSheetMode?.let { mode ->
                        BlockTitleSheet(
                            isRename = mode is BlockTitleMode.Rename,
                            initialTitle = (mode as? BlockTitleMode.Rename)?.currentTitle.orEmpty(),
                            initialStage = when (mode) {
                                is BlockTitleMode.Add -> mode.defaultStage
                                is BlockTitleMode.Rename -> mode.currentStage
                            },
                            lockedToCourseTitle = (mode as? BlockTitleMode.Add)?.courseTitle?.takeIf { it.isNotBlank() },
                            onConfirm = { newTitle, newStage ->
                                when (mode) {
                                    is BlockTitleMode.Add -> {
                                        val created = PatientNotesStore.addBlock(
                                            context = this@LiteKeyboardActivity,
                                            patientId = mode.patientId,
                                            title = newTitle,
                                            stage = newStage,
                                            courseGroupId = mode.courseGroupId,
                                            courseDate = mode.courseDate,
                                            courseTitle = mode.courseTitle
                                        )
                                        if (created.stage == RecordStage.COURSE && created.courseGroupId.isNotBlank()) {
                                            expandedCourseGroupId = created.courseGroupId
                                        }
                                        blockTitleSheetMode = null
                                        expandedBlockTarget = mode.patientId to created.id
                                    }
                                    is BlockTitleMode.Rename -> {
                                        PatientNotesStore.updateBlock(
                                            context = this@LiteKeyboardActivity,
                                            patientId = mode.patientId,
                                            blockId = mode.blockId,
                                            title = newTitle,
                                            stage = newStage
                                        )
                                        blockTitleSheetMode = null
                                        Toast.makeText(this@LiteKeyboardActivity, "信息块已更新", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onDismiss = { blockTitleSheetMode = null }
                        )
                    }

                    patientMetaSheetMode?.let { mode ->
                        val (sugCode, sugBed) = if (mode is PatientMetaMode.Create) {
                            PatientNotesStore.nextSuggestedIdentity(this@LiteKeyboardActivity)
                        } else {
                            "" to ""
                        }
                        PatientMetaSheet(
                            editingPatient = (mode as? PatientMetaMode.Edit)?.patient,
                            departments = departments,
                            suggestedCode = sugCode,
                            suggestedBed = sugBed,
                            onConfirm = { code, bed, note, deptId, diseaseId ->
                                when (mode) {
                                    is PatientMetaMode.Create -> {
                                        val created = PatientNotesStore.createPatient(
                                            context = this@LiteKeyboardActivity,
                                            code = code,
                                            bedNumber = bed,
                                            note = note,
                                            departmentId = deptId,
                                            diseaseId = diseaseId,
                                            allowBlankBed = true
                                        )
                                        patientMetaSheetMode = null
                                        selectedWorkspaceStage = null
                                        expandedCourseGroupId = null
                                        Toast.makeText(this@LiteKeyboardActivity, "已新建「${created.displayTitle}」", Toast.LENGTH_SHORT).show()
                                        if (mode.switchToInputAfter) {
                                            switchToTab(LiteTabs.INPUT)
                                        }
                                    }
                                    is PatientMetaMode.Edit -> {
                                        PatientNotesStore.updatePatientMeta(
                                            context = this@LiteKeyboardActivity,
                                            patientId = mode.patient.id,
                                            code = code,
                                            bedNumber = bed,
                                            note = note,
                                            departmentId = deptId,
                                            diseaseId = diseaseId
                                        )
                                        patientMetaSheetMode = null
                                        Toast.makeText(this@LiteKeyboardActivity, "患者信息已更新", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onDismiss = { patientMetaSheetMode = null }
                        )
                    }

                    pendingDangerAction?.let { action ->
                        when (action) {
                            is DangerAction.DeleteBlock -> ConfirmDangerDialog(
                                title = "删除信息块「${action.block.title}」",
                                message = "该块包含 ${action.block.content.length} 字，删除后不可恢复，确定删除？",
                                confirmLabel = "删除",
                                onConfirm = {
                                    PatientNotesStore.deleteBlock(this@LiteKeyboardActivity, action.patientId, action.block.id)
                                    if (expandedBlockTarget == (action.patientId to action.block.id)) {
                                        expandedBlockTarget = null
                                    }
                                    pendingDangerAction = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已删除信息块", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { pendingDangerAction = null }
                            )

                            is DangerAction.DeleteCourseGroup -> ConfirmDangerDialog(
                                title = "删除病程「${action.group.title}」",
                                message = "将连同本次病程（${action.group.dateText}）下全部 ${action.group.blocks.size} 个小分块（共 ${action.group.totalChars} 字）一起删除，确定继续？",
                                confirmLabel = "删除病程",
                                onConfirm = {
                                    PatientNotesStore.deleteCourseGroup(
                                        this@LiteKeyboardActivity,
                                        action.patientId,
                                        action.group.groupId
                                    )
                                    if (expandedCourseGroupId == action.group.groupId) {
                                        expandedCourseGroupId = null
                                    }
                                    val deletedIds = action.group.blocks.map { it.id }.toSet()
                                    if (expandedBlockTarget?.first == action.patientId &&
                                        expandedBlockTarget?.second in deletedIds
                                    ) {
                                        expandedBlockTarget = null
                                    }
                                    pendingDangerAction = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已删除本次病程记录", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { pendingDangerAction = null }
                            )

                            is DangerAction.DeletePatient -> ConfirmDangerDialog(
                                title = "删除患者「${action.patient.displayTitle}」",
                                message = "将连同其下全部 ${action.patient.blocks.size} 个信息块（共 ${action.patient.totalChars} 字）永久删除，确定继续？",
                                confirmLabel = "删除患者",
                                onConfirm = {
                                    PatientNotesStore.deletePatient(this@LiteKeyboardActivity, action.patient.id)
                                    if (inspectingPatientId == action.patient.id) inspectingPatientId = null
                                    if (expandedBlockTarget?.first == action.patient.id) expandedBlockTarget = null
                                    pendingDangerAction = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已删除患者记录", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { pendingDangerAction = null }
                            )

                            DangerAction.ClearAllPatients -> ConfirmDangerDialog(
                                title = "清空全部患者档案",
                                message = "确定清空本机全部患者与分块资料？建议先点击导出 .md 备份。",
                                confirmLabel = "清空全部",
                                onConfirm = {
                                    PatientNotesStore.clearAllPatients(this@LiteKeyboardActivity)
                                    inspectingPatientId = null
                                    expandedBlockTarget = null
                                    selectedWorkspaceStage = null
                                    pendingDangerAction = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已清空全部患者档案", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { pendingDangerAction = null }
                            )

                            is DangerAction.DeleteDepartment -> ConfirmDangerDialog(
                                title = "删除科室「${action.dept.name}」",
                                message = "将连同该科室下的全部疾病谱与模板一起删除（不影响已录入的患者病历），确定删除？",
                                confirmLabel = "删除科室",
                                onConfirm = {
                                    ClinicalTemplateStore.deleteDepartment(this@LiteKeyboardActivity, action.dept.id)
                                    pendingDangerAction = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已删除科室「${action.dept.name}」", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { pendingDangerAction = null }
                            )

                            is DangerAction.DeleteDisease -> ConfirmDangerDialog(
                                title = "删除疾病谱「${action.disease.name}」",
                                message = "将从「${action.dept.name}」中删除该疾病谱模板（不影响已录入的患者病历），确定删除？",
                                confirmLabel = "删除病种",
                                onConfirm = {
                                    ClinicalTemplateStore.deleteDisease(this@LiteKeyboardActivity, action.dept.id, action.disease.id)
                                    pendingDangerAction = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已删除疾病谱「${action.disease.name}」", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { pendingDangerAction = null }
                            )

                            is DangerAction.DeleteDocCategory -> ConfirmDangerDialog(
                                title = "删除文书分类「${action.category.title}」",
                                message = "将从「${action.disease.name}」中删除该文书分类及其下模板块，确定删除？",
                                confirmLabel = "删除分类",
                                onConfirm = {
                                    ClinicalTemplateStore.deleteDocCategory(
                                        this@LiteKeyboardActivity,
                                        action.dept.id,
                                        action.disease.id,
                                        action.category.id
                                    )
                                    pendingDangerAction = null
                                    Toast.makeText(this@LiteKeyboardActivity, "已删除文书分类「${action.category.title}」", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = { pendingDangerAction = null }
                            )
                        }
                    }

                    pendingAiFillConfirm?.let { req ->
                        val (titleText, bodyText) = when (req) {
                            is PendingAiFillConfirm.AdmissionParse ->
                                "已有 ${req.filledCount} 个入院分块包含正文" to
                                    "为避免覆盖您已手改的内容，可选择「仅填空白块」，或「覆盖全部重填」（支持一键整批撤销）。"
                            is PendingAiFillConfirm.FirstCourseGenerate ->
                                "首程已有 ${req.filledCount} 个核心分块包含正文" to
                                    "可选择「仅填空白块」保护已有文字，或「覆盖全部重填」（诊疗计划保持留空，支持一键整批撤销）。"
                        }
                        AlertDialog(
                            onDismissRequest = { pendingAiFillConfirm = null },
                            title = { Text(titleText) },
                            text = { Text(bodyText) },
                            confirmButton = {
                                TextButton(onClick = {
                                    pendingAiFillConfirm = null
                                    when (req) {
                                        is PendingAiFillConfirm.AdmissionParse ->
                                            executeAdmissionAiParse(req.patientId, req.deptDiseaseLabel, req.rawCapture, req.templates, overwriteExisting = false)
                                        is PendingAiFillConfirm.FirstCourseGenerate ->
                                            executeFirstCourseAiGenerate(req.patientId, req.deptDiseaseLabel, req.group, req.admissionSummary, overwriteExisting = false)
                                    }
                                }) {
                                    Text("仅填空白块", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                Row {
                                    TextButton(onClick = { pendingAiFillConfirm = null }) {
                                        Text("取消")
                                    }
                                    TextButton(onClick = {
                                        pendingAiFillConfirm = null
                                        when (req) {
                                            is PendingAiFillConfirm.AdmissionParse ->
                                                executeAdmissionAiParse(req.patientId, req.deptDiseaseLabel, req.rawCapture, req.templates, overwriteExisting = true)
                                            is PendingAiFillConfirm.FirstCourseGenerate ->
                                                executeFirstCourseAiGenerate(req.patientId, req.deptDiseaseLabel, req.group, req.admissionSummary, overwriteExisting = true)
                                        }
                                    }) {
                                        Text("覆盖重填", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        )
                    }

                    if (showClearInboxConfirm) {
                        ClearInboxConfirmDialog(
                            onConfirm = {
                                PcClipboardStore.clearHistory(this@LiteKeyboardActivity)
                                showClearInboxConfirm = false
                                Toast.makeText(this@LiteKeyboardActivity, "已清空历史记录", Toast.LENGTH_SHORT).show()
                            },
                            onDismiss = { showClearInboxConfirm = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingClipboardIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        KeyboardRuntime.refreshConnection()
        rememberedDevice = LiteConnectionMemory.load(this)
        rememberedDevice?.let { LiteConnectionMemory.applyToRouter(this, it) }
        KeyboardRuntime.addStateListener(phoneStateListener)
        PcClipboardStore.addListener(pcClipboardListener)
        syncStoreState()

        val board = BoardLink.get(this)
        if (board.isConnected()) {
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.ESP32_S3))
            OutputRouter.applySettingsToBoard(this)
        }
        board.onConnectionStateChanged = { connected ->
            runOnUiThread {
                if (connected) {
                    silentReconnecting = false
                    rememberedDevice = LiteConnectionMemory.load(this@LiteKeyboardActivity)
                    TerminalRegistry.select(this@LiteKeyboardActivity, TerminalRegistry.byId(TerminalRegistry.ESP32_S3))
                    OutputRouter.applySettingsToBoard(this@LiteKeyboardActivity)
                    customStatusBanner = null
                }
            }
        }
        board.onDataReceived = { data ->
            if (data.startsWith("ERR")) {
                runOnUiThread {
                    val msg = when {
                        data.contains("UNI_MODE_NOT_READY") ->
                            "当前开发板固件不支持此中文模式，请更新固件"
                        data.contains("HID_NOT_READY") ->
                            "开发板 USB 尚未就绪或未连接电脑，请检查数据线"
                        else ->
                            "开发板返回错误：$data"
                    }
                    customStatusBanner = StatusBannerState(msg, StatusTone.DANGER)
                    Toast.makeText(this@LiteKeyboardActivity, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
        board.onError = { message ->
            runOnUiThread {
                if (!silentReconnecting) {
                    customStatusBanner = StatusBannerState("连接提示：$message", StatusTone.DANGER)
                }
            }
        }
        maybeSilentReconnectBoard()
    }

    override fun onPause() {
        super.onPause()
        KeyboardRuntime.removeStateListener(phoneStateListener)
        PcClipboardStore.removeListener(pcClipboardListener)
        BoardLink.get(this).apply {
            onConnectionStateChanged = null
            onDataReceived = null
            onError = null
        }
    }

    override fun onDestroy() {
        silentReconnectJob?.cancel()
        aiPolishJob?.cancel()
        aiBatchJob?.cancel()
        aiTestJob?.cancel()
        aiFetchModelsJob?.cancel()
        if (outputControl != null) {
            outputGeneration++
            outputControl?.cancel()
            sendJob?.cancel()
            if (activeOutputIsBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
            outputControl = null
            sendJob = null
        }
        super.onDestroy()
    }

    private fun switchToTab(tab: Int) {
        selectedTab = tab
        if (tab == LiteTabs.INBOX) {
            lastSeenClipId = clipboardItems.firstOrNull()?.id ?: lastSeenClipId
        }
    }

    private fun loadInitialPreferences() {
        unicodeMode = prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK)
        speedLevel = prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10)
        phrases = loadPhrases()
        rememberedDevice = LiteConnectionMemory.load(this)
        phoneHidState = KeyboardRuntime.snapshot()
        syncStoreState()
    }

    private fun syncStoreState() {
        minimalMode = PcClipboardStore.isMinimalModeEnabled(this)
        receiveEnabled = PcClipboardStore.isReceiveEnabled(this)
        autoCopyEnabled = PcClipboardStore.isAutoCopyEnabled(this)
        asciiAltEnabled = PcClipboardStore.isAsciiAltEnabled(this)
        macHexEnabled = PcClipboardStore.isMacHexEnabled(this)
        themeMode = PcClipboardStore.getThemeMode(this)
        paletteId = PcClipboardStore.getPaletteId(this)
        dynamicColor = PcClipboardStore.isDynamicColorEnabled(this)
        clipboardItems = PcClipboardStore.allItems()
        clipboardLastError = PcClipboardStore.lastError()
        if (minimalMode && selectedTab == LiteTabs.PATIENTS) {
            selectedTab = LiteTabs.INPUT
        }
        if (selectedTab == LiteTabs.INBOX) {
            lastSeenClipId = clipboardItems.firstOrNull()?.id ?: lastSeenClipId
        }
    }

    private fun computeDefaultBanner(board: BoardLinkSnapshot): StatusBannerState = when {
        board.connected && board.usbMounted == false ->
            StatusBannerState("手机已连开发板，但开发板 USB 尚未插入电脑", StatusTone.WARN)
        board.connected && board.clipboardSubscribed ->
            StatusBannerState("双链路正常（手机↔板子↔电脑）· 双向剪贴板就绪", StatusTone.NORMAL)
        board.connected && board.hasClipboardChar && !receiveEnabled ->
            StatusBannerState("双链路正常（纯单向）· 双向接收已在设置中关闭", StatusTone.NORMAL)
        board.connected ->
            StatusBannerState("已连接 ESP32-S3-Zero · 可随时发送文字至电脑", StatusTone.NORMAL)
        phoneHidState.connected ->
            StatusBannerState("已直连电脑蓝牙，可以发送文字", StatusTone.NORMAL)
        silentReconnecting ->
            StatusBannerState("正在后台静默重连上次记住的 ESP32-S3-Zero…", StatusTone.ACCENT)
        else ->
            StatusBannerState("点击左上角状态药丸扫描并连接 ESP32-S3-Zero", StatusTone.NORMAL)
    }

    // ==================== 偏好设置与工作模式同步 ====================

    private fun applyMinimalMode(enabled: Boolean) {
        minimalMode = enabled
        PcClipboardStore.setMinimalModeEnabled(this, enabled)
        if (enabled) {
            expandedBlockTarget = null
            inspectingPatientId = null
            if (selectedTab == LiteTabs.PATIENTS) {
                selectedTab = LiteTabs.INPUT
            }
        } else {
            showMinimalFullscreenEditor = false
        }
        Toast.makeText(
            this,
            if (enabled) "已开启极简模式（单框快速输入，下次打开自动记住）"
            else "已切回临床分块模式（含患者档案与 .md 导出）",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun applyUnicodeMode(mode: Int) {
        unicodeMode = mode
        prefs.edit().putInt(KEY_UNICODE_MODE, mode).apply()
        KeyboardRuntime.hidProtocol()?.setUnicodeMode(mode)
        BoardLink.setUnicodeMode(mode)
    }

    private fun applySpeed(level: Int) {
        val clamped = level.coerceIn(1, 10)
        speedLevel = clamped
        prefs.edit().putInt(KEY_SPEED_LEVEL, clamped).apply()
        KeyboardRuntime.hidProtocol()?.setSpeed(clamped)
        BoardLink.setSpeed(clamped)
    }

    private fun applyAsciiAlt(enabled: Boolean) {
        asciiAltEnabled = enabled
        PcClipboardStore.setAsciiAltEnabled(this, enabled)
        BoardLink.setAsciiAltInGbk(enabled)
        Toast.makeText(
            this,
            if (enabled) "已开启防中文输入法截胡 (ASCII_ALT=1)" else "已关闭防输入法截胡 (ASCII_ALT=0)",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun applyMacHex(enabled: Boolean) {
        macHexEnabled = enabled
        PcClipboardStore.setMacHexEnabled(this, enabled)
        BoardLink.setMacHexMode(enabled)
        Toast.makeText(
            this,
            if (enabled) "十六进制已切换为 macOS 模式 (MAC_HEX=1)" else "十六进制已切换为 Windows 模式 (MAC_HEX=0)",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun applyReceiveEnabled(enabled: Boolean) {
        receiveEnabled = enabled
        PcClipboardStore.setReceiveEnabled(this, enabled)
        if (BoardLink.isConnected() && BoardLink.hasClipboardCharacteristic()) {
            val dispatched = BoardLink.setClipboardReceiveEnabled(enabled)
            val tip = if (enabled) {
                if (dispatched) "已开启并同步订阅 BLE 0x1237" else "已开启，下次连接自动订阅"
            } else {
                "已关闭并同步退订 BLE 0x1237（纯单向模式）"
            }
            Toast.makeText(this, tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, if (enabled) "已开启双向剪贴板接收" else "已关闭双向剪贴板接收", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyAutoCopyEnabled(enabled: Boolean) {
        autoCopyEnabled = enabled
        PcClipboardStore.setAutoCopyEnabled(this, enabled)
    }

    private fun applyThemeMode(mode: Int) {
        themeMode = mode
        PcClipboardStore.setThemeMode(this, mode)
    }

    private fun applyDynamicColor(enabled: Boolean) {
        dynamicColor = enabled
        PcClipboardStore.setDynamicColorEnabled(this, enabled)
    }

    private fun applyPalette(id: String) {
        paletteId = id
        if (dynamicColor) {
            dynamicColor = false
            PcClipboardStore.setDynamicColorEnabled(this, false)
        }
        PcClipboardStore.setPaletteId(this, id)
    }

    // ==================== 患者分块动作 & Markdown 导出 ====================

    private fun launchExportMarkdown(fileName: String, markdownContent: String) {
        pendingExportMarkdown = markdownContent
        try {
            exportMarkdownLauncher.launch(fileName)
        } catch (e: Exception) {
            pendingExportMarkdown = null
            Toast.makeText(this, "无法调起系统文件选择器：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchExportRuntimeLog(reportText: String) {
        pendingExportLog = reportText
        try {
            exportLogLauncher.launch(LogStore.suggestedLogFileName())
        } catch (e: Exception) {
            pendingExportLog = null
            Toast.makeText(this, "无法调起系统文件选择器：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun buildRuntimeLogReport(board: BoardLinkSnapshot): String {
        val versionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
        }.getOrDefault("unknown")
        val bleSummary = when {
            board.connected -> "已连接 (${board.deviceName ?: "ESP32"} / ${board.address ?: "-"})"
            phoneHidState.connected -> "手机直连电脑 (${phoneHidState.deviceName ?: "-"})"
            else -> "未连接"
        }
        val usbSummary = when (board.usbMounted) {
            true -> if (board.clipboardSubscribed) "已挂载电脑 (双向 0x1237 已订阅)" else "已挂载电脑 (单向)"
            false -> "未挂载电脑 (仅供电或未插稳)"
            null -> "未知 / 待连接"
        }
        val modeName = when (unicodeMode) {
            TypingEngine.MODE_GBK -> "GBK"
            TypingEngine.MODE_HEX -> if (macHexEnabled) "Mac十六进制" else "Win十六进制"
            TypingEngine.MODE_ALTX -> "Alt+X"
            else -> "Unicode十进制"
        }
        val headers = listOf(
            "应用版本" to versionName,
            "手机机型" to "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})",
            "手机↔硬件" to bleSummary,
            "硬件↔电脑" to usbSummary,
            "输入参数" to "$modeName · ${speedLevel}档 · ASCII_ALT=${if (asciiAltEnabled) 1 else 0} · MAC_HEX=${if (macHexEnabled) 1 else 0}"
        )
        return LogStore.formatForExport(headers)
    }

    private fun pasteClipboardIntoBlock(patientId: String, block: PatientBlock) {
        val clip = readSystemClipboardText(toastIfEmpty = true)
        if (clip.isBlank()) return
        val merged = if (block.content.isBlank()) clip else "${block.content.trimEnd()}\n$clip"
        PatientNotesStore.updateBlock(this, patientId, block.id, content = merged)
        Toast.makeText(
            this,
            if (block.content.isBlank()) "已粘贴 ${clip.length} 字到「${block.title}」"
            else "已追加粘贴 ${clip.length} 字到「${block.title}」",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun requestDeleteBlock(patientId: String, block: PatientBlock) {
        if (block.content.isBlank()) {
            PatientNotesStore.deleteBlock(this, patientId, block.id)
            if (expandedBlockTarget == (patientId to block.id)) expandedBlockTarget = null
            Toast.makeText(this, "已删除空白块「${block.title}」", Toast.LENGTH_SHORT).show()
        } else {
            pendingDangerAction = DangerAction.DeleteBlock(patientId, block)
        }
    }

    private fun requestDeleteCourseGroup(patientId: String, group: CourseNoteGroup) {
        if (group.totalChars == 0) {
            PatientNotesStore.deleteCourseGroup(this, patientId, group.groupId)
            if (expandedCourseGroupId == group.groupId) expandedCourseGroupId = null
            Toast.makeText(this, "已删除空白病程「${group.title}」", Toast.LENGTH_SHORT).show()
        } else {
            pendingDangerAction = DangerAction.DeleteCourseGroup(patientId, group)
        }
    }

    // ==================== AI 病历润色、极简润色、入院拆块与首程联动生成 ====================

    private fun startQuickAiPolish(rawText: String) {
        if (aiPolishing) return
        val cfg = AiPolishStore.current(this)
        if (!cfg.isConfigured) {
            aiTestStatus = null
            aiModelsFetchStatus = null
            aiFetchedModels = cfg.cachedModels
            showAiSettingsScreen = true
            Toast.makeText(this, "请先填入 DeepSeek / OpenAI 兼容 API Key", Toast.LENGTH_SHORT).show()
            return
        }
        if (rawText.isBlank()) {
            Toast.makeText(this, "输入框为空，请先输入或粘贴需要润色的文字", Toast.LENGTH_SHORT).show()
            return
        }
        aiPolishError = null
        aiPolishing = true
        val backup = rawText
        aiPolishJob?.cancel()
        aiPolishJob = lifecycleScope.launch {
            val result = AiPolishClient.polishQuickText(cfg, rawText)
            aiPolishing = false
            result.onSuccess { polished ->
                preQuickAiBackup = backup
                textValue = TextFieldValue(polished, TextRange(polished.length))
                Toast.makeText(this@LiteKeyboardActivity, "AI 润色完成，可核对后发送到电脑", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                if (err !is CancellationException) {
                    aiPolishError = err.message ?: "AI 润色失败"
                }
            }
        }
    }

    private fun undoQuickAiPolish() {
        val old = preQuickAiBackup ?: return
        textValue = TextFieldValue(old, TextRange(old.length))
        preQuickAiBackup = null
        Toast.makeText(this, "已恢复 AI 润色前内容", Toast.LENGTH_SHORT).show()
    }

    private fun startAiPolishForBlock(
        patientId: String,
        blockId: String,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String,
        sectionKey: String = SectionKeys.FREE,
        admissionContext: String = ""
    ) {
        if (aiPolishing) return
        val cfg = AiPolishStore.current(this)
        if (!cfg.isConfigured) {
            aiTestStatus = null
            aiModelsFetchStatus = null
            aiFetchedModels = cfg.cachedModels
            showAiSettingsScreen = true
            Toast.makeText(this, "请先填入 DeepSeek / OpenAI 兼容 API Key", Toast.LENGTH_SHORT).show()
            return
        }
        val isFromAdmissionCapable = sectionKey in setOf(
            SectionKeys.CASE_SUMMARY,
            SectionKeys.PRELIM_DX,
            SectionKeys.DX_BASIS,
            SectionKeys.DDX
        ) || blockTitle.contains("鉴别诊断")
        if (rawDraft.isBlank() && !(isFromAdmissionCapable && admissionContext.isNotBlank())) {
            val tip = if (isFromAdmissionCapable) {
                "请先完善入院记录或在此语音输入内容后再点击 AI"
            } else {
                "请先在下方正文框语音输入或填入内容后再 AI 润色"
            }
            Toast.makeText(this, tip, Toast.LENGTH_SHORT).show()
            return
        }
        aiPolishError = null
        aiPolishing = true
        val backupBeforePolish = rawDraft
        aiPolishJob?.cancel()
        aiPolishJob = lifecycleScope.launch {
            val result = AiPolishClient.polishClinicalBlock(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                blockTitle = blockTitle,
                templateHint = templateHint,
                qcItems = qcItems,
                rawDraft = rawDraft,
                sectionKey = sectionKey,
                admissionContext = admissionContext
            )
            aiPolishing = false
            result.onSuccess { polished ->
                preAiBackup = (patientId to blockId) to backupBeforePolish
                PatientNotesStore.updateBlock(
                    context = this@LiteKeyboardActivity,
                    patientId = patientId,
                    blockId = blockId,
                    content = polished
                )
                Toast.makeText(this@LiteKeyboardActivity, "AI 处理完成，请核对临床事实后再发送", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                if (err !is CancellationException) {
                    aiPolishError = err.message ?: "AI 处理失败"
                }
            }
        }
    }

    private fun requestAdmissionAiParse(patient: PatientRecord, deptDiseaseLabel: String, disease: DiseaseNode) {
        if (aiBatchBusyTag != null) return
        val cfg = AiPolishStore.current(this)
        if (!cfg.isConfigured) {
            aiTestStatus = null
            aiModelsFetchStatus = null
            aiFetchedModels = cfg.cachedModels
            showAiSettingsScreen = true
            Toast.makeText(this, "请先填入 DeepSeek / OpenAI 兼容 API Key", Toast.LENGTH_SHORT).show()
            return
        }
        val raw = patient.admissionRawCapture.trim()
        if (raw.isEmpty()) {
            Toast.makeText(this, "请先在上方统一语音采集框录入或粘贴病史内容", Toast.LENGTH_SHORT).show()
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
            executeAdmissionAiParse(patient.id, deptDiseaseLabel, raw, templates, overwriteExisting = true)
        }
    }

    private fun executeAdmissionAiParse(
        patientId: String,
        deptDiseaseLabel: String,
        rawCapture: String,
        templates: List<BlockTemplateNode>,
        overwriteExisting: Boolean
    ) {
        val cfg = AiPolishStore.current(this)
        aiBatchError = null
        aiBatchBusyTag = "admission"
        aiBatchJob?.cancel()
        val targets = templates.map { tpl ->
            AdmissionTargetBlock(
                sectionKey = tpl.sectionKey.ifBlank { tpl.title },
                title = tpl.title,
                templateHint = tpl.promptText,
                isTemplateStandardized = tpl.sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS
            )
        }
        aiBatchJob = lifecycleScope.launch {
            val res = AiPolishClient.parseAdmissionCapture(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                rawCapture = rawCapture,
                targets = targets
            )
            aiBatchBusyTag = null
            res.onSuccess { parsedMap ->
                val (backup, updated) = PatientNotesStore.applyParsedAdmissionBlocks(
                    context = this@LiteKeyboardActivity,
                    patientId = patientId,
                    templates = templates,
                    parsedByKeyOrTitle = parsedMap,
                    overwriteExisting = overwriteExisting
                )
                preBatchBlocksBackup = Triple(patientId, "admission", backup)
                Toast.makeText(
                    this@LiteKeyboardActivity,
                    "已自动拆解填入 $updated 个入院分块，请逐块核对后发送",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                if (err !is CancellationException) {
                    aiBatchError = err.message ?: "入院病史拆解失败"
                }
            }
        }
    }

    private fun requestFirstCourseAiGenerate(patient: PatientRecord, deptDiseaseLabel: String, group: CourseNoteGroup) {
        if (aiBatchBusyTag != null) return
        val cfg = AiPolishStore.current(this)
        if (!cfg.isConfigured) {
            aiTestStatus = null
            aiModelsFetchStatus = null
            aiFetchedModels = cfg.cachedModels
            showAiSettingsScreen = true
            Toast.makeText(this, "请先填入 DeepSeek / OpenAI 兼容 API Key", Toast.LENGTH_SHORT).show()
            return
        }
        val admSummary = PatientNotesStore.buildAdmissionContextSummary(patient)
        if (admSummary.isBlank()) {
            Toast.makeText(this, "请先在「入院」栏目完善入院记录（或入院统一采集框）后再生成首程", Toast.LENGTH_LONG).show()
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
            executeFirstCourseAiGenerate(patient.id, deptDiseaseLabel, group, admSummary, overwriteExisting = true)
        }
    }

    private fun executeFirstCourseAiGenerate(
        patientId: String,
        deptDiseaseLabel: String,
        group: CourseNoteGroup,
        admissionSummary: String,
        overwriteExisting: Boolean
    ) {
        val cfg = AiPolishStore.current(this)
        aiBatchError = null
        aiBatchBusyTag = group.groupId
        aiBatchJob?.cancel()
        val summaryHint = group.blocks.firstOrNull { it.sectionKey == SectionKeys.CASE_SUMMARY }?.templateHint.orEmpty()
        val prelimHint = group.blocks.firstOrNull { it.sectionKey == SectionKeys.PRELIM_DX }?.templateHint.orEmpty()
        val dxHint = group.blocks.firstOrNull { it.sectionKey == SectionKeys.DX_BASIS }?.templateHint.orEmpty()
        val targets = listOf(
            CourseTargetBlock(SectionKeys.CASE_SUMMARY, "病例特点", summaryHint),
            CourseTargetBlock(SectionKeys.PRELIM_DX, "初步诊断", prelimHint),
            CourseTargetBlock(SectionKeys.DX_BASIS, "诊断依据", dxHint)
        )
        aiBatchJob = lifecycleScope.launch {
            val res = AiPolishClient.generateFirstCourseFromAdmission(
                config = cfg,
                deptDiseaseLabel = deptDiseaseLabel,
                admissionSummary = admissionSummary,
                targets = targets
            )
            aiBatchBusyTag = null
            res.onSuccess { generatedMap ->
                val (backup, updated) = PatientNotesStore.applyGeneratedFirstCourseBlocks(
                    context = this@LiteKeyboardActivity,
                    patientId = patientId,
                    courseGroupId = group.groupId,
                    generatedByKeyOrTitle = generatedMap,
                    overwriteExisting = overwriteExisting
                )
                preBatchBlocksBackup = Triple(patientId, group.groupId, backup)
                Toast.makeText(
                    this@LiteKeyboardActivity,
                    "已依据入院记录生成 $updated 项首程核心块（诊疗计划保持留空）",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                if (err !is CancellationException) {
                    aiBatchError = err.message ?: "首程核心块生成失败"
                }
            }
        }
    }

    private fun cancelBatchAi() {
        aiBatchJob?.cancel()
        aiBatchJob = null
        aiBatchBusyTag = null
    }

    private fun undoBatchAi() {
        val snap = preBatchBlocksBackup ?: return
        PatientNotesStore.restorePatientBlocks(this, snap.first, snap.third)
        preBatchBlocksBackup = null
        Toast.makeText(this, "已整批撤销还原操作前的分块内容", Toast.LENGTH_SHORT).show()
    }

    private fun cancelAiPolish() {
        aiPolishJob?.cancel()
        aiPolishJob = null
        aiPolishing = false
    }

    private fun undoAiPolish() {
        val backup = preAiBackup ?: return
        val (target, oldText) = backup
        PatientNotesStore.updateBlock(
            context = this,
            patientId = target.first,
            blockId = target.second,
            content = oldText
        )
        preAiBackup = null
        Toast.makeText(this, "已恢复 AI 润色前原稿", Toast.LENGTH_SHORT).show()
    }

    private fun testAiConnection(draftConfig: AiPolishConfig) {
        aiTestJob?.cancel()
        aiTestingConnection = true
        aiTestStatus = null
        aiTestJob = lifecycleScope.launch {
            val result = AiPolishClient.testConnection(draftConfig)
            aiTestingConnection = false
            val pair = result.fold(
                onSuccess = { true to it },
                onFailure = { false to (it.message ?: "连接测试失败") }
            )
            aiTestStatus = pair
            Toast.makeText(this@LiteKeyboardActivity, pair.second, Toast.LENGTH_SHORT).show()
        }
    }

    private fun fetchAiModels(baseUrl: String, apiKey: String) {
        aiFetchModelsJob?.cancel()
        aiFetchingModels = true
        aiModelsFetchStatus = null
        aiFetchModelsJob = lifecycleScope.launch {
            val result = AiPolishClient.fetchModels(baseUrl, apiKey)
            aiFetchingModels = false
            result.onSuccess { models ->
                aiFetchedModels = models
                AiPolishStore.updateCachedModels(this@LiteKeyboardActivity, models)
                val msg = "已获取 ${models.size} 个可用模型，点击上方芯片即可选用"
                aiModelsFetchStatus = true to msg
                Toast.makeText(this@LiteKeyboardActivity, msg, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                if (err !is CancellationException) {
                    val msg = err.message ?: "获取模型列表失败"
                    aiModelsFetchStatus = false to msg
                    Toast.makeText(this@LiteKeyboardActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openTemplatePicker(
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

    private fun launchExportTemplateTree() {
        val json = ClinicalTemplateStore.exportToJson()
        pendingExportTemplatesJson = json
        try {
            exportTemplatesLauncher.launch(ClinicalTemplateStore.suggestedExportFileName())
        } catch (e: Exception) {
            pendingExportTemplatesJson = null
            Toast.makeText(this, "无法调起系统文件选择器：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchImportTemplateTree() {
        try {
            importTemplatesLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        } catch (e: Exception) {
            Toast.makeText(this, "无法调起系统文件选择器：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun sendBlockToPc(block: PatientBlock) {
        if (block.content.isBlank()) {
            Toast.makeText(this, "「${block.title}」正文为空", Toast.LENGTH_SHORT).show()
            return
        }
        startOutputWithText(block.content, taskTitle = "发送「${block.title}」")
    }

    private fun sendCourseGroupToPc(group: CourseNoteGroup) {
        val combined = PatientNotesStore.formatCourseGroupForTyping(group)
        if (combined.isBlank()) {
            Toast.makeText(this, "「${group.title}」暂无可发送的正文内容", Toast.LENGTH_SHORT).show()
            return
        }
        startOutputWithText(combined, taskTitle = "发送「${group.title}」")
    }

    private fun sendBatchBlocksOfPatient(patient: PatientRecord, stageFilter: RecordStage?) {
        val combined = PatientNotesStore.formatPatientForTyping(patient, stageFilter)
        if (combined.isBlank()) {
            val label = stageFilter?.label ?: "当前患者"
            Toast.makeText(this, "「$label」暂无可发送的正文内容", Toast.LENGTH_SHORT).show()
            return
        }
        val taskLabel = if (stageFilter != null) {
            "发送「${patient.displayTitle}」${stageFilter.label}"
        } else {
            "发送「${patient.displayTitle}」全部文书"
        }
        startOutputWithText(combined, taskTitle = taskLabel)
    }

    private fun importClipboardTextAsNewBlock(text: String) {
        if (text.isBlank()) return
        val patient = PatientNotesStore.activePatient(this)
        if (patient == null) {
            Toast.makeText(this, "请先新建一位患者档案，再将剪贴板存为信息块", Toast.LENGTH_LONG).show()
            patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
            return
        }
        val timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val title = "来自电脑 $timeLabel"
        val stage = selectedWorkspaceStage ?: RecordStage.ADMISSION
        PatientNotesStore.addBlock(
            context = this,
            patientId = patient.id,
            title = title,
            initialContent = text,
            stage = stage,
            sectionKey = SectionKeys.LABS
        )
        Toast.makeText(this, "已为「${patient.displayTitle}」新建块「$title」（${text.length} 字）", Toast.LENGTH_SHORT).show()
    }

    private fun handleInboxFillAction(item: ReceivedClipboardItem) {
        if (minimalMode) {
            fillTextToInput(item.text)
            switchToTab(LiteTabs.INPUT)
        } else {
            importClipboardTextAsNewBlock(item.text)
            switchToTab(LiteTabs.INPUT)
        }
    }

    private fun copyPlainText(text: String, label: String) {
        if (text.isBlank()) {
            Toast.makeText(this, "「$label」暂无文字可复制", Toast.LENGTH_SHORT).show()
            return
        }
        val ok = PcClipboardStore.copyToSystemClipboard(this, text)
        Toast.makeText(
            this,
            if (ok) "已复制「$label」（${text.length} 字）" else "写入剪贴板失败",
            Toast.LENGTH_SHORT
        ).show()
    }

    // ==================== 快捷粘贴 / 编辑微键 / 常用语 ====================

    private fun readSystemClipboardText(toastIfEmpty: Boolean): String {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        if (text.isBlank() && toastIfEmpty) {
            Toast.makeText(this, "手机剪贴板为空", Toast.LENGTH_SHORT).show()
        }
        return text
    }

    private fun pasteFromSystemClipboard(autoSend: Boolean) {
        if (outputControl != null) {
            Toast.makeText(this, "正在发送中，请先停止", Toast.LENGTH_SHORT).show()
            return
        }
        val text = readSystemClipboardText(toastIfEmpty = true)
        if (text.isBlank()) return
        textValue = TextFieldValue(text = text, selection = TextRange(text.length))
        if (autoSend) {
            Toast.makeText(this, "已粘贴 ${text.length} 字，开始发送", Toast.LENGTH_SHORT).show()
            startOutputFromBeginning()
        } else {
            Toast.makeText(this, "已粘贴 ${text.length} 字（长按粘贴可直接发送）", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkBoardUsbReadyForTyping(terminal: TerminalDefinition = OutputRouter.selected(this)): Boolean {
        if (terminal.isBoard && BoardLink.isConnected() && BoardLink.isBoardUsbMounted() == false) {
            val msg = "开发板 USB 尚未连接电脑，请检查数据线后再发送"
            LogStore.append(LogChannel.BOARD_PC, LogLevel.WARN, "发送已前置拦截：$msg")
            customStatusBanner = StatusBannerState(msg, StatusTone.WARN)
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            return false
        }
        return true
    }

    private fun sendQuickControlKey(keyName: String, label: String) {
        if (outputControl != null) {
            Toast.makeText(this, "正在长文输入中，请先暂停或急停", Toast.LENGTH_SHORT).show()
            return
        }
        if (BoardLink.isConnected()) {
            if (!checkBoardUsbReadyForTyping(TerminalRegistry.byId(TerminalRegistry.ESP32_S3))) return
            BoardLink.sendKey(keyName)
            customStatusBanner = StatusBannerState("已发送按键：$label", StatusTone.ACCENT)
        } else {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendQuickModCombo(combo: String, label: String) {
        if (outputControl != null) {
            Toast.makeText(this, "正在长文输入中，请先暂停或急停", Toast.LENGTH_SHORT).show()
            return
        }
        if (BoardLink.isConnected()) {
            if (!checkBoardUsbReadyForTyping(TerminalRegistry.byId(TerminalRegistry.ESP32_S3))) return
            BoardLink.sendMod(combo)
            customStatusBanner = StatusBannerState("已发送快捷键：$label", StatusTone.ACCENT)
        } else {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
        }
    }

    private fun insertPhraseAtCursor(phrase: String) {
        val src = textValue.text
        val start = textValue.selection.start.coerceIn(0, src.length)
        val end = textValue.selection.end.coerceIn(0, src.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val prefix = if (from > 0 && src[from - 1] != ' ' && src[from - 1] != '\n') " " else ""
        val suffix = if (to < src.length && src[to] != ' ' && src[to] != '\n') " " else ""
        val merged = src.substring(0, from) + prefix + phrase + suffix + src.substring(to)
        val cursor = from + prefix.length + phrase.length
        textValue = TextFieldValue(text = merged, selection = TextRange(cursor))
    }

    private fun loadPhrases(): List<String> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_PHRASES, "[]"))
        buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }.getOrDefault(emptyList())

    private fun savePhrases(list: List<String>) {
        phrases = list
        val arr = JSONArray()
        list.forEach(arr::put)
        prefs.edit().putString(KEY_PHRASES, arr.toString()).apply()
    }

    private fun clearInput() {
        if (outputControl != null) stopOutput("输出已停止，输入内容已清空")
        textValue = TextFieldValue("")
        customStatusBanner = StatusBannerState("输入内容已清空", StatusTone.NORMAL)
    }

    // ==================== 硬件 DEBUG 诊断 ====================

    private fun runBoardDiagnostics() {
        if (!BoardLink.isConnected()) {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
            return
        }
        if (outputControl != null) {
            Toast.makeText(this, "正在发送中，请等待完成或先急停", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "正在查询开发板内部状态…", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            try {
                val raw = BoardLink.sendCommandAwait("DEBUG")
                debugReportState = parseDebugReport(raw)
            } catch (e: Exception) {
                Toast.makeText(this@LiteKeyboardActivity, "诊断查询失败：${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun parseDebugReport(raw: String): DebugReportState {
        val body = raw.removePrefix("DBG:").trim()
        val kv = linkedMapOf<String, String>()
        body.split(' ').forEach { token ->
            val eq = token.indexOf('=')
            if (eq > 0) kv[token.substring(0, eq)] = token.substring(eq + 1)
        }
        if (kv.isEmpty()) {
            return DebugReportState(raw, "原始响应：$raw", listOf("原始响应" to raw))
        }
        val umodText = when (kv["umod"]) {
            "0" -> "十进制 (0)"
            "1" -> "十六进制 / Mac (1)"
            "2" -> "GBK (2)"
            "3" -> "Alt+X (3)"
            else -> kv["umod"] ?: "-"
        }
        val rows = buildList {
            add("蓝牙链路（手机↔板子）" to "已连接")
            add("USB 挂载（板子↔电脑）" to if (kv["mount"] == "1") "已挂载到电脑" else "未挂载（仅供电）")
            add("USB 休眠状态" to if (kv["susp"] == "1") "已挂起（发字自动唤醒）" else "活跃正常")
            add("USB HID 就绪" to if (kv["hidrdy"] == "1") "就绪" else "忙碌/未就绪")
            add("主机 NumLock" to "${kv["nl"] ?: "-"}（已知/开启）")
            add("主机 CapsLock" to "${kv["cl"] ?: "-"}（已知/开启）")
            add("中文模式 / 速度" to "$umodText · ${kv["spd"] ?: "-"} 档")
            add("防输入法截胡 (ASCII_ALT)" to if (kv["aalt"] == "1") "开启" else "关闭")
            add("Mac 十六进制映射 (MAC_HEX)" to if (kv["mhex"] == "1") "开启" else "关闭")
            add("固件 Profile" to if (kv["bidir"] == "1") "双向 (0x303A:0x4012)" else "纯单向键盘")
            kv["csub"]?.let { add("0x1237 订阅状态" to "$it（Notify/Indicate）") }
            kv["sn"]?.let { add("设备序列号" to it) }
        }
        val formatted = rows.joinToString("\n") { (k, v) -> "• $k：$v" }
        return DebugReportState(raw = raw, formattedText = formatted, rows = rows)
    }

    // ==================== 离线释放 PC 引导脚本 ====================

    private fun copyOfflineScriptSource(option: OfflineScriptOption) {
        val text = readAssetAscii(option.assetPath)
        if (text.isNullOrBlank()) {
            Toast.makeText(this, "未找到内置脚本资源：${option.assetPath}", Toast.LENGTH_LONG).show()
            return
        }
        PcClipboardStore.copyToSystemClipboard(this, text)
        Toast.makeText(this, "已复制 ${option.targetFileName} 源码（${text.length} 字符）", Toast.LENGTH_SHORT).show()
    }

    private fun launchOfflineScriptDeploy(option: OfflineScriptOption) {
        if (outputControl != null) {
            Toast.makeText(this, "当前已有输出任务在进行，请先停止", Toast.LENGTH_SHORT).show()
            return
        }
        if (!BoardLink.isConnected()) {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LiteConnectionActivity::class.java))
            return
        }
        if (!checkBoardUsbReadyForTyping(TerminalRegistry.byId(TerminalRegistry.ESP32_S3))) return
        val scriptText = readAssetAscii(option.assetPath)
        if (scriptText.isNullOrBlank()) {
            Toast.makeText(this, "未找到内置脚本资源：${option.assetPath}", Toast.LENGTH_LONG).show()
            return
        }
        val lines = scriptText.replace("\r\n", "\n").split('\n').dropLastWhile { it.isEmpty() }
        expandedBlockTarget = null
        inspectingPatientId = null
        showMinimalFullscreenEditor = false
        switchToTab(LiteTabs.INPUT)
        LogStore.append(
            LogChannel.BOARD_PC,
            LogLevel.INFO,
            "开始离线部署脚本：${option.targetFileName}（共 ${lines.size} 行，速度 ${speedLevel} 档）"
        )

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = true
        val targetDevice = BoardLink.connectedName() ?: "ESP32-S3-Zero"
        outputProgress = OutputProgressState(
            active = true,
            paused = false,
            countdownSec = 3,
            sent = 0,
            total = lines.size,
            taskTitle = "释放 ${option.targetFileName}",
            unitLabel = "行",
            deviceLabel = targetDevice
        )
        customStatusBanner = StatusBannerState("目标设备：$targetDevice", StatusTone.ACCENT)

        control.onProgress = { sent, total ->
            runOnUiThread {
                if (generation == outputGeneration && outputControl === control) {
                    outputProgress = outputProgress.copy(sent = sent, total = total, countdownSec = 0)
                }
            }
        }

        sendJob = lifecycleScope.launch {
            try {
                for (sec in 3 downTo 1) {
                    control.checkpoint()
                    if (control.cancelled) throw CancellationException("Output stopped")
                    outputProgress = outputProgress.copy(countdownSec = sec)
                    delay(1000)
                }
                outputProgress = outputProgress.copy(countdownSec = 0)

                val board = BoardLink.get(this@LiteKeyboardActivity)
                if (!board.isConnected()) error("开发板连接已断开")
                val spdResp = board.sendCommandAwait("SPEED:$speedLevel")
                if (spdResp.startsWith("ERR")) error(spdResp)
                val modeResp = board.sendCommandAwait("UMOD:$unicodeMode")
                if (modeResp.startsWith("ERR")) error(modeResp)
                // 离线引导脚本 100% 纯 ASCII，确保释放期间不触发 GBK ASCII_ALT 慢速 Alt 码
                board.sendCommandAwait("ASCII_ALT:0")

                for ((index, line) in lines.withIndex()) {
                    control.checkpoint()
                    if (control.cancelled) throw CancellationException("Output stopped")
                    if (line.isNotEmpty()) {
                        val resp = board.sendCommandAwait("TEXT:$line", timeoutMs = 25_000)
                        if (resp.startsWith("ERR")) error(resp)
                    }
                    val enterResp = board.sendCommandAwait("KEY:ENTER", timeoutMs = 15_000)
                    if (enterResp.startsWith("ERR")) error(enterResp)
                    control.onProgress?.invoke(index + 1, lines.size)
                }
                // 恢复用户原本的 ASCII_ALT 开关设置
                if (asciiAltEnabled) {
                    runCatching { board.sendCommandAwait("ASCII_ALT:1") }
                }
                finishOutput(generation, true, "脚本释放完成！请保存为 ${option.targetFileName} 并双击运行")
            } catch (error: CancellationException) {
                if (asciiAltEnabled && BoardLink.isConnected()) BoardLink.setAsciiAltInGbk(true)
                if (generation == outputGeneration && !control.cancelled) {
                    finishOutput(generation, false, "脚本释放已中断")
                }
            } catch (error: Exception) {
                if (asciiAltEnabled && BoardLink.isConnected()) BoardLink.setAsciiAltInGbk(true)
                finishOutput(generation, false, error.message ?: "脚本释放失败")
            }
        }
    }

    private fun readAssetAscii(assetPath: String): String? = runCatching {
        assets.open(assetPath).bufferedReader(Charsets.US_ASCII).use { it.readText() }
    }.getOrNull()

    // ==================== 普通文本 / 分块文本发送与暂停/急停 ====================

    private fun startOutputFromBeginning() {
        startOutputWithText(textValue.text, taskTitle = "正在输入到电脑")
    }

    private fun startOutputWithText(rawText: String, taskTitle: String = "正在输入到电脑") {
        if (outputControl != null) {
            Toast.makeText(this, "当前已有输出任务在进行，请先暂停或急停", Toast.LENGTH_SHORT).show()
            return
        }
        val text = rawText.replace("\r\n", "\n").replace('\r', '\n')
        if (text.isBlank()) {
            Toast.makeText(this, "请先输入要发送的文字", Toast.LENGTH_SHORT).show()
            return
        }
        val terminal = OutputRouter.selected(this)
        if (!OutputRouter.isConnected(this, terminal)) {
            customStatusBanner = StatusBannerState("尚未连接设备，请先连接", StatusTone.WARN)
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 或电脑", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LiteConnectionActivity::class.java))
            return
        }
        if (!checkBoardUsbReadyForTyping(terminal)) return

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = terminal.isBoard
        val targetDevice = connectedDeviceName() ?: terminal.displayName
        val total = text.codePointCount(0, text.length)
        LogStore.append(
            LogChannel.BOARD_PC,
            LogLevel.INFO,
            "开始向电脑输入：共 $total 字（模式=$unicodeMode，速度=${speedLevel}档，通道=${if (terminal.isBoard) "ESP32" else "直连HID"}）"
        )
        outputProgress = OutputProgressState(
            active = true,
            paused = false,
            countdownSec = 0,
            sent = 0,
            total = total,
            taskTitle = taskTitle,
            unitLabel = "字",
            deviceLabel = targetDevice
        )
        customStatusBanner = StatusBannerState("目标设备：$targetDevice", StatusTone.ACCENT)

        control.onProgress = { sent, all ->
            runOnUiThread {
                if (generation == outputGeneration && outputControl === control) {
                    outputProgress = outputProgress.copy(sent = sent, total = all)
                }
            }
        }

        if (terminal.id == TerminalRegistry.PHONE_HID) {
            KeyboardRuntime.typeTextControlled(
                text = text,
                speed = speedLevel,
                control = control
            ) { success, message ->
                runOnUiThread { finishOutput(generation, success, message) }
            }
        } else {
            sendJob = lifecycleScope.launch {
                try {
                    sendToBoardControlled(text, control)
                    finishOutput(generation, true, "发送完成：$total / $total 字")
                } catch (error: CancellationException) {
                    if (generation == outputGeneration && !control.cancelled) {
                        finishOutput(generation, false, "发送已中断")
                    }
                } catch (error: Exception) {
                    finishOutput(generation, false, error.message ?: "发送失败")
                }
            }
        }
    }

    private suspend fun sendToBoardControlled(text: String, control: TextOutputControl) {
        val board = BoardLink.get(this)
        if (!board.isConnected()) error("当前设备尚未连接")
        val spdResp = board.sendCommandAwait("SPEED:$speedLevel")
        if (spdResp.startsWith("ERR")) error(spdResp)
        val modeResp = board.sendCommandAwait("UMOD:$unicodeMode")
        if (modeResp.startsWith("ERR")) error(modeResp)
        board.sendCommandAwait("ASCII_ALT:${if (asciiAltEnabled) 1 else 0}")
        board.sendCommandAwait("MAC_HEX:${if (macHexEnabled) 1 else 0}")

        val codePoints = text.codePoints().toArray()
        for ((index, cp) in codePoints.withIndex()) {
            control.checkpoint()
            if (control.cancelled) throw CancellationException("Output stopped")
            val ch = String(Character.toChars(cp))
            val resp = board.sendTextAwait(ch)
            if (resp.startsWith("ERR")) error(resp)
            control.onProgress?.invoke(index + 1, codePoints.size)
        }
    }

    private fun togglePauseOutput() {
        val control = outputControl ?: return
        val nextPaused = !outputProgress.paused
        control.paused = nextPaused
        outputProgress = outputProgress.copy(paused = nextPaused)
        customStatusBanner = if (nextPaused) {
            StatusBannerState("已暂停输出，点击继续或红色急停", StatusTone.WARN)
        } else {
            StatusBannerState("目标设备：${outputProgress.deviceLabel}", StatusTone.ACCENT)
        }
    }

    private fun stopOutput(statusMessage: String) {
        if (outputControl == null) return
        outputGeneration++
        outputControl?.cancel()
        sendJob?.cancel()
        sendJob = null
        if (activeOutputIsBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
        outputControl = null
        outputProgress = OutputProgressState()
        customStatusBanner = StatusBannerState(statusMessage, StatusTone.NORMAL)
    }

    private fun finishOutput(generation: Int, success: Boolean, message: String) {
        if (generation != outputGeneration) return
        outputControl = null
        sendJob = null
        outputProgress = OutputProgressState()
        LogStore.append(
            LogChannel.BOARD_PC,
            if (success) LogLevel.OK else LogLevel.ERROR,
            "输出结束：$message"
        )
        customStatusBanner = StatusBannerState(
            message = message,
            tone = if (success) StatusTone.SUCCESS else StatusTone.DANGER
        )
    }

    // ==================== 静默自动重连 & 剪贴板动作 ====================

    private fun maybeSilentReconnectBoard() {
        if (silentReconnectAttempted || silentReconnecting) return
        if (BoardLink.isConnected() || KeyboardRuntime.snapshot().connected) return
        val remembered = LiteConnectionMemory.load(this)
        if (remembered == null || remembered.kind != LiteConnectionMemory.KIND_BOARD) return
        if (!hasBluetoothConnectPermission()) return
        val adapter = (getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        if (adapter == null || !adapter.isEnabled) return

        silentReconnectAttempted = true
        silentReconnecting = true

        silentReconnectJob?.cancel()
        silentReconnectJob = lifecycleScope.launch {
            delay(250)
            val ok = BoardLink.reconnectAndWait(this@LiteKeyboardActivity, timeoutMs = 4500)
            silentReconnecting = false
            if (ok) {
                TerminalRegistry.select(this@LiteKeyboardActivity, TerminalRegistry.byId(TerminalRegistry.ESP32_S3))
                OutputRouter.applySettingsToBoard(this@LiteKeyboardActivity)
            }
        }
    }

    private fun copyItemToClipboard(item: ReceivedClipboardItem) {
        val ok = PcClipboardStore.copyToSystemClipboard(this, item.text)
        Toast.makeText(
            this,
            if (ok) "已复制到手机剪贴板（${item.text.length} 字）" else "写入剪贴板失败",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun fillTextToInput(text: String) {
        if (outputControl != null) {
            Toast.makeText(this, "正在发送中，请先停止后再填入", Toast.LENGTH_SHORT).show()
            return
        }
        textValue = TextFieldValue(text = text, selection = TextRange(text.length))
        Toast.makeText(this, "已填入输入框（${text.length} 字）", Toast.LENGTH_SHORT).show()
    }

    private fun handleIncomingClipboardIntent(intent: Intent?) {
        val text = intent?.getStringExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_TEXT) ?: return
        intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_TEXT)
        if (text.isEmpty()) return
        val ok = PcClipboardStore.copyToSystemClipboard(this, text)
        Toast.makeText(
            this,
            if (ok) "已复制到手机剪贴板（${text.length} 字）" else "写入剪贴板失败，请在收件箱点复制",
            Toast.LENGTH_SHORT
        ).show()
        syncStoreState()
    }

    private fun connectedDeviceName(): String? = when {
        KeyboardRuntime.snapshot().connected -> KeyboardRuntime.snapshot().deviceName
        BoardLink.isConnected() -> BoardLink.connectedName()
        else -> rememberedDevice?.name
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }

    private fun requestRuntimePermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions += Manifest.permission.BLUETOOTH_SCAN
            permissions += Manifest.permission.BLUETOOTH_CONNECT
            permissions += Manifest.permission.BLUETOOTH_ADVERTISE
        } else {
            permissions += Manifest.permission.BLUETOOTH
            permissions += Manifest.permission.BLUETOOTH_ADMIN
            permissions += Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        val denied = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (denied.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, denied.toTypedArray(), PERMISSION_REQUEST_CODE)
        }
    }
}
