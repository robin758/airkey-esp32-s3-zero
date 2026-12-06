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
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.ClinicalTemplateStore
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import com.hidble.phonekeyboard.ui.expressive.AddCourseNoteSheet
import com.hidble.phonekeyboard.ui.expressive.AiSettingsScreen
import com.hidble.phonekeyboard.ui.expressive.BlockTitleSheet
import com.hidble.phonekeyboard.ui.expressive.BlockWorkspaceScreen
import com.hidble.phonekeyboard.ui.expressive.AirkeyExpressiveTheme
import com.hidble.phonekeyboard.ui.expressive.ClearInboxConfirmDialog
import com.hidble.phonekeyboard.ui.expressive.ClipboardDetailSheet
import com.hidble.phonekeyboard.ui.expressive.ConfirmDangerDialog
import com.hidble.phonekeyboard.ui.expressive.CreateDocCategorySheet
import com.hidble.phonekeyboard.ui.expressive.DebugDiagnosticsSheet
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
    }

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var vm: LiteWorkspaceViewModel
    private lateinit var offlineOptions: List<OfflineScriptOption>

    private val showToast: (String, Boolean) -> Unit = { msg, isLong ->
        runOnUiThread {
            Toast.makeText(this, msg, if (isLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
        }
    }

    // Android SAF 零权限临床模板库 (.json) 导出/导入器
    private val exportTemplatesLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = vm.pendingExportTemplatesJson
        vm.pendingExportTemplatesJson = null
        if (uri == null || payload == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("无法打开目标文件写入流")
        }.onSuccess {
            showToast("已导出临床模板库备份 (.json)", true)
        }.onFailure { err ->
            showToast("模板导出失败：${err.message}", true)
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
            vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
            val msg = if (count > 0) "已成功导入 $count 个科室模板库" else "未在文件中识别到有效模板库"
            showToast(msg, true)
        }.onFailure { err ->
            showToast("模板导入失败：${err.message}", true)
        }
    }

    // Android SAF 零权限 Markdown (.md) 导出器
    private val exportMarkdownLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val md = vm.pendingExportMarkdown
        vm.pendingExportMarkdown = null
        if (uri == null || md == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(md.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("无法打开目标文件写入流")
        }.onSuccess {
            showToast("已导出 .md 文件，可直接导入 Obsidian", true)
        }.onFailure { err ->
            showToast("导出失败：${err.message}", true)
        }
    }

    // Android SAF 零权限运行日志 (.txt) 导出器
    private val exportLogLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val txt = vm.pendingExportLog
        vm.pendingExportLog = null
        if (uri == null || txt == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(txt.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("无法打开目标文件写入流")
        }.onSuccess {
            showToast("已导出运行诊断日志 (.txt)", true)
        }.onFailure { err ->
            showToast("日志导出失败：${err.message}", true)
        }
    }

    // 本地持久化偏好与设备镜像状态
    private var minimalMode by mutableStateOf(false)
    private var phrases by mutableStateOf<List<String>>(emptyList())
    private var unicodeMode by mutableIntStateOf(TypingEngine.MODE_GBK)
    private var speedLevel by mutableIntStateOf(5)
    private var asciiAltEnabled by mutableStateOf(false)
    private var macHexEnabled by mutableStateOf(true)
    private var autoSwitchEncodingEnabled by mutableStateOf(true)
    private var lastAutoAppliedOs by mutableStateOf<String?>(null)
    private var instantPasteEnabled by mutableStateOf(true)
    private var singleLineSafeEnabled by mutableStateOf(false)
    private var keyRollingEnabled by mutableStateOf(false)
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

    private var silentReconnectAttempted = false
    private var silentReconnectJob: Job? = null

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

    private val boardConnectionListener: (Boolean) -> Unit = { connected ->
        runOnUiThread {
            if (connected) {
                silentReconnecting = false
                rememberedDevice = LiteConnectionMemory.load(this@LiteKeyboardActivity)
                TerminalRegistry.select(this@LiteKeyboardActivity, TerminalRegistry.byId(TerminalRegistry.ESP32_S3))
                OutputRouter.applySettingsToBoard(this@LiteKeyboardActivity)
                vm.outputController.customStatusBanner = null
            } else {
                // 断连后允许下次回到前台时重新触发静默重连
                silentReconnectAttempted = false
            }
        }
    }

    private val boardDataListener: (String) -> Unit = { data ->
        if (data.startsWith("ERR")) {
            runOnUiThread {
                val msg = when {
                    data.contains("UNI_MODE_NOT_READY") ->
                        "当前开发板固件不支持此中文模式，请更新固件"
                    data.contains("HID_NOT_READY") ->
                        "开发板 USB 尚未就绪或未连接电脑，请检查数据线"
                    data.contains("TEXT_TOO_LARGE") ->
                        "单条指令超长，已安全丢弃"
                    else ->
                        "开发板返回错误：$data"
                }
                vm.outputController.customStatusBanner = StatusBannerState(msg, StatusTone.DANGER)
                showToast(msg, true)
            }
        }
    }

    private val boardErrorListener: (String) -> Unit = { message ->
        runOnUiThread {
            if (!silentReconnecting) {
                vm.outputController.customStatusBanner = StatusBannerState("连接提示：$message", StatusTone.DANGER)
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm = ViewModelProvider(this)[LiteWorkspaceViewModel::class.java]
        KeyboardRuntime.initialize(this)
        PcClipboardStore.initialize(this)
        ClinicalTemplateStore.initialize(this)
        AiPolishStore.initialize(this)
        PatientNotesStore.initialize(this)
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        offlineOptions = vm.outputController.buildOfflineScriptOptions(this)

        loadInitialPreferences()
        if (vm.lastSeenClipId == 0L) {
            vm.lastSeenClipId = PcClipboardStore.latest()?.id ?: 0L
        }
        handleIncomingClipboardIntent(intent)
        requestRuntimePermissions()

        BoardLink.get(this).apply {
            addConnectionListener(boardConnectionListener)
            addDataListener(boardDataListener)
            addErrorListener(boardErrorListener)
        }

        setContent {
            val boardState by BoardLink.stateFlow(this@LiteKeyboardActivity).collectAsState()
            val patientState by PatientNotesStore.state.collectAsState()
            val patientLoadError by PatientNotesStore.loadError.collectAsState()
            val departments by ClinicalTemplateStore.departments.collectAsState()
            val templateLoadError by ClinicalTemplateStore.loadError.collectAsState()
            val aiConfig by AiPolishStore.config.collectAsState()
            val runtimeLogs by LogStore.entries.collectAsState()

            val effectiveDetectedOs = when {
                boardState.connected -> boardState.detectedHostOs ?: boardState.pcHelperOs
                phoneHidState.connected -> detectPhoneHidHostOs(phoneHidState.deviceName)
                else -> null
            }

            LaunchedEffect(
                effectiveDetectedOs,
                autoSwitchEncodingEnabled,
                boardState.connected,
                phoneHidState.connected
            ) {
                val anyConnected = boardState.connected || phoneHidState.connected
                if (!anyConnected || effectiveDetectedOs == null) {
                    lastAutoAppliedOs = null
                    return@LaunchedEffect
                }
                if (!autoSwitchEncodingEnabled) return@LaunchedEffect
                if (lastAutoAppliedOs == effectiveDetectedOs) return@LaunchedEffect
                lastAutoAppliedOs = effectiveDetectedOs
                applyAutoEncodingForOs(effectiveDetectedOs)
            }

            LaunchedEffect(patientLoadError) {
                val err = patientLoadError ?: return@LaunchedEffect
                vm.outputController.customStatusBanner = StatusBannerState(err, StatusTone.WARN)
                showToast(err, true)
            }
            LaunchedEffect(templateLoadError) {
                val err = templateLoadError ?: return@LaunchedEffect
                vm.outputController.customStatusBanner = StatusBannerState(err, StatusTone.WARN)
                showToast(err, true)
            }

            val outputProgress = vm.outputController.outputProgress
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
            val hasUnreadInbox = vm.selectedTab != LiteTabs.INBOX &&
                latestClip != null &&
                latestClip.id > vm.lastSeenClipId
            val banner = vm.outputController.customStatusBanner ?: computeDefaultBanner(boardState)

            val inspectingPatient = vm.inspectingPatientId?.let { pid ->
                patientState.patients.firstOrNull { it.id == pid }
            }
            val expandedPair = vm.expandedBlockTarget?.let { (pid, bid) ->
                val p = patientState.patients.firstOrNull { it.id == pid }
                val b = p?.blocks?.firstOrNull { it.id == bid }
                if (p != null && b != null) p to b else null
            }
            val hasFullscreenOverlay = inspectingPatient != null ||
                expandedPair != null ||
                vm.templatePickerMode != null ||
                vm.showAiSettingsScreen ||
                vm.showMinimalFullscreenEditor ||
                vm.showRuntimeLogScreen

            // 正在向电脑长文输入时拦截误滑返回键，防止意外退后台中断传输
            BackHandler(enabled = outputProgress.active && !hasFullscreenOverlay) {
                vm.showStopOutputBackDialog = true
            }

            AirkeyExpressiveTheme(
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
                            targetState = vm.selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "main_tab_content"
                        ) { tab ->
                            when (tab) {
                                LiteTabs.INPUT -> if (minimalMode) {
                                    KeyboardTabScreen(
                                        textValue = vm.textValue,
                                        onTextChange = { vm.onManualQuickTextChange(it) },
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
                                        aiPolishing = vm.aiPolishing,
                                        aiError = vm.quickAiError(),
                                        canUndoAiPolish = vm.preQuickAiBackup != null,
                                        latestClip = latestClip,
                                        totalClipCount = clipboardItems.size,
                                        clipError = clipboardLastError,
                                        bottomPadding = dockBottomPadding,
                                        onOpenConnection = { openConnectionActivity() },
                                        onOpenQuickModeSheet = { vm.showQuickModeSheet = true },
                                        onOpenFullscreenEditor = { vm.showMinimalFullscreenEditor = true },
                                        onAiPolish = { vm.startQuickAiPolish(this@LiteKeyboardActivity, vm.textValue.text, showToast) },
                                        onCancelAiPolish = { vm.cancelAiPolish() },
                                        onUndoAiPolish = { vm.undoQuickAiPolish(showToast) },
                                        onOpenAiSettings = { vm.openAiSettings(aiConfig.cachedModels) },
                                        onDismissAiError = { vm.dismissAiPolishError() },
                                        onPasteTap = { pasteFromSystemClipboard(autoSend = false) },
                                        onPasteLongPress = { pasteFromSystemClipboard(autoSend = true) },
                                        onClearInput = { clearInput() },
                                        onSendQuickKey = { key, label -> sendQuickControlKey(key, label) },
                                        onSendQuickMod = { combo, label -> sendQuickModCombo(combo, label) },
                                        onInsertPhrase = { insertPhraseAtCursor(it) },
                                        onLongPressPhrase = { idx -> vm.phraseEditorIndex = idx },
                                        onAddPhrase = { vm.phraseEditorIndex = -1 },
                                        onSendPrimary = { startOutputWithText(vm.textValue.text, "正在输入到电脑") },
                                        onTogglePause = { vm.outputController.togglePauseOutput() },
                                        onEmergencyStop = { vm.outputController.stopOutput("已急停，所有按键已松开") },
                                        onOpenInbox = { switchToTab(LiteTabs.INBOX) },
                                        onCopyLatestClip = { latestClip?.let { copyItemToClipboard(it) } },
                                        onFillLatestClip = { latestClip?.let { fillTextToInput(it.text) } }
                                    )
                                } else {
                                    val scopedBusyTag = if (vm.aiBatchBusyScope?.patientId == activePatient?.id) {
                                        vm.aiBatchBusyScope?.scopeTag
                                    } else null
                                    val scopedErrTag = if (vm.aiBatchErrorScope?.patientId == activePatient?.id) {
                                        vm.aiBatchErrorScope?.scopeTag
                                    } else null
                                    val scopedErrMsg = if (scopedErrTag != null) vm.aiBatchErrorMessage else null
                                    val scopedUndoTag = if (vm.batchUndoPatch?.patientId == activePatient?.id) {
                                        vm.batchUndoPatch?.scopeTag
                                    } else null

                                    BlockWorkspaceScreen(
                                        patient = activePatient,
                                        departmentName = activeDept?.name.orEmpty(),
                                        diseaseName = activeDisease?.name.orEmpty(),
                                        patientCount = patientState.patients.size,
                                        selectedStage = vm.selectedWorkspaceStage,
                                        expandedCourseGroupId = vm.expandedCourseGroupId,
                                        courseSortAscending = vm.courseSortAscending,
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
                                        aiBatchBusyTag = scopedBusyTag,
                                        aiBatchErrorTag = scopedErrTag,
                                        aiBatchErrorMessage = scopedErrMsg,
                                        canUndoBatchTag = scopedUndoTag,
                                        latestClip = latestClip,
                                        totalClipCount = clipboardItems.size,
                                        clipError = clipboardLastError,
                                        bottomPadding = dockBottomPadding,
                                        onSelectStage = {
                                            vm.selectedWorkspaceStage = it
                                            vm.expandedCourseGroupId = null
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
                                                    showToast("已粘贴 ${clip.length} 字到入院采集框", false)
                                                }
                                            }
                                        },
                                        onTriggerAdmissionAiParse = {
                                            if (activePatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestAdmissionAiParse(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = activePatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    disease = activeDisease,
                                                    onToast = showToast
                                                )
                                            }
                                        },
                                        onTriggerFirstCourseAiGenerate = { grp ->
                                            if (activePatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestDatedGroupAiGenerate(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = activePatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    group = grp,
                                                    onToast = showToast
                                                )
                                            }
                                        },
                                        onCancelBatchAi = { vm.cancelBatchAi() },
                                        onUndoBatchAi = { vm.undoBatchAi(this@LiteKeyboardActivity, showToast) },
                                        onDismissBatchAiError = { vm.dismissBatchAiError() },
                                        onOpenAiSettings = { vm.openAiSettings(aiConfig.cachedModels) },
                                        onToggleCourseExpand = { gid ->
                                            vm.expandedCourseGroupId = if (vm.expandedCourseGroupId == gid) null else gid
                                        },
                                        onToggleCourseSortOrder = {
                                            vm.courseSortAscending = !vm.courseSortAscending
                                        },
                                        onAddDatedRecord = { st -> vm.addDatedRecordStage = st },
                                        onEditCourseMeta = { grp ->
                                            activePatient?.let { p -> vm.editingCourseGroup = p.id to grp }
                                        },
                                        onAddBlockToCourse = { grp ->
                                            activePatient?.let { p ->
                                                vm.blockTitleSheetMode = BlockTitleMode.Add(
                                                    patientId = p.id,
                                                    defaultStage = grp.stage,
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
                                        onOpenConnection = { openConnectionActivity() },
                                        onOpenQuickModeSheet = { vm.showQuickModeSheet = true },
                                        onCreateFirstPatient = {
                                            vm.patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
                                        },
                                        onOpenPatientSwitcher = { vm.showPatientSwitcher = true },
                                        onEditCurrentPatient = {
                                            activePatient?.let { vm.patientMetaSheetMode = PatientMetaMode.Edit(it) }
                                        },
                                        onOpenTemplatePicker = {
                                            activePatient?.let { p ->
                                                vm.openTemplatePicker(
                                                    mode = TemplatePickerMode.APPLY,
                                                    seedDeptId = p.departmentId,
                                                    seedDiseaseId = p.diseaseId,
                                                    preferredStage = vm.selectedWorkspaceStage
                                                )
                                            }
                                        },
                                        onCreateBlankBlockQuick = {
                                            activePatient?.let { p ->
                                                vm.blockTitleSheetMode = BlockTitleMode.Add(
                                                    patientId = p.id,
                                                    defaultStage = vm.selectedWorkspaceStage ?: RecordStage.ADMISSION
                                                )
                                            }
                                        },
                                        onExpandBlock = { block ->
                                            activePatient?.let { p -> vm.expandedBlockTarget = p.id to block.id }
                                        },
                                        onRenameBlock = { block ->
                                            activePatient?.let { p ->
                                                vm.blockTitleSheetMode = BlockTitleMode.Rename(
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
                                        onMoveBlock = { block, delta, visibleIds ->
                                            activePatient?.let { p ->
                                                PatientNotesStore.moveBlock(
                                                    context = this@LiteKeyboardActivity,
                                                    patientId = p.id,
                                                    blockId = block.id,
                                                    delta = delta,
                                                    visibleBlockIds = visibleIds
                                                )
                                            }
                                        },
                                        onDeleteBlock = { block ->
                                            activePatient?.let { p -> requestDeleteBlock(p.id, block) }
                                        },
                                        onSendBatchBlocks = { stage ->
                                            activePatient?.let { p -> sendBatchBlocksOfPatient(p, stage) }
                                        },
                                        onTogglePause = { vm.outputController.togglePauseOutput() },
                                        onEmergencyStop = { vm.outputController.stopOutput("已急停，所有按键已松开") },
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
                                        vm.patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
                                    },
                                    onSelectAndOpenWorkspace = { patient ->
                                        PatientNotesStore.selectPatient(this@LiteKeyboardActivity, patient.id)
                                        vm.expandedCourseGroupId = null
                                        switchToTab(LiteTabs.INPUT)
                                    },
                                    onOpenPatientDetail = { patient -> vm.inspectingPatientId = patient.id },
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
                                        vm.patientMetaSheetMode = PatientMetaMode.Edit(patient)
                                    },
                                    onDeletePatient = { patient ->
                                        vm.pendingDangerAction = DangerAction.DeletePatient(patient)
                                    },
                                    onClearAllPatients = {
                                        vm.pendingDangerAction = DangerAction.ClearAllPatients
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
                                        showToast("已删除记录", false)
                                    },
                                    onInspectItem = { vm.inspectingClipItem = it },
                                    onClearAll = { vm.showClearInboxConfirm = true },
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
                                    autoSwitchEncodingEnabled = autoSwitchEncodingEnabled,
                                    detectedHostOs = effectiveDetectedOs,
                                    instantPasteEnabled = instantPasteEnabled,
                                    singleLineSafeEnabled = singleLineSafeEnabled,
                                    keyRollingEnabled = keyRollingEnabled,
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
                                        vm.openTemplatePicker(
                                            mode = TemplatePickerMode.MANAGE,
                                            seedDeptId = activePatient?.departmentId,
                                            seedDiseaseId = activePatient?.diseaseId,
                                            preferredStage = null
                                        )
                                    },
                                    onOpenAiSettings = { vm.openAiSettings(aiConfig.cachedModels) },
                                    onOpenConnection = { openConnectionActivity() },
                                    onRunDiagnostics = {
                                        vm.outputController.runBoardDiagnostics(this@LiteKeyboardActivity, showToast)
                                    },
                                    onOpenRuntimeLog = { vm.showRuntimeLogScreen = true },
                                    onSelectEncodingProfile = { mode, macHex -> applyEncodingProfile(mode, macHex) },
                                    onChangeSpeed = { applySpeed(it) },
                                    onToggleAsciiAlt = { applyAsciiAlt(it) },
                                    onToggleAutoSwitchEncoding = { applyAutoSwitchEncodingEnabled(it) },
                                    onToggleInstantPaste = { applyInstantPasteEnabled(it) },
                                    onToggleSingleLineSafe = { applySingleLineSafeEnabled(it) },
                                    onToggleKeyRolling = { applyKeyRollingEnabled(it) },
                                    onToggleReceive = { applyReceiveEnabled(it) },
                                    onToggleAutoCopy = { applyAutoCopyEnabled(it) },
                                    onOpenOfflineScriptDeploy = {
                                        vm.offlineDeployInitialOptionId = null
                                        vm.showOfflineDeploySheet = true
                                    },
                                    onOpenWinHexScript = {
                                        vm.offlineDeployInitialOptionId = "win_hex_reg"
                                        vm.showOfflineDeploySheet = true
                                    },
                                    onSelectThemeMode = { applyThemeMode(it) },
                                    onToggleDynamicColor = { applyDynamicColor(it) },
                                    onSelectPalette = { applyPalette(it) }
                                )
                            }
                        }

                        // Orion 悬浮药丸导航栏
                        AnimatedVisibility(
                            visible = !imeVisible && !hasFullscreenOverlay,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            OrionFloatingPillDock(
                                selectedTab = vm.selectedTab,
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
                                onBack = { vm.inspectingPatientId = null },
                                onEditMeta = { vm.patientMetaSheetMode = PatientMetaMode.Edit(inspectingPatient) },
                                onOpenInWorkspace = {
                                    PatientNotesStore.selectPatient(this@LiteKeyboardActivity, inspectingPatient.id)
                                    vm.expandedCourseGroupId = null
                                    vm.inspectingPatientId = null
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
                                    showToast("已复制标准 Markdown（${md.length} 字）", false)
                                },
                                onExpandBlock = { block ->
                                    vm.expandedBlockTarget = inspectingPatient.id to block.id
                                },
                                onCopyBlock = { block -> copyPlainText(block.content, block.title) },
                                onSendBlock = { block -> sendBlockToPc(block) },
                                onSendCourseGroup = { grp -> sendCourseGroupToPc(grp) },
                                onSendAllBlocks = { sendBatchBlocksOfPatient(inspectingPatient, null) },
                                onTogglePause = { vm.outputController.togglePauseOutput() },
                                onEmergencyStop = { vm.outputController.stopOutput("已急停，所有按键已松开") }
                            )
                        }

                        // 第三层：信息块上下分框沉浸编辑界面
                        if (expandedPair != null) {
                            val (expPatient, expBlock) = expandedPair
                            val expDept = departments.firstOrNull { it.id == expPatient.departmentId }
                                ?: ClinicalTemplateStore.findDepartment(expPatient.departmentId)
                            val expDis = expDept.diseases.firstOrNull { it.id == expPatient.diseaseId }
                                ?: expDept.diseases.firstOrNull { it.isGeneral }
                                ?: expDept.diseases.firstOrNull()
                                ?: ClinicalTemplateStore.findDisease(expDept.id, expPatient.diseaseId)
                            val deptDisLabel = "${expDept.name} · ${expDis.name}"
                            val isCardiology = expDept.id == ClinicalTemplateCatalog.DEPT_CARDIO_ID
                            val prelimDxContext = PatientNotesStore.findFirstCoursePrelimDx(expPatient, expBlock.courseGroupId)
                            val omitAdmPrelimDx = prelimDxContext.isNotBlank() && expBlock.sectionKey in setOf(
                                SectionKeys.DX_BASIS,
                                SectionKeys.DDX,
                                SectionKeys.ROUND_DDX
                            )
                            val admContextSummary = PatientNotesStore.buildCompactAdmissionContextSummary(
                                patient = expPatient,
                                includePrelimDx = !omitAdmPrelimDx
                            )
                            val hasRealFirstCourse = PatientNotesStore.hasSubstantiveFirstCourse(expPatient)
                            val firstCourseContext = if (hasRealFirstCourse) {
                                PatientNotesStore.buildFirstCourseContextSummary(expPatient)
                            } else ""
                            val firstCourseDdxContext = if (hasRealFirstCourse) {
                                PatientNotesStore.buildFirstCourseDdxBaselineSummary(expPatient)
                            } else ""
                            val currentCourseFindings = if (expBlock.stage.isDatedMultiRecord) {
                                PatientNotesStore.buildCurrentCourseFindingsSummary(
                                    patient = expPatient,
                                    courseGroupId = expBlock.courseGroupId,
                                    excludeBlockId = expBlock.id,
                                    stage = expBlock.stage
                                )
                            } else ""
                            val allCoursesSummary = PatientNotesStore.buildAllCoursesTimelineSummary(expPatient)
                            val recentCoursesSummary = PatientNotesStore.buildRecentCoursesSummary(expPatient)
                            val dischargeRecordSummary = PatientNotesStore.buildDischargeRecordSummary(
                                patient = expPatient,
                                excludeBlockId = expBlock.id
                            )
                            val hasDischargeCourse = PatientNotesStore.hasFilledDischargeCourse(expPatient)
                            val (quickImportLabel, quickImportText) = when {
                                expBlock.stage == RecordStage.COURSE &&
                                    (expBlock.sectionKey == SectionKeys.PRELIM_DX || expBlock.title == "初步诊断") ->
                                    "同步入院初步诊断" to PatientNotesStore.findAdmissionPrelimDx(expPatient)
                                expBlock.sectionKey == SectionKeys.ROUND_ANALYSIS ||
                                    (expBlock.stage == RecordStage.COURSE && expBlock.title.contains("病情分析") && expBlock.title.contains("依据")) ->
                                    "从首程导入诊断与依据" to PatientNotesStore.buildFirstCourseAnalysisImportText(expPatient)
                                expBlock.sectionKey == SectionKeys.ROUND_DDX ||
                                    (expBlock.stage == RecordStage.COURSE && expBlock.title.contains("鉴别诊断") && !expBlock.courseTitle.contains("首次病程")) ->
                                    "从首程导入鉴别诊断" to PatientNotesStore.findFirstCourseDdxImportText(expPatient)
                                expBlock.sectionKey == SectionKeys.DISCHARGE_ADMIT ||
                                    (expBlock.stage == RecordStage.DISCHARGE && expBlock.title.contains("入院时情况")) ->
                                    "从首程导入病例特点" to PatientNotesStore.findFirstCourseCaseSummary(expPatient)
                                else -> null to ""
                            }
                            ExpandedBlockEditorScreen(
                                patientTitle = expPatient.displayTitle,
                                deptDiseaseLabel = deptDisLabel,
                                block = expBlock,
                                isCardiology = isCardiology,
                                hasAdmissionContext = admContextSummary.isNotBlank(),
                                hasPrelimDxContext = prelimDxContext.isNotBlank(),
                                hasFirstCourseContext = hasRealFirstCourse,
                                hasSameGroupContext = currentCourseFindings.isNotBlank(),
                                hasAllCoursesContext = allCoursesSummary.isNotBlank() || recentCoursesSummary.isNotBlank(),
                                hasDischargeRecordContext = dischargeRecordSummary.isNotBlank(),
                                hasDischargeCourseContext = hasDischargeCourse,
                                quickImportLabel = quickImportLabel,
                                quickImportText = quickImportText,
                                onQuickImportMissing = {
                                    showToast("尚未在入院或首次病程中录入对应内容，请先完善后再导入", false)
                                },
                                unicodeMode = unicodeMode,
                                macHexEnabled = macHexEnabled,
                                phrases = phrases,
                                outputProgress = outputProgress,
                                aiConfigured = aiConfig.isConfigured,
                                aiPolishing = vm.aiPolishing,
                                aiError = vm.blockAiError(expPatient.id, expBlock.id),
                                canUndoAiPolish = vm.preAiBackup?.first == (expPatient.id to expBlock.id),
                                onUpdateContent = { nextText ->
                                    vm.onManualBlockContentEdited(expPatient.id, expBlock.id)
                                    PatientNotesStore.updateBlock(
                                        context = this@LiteKeyboardActivity,
                                        patientId = expPatient.id,
                                        blockId = expBlock.id,
                                        content = nextText
                                    )
                                },
                                onRenameTitle = {
                                    vm.blockTitleSheetMode = BlockTitleMode.Rename(
                                        patientId = expPatient.id,
                                        blockId = expBlock.id,
                                        currentTitle = expBlock.title,
                                        currentStage = expBlock.stage
                                    )
                                },
                                onAiPolish = { draftText, qcItems ->
                                    vm.startAiPolishForBlock(
                                        context = this@LiteKeyboardActivity,
                                        patientId = expPatient.id,
                                        blockId = expBlock.id,
                                        deptDiseaseLabel = deptDisLabel,
                                        blockTitle = expBlock.title,
                                        templateHint = expBlock.templateHint,
                                        qcItems = qcItems,
                                        rawDraft = draftText,
                                        stage = expBlock.stage,
                                        sectionKey = expBlock.sectionKey,
                                        aiSceneMode = expBlock.aiSceneMode,
                                        aiContextFlags = expBlock.aiContextFlags,
                                        admissionContext = admContextSummary,
                                        prelimDxContext = prelimDxContext,
                                        firstCourseContext = firstCourseContext,
                                        firstCourseDdxContext = firstCourseDdxContext,
                                        currentCourseFindings = currentCourseFindings,
                                        allCoursesContext = allCoursesSummary,
                                        recentCoursesContext = recentCoursesSummary,
                                        dischargeRecordContext = dischargeRecordSummary,
                                        hasDischargeCourse = hasDischargeCourse,
                                        courseTitle = expBlock.courseTitle,
                                        onToast = showToast
                                    )
                                },
                                onCancelAiPolish = { vm.cancelAiPolish() },
                                onUndoAiPolish = { vm.undoAiPolish(this@LiteKeyboardActivity, showToast) },
                                onOpenAiSettings = { sceneId -> vm.openAiSettings(aiConfig.cachedModels, sceneId) },
                                onDismissAiError = { vm.dismissAiPolishError() },
                                onReadClipboard = { readSystemClipboardText(toastIfEmpty = true) },
                                onCopyBlock = { txt -> copyPlainText(txt, expBlock.title) },
                                onSendThisBlock = { txt ->
                                    startOutputWithText(txt, taskTitle = "发送「${expBlock.title}」")
                                },
                                onSendQuickKey = { key, label -> sendQuickControlKey(key, label) },
                                onSendQuickMod = { combo, label -> sendQuickModCombo(combo, label) },
                                onLongPressPhrase = { idx -> vm.phraseEditorIndex = idx },
                                onAddPhrase = { vm.phraseEditorIndex = -1 },
                                onTogglePause = { vm.outputController.togglePauseOutput() },
                                onEmergencyStop = { vm.outputController.stopOutput("已急停，所有按键已松开") },
                                onClose = {
                                    PatientNotesStore.flushSync(this@LiteKeyboardActivity)
                                    vm.cancelAiPolish()
                                    vm.dismissAiPolishError()
                                    vm.preAiBackup = null
                                    vm.expandedBlockTarget = null
                                }
                            )
                        }

                        // 第三点五层：全屏临床模板库
                        vm.templatePickerMode?.let { mode ->
                            TemplateLibraryScreen(
                                patient = if (mode == TemplatePickerMode.APPLY) activePatient else null,
                                departments = departments,
                                selectedDeptId = vm.pickerDeptId,
                                selectedDiseaseId = vm.pickerDiseaseId,
                                selectedCategoryId = vm.pickerCategoryId,
                                defaultStage = vm.selectedWorkspaceStage ?: RecordStage.ADMISSION,
                                managementOnly = mode == TemplatePickerMode.MANAGE || activePatient == null,
                                onSelectDept = { dept ->
                                    vm.pickerDeptId = dept.id
                                    val firstDis = dept.diseases.firstOrNull { it.isGeneral } ?: dept.diseases.firstOrNull()
                                    vm.pickerDiseaseId = firstDis?.id.orEmpty()
                                    vm.pickerCategoryId = firstDis?.let { dis ->
                                        vm.pickerPreferredStage?.let { st -> dis.categories.firstOrNull { it.stage == st }?.id }
                                            ?: dis.categories.firstOrNull()?.id
                                    }.orEmpty()
                                },
                                onSelectDisease = { dis ->
                                    vm.pickerDiseaseId = dis.id
                                    vm.pickerCategoryId = vm.pickerPreferredStage?.let { st ->
                                        dis.categories.firstOrNull { it.stage == st }?.id
                                    } ?: dis.categories.firstOrNull()?.id.orEmpty()
                                },
                                onSelectCategory = { cat -> vm.pickerCategoryId = cat.id },
                                onApplyTemplates = { docCategoryTitle, blocks ->
                                    val target = activePatient ?: return@TemplateLibraryScreen
                                    val created = PatientNotesStore.addTemplateBlocks(
                                        context = this@LiteKeyboardActivity,
                                        patientId = target.id,
                                        docCategoryTitle = docCategoryTitle,
                                        templates = blocks
                                    )
                                    vm.templatePickerMode = null
                                    if (created.isNotEmpty() && created.first().stage.isDatedMultiRecord) {
                                        val st = created.first().stage
                                        vm.expandedCourseGroupId = null
                                        vm.selectedWorkspaceStage = st
                                        showToast("已新增${st.recordNoun}「$docCategoryTitle」（${created.size} 块），点击折叠卡片展开录入", false)
                                    } else if (created.size == 1) {
                                        vm.expandedBlockTarget = target.id to created.first().id
                                    } else if (created.isNotEmpty()) {
                                        vm.selectedWorkspaceStage = created.first().stage
                                        showToast("已生成 ${created.size} 个分块，点任意块对照提示语音录入", false)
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
                                    vm.templatePickerMode = null
                                    vm.expandedBlockTarget = target.id to created.id
                                },
                                onRequestCreateDepartment = {
                                    vm.templateSubSheet = TemplateSubSheet.EditDepartment(dept = null)
                                },
                                onRequestRenameDepartment = { dept ->
                                    vm.templateSubSheet = TemplateSubSheet.EditDepartment(dept = dept)
                                },
                                onRequestDeleteDepartment = { dept ->
                                    vm.pendingDangerAction = DangerAction.DeleteDepartment(dept)
                                },
                                onRequestCreateDisease = { dept ->
                                    vm.templateSubSheet = TemplateSubSheet.EditDisease(dept = dept, disease = null)
                                },
                                onRequestRenameDisease = { dept, dis ->
                                    vm.templateSubSheet = TemplateSubSheet.EditDisease(dept = dept, disease = dis)
                                },
                                onRequestDeleteDisease = { dept, dis ->
                                    vm.pendingDangerAction = DangerAction.DeleteDisease(dept, dis)
                                },
                                onRequestCreateDocCategory = { dept, dis ->
                                    vm.templateSubSheet = TemplateSubSheet.EditCategory(dept = dept, disease = dis, editingCategory = null)
                                },
                                onRequestRenameDocCategory = { dept, dis, cat ->
                                    vm.templateSubSheet = TemplateSubSheet.EditCategory(dept = dept, disease = dis, editingCategory = cat)
                                },
                                onRequestDeleteDocCategory = { dept, dis, cat ->
                                    vm.pendingDangerAction = DangerAction.DeleteDocCategory(dept, dis, cat)
                                },
                                onRequestAddBlockTemplate = { dept, dis, cat ->
                                    vm.templateSubSheet = TemplateSubSheet.EditBlock(dept, dis, cat, block = null)
                                },
                                onRequestEditBlockTemplate = { dept, dis, cat, block ->
                                    vm.templateSubSheet = TemplateSubSheet.EditBlock(dept, dis, cat, block = block)
                                },
                                onExportTemplatesJson = { launchExportTemplateTree() },
                                onImportTemplatesJson = { launchImportTemplateTree() },
                                onDismiss = { vm.templatePickerMode = null }
                            )
                        }

                        // 第四层：极简模式全屏沉浸输入界面
                        if (vm.showMinimalFullscreenEditor) {
                            MinimalImmersiveEditorScreen(
                                textValue = vm.textValue,
                                onTextChange = { vm.onManualQuickTextChange(it) },
                                unicodeMode = unicodeMode,
                                macHexEnabled = macHexEnabled,
                                phrases = phrases,
                                outputProgress = outputProgress,
                                aiConfigured = aiConfig.isConfigured,
                                aiPolishing = vm.aiPolishing,
                                aiError = vm.quickAiError(),
                                canUndoAiPolish = vm.preQuickAiBackup != null,
                                onAiPolish = { draft -> vm.startQuickAiPolish(this@LiteKeyboardActivity, draft, showToast) },
                                onCancelAiPolish = { vm.cancelAiPolish() },
                                onUndoAiPolish = { vm.undoQuickAiPolish(showToast) },
                                onOpenAiSettings = { sceneId -> vm.openAiSettings(aiConfig.cachedModels, sceneId) },
                                onDismissAiError = { vm.dismissAiPolishError() },
                                onReadClipboard = { readSystemClipboardText(toastIfEmpty = true) },
                                onCopyText = { txt -> copyPlainText(txt, "输入内容") },
                                onSendText = { txt -> startOutputWithText(txt, taskTitle = "正在输入到电脑") },
                                onSendQuickKey = { key, label -> sendQuickControlKey(key, label) },
                                onSendQuickMod = { combo, label -> sendQuickModCombo(combo, label) },
                                onLongPressPhrase = { idx -> vm.phraseEditorIndex = idx },
                                onAddPhrase = { vm.phraseEditorIndex = -1 },
                                onTogglePause = { vm.outputController.togglePauseOutput() },
                                onEmergencyStop = { vm.outputController.stopOutput("已急停，所有按键已松开") },
                                onClose = {
                                    vm.cancelAiPolish()
                                    vm.dismissAiPolishError()
                                    vm.showMinimalFullscreenEditor = false
                                }
                            )
                        }

                        // 第五层：运行诊断日志全屏页
                        if (vm.showRuntimeLogScreen) {
                            RuntimeLogScreen(
                                entries = runtimeLogs,
                                onCopyLog = {
                                    val report = buildRuntimeLogReport(boardState)
                                    PcClipboardStore.copyToSystemClipboard(this@LiteKeyboardActivity, report)
                                    showToast("已复制运行诊断日志（${runtimeLogs.size} 条）", false)
                                },
                                onExportLog = {
                                    launchExportRuntimeLog(buildRuntimeLogReport(boardState))
                                },
                                onClearLog = {
                                    LogStore.clear()
                                    showToast("已清空运行日志", false)
                                },
                                onBack = { vm.showRuntimeLogScreen = false }
                            )
                        }

                        // 第六层：AI 配置全屏页
                        if (vm.showAiSettingsScreen) {
                            AiSettingsScreen(
                                config = aiConfig,
                                availableModels = vm.aiFetchedModels.ifEmpty { aiConfig.cachedModels },
                                fetchingModels = vm.aiFetchingModels,
                                modelsFetchStatus = vm.aiModelsFetchStatus,
                                testing = vm.aiTestingConnection,
                                testStatus = vm.aiTestStatus,
                                initialExpandedSceneId = vm.aiSettingsInitialSceneId,
                                onFetchModels = { url, key ->
                                    vm.fetchAiModels(this@LiteKeyboardActivity, url, key, showToast)
                                },
                                onTestConnection = { draftCfg ->
                                    vm.testAiConnection(draftCfg, showToast)
                                },
                                onSave = { savedCfg ->
                                    AiPolishStore.save(this@LiteKeyboardActivity, savedCfg)
                                    vm.aiTestStatus = null
                                    vm.aiModelsFetchStatus = null
                                    vm.showAiSettingsScreen = false
                                    showToast("AI 配置已保存", false)
                                },
                                onBack = { vm.closeAiSettings() }
                            )
                        }
                    }

                    // ==================== 底部抽屉与确认对话框 ====================

                    if (vm.showQuickModeSheet) {
                        QuickModeSpeedSheet(
                            unicodeMode = unicodeMode,
                            speedLevel = speedLevel,
                            macHexEnabled = macHexEnabled,
                            autoSwitchEncodingEnabled = autoSwitchEncodingEnabled,
                            detectedHostOs = effectiveDetectedOs,
                            instantPasteEnabled = instantPasteEnabled,
                            singleLineSafeEnabled = singleLineSafeEnabled,
                            pcPasteReady = boardState.pcPasteReady,
                            pcHelperOs = boardState.pcHelperOs,
                            onSelectEncodingProfile = { mode, macHex -> applyEncodingProfile(mode, macHex) },
                            onChangeSpeed = { applySpeed(it) },
                            onToggleAutoSwitchEncoding = { applyAutoSwitchEncodingEnabled(it) },
                            onToggleInstantPaste = { applyInstantPasteEnabled(it) },
                            onToggleSingleLineSafe = { applySingleLineSafeEnabled(it) },
                            onOpenWinHexScript = {
                                vm.showQuickModeSheet = false
                                vm.offlineDeployInitialOptionId = "win_hex_reg"
                                vm.showOfflineDeploySheet = true
                            },
                            onDismiss = { vm.showQuickModeSheet = false }
                        )
                    }

                    if (vm.showOfflineDeploySheet) {
                        OfflineScriptDeploySheet(
                            options = offlineOptions,
                            speedLevel = speedLevel,
                            initialOptionId = vm.offlineDeployInitialOptionId,
                            onStartDeploy = { opt ->
                                vm.showOfflineDeploySheet = false
                                vm.offlineDeployInitialOptionId = null
                                vm.outputController.launchOfflineScriptDeploy(
                                    context = this@LiteKeyboardActivity,
                                    option = opt,
                                    unicodeMode = unicodeMode,
                                    speedLevel = speedLevel,
                                    asciiAltEnabled = asciiAltEnabled,
                                    onNotConnected = { openConnectionActivity() },
                                    onBeforeStart = {
                                        vm.expandedBlockTarget = null
                                        vm.inspectingPatientId = null
                                        vm.showMinimalFullscreenEditor = false
                                        switchToTab(LiteTabs.INPUT)
                                    },
                                    onToast = showToast
                                )
                            },
                            onCopySource = { opt ->
                                copyOfflineScriptSource(opt)
                                vm.showOfflineDeploySheet = false
                                vm.offlineDeployInitialOptionId = null
                            },
                            onDismiss = {
                                vm.showOfflineDeploySheet = false
                                vm.offlineDeployInitialOptionId = null
                            }
                        )
                    }

                    vm.outputController.debugReportState?.let { report ->
                        DebugDiagnosticsSheet(
                            report = report,
                            onCopyReport = {
                                PcClipboardStore.copyToSystemClipboard(
                                    this@LiteKeyboardActivity,
                                    "${report.formattedText}\n\nRAW: ${report.raw}"
                                )
                                showToast("已复制硬件诊断报告", false)
                            },
                            onDismiss = { vm.outputController.debugReportState = null }
                        )
                    }

                    vm.inspectingClipItem?.let { item ->
                        ClipboardDetailSheet(
                            item = item,
                            fillLabel = if (minimalMode) "填入输入" else "存为新块",
                            onCopy = {
                                copyItemToClipboard(item)
                                vm.inspectingClipItem = null
                            },
                            onFill = {
                                vm.inspectingClipItem = null
                                handleInboxFillAction(item)
                            },
                            onDelete = {
                                PcClipboardStore.deleteItem(this@LiteKeyboardActivity, item.id)
                                vm.inspectingClipItem = null
                                showToast("已删除记录", false)
                            },
                            onDismiss = { vm.inspectingClipItem = null }
                        )
                    }

                    vm.phraseEditorIndex?.let { idx ->
                        PhraseEditorSheet(
                            editingIndex = idx,
                            initialText = if (idx >= 0) phrases.getOrNull(idx).orEmpty() else "",
                            onSave = { saved ->
                                val next = phrases.toMutableList()
                                if (idx in next.indices) next[idx] = saved else next.add(saved)
                                savePhrases(next)
                                vm.phraseEditorIndex = null
                                showToast("常用语已保存", false)
                            },
                            onDelete = if (idx in phrases.indices) {
                                {
                                    val next = phrases.toMutableList()
                                    next.removeAt(idx)
                                    savePhrases(next)
                                    vm.phraseEditorIndex = null
                                    showToast("常用语已删除", false)
                                }
                            } else null,
                            onDismiss = { vm.phraseEditorIndex = null }
                        )
                    }

                    if (vm.showPatientSwitcher) {
                        QuickPatientSwitcherSheet(
                            patients = patientState.patients,
                            departments = departments,
                            activePatientId = activePatient?.id.orEmpty(),
                            onSelect = { chosen ->
                                PatientNotesStore.selectPatient(this@LiteKeyboardActivity, chosen.id)
                                vm.expandedCourseGroupId = null
                                vm.showPatientSwitcher = false
                            },
                            onEditPatient = { target ->
                                vm.showPatientSwitcher = false
                                vm.patientMetaSheetMode = PatientMetaMode.Edit(target)
                            },
                            onCreateNew = {
                                vm.showPatientSwitcher = false
                                vm.patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
                            },
                            onDismiss = { vm.showPatientSwitcher = false }
                        )
                    }

                    vm.templateSubSheet?.let { sub ->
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
                                    vm.pickerDeptId = created.id
                                    val firstDis = created.diseases.firstOrNull { it.isGeneral } ?: created.diseases.firstOrNull()
                                    vm.pickerDiseaseId = firstDis?.id.orEmpty()
                                    vm.pickerCategoryId = firstDis?.categories?.firstOrNull()?.id.orEmpty()
                                    vm.templateSubSheet = null
                                    showToast("已创建科室「${created.name}」", false)
                                },
                                onConfirmRename = { deptId, newName ->
                                    ClinicalTemplateStore.renameDepartment(this@LiteKeyboardActivity, deptId, newName)
                                    vm.templateSubSheet = null
                                    showToast("科室已更名为「$newName」", false)
                                },
                                onDismiss = { vm.templateSubSheet = null }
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
                                    vm.pickerDeptId = sub.dept.id
                                    vm.pickerDiseaseId = created.id
                                    vm.pickerCategoryId = created.categories.firstOrNull()?.id.orEmpty()
                                    vm.templateSubSheet = null
                                    showToast("已新增疾病谱「${created.name}」", false)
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
                                        showToast("疾病谱已更名为「$newName」", false)
                                    }
                                    vm.templateSubSheet = null
                                },
                                onDismiss = { vm.templateSubSheet = null }
                            )

                            is TemplateSubSheet.EditCategory -> CreateDocCategorySheet(
                                deptName = sub.dept.name,
                                diseaseName = sub.disease.name,
                                editingCategory = sub.editingCategory,
                                onConfirm = { title, deadlineHint, stage ->
                                    val existing = sub.editingCategory
                                    if (existing == null) {
                                        val created = ClinicalTemplateStore.createDocCategory(
                                            context = this@LiteKeyboardActivity,
                                            deptId = sub.dept.id,
                                            diseaseId = sub.disease.id,
                                            title = title,
                                            deadlineHint = deadlineHint,
                                            stage = stage
                                        )
                                        vm.pickerCategoryId = created.id
                                        showToast("已新增文书分类「${created.title}」", false)
                                    } else {
                                        ClinicalTemplateStore.renameDocCategory(
                                            context = this@LiteKeyboardActivity,
                                            deptId = sub.dept.id,
                                            diseaseId = sub.disease.id,
                                            categoryId = existing.id,
                                            newTitle = title,
                                            newDeadlineHint = deadlineHint
                                        )
                                        showToast("文书分类已更名为「$title」", false)
                                    }
                                    vm.templateSubSheet = null
                                },
                                onDismiss = { vm.templateSubSheet = null }
                            )

                            is TemplateSubSheet.EditBlock -> EditBlockTemplateSheet(
                                categoryTitle = sub.category.title,
                                defaultStage = sub.category.stage,
                                editingBlock = sub.block,
                                onSave = { title, stage, promptText, prefillContent, aiSceneMode, aiContextFlags ->
                                    ClinicalTemplateStore.upsertBlockTemplate(
                                        context = this@LiteKeyboardActivity,
                                        deptId = sub.dept.id,
                                        diseaseId = sub.disease.id,
                                        categoryId = sub.category.id,
                                        blockId = sub.block?.id,
                                        title = title,
                                        stage = stage,
                                        promptText = promptText,
                                        prefillContent = prefillContent,
                                        aiSceneMode = aiSceneMode,
                                        aiContextFlags = aiContextFlags
                                    )
                                    vm.templateSubSheet = null
                                    showToast("模板块「$title」已保存", false)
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
                                        vm.templateSubSheet = null
                                        showToast("已删除模板块「${existing.title}」", false)
                                    }
                                },
                                onDismiss = { vm.templateSubSheet = null }
                            )
                        }
                    }

                    val addStage = vm.addDatedRecordStage
                    if (addStage != null && activePatient != null && activeDisease != null) {
                        AddCourseNoteSheet(
                            patient = activePatient,
                            disease = activeDisease,
                            stage = addStage,
                            suggestedPreset = PatientNotesStore.nextSuggestedPresetForStage(activePatient, activeDisease, addStage),
                            initialAutoAiComm = AiPolishStore.isAutoAiCommEnabled(this@LiteKeyboardActivity),
                            onAutoAiCommPrefChange = { enabled ->
                                AiPolishStore.setAutoAiCommEnabled(this@LiteKeyboardActivity, enabled)
                            },
                            onConfirm = { recordDate, recordTitle, templates, customTitles, autoAiGenerate ->
                                val (newGroupId, created) = PatientNotesStore.addDatedNoteGroup(
                                    context = this@LiteKeyboardActivity,
                                    patientId = activePatient.id,
                                    stage = addStage,
                                    recordDate = recordDate,
                                    recordTitle = recordTitle,
                                    templates = templates,
                                    customTitles = customTitles
                                )
                                vm.addDatedRecordStage = null
                                vm.selectedWorkspaceStage = addStage
                                if (autoAiGenerate && activeDept != null) {
                                    vm.expandedCourseGroupId = newGroupId
                                    vm.triggerAutoAiForNewCommGroup(
                                        context = this@LiteKeyboardActivity,
                                        patientId = activePatient.id,
                                        deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                        groupId = newGroupId,
                                        onToast = showToast
                                    )
                                } else {
                                    vm.expandedCourseGroupId = null
                                    showToast("已添加${addStage.recordNoun}「$recordTitle」（${created.size} 块），点击折叠卡片即可展开录入", false)
                                }
                            },
                            onDismiss = { vm.addDatedRecordStage = null }
                        )
                    }

                    vm.editingCourseGroup?.let { (pid, grp) ->
                        EditCourseMetaSheet(
                            group = grp,
                            onConfirm = { newDate, newTitle ->
                                PatientNotesStore.updateCourseMeta(
                                    context = this@LiteKeyboardActivity,
                                    patientId = pid,
                                    courseGroupId = grp.groupId,
                                    newDate = newDate,
                                    newTitle = newTitle,
                                    stage = grp.stage
                                )
                                vm.editingCourseGroup = null
                                showToast("${grp.stage.recordNoun}日期与标题已更新", false)
                            },
                            onDismiss = { vm.editingCourseGroup = null }
                        )
                    }

                    vm.blockTitleSheetMode?.let { mode ->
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
                                        if (created.stage.isDatedMultiRecord && created.courseGroupId.isNotBlank()) {
                                            vm.expandedCourseGroupId = created.courseGroupId
                                        }
                                        vm.blockTitleSheetMode = null
                                        vm.expandedBlockTarget = mode.patientId to created.id
                                    }
                                    is BlockTitleMode.Rename -> {
                                        PatientNotesStore.updateBlock(
                                            context = this@LiteKeyboardActivity,
                                            patientId = mode.patientId,
                                            blockId = mode.blockId,
                                            title = newTitle,
                                            stage = newStage
                                        )
                                        vm.blockTitleSheetMode = null
                                        showToast("信息块已更新", false)
                                    }
                                }
                            },
                            onDismiss = { vm.blockTitleSheetMode = null }
                        )
                    }

                    vm.patientMetaSheetMode?.let { mode ->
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
                                        vm.patientMetaSheetMode = null
                                        vm.selectedWorkspaceStage = null
                                        vm.expandedCourseGroupId = null
                                        showToast("已新建「${created.displayTitle}」", false)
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
                                        vm.patientMetaSheetMode = null
                                        showToast("患者信息已更新", false)
                                    }
                                }
                            },
                            onDismiss = { vm.patientMetaSheetMode = null }
                        )
                    }

                    vm.pendingDangerAction?.let { action ->
                        when (action) {
                            is DangerAction.DeleteBlock -> ConfirmDangerDialog(
                                title = "删除信息块「${action.block.title}」",
                                message = "该块包含 ${action.block.content.length} 字，删除后不可恢复，确定删除？",
                                confirmLabel = "删除",
                                onConfirm = {
                                    PatientNotesStore.deleteBlock(this@LiteKeyboardActivity, action.patientId, action.block.id)
                                    vm.onBlocksRemoved(action.patientId, setOf(action.block.id))
                                    vm.pendingDangerAction = null
                                    showToast("已删除信息块", false)
                                },
                                onDismiss = { vm.pendingDangerAction = null }
                            )

                            is DangerAction.DeleteCourseGroup -> {
                                val noun = action.group.stage.recordNoun
                                ConfirmDangerDialog(
                                    title = "删除${noun}「${action.group.title}」",
                                    message = "将连同本次${noun}（${action.group.dateText}）下全部 ${action.group.blocks.size} 个分块（共 ${action.group.totalChars} 字）一起删除，确定继续？",
                                    confirmLabel = "删除${noun}",
                                    onConfirm = {
                                        PatientNotesStore.deleteCourseGroup(
                                            this@LiteKeyboardActivity,
                                            action.patientId,
                                            action.group.groupId
                                        )
                                        if (vm.expandedCourseGroupId == action.group.groupId) {
                                            vm.expandedCourseGroupId = null
                                        }
                                        vm.onBlocksRemoved(action.patientId, action.group.blocks.map { it.id }.toSet())
                                        vm.pendingDangerAction = null
                                        showToast("已删除本次${noun}记录", false)
                                    },
                                    onDismiss = { vm.pendingDangerAction = null }
                                )
                            }

                            is DangerAction.DeletePatient -> ConfirmDangerDialog(
                                title = "删除患者「${action.patient.displayTitle}」",
                                message = "将连同其下全部 ${action.patient.blocks.size} 个信息块（共 ${action.patient.totalChars} 字）永久删除，确定继续？",
                                confirmLabel = "删除患者",
                                onConfirm = {
                                    PatientNotesStore.deletePatient(this@LiteKeyboardActivity, action.patient.id)
                                    vm.onPatientRemoved(action.patient.id)
                                    vm.pendingDangerAction = null
                                    showToast("已删除患者记录", false)
                                },
                                onDismiss = { vm.pendingDangerAction = null }
                            )

                            DangerAction.ClearAllPatients -> ConfirmDangerDialog(
                                title = "清空全部患者档案",
                                message = "确定清空本机全部患者与分块资料？建议先点击导出 .md 备份。",
                                confirmLabel = "清空全部",
                                onConfirm = {
                                    PatientNotesStore.clearAllPatients(this@LiteKeyboardActivity)
                                    vm.onAllPatientsCleared()
                                    vm.pendingDangerAction = null
                                    showToast("已清空全部患者档案", false)
                                },
                                onDismiss = { vm.pendingDangerAction = null }
                            )

                            is DangerAction.DeleteDepartment -> ConfirmDangerDialog(
                                title = "删除科室「${action.dept.name}」",
                                message = "将连同该科室下的全部疾病谱与模板一起删除（不影响已录入的患者病历），确定删除？",
                                confirmLabel = "删除科室",
                                onConfirm = {
                                    ClinicalTemplateStore.deleteDepartment(this@LiteKeyboardActivity, action.dept.id)
                                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                                    vm.pendingDangerAction = null
                                    showToast("已删除科室「${action.dept.name}」", false)
                                },
                                onDismiss = { vm.pendingDangerAction = null }
                            )

                            is DangerAction.DeleteDisease -> ConfirmDangerDialog(
                                title = "删除疾病谱「${action.disease.name}」",
                                message = "将从「${action.dept.name}」中删除该疾病谱模板（不影响已录入的患者病历），确定删除？",
                                confirmLabel = "删除病种",
                                onConfirm = {
                                    ClinicalTemplateStore.deleteDisease(this@LiteKeyboardActivity, action.dept.id, action.disease.id)
                                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                                    vm.pendingDangerAction = null
                                    showToast("已删除疾病谱「${action.disease.name}」", false)
                                },
                                onDismiss = { vm.pendingDangerAction = null }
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
                                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                                    vm.pendingDangerAction = null
                                    showToast("已删除文书分类「${action.category.title}」", false)
                                },
                                onDismiss = { vm.pendingDangerAction = null }
                            )
                        }
                    }

                    vm.pendingAiFillConfirm?.let { req ->
                        when (req) {
                            is PendingAiFillConfirm.GroupSingleBlockGenerate -> {
                                AlertDialog(
                                    onDismissRequest = { vm.pendingAiFillConfirm = null },
                                    title = { Text("「${req.group.title}」已有手改正文") },
                                    text = {
                                        Text("当前已录入 ${req.targetBlock.content.length} 字，为防误覆盖，是否依据最新病历重新生成并替换？（支持一键撤销还原）")
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            vm.pendingAiFillConfirm = null
                                            vm.executeGroupSingleBlockAiGenerate(
                                                this@LiteKeyboardActivity,
                                                req.patientId,
                                                req.deptDiseaseLabel,
                                                req.group,
                                                req.targetBlock,
                                                onToast = showToast
                                            )
                                        }) {
                                            Text("覆盖重生成", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { vm.pendingAiFillConfirm = null }) {
                                            Text("取消")
                                        }
                                    }
                                )
                            }

                            is PendingAiFillConfirm.AdmissionParse,
                            is PendingAiFillConfirm.FirstCourseGenerate -> {
                                val (titleText, bodyText) = when (req) {
                                    is PendingAiFillConfirm.AdmissionParse ->
                                        "已有 ${req.filledCount} 个入院分块包含正文" to
                                            "为避免覆盖您已手改的内容，可选择「仅填空白块」，或「覆盖全部重填」（支持增量一键撤销）。"
                                    is PendingAiFillConfirm.FirstCourseGenerate ->
                                        "首程已有 ${req.filledCount} 个核心分块包含正文" to
                                            "可选择「仅填空白块」保护已有文字，或「覆盖全部重填」（优先对齐入院初步诊断、不改诊疗计划，支持增量一键撤销）。"
                                    else -> "" to ""
                                }
                                AlertDialog(
                                    onDismissRequest = { vm.pendingAiFillConfirm = null },
                                    title = { Text(titleText) },
                                    text = { Text(bodyText) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            vm.pendingAiFillConfirm = null
                                            when (req) {
                                                is PendingAiFillConfirm.AdmissionParse ->
                                                    vm.executeAdmissionAiParse(
                                                        this@LiteKeyboardActivity,
                                                        req.patientId,
                                                        req.deptDiseaseLabel,
                                                        req.rawCapture,
                                                        req.templates,
                                                        overwriteExisting = false,
                                                        onToast = showToast
                                                    )
                                                is PendingAiFillConfirm.FirstCourseGenerate ->
                                                    vm.executeFirstCourseAiGenerate(
                                                        this@LiteKeyboardActivity,
                                                        req.patientId,
                                                        req.deptDiseaseLabel,
                                                        req.group,
                                                        req.admissionSummary,
                                                        overwriteExisting = false,
                                                        onToast = showToast
                                                    )
                                                else -> Unit
                                            }
                                        }) {
                                            Text("仅填空白块", fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        Row {
                                            TextButton(onClick = { vm.pendingAiFillConfirm = null }) {
                                                Text("取消")
                                            }
                                            TextButton(onClick = {
                                                vm.pendingAiFillConfirm = null
                                                when (req) {
                                                    is PendingAiFillConfirm.AdmissionParse ->
                                                        vm.executeAdmissionAiParse(
                                                            this@LiteKeyboardActivity,
                                                            req.patientId,
                                                            req.deptDiseaseLabel,
                                                            req.rawCapture,
                                                            req.templates,
                                                            overwriteExisting = true,
                                                            onToast = showToast
                                                        )
                                                    is PendingAiFillConfirm.FirstCourseGenerate ->
                                                        vm.executeFirstCourseAiGenerate(
                                                            this@LiteKeyboardActivity,
                                                            req.patientId,
                                                            req.deptDiseaseLabel,
                                                            req.group,
                                                            req.admissionSummary,
                                                            overwriteExisting = true,
                                                            onToast = showToast
                                                        )
                                                    else -> Unit
                                                }
                                            }) {
                                                Text("覆盖重填", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (vm.showClearInboxConfirm) {
                        ClearInboxConfirmDialog(
                            onConfirm = {
                                PcClipboardStore.clearHistory(this@LiteKeyboardActivity)
                                vm.showClearInboxConfirm = false
                                showToast("已清空历史记录", false)
                            },
                            onDismiss = { vm.showClearInboxConfirm = false }
                        )
                    }

                    if (vm.showStopOutputBackDialog) {
                        AlertDialog(
                            onDismissRequest = { vm.showStopOutputBackDialog = false },
                            title = { Text("正在向电脑输入中") },
                            text = {
                                Text("当前已输入 ${outputProgress.sent}/${outputProgress.total} ${outputProgress.unitLabel}，退出应用会中止传输。确定急停并退出？")
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    vm.showStopOutputBackDialog = false
                                    vm.outputController.stopOutput("已急停并退出")
                                    finish()
                                }) {
                                    Text("急停并退出", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { vm.showStopOutputBackDialog = false }) {
                                    Text("继续输入")
                                }
                            }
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
        maybeSilentReconnectBoard()
    }

    override fun onPause() {
        super.onPause()
        PatientNotesStore.flushSync(this)
        KeyboardRuntime.removeStateListener(phoneStateListener)
        PcClipboardStore.removeListener(pcClipboardListener)
    }

    override fun onDestroy() {
        silentReconnectJob?.cancel()
        BoardLink.get(this).apply {
            removeConnectionListener(boardConnectionListener)
            removeDataListener(boardDataListener)
            removeErrorListener(boardErrorListener)
        }
        if (isFinishing) {
            PatientNotesStore.flushSync(this)
        }
        super.onDestroy()
    }

    private fun openConnectionActivity() {
        startActivity(Intent(this, LiteConnectionActivity::class.java))
    }

    private fun switchToTab(tab: Int) {
        vm.selectedTab = tab
        if (tab == LiteTabs.INBOX) {
            vm.lastSeenClipId = clipboardItems.firstOrNull()?.id ?: vm.lastSeenClipId
        }
    }

    private fun loadInitialPreferences() {
        val rawMode = prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK)
        unicodeMode = TypingEngine.sanitizeMode(rawMode)
        if (unicodeMode != rawMode) {
            prefs.edit().putInt(KEY_UNICODE_MODE, unicodeMode).apply()
        }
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
        autoSwitchEncodingEnabled = PcClipboardStore.isAutoSwitchEncodingEnabled(this)
        instantPasteEnabled = PcClipboardStore.isInstantPasteEnabled(this)
        singleLineSafeEnabled = PcClipboardStore.isSingleLineSafeEnabled(this)
        keyRollingEnabled = PcClipboardStore.isKeyRollingEnabled(this)
        themeMode = PcClipboardStore.getThemeMode(this)
        paletteId = PcClipboardStore.getPaletteId(this)
        dynamicColor = PcClipboardStore.isDynamicColorEnabled(this)
        clipboardItems = PcClipboardStore.allItems()
        clipboardLastError = PcClipboardStore.lastError()
        if (minimalMode && vm.selectedTab == LiteTabs.PATIENTS) {
            vm.selectedTab = LiteTabs.INPUT
        }
        if (vm.selectedTab == LiteTabs.INBOX) {
            vm.lastSeenClipId = clipboardItems.firstOrNull()?.id ?: vm.lastSeenClipId
        }
    }

    private fun computeDefaultBanner(board: BoardLinkSnapshot): StatusBannerState = when {
        board.connected && board.usbMounted == false ->
            StatusBannerState("手机已连开发板，但开发板 USB 尚未插入电脑", StatusTone.WARN)
        board.connected && board.pcPasteReady && instantPasteEnabled -> {
            val osLabel = when (board.pcHelperOs) {
                "MAC" -> "macOS"
                "WIN" -> "Windows"
                else -> "PC"
            }
            StatusBannerState("双链路正常 · $osLabel 瞬发粘贴就绪（点击即整段秒出）", StatusTone.SUCCESS)
        }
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
            vm.expandedBlockTarget = null
            vm.inspectingPatientId = null
            if (vm.selectedTab == LiteTabs.PATIENTS) {
                vm.selectedTab = LiteTabs.INPUT
            }
        } else {
            vm.showMinimalFullscreenEditor = false
        }
        showToast(
            if (enabled) "已开启极简模式（单框快速输入，下次打开自动记住）"
            else "已切回临床分块模式（含患者档案与 .md 导出）",
            false
        )
    }

    private fun applyEncodingProfile(mode: Int, macHex: Boolean) {
        val safeMode = TypingEngine.sanitizeMode(mode)
        unicodeMode = safeMode
        prefs.edit().putInt(KEY_UNICODE_MODE, safeMode).apply()
        if (safeMode == TypingEngine.MODE_HEX) {
            if (macHexEnabled != macHex) {
                macHexEnabled = macHex
                PcClipboardStore.setMacHexEnabled(this, macHex)
                BoardLink.setMacHexMode(macHex)
            }
            KeyboardRuntime.hidProtocol()?.setMacHexEnabled(macHex)
        }
        KeyboardRuntime.hidProtocol()?.setUnicodeMode(safeMode)
        BoardLink.setUnicodeMode(safeMode)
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
        showToast(
            if (enabled) "已开启防中文输入法截胡 (ASCII_ALT=1)" else "已关闭防输入法截胡 (ASCII_ALT=0)",
            false
        )
    }

    private fun applyAutoSwitchEncodingEnabled(enabled: Boolean) {
        autoSwitchEncodingEnabled = enabled
        PcClipboardStore.setAutoSwitchEncodingEnabled(this, enabled)
        if (enabled) {
            lastAutoAppliedOs = null
        }
        showToast(
            if (enabled) "已开启按电脑系统自动切换编码（Mac→Unicode十六进制，Win→GBK十进制）"
            else "已关闭自动切换编码，将保持当前手动模式",
            false
        )
    }

    private fun detectPhoneHidHostOs(deviceName: String?): String? {
        val name = deviceName?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            name.contains("macbook") ||
                name.contains("imac") ||
                name.contains("mac mini") ||
                name.contains("mac studio") ||
                name.contains("mac pro") ||
                name.contains("macos") ||
                name.contains("mac-") ||
                Regex("\\bmac\\b").containsMatchIn(name) -> "MAC"
            name.contains("windows") ||
                name.contains("desktop-") ||
                name.contains("laptop-") ||
                name.contains("win10") ||
                name.contains("win11") ||
                name.contains("surface") ||
                name.contains("thinkpad") -> "WIN"
            else -> null
        }
    }

    private fun applyAutoEncodingForOs(os: String) {
        when (os) {
            "MAC" -> {
                if (unicodeMode == TypingEngine.MODE_HEX && macHexEnabled) return
                applyEncodingProfile(TypingEngine.MODE_HEX, true)
                LogStore.append(
                    LogChannel.PHONE_BOARD,
                    LogLevel.OK,
                    "已识别 macOS，自动切为 macOS · Unicode（十六进制） (UMOD=1, MAC_HEX=1)"
                )
                showToast("已识别 macOS，自动切为 macOS · Unicode（十六进制）", false)
            }
            "WIN" -> {
                if (unicodeMode == TypingEngine.MODE_GBK) return
                applyEncodingProfile(TypingEngine.MODE_GBK, macHexEnabled)
                LogStore.append(
                    LogChannel.PHONE_BOARD,
                    LogLevel.OK,
                    "已识别 Windows，自动切为 Windows · GBK（十进制） (UMOD=2)"
                )
                showToast("已识别 Windows，自动切为 Windows · GBK（十进制）", false)
            }
        }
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
            showToast(tip, false)
        } else {
            showToast(if (enabled) "已开启双向剪贴板接收" else "已关闭双向剪贴板接收", false)
        }
    }

    private fun applyAutoCopyEnabled(enabled: Boolean) {
        autoCopyEnabled = enabled
        PcClipboardStore.setAutoCopyEnabled(this, enabled)
    }

    private fun applyInstantPasteEnabled(enabled: Boolean) {
        instantPasteEnabled = enabled
        PcClipboardStore.setInstantPasteEnabled(this, enabled)
        showToast(
            if (enabled) "已开启优先瞬发粘贴（电脑助手在线时整段秒出，离线自动降级极速打字）"
            else "已关闭瞬发粘贴（始终走纯硬件键盘打字）",
            false
        )
    }

    private fun applySingleLineSafeEnabled(enabled: Boolean) {
        singleLineSafeEnabled = enabled
        PcClipboardStore.setSingleLineSafeEnabled(this, enabled)
        showToast(
            if (enabled) "已开启单行防回车跳转（换行将转为空格，适合 Edge 搜索框/聊天框）"
            else "已关闭单行防回车跳转（恢复正常多行回车）",
            false
        )
    }

    private fun applyKeyRollingEnabled(enabled: Boolean) {
        keyRollingEnabled = enabled
        PcClipboardStore.setKeyRollingEnabled(this, enabled)
        BoardLink.setKeyRolling(enabled)
        showToast(
            if (enabled) "已开启实验性滚键极速（仅建议现代 Win/Mac，若老软件漏字请关闭）"
            else "已关闭滚键极速，恢复标准按/抬帧模式",
            false
        )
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

    // ==================== 导出与日志 ====================

    private fun launchExportMarkdown(fileName: String, markdownContent: String) {
        vm.pendingExportMarkdown = markdownContent
        try {
            exportMarkdownLauncher.launch(fileName)
        } catch (e: Exception) {
            vm.pendingExportMarkdown = null
            showToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    private fun launchExportRuntimeLog(reportText: String) {
        vm.pendingExportLog = reportText
        try {
            exportLogLauncher.launch(LogStore.suggestedLogFileName())
        } catch (e: Exception) {
            vm.pendingExportLog = null
            showToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    private fun launchExportTemplateTree() {
        vm.pendingExportTemplatesJson = ClinicalTemplateStore.exportToJson()
        try {
            exportTemplatesLauncher.launch(ClinicalTemplateStore.suggestedExportFileName())
        } catch (e: Exception) {
            vm.pendingExportTemplatesJson = null
            showToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    private fun launchImportTemplateTree() {
        try {
            importTemplatesLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        } catch (e: Exception) {
            showToast("无法调起系统文件选择器：${e.message}", true)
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
        val modeName = when (TypingEngine.sanitizeMode(unicodeMode)) {
            TypingEngine.MODE_HEX -> if (macHexEnabled) "macOS·Unicode(十六进制)" else "Windows·Unicode(十六进制)"
            else -> "Windows·GBK(十进制)"
        }
        val headers = listOf(
            "应用版本" to versionName,
            "手机机型" to "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})",
            "手机↔硬件" to bleSummary,
            "硬件↔电脑" to usbSummary,
            "输入参数" to "$modeName · ${speedLevel}档 · AUTO_OS=${if (autoSwitchEncodingEnabled) 1 else 0} · OS=${board.detectedHostOs ?: board.pcHelperOs ?: "-"} · SINGLE_LINE=${if (singleLineSafeEnabled) 1 else 0} · KEY_ROLL=${if (keyRollingEnabled) 1 else 0} · ASCII_ALT=${if (asciiAltEnabled) 1 else 0} · MAC_HEX=${if (macHexEnabled) 1 else 0}"
        )
        return LogStore.formatForExport(headers)
    }

    // ==================== 患者分块与剪贴板动作 ====================

    private fun pasteClipboardIntoBlock(patientId: String, block: PatientBlock) {
        val clip = readSystemClipboardText(toastIfEmpty = true)
        if (clip.isBlank()) return
        vm.onManualBlockContentEdited(patientId, block.id)
        val merged = if (block.content.isBlank()) clip else "${block.content.trimEnd()}\n$clip"
        PatientNotesStore.updateBlock(this, patientId, block.id, content = merged)
        showToast(
            if (block.content.isBlank()) "已粘贴 ${clip.length} 字到「${block.title}」"
            else "已追加粘贴 ${clip.length} 字到「${block.title}」",
            false
        )
    }

    private fun requestDeleteBlock(patientId: String, block: PatientBlock) {
        if (block.content.isBlank()) {
            PatientNotesStore.deleteBlock(this, patientId, block.id)
            vm.onBlocksRemoved(patientId, setOf(block.id))
            showToast("已删除空白块「${block.title}」", false)
        } else {
            vm.pendingDangerAction = DangerAction.DeleteBlock(patientId, block)
        }
    }

    private fun requestDeleteCourseGroup(patientId: String, group: CourseNoteGroup) {
        val noun = group.stage.recordNoun
        if (group.totalChars == 0) {
            PatientNotesStore.deleteCourseGroup(this, patientId, group.groupId)
            if (vm.expandedCourseGroupId == group.groupId) vm.expandedCourseGroupId = null
            vm.onBlocksRemoved(patientId, group.blocks.map { it.id }.toSet())
            showToast("已删除空白${noun}「${group.title}」", false)
        } else {
            vm.pendingDangerAction = DangerAction.DeleteCourseGroup(patientId, group)
        }
    }

    private fun startOutputWithText(rawText: String, taskTitle: String = "正在输入到电脑") {
        vm.outputController.startOutputWithText(
            context = this,
            rawText = rawText,
            taskTitle = taskTitle,
            unicodeMode = unicodeMode,
            speedLevel = speedLevel,
            asciiAltEnabled = asciiAltEnabled,
            macHexEnabled = macHexEnabled,
            keyRollingEnabled = keyRollingEnabled,
            instantPasteEnabled = instantPasteEnabled,
            singleLineSafeEnabled = singleLineSafeEnabled,
            fallbackDeviceName = rememberedDevice?.name,
            onNotConnected = { openConnectionActivity() },
            onToast = showToast
        )
    }

    private fun sendBlockToPc(block: PatientBlock) {
        if (block.content.isBlank()) {
            showToast("「${block.title}」正文为空", false)
            return
        }
        startOutputWithText(block.content, taskTitle = "发送「${block.title}」")
    }

    private fun sendCourseGroupToPc(group: CourseNoteGroup) {
        val combined = PatientNotesStore.formatCourseGroupForTyping(group)
        if (combined.isBlank()) {
            showToast("「${group.title}」暂无可发送的正文内容", false)
            return
        }
        startOutputWithText(combined, taskTitle = "发送「${group.title}」")
    }

    private fun sendBatchBlocksOfPatient(patient: PatientRecord, stageFilter: RecordStage?) {
        val combined = PatientNotesStore.formatPatientForTyping(patient, stageFilter)
        if (combined.isBlank()) {
            val label = stageFilter?.label ?: "当前患者"
            showToast("「$label」暂无可发送的正文内容", false)
            return
        }
        val taskLabel = if (stageFilter != null) {
            "发送「${patient.displayTitle}」${stageFilter.label}"
        } else {
            "发送「${patient.displayTitle}」全部文书"
        }
        startOutputWithText(combined, taskTitle = taskLabel)
    }

    private fun copyOfflineScriptSource(option: OfflineScriptOption) {
        val text = vm.outputController.readAssetAscii(this, option.assetPath)
        if (text.isNullOrBlank()) {
            showToast("未找到内置脚本资源：${option.assetPath}", true)
            return
        }
        PcClipboardStore.copyToSystemClipboard(this, text)
        showToast("已复制 ${option.targetFileName} 源码（${text.length} 字符）", false)
    }

    private fun importClipboardTextAsNewBlock(text: String) {
        if (text.isBlank()) return
        val patient = PatientNotesStore.activePatient(this)
        if (patient == null) {
            showToast("请先新建一位患者档案，再将剪贴板存为信息块", true)
            vm.patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
            return
        }
        val timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val title = "来自电脑 $timeLabel"
        val stage = vm.selectedWorkspaceStage ?: RecordStage.ADMISSION
        PatientNotesStore.addBlock(
            context = this,
            patientId = patient.id,
            title = title,
            initialContent = text,
            stage = stage,
            sectionKey = SectionKeys.LABS
        )
        showToast("已为「${patient.displayTitle}」新建块「$title」（${text.length} 字）", false)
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
            showToast("「$label」暂无文字可复制", false)
            return
        }
        val ok = PcClipboardStore.copyToSystemClipboard(this, text)
        showToast(if (ok) "已复制「$label」（${text.length} 字）" else "写入剪贴板失败", false)
    }

    private fun readSystemClipboardText(toastIfEmpty: Boolean): String {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        if (text.isBlank() && toastIfEmpty) {
            showToast("手机剪贴板为空", false)
        }
        return text
    }

    private fun pasteFromSystemClipboard(autoSend: Boolean) {
        if (vm.outputController.isOutputActive) {
            showToast("正在发送中，请先停止", false)
            return
        }
        val text = readSystemClipboardText(toastIfEmpty = true)
        if (text.isBlank()) return
        vm.onManualQuickTextChange(TextFieldValue(text = text, selection = TextRange(text.length)))
        if (autoSend) {
            showToast("已粘贴 ${text.length} 字，开始发送", false)
            startOutputWithText(text, "正在输入到电脑")
        } else {
            showToast("已粘贴 ${text.length} 字（长按粘贴可直接发送）", false)
        }
    }

    private fun sendQuickControlKey(keyName: String, label: String) {
        if (vm.outputController.isOutputActive) {
            showToast("正在长文输入中，请先暂停或急停", false)
            return
        }
        val terminal = OutputRouter.selected(this)
        if (terminal.isBoard && BoardLink.isConnected()) {
            if (!vm.outputController.checkBoardUsbReadyForTyping(terminal, showToast)) return
        }
        if (OutputRouter.sendQuickKey(this, keyName)) {
            vm.outputController.customStatusBanner = StatusBannerState("已发送按键：$label", StatusTone.ACCENT)
        } else {
            showToast("请先连接 ESP32-S3-Zero 开发板或电脑蓝牙", false)
        }
    }

    private fun sendQuickModCombo(combo: String, label: String) {
        if (vm.outputController.isOutputActive) {
            showToast("正在长文输入中，请先暂停或急停", false)
            return
        }
        val terminal = OutputRouter.selected(this)
        if (terminal.isBoard && BoardLink.isConnected()) {
            if (!vm.outputController.checkBoardUsbReadyForTyping(terminal, showToast)) return
        }
        if (OutputRouter.sendQuickMod(this, combo)) {
            vm.outputController.customStatusBanner = StatusBannerState("已发送快捷键：$label", StatusTone.ACCENT)
        } else {
            showToast("请先连接 ESP32-S3-Zero 开发板或电脑蓝牙", false)
        }
    }

    private fun insertPhraseAtCursor(phrase: String) {
        val src = vm.textValue.text
        val start = vm.textValue.selection.start.coerceIn(0, src.length)
        val end = vm.textValue.selection.end.coerceIn(0, src.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val merged = src.substring(0, from) + phrase + src.substring(to)
        vm.onManualQuickTextChange(TextFieldValue(text = merged, selection = TextRange(from + phrase.length)))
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
        if (vm.outputController.isOutputActive) {
            vm.outputController.stopOutput("输出已停止，输入内容已清空")
        }
        vm.onManualQuickTextChange(TextFieldValue(""))
        vm.outputController.customStatusBanner = StatusBannerState("输入内容已清空", StatusTone.NORMAL)
    }

    // ==================== 静默自动重连 & 剪贴板 Intent ====================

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
        showToast(if (ok) "已复制到手机剪贴板（${item.text.length} 字）" else "写入剪贴板失败", false)
    }

    private fun fillTextToInput(text: String) {
        if (vm.outputController.isOutputActive) {
            showToast("正在发送中，请先停止后再填入", false)
            return
        }
        vm.onManualQuickTextChange(TextFieldValue(text = text, selection = TextRange(text.length)))
        showToast("已填入输入框（${text.length} 字）", false)
    }

    private fun handleIncomingClipboardIntent(intent: Intent?) {
        if (intent == null) return
        val clipId = intent.getLongExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_ID, -1L)
        if (clipId > 0L) {
            intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_ID)
        }
        val legacyText = intent.getStringExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_TEXT)
        if (legacyText != null) {
            intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_TEXT)
        }
        val text = if (clipId > 0L) {
            PcClipboardStore.findById(clipId)?.text ?: legacyText
        } else {
            legacyText
        }
        if (text.isNullOrEmpty()) return
        val ok = PcClipboardStore.copyToSystemClipboard(this, text)
        showToast(
            if (ok) "已复制到手机剪贴板（${text.length} 字）" else "写入剪贴板失败，请在收件箱点复制",
            false
        )
        syncStoreState()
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
