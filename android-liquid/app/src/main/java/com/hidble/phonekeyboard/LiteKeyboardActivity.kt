package com.hidble.phonekeyboard

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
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
import com.hidble.phonekeyboard.ui.expressive.AirkeyDevlogDigests
import com.hidble.phonekeyboard.ui.expressive.AirkeyExpressiveTheme
import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import com.hidble.phonekeyboard.ui.expressive.BlockWorkspaceScreen
import com.hidble.phonekeyboard.ui.expressive.ExpandedBlockEditorScreen
import com.hidble.phonekeyboard.ui.expressive.ExpressiveAccents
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
import com.hidble.phonekeyboard.ui.liquid.components.FloatingStatusMiniCapsule
import com.hidble.phonekeyboard.ui.liquid.components.LiquidGlassCapsuleDock
import com.hidble.phonekeyboard.ui.liquid.components.LocalSharedTopBarHost
import com.hidble.phonekeyboard.ui.liquid.components.SharedBackdropTopBarOverlay
import com.hidble.phonekeyboard.ui.liquid.components.SharedTopBarHost
import com.hidble.phonekeyboard.ui.liquid.components.shouldShowFloatingStatusMiniCapsule
import com.hidble.phonekeyboard.ui.liquid.foundation.AirkeyTextSize
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassLook
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidPrefs
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidRenderingPolicy
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalAppBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalAppWindowHeight
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScrollInProgress
import com.hidble.phonekeyboard.ui.liquid.foundation.airkeyLayerBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.isOpticalGlassSupported
import com.hidble.phonekeyboard.ui.liquid.foundation.isRenderEffectBlurSupported
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberGlassLuminance
import com.hidble.phonekeyboard.ui.liquid.theme.AirkeyLiquidTheme
import com.hidble.phonekeyboard.ui.pet.PetMotionMode
import com.hidble.phonekeyboard.ui.pet.PetSignalSnapshot
import com.hidble.phonekeyboard.ui.pet.PetSkins
import com.hidble.phonekeyboard.ui.pet.PixelPetDockOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LiteKeyboardActivity : ComponentActivity() {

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

    private val safCoordinator = SafStorageCoordinator(
        activity = this,
        vmProvider = { vm },
        onToast = showToast
    )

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
    private var liquidGlassEnabled by mutableStateOf(true)
    private var liquidGlassTint by mutableFloatStateOf(LiquidGlassLook.DEFAULT)
    private var performanceMode by mutableStateOf(false)
    private var chromaticAberrationEnabled by mutableStateOf(true)
    private var textSize by mutableStateOf(AirkeyTextSize.DEFAULT)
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
                            if (event.mode == TypingEngine.MODE_HOOK) {
                                vm.hookFallbackConfirmedThisSession = true
                            } else {
                                vm.hookFallbackConfirmedThisSession = false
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
                boardState.usbMounted,
                boardState.pcPasteReady,
                instantPasteEnabled,
                boardState.supportsHookMode,
                phoneHidState.connected
            ) {
                val anyConnected = boardState.connected || phoneHidState.connected
                if (!anyConnected || (boardState.connected && boardState.usbMounted == false)) {
                    lastAutoAppliedOs = null
                    macUnsupportedHintShown = false
                    vm.hookFallbackConfirmedThisSession = false
                    return@LaunchedEffect
                }
                // Windows（或未知主机）只要双向剪贴板助手已在线，顺手把底层纯键盘编码稳回 Windows GBK：
                // 平时走 0.2s 秒贴不受影响，一旦关掉助手或换插未装脚本的医院裸机，立刻无缝退回 GBK 不乱码。
                if (boardState.connected &&
                    boardState.pcPasteReady &&
                    effectiveDetectedOs != "MAC" &&
                    TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK
                ) {
                    vm.hookFallbackConfirmedThisSession = false
                    applyUnicodeMode(TypingEngine.MODE_GBK)
                    LogStore.append(
                        LogChannel.PHONE_BOARD,
                        LogLevel.INFO,
                        "检测到剪贴板助手在线，已自动将底层备用编码保底为 Windows · GBK"
                    )
                }
                if (effectiveDetectedOs == null) return@LaunchedEffect
                if (!autoSwitchEncodingEnabled) return@LaunchedEffect
                if (lastAutoAppliedOs == effectiveDetectedOs) return@LaunchedEffect
                if (effectiveDetectedOs == "MAC") {
                    // 给低 MTU 能力帧与 Mac 剪贴板助手首次心跳留出 900ms 抵达窗口：
                    // 若 Mac 剪贴板助手已在线则优先走 0.2s 秒贴，不再强切到兜底钩子模式（换回 Windows 时也天然保持 GBK）。
                    if (boardState.connected && !boardState.pcPasteReady) {
                        delay(900L)
                    }
                    if (boardState.connected && boardState.pcPasteReady && instantPasteEnabled) {
                        lastAutoAppliedOs = "MAC"
                        vm.hookFallbackConfirmedThisSession = false
                        LogStore.append(
                            LogChannel.PHONE_BOARD,
                            LogLevel.OK,
                            "已识别 macOS 且双向剪贴板助手在线，保持瞬发粘贴通道（免切兜底钩子）"
                        )
                        return@LaunchedEffect
                    }
                    if (boardState.connected && boardState.supportsHookMode != true) {
                        if (!macUnsupportedHintShown) {
                            macUnsupportedHintShown = true
                            LogStore.append(
                                LogChannel.PHONE_BOARD,
                                LogLevel.WARN,
                                "已识别 macOS，但当前开发板固件较旧不支持 UMOD:4 钩子翻译，已跳过自动切码"
                            )
                            showToast("已识别 macOS，当前开发板固件较旧暂不支持钩子翻译，建议更新固件", true)
                        }
                        return@LaunchedEffect
                    }
                }
                lastAutoAppliedOs = effectiveDetectedOs
                vm.hookFallbackConfirmedThisSession = false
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

            LaunchedEffect(liquidGlassTint) {
                LiquidGlassLook.tint = liquidGlassTint
            }

            // 后台静默预热离线开发摘要 JSON，彻底消除设置页首次点开「开发摘要」的主线程 I/O 卡顿
            LaunchedEffect(Unit) {
                delay(700L)
                withContext(Dispatchers.IO) {
                    AirkeyDevlogDigests.entries.size
                }
            }

            val rxProgress by PcClipboardStore.receiveProgress.collectAsStateWithLifecycle()
            val activeBatch by PcClipboardStore.activeBatch.collectAsStateWithLifecycle()
            val renderingPolicy = if (performanceMode) {
                LiquidRenderingPolicy.Performance
            } else {
                LiquidRenderingPolicy.Normal
            }

            AirkeyLiquidTheme(
                themeMode = themeMode,
                paletteId = paletteId,
                dynamicColor = dynamicColor,
                liquidGlassEnabled = liquidGlassEnabled,
                renderingPolicy = renderingPolicy,
                chromaticAberration = chromaticAberrationEnabled,
                textSize = textSize
            ) {
                val effectiveGlass = liquidGlassEnabled && renderingPolicy.liveGlass
                val needsBackdropCapture = effectiveGlass && isRenderEffectBlurSupported()
                val appBackdrop = rememberAirkeyBackdrop(MaterialTheme.colorScheme.background)
                val appWindowHeightPx = LocalWindowInfo.current.containerSize.height
                val topBarHost = remember { SharedTopBarHost() }
                val scrollInProgressState = remember { mutableStateOf(false) }

                // 底部浮层（悬浮迷你状态胶囊 + 液态胶囊底栏）共享同一份 5×5 GPU 亮度采样，且滚动期间自动避让
                val sharedBottomRecordLayer = rememberGraphicsLayer()
                val sharedBottomLuminance = rememberGlassLuminance(
                    source = sharedBottomRecordLayer,
                    enabled = effectiveGlass && isOpticalGlassSupported(),
                    isScrollInProgress = { scrollInProgressState.value }
                )

                val miniCapsuleVisible = !imeVisible && !hasFullscreenOverlay &&
                    shouldShowFloatingStatusMiniCapsule(
                        selectedTab = vm.selectedTab,
                        outputProgress = outputProgress,
                        rxProgress = rxProgress,
                        activeBatch = activeBatch
                    )

                val activeTopBarKey = when {
                    vm.showAiSettingsScreen -> "overlay_ai"
                    vm.showRuntimeLogScreen -> "overlay_log"
                    vm.showMinimalFullscreenEditor -> null
                    vm.templatePickerMode != null -> "overlay_templates"
                    expandedPair != null -> null
                    inspectingPatient != null -> "overlay_patient_detail"
                    vm.selectedTab == LiteTabs.INPUT -> if (minimalMode) "tab_input_min" else "tab_input_blocks"
                    vm.selectedTab == LiteTabs.PATIENTS -> "tab_patients"
                    vm.selectedTab == LiteTabs.INBOX -> "tab_inbox"
                    else -> "tab_settings_${vm.settingsSubPage?.name ?: "home"}"
                }

                CompositionLocalProvider(
                    LocalAppBackdrop provides if (needsBackdropCapture) appBackdrop else null,
                    LocalAppWindowHeight provides appWindowHeightPx,
                    LocalSharedTopBarHost provides topBarHost,
                    LocalScrollInProgress provides scrollInProgressState
                ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val isWideScreen = maxWidth >= 680.dp
                        val showWideRail = isWideScreen && !hasFullscreenOverlay
                        val dockBottomPadding = PaddingValues(
                            bottom = when {
                                imeVisible -> 12.dp
                                showWideRail && miniCapsuleVisible -> 86.dp
                                showWideRail -> 20.dp
                                miniCapsuleVisible -> 162.dp
                                pixelPetEnabled -> 118.dp
                                else -> 98.dp
                            }
                        )
                        var pillWidthPx by remember { mutableIntStateOf(0) }
                        var pillTopFromBottomPx by remember { mutableIntStateOf(0) }

                        Row(Modifier.fillMaxSize()) {
                            if (showWideRail) {
                                val railTabs = remember(minimalMode) {
                                    if (minimalMode) {
                                        listOf(
                                            Triple(LiteTabs.INPUT, "输入", AirkeyIcons.Keyboard),
                                            Triple(LiteTabs.INBOX, "收件箱", AirkeyIcons.Inbox),
                                            Triple(LiteTabs.SETTINGS, "设置", AirkeyIcons.Settings)
                                        )
                                    } else {
                                        listOf(
                                            Triple(LiteTabs.INPUT, "输入", AirkeyIcons.Keyboard),
                                            Triple(LiteTabs.PATIENTS, "患者", AirkeyIcons.FolderShared),
                                            Triple(LiteTabs.INBOX, "收件箱", AirkeyIcons.Inbox),
                                            Triple(LiteTabs.SETTINGS, "设置", AirkeyIcons.Settings)
                                        )
                                    }
                                }
                                NavigationRail(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .statusBarsPadding()
                                        .navigationBarsPadding(),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Spacer(Modifier.height(14.dp))
                                    railTabs.forEach { (tabId, label, icon) ->
                                        val isSelected = vm.selectedTab == tabId
                                        NavigationRailItem(
                                            selected = isSelected,
                                            onClick = { switchToTab(tabId) },
                                            icon = {
                                                Box {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = label,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    if (tabId == LiteTabs.INBOX && hasUnreadInbox && !isSelected) {
                                                        Box(
                                                            Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(ExpressiveAccents.Danger)
                                                                .border(
                                                                    1.5.dp,
                                                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                                                    CircleShape
                                                                )
                                                        )
                                                    }
                                                }
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                        // 第一层（全屏唯一离屏 Backdrop 录制源；关闭玻璃或性能模式下彻底卸载 0 FBO）
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (needsBackdropCapture) {
                                        Modifier.airkeyLayerBackdrop(appBackdrop)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                        AnimatedContent(
                            targetState = vm.selectedTab,
                            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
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
                                        instantPasteEnabled = instantPasteEnabled,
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
                                        onOpenAiSettings = { sceneId -> vm.openAiSettings(aiConfig.cachedModels, sceneId) },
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
                                        onFillLatestClip = {
                                            latestClip?.let { clip ->
                                                if (clip.isImage) {
                                                    vm.pendingVisionIntakeTarget = null
                                                    vm.pendingVisionAiRelayImages = listOf(clip)
                                                } else {
                                                    fillTextToInput(clip.text)
                                                }
                                            }
                                        },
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
                                        instantPasteEnabled = instantPasteEnabled,
                                        outputProgress = outputProgress,
                                        statusBanner = banner,
                                        aiConfigured = aiDefaultReady,
                                        externalAiRelayTag = externalAiTag,
                                        aiBatchBusyTag = scopedBusyTag,
                                        aiBatchErrorTag = scopedErrTag,
                                        aiBatchErrorMessage = scopedErrMsg,
                                        canUndoBatchTag = scopedUndoTag,
                                        admissionAttachedImages = activePatient?.let { vm.admissionAttachedImages[it.id].orEmpty() }.orEmpty(),
                                        dailyAttachedImagesByGroup = vm.dailyCourseAttachedImages,
                                        dailyVoiceDraftsByGroup = vm.dailyCourseDrafts,
                                        bottomPadding = dockBottomPadding,
                                        onSelectStage = {
                                            vm.selectedWorkspaceStage = it
                                            vm.expandedCourseGroupId = null
                                        },
                                        onUpdateAdmissionCapture = { pid, raw ->
                                            PatientNotesStore.updateAdmissionRawCapture(this@LiteKeyboardActivity, pid, raw)
                                        },
                                        onUpdateDailyVoiceDraft = { gid, raw ->
                                            vm.updateDailyCourseDraft(gid, raw)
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
                                        onOpenAdmissionInboxOrVision = {
                                            activePatient?.let { p ->
                                                vm.clinicalIntakeStagedImages = vm.admissionAttachedImages[p.id].orEmpty()
                                                vm.clinicalInboxPickerTarget = ClinicalIntakeTarget(
                                                    patientId = p.id,
                                                    targetKind = "admission_capture",
                                                    label = "入院统一语音采集"
                                                )
                                            }
                                        },
                                        onRemoveAdmissionAttachedImage = { imgId ->
                                            activePatient?.let { p -> vm.removeAdmissionAttachment(p.id, imgId) }
                                        },
                                        onRemoveDailyAttachedImage = { gid, imgId ->
                                            vm.removeDailyCourseAttachment(gid, imgId)
                                        },
                                        onQuickProceedToFirstCourse = {
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            if (latestPatient != null && activeDept != null && activeDisease != null) {
                                                quickProceedToFirstCourse(latestPatient, activeDept.name, activeDisease)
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
                                        onTriggerDailyCourseAiSplit = { grp, rawText ->
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            if (latestPatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestDailyCourseAiSplit(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = latestPatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    group = grp,
                                                    rawCapture = rawText
                                                )
                                            }
                                        },
                                        onTriggerDailyCourseExternalAi = { grp, rawText ->
                                            val latestPatient = activePatient?.let { cur ->
                                                PatientNotesStore.state.value.patients.firstOrNull { it.id == cur.id } ?: cur
                                            }
                                            if (latestPatient != null && activeDept != null && activeDisease != null) {
                                                vm.requestDailyCourseAiSplit(
                                                    context = this@LiteKeyboardActivity,
                                                    patient = latestPatient,
                                                    deptDiseaseLabel = "${activeDept.name} · ${activeDisease.name}",
                                                    group = grp,
                                                    rawCapture = rawText,
                                                    forceExternalPicker = true
                                                )
                                            }
                                        },
                                        onOpenCourseLabsIntake = { grp ->
                                            activePatient?.let { p ->
                                                openCourseLabsIntakePicker(p.id, grp)
                                            }
                                        },
                                        onCancelBatchAi = { vm.cancelBatchAi() },
                                        onUndoBatchAi = { vm.undoBatchAi(this@LiteKeyboardActivity) },
                                        onDismissBatchAiError = { vm.dismissBatchAiError() },
                                        onOpenAiSettings = { sceneId -> vm.openAiSettings(aiConfig.cachedModels, sceneId) },
                                        onToggleCourseExpand = { gid ->
                                            vm.expandedCourseGroupId = if (vm.expandedCourseGroupId == gid) null else gid
                                        },
                                        onToggleCourseSortOrder = {
                                            vm.courseSortAscending = !vm.courseSortAscending
                                        },
                                        onAddDatedRecord = { st -> vm.addDatedRecordStage = st },
                                        onQuickAddTodayDailyCourse = {
                                            activePatient?.let { p ->
                                                if (activeDisease != null) {
                                                    quickCreateTodayDailyCourse(p, activeDisease)
                                                }
                                            }
                                        },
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
                                        onSendCourseGroup = { grp -> activePatient?.let { p -> sendCourseGroupToPc(p.id, grp) } },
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
                                        onOpenPatientDetail = {
                                            activePatient?.let { vm.inspectingPatientId = it.id }
                                        },
                                        onOpenCareLevelSheet = {
                                            activePatient?.let { vm.careLevelQuickSheetPatientId = it.id }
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
                                                    defaultStage = vm.selectedWorkspaceStage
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
                                        onSendSingleBlock = { block -> activePatient?.let { p -> sendBlockToPc(p.id, block) } },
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
                                        showFirstUsePcGuide = showFirstUsePcGuide,
                                        detectedHostOs = effectiveDetectedOs,
                                        onOpenPcGuide = {
                                            vm.offlineDeployInitialOptionId = null
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onDismissPcGuide = { markPcGuideCompleted() },
                                        onRegisterDraftFlusher = vm::registerDraftFlusher,
                                        onUnregisterDraftFlusher = vm::unregisterDraftFlusher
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
                                    onOpenCareLevelSheet = { patient -> vm.careLevelQuickSheetPatientId = patient.id },
                                    onQuickAddDailyCourse = { patient ->
                                        PatientNotesStore.selectPatient(this@LiteKeyboardActivity, patient.id)
                                        val dis = ClinicalTemplateStore.findDisease(patient.departmentId, patient.diseaseId)
                                        quickCreateTodayDailyCourse(patient, dis)
                                        switchToTab(LiteTabs.INPUT)
                                    },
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
                                    onStartVisionAiRelay = { imgs ->
                                        if (imgs.isNotEmpty()) {
                                            vm.pendingVisionAiRelayImages = imgs
                                        }
                                    },
                                    onExportImagesToGallery = { imgs, onProgress, onDone ->
                                        exportInboxImagesToGalleryBatch(imgs, onProgress, onDone)
                                    },
                                    onExportImagesToZip = { imgs, onProgress, onDone ->
                                        safCoordinator.launchExportImagesZip(imgs, onProgress, onDone)
                                    },
                                    onExportSingleBatchZip = { sec, includeTexts, onProgress, onDone ->
                                        safCoordinator.launchExportSingleBatchZip(sec, includeTexts, onProgress, onDone)
                                    },
                                    onExportBatchesMasterZip = { secs, includeTexts, onProgress, onDone ->
                                        safCoordinator.launchExportBatchesMasterZip(secs, includeTexts, onProgress, onDone)
                                    },
                                    onExportBatchesToDirectory = { secs, includeTexts, onProgress, onDone ->
                                        safCoordinator.launchExportBatchesToDirectory(secs, includeTexts, onProgress, onDone)
                                    },
                                    onShowMessage = { msg -> showToast(msg, false) },
                                    onShareImages = { imgs ->
                                        shareInboxImagesBatch(imgs)
                                    },
                                    onCopyMergedText = { merged ->
                                        copyPlainText(merged, "合并剪贴板文字")
                                    },
                                    onFillMergedText = { merged ->
                                        handleMergedInboxTextFill(merged)
                                    },
                                    onDeleteItem = {
                                        PcClipboardStore.deleteItem(this@LiteKeyboardActivity, it.id)
                                        showToast("已删除记录", false)
                                    },
                                    onDeleteItems = { chosen ->
                                        val removed = PcClipboardStore.deleteItems(
                                            this@LiteKeyboardActivity,
                                            chosen.map { it.id }
                                        )
                                        if (removed > 0) {
                                            showToast("已删除 $removed 条记录", false)
                                        }
                                    },
                                    onCleanOlderImages = { days ->
                                        val removed = PcClipboardStore.deleteImagesOlderThan(
                                            this@LiteKeyboardActivity,
                                            days
                                        )
                                        if (removed > 0) {
                                            showToast("已清理 $removed 张 ${days} 天前的旧图片", false)
                                        } else {
                                            showToast("近 ${days} 天内没有更早的旧图片", false)
                                        }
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
                                        liquidGlassEnabled = liquidGlassEnabled,
                                        liquidGlassTint = liquidGlassTint,
                                        performanceMode = performanceMode,
                                        chromaticAberrationEnabled = chromaticAberrationEnabled,
                                        textSize = textSize,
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
                                            if (mode == TypingEngine.MODE_GBK) {
                                                vm.hookFallbackConfirmedThisSession = false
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
                                            vm.offlineDeployInitialOptionId = null
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onOpenClipboardScript = {
                                            vm.offlineDeployInitialOptionId = if (effectiveDetectedOs == "MAC") "mac" else "win"
                                            vm.showOfflineDeploySheet = true
                                        },
                                        onSelectThemeMode = { applyThemeMode(it) },
                                        onToggleDynamicColor = { applyDynamicColor(it) },
                                        onSelectPalette = { applyPalette(it) },
                                        onToggleLiquidGlass = { applyLiquidGlassEnabled(it) },
                                        onChangeLiquidGlassTint = { applyLiquidGlassTint(it) },
                                        onTogglePerformanceMode = { applyPerformanceMode(it) },
                                        onToggleChromaticAberration = { applyChromaticAberration(it) },
                                        onSelectTextSize = { applyTextSize(it) },
                                        onTogglePixelPet = { applyPixelPetEnabled(it) },
                                        onSelectPixelPetMotionMode = { applyPixelPetMotionMode(it) },
                                        onSelectPixelPetSkin = { applyPixelPetSkin(it) },
                                        onOpenDevlogDigest = { vm.showDevlogDigestSheet = true }
                                    )
                                }
                            }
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
                                onSendBlock = { block -> sendBlockToPc(inspectingPatient.id, block) },
                                onSendCourseGroup = { grp -> sendCourseGroupToPc(inspectingPatient.id, grp) },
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
                            val siblingBlocks = remember(expPatient.blocks, expBlock.id, expBlock.stage, expBlock.courseGroupId) {
                                if (expBlock.stage.isDatedMultiRecord && expBlock.courseGroupId.isNotBlank()) {
                                    expPatient.blocks.filter {
                                        it.stage == expBlock.stage && it.courseGroupId == expBlock.courseGroupId
                                    }
                                } else {
                                    expPatient.blocks.filter { it.stage == expBlock.stage }
                                }
                            }
                            val curSiblingIdx = siblingBlocks.indexOfFirst { it.id == expBlock.id }
                            val prevSibling = siblingBlocks.getOrNull(curSiblingIdx - 1)
                            val nextSibling = siblingBlocks.getOrNull(curSiblingIdx + 1)
                            val posLabel = if (curSiblingIdx >= 0 && siblingBlocks.size > 1) {
                                "${curSiblingIdx + 1} / ${siblingBlocks.size}"
                            } else null

                            ExpandedBlockEditorScreen(
                                patientId = expPatient.id,
                                patientTitle = expPatient.displayTitle,
                                deptDiseaseLabel = deptDisLabel,
                                block = expBlock,
                                hasAdmissionContext = ctxPresence.hasAdmission,
                                hasPrelimDxContext = ctxPresence.hasPrelimDx,
                                hasFirstCourseContext = ctxPresence.hasFirstCourse,
                                hasSameGroupContext = ctxPresence.hasSameGroup,
                                hasAllCoursesContext = ctxPresence.hasAllCourses,
                                hasRecentCoursesContext = ctxPresence.hasRecentCourses,
                                hasDischargeRecordContext = ctxPresence.hasDischargeRecord,
                                hasDischargeCourseContext = ctxPresence.hasDischargeCourse,
                                quickImportLabel = ctxPresence.quickImportLabel,
                                quickImportText = ctxPresence.quickImportText,
                                onQuickImportMissing = {
                                    showToast("尚未在入院或首次病程中录入对应内容，请先完善后再导入", false)
                                },
                                prevBlockTitle = prevSibling?.title,
                                nextBlockTitle = nextSibling?.title,
                                blockPositionLabel = posLabel,
                                onNavigatePrev = prevSibling?.let { target ->
                                    {
                                        PatientNotesStore.flushAsync(this@LiteKeyboardActivity)
                                        vm.dismissAiPolishError()
                                        vm.preAiBackup = null
                                        vm.expandedBlockTarget = expPatient.id to target.id
                                    }
                                },
                                onNavigateNext = nextSibling?.let { target ->
                                    {
                                        PatientNotesStore.flushAsync(this@LiteKeyboardActivity)
                                        vm.dismissAiPolishError()
                                        vm.preAiBackup = null
                                        vm.expandedBlockTarget = expPatient.id to target.id
                                    }
                                },
                                autoAdvanceAfterSend = vm.autoAdvanceAfterBlockSend,
                                onToggleAutoAdvance = if (siblingBlocks.size > 1) {
                                    {
                                        val next = !vm.autoAdvanceAfterBlockSend
                                        vm.autoAdvanceAfterBlockSend = next
                                        showToast(
                                            if (next) "已开启连发：发完本块自动切到下一已填块" else "已关闭自动连发",
                                            false
                                        )
                                    }
                                } else null,
                                onOpenInboxOrVision = {
                                    vm.clinicalIntakeStagedImages = vm.blockAttachedImages["${expPatient.id}:${expBlock.id}"].orEmpty()
                                    vm.clinicalInboxPickerTarget = ClinicalIntakeTarget(
                                        patientId = expPatient.id,
                                        targetKind = "block",
                                        blockId = expBlock.id,
                                        courseGroupId = expBlock.courseGroupId,
                                        label = expBlock.title
                                    )
                                },
                                attachedImages = vm.blockAttachedImages["${expPatient.id}:${expBlock.id}"].orEmpty(),
                                onRemoveAttachedImage = { imgId ->
                                    vm.removeBlockAttachment(expPatient.id, expBlock.id, imgId)
                                },
                                isMacHost = effectiveDetectedOs == "MAC",
                                phrases = phrases,
                                outputProgress = outputProgress,
                                aiConfigured = aiDefaultReady,
                                externalAiRelayTag = externalAiTag,
                                aiPolishing = vm.aiPolishing,
                                aiError = vm.blockAiError(expPatient.id, expBlock.id),
                                canUndoAiPolish = vm.preAiBackup?.first == (expPatient.id to expBlock.id),
                                externalSyncEvent = vm.blockExternalSyncEvent,
                                onRegisterDraftFlusher = vm::registerDraftFlusher,
                                onUnregisterDraftFlusher = vm::unregisterDraftFlusher,
                                onUpdateContent = { pid, bid, nextText ->
                                    vm.onManualBlockContentEdited(pid, bid)
                                    PatientNotesStore.updateBlock(
                                        context = this@LiteKeyboardActivity,
                                        patientId = pid,
                                        blockId = bid,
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
                                        structuredFindingsContext = aiPayload.structuredFindingsContext,
                                        hasDischargeCourse = aiPayload.hasDischargeCourse,
                                        courseTitle = latestBlock.courseTitle,
                                        careLevel = aiPayload.careLevel,
                                        attachedImages = vm.blockAttachedImages["${latestPatient.id}:${latestBlock.id}"].orEmpty()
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
                                        structuredFindingsContext = aiPayload.structuredFindingsContext,
                                        hasDischargeCourse = aiPayload.hasDischargeCourse,
                                        courseTitle = latestBlock.courseTitle,
                                        careLevel = aiPayload.careLevel,
                                        forceExternalPicker = true,
                                        attachedImages = vm.blockAttachedImages["${latestPatient.id}:${latestBlock.id}"].orEmpty()
                                    )
                                },
                                onCancelAiPolish = { vm.cancelAiPolish() },
                                onUndoAiPolish = { vm.undoAiPolish(this@LiteKeyboardActivity) },
                                onOpenAiSettings = { sceneId -> vm.openAiSettings(aiConfig.cachedModels, sceneId) },
                                onDismissAiError = { vm.dismissAiPolishError() },
                                onReadClipboard = { readSystemClipboardText(toastIfEmpty = true) },
                                onCopyBlock = { txt -> copyPlainText(txt, expBlock.title) },
                                onSendThisBlock = { txt ->
                                    startOutputWithText(
                                        rawText = txt,
                                        taskTitle = "发送「${expBlock.title}」",
                                        sentTrackPatientId = expPatient.id,
                                        sentTrackBlockIds = listOf(expBlock.id)
                                    )
                                },
                                onSendQuickKey = { key, label -> sendQuickControlKey(key, label) },
                                onSendQuickMod = { combo, label -> sendQuickModCombo(combo, label) },
                                onLongPressPhrase = { idx -> vm.phraseEditorIndex = idx },
                                onAddPhrase = { vm.phraseEditorIndex = -1 },
                                onTogglePause = { vm.outputController.togglePauseOutput() },
                                onEmergencyStop = { vm.outputController.stopOutput("已急停，所有按键已松开") },
                                onClose = {
                                    PatientNotesStore.flushAsync(this@LiteKeyboardActivity)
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
                                defaultStage = vm.selectedWorkspaceStage,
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

                        // 结束第一层内容与全屏叠加容器（紧接其后放置严格兄弟节点：共享毛玻璃顶栏、悬浮迷你胶囊+液态底栏、像素宠物）
                        }

                        // 第二层 A（严格兄弟节点）：单次离屏捕获共享毛玻璃顶栏（复用 appBackdrop，0 额外 FBO）
                        SharedBackdropTopBarOverlay(
                            host = topBarHost,
                            activeKey = activeTopBarKey,
                            backdrop = if (needsBackdropCapture) appBackdrop else null,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )

                        // 顶层悬浮：外部 AI App 接力等待条（位于共享顶栏上方，不被模糊遮挡）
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

                        // 第二层 B（严格兄弟节点）：悬浮迷你状态胶囊 + 三层液态滑动胶囊底栏（共享同一份亮度采样）
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !imeVisible && !hasFullscreenOverlay,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FloatingStatusMiniCapsule(
                                    selectedTab = vm.selectedTab,
                                    outputProgress = outputProgress,
                                    rxProgress = rxProgress,
                                    activeBatch = activeBatch,
                                    backdrop = if (needsBackdropCapture) appBackdrop else null,
                                    sharedLuminance = sharedBottomLuminance,
                                    onJumpToInput = { switchToTab(LiteTabs.INPUT) },
                                    onJumpToInbox = { switchToTab(LiteTabs.INBOX) },
                                    onTogglePauseOutput = { vm.outputController.togglePauseOutput() },
                                    onEmergencyStopOutput = { vm.outputController.stopOutput("已急停，所有按键已松开") },
                                    onAdvanceBatch = {
                                        val (next, advanced) = PcClipboardStore.advanceToNextBatch(this@LiteKeyboardActivity)
                                        if (advanced) {
                                            showToast("已切至下一位：${next.label}", false)
                                        }
                                    }
                                )

                                if (!showWideRail) {
                                    LiquidGlassCapsuleDock(
                                        selectedTab = vm.selectedTab,
                                        minimalMode = minimalMode,
                                        hasUnreadInbox = hasUnreadInbox,
                                        backdrop = if (needsBackdropCapture) appBackdrop else null,
                                        sharedLuminance = sharedBottomLuminance,
                                        sharedRecordLayer = sharedBottomRecordLayer,
                                        applyNavigationBarsPadding = false,
                                        onSelectTab = { switchToTab(it) },
                                        onPillMetricsChanged = { w, topFromBottom ->
                                            pillWidthPx = w
                                            pillTopFromBottomPx = topFromBottom
                                        }
                                    )
                                } else if (miniCapsuleVisible) {
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }

                        // 底部药丸上沿像素宠物（位于 appBackdrop 外部顶层；宽屏侧边栏或迷你胶囊展示时自动避让）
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
                            visible = !imeVisible && !hasFullscreenOverlay && !miniCapsuleVisible && !showWideRail,
                            pausedByOverlay = vm.hasActiveModalOverlay,
                            motionMode = PetMotionMode.fromCode(pixelPetMotionMode),
                            skin = PetSkins.byId(pixelPetSkinId),
                            signals = petSignals,
                            pillWidthPx = pillWidthPx,
                            pillTopFromBottomPx = pillTopFromBottomPx
                        )
                            }
                        }
                    }

                    // ==================== 底部抽屉与确认对话框 ====================
                    LiteWorkspaceDialogsHost(
                        context = this@LiteKeyboardActivity,
                        vm = vm,
                        boardState = boardState,
                        phoneHidConnected = phoneHidState.connected,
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
                        onSelectUnicodeMode = { mode ->
                            if (mode == TypingEngine.MODE_GBK) {
                                vm.hookFallbackConfirmedThisSession = false
                            }
                            applyUnicodeMode(mode)
                        },
                        onRememberWinPreferredMode = { mode ->
                            if (mode == TypingEngine.MODE_GBK) {
                                PcClipboardStore.setWinPreferredUnicodeMode(this@LiteKeyboardActivity, TypingEngine.MODE_GBK)
                                vm.hookFallbackConfirmedThisSession = false
                                lastAutoAppliedOs = "WIN"
                            }
                        },
                        onSwitchToGbkAndSend = { rawText, taskTitle, trackPid, trackBids ->
                            vm.pendingHookFallbackSend = null
                            vm.hookFallbackConfirmedThisSession = false
                            PcClipboardStore.setWinPreferredUnicodeMode(this@LiteKeyboardActivity, TypingEngine.MODE_GBK)
                            applyUnicodeMode(TypingEngine.MODE_GBK)
                            startOutputWithText(rawText, taskTitle, bypassHookGuard = true, sentTrackPatientId = trackPid, sentTrackBlockIds = trackBids)
                        },
                        onConfirmHookFallbackSend = { rawText, taskTitle, trackPid, trackBids ->
                            vm.pendingHookFallbackSend = null
                            vm.hookFallbackConfirmedThisSession = true
                            startOutputWithText(rawText, taskTitle, bypassHookGuard = true, sentTrackPatientId = trackPid, sentTrackBlockIds = trackBids)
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
                        onSaveInboxImageToGallery = { saveInboxImageToGallery(it) },
                        onShareInboxImage = { shareInboxImage(it) },
                        onSendVisionTextToPc = { txt ->
                            vm.onManualQuickTextChange(TextFieldValue(txt, TextRange(txt.length)))
                            switchToTab(LiteTabs.INPUT)
                            startOutputWithText(txt, "发送识图提取结果")
                        },
                        inboxItems = clipboardItems,
                        onTakePhotoForClinicalIntake = { _ ->
                            safCoordinator.launchTakePhotoForVision { capturedImgs ->
                                vm.appendStagedIntakeImages(capturedImgs)
                                showToast(
                                    "已拍第 ${vm.clinicalIntakeStagedImages.size} 张，可继续连拍或加相册/收件箱图，选完点下方按钮即可",
                                    true
                                )
                            }
                        },
                        onPickGalleryForClinicalIntake = { _ ->
                            safCoordinator.launchPickGalleryImagesForVision { pickedImgs ->
                                vm.appendStagedIntakeImages(pickedImgs)
                                showToast("已加入相册图片（共 ${vm.clinicalIntakeStagedImages.size} 张），可继续增删", false)
                            }
                        },
                        onTakePhotoForVisionSheet = {
                            safCoordinator.launchTakePhotoForVision { capturedImgs ->
                                vm.appendPendingVisionImages(capturedImgs)
                                showToast("已追加拍照图片（共 ${vm.pendingVisionAiRelayImages?.size ?: 0} 张）", false)
                            }
                        },
                        onPickGalleryForVisionSheet = {
                            safCoordinator.launchPickGalleryImagesForVision { pickedImgs ->
                                vm.appendPendingVisionImages(pickedImgs)
                                showToast("已追加相册图片（共 ${vm.pendingVisionAiRelayImages?.size ?: 0} 张）", false)
                            }
                        },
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
            val desc = runCatching {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.primaryClipDescription
            }.getOrNull() ?: return@launch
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
        if (::vm.isInitialized) {
            // 先把编辑器/入院采集框 200ms 防抖内的未提交草稿强制写进 Store，再同步刷盘防止杀后台丢字
            vm.flushPendingDrafts()
            PcClipboardStore.setMinimalDraft(this, vm.textValue.text)
        }
        PatientNotesStore.flushSync(this)
        PcClipboardStore.flushSync(500L)
        ClinicalTemplateStore.flushSync(500L)
        ExternalAiRelayPersistence.flushSync()
        KeyboardRuntime.removeStateListener(phoneStateListener)
        PcClipboardStore.removeListener(pcClipboardListener)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            ClipboardImageCache.clearMemory()
        }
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
        PcClipboardStore.migrateDefaultSpeedToV3MaxIfNeeded(this)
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
        liquidGlassEnabled = LiquidPrefs.isLiquidGlassEnabled(this)
        liquidGlassTint = LiquidPrefs.getLiquidGlassTint(this)
        LiquidGlassLook.tint = liquidGlassTint
        performanceMode = LiquidPrefs.isPerformanceMode(this)
        chromaticAberrationEnabled = LiquidPrefs.isChromaticAberrationEnabled(this)
        textSize = LiquidPrefs.getTextSize(this)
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

    private fun computeDefaultBanner(board: BoardLinkSnapshot): StatusBannerState =
        ClipboardIntentCoordinator.computeDefaultBanner(
            board = board,
            phoneHidConnected = phoneHidState.connected,
            instantPasteEnabled = instantPasteEnabled,
            receiveEnabled = receiveEnabled,
            silentReconnecting = silentReconnecting
        )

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
            if (enabled) "已开启自动切换编码（识别 Windows 一律保底回 GBK，Mac 助手在线走瞬发）"
            else "已关闭自动切换编码，将保持当前手动模式",
            false
        )
    }

    private fun detectPhoneHidHostOs(deviceName: String?): String? =
        ClipboardIntentCoordinator.detectPhoneHidHostOs(deviceName)

    private fun currentEffectiveDetectedOs(): String? = when {
        BoardLink.isConnected() -> BoardLink.detectedHostOs() ?: BoardLink.pcHelperOs()
        phoneHidState.connected -> detectPhoneHidHostOs(phoneHidState.deviceName)
        else -> null
    }

    private fun applyAutoEncodingForOs(os: String) {
        when (os) {
            "MAC" -> {
                if (unicodeMode == TypingEngine.MODE_HOOK) return
                applyUnicodeMode(TypingEngine.MODE_HOOK)
                LogStore.append(
                    LogChannel.PHONE_BOARD,
                    LogLevel.OK,
                    "已识别 macOS（剪贴板助手未在线），自动切为兜底 · 钩子翻译 (UMOD=4)"
                )
                showToast("已识别 macOS（未检测到剪贴板助手），暂切为兜底钩子模式", false)
            }
            "WIN" -> {
                // Windows 每次识别/重连一律默认保底为 Windows · GBK，不再永久锁死在钩子模式，防止裸机或未开钩子脚本时打出乱码
                PcClipboardStore.setWinPreferredUnicodeMode(this, TypingEngine.MODE_GBK)
                if (unicodeMode == TypingEngine.MODE_GBK) return
                applyUnicodeMode(TypingEngine.MODE_GBK)
                LogStore.append(
                    LogChannel.PHONE_BOARD,
                    LogLevel.OK,
                    "已识别 Windows，自动保底切回 Windows · GBK（十进制）(UMOD=2)"
                )
                showToast("已识别 Windows，自动切回 Windows · GBK（免脚本直接打字）", false)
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

    private fun applyLiquidGlassEnabled(enabled: Boolean) {
        liquidGlassEnabled = enabled
        LiquidPrefs.setLiquidGlassEnabled(this, enabled)
    }

    private fun applyLiquidGlassTint(tint: Float) {
        val clamped = tint.coerceIn(0f, 1f)
        liquidGlassTint = clamped
        LiquidGlassLook.tint = clamped
        LiquidPrefs.setLiquidGlassTint(this, clamped)
    }

    private fun applyPerformanceMode(enabled: Boolean) {
        performanceMode = enabled
        LiquidPrefs.setPerformanceMode(this, enabled)
        showToast(
            if (enabled) "已开启性能模式（零离屏捕获，回到纯 M3 Expressive 流畅基准）"
            else "已切回标准液态玻璃模式",
            false
        )
    }

    private fun applyChromaticAberration(enabled: Boolean) {
        chromaticAberrationEnabled = enabled
        LiquidPrefs.setChromaticAberrationEnabled(this, enabled)
    }

    private fun applyTextSize(size: AirkeyTextSize) {
        textSize = size
        LiquidPrefs.setTextSize(this, size)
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

    private fun launchExportMarkdown(fileName: String, markdownContent: String) =
        safCoordinator.launchExportMarkdown(fileName, markdownContent)

    private fun launchExportRuntimeLog(reportText: String) =
        safCoordinator.launchExportRuntimeLog(reportText)

    private fun launchExportTemplateTree() =
        safCoordinator.launchExportTemplateTree()

    private fun launchImportTemplateTree() =
        safCoordinator.launchImportTemplateTree()

    private fun buildRuntimeLogReport(board: BoardLinkSnapshot): String =
        safCoordinator.buildRuntimeLogReport(
            board = board,
            phoneHidState = phoneHidState,
            unicodeMode = unicodeMode,
            speedLevel = speedLevel,
            autoSwitchEncodingEnabled = autoSwitchEncodingEnabled,
            singleLineSafeEnabled = singleLineSafeEnabled,
            keyRollingEnabled = keyRollingEnabled,
            asciiAltEnabled = asciiAltEnabled
        )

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

    private fun startOutputWithText(
        rawText: String,
        taskTitle: String = "正在输入到电脑",
        bypassHookGuard: Boolean = false,
        sentTrackPatientId: String? = null,
        sentTrackBlockIds: List<String> = emptyList()
    ) {
        // 防乱码守护：当无双向剪贴板助手在线且底层仍停在兜底「钩子翻译」时，
        // 首次发送前先拦一道确认，防止在未运行钩子脚本的电脑（尤其医院裸机 Windows）上打出乱码。
        if (!bypassHookGuard &&
            !vm.hookFallbackConfirmedThisSession &&
            rawText.isNotBlank() &&
            !vm.outputController.isOutputActive &&
            TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK
        ) {
            val terminal = OutputRouter.selected(this)
            val connected = OutputRouter.isConnected(this, terminal)
            val boardUsbBlocked = terminal.isBoard && BoardLink.isConnected() && BoardLink.isBoardUsbMounted() == false
            val pasteChannelOnline = terminal.isBoard && instantPasteEnabled && BoardLink.isPcPasteReady()
            if (connected && !boardUsbBlocked && !pasteChannelOnline) {
                vm.pendingHookFallbackSend = PendingHookFallbackSend(
                    rawText = rawText,
                    taskTitle = taskTitle,
                    detectedOs = currentEffectiveDetectedOs(),
                    sentTrackPatientId = sentTrackPatientId,
                    sentTrackBlockIds = sentTrackBlockIds
                )
                return
            }
        }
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
            onToast = vm::emitToast,
            onCompleted = if (!sentTrackPatientId.isNullOrBlank() && sentTrackBlockIds.isNotEmpty()) {
                { success ->
                    if (success) {
                        PatientNotesStore.markBlocksSent(this, sentTrackPatientId, sentTrackBlockIds)
                        if (sentTrackBlockIds.size == 1 && vm.autoAdvanceAfterBlockSend) {
                            runOnUiThread {
                                maybeAutoAdvanceExpandedBlock(sentTrackPatientId, sentTrackBlockIds.first())
                            }
                        }
                    }
                }
            } else null
        )
    }

    private fun maybeAutoAdvanceExpandedBlock(patientId: String, sentBlockId: String) {
        if (vm.expandedBlockTarget != (patientId to sentBlockId)) return
        val patient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patientId } ?: return
        val curBlock = patient.blocks.firstOrNull { it.id == sentBlockId } ?: return
        val siblings = if (curBlock.stage.isDatedMultiRecord && curBlock.courseGroupId.isNotBlank()) {
            patient.blocks.filter {
                it.stage == curBlock.stage && it.courseGroupId == curBlock.courseGroupId
            }
        } else {
            patient.blocks.filter { it.stage == curBlock.stage }
        }
        val curIdx = siblings.indexOfFirst { it.id == sentBlockId }
        if (curIdx < 0) return
        val nextFilled = siblings.drop(curIdx + 1).firstOrNull { it.content.isNotBlank() }
        if (nextFilled != null) {
            PatientNotesStore.flushAsync(this)
            vm.dismissAiPolishError()
            vm.preAiBackup = null
            vm.expandedBlockTarget = patientId to nextFilled.id
            showToast("已发送，切至「${nextFilled.title}」", false)
        } else {
            showToast("本栏目已填分块已全部发送完毕", false)
        }
    }

    private fun quickCreateTodayDailyCourse(
        patient: PatientRecord,
        disease: com.hidble.phonekeyboard.clinical.DiseaseNode
    ) {
        val dailyPreset = ClinicalTemplateCatalog.COURSE_TYPE_PRESETS.firstOrNull { it.templateKind == "daily" }
            ?: ClinicalTemplateCatalog.COURSE_TYPE_PRESETS.first()
        val templates = ClinicalTemplateCatalog.blocksForCoursePreset(disease, dailyPreset)
        val (newGroupId, created) = PatientNotesStore.addCourseNote(
            context = this,
            patientId = patient.id,
            courseDate = PatientNotesStore.currentCourseDateTimeString(),
            courseTitle = dailyPreset.title,
            templates = templates
        )
        vm.selectedWorkspaceStage = RecordStage.COURSE
        vm.expandedCourseGroupId = newGroupId
        showToast("已新建今日「日常病程记录」（${created.size} 块 · ${patient.careLevelBadgeText}），可直接口述拆填或逐块编辑", false)
    }

    private fun quickProceedToFirstCourse(
        patient: PatientRecord,
        deptName: String,
        disease: com.hidble.phonekeyboard.clinical.DiseaseNode
    ) {
        val existingFirst = PatientNotesStore.findFirstCourseGroup(patient)
        if (existingFirst != null) {
            vm.selectedWorkspaceStage = RecordStage.COURSE
            vm.expandedCourseGroupId = existingFirst.groupId
            showToast("已切至「${existingFirst.title}」，可核对或点顶部 AI 生成", false)
            return
        }
        val firstPreset = ClinicalTemplateCatalog.COURSE_TYPE_PRESETS.first()
        val templates = ClinicalTemplateCatalog.blocksForCoursePreset(disease, firstPreset)
        val (newGroupId, _) = PatientNotesStore.addCourseNote(
            context = this,
            patientId = patient.id,
            courseDate = PatientNotesStore.currentCourseDateTimeString(),
            courseTitle = firstPreset.title,
            templates = templates
        )
        vm.selectedWorkspaceStage = RecordStage.COURSE
        vm.expandedCourseGroupId = newGroupId
        val refreshedPatient = PatientNotesStore.state.value.patients.firstOrNull { it.id == patient.id } ?: return
        val newGroup = PatientNotesStore.extractCourseGroups(refreshedPatient, ascending = true)
            .firstOrNull { it.groupId == newGroupId } ?: return
        vm.requestFirstCourseAiGenerate(
            context = this,
            patient = refreshedPatient,
            deptDiseaseLabel = "$deptName · ${disease.name}",
            group = newGroup
        )
    }

    private fun openCourseLabsIntakePicker(patientId: String, group: CourseNoteGroup) {
        val existingLabs = group.blocks.firstOrNull {
            it.sectionKey == SectionKeys.ROUND_LABS || it.title.contains("辅助检查")
        }
        val targetBlock = existingLabs ?: PatientNotesStore.addBlock(
            context = this,
            patientId = patientId,
            title = "辅助检查",
            stage = group.stage,
            docCategoryTitle = group.title,
            sectionKey = SectionKeys.ROUND_LABS,
            courseGroupId = group.groupId,
            courseDate = group.dateText,
            courseTitle = group.title
        )
        vm.clinicalIntakeStagedImages = vm.dailyCourseAttachedImages[group.groupId].orEmpty()
        vm.clinicalInboxPickerTarget = ClinicalIntakeTarget(
            patientId = patientId,
            targetKind = "course_labs",
            blockId = targetBlock.id,
            courseGroupId = group.groupId,
            label = "${group.title} · ${targetBlock.title}"
        )
    }

    private fun sendBlockToPc(patientId: String, block: PatientBlock) {
        if (block.content.isBlank()) {
            showToast("「${block.title}」正文为空", false)
            return
        }
        startOutputWithText(
            rawText = block.content,
            taskTitle = "发送「${block.title}」",
            sentTrackPatientId = patientId,
            sentTrackBlockIds = listOf(block.id)
        )
    }

    private fun sendCourseGroupToPc(patientId: String, group: CourseNoteGroup) {
        val combined = PatientNotesStore.formatCourseGroupForTyping(group)
        if (combined.isBlank()) {
            showToast("「${group.title}」暂无可发送的正文内容", false)
            return
        }
        val sentIds = group.blocks.filter { it.content.isNotBlank() }.map { it.id }
        startOutputWithText(
            rawText = combined,
            taskTitle = "发送「${group.title}」",
            sentTrackPatientId = patientId,
            sentTrackBlockIds = sentIds
        )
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
        val sentIds = patient.blocks
            .filter { it.content.isNotBlank() && (stageFilter == null || it.stage == stageFilter) }
            .map { it.id }
        startOutputWithText(
            rawText = combined,
            taskTitle = taskLabel,
            sentTrackPatientId = patient.id,
            sentTrackBlockIds = sentIds
        )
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
        val stage = vm.selectedWorkspaceStage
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
        val stage = vm.selectedWorkspaceStage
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
        if (item.isImage) {
            vm.inspectingClipItem = item
            return
        }
        if (minimalMode) {
            fillTextToInput(item.text)
            switchToTab(LiteTabs.INPUT)
        } else {
            importClipboardTextAsNewBlock(item.text)
            switchToTab(LiteTabs.INPUT)
        }
    }

    private fun handleMergedInboxTextFill(merged: String) {
        if (merged.isBlank()) return
        if (minimalMode) {
            fillTextToInput(merged)
            switchToTab(LiteTabs.INPUT)
        } else {
            importClipboardTextAsNewBlock(merged)
            switchToTab(LiteTabs.INPUT)
        }
    }

    private fun saveInboxImageToGallery(item: ReceivedClipboardItem) {
        lifecycleScope.launch(Dispatchers.IO) {
            val (_, msg) = ClipboardImageHelper.saveImageToGallery(this@LiteKeyboardActivity, item)
            showToast(msg, false)
        }
    }

    private fun exportInboxImagesToGalleryBatch(
        items: List<ReceivedClipboardItem>,
        onProgress: (Int, Int) -> Unit,
        onDone: () -> Unit
    ) {
        val images = items.filter { it.isImage }
        if (images.isEmpty()) {
            onDone()
            return
        }
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                ClipboardImageHelper.exportImagesToGalleryBatch(
                    context = this@LiteKeyboardActivity,
                    items = images,
                    onProgress = { done, total ->
                        runOnUiThread { onProgress(done, total) }
                    }
                )
            }
            onDone()
            val msg = when {
                result.succeeded == 0 -> "保存失败，所选图片文件可能已失效"
                result.failed == 0 -> "已保存 ${result.succeeded} 张图片到相册 Pictures/Airkey"
                else -> "已保存 ${result.succeeded} 张到相册（${result.failed} 张失败）"
            }
            showToast(msg, result.failed > 0)
        }
    }

    private fun shareInboxImage(item: ReceivedClipboardItem) {
        val ok = ClipboardImageHelper.shareImagesToSystem(this, listOf(item))
        if (!ok) {
            showToast("分享图片失败，图片文件可能已被清理", false)
        }
    }

    private fun shareInboxImagesBatch(items: List<ReceivedClipboardItem>) {
        val images = items.filter { it.isImage }
        if (images.isEmpty()) return
        val ok = ClipboardImageHelper.shareImagesToSystem(this, images)
        if (!ok) {
            showToast("分享图片失败，部分图片文件可能已被清理", false)
        }
    }

    private fun copyPlainText(text: String, label: String) =
        ClipboardIntentCoordinator.copyPlainText(this, text, label, showToast)

    private fun readSystemClipboardText(toastIfEmpty: Boolean): String =
        ClipboardIntentCoordinator.readSystemClipboardText(this, toastIfEmpty, showToast)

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

    private fun loadPhrases(): List<String> =
        ClipboardIntentCoordinator.loadPhrases(prefs, KEY_PHRASES)

    private fun savePhrases(list: List<String>) {
        phrases = list
        ClipboardIntentCoordinator.savePhrases(prefs, KEY_PHRASES, list)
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

    private fun copyItemToClipboard(item: ReceivedClipboardItem) =
        ClipboardIntentCoordinator.copyItemToClipboard(this, item, showToast)

    private fun fillTextToInput(text: String) {
        if (vm.outputController.isOutputActive) {
            showToast("正在发送中，请先停止后再填入", false)
            return
        }
        vm.onManualQuickTextChange(TextFieldValue(text = text, selection = TextRange(text.length)))
        showToast("已填入输入框（${text.length} 字）", false)
    }

    private fun handleIncomingSharedTextIntent(intent: Intent?) =
        ClipboardIntentCoordinator.handleIncomingSharedTextIntent(intent) { shared ->
            vm.receiveSharedTextFromExternalApp(shared)
        }

    private fun handleIncomingClipboardIntent(intent: Intent?) =
        ClipboardIntentCoordinator.handleIncomingClipboardIntent(
            context = this,
            intent = intent,
            onToast = showToast,
            onSyncStore = { syncStoreState() },
            onOpenImageItem = { img ->
                switchToTab(LiteTabs.INBOX)
                vm.inspectingClipItem = img
            }
        )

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
