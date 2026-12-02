package com.hidble.phonekeyboard

import android.Manifest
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

    // Tab 容器与底部导航
    private lateinit var tabWorkspace: View
    private lateinit var tabInbox: View
    private lateinit var navInputTab: TextView
    private lateinit var navInboxTab: View
    private lateinit var navInboxLabel: TextView
    private lateinit var navInboxDot: View

    // 顶部状态药丸
    private lateinit var statusPill: View
    private lateinit var connectionDotView: View
    private lateinit var terminalPillText: TextView
    private lateinit var settingsPill: View
    private lateinit var modeBadgeText: TextView

    // 输入工作区与动态发送控制
    private lateinit var charCountText: TextView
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

    private var outputControl: TextOutputControl? = null
    private var sendJob: Job? = null
    private var outputGeneration = 0
    private var outputPaused = false
    private var activeOutputIsBoard = false
    private var activeDeviceLabel = ""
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
            onConnectionStateChanged = { runOnUiThread { refreshTerminalStatus() } }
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
                    sendState.text = "连接提示：$message"
                    sendState.setTextColor(ContextCompat.getColor(this@LiteKeyboardActivity, R.color.glass_danger))
                }
            }
        }
        OutputRouter.applySettingsToBoard(this)
        refreshTerminalStatus()
        refreshPcClipboardViews()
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
        connectionDotView = findViewById(R.id.liteConnectionDotView)
        terminalPillText = findViewById(R.id.liteTerminalPillText)
        settingsPill = findViewById(R.id.liteSettingsPill)
        modeBadgeText = findViewById(R.id.liteModeBadgeText)

        charCountText = findViewById(R.id.liteCharCountText)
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

        // Android 12+ 启用窗口级真实高斯背景模糊，低版本自然平滑半透明退化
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

        // 3) 双向剪贴板接收总开关（实时同步取消/恢复 BLE 0x1237 订阅）
        val bidirSwitch = view.findViewById<MaterialSwitch>(R.id.sheetBidirSwitch)
        val autoCopySwitch = view.findViewById<MaterialSwitch>(R.id.sheetAutoCopySwitch)

        bidirSwitch.isChecked = PcClipboardStore.isReceiveEnabled(this)
        autoCopySwitch.isChecked = PcClipboardStore.isAutoCopyEnabled(this)
        autoCopySwitch.isEnabled = bidirSwitch.isChecked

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

        // 4) 外观主题三段切换（晨雾白 / 曜石黑 / 跟随系统）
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

    // ==================== 发送与急停控制 ====================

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
        sendingProgressLabel.text = "已暂停 · $sentCharacters / $totalCharacters 字"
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
            "发送完成：${sentCharacters.coerceAtLeast(totalCharacters)} / $totalCharacters 字"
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
        sendingProgressLabel.text = "正在输入到电脑 · $sentCharacters / $totalCharacters 字"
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

    // ==================== 状态刷新与剪贴板视图 ====================

    private fun refreshTerminalStatus() {
        if (!::terminalPillText.isInitialized) return
        val remembered = LiteConnectionMemory.load(this)
        val computerConnected = KeyboardRuntime.snapshot().connected
        val boardConnected = BoardLink.isConnected()
        val bidirReady = BoardLink.isClipboardBridgeReady()
        val receiveEnabled = PcClipboardStore.isReceiveEnabled(this)

        if (boardConnected) {
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.ESP32_S3))
        } else if (computerConnected) {
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.PHONE_HID))
        }

        val shortBoardName = shortenBoardName(BoardLink.connectedName())
        when {
            boardConnected && bidirReady -> {
                connectionDotView.setBackgroundResource(R.drawable.bg_glass_dot_ok)
                terminalPillText.text = "$shortBoardName · 双向"
            }
            boardConnected -> {
                connectionDotView.setBackgroundResource(
                    if (BoardLink.hasClipboardCharacteristic() && !receiveEnabled) {
                        R.drawable.bg_glass_dot_warn
                    } else {
                        R.drawable.bg_glass_dot_ok
                    }
                )
                terminalPillText.text = "$shortBoardName · 仅单向"
            }
            computerConnected -> {
                connectionDotView.setBackgroundResource(R.drawable.bg_glass_dot_ok)
                terminalPillText.text = "${KeyboardRuntime.snapshot().deviceName ?: "已连电脑"} · 直连"
            }
            remembered != null -> {
                connectionDotView.setBackgroundResource(R.drawable.bg_glass_dot_off)
                terminalPillText.text = "点击重连 ${shortenBoardName(remembered.name)}"
            }
            else -> {
                connectionDotView.setBackgroundResource(R.drawable.bg_glass_dot_off)
                terminalPillText.text = "未连接设备 · 点击配对"
            }
        }

        if (outputControl == null) {
            sendState.text = when {
                boardConnected && bidirReady -> "已就绪 · 支持蓝牙打字与电脑剪贴板双向回传"
                boardConnected && BoardLink.hasClipboardCharacteristic() && !receiveEnabled ->
                    "已就绪（仅单向）· 双向剪贴板已在设置中关闭"
                boardConnected -> "已就绪 · 当前开发板为单向键盘固件"
                computerConnected -> "已直连电脑蓝牙，可以发送文字"
                else -> "点击左上角药丸扫描并连接 ESP32-S3-Zero"
            }
            sendState.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (boardConnected || computerConnected) R.color.glass_text_secondary else R.color.glass_text_hint
                )
            )
        }
        refreshPcClipboardViews()
    }

    private fun shortenBoardName(raw: String?): String {
        if (raw.isNullOrBlank()) return "ESP32-Zero"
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

        // 更新首页紧凑卡片徽章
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

        // 更新底部收件箱角标
        if (currentTab == 0 && latest != null && latest.id > lastSeenClipId) {
            navInboxDot.visibility = View.VISIBLE
        } else if (currentTab == 1) {
            navInboxDot.visibility = View.GONE
            if (latest != null) lastSeenClipId = latest.id
        }

        // 更新收件箱横幅与列表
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
