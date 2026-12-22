package com.hidble.phonekeyboard

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArraySet

data class KeyboardSnapshot(
    val registered: Boolean = false,
    val connected: Boolean = false,
    val deviceName: String? = null
)

/**
 * 全 App 共享的手机直连蓝牙 HID 会话。
 */
object KeyboardRuntime {
    private const val PREFS_NAME = "hidble_prefs"
    private const val KEY_SPEED_LEVEL = "speed_level"
    private const val KEY_UNICODE_MODE = "unicode_mode"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var manager: HidDeviceManager? = null
    private var protocol: HidProtocol? = null
    private var typingEngine: TypingEngine? = null
    private var appContext: Context? = null
    private val stateListeners = CopyOnWriteArraySet<(KeyboardSnapshot) -> Unit>()
    private val errorListeners = CopyOnWriteArraySet<(String) -> Unit>()

    @Volatile
    var registered: Boolean = false
        private set

    @Volatile
    var connected: Boolean = false
        private set

    @Volatile
    var connectedDeviceName: String? = null
        private set

    fun snapshot(): KeyboardSnapshot = KeyboardSnapshot(
        registered = registered,
        connected = connected,
        deviceName = connectedDeviceName
    )

    fun initialize(context: Context) {
        val app = context.applicationContext
        synchronized(this) {
            if (manager != null) return
            appContext = app
            val hidManager = HidDeviceManager(app)
            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val engine = TypingEngine(
                send = { report -> hidManager.sendReport(report) },
                onSendInterrupted = { sent ->
                    LogStore.append("输出中断：电脑连接可能已断开（已输入 $sent 字）")
                }
            ).apply {
                speedLevel = prefs.getInt(KEY_SPEED_LEVEL, TypingEngine.DEFAULT_SPEED_LEVEL).coerceIn(1, 10)
                unicodeMode = TypingEngine.sanitizeMode(prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK))
                onGbkNumLockWarning = {
                    LogStore.append("Windows GBK 模式需要目标电脑开启 NumLock")
                }
            }
            manager = hidManager
            protocol = HidProtocol(engine)
            typingEngine = engine

            hidManager.onAppStatusChanged = { isRegistered ->
                registered = isRegistered
                if (!isRegistered) {
                    connected = false
                    connectedDeviceName = null
                }
                if (isRegistered) {
                    startForegroundService(app)
                } else {
                    stopForegroundService(app)
                }
                notifyState()
            }
            hidManager.onConnectionStateChanged = { device, state ->
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        connected = true
                        connectedDeviceName = safeBluetoothDeviceName(device) ?: "目标电脑"
                        LogStore.append("已连接电脑：$connectedDeviceName")
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        connected = false
                        connectedDeviceName = null
                        protocol?.resetHostLedState()
                        LogStore.append("电脑连接已断开")
                    }
                }
                notifyState()
            }
            hidManager.onError = { error ->
                LogStore.append("蓝牙错误：$error")
                errorListeners.forEach { l -> runCatching { l(error) } }
                notifyState()
            }
            hidManager.onLedState = { led -> protocol?.onLedReport(led) }
            hidManager.init()
        }
    }

    fun addStateListener(listener: (KeyboardSnapshot) -> Unit) {
        stateListeners.add(listener)
        listener(snapshot())
    }

    fun removeStateListener(listener: (KeyboardSnapshot) -> Unit) {
        stateListeners.remove(listener)
    }

    fun addErrorListener(listener: (String) -> Unit) {
        errorListeners.add(listener)
    }

    fun removeErrorListener(listener: (String) -> Unit) {
        errorListeners.remove(listener)
    }

    fun hidProtocol(): HidProtocol? = protocol

    fun refreshConnection() {
        manager?.init()
        manager?.reconnectIfNeeded()
        val app = appContext
        if (registered && app != null && InpatientApplication.isAppInForeground()) {
            startForegroundService(app)
        }
    }

    fun enable() {
        manager?.register()
    }

    fun disable() {
        manager?.unregister()
        manager?.disconnect()
        registered = false
        connected = false
        connectedDeviceName = null
        appContext?.let { stopForegroundService(it) }
        notifyState()
    }

    fun lastComputerAddress(): String? = manager?.lastHostAddress()

    fun connectComputer(device: android.bluetooth.BluetoothDevice) {
        manager?.connect(device)
    }

    fun sendQuickKey(keyName: String): Boolean {
        val proto = protocol ?: return false
        if (!connected) return false
        scope.launch { runCatching { proto.pressKeyByName(keyName) } }
        return true
    }

    fun sendQuickMod(combo: String): Boolean {
        val proto = protocol ?: return false
        if (!connected) return false
        scope.launch { runCatching { proto.pressComboString(combo) } }
        return true
    }

    fun typeTextControlled(
        text: String,
        speed: Int,
        control: TextOutputControl,
        unicodeMode: Int? = null,
        onFinished: (Boolean, String) -> Unit
    ): kotlinx.coroutines.Job? {
        val engine = typingEngine
        if (engine == null || !connected) {
            mainHandler.post { onFinished(false, "尚未连接到电脑") }
            return null
        }
        val clampedSpeed = speed.coerceIn(1, 10)
        val sanitizedMode = unicodeMode?.let { TypingEngine.sanitizeMode(it) }
        return scope.launch {
            runCatching {
                engine.typeText(
                    text = text,
                    control = control,
                    speedOverride = clampedSpeed,
                    unicodeModeOverride = sanitizedMode
                )
            }
                .onSuccess {
                    mainHandler.post { onFinished(true, "输出完成") }
                }
                .onFailure { error ->
                    val msg = if (control.cancelled) "输出已停止" else (error.message ?: "输出失败")
                    mainHandler.post { onFinished(false, msg) }
                }
        }
    }

    suspend fun typeTextControlledSuspend(
        text: String,
        speed: Int,
        control: TextOutputControl,
        unicodeMode: Int? = null
    ) {
        val engine = typingEngine ?: error("直连蓝牙键盘尚未初始化")
        if (!connected) error("手机蓝牙尚未连接到电脑")
        engine.typeText(
            text = text,
            control = control,
            speedOverride = speed.coerceIn(1, 10),
            unicodeModeOverride = unicodeMode?.let { TypingEngine.sanitizeMode(it) }
        )
    }

    fun releaseAll() {
        protocol?.releaseAll()
    }

    private fun notifyState() {
        val state = snapshot()
        stateListeners.forEach { it(state) }
    }

    @SuppressLint("MissingPermission")
    private fun safeBluetoothDeviceName(device: BluetoothDevice?): String? =
        runCatching { device?.name }.getOrNull()

    private fun hasBluetoothConnectPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    private fun startForegroundService(context: Context) {
        // Android 12+ 后台不可直接启动前台服务，Android 14+ 需已授予 BLUETOOTH_CONNECT
        if (!InpatientApplication.isAppInForeground()) return
        if (!hasBluetoothConnectPermission(context)) return
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, HidKeyboardService::class.java)
            )
        }
    }

    private fun stopForegroundService(context: Context) {
        runCatching { context.stopService(Intent(context, HidKeyboardService::class.java)) }
    }
}
