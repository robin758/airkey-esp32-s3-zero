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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.hidble.phonekeyboard.ui.expressive.CareKeyExpressiveTheme
import com.hidble.phonekeyboard.ui.expressive.ClearInboxConfirmDialog
import com.hidble.phonekeyboard.ui.expressive.ClipboardDetailSheet
import com.hidble.phonekeyboard.ui.expressive.DebugDiagnosticsSheet
import com.hidble.phonekeyboard.ui.expressive.DebugReportState
import com.hidble.phonekeyboard.ui.expressive.InboxTabScreen
import com.hidble.phonekeyboard.ui.expressive.KeyboardTabScreen
import com.hidble.phonekeyboard.ui.expressive.OfflineScriptDeploySheet
import com.hidble.phonekeyboard.ui.expressive.OfflineScriptOption
import com.hidble.phonekeyboard.ui.expressive.OrionFloatingPillDock
import com.hidble.phonekeyboard.ui.expressive.OutputProgressState
import com.hidble.phonekeyboard.ui.expressive.PhraseEditorSheet
import com.hidble.phonekeyboard.ui.expressive.QuickModeSpeedSheet
import com.hidble.phonekeyboard.ui.expressive.SettingsTabScreen
import com.hidble.phonekeyboard.ui.expressive.StatusBannerState
import com.hidble.phonekeyboard.ui.expressive.StatusTone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray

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

    private lateinit var prefs: android.content.SharedPreferences

    // 响应式 UI 状态
    private var selectedTab by mutableIntStateOf(0) // 0=输入, 1=收件箱, 2=设置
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

    // 弹窗 / 底部抽屉状态
    private var showQuickModeSheet by mutableStateOf(false)
    private var showOfflineDeploySheet by mutableStateOf(false)
    private var debugReportState by mutableStateOf<DebugReportState?>(null)
    private var inspectingClipItem by mutableStateOf<ReceivedClipboardItem?>(null)
    private var showClearInboxConfirm by mutableStateOf(false)
    private var phraseEditorIndex by mutableStateOf<Int?>(null) // null=关闭, -1=新增, >=0=编辑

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
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        loadInitialPreferences()
        lastSeenClipId = PcClipboardStore.latest()?.id ?: 0L
        handleIncomingClipboardIntent(intent)
        requestRuntimePermissions()

        setContent {
            val boardState by BoardLink.stateFlow(this@LiteKeyboardActivity).collectAsState()
            val imeVisible = WindowInsets.isImeVisible

            val latestClip = clipboardItems.firstOrNull()
            val hasUnreadInbox = selectedTab != 1 && latestClip != null && latestClip.id > lastSeenClipId
            val banner = customStatusBanner ?: computeDefaultBanner(boardState)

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

                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "main_tab_content"
                        ) { tab ->
                            when (tab) {
                                0 -> KeyboardTabScreen(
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
                                    latestClip = latestClip,
                                    totalClipCount = clipboardItems.size,
                                    clipError = clipboardLastError,
                                    bottomPadding = dockBottomPadding,
                                    onOpenConnection = {
                                        startActivity(Intent(this@LiteKeyboardActivity, LiteConnectionActivity::class.java))
                                    },
                                    onOpenQuickModeSheet = { showQuickModeSheet = true },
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
                                    onOpenInbox = { switchToTab(1) },
                                    onCopyLatestClip = { latestClip?.let { copyItemToClipboard(it) } },
                                    onFillLatestClip = { latestClip?.let { fillTextToInput(it.text) } }
                                )

                                1 -> InboxTabScreen(
                                    boardState = boardState,
                                    receiveEnabled = receiveEnabled,
                                    autoCopyEnabled = autoCopyEnabled,
                                    items = clipboardItems,
                                    lastError = clipboardLastError,
                                    bottomPadding = dockBottomPadding,
                                    onCopyItem = { copyItemToClipboard(it) },
                                    onFillItem = {
                                        fillTextToInput(it.text)
                                        switchToTab(0)
                                    },
                                    onDeleteItem = {
                                        PcClipboardStore.deleteItem(this@LiteKeyboardActivity, it.id)
                                        Toast.makeText(this@LiteKeyboardActivity, "已删除记录", Toast.LENGTH_SHORT).show()
                                    },
                                    onInspectItem = { inspectingClipItem = it },
                                    onClearAll = { showClearInboxConfirm = true },
                                    onOpenSettings = { switchToTab(2) }
                                )

                                else -> SettingsTabScreen(
                                    boardState = boardState,
                                    phoneHidState = phoneHidState,
                                    unicodeMode = unicodeMode,
                                    speedLevel = speedLevel,
                                    asciiAltEnabled = asciiAltEnabled,
                                    macHexEnabled = macHexEnabled,
                                    receiveEnabled = receiveEnabled,
                                    autoCopyEnabled = autoCopyEnabled,
                                    themeMode = themeMode,
                                    paletteId = paletteId,
                                    dynamicColor = dynamicColor,
                                    bottomPadding = dockBottomPadding,
                                    onOpenConnection = {
                                        startActivity(Intent(this@LiteKeyboardActivity, LiteConnectionActivity::class.java))
                                    },
                                    onRunDiagnostics = { runBoardDiagnostics() },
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

                        // Orion 悬浮药丸三 Tab 导航栏（输入法弹起时平滑隐藏，不遮挡编辑区）
                        AnimatedVisibility(
                            visible = !imeVisible,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            OrionFloatingPillDock(
                                selectedTab = selectedTab,
                                hasUnreadInbox = hasUnreadInbox,
                                onSelectTab = { switchToTab(it) }
                            )
                        }
                    }

                    // 各类 Orion 底部抽屉与确认对话框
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
                            onCopy = {
                                copyItemToClipboard(item)
                                inspectingClipItem = null
                            },
                            onFill = {
                                fillTextToInput(item.text)
                                inspectingClipItem = null
                                switchToTab(0)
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
                    val msg = if (data.contains("UNI_MODE_NOT_READY")) {
                        "当前开发板固件不支持此中文模式，请更新固件"
                    } else {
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
        if (tab == 1) {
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
        receiveEnabled = PcClipboardStore.isReceiveEnabled(this)
        autoCopyEnabled = PcClipboardStore.isAutoCopyEnabled(this)
        asciiAltEnabled = PcClipboardStore.isAsciiAltEnabled(this)
        macHexEnabled = PcClipboardStore.isMacHexEnabled(this)
        themeMode = PcClipboardStore.getThemeMode(this)
        paletteId = PcClipboardStore.getPaletteId(this)
        dynamicColor = PcClipboardStore.isDynamicColorEnabled(this)
        clipboardItems = PcClipboardStore.allItems()
        clipboardLastError = PcClipboardStore.lastError()
        if (selectedTab == 1) {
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

    // ==================== 偏好设置同步 ====================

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

    // ==================== 快捷粘贴 / 编辑微键 / 常用语 ====================

    private fun pasteFromSystemClipboard(autoSend: Boolean) {
        if (outputControl != null) {
            Toast.makeText(this, "正在发送中，请先停止", Toast.LENGTH_SHORT).show()
            return
        }
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        if (text.isBlank()) {
            Toast.makeText(this, "手机剪贴板为空", Toast.LENGTH_SHORT).show()
            return
        }
        textValue = TextFieldValue(text = text, selection = TextRange(text.length))
        if (autoSend) {
            Toast.makeText(this, "已粘贴 ${text.length} 字，开始发送", Toast.LENGTH_SHORT).show()
            startOutputFromBeginning()
        } else {
            Toast.makeText(this, "已粘贴 ${text.length} 字（长按粘贴可直接发送）", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendQuickControlKey(keyName: String, label: String) {
        if (outputControl != null) {
            Toast.makeText(this, "正在长文输入中，请先暂停或急停", Toast.LENGTH_SHORT).show()
            return
        }
        if (BoardLink.isConnected()) {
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
        val scriptText = readAssetAscii(option.assetPath)
        if (scriptText.isNullOrBlank()) {
            Toast.makeText(this, "未找到内置脚本资源：${option.assetPath}", Toast.LENGTH_LONG).show()
            return
        }
        val lines = scriptText.replace("\r\n", "\n").split('\n').dropLastWhile { it.isEmpty() }
        switchToTab(0)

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

    // ==================== 普通文本发送与暂停/急停 ====================

    private fun startOutputFromBeginning() {
        val text = textValue.text.replace("\r\n", "\n").replace('\r', '\n')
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

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = terminal.isBoard
        val targetDevice = connectedDeviceName() ?: terminal.displayName
        val total = text.codePointCount(0, text.length)
        outputProgress = OutputProgressState(
            active = true,
            paused = false,
            countdownSec = 0,
            sent = 0,
            total = total,
            taskTitle = "正在输入到电脑",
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
