package com.hidble.phonekeyboard

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.materialswitch.MaterialSwitch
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

    private lateinit var prefs: android.content.SharedPreferences

    // Tab 容器与底部导航
    private lateinit var tabWorkspace: View
    private lateinit var tabInbox: View
    private lateinit var navInputTab: TextView
    private lateinit var navInboxTab: View
    private lateinit var navInboxLabel: TextView
    private lateinit var navInboxDot: View

    // 顶部双链路状态药丸（手机↔板子 + 板子↔电脑）
    private lateinit var statusPill: View
    private lateinit var bleDotView: View
    private lateinit var blePillText: TextView
    private lateinit var linkDivider: View
    private lateinit var usbDotView: View
    private lateinit var usbPillText: TextView
    private lateinit var settingsPill: View
    private lateinit var modeBadgeText: TextView

    // 输入工作区、快捷编辑键与动态发送控制
    private lateinit var charCountText: TextView
    private lateinit var pasteButton: TextView
    private lateinit var textInput: EditText
    private lateinit var phraseChipsContainer: LinearLayout
    private lateinit var idleActionRow: View
    private lateinit var sendPrimaryButton: View
    private lateinit var sendPrimaryText: TextView
    private lateinit var clearIconButton: View
    private lateinit var activeSendingCard: View
    private lateinit var sendingProgressLabel: TextView
    private lateinit var sendingPercentText: TextView
    private lateinit var sendingProgressBar: ProgressBar
    private lateinit var pauseToggleButton: View
    private lateinit var pauseToggleText: TextView
    private lateinit var emergencyStopButton: View
    private lateinit var sendState: TextView

    // 首页底部最新剪贴板预览卡
    private lateinit var latestClipCard: View
    private lateinit var pcClipTitle: TextView
    private lateinit var pcClipBadge: TextView
    private lateinit var pcClipPreview: TextView
    private lateinit var pcClipMeta: TextView
    private lateinit var pcClipCopyBtn: TextView
    private lateinit var pcClipFillBtn: TextView

    // 收件箱 Tab
    private lateinit var inboxBanner: TextView
    private lateinit var inboxRecycler: RecyclerView
    private lateinit var inboxEmptyView: View
    private lateinit var inboxAdapter: PcClipboardAdapter

    private var currentTab = 0 // 0 = 输入工作台, 1 = 收件箱
    private var lastSeenClipId: Long = 0L

    private var silentReconnectAttempted = false
    private var silentReconnecting = false
    private var silentReconnectJob: Job? = null

    private var outputControl: TextOutputControl? = null
    private var sendJob: Job? = null
    private var outputGeneration = 0
    private var outputPaused = false
    private var activeOutputIsBoard = false
    private var activeDeviceLabel = ""
    private var activeTaskTitle = "正在输入到电脑"
    private var activeUnitLabel = "字"
    private var sentCharacters = 0
    private var totalCharacters = 0

    private val phoneStateListener: (KeyboardSnapshot) -> Unit = {
        runOnUiThread { refreshTerminalStatus() }
    }

    private val pcClipboardListener: () -> Unit = {
        runOnUiThread { refreshPcClipboardViews() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lite_keyboard)
        KeyboardRuntime.initialize(this)
        PcClipboardStore.initialize(this)
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        lastSeenClipId = PcClipboardStore.latest()?.id ?: 0L

        bindViews()
        setupInteractions()
        setupInboxRecycler()
        refreshPhraseChips()
        refreshModeBadge()
        refreshOutputControls()
        refreshTerminalStatus()
        refreshPcClipboardViews()
        handleIncomingClipboardIntent(intent)
        requestRuntimePermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingClipboardIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        KeyboardRuntime.refreshConnection()
        LiteConnectionMemory.load(this)?.let { LiteConnectionMemory.applyToRouter(this, it) }
        KeyboardRuntime.addStateListener(phoneStateListener)
        PcClipboardStore.addListener(pcClipboardListener)
        BoardLink.get(this).apply {
            onConnectionStateChanged = { connected ->
                runOnUiThread {
                    if (connected) {
                        silentReconnecting = false
                        OutputRouter.applySettingsToBoard(this@LiteKeyboardActivity)
                    }
                    refreshTerminalStatus()
                }
            }
            onDataReceived = { data ->
                if (data.startsWith("ERR")) {
                    runOnUiThread {
                        val message = if (data.contains("UNI_MODE_NOT_READY")) {
                            "当前开发板固件不支持此中文模式，请更新固件"
                        } else {
                            "开发板返回错误：$data"
                        }
                        sendState.text = message
                        sendState.setTextColor(ContextCompat.getColor(this@LiteKeyboardActivity, R.color.glass_danger))
                        Toast.makeText(this@LiteKeyboardActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
            onError = { message ->
                runOnUiThread {
                    if (!silentReconnecting) {
                        sendState.text = "连接提示：$message"
                        sendState.setTextColor(ContextCompat.getColor(this@LiteKeyboardActivity, R.color.glass_danger))
                    }
                }
            }
        }
        OutputRouter.applySettingsToBoard(this)
        refreshTerminalStatus()
        refreshPcClipboardViews()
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

    private fun bindViews() {
        tabWorkspace = findViewById(R.id.liteTabWorkspace)
        tabInbox = findViewById(R.id.liteTabInbox)
        navInputTab = findViewById(R.id.liteNavInputTab)
        navInboxTab = findViewById(R.id.liteNavInboxTab)
        navInboxLabel = findViewById(R.id.liteNavInboxLabel)
        navInboxDot = findViewById(R.id.liteNavInboxDot)

        statusPill = findViewById(R.id.liteStatusPill)
        bleDotView = findViewById(R.id.liteBleDotView)
        blePillText = findViewById(R.id.liteBlePillText)
        linkDivider = findViewById(R.id.liteLinkDivider)
        usbDotView = findViewById(R.id.liteUsbDotView)
        usbPillText = findViewById(R.id.liteUsbPillText)
        settingsPill = findViewById(R.id.liteSettingsPill)
        modeBadgeText = findViewById(R.id.liteModeBadgeText)

        charCountText = findViewById(R.id.liteCharCountText)
        pasteButton = findViewById(R.id.litePasteButton)
        textInput = findViewById(R.id.liteTextInput)
        phraseChipsContainer = findViewById(R.id.litePhraseChipsContainer)
        idleActionRow = findViewById(R.id.liteIdleActionRow)
        sendPrimaryButton = findViewById(R.id.liteSendPrimaryButton)
        sendPrimaryText = findViewById(R.id.liteSendPrimaryText)
        clearIconButton = findViewById(R.id.liteClearIconButton)
        activeSendingCard = findViewById(R.id.liteActiveSendingCard)
        sendingProgressLabel = findViewById(R.id.liteSendingProgressLabel)
        sendingPercentText = findViewById(R.id.liteSendingPercentText)
        sendingProgressBar = findViewById(R.id.liteSendingProgressBar)
        pauseToggleButton = findViewById(R.id.litePauseToggleButton)
        pauseToggleText = findViewById(R.id.litePauseToggleText)
        emergencyStopButton = findViewById(R.id.liteEmergencyStopButton)
        sendState = findViewById(R.id.liteSendState)

        latestClipCard = findViewById(R.id.liteLatestClipCard)
        pcClipTitle = findViewById(R.id.litePcClipTitle)
        pcClipBadge = findViewById(R.id.litePcClipBadge)
        pcClipPreview = findViewById(R.id.litePcClipPreview)
        pcClipMeta = findViewById(R.id.litePcClipMeta)
        pcClipCopyBtn = findViewById(R.id.litePcClipCopyBtn)
        pcClipFillBtn = findViewById(R.id.litePcClipFillBtn)

        inboxBanner = findViewById(R.id.liteInboxBanner)
        inboxRecycler = findViewById(R.id.liteInboxRecycler)
        inboxEmptyView = findViewById(R.id.liteInboxEmptyView)
    }

    private fun setupInteractions() {
        statusPill.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            startActivity(Intent(this, LiteConnectionActivity::class.java))
        }
        settingsPill.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            showSettingsBottomSheet()
        }
        findViewById<View>(R.id.liteInboxSettingsBtn).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            showSettingsBottomSheet()
        }
        findViewById<View>(R.id.liteInboxClearBtn).setOnClickListener {
            if (PcClipboardStore.allItems().isEmpty()) {
                Toast.makeText(this, "收件箱已经是空的", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle("清空电脑剪贴板历史")
                .setMessage("确定清空全部已接收记录？")
                .setPositiveButton("清空") { _, _ ->
                    PcClipboardStore.clearHistory(this)
                    Toast.makeText(this, "已清空历史记录", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("取消", null)
                .show()
        }

        textInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val len = s?.length ?: 0
                charCountText.text = "$len 字"
            }
        })

        // 一键粘贴（单击填入，长按粘贴并立即发送）
        pasteButton.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            pasteFromSystemClipboard(autoSend = false)
        }
        pasteButton.setOnLongClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            pasteFromSystemClipboard(autoSend = true)
            true
        }

        // 轻量常用编辑键（自动区分 Windows Ctrl / Mac Cmd）
        findViewById<View>(R.id.liteKeyEnter).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            sendQuickControlKey("ENTER", "回车")
        }
        findViewById<View>(R.id.liteKeyBackspace).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            sendQuickControlKey("BACKSPACE", "退格")
        }
        findViewById<View>(R.id.liteKeyTab).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            sendQuickControlKey("TAB", "Tab")
        }
        findViewById<View>(R.id.liteKeyUndo).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            val isMac = prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK) == TypingEngine.MODE_HEX
            sendQuickModCombo(if (isMac) "GUI+z" else "CTRL+z", if (isMac) "⌘Z 撤销" else "Ctrl+Z 撤销")
        }
        findViewById<View>(R.id.liteKeySelectAll).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            val isMac = prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK) == TypingEngine.MODE_HEX
            sendQuickModCombo(if (isMac) "GUI+a" else "CTRL+a", if (isMac) "⌘A 全选" else "Ctrl+A 全选")
        }

        sendPrimaryButton.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            handleSendButton()
        }
        clearIconButton.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            clearInput()
        }
        pauseToggleButton.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (outputPaused) resumeOutput() else pauseOutput()
        }
        emergencyStopButton.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            stopOutput("已急停，所有按键已松开")
        }

        latestClipCard.setOnClickListener { switchTab(1) }
        pcClipCopyBtn.setOnClickListener { copyLatestPcClipboard() }
        pcClipFillBtn.setOnClickListener { fillLatestPcClipboardToInput() }

        navInputTab.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            switchTab(0)
        }
        navInboxTab.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            switchTab(1)
        }
    }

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
        textInput.setText(text)
        textInput.setSelection(text.length)
        textInput.requestFocus()
        if (autoSend) {
            Toast.makeText(this, "已粘贴 ${text.length} 字，开始发送", Toast.LENGTH_SHORT).show()
            startOutputFromBeginning()
        } else {
            Toast.makeText(this, "已粘贴 ${text.length} 字（长按“粘贴”可直接发送）", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendQuickControlKey(keyName: String, label: String) {
        if (outputControl != null) {
            Toast.makeText(this, "正在长文输入中，请先暂停或停止", Toast.LENGTH_SHORT).show()
            return
        }
        if (BoardLink.isConnected()) {
            BoardLink.sendKey(keyName)
            sendState.text = "已发送按键：$label"
            sendState.setTextColor(ContextCompat.getColor(this, R.color.glass_accent))
        } else {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendQuickModCombo(combo: String, label: String) {
        if (outputControl != null) {
            Toast.makeText(this, "正在长文输入中，请先暂停或停止", Toast.LENGTH_SHORT).show()
            return
        }
        if (BoardLink.isConnected()) {
            BoardLink.sendMod(combo)
            sendState.text = "已发送快捷键：$label"
            sendState.setTextColor(ContextCompat.getColor(this, R.color.glass_accent))
        } else {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
        }
    }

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
        refreshTerminalStatus()

        silentReconnectJob?.cancel()
        silentReconnectJob = lifecycleScope.launch {
            delay(250)
            val ok = BoardLink.reconnectAndWait(this@LiteKeyboardActivity, timeoutMs = 4500)
            silentReconnecting = false
            if (ok) {
                OutputRouter.applySettingsToBoard(this@LiteKeyboardActivity)
            }
            refreshTerminalStatus()
        }
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    private fun setupInboxRecycler() {
        inboxAdapter = PcClipboardAdapter(
            onCopy = { item ->
                val ok = PcClipboardStore.copyToSystemClipboard(this, item.text)
                Toast.makeText(
                    this,
                    if (ok) "已复制到手机剪贴板（${item.text.length} 字）" else "复制失败",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onFill = { item ->
                fillTextToInput(item.text)
                switchTab(0)
            },
            onDelete = { item ->
                PcClipboardStore.deleteItem(this, item.id)
                Toast.makeText(this, "已删除记录", Toast.LENGTH_SHORT).show()
            },
            onCardClick = { item ->
                AlertDialog.Builder(this)
                    .setTitle("来自电脑（${item.text.length} 字）")
                    .setMessage(item.text)
                    .setPositiveButton("复制") { _, _ ->
                        PcClipboardStore.copyToSystemClipboard(this, item.text)
                        Toast.makeText(this, "已复制到剪贴板", Toast.LENGTH_SHORT).show()
                    }
                    .setNeutralButton("填入输入") { _, _ ->
                        fillTextToInput(item.text)
                        switchTab(0)
                    }
                    .setNegativeButton("关闭", null)
                    .show()
            }
        )
        inboxRecycler.layoutManager = LinearLayoutManager(this)
        inboxRecycler.adapter = inboxAdapter
    }

    private fun switchTab(tabIndex: Int) {
        currentTab = tabIndex
        val isInput = (tabIndex == 0)
        tabWorkspace.visibility = if (isInput) View.VISIBLE else View.GONE
        tabInbox.visibility = if (isInput) View.GONE else View.VISIBLE

        navInputTab.background = if (isInput) {
            ContextCompat.getDrawable(this, R.drawable.bg_glass_nav_active)
        } else {
            null
        }
        navInputTab.setTextColor(
            ContextCompat.getColor(
                this,
                if (isInput) R.color.glass_accent else R.color.glass_text_secondary
            )
        )

        navInboxTab.background = if (!isInput) {
            ContextCompat.getDrawable(this, R.drawable.bg_glass_nav_active)
        } else {
            null
        }
        navInboxLabel.setTextColor(
            ContextCompat.getColor(
                this,
                if (!isInput) R.color.glass_accent else R.color.glass_text_secondary
            )
        )

        if (!isInput) {
            lastSeenClipId = PcClipboardStore.latest()?.id ?: lastSeenClipId
            navInboxDot.visibility = View.GONE
        }
    }

    // ==================== 底部毛玻璃设置抽屉 ====================

    private fun showSettingsBottomSheet() {
        val dialog = BottomSheetDialog(this, R.style.Theme_CareKeyLiteGlass_BottomSheet)
        val view = layoutInflater.inflate(R.layout.dialog_lite_settings_sheet, null)
        dialog.setContentView(view)

        dialog.window?.let { win ->
            win.setDimAmount(0.22f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val attrs = win.attributes
                attrs.blurBehindRadius = 48
                win.attributes = attrs
            }
        }
        dialog.setOnShowListener {
            val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            sheet?.setBackgroundColor(Color.TRANSPARENT)
        }

        // 1) 中文输入模式 2x2 芯片组
        val modeChips = listOf(
            view.findViewById<TextView>(R.id.sheetModeGbk) to TypingEngine.MODE_GBK,
            view.findViewById<TextView>(R.id.sheetModeHex) to TypingEngine.MODE_HEX,
            view.findViewById<TextView>(R.id.sheetModeAltx) to TypingEngine.MODE_ALTX,
            view.findViewById<TextView>(R.id.sheetModeDecimal) to TypingEngine.MODE_DECIMAL
        )

        fun renderModeChips(selected: Int) {
            modeChips.forEach { (chip, mode) ->
                val active = (mode == selected)
                chip.setBackgroundResource(
                    if (active) R.drawable.bg_glass_chip_selected else R.drawable.bg_glass_chip_option
                )
                chip.setTextColor(
                    ContextCompat.getColor(
                        this,
                        if (active) R.color.glass_accent else R.color.glass_text_primary
                    )
                )
            }
        }

        val currentMode = prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK)
        renderModeChips(currentMode)
        modeChips.forEach { (chip, mode) ->
            chip.setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                applyUnicodeMode(mode)
                renderModeChips(mode)
            }
        }

        // 2) 打字速度滑杆
        val speedLabel = view.findViewById<TextView>(R.id.sheetSpeedLabel)
        val speedBar = view.findViewById<SeekBar>(R.id.sheetSpeedSeekBar)
        val savedSpeed = prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10)
        speedBar.progress = savedSpeed
        speedLabel.text = formatSpeedLabel(savedSpeed)
        speedBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val lvl = progress.coerceIn(1, 10)
                speedLabel.text = formatSpeedLabel(lvl)
                if (fromUser) applySpeed(lvl)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        // 3) 双向剪贴板接收总开关 + 自动复制开关 + 防输入法截胡 ASCII_ALT 开关
        val bidirSwitch = view.findViewById<MaterialSwitch>(R.id.sheetBidirSwitch)
        val autoCopySwitch = view.findViewById<MaterialSwitch>(R.id.sheetAutoCopySwitch)
        val asciiAltSwitch = view.findViewById<MaterialSwitch>(R.id.sheetAsciiAltSwitch)

        bidirSwitch.isChecked = PcClipboardStore.isReceiveEnabled(this)
        autoCopySwitch.isChecked = PcClipboardStore.isAutoCopyEnabled(this)
        autoCopySwitch.isEnabled = bidirSwitch.isChecked
        asciiAltSwitch.isChecked = PcClipboardStore.isAsciiAltEnabled(this)

        bidirSwitch.setOnCheckedChangeListener { _, isChecked ->
            PcClipboardStore.setReceiveEnabled(this, isChecked)
            autoCopySwitch.isEnabled = isChecked
            if (BoardLink.isConnected() && BoardLink.hasClipboardCharacteristic()) {
                val dispatched = BoardLink.setClipboardReceiveEnabled(isChecked)
                val tip = if (isChecked) {
                    if (dispatched) "已开启并同步订阅 BLE 0x1237" else "已开启，下次连接时自动订阅"
                } else {
                    "已关闭并同步退订 BLE 0x1237（仅单向模式）"
                }
                Toast.makeText(this, tip, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    this,
                    if (isChecked) "已开启双向剪贴板接收" else "已关闭双向剪贴板接收",
                    Toast.LENGTH_SHORT
                ).show()
            }
            refreshTerminalStatus()
            refreshPcClipboardViews()
        }

        autoCopySwitch.setOnCheckedChangeListener { _, isChecked ->
            PcClipboardStore.setAutoCopyEnabled(this, isChecked)
            refreshPcClipboardViews()
        }

        asciiAltSwitch.setOnCheckedChangeListener { _, isChecked ->
            PcClipboardStore.setAsciiAltEnabled(this, isChecked)
            BoardLink.setAsciiAltInGbk(isChecked)
            Toast.makeText(
                this,
                if (isChecked) "已开启 GBK 防输入法截胡 (ASCII_ALT=1)" else "已关闭防输入法截胡 (ASCII_ALT=0)",
                Toast.LENGTH_SHORT
            ).show()
        }

        // 4) 工具按钮：板子硬件诊断 & 离线释放 PC 脚本
        view.findViewById<View>(R.id.sheetDiagnoseBtn).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            dialog.dismiss()
            runBoardDiagnostics()
        }
        view.findViewById<View>(R.id.sheetDeployScriptBtn).setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            dialog.dismiss()
            showOfflineScriptDeployDialog()
        }

        // 5) 外观主题三段切换（晨雾白 / 曜石黑 / 跟随系统）
        val themeTabs = listOf(
            view.findViewById<TextView>(R.id.sheetThemeLight) to PcClipboardStore.THEME_LIGHT,
            view.findViewById<TextView>(R.id.sheetThemeDark) to PcClipboardStore.THEME_DARK,
            view.findViewById<TextView>(R.id.sheetThemeAuto) to PcClipboardStore.THEME_SYSTEM
        )

        fun renderThemeTabs(selected: Int) {
            themeTabs.forEach { (tab, mode) ->
                val active = (mode == selected)
                tab.background = if (active) {
                    ContextCompat.getDrawable(this, R.drawable.bg_glass_nav_active)
                } else {
                    null
                }
                tab.setTextColor(
                    ContextCompat.getColor(
                        this,
                        if (active) R.color.glass_accent else R.color.glass_text_secondary
                    )
                )
            }
        }

        val currentTheme = PcClipboardStore.getThemeMode(this)
        renderThemeTabs(currentTheme)
        themeTabs.forEach { (tab, mode) ->
            tab.setOnClickListener {
                if (PcClipboardStore.getThemeMode(this) == mode) return@setOnClickListener
                PcClipboardStore.setThemeMode(this, mode)
                renderThemeTabs(mode)
                dialog.dismiss()
                InpatientApplication.applySavedTheme(mode)
            }
        }

        dialog.show()
    }

    // ==================== 板子硬件诊断（DEBUG） ====================

    private fun runBoardDiagnostics() {
        if (!BoardLink.isConnected()) {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
            return
        }
        if (outputControl != null) {
            Toast.makeText(this, "正在发送中，请等待完成或先停止", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "正在查询开发板内部状态…", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            try {
                val raw = BoardLink.sendCommandAwait("DEBUG")
                refreshTerminalStatus()
                val report = formatDebugReport(raw)
                AlertDialog.Builder(this@LiteKeyboardActivity)
                    .setTitle("ESP32-S3-Zero 硬件诊断")
                    .setMessage(report)
                    .setPositiveButton("复制报告") { _, _ ->
                        PcClipboardStore.copyToSystemClipboard(this@LiteKeyboardActivity, "$report\n\nRAW: $raw")
                        Toast.makeText(this@LiteKeyboardActivity, "已复制诊断报告", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("关闭", null)
                    .show()
            } catch (e: Exception) {
                Toast.makeText(this@LiteKeyboardActivity, "诊断查询失败：${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun formatDebugReport(raw: String): String {
        val body = raw.removePrefix("DBG:").trim()
        val kv = linkedMapOf<String, String>()
        body.split(' ').forEach { token ->
            val eq = token.indexOf('=')
            if (eq > 0) kv[token.substring(0, eq)] = token.substring(eq + 1)
        }
        if (kv.isEmpty()) return "原始响应：$raw"

        val umodText = when (kv["umod"]) {
            "0" -> "十进制 (0)"
            "1" -> "十六进制 / Mac (1)"
            "2" -> "GBK (2)"
            "3" -> "Alt+X (3)"
            else -> kv["umod"] ?: "-"
        }
        return buildString {
            appendLine("• 蓝牙链路（手机↔板子）：已连接")
            appendLine("• USB 挂载（板子↔电脑）：${if (kv["mount"] == "1") "已挂载到电脑" else "未挂载（仅供电或未识别）"}")
            appendLine("• USB 休眠状态：${if (kv["susp"] == "1") "已挂起（发字会自动唤醒）" else "活跃正常"}")
            appendLine("• USB HID 就绪：${if (kv["hidrdy"] == "1") "就绪" else "忙碌/未就绪"}")
            appendLine("• 主机 NumLock：${kv["nl"] ?: "-"}（已知/开启）")
            appendLine("• 主机 CapsLock：${kv["cl"] ?: "-"}（已知/开启）")
            appendLine("• 中文模式 / 速度：$umodText · ${kv["spd"] ?: "-"} 档")
            appendLine("• 防输入法截胡 (ASCII_ALT)：${if (kv["aalt"] == "1") "开启" else "关闭"}")
            appendLine("• Mac 十六进制映射：${if (kv["mhex"] == "1") "开启" else "关闭"}")
            appendLine("• 双向固件 Profile：${if (kv["bidir"] == "1") "已启用 (0x303A:0x4012)" else "纯单向键盘"}")
            kv["csub"]?.let { appendLine("• 剪贴板 0x1237 订阅：$it（Notify/Indicate）") }
            kv["sn"]?.let { append("• 设备序号：$it") }
        }
    }

    // ==================== 离线电脑通过键盘释放 PC 脚本 ====================

    private fun showOfflineScriptDeployDialog() {
        val options = arrayOf(
            "Windows 10/11 离线引导脚本（约 12.7 KB 纯 ASCII）",
            "macOS 离线引导脚本（约 9.9 KB 纯 ASCII）"
        )
        AlertDialog.Builder(this)
            .setTitle("离线释放 PC 剪贴板脚本")
            .setItems(options) { _, which ->
                if (which == 0) {
                    confirmOfflineScriptDeploy(
                        assetPath = ASSET_WIN_BOOTSTRAP,
                        targetFileName = "Deploy_CareKey_Win.bat",
                        platformGuide = "1. 将 Windows 电脑切换为【英文输入法】；\n" +
                            "2. 在桌面新建文本文档并打开，把鼠标光标点进空白编辑区；\n" +
                            "3. 点下方「3秒后开始输出」，等全部打完后保存并把 .txt 改名为 Deploy_CareKey_Win.bat；\n" +
                            "4. 双击它，会自动校验防丢字并还原出 CareKey_Clipboard_Win.bat 立刻启动！"
                    )
                } else {
                    confirmOfflineScriptDeploy(
                        assetPath = ASSET_MAC_BOOTSTRAP,
                        targetFileName = "Deploy_CareKey_Mac.command",
                        platformGuide = "1. 将 Mac 切换为【英文输入法】；\n" +
                            "2. 打开「文本编辑」按 Shift+Cmd+T 切为纯文本（或在终端执行 cat > ~/Desktop/Deploy_CareKey_Mac.command）；\n" +
                            "3. 点下方「3秒后开始输出」，打完保存（终端按 Ctrl+D）后执行 chmod +x 并双击；\n" +
                            "4. 会自动校验防丢字并还原出 CareKey_Clipboard_Mac.command 立刻启动！"
                    )
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun confirmOfflineScriptDeploy(
        assetPath: String,
        targetFileName: String,
        platformGuide: String
    ) {
        val scriptText = runCatching {
            assets.open(assetPath).bufferedReader(Charsets.US_ASCII).use { it.readText() }
        }.getOrNull()
        if (scriptText.isNullOrBlank()) {
            Toast.makeText(this, "未找到内置脚本资源：$assetPath", Toast.LENGTH_LONG).show()
            return
        }
        val lines = scriptText.replace("\r\n", "\n").split('\n').dropLastWhile { it.isEmpty() }
        val speed = prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10)
        val speedHint = if (speed < 7) "\n\n提示：当前打字速度为 $speed 档，释放 10KB 脚本建议在设置调到 7–8 档会更快。" else ""

        AlertDialog.Builder(this)
            .setTitle("准备释放：$targetFileName")
            .setMessage(
                "内置纯 ASCII 自校验脚本（${lines.size} 行，${scriptText.length} 字符，自带 SHA-256 防丢字校验）。\n\n" +
                    platformGuide + speedHint
            )
            .setPositiveButton("3秒后开始输出") { _, _ ->
                startOfflineScriptDeployment(lines, targetFileName)
            }
            .setNeutralButton("复制源码") { _, _ ->
                PcClipboardStore.copyToSystemClipboard(this, scriptText)
                Toast.makeText(this, "已复制脚本源码到手机剪贴板", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun startOfflineScriptDeployment(lines: List<String>, targetFileName: String) {
        if (outputControl != null) {
            Toast.makeText(this, "当前已有输出任务正在进行，请先停止", Toast.LENGTH_SHORT).show()
            return
        }
        if (!BoardLink.isConnected()) {
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 开发板", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LiteConnectionActivity::class.java))
            return
        }
        switchTab(0)

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        outputPaused = false
        activeOutputIsBoard = true
        activeDeviceLabel = BoardLink.connectedName() ?: "ESP32-S3-Zero"
        activeTaskTitle = "释放 $targetFileName"
        activeUnitLabel = "行"
        sentCharacters = 0
        totalCharacters = lines.size

        control.onProgress = { sent, total ->
            runOnUiThread {
                if (generation == outputGeneration && outputControl === control) {
                    sentCharacters = sent
                    totalCharacters = total
                    if (!outputPaused) updateRunningState()
                }
            }
        }
        refreshOutputControls()

        sendJob = lifecycleScope.launch {
            try {
                for (sec in 3 downTo 1) {
                    control.checkpoint()
                    if (control.cancelled) throw CancellationException("Output stopped")
                    runOnUiThread {
                        sendingProgressLabel.text = "请把鼠标光标点进电脑记事本… ${sec}s"
                        sendingPercentText.text = "准备中"
                        sendingProgressBar.progress = 0
                    }
                    delay(1000)
                }

                val board = BoardLink.get(this@LiteKeyboardActivity)
                if (!board.isConnected()) error("开发板连接已断开")
                val speed = prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10)
                val spdResp = board.sendCommandAwait("SPEED:$speed")
                if (spdResp.startsWith("ERR")) error(spdResp)
                val modeResp = board.sendCommandAwait(
                    "UMOD:${prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK)}"
                )
                if (modeResp.startsWith("ERR")) error(modeResp)

                for ((index, line) in lines.withIndex()) {
                    control.checkpoint()
                    if (control.cancelled) throw CancellationException("Output stopped")
                    if (line.isNotEmpty()) {
                        // 整行发送纯 ASCII，显著减少 BLE RTT 往返耗时（每行 <= 76~500 字节，远小于固件 1200B 行缓冲）
                        val resp = board.sendCommandAwait("TEXT:$line", timeoutMs = 25_000)
                        if (resp.startsWith("ERR")) error(resp)
                    }
                    val enterResp = board.sendCommandAwait("KEY:ENTER", timeoutMs = 15_000)
                    if (enterResp.startsWith("ERR")) error(enterResp)
                    control.onProgress?.invoke(index + 1, lines.size)
                }
                finishOutput(generation, true, "脚本释放完成！请保存为 $targetFileName 并双击运行")
            } catch (error: CancellationException) {
                if (generation == outputGeneration && !control.cancelled) {
                    finishOutput(generation, false, "脚本释放已中断")
                }
            } catch (error: Exception) {
                finishOutput(generation, false, error.message ?: "脚本释放失败")
            }
        }
    }

    private fun formatSpeedLabel(level: Int): String = when {
        level <= 3 -> "$level 档 · 稳妥"
        level <= 7 -> "$level 档 · 推荐"
        level == 8 -> "$level 档 · 稳定上限"
        else -> "$level 档 · 极速"
    }

    private fun applySpeed(level: Int) {
        prefs.edit().putInt(KEY_SPEED_LEVEL, level).apply()
        KeyboardRuntime.hidProtocol()?.setSpeed(level)
        BoardLink.setSpeed(level)
        refreshModeBadge()
    }

    private fun applyUnicodeMode(mode: Int) {
        prefs.edit().putInt(KEY_UNICODE_MODE, mode).apply()
        KeyboardRuntime.hidProtocol()?.setUnicodeMode(mode)
        BoardLink.setUnicodeMode(mode)
        refreshModeBadge()
    }

    private fun refreshModeBadge() {
        val mode = prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK)
        val speed = prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10)
        val modeShort = when (mode) {
            TypingEngine.MODE_GBK -> "GBK"
            TypingEngine.MODE_HEX -> "Mac十六"
            TypingEngine.MODE_DECIMAL -> "十进制"
            else -> "Alt+X"
        }
        modeBadgeText.text = "$modeShort · ${speed}档"
    }

    // ==================== 普通文本发送与急停控制 ====================

    private fun handleSendButton() {
        val control = outputControl
        if (control != null) {
            if (outputPaused) resumeOutput()
            return
        }
        startOutputFromBeginning()
    }

    private fun startOutputFromBeginning() {
        val text = textInput.text.toString()
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        if (text.isBlank()) {
            Toast.makeText(this, "请先输入要发送的文字", Toast.LENGTH_SHORT).show()
            return
        }
        val terminal = OutputRouter.selected(this)
        if (!OutputRouter.isConnected(this, terminal)) {
            sendState.text = "尚未连接设备，请先连接"
            sendState.setTextColor(ContextCompat.getColor(this, R.color.glass_warn))
            Toast.makeText(this, "请先连接 ESP32-S3-Zero 或电脑", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LiteConnectionActivity::class.java))
            return
        }

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        outputPaused = false
        activeOutputIsBoard = terminal.isBoard
        activeDeviceLabel = connectedDeviceName() ?: terminal.displayName
        activeTaskTitle = "正在输入到电脑"
        activeUnitLabel = "字"
        sentCharacters = 0
        totalCharacters = text.codePointCount(0, text.length)
        control.onProgress = { sent, total ->
            runOnUiThread {
                if (generation == outputGeneration && outputControl === control) {
                    sentCharacters = sent
                    totalCharacters = total
                    if (!outputPaused) updateRunningState()
                }
            }
        }
        updateRunningState()
        refreshOutputControls()

        if (terminal.id == TerminalRegistry.PHONE_HID) {
            KeyboardRuntime.typeTextControlled(
                text = text,
                speed = prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10),
                control = control
            ) { success, message ->
                runOnUiThread { finishOutput(generation, success, message) }
            }
        } else {
            sendJob = lifecycleScope.launch {
                try {
                    sendToBoardControlled(text, control)
                    finishOutput(generation, true, "发送完成")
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
        val speedResponse = board.sendCommandAwait(
            "SPEED:${prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10)}"
        )
        if (speedResponse.startsWith("ERR")) error(speedResponse)
        val modeResponse = board.sendCommandAwait(
            "UMOD:${prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK)}"
        )
        if (modeResponse.startsWith("ERR")) error(modeResponse)
        val aalt = if (PcClipboardStore.isAsciiAltEnabled(this)) 1 else 0
        board.sendCommandAwait("ASCII_ALT:$aalt")

        val codePoints = text.codePoints().toArray()
        for ((index, codePoint) in codePoints.withIndex()) {
            control.checkpoint()
            if (control.cancelled) throw CancellationException("Output stopped")
            val character = String(Character.toChars(codePoint))
            val response = board.sendTextAwait(character)
            if (response.startsWith("ERR")) error(response)
            control.onProgress?.invoke(index + 1, codePoints.size)
        }
    }

    private fun pauseOutput() {
        val control = outputControl ?: return
        if (outputPaused) return
        control.paused = true
        outputPaused = true
        sendingProgressLabel.text = "已暂停 · $sentCharacters / $totalCharacters $activeUnitLabel"
        pauseToggleText.text = "继续"
        sendState.text = "已暂停输出，可点击继续或急停"
        sendState.setTextColor(ContextCompat.getColor(this, R.color.glass_warn))
    }

    private fun resumeOutput() {
        val control = outputControl ?: return
        if (!outputPaused) return
        control.paused = false
        outputPaused = false
        pauseToggleText.text = "暂停"
        updateRunningState()
    }

    private fun stopOutput(statusMessage: String = "已停止，再次发送将从头开始") {
        if (outputControl == null) return
        outputGeneration++
        outputControl?.cancel()
        sendJob?.cancel()
        sendJob = null
        if (activeOutputIsBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
        outputControl = null
        outputPaused = false
        sendState.text = statusMessage
        sendState.setTextColor(ContextCompat.getColor(this, R.color.glass_text_secondary))
        refreshOutputControls()
    }

    private fun clearInput() {
        if (outputControl != null) stopOutput("输出已停止，输入内容已清空")
        textInput.setText("")
        textInput.requestFocus()
        sendState.text = "输入内容已清空"
        sendState.setTextColor(ContextCompat.getColor(this, R.color.glass_text_secondary))
    }

    private fun finishOutput(generation: Int, success: Boolean, message: String) {
        if (generation != outputGeneration) return
        outputControl = null
        sendJob = null
        outputPaused = false
        sendState.text = if (success) {
            if (activeUnitLabel == "行") message
            else "发送完成：${sentCharacters.coerceAtLeast(totalCharacters)} / $totalCharacters 字"
        } else {
            message
        }
        sendState.setTextColor(
            ContextCompat.getColor(this, if (success) R.color.glass_ok else R.color.glass_danger)
        )
        refreshOutputControls()
    }

    private fun updateRunningState() {
        val pct = if (totalCharacters > 0) (sentCharacters * 100) / totalCharacters else 0
        sendingProgressLabel.text = "$activeTaskTitle · $sentCharacters / $totalCharacters $activeUnitLabel"
        sendingPercentText.text = "$pct%"
        sendingProgressBar.progress = pct
        sendState.text = "目标设备：$activeDeviceLabel"
        sendState.setTextColor(ContextCompat.getColor(this, R.color.glass_accent))
    }

    private fun refreshOutputControls() {
        val active = outputControl != null && !outputControl!!.cancelled
        idleActionRow.visibility = if (active) View.GONE else View.VISIBLE
        activeSendingCard.visibility = if (active) View.VISIBLE else View.GONE
        textInput.isEnabled = !active
        pauseToggleText.text = if (outputPaused) "继续" else "暂停"
    }

    // ==================== 双链路状态与剪贴板视图 ====================

    private fun refreshTerminalStatus() {
        if (!::blePillText.isInitialized) return
        val remembered = LiteConnectionMemory.load(this)
        val computerConnected = KeyboardRuntime.snapshot().connected
        val boardConnected = BoardLink.isConnected()
        val bidirReady = BoardLink.isClipboardBridgeReady()
        val usbMounted = BoardLink.isBoardUsbMounted()
        val receiveEnabled = PcClipboardStore.isReceiveEnabled(this)

        if (boardConnected) {
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.ESP32_S3))
        } else if (computerConnected) {
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.PHONE_HID))
        }

        when {
            boardConnected -> {
                bleDotView.setBackgroundResource(R.drawable.bg_glass_dot_ok)
                blePillText.text = shortenBoardName(BoardLink.connectedName())
                linkDivider.visibility = View.VISIBLE
                usbDotView.visibility = View.VISIBLE
                usbPillText.visibility = View.VISIBLE

                when (usbMounted) {
                    true -> {
                        usbDotView.setBackgroundResource(R.drawable.bg_glass_dot_ok)
                        usbPillText.text = if (bidirReady) "USB·双向" else "USB·单向"
                        usbPillText.setTextColor(ContextCompat.getColor(this, R.color.glass_ok))
                    }
                    false -> {
                        usbDotView.setBackgroundResource(R.drawable.bg_glass_dot_warn)
                        usbPillText.text = "未插电脑"
                        usbPillText.setTextColor(ContextCompat.getColor(this, R.color.glass_warn))
                    }
                    null -> {
                        usbDotView.setBackgroundResource(
                            if (bidirReady) R.drawable.bg_glass_dot_ok else R.drawable.bg_glass_dot_off
                        )
                        usbPillText.text = if (bidirReady) "双向" else "单向"
                        usbPillText.setTextColor(ContextCompat.getColor(this, R.color.glass_text_secondary))
                    }
                }
            }
            computerConnected -> {
                bleDotView.setBackgroundResource(R.drawable.bg_glass_dot_ok)
                blePillText.text = "${KeyboardRuntime.snapshot().deviceName ?: "已连电脑"} · 直连"
                linkDivider.visibility = View.GONE
                usbDotView.visibility = View.GONE
                usbPillText.visibility = View.GONE
            }
            silentReconnecting -> {
                bleDotView.setBackgroundResource(R.drawable.bg_glass_dot_warn)
                blePillText.text = "静默重连 ${shortenBoardName(remembered?.name)}…"
                linkDivider.visibility = View.GONE
                usbDotView.visibility = View.GONE
                usbPillText.visibility = View.GONE
            }
            remembered != null -> {
                bleDotView.setBackgroundResource(R.drawable.bg_glass_dot_off)
                blePillText.text = "点击重连 ${shortenBoardName(remembered.name)}"
                linkDivider.visibility = View.GONE
                usbDotView.visibility = View.GONE
                usbPillText.visibility = View.GONE
            }
            else -> {
                bleDotView.setBackgroundResource(R.drawable.bg_glass_dot_off)
                blePillText.text = "未连接设备 · 点击配对"
                linkDivider.visibility = View.GONE
                usbDotView.visibility = View.GONE
                usbPillText.visibility = View.GONE
            }
        }

        if (outputControl == null) {
            sendState.text = when {
                boardConnected && usbMounted == false ->
                    "手机已连开发板，但开发板 USB 尚未连接到电脑"
                boardConnected && bidirReady ->
                    "双链路正常（手机↔板子↔电脑）· 双向剪贴板就绪"
                boardConnected && BoardLink.hasClipboardCharacteristic() && !receiveEnabled ->
                    "双链路正常（仅单向）· 双向接收已在设置中关闭"
                boardConnected ->
                    "已连接开发板 · 可发送文字至电脑"
                computerConnected ->
                    "已直连电脑蓝牙，可以发送文字"
                silentReconnecting ->
                    "正在自动重连上次记住的 ESP32-S3-Zero…"
                else ->
                    "点击左上角药丸扫描并连接 ESP32-S3-Zero"
            }
            sendState.setTextColor(
                ContextCompat.getColor(
                    this,
                    when {
                        boardConnected && usbMounted == false -> R.color.glass_warn
                        boardConnected || computerConnected -> R.color.glass_text_secondary
                        silentReconnecting -> R.color.glass_accent
                        else -> R.color.glass_text_hint
                    }
                )
            )
        }
        refreshPcClipboardViews()
    }

    private fun shortenBoardName(raw: String?): String {
        if (raw.isNullOrBlank()) return "ESP32"
        val dash = raw.lastIndexOf('-')
        if (raw.contains("ESP32", ignoreCase = true) && dash in 1 until raw.length - 1) {
            return "ESP32-${raw.substring(dash + 1)}"
        }
        return raw
    }

    private fun refreshPcClipboardViews() {
        if (!::pcClipPreview.isInitialized) return
        val boardConnected = BoardLink.isConnected()
        val bidirReady = BoardLink.isClipboardBridgeReady()
        val receiveEnabled = PcClipboardStore.isReceiveEnabled(this)
        val autoCopy = PcClipboardStore.isAutoCopyEnabled(this)
        val latest = PcClipboardStore.latest()
        val items = PcClipboardStore.allItems()

        when {
            bidirReady -> {
                pcClipBadge.text = if (autoCopy) "已自动复制" else "双向就绪"
                pcClipBadge.setBackgroundResource(R.drawable.bg_glass_badge_ok)
                pcClipBadge.setTextColor(ContextCompat.getColor(this, R.color.glass_ok))
            }
            boardConnected && !receiveEnabled -> {
                pcClipBadge.text = "已关闭接收"
                pcClipBadge.setBackgroundResource(R.drawable.bg_glass_chip)
                pcClipBadge.setTextColor(ContextCompat.getColor(this, R.color.glass_warn))
            }
            boardConnected -> {
                pcClipBadge.text = "单向固件"
                pcClipBadge.setBackgroundResource(R.drawable.bg_glass_chip)
                pcClipBadge.setTextColor(ContextCompat.getColor(this, R.color.glass_text_secondary))
            }
            else -> {
                pcClipBadge.text = if (receiveEnabled) "等待连接" else "已关闭"
                pcClipBadge.setBackgroundResource(R.drawable.bg_glass_chip)
                pcClipBadge.setTextColor(ContextCompat.getColor(this, R.color.glass_text_hint))
            }
        }

        val err = PcClipboardStore.lastError()
        if (latest != null) {
            val timeStr = if (latest.timestampMs > 0L) {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(latest.timestampMs))
            } else {
                "刚刚"
            }
            pcClipTitle.text = "来自电脑 · $timeStr"
            pcClipPreview.text = latest.text
            pcClipPreview.setTextColor(ContextCompat.getColor(this, R.color.glass_text_primary))
            pcClipMeta.text = err ?: "${latest.text.length} 字 · 点击查看全部 ${items.size} 条历史"
        } else {
            pcClipTitle.text = "来自电脑剪贴板"
            pcClipPreview.text = "电脑选中文字按 Ctrl+Alt+C 即可自动传到这里"
            pcClipPreview.setTextColor(ContextCompat.getColor(this, R.color.glass_text_hint))
            pcClipMeta.text = err ?: if (autoCopy) "前台自动写入手机剪贴板" else "仅存入收件箱（不覆盖手机剪贴板）"
        }

        val hasLatest = latest != null
        pcClipCopyBtn.isEnabled = hasLatest
        pcClipCopyBtn.alpha = if (hasLatest) 1f else 0.45f
        pcClipFillBtn.isEnabled = hasLatest
        pcClipFillBtn.alpha = if (hasLatest) 1f else 0.45f

        if (currentTab == 0 && latest != null && latest.id > lastSeenClipId) {
            navInboxDot.visibility = View.VISIBLE
        } else if (currentTab == 1) {
            navInboxDot.visibility = View.GONE
            if (latest != null) lastSeenClipId = latest.id
        }

        inboxBanner.text = when {
            bidirReady -> "双向通道已就绪 · 电脑按 Ctrl+Alt+C（Mac 按 Control+Option+C）复制即发"
            !receiveEnabled -> "已关闭双向接收（BLE 0x1237 已退订）· 点右上角「开关」可随时重新开启"
            boardConnected -> "当前连接的开发板未提供 0x1237（单向键盘固件）"
            else -> "连上双向固件 ESP32-S3-Zero 后即可接收电脑剪贴板"
        }
        inboxAdapter.submitList(items)
        inboxRecycler.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        inboxEmptyView.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun copyLatestPcClipboard() {
        val item = PcClipboardStore.latest() ?: return
        val ok = PcClipboardStore.copyToSystemClipboard(this, item.text)
        Toast.makeText(
            this,
            if (ok) "已复制到手机剪贴板（${item.text.length} 字）" else "写入系统剪贴板失败",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun fillLatestPcClipboardToInput() {
        val item = PcClipboardStore.latest() ?: return
        fillTextToInput(item.text)
    }

    private fun fillTextToInput(text: String) {
        if (outputControl != null) {
            Toast.makeText(this, "正在发送中，请先停止后再填入", Toast.LENGTH_SHORT).show()
            return
        }
        textInput.setText(text)
        textInput.setSelection(text.length)
        textInput.requestFocus()
        Toast.makeText(this, "已填入输入框（${text.length} 字）", Toast.LENGTH_SHORT).show()
    }

    private fun handleIncomingClipboardIntent(intent: Intent?) {
        val text = intent?.getStringExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_TEXT) ?: return
        intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_TEXT)
        if (text.isEmpty()) return
        val ok = PcClipboardStore.copyToSystemClipboard(this, text)
        val msg = if (ok) "已复制到手机剪贴板（${text.length} 字）" else "写入剪贴板失败，请在收件箱点复制"
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        refreshPcClipboardViews()
    }

    // ==================== 内联横向常用语胶囊 ====================

    private fun refreshPhraseChips() {
        phraseChipsContainer.removeAllViews()
        val phrases = loadPhrases()
        val density = resources.displayMetrics.density
        val padH = (12 * density).toInt()
        val chipH = (32 * density).toInt()
        val marginEnd = (8 * density).toInt()

        phrases.forEachIndexed { idx, phrase ->
            val label = if (phrase.length > 10) phrase.substring(0, 10) + "…" else phrase
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(ContextCompat.getColor(context, R.color.glass_text_primary))
                setBackgroundResource(R.drawable.bg_glass_chip)
                gravity = android.view.Gravity.CENTER
                setPadding(padH, 0, padH, 0)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    chipH
                ).apply { setMargins(0, 0, marginEnd, 0) }
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    insertPhrase(phrase)
                }
                setOnLongClickListener {
                    showPhraseActions(idx)
                    true
                }
            }
            phraseChipsContainer.addView(chip)
        }

        val addChip = TextView(this).apply {
            text = "+ 常用语"
            textSize = 12f
            setTextColor(ContextCompat.getColor(context, R.color.glass_accent))
            setBackgroundResource(R.drawable.bg_glass_chip)
            gravity = android.view.Gravity.CENTER
            setPadding(padH, 0, padH, 0)
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                chipH
            )
            setOnClickListener { showPhraseEditor(-1) }
        }
        phraseChipsContainer.addView(addChip)
    }

    private fun showPhraseActions(index: Int) {
        val phrases = loadPhrases().toMutableList()
        val phrase = phrases.getOrNull(index) ?: return
        AlertDialog.Builder(this)
            .setTitle("常用语操作")
            .setMessage(phrase)
            .setPositiveButton("修改") { _, _ -> showPhraseEditor(index) }
            .setNeutralButton("删除") { _, _ ->
                phrases.removeAt(index)
                savePhrases(phrases)
                refreshPhraseChips()
                Toast.makeText(this, "常用语已删除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showPhraseEditor(index: Int) {
        val phrases = loadPhrases().toMutableList()
        val input = EditText(this).apply {
            setText(phrases.getOrNull(index).orEmpty())
            hint = "输入常用语（点击即可快捷插入，长按可编辑）"
            setSingleLine(false)
            minLines = 2
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        AlertDialog.Builder(this)
            .setTitle(if (index >= 0) "修改常用语" else "新增常用语")
            .setView(input)
            .setPositiveButton("保存") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isNotEmpty()) {
                    if (index >= 0) phrases[index] = value else phrases.add(value)
                    savePhrases(phrases)
                    refreshPhraseChips()
                    Toast.makeText(this, "常用语已保存", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun loadPhrases(): List<String> = runCatching {
        val array = JSONArray(prefs.getString(KEY_PHRASES, "[]"))
        buildList {
            for (index in 0 until array.length()) {
                val value = array.optString(index).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }.getOrDefault(emptyList())

    private fun savePhrases(phrases: List<String>) {
        val array = JSONArray()
        phrases.forEach(array::put)
        prefs.edit().putString(KEY_PHRASES, array.toString()).apply()
    }

    private fun insertPhrase(phrase: String) {
        val editable = textInput.text
        val start = textInput.selectionStart.coerceAtLeast(0)
        val end = textInput.selectionEnd.coerceAtLeast(0)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val prefix = if (from > 0 && editable[from - 1] != ' ' && editable[from - 1] != '\n') " " else ""
        val suffix = if (to < editable.length && editable[to] != ' ' && editable[to] != '\n') " " else ""
        editable.replace(from, to, prefix + phrase + suffix)
        textInput.setSelection(from + prefix.length + phrase.length)
        textInput.requestFocus()
    }

    private fun connectedDeviceName(): String? = when {
        KeyboardRuntime.snapshot().connected -> KeyboardRuntime.snapshot().deviceName
        BoardLink.isConnected() -> BoardLink.connectedName()
        else -> LiteConnectionMemory.load(this)?.name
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

    private class PcClipboardAdapter(
        private val onCopy: (ReceivedClipboardItem) -> Unit,
        private val onFill: (ReceivedClipboardItem) -> Unit,
        private val onDelete: (ReceivedClipboardItem) -> Unit,
        private val onCardClick: (ReceivedClipboardItem) -> Unit
    ) : RecyclerView.Adapter<PcClipboardAdapter.Holder>() {

        private val items = ArrayList<ReceivedClipboardItem>()
        private val timeFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

        fun submitList(newItems: List<ReceivedClipboardItem>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_pc_clipboard_card, parent, false)
            return Holder(view)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.time.text = if (item.timestampMs > 0L) {
                timeFormat.format(Date(item.timestampMs))
            } else {
                "刚刚"
            }
            holder.length.text = "${item.text.length} 字"
            holder.text.text = item.text
            holder.itemView.setOnClickListener { onCardClick(item) }
            holder.copyBtn.setOnClickListener { onCopy(item) }
            holder.fillBtn.setOnClickListener { onFill(item) }
            holder.deleteBtn.setOnClickListener { onDelete(item) }
        }

        class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val time: TextView = itemView.findViewById(R.id.clipCardTime)
            val length: TextView = itemView.findViewById(R.id.clipCardLength)
            val text: TextView = itemView.findViewById(R.id.clipCardText)
            val copyBtn: View = itemView.findViewById(R.id.clipCardCopyBtn)
            val fillBtn: View = itemView.findViewById(R.id.clipCardFillBtn)
            val deleteBtn: View = itemView.findViewById(R.id.clipCardDeleteBtn)
        }
    }
}
