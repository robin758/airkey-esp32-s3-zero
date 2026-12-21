package com.hidble.phonekeyboard

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.ClinicalTemplateStore
import com.hidble.phonekeyboard.clinical.ExternalAiRelayPersistence
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import com.hidble.phonekeyboard.ui.expressive.AiSettingsScreen
import com.hidble.phonekeyboard.ui.expressive.AirkeyExpressiveTheme
import com.hidble.phonekeyboard.ui.expressive.BlockWorkspaceScreen
import com.hidble.phonekeyboard.ui.expressive.ExpandedBlockEditorScreen
import com.hidble.phonekeyboard.ui.expressive.InboxTabScreen
import com.hidble.phonekeyboard.ui.expressive.KeyboardTabScreen
import com.hidble.phonekeyboard.ui.expressive.LiteTabs
import com.hidble.phonekeyboard.ui.expressive.LiteWorkspaceDialogsHost
import com.hidble.phonekeyboard.ui.expressive.MinimalImmersiveEditorScreen
import com.hidble.phonekeyboard.ui.expressive.OfflineScriptOption
import com.hidble.phonekeyboard.ui.expressive.OrionFloatingPillDock
import com.hidble.phonekeyboard.ui.expressive.PatientDetailScreen
import com.hidble.phonekeyboard.ui.expressive.PatientsTabScreen
import com.hidble.phonekeyboard.ui.expressive.PendingExternalAiRelayBanner
import com.hidble.phonekeyboard.ui.expressive.RuntimeLogScreen
import com.hidble.phonekeyboard.ui.expressive.SettingsTabScreen
import com.hidble.phonekeyboard.ui.expressive.StatusBannerState
import com.hidble.phonekeyboard.ui.expressive.StatusTone
import com.hidble.phonekeyboard.ui.expressive.TemplateLibraryScreen
import com.hidble.phonekeyboard.ui.pet.PetMotionMode
import com.hidble.phonekeyboard.ui.pet.PetSignalSnapshot
import com.hidble.phonekeyboard.ui.pet.PetSkins
import com.hidble.phonekeyboard.ui.pet.PixelPetDockOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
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
        val stagedPath = vm.pendingExportTemplatesPath
        vm.pendingExportTemplatesPath = null
        handleStagedSafExport(
            uri = uri,
            stagedPath = stagedPath,
            successMsg = "已导出临床模板库备份 (.json)",
            failPrefix = "模板导出失败"
        )
    }

    private val importTemplatesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val raw = readSafTextWithLimit(uri, maxBytes = 5 * 1024 * 1024)
                    ClinicalTemplateStore.previewImportFromJson(this@LiteKeyboardActivity, raw)
                }
            }.onSuccess { preview ->
                if (preview.conflictingDeptNames.isNotEmpty()) {
                    vm.pendingTemplateImportPreview = preview
                } else {
                    val count = ClinicalTemplateStore.commitImport(
                        this@LiteKeyboardActivity,
                        preview.departments,
                        com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy.OVERWRITE
                    )
                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                    showToast("已成功导入 $count 个科室模板库", true)
                }
            }.onFailure { err ->
                showToast("模板导入失败：${err.message}", true)
            }
        }
    }

    // Android SAF 零权限 Markdown (.md) 导出器
    private val exportMarkdownLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val stagedPath = vm.pendingExportMarkdownPath
        vm.pendingExportMarkdownPath = null
        handleStagedSafExport(
            uri = uri,
            stagedPath = stagedPath,
            successMsg = "已导出 .md 文件，可直接导入 Obsidian",
            failPrefix = "导出失败"
        )
    }

    // Android SAF 零权限运行日志 (.txt) 导出器
    private val exportLogLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val stagedPath = vm.pendingExportLogPath
        vm.pendingExportLogPath = null
        handleStagedSafExport(
            uri = uri,
            stagedPath = stagedPath,
            successMsg = "已导出运行诊断日志 (.txt)",
            failPrefix = "日志导出失败"
        )
    }

    private fun stageExportPayload(prefix: String, content: String): String {
        val dir = File(cacheDir, "saf_exports").apply { mkdirs() }
        // 清理同前缀历史遗留临时文件
        dir.listFiles { _, name -> name.startsWith(prefix) }?.forEach { runCatching { it.delete() } }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.tmp")
        file.writeText(content, Charsets.UTF_8)
        return file.absolutePath
    }

    private fun readSafTextWithLimit(uri: Uri, maxBytes: Int): String {
        val input = contentResolver.openInputStream(uri) ?: error("无法读取所选文件")
        return input.use { stream ->
            val buf = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (true) {
                val n = stream.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxBytes) error("文件超过 ${maxBytes / (1024 * 1024)} MB 大小上限")
                out.write(buf, 0, n)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }

    private fun handleStagedSafExport(
        uri: Uri?,
        stagedPath: String?,
        successMsg: String,
        failPrefix: String
    ) {
        if (uri == null) {
            if (!stagedPath.isNullOrBlank()) runCatching { File(stagedPath).delete() }
            return
        }
        val stagedFile = stagedPath?.takeIf { it.isNotBlank() }?.let { File(it) }
        if (stagedFile == null || !stagedFile.exists()) {
            // 进程被回收导致缓存丢失时，尝试清理系统刚创建的 0 字节空文件并明确提醒重试
            runCatching { DocumentsContract.deleteDocument(contentResolver, uri) }
            showToast("$failPrefix：导出缓存已失效，请重新点击导出", true)
            return
        }
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = stagedFile.readBytes()
                    val out = contentResolver.openOutputStream(uri, "wt")
                        ?: contentResolver.openOutputStream(uri)
                        ?: error("无法打开目标文件写入流")
                    out.use { stream ->
                        stream.write(bytes)
                        stream.flush()
                    }
                }.also {
                    runCatching { stagedFile.delete() }
                }
            }
            result.onSuccess {
                showToast(successMsg, true)
            }.onFailure { err ->
                showToast("$failPrefix：${err.message}", true)
            }
        }
    }

    // 本地持久化偏好与设备镜像状态
    private var minimalMode by mutableStateOf(true)
    private var phrases by mutableStateOf<List<String>>(emptyList())
    private var unicodeMode by mutableIntStateOf(TypingEngine.MODE_GBK)
    private var speedLevel by mutableIntStateOf(TypingEngine.DEFAULT_SPEED_LEVEL)
    private var asciiAltEnabled by mutableStateOf(true)
    private var autoSwitchEncodingEnabled by mutableStateOf(true)
    private var lastAutoAppliedOs by mutableStateOf<String?>(null)
    private var macUnsupportedHintShown by mutableStateOf(false)
    private var instantPasteEnabled by mutableStateOf(true)
    private var singleLineSafeEnabled by mutableStateOf(false)
    private var keyRollingEnabled by mutableStateOf(false)
    private var receiveEnabled by mutableStateOf(true)
    private var autoCopyEnabled by mutableStateOf(true)
    private var hideNotifPreview by mutableStateOf(false)
    private var themeMode by mutableIntStateOf(PcClipboardStore.THEME_LIGHT)
    private var paletteId by mutableStateOf(PcClipboardStore.DEFAULT_PALETTE_ID)
    private var dynamicColor by mutableStateOf(false)
    private var pixelPetEnabled by mutableStateOf(true)
    private var pixelPetMotionMode by mutableIntStateOf(PetMotionMode.ROAM.code)
    private var pixelPetSkinId by mutableStateOf(PetSkins.DEFAULT_SKIN_ID)
    private var pcGuideCompleted by mutableStateOf(true)

    private var phoneHidState by mutableStateOf(KeyboardSnapshot())
    private var rememberedDevice by mutableStateOf<LiteConnectionMemory.Device?>(null)
    private var silentReconnecting by mutableStateOf(false)
    private var clipboardItems by mutableStateOf<List<ReceivedClipboardItem>>(emptyList())
    private var clipboardLastError by mutableStateOf<String?>(null)

    private var silentReconnectAttempted = false
    private var silentReconnectJob: Job? = null
    private var externalAiClipboardCheckJob: Job? = null
    private var lastCheckedClipTimestamp: Long = -1L
    private var leftForegroundSinceCheck: Boolean = false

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
        vm.restorePersistedExternalAiRelay(this)
        if (vm.lastSeenClipId == 0L) {
            vm.lastSeenClipId = PcClipboardStore.latest()?.id ?: 0L
        }
        handleIncomingClipboardIntent(intent)
        handleIncomingSharedTextIntent(intent)
        requestRuntimePermissions()

        BoardLink.get(this).apply {
            addConnectionListener(boardConnectionListener)
            addDataListener(boardDataListener)
            addErrorListener(boardErrorListener)
        }

        setContent {
            val boardState by BoardLink.stateFlow(this@LiteKeyboardActivity).collectAsStateWithLifecycle()
            val patientState by PatientNotesStore.state.collectAsStateWithLifecycle()
            val patientLoadError by PatientNotesStore.loadError.collectAsStateWithLifecycle()
            val departments by ClinicalTemplateStore.departments.collectAsStateWithLifecycle()
            val templateLoadError by ClinicalTemplateStore.loadError.collectAsStateWithLifecycle()
            val aiConfig by AiPolishStore.config.collectAsStateWithLifecycle()
            val aiKeyStoreWarning by AiPolishStore.keyStoreWarning.collectAsStateWithLifecycle()
            val aiHasPreservedKey by AiPolishStore.hasPreservedEncryptedKey.collectAsStateWithLifecycle()

            LaunchedEffect(vm) {
                vm.uiEvents.collect { event ->
                    when (event) {
                        is WorkspaceUiEvent.ShowToast -> showToast(event.message, event.isLong)
                        is WorkspaceUiEvent.ApplyUnicodeMode -> {
                            if (event.rememberWinPreferred) {
                                PcClipboardStore.setWinPreferredUnicodeMode(this@LiteKeyboardActivity, event.mode)
                                lastAutoAppliedOs = "WIN"
                            }
                            applyUnicodeMode(event.mode)
                        }
                    }
                }
            }

            LaunchedEffect(vm.textValue.text) {
                delay(350L)
                PcClipboardStore.setMinimalDraft(this@LiteKeyboardActivity, vm.textValue.text)
            }

            val effectiveDetectedOs = when {
                boardState.connected -> boardState.detectedHostOs ?: boardState.pcHelperOs
                phoneHidState.connected -> detectPhoneHidHostOs(phoneHidState.deviceName)
                else -> null
            }

            LaunchedEffect(
                effectiveDetectedOs,
                autoSwitchEncodingEnabled,
                boardState.connected,
                boardState.supportsHookMode,
                phoneHidState.connected
            ) {
                val anyConnected = boardState.connected || phoneHidState.connected
                if (!anyConnected || effectiveDetectedOs == null) {
                    lastAutoAppliedOs = null
                    macUnsupportedHintShown = false
                    return@LaunchedEffect
                }
                if (!autoSwitchEncodingEnabled) return@LaunchedEffect
                if (lastAutoAppliedOs == effectiveDetectedOs) return@LaunchedEffect
                if (effectiveDetectedOs == "MAC" && boardState.connected && boardState.supportsHookMode != true) {
                    // 等待低 MTU 拆分帧 STATUS:CAPS=HOOK 抵达；若超时仍不支持则仅提示一次，不锁死 lastAutoAppliedOs
                    delay(800L)
                    if (boardState.supportsHookMode != true && !macUnsupportedHintShown) {
                        macUnsupportedHintShown = true
                        LogStore.append(
                            LogChannel.PHONE_BOARD,
                            LogLevel.WARN,
                            "已识别 macOS，但当前开发板固件较旧不支持 UMOD:4 钩子翻译，已跳过自动切码"
                        )
                        if (!(boardState.pcPasteReady && instantPasteEnabled)) {
                            showToast("已识别 macOS，当前开发板固件较旧暂不支持钩子翻译，建议更新固件", true)
                        }
                    }
                    return@LaunchedEffect
                }
                lastAutoAppliedOs = effectiveDetectedOs
                applyAutoEncodingForOs(effectiveDetectedOs)
            }

            LaunchedEffect(boardState.pcPasteReady) {
                if (boardState.pcPasteReady && !pcGuideCompleted) {
                    markPcGuideCompleted()
                }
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

            val aiDefaultReady = aiConfig.isReadyForDefaultAction
            val externalAiTag = if (aiConfig.isExternalRelayMode) aiConfig.externalAiApp.shortLabel else null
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

            // 正在向电脑长文输入时拦截误滑返回键，防止意外退后台中断传输（设置二级子页优先退回设置主屏）
            val inSettingsSubPage = vm.selectedTab == LiteTabs.SETTINGS && vm.settingsSubPage != null
            BackHandler(enabled = outputProgress.active && !hasFullscreenOverlay && !inSettingsSubPage) {
                vm.showStopOutputBackDialog = true
            }

            // 在设置二级子页时按系统返回键退回设置主屏（无论是否在发送中均优先退回）
            BackHandler(enabled = !hasFullscreenOverlay && inSettingsSubPage) {
                vm.settingsSubPage = null
            }

            val showFirstUsePcGuide = !pcGuideCompleted &&
                !outputProgress.active &&
                ((boardState.connected && boardState.usbMounted != false && !boardState.pcPasteReady) ||
                    phoneHidState.connected)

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
                        val dockBottomPadding = PaddingValues(
                            bottom = when {
                                imeVisible -> 12.dp
                                pixelPetEnabled -> 112.dp
                                else -> 92.dp
                            }
                        )
                        var pillWidthPx by remember { mutableIntStateOf(0) }
                        var pillTopFromBottomPx by remember { mutableIntStateOf(0) }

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
                                        isMacHost = effectiveDetectedOs == "MAC",
                                        showFirstUsePcGuide = showFirstUsePcGuide,
                                        detectedHostOs = effectiveDetectedOs,
                                        phrases = phrases,
                                        outputProgress = outputProgress,
                                        statusBanner = banner,
                                        aiConfigured = aiDefaultReady,
                                        externalAiRelayTag = externalAiTag,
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
                                        onAiPolish = { vm.startQuickAiPolish(this@LiteKeyboardActivity, vm.textValue.text) },
                                        onAiExternalRelay = {
                                            vm.startQuickAiPolish(
                                                context = this@LiteKeyboardActivity,
                                                rawText = vm.textValue.text,
                                                forceExternalPicker = true
                                            )
                                        },
                                        onCancelAiPolish = { vm.cancelAiPolish() },
                                        onUndoAiPolish = { vm.undoQuickAiPolish() },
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
                                        onFillLatestClip = { latestClip?.let { fillTextToInput(it.text) } },
                                        onOpenPcGuide = {
                                            vm.offlineDeployInitialOptionId = null
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onDismissPcGuide = { markPcGuideCompleted() }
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
                                        outputProgress = outputProgress,
                                        statusBanner = banner,
                                        aiConfigured = aiDefaultReady,
                                        externalAiRelayTag = externalAiTag,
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
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            latestPatient?.let { p ->
                                                val clip = readSystemClipboardText(toastIfEmpty = true)
                                                if (clip.isNotBlank()) {
                                                    val merged = if (p.admissionRawCapture.isBlank()) clip else "${p.admissionRawCapture.trimEnd()}\n$clip"
                                                    PatientNotesStore.updateAdmissionRawCapture(this@LiteKeyboardActivity, p.id, merged)
                                                    showToast("已粘贴 ${clip.length} 字到入院采集框", false)
                                                }
                                            }
                                        },
                                        onTriggerAdmissionAiParse = {
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            if (latestPatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestAdmissionAiParse(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = latestPatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    disease = activeDisease
                                                )
                                            }
                                        },
                                        onTriggerAdmissionExternalAi = {
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            if (latestPatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestAdmissionAiParse(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = latestPatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    disease = activeDisease,
                                                    forceExternalPicker = true
                                                )
                                            }
                                        },
                                        onTriggerFirstCourseAiGenerate = { grp ->
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            if (latestPatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestDatedGroupAiGenerate(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = latestPatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    group = grp
                                                )
                                            }
                                        },
                                        onTriggerGroupExternalAi = { grp ->
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            if (latestPatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestDatedGroupAiGenerate(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = latestPatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    group = grp,
                                                    forceExternalPicker = true
                                                )
                                            }
                                        },
                                        onCancelBatchAi = { vm.cancelBatchAi() },
                                        onUndoBatchAi = { vm.undoBatchAi(this@LiteKeyboardActivity) },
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
                                        },
                                        showFirstUsePcGuide = showFirstUsePcGuide,
                                        detectedHostOs = effectiveDetectedOs,
                                        onOpenPcGuide = {
                                            vm.offlineDeployInitialOptionId = null
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onDismissPcGuide = { markPcGuideCompleted() }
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

                                else -> {
                                    val runtimeLogs by LogStore.entries.collectAsStateWithLifecycle()
                                    SettingsTabScreen(
                                        boardState = boardState,
                                        phoneHidState = phoneHidState,
                                        minimalMode = minimalMode,
                                        unicodeMode = unicodeMode,
                                        speedLevel = speedLevel,
                                        asciiAltEnabled = asciiAltEnabled,
                                        autoSwitchEncodingEnabled = autoSwitchEncodingEnabled,
                                        detectedHostOs = effectiveDetectedOs,
                                        instantPasteEnabled = instantPasteEnabled,
                                        singleLineSafeEnabled = singleLineSafeEnabled,
                                        keyRollingEnabled = keyRollingEnabled,
                                        receiveEnabled = receiveEnabled,
                                        autoCopyEnabled = autoCopyEnabled,
                                        hideNotifPreview = hideNotifPreview,
                                        themeMode = themeMode,
                                        paletteId = paletteId,
                                        dynamicColor = dynamicColor,
                                        pixelPetEnabled = pixelPetEnabled,
                                        pixelPetMotionMode = pixelPetMotionMode,
                                        pixelPetSkinId = pixelPetSkinId,
                                        logCount = runtimeLogs.size,
                                        logErrorCount = runtimeLogs.count { it.level == LogLevel.ERROR },
                                        templateDeptCount = departments.size,
                                        templateDiseaseCount = departments.sumOf { it.diseases.size },
                                        aiConfig = aiConfig,
                                        activeSubPage = vm.settingsSubPage,
                                        onOpenSubPage = { vm.settingsSubPage = it },
                                        onCloseSubPage = { vm.settingsSubPage = null },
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
                                            vm.outputController.runBoardDiagnostics(this@LiteKeyboardActivity, vm::emitToast)
                                        },
                                        onOpenRuntimeLog = { vm.showRuntimeLogScreen = true },
                                        onSelectUnicodeMode = { mode ->
                                            if (effectiveDetectedOs == "WIN" &&
                                                (mode == TypingEngine.MODE_HOOK || mode == TypingEngine.MODE_GBK)
                                            ) {
                                                PcClipboardStore.setWinPreferredUnicodeMode(this@LiteKeyboardActivity, mode)
                                                lastAutoAppliedOs = "WIN"
                                            }
                                            applyUnicodeMode(mode)
                                        },
                                        onChangeSpeed = { applySpeed(it) },
                                        onToggleAsciiAlt = { applyAsciiAlt(it) },
                                        onToggleAutoSwitchEncoding = { applyAutoSwitchEncodingEnabled(it) },
                                        onToggleInstantPaste = { applyInstantPasteEnabled(it) },
                                        onToggleSingleLineSafe = { applySingleLineSafeEnabled(it) },
                                        onToggleKeyRolling = { applyKeyRollingEnabled(it) },
                                        onToggleReceive = { applyReceiveEnabled(it) },
                                        onToggleAutoCopy = { applyAutoCopyEnabled(it) },
                                        onToggleHideNotifPreview = { applyHideNotifPreviewEnabled(it) },
                                        onOpenOfflineScriptDeploy = {
                                            vm.offlineDeployInitialOptionId = null
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onOpenHookScript = {
                                            vm.offlineDeployInitialOptionId = if (effectiveDetectedOs == "MAC") "mac_hook" else "win_hook"
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onOpenClipboardScript = {
                                            vm.offlineDeployInitialOptionId = if (effectiveDetectedOs == "MAC") "mac" else "win"
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onSelectThemeMode = { applyThemeMode(it) },
                                        onToggleDynamicColor = { applyDynamicColor(it) },
                                        onSelectPalette = { applyPalette(it) },
                                        onTogglePixelPet = { applyPixelPetEnabled(it) },
                                        onSelectPixelPetMotionMode = { applyPixelPetMotionMode(it) },
                                        onSelectPixelPetSkin = { applyPixelPetSkin(it) },
                                        onOpenDevlogDigest = { vm.showDevlogDigestSheet = true }
                                    )
                                }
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
                                onSelectTab = { switchToTab(it) },
                                onPillMetricsChanged = { w, topFromBottom ->
                                    pillWidthPx = w
                                    pillTopFromBottomPx = topFromBottom
                                }
                            )
                        }

                        // 底部药丸上沿像素小橘猫（只读状态联动，仅本体 48×48dp 响应轻点与拖拽）
                        val petSignals = remember(
                            boardState.connected,
                            boardState.usbMounted,
                            boardState.pcPasteReady,
                            boardState.clipboardSubscribed,
                            phoneHidState.connected,
                            silentReconnecting,
                            instantPasteEnabled,
                            outputProgress.active,
                            outputProgress.paused,
                            vm.aiPolishing,
                            vm.aiBatchBusyScope,
                            banner.tone,
                            latestClip?.id
                        ) {
                            PetSignalSnapshot(
                                connected = boardState.connected || phoneHidState.connected,
                                reconnecting = silentReconnecting,
                                usbMounted = if (boardState.connected) boardState.usbMounted else null,
                                pcPasteReady = boardState.connected && boardState.pcPasteReady && instantPasteEnabled,
                                clipboardSubscribed = boardState.connected && boardState.clipboardSubscribed,
                                typingActive = outputProgress.active,
                                typingPaused = outputProgress.paused,
                                lastOutputSucceeded = banner.tone == StatusTone.SUCCESS,
                                aiBusy = vm.aiPolishing || vm.aiBatchBusyScope != null,
                                hasErrorAlert = banner.tone == StatusTone.DANGER,
                                latestClipId = latestClip?.id ?: 0L
                            )
                        }
                        PixelPetDockOverlay(
                            enabled = pixelPetEnabled,
                            visible = !imeVisible && !hasFullscreenOverlay,
                            pausedByOverlay = vm.hasActiveModalOverlay,
                            motionMode = PetMotionMode.fromCode(pixelPetMotionMode),
                            skin = PetSkins.byId(pixelPetSkinId),
                            signals = petSignals,
                            pillWidthPx = pillWidthPx,
                            pillTopFromBottomPx = pillTopFromBottomPx
                        )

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
                            // 仅在非当前块或当前块空/非空状态变化时刷新轻量上下文就绪标志，逐字输入零重建
                            val editorContextKey = remember(expPatient, expBlock.id) {
                                buildList {
                                    add(expPatient.id)
                                    add(expPatient.note)
                                    add(expPatient.admissionRawCapture)
                                    add(expBlock.id)
                                    add(expBlock.title)
                                    add(expBlock.stage)
                                    add(expBlock.sectionKey)
                                    add(expBlock.courseGroupId)
                                    add(expBlock.courseTitle)
                                    add(expBlock.content.isNotBlank())
                                    expPatient.blocks.forEach { b ->
                                        if (b.id != expBlock.id) {
                                            add(b.id)
                                            add(b.updatedAtMs)
                                        }
                                    }
                                }
                            }
                            val ctxPresence = remember(editorContextKey) {
                                PatientNotesStore.computeBlockEditorContextPresence(expPatient, expBlock)
                            }
                            ExpandedBlockEditorScreen(
                                patientTitle = expPatient.displayTitle,
                                deptDiseaseLabel = deptDisLabel,
                                block = expBlock,
                                hasAdmissionContext = ctxPresence.hasAdmission,
                                hasPrelimDxContext = ctxPresence.hasPrelimDx,
                                hasFirstCourseContext = ctxPresence.hasFirstCourse,
                                hasSameGroupContext = ctxPresence.hasSameGroup,
                                hasAllCoursesContext = ctxPresence.hasAllCourses,
                                hasDischargeRecordContext = ctxPresence.hasDischargeRecord,
                                hasDischargeCourseContext = ctxPresence.hasDischargeCourse,
                                quickImportLabel = ctxPresence.quickImportLabel,
                                quickImportText = ctxPresence.quickImportText,
                                onQuickImportMissing = {
                                    showToast("尚未在入院或首次病程中录入对应内容，请先完善后再导入", false)
                                },
                                isMacHost = effectiveDetectedOs == "MAC",
                                phrases = phrases,
                                outputProgress = outputProgress,
                                aiConfigured = aiDefaultReady,
                                externalAiRelayTag = externalAiTag,
                                aiPolishing = vm.aiPolishing,
                                aiError = vm.blockAiError(expPatient.id, expBlock.id),
                                canUndoAiPolish = vm.preAiBackup?.first == (expPatient.id to expBlock.id),
                                externalSyncVersion = vm.blockExternalSyncVersion,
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
                                    val latestPatient = PatientNotesStore.state.value.patients
                                        .firstOrNull { it.id == expPatient.id } ?: expPatient
                                    val latestBlock = latestPatient.blocks
                                        .firstOrNull { it.id == expBlock.id } ?: expBlock
                                    val aiPayload = PatientNotesStore.buildBlockAiContextPayload(
                                        patient = latestPatient,
                                        block = latestBlock
                                    )
                                    vm.startAiPolishForBlock(
                                        context = this@LiteKeyboardActivity,
                                        patientId = latestPatient.id,
                                        blockId = latestBlock.id,
                                        deptDiseaseLabel = deptDisLabel,
                                        blockTitle = latestBlock.title,
                                        templateHint = latestBlock.templateHint,
                                        qcItems = qcItems,
                                        rawDraft = draftText,
                                        stage = latestBlock.stage,
                                        sectionKey = latestBlock.sectionKey,
                                        aiSceneMode = latestBlock.aiSceneMode,
                                        aiContextFlags = latestBlock.aiContextFlags,
                                        admissionContext = aiPayload.admissionContext,
                                        prelimDxContext = aiPayload.prelimDxContext,
                                        firstCourseContext = aiPayload.firstCourseContext,
                                        firstCourseDdxContext = aiPayload.firstCourseDdxContext,
                                        currentCourseFindings = aiPayload.currentCourseFindings,
                                        allCoursesContext = aiPayload.allCoursesContext,
                                        recentCoursesContext = aiPayload.recentCoursesContext,
                                        dischargeRecordContext = aiPayload.dischargeRecordContext,
                                        hasDischargeCourse = aiPayload.hasDischargeCourse,
                                        courseTitle = latestBlock.courseTitle
                                    )
                                },
                                onAiExternalRelay = { draftText, qcItems ->
                                    val latestPatient = PatientNotesStore.state.value.patients
                                        .firstOrNull { it.id == expPatient.id } ?: expPatient
                                    val latestBlock = latestPatient.blocks
                                        .firstOrNull { it.id == expBlock.id } ?: expBlock
                                    val aiPayload = PatientNotesStore.buildBlockAiContextPayload(
                                        patient = latestPatient,
                                        block = latestBlock
                                    )
                                    vm.startAiPolishForBlock(
                                        context = this@LiteKeyboardActivity,
                                        patientId = latestPatient.id,
                                        blockId = latestBlock.id,
                                        deptDiseaseLabel = deptDisLabel,
                                        blockTitle = latestBlock.title,
                                        templateHint = latestBlock.templateHint,
                                        qcItems = qcItems,
                                        rawDraft = draftText,
                                        stage = latestBlock.stage,
                                        sectionKey = latestBlock.sectionKey,
                                        aiSceneMode = latestBlock.aiSceneMode,
                                        aiContextFlags = latestBlock.aiContextFlags,
                                        admissionContext = aiPayload.admissionContext,
                                        prelimDxContext = aiPayload.prelimDxContext,
                                        firstCourseContext = aiPayload.firstCourseContext,
                                        firstCourseDdxContext = aiPayload.firstCourseDdxContext,
                                        currentCourseFindings = aiPayload.currentCourseFindings,
                                        allCoursesContext = aiPayload.allCoursesContext,
                                        recentCoursesContext = aiPayload.recentCoursesContext,
                                        dischargeRecordContext = aiPayload.dischargeRecordContext,
                                        hasDischargeCourse = aiPayload.hasDischargeCourse,
                                        courseTitle = latestBlock.courseTitle,
                                        forceExternalPicker = true
                                    )
                                },
                                onCancelAiPolish = { vm.cancelAiPolish() },
                                onUndoAiPolish = { vm.undoAiPolish(this@LiteKeyboardActivity) },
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
                                isMacHost = effectiveDetectedOs == "MAC",
                                phrases = phrases,
                                outputProgress = outputProgress,
                                aiConfigured = aiDefaultReady,
                                externalAiRelayTag = externalAiTag,
                                aiPolishing = vm.aiPolishing,
                                aiError = vm.quickAiError(),
                                canUndoAiPolish = vm.preQuickAiBackup != null,
                                onAiPolish = { draft -> vm.startQuickAiPolish(this@LiteKeyboardActivity, draft) },
                                onAiExternalRelay = { draft ->
                                    vm.startQuickAiPolish(
                                        context = this@LiteKeyboardActivity,
                                        rawText = draft,
                                        forceExternalPicker = true
                                    )
                                },
                                onCancelAiPolish = { vm.cancelAiPolish() },
                                onUndoAiPolish = { vm.undoQuickAiPolish() },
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
                            val runtimeLogs by LogStore.entries.collectAsStateWithLifecycle()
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
                                keyStoreWarning = aiKeyStoreWarning,
                                hasPreservedEncryptedKey = aiHasPreservedKey,
                                onRetryKeyStoreDecrypt = {
                                    val ok = AiPolishStore.retryKeystoreDecrypt(this@LiteKeyboardActivity)
                                    val msg = if (ok) {
                                        "已重新解密并恢复原 API Key"
                                    } else {
                                        AiPolishStore.keyStoreWarning.value ?: "密钥库仍暂时不可用，请稍后重试"
                                    }
                                    showToast(msg, !ok)
                                },
                                availableModels = vm.aiFetchedModels.ifEmpty { aiConfig.cachedModels },
                                fetchingModels = vm.aiFetchingModels,
                                modelsFetchStatus = vm.aiModelsFetchStatus,
                                testing = vm.aiTestingConnection,
                                testStatus = vm.aiTestStatus,
                                initialExpandedSceneId = vm.aiSettingsInitialSceneId,
                                onFetchModels = { url, key ->
                                    vm.fetchAiModels(this@LiteKeyboardActivity, url, key)
                                },
                                onTestConnection = { draftCfg ->
                                    vm.testAiConnection(draftCfg)
                                },
                                onSave = { savedCfg ->
                                    val ok = AiPolishStore.save(this@LiteKeyboardActivity, savedCfg)
                                    if (ok) {
                                        vm.aiTestStatus = null
                                        vm.aiModelsFetchStatus = null
                                        vm.showAiSettingsScreen = false
                                        showToast("AI 配置已保存", false)
                                    } else {
                                        val warn = AiPolishStore.keyStoreWarning.value
                                            ?: "API Key 加密保存失败，请重试"
                                        showToast(warn, true)
                                    }
                                },
                                onBack = { vm.closeAiSettings() }
                            )
                        }

                        // 顶层悬浮：外部 AI App 接力等待条（全屏编辑/分屏小窗下均可见，一键读取剪贴板或重发）
                        PendingExternalAiRelayBanner(
                            relay = if (!vm.showAiSettingsScreen) vm.pendingExternalAiRelay else null,
                            onReadClipboard = {
                                val clip = readSystemClipboardText(toastIfEmpty = false)
                                vm.openExternalAiReturnFromClipboard(clip)
                            },
                            onRelaunch = {
                                vm.relaunchPendingExternalAiRelay(this@LiteKeyboardActivity)
                            },
                            onCancel = { vm.cancelPendingExternalAiRelay() },
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }

                    // ==================== 底部抽屉与确认对话框 ====================
                    LiteWorkspaceDialogsHost(
                        context = this@LiteKeyboardActivity,
                        vm = vm,
                        boardState = boardState,
                        patientState = patientState,
                        activePatient = activePatient,
                        activeDept = activeDept,
                        activeDisease = activeDisease,
                        departments = departments,
                        minimalMode = minimalMode,
                        unicodeMode = unicodeMode,
                        speedLevel = speedLevel,
                        asciiAltEnabled = asciiAltEnabled,
                        autoSwitchEncodingEnabled = autoSwitchEncodingEnabled,
                        effectiveDetectedOs = effectiveDetectedOs,
                        instantPasteEnabled = instantPasteEnabled,
                        singleLineSafeEnabled = singleLineSafeEnabled,
                        keyRollingEnabled = keyRollingEnabled,
                        phrases = phrases,
                        offlineOptions = offlineOptions,
                        outputProgress = outputProgress,
                        aiConfig = aiConfig,
                        onSelectUnicodeMode = { mode -> applyUnicodeMode(mode) },
                        onRememberWinPreferredMode = { mode ->
                            PcClipboardStore.setWinPreferredUnicodeMode(this@LiteKeyboardActivity, mode)
                            lastAutoAppliedOs = "WIN"
                        },
                        onChangeSpeed = { applySpeed(it) },
                        onToggleAutoSwitchEncoding = { applyAutoSwitchEncodingEnabled(it) },
                        onToggleInstantPaste = { applyInstantPasteEnabled(it) },
                        onToggleSingleLineSafe = { applySingleLineSafeEnabled(it) },
                        onMarkPcGuideCompleted = { markPcGuideCompleted() },
                        onOpenConnection = { openConnectionActivity() },
                        onSwitchToTab = { switchToTab(it) },
                        onCopyOfflineScriptSource = { copyOfflineScriptSource(it) },
                        onCopyClipboardItem = { copyItemToClipboard(it) },
                        onHandleInboxFill = { handleInboxFillAction(it) },
                        onSavePhrases = { savePhrases(it) },
                        onReadClipboardText = { readSystemClipboardText(toastIfEmpty = false) },
                        onOpenAiSettings = { vm.openAiSettings(aiConfig.cachedModels) },
                        onApplySharedToEditingBlock = { cleaned, append ->
                            vm.expandedBlockTarget?.let { (pid, bid) ->
                                vm.applyIncomingSharedTextToBlock(
                                    context = this@LiteKeyboardActivity,
                                    patientId = pid,
                                    blockId = bid,
                                    cleanedText = cleaned,
                                    append = append
                                )
                            }
                        },
                        onApplySharedToQuickInput = { cleaned ->
                            if (!minimalMode) {
                                applyMinimalMode(true, silent = true)
                            }
                            fillTextToInput(cleaned)
                            switchToTab(LiteTabs.INPUT)
                        },
                        onSaveSharedAsNewBlock = { cleaned ->
                            importSharedTextAsNewBlock(cleaned)
                            switchToTab(LiteTabs.INPUT)
                        },
                        onShowToast = showToast,
                        onFinishActivity = { finish() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingClipboardIntent(intent)
        handleIncomingSharedTextIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || !::vm.isInitialized) return
        if (vm.pruneExpiredExternalAiRelay()) return
        if (vm.pendingExternalAiRelay == null || vm.pendingExternalAiReturn != null) return
        externalAiClipboardCheckJob?.cancel()
        externalAiClipboardCheckJob = lifecycleScope.launch {
            // Android 10–15 仅在窗口真正获得焦点后允许读取剪贴板，稍延 140ms 确保焦点稳定
            delay(140L)
            if (!hasWindowFocus() || vm.pendingExternalAiRelay == null || vm.pendingExternalAiReturn != null) {
                return@launch
            }
            if (vm.pruneExpiredExternalAiRelay()) return@launch
            // 先读 primaryClipDescription 元数据去重，避免每次关闭弹窗都触发 Android 12–15 剪贴板读取提示
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@launch
            val desc = cm.primaryClipDescription ?: return@launch
            val hasText = desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
                desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
            if (!hasText) return@launch
            val ts = desc.timestamp
            if (ts > 0L && ts == lastCheckedClipTimestamp) {
                return@launch
            }
            if (ts == 0L && !leftForegroundSinceCheck) {
                return@launch
            }
            lastCheckedClipTimestamp = ts
            leftForegroundSinceCheck = false
            val clip = readSystemClipboardText(toastIfEmpty = false)
            if (clip.isNotBlank()) {
                vm.tryAutoDetectExternalAiClipboardReply(clip)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::vm.isInitialized) {
            vm.pruneExpiredExternalAiRelay()
        }
        KeyboardRuntime.refreshConnection()
        rememberedDevice = LiteConnectionMemory.load(this)
        rememberedDevice?.let { LiteConnectionMemory.applyToRouter(this, it) }
        KeyboardRuntime.addStateListener(phoneStateListener)
        PcClipboardStore.addListener(pcClipboardListener)
        syncStoreState()

        val board = BoardLink.get(this)
        if (board.isConnected()) {
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.ESP32_S3))
        }
        maybeSilentReconnectBoard()
    }

    override fun onPause() {
        super.onPause()
        leftForegroundSinceCheck = true
        PatientNotesStore.flushSync(this)
        ExternalAiRelayPersistence.flushSync()
        KeyboardRuntime.removeStateListener(phoneStateListener)
        PcClipboardStore.removeListener(pcClipboardListener)
    }

    override fun onDestroy() {
        silentReconnectJob?.cancel()
        externalAiClipboardCheckJob?.cancel()
        BoardLink.get(this).apply {
            removeConnectionListener(boardConnectionListener)
            removeDataListener(boardDataListener)
            removeErrorListener(boardErrorListener)
        }
        if (isFinishing) {
            PatientNotesStore.flushSync(this)
            ClinicalTemplateStore.flushSync()
            PcClipboardStore.flushSync()
            ExternalAiRelayPersistence.flushSync()
        }
        super.onDestroy()
    }

    private fun openConnectionActivity() {
        startActivity(Intent(this, LiteConnectionActivity::class.java))
    }

    private fun switchToTab(tab: Int) {
        if (tab != LiteTabs.SETTINGS || vm.selectedTab == LiteTabs.SETTINGS) {
            vm.settingsSubPage = null
        }
        vm.selectedTab = tab
        if (tab == LiteTabs.INBOX) {
            vm.lastSeenClipId = clipboardItems.firstOrNull()?.id ?: vm.lastSeenClipId
        }
    }

    private fun markPcGuideCompleted() {
        if (!pcGuideCompleted) {
            pcGuideCompleted = true
            PcClipboardStore.setPcGuideCompleted(this, true)
        }
    }

    private fun loadInitialPreferences() {
        val rawMode = prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK)
        unicodeMode = TypingEngine.sanitizeMode(rawMode)
        if (unicodeMode != rawMode) {
            prefs.edit().putInt(KEY_UNICODE_MODE, unicodeMode).apply()
        }
        speedLevel = prefs.getInt(KEY_SPEED_LEVEL, TypingEngine.DEFAULT_SPEED_LEVEL).coerceIn(1, 10)
        phrases = loadPhrases()
        if (vm.textValue.text.isEmpty()) {
            val savedDraft = PcClipboardStore.getMinimalDraft(this)
            if (savedDraft.isNotEmpty()) {
                vm.textValue = TextFieldValue(savedDraft, TextRange(savedDraft.length))
            }
        }
        rememberedDevice = LiteConnectionMemory.load(this)
        phoneHidState = KeyboardRuntime.snapshot()
        syncStoreState()
    }

    private fun syncStoreState() {
        minimalMode = PcClipboardStore.isMinimalModeEnabled(this)
        receiveEnabled = PcClipboardStore.isReceiveEnabled(this)
        autoCopyEnabled = PcClipboardStore.isAutoCopyEnabled(this)
        hideNotifPreview = PcClipboardStore.isNotifPreviewHidden(this)
        asciiAltEnabled = PcClipboardStore.isAsciiAltEnabled(this)
        autoSwitchEncodingEnabled = PcClipboardStore.isAutoSwitchEncodingEnabled(this)
        instantPasteEnabled = PcClipboardStore.isInstantPasteEnabled(this)
        singleLineSafeEnabled = PcClipboardStore.isSingleLineSafeEnabled(this)
        keyRollingEnabled = PcClipboardStore.isKeyRollingEnabled(this)
        themeMode = PcClipboardStore.getThemeMode(this)
        paletteId = PcClipboardStore.getPaletteId(this)
        dynamicColor = PcClipboardStore.isDynamicColorEnabled(this)
        pixelPetEnabled = PcClipboardStore.isPixelPetEnabled(this)
        pixelPetMotionMode = PcClipboardStore.getPixelPetMotionMode(this)
        pixelPetSkinId = PcClipboardStore.getPixelPetSkinId(this)
        pcGuideCompleted = PcClipboardStore.isPcGuideCompleted(this)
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

    private fun applyMinimalMode(enabled: Boolean, silent: Boolean = false) {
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
        if (!silent) {
            showToast(
                if (enabled) "已开启极简模式（单框快速输入，下次打开自动记住）"
                else "已切回临床分块模式（含患者档案与 .md 导出）",
                false
            )
        }
    }

    private fun applyUnicodeMode(mode: Int) {
        val safeMode = TypingEngine.sanitizeMode(mode)
        unicodeMode = safeMode
        prefs.edit().putInt(KEY_UNICODE_MODE, safeMode).apply()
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
            if (enabled) "已开启按电脑系统自动切换编码（Mac→通用钩子翻译，Win→GBK十进制）"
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
                if (unicodeMode == TypingEngine.MODE_HOOK) return
                applyUnicodeMode(TypingEngine.MODE_HOOK)
                LogStore.append(
                    LogChannel.PHONE_BOARD,
                    LogLevel.OK,
                    "已识别 macOS，自动切为通用 · 钩子翻译 (UMOD=4)"
                )
                showToast("已识别 macOS，自动切为通用 · 钩子翻译", false)
            }
            "WIN" -> {
                val winPref = PcClipboardStore.getWinPreferredUnicodeMode(this)
                val targetMode = if (
                    winPref == TypingEngine.MODE_HOOK &&
                    BoardLink.isConnected() &&
                    BoardLink.supportsHookMode() == false
                ) {
                    TypingEngine.MODE_GBK
                } else {
                    winPref
                }
                if (unicodeMode == targetMode) return
                applyUnicodeMode(targetMode)
                val label = if (targetMode == TypingEngine.MODE_HOOK) {
                    "通用 · 钩子翻译 (UMOD=4，沿用 Windows 钩子偏好)"
                } else {
                    "Windows · GBK（十进制） (UMOD=2)"
                }
                LogStore.append(
                    LogChannel.PHONE_BOARD,
                    LogLevel.OK,
                    "已识别 Windows，自动切为 $label"
                )
                showToast("已识别 Windows，自动切为 $label", false)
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

    private fun applyPixelPetEnabled(enabled: Boolean) {
        pixelPetEnabled = enabled
        PcClipboardStore.setPixelPetEnabled(this, enabled)
    }

    private fun applyPixelPetMotionMode(mode: Int) {
        val safe = PetMotionMode.fromCode(mode).code
        pixelPetMotionMode = safe
        PcClipboardStore.setPixelPetMotionMode(this, safe)
    }

    private fun applyPixelPetSkin(skinId: String) {
        val resolved = PetSkins.byId(skinId).id
        pixelPetSkinId = resolved
        PcClipboardStore.setPixelPetSkinId(this, resolved)
    }

    // ==================== 导出与日志 ====================

    private fun launchExportMarkdown(fileName: String, markdownContent: String) {
        val stagedPath = runCatching { stageExportPayload("md", markdownContent) }.getOrElse {
            showToast("准备导出缓存失败：${it.message}", true)
            return
        }
        vm.pendingExportMarkdownPath = stagedPath
        try {
            exportMarkdownLauncher.launch(fileName)
        } catch (e: Exception) {
            vm.pendingExportMarkdownPath = null
            runCatching { File(stagedPath).delete() }
            showToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    private fun launchExportRuntimeLog(reportText: String) {
        val stagedPath = runCatching { stageExportPayload("log", reportText) }.getOrElse {
            showToast("准备日志缓存失败：${it.message}", true)
            return
        }
        vm.pendingExportLogPath = stagedPath
        try {
            exportLogLauncher.launch(LogStore.suggestedLogFileName())
        } catch (e: Exception) {
            vm.pendingExportLogPath = null
            runCatching { File(stagedPath).delete() }
            showToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    private fun launchExportTemplateTree() {
        val stagedPath = runCatching {
            stageExportPayload("tpl", ClinicalTemplateStore.exportToJson())
        }.getOrElse {
            showToast("准备模板缓存失败：${it.message}", true)
            return
        }
        vm.pendingExportTemplatesPath = stagedPath
        try {
            exportTemplatesLauncher.launch(ClinicalTemplateStore.suggestedExportFileName())
        } catch (e: Exception) {
            vm.pendingExportTemplatesPath = null
            runCatching { File(stagedPath).delete() }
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
            TypingEngine.MODE_HOOK -> "通用·钩子翻译(F19/F20)"
            else -> "Windows·GBK(十进制)"
        }
        val headers = listOf(
            "应用版本" to versionName,
            "手机机型" to "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})",
            "手机↔硬件" to bleSummary,
            "硬件↔电脑" to usbSummary,
            "输入参数" to "$modeName · ${speedLevel}档 · AUTO_OS=${if (autoSwitchEncodingEnabled) 1 else 0} · OS=${board.detectedHostOs ?: board.pcHelperOs ?: "-"} · SINGLE_LINE=${if (singleLineSafeEnabled) 1 else 0} · KEY_ROLL=${if (keyRollingEnabled) 1 else 0} · ASCII_ALT=${if (asciiAltEnabled) 1 else 0}"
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
            keyRollingEnabled = keyRollingEnabled,
            instantPasteEnabled = instantPasteEnabled,
            singleLineSafeEnabled = singleLineSafeEnabled,
            fallbackDeviceName = rememberedDevice?.name,
            onNotConnected = { openConnectionActivity() },
            onToast = vm::emitToast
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

    private fun importSharedTextAsNewBlock(text: String) {
        if (text.isBlank()) return
        val patient = PatientNotesStore.activePatient(this)
        if (patient == null) {
            showToast("请先新建一位患者档案，再将手机 AI 内容存为信息块", true)
            vm.patientMetaSheetMode = PatientMetaMode.Create(switchToInputAfter = true)
            return
        }
        val timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val title = "来自手机AI $timeLabel"
        val stage = vm.selectedWorkspaceStage ?: RecordStage.ADMISSION
        PatientNotesStore.addBlock(
            context = this,
            patientId = patient.id,
            title = title,
            initialContent = text,
            stage = stage,
            sectionKey = SectionKeys.FREE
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

    private fun handleIncomingSharedTextIntent(intent: Intent?) {
        if (intent == null) return
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return
        if (intent.action != Intent.ACTION_SEND) return
        val mime = intent.type.orEmpty()
        if (!mime.startsWith("text/", ignoreCase = true)) return
        val shared = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        intent.removeExtra(Intent.EXTRA_TEXT)
        intent.action = Intent.ACTION_MAIN
        if (shared.isNotBlank()) {
            vm.receiveSharedTextFromExternalApp(shared)
        }
    }

    private fun handleIncomingClipboardIntent(intent: Intent?) {
        if (intent == null) return
        val clipId = intent.getLongExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_ID, -1L)
        val nonce = intent.getStringExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_NONCE)
        if (clipId > 0L) {
            intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_ID)
        }
        if (nonce != null) {
            intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_NONCE)
        }
        if (clipId <= 0L || !PcClipboardStore.isValidNotificationNonce(this, nonce)) return
        val text = PcClipboardStore.findById(clipId)?.text
        if (text.isNullOrEmpty()) return
        val ok = PcClipboardStore.copyToSystemClipboard(this, text)
        showToast(
            if (ok) "已复制到手机剪贴板（${text.length} 字）" else "写入剪贴板失败，请在收件箱点复制",
            false
        )
        syncStoreState()
    }

    private fun applyHideNotifPreviewEnabled(hidden: Boolean) {
        hideNotifPreview = hidden
        PcClipboardStore.setNotifPreviewHidden(this, hidden)
        showToast(
            if (hidden) "已隐藏后台剪贴板通知正文预览" else "已开启后台剪贴板通知正文预览",
            false
        )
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
