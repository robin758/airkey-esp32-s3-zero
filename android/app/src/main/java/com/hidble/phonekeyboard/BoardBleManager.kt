package com.hidble.phonekeyboard

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout

data class BoardLinkSnapshot(
    val connected: Boolean = false,
    val address: String? = null,
    val deviceName: String? = null,
    val usbMounted: Boolean? = null,
    val hasClipboardChar: Boolean = false,
    val clipboardSubscribed: Boolean = false
)

/**
 * 外接键盘板（ESP32-S3）BLE 客户端。
 *
 * 板子对外提供与 Pico 方案一致的协议：
 *   Service  00001234-0000-1000-8000-00805f9b34fb
 *   写特征   00001235-...（App -> 板子，命令以 \n 结束）
 *   通知特征 00001236-...（板子 -> App，OK / ERR:xxx / STATUS:READY）
 *
 * 板子内部有 512KB PSRAM 缓冲，App 可以高速整段发送文本，由板子按速度控速输出成 HID 键盘报文。
 */
@SuppressLint("MissingPermission")
class BoardBleManager(private val context: Context) {

    companion object {
        private const val TAG = "BoardBleManager"
        private const val SCAN_TIMEOUT_MS = 30_000L
        private const val CONNECTION_TIMEOUT_MS = 15_000L

        @JvmField val SERVICE_UUID: UUID = UUID.fromString("00001234-0000-1000-8000-00805f9b34fb")
        @JvmField val CMD_CHAR_UUID: UUID = UUID.fromString("00001235-0000-1000-8000-00805f9b34fb")
        @JvmField val NOTIFY_CHAR_UUID: UUID = UUID.fromString("00001236-0000-1000-8000-00805f9b34fb")
        @JvmField val CLIPBOARD_CHAR_UUID: UUID = UUID.fromString("00001237-0000-1000-8000-00805f9b34fb")
        private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        private const val SUB_STEP_NONE = 0
        private const val SUB_STEP_STATUS = 1
        private const val SUB_STEP_CLIPBOARD = 2
        private const val SUB_STEP_CLIPBOARD_TOGGLE_ON = 3
        private const val SUB_STEP_CLIPBOARD_TOGGLE_OFF = 4

        /** 板子默认广播名（可同时用服务 UUID 匹配） */
        const val BOARD_NAME_HINT = "ESP32蓝牙键盘终端-0001"
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter = bluetoothManager.adapter
    private val handler = Handler(Looper.getMainLooper())

    private var gatt: BluetoothGatt? = null
    private var cmdCharacteristic: BluetoothGattCharacteristic? = null
    private var notifyCharacteristic: BluetoothGattCharacteristic? = null
    private var clipboardCharacteristic: BluetoothGattCharacteristic? = null

    private var scanning = false
    private var ready = false
    private var clipboardSubscribed = false
    private var usbMounted: Boolean? = null
    private var pendingSubscribeStep = SUB_STEP_NONE
    private var connectedAddress: String? = null
    private var connectedDeviceName: String? = null
    private var pendingAddress: String? = null
    private var pendingCommandAck: CompletableDeferred<String>? = null
    private var mtu = 20
    private var writing = false
    private val writeQueue = ArrayDeque<ByteArray>()

    private val _state = MutableStateFlow(BoardLinkSnapshot())
    val state: StateFlow<BoardLinkSnapshot> = _state.asStateFlow()

    var onConnectionStateChanged: ((Boolean) -> Unit)? = null
    var onScanStateChanged: ((Boolean) -> Unit)? = null
    var onDeviceFound: ((BluetoothDevice, Int, String?) -> Unit)? = null
    var onDataReceived: ((String) -> Unit)? = null
    var onClipboardPacketReceived: ((ByteArray) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    private fun publishState() {
        _state.value = BoardLinkSnapshot(
            connected = ready,
            address = connectedAddress,
            deviceName = connectedDeviceName,
            usbMounted = if (ready) usbMounted else null,
            hasClipboardChar = ready && clipboardCharacteristic != null,
            clipboardSubscribed = ready && clipboardSubscribed
        )
    }

    private val connectionTimeout = Runnable {
        if (!ready && gatt != null) {
            failConnection("连接 ${pendingAddress ?: "外接板"} 超时，请确认板子已运行桥接固件")
        }
    }

    fun isBleAvailable(): Boolean = bluetoothAdapter != null && bluetoothAdapter.isEnabled

    fun startScan() {
        if (!isBleAvailable()) { onError?.invoke("蓝牙不可用或未开启"); return }
        if (scanning) return
        scanning = true
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()
        try {
            val scanner = bluetoothAdapter?.bluetoothLeScanner
            if (scanner == null) {
                scanning = false
                onScanStateChanged?.invoke(false)
                onError?.invoke("BLE 扫描器不可用，请重新开启蓝牙")
                return
            }
            scanner.startScan(null, settings, scanCallback)
            onScanStateChanged?.invoke(true)
        } catch (e: SecurityException) {
            onError?.invoke("蓝牙权限被拒绝: ${e.message}")
            scanning = false
            onScanStateChanged?.invoke(false)
            return
        } catch (e: Exception) {
            onError?.invoke("启动 BLE 扫描失败: ${e.message}")
            scanning = false
            onScanStateChanged?.invoke(false)
            return
        }
        handler.postDelayed({ stopScan() }, SCAN_TIMEOUT_MS)
        Log.d(TAG, "BLE scan started")
    }

    fun stopScan() {
        if (!scanning) return
        scanning = false
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (e: Exception) {
            Log.e(TAG, "stopScan failed", e)
        }
        onScanStateChanged?.invoke(false)
        Log.d(TAG, "BLE scan stopped")
    }

    fun connect(device: BluetoothDevice) {
        stopScan()
        closeCurrentGatt()
        ready = false
        mtu = 20
        pendingAddress = device.address
        val displayLabel = try {
            device.name?.takeIf { it.isNotBlank() }
        } catch (_: SecurityException) {
            null
        } ?: device.address
        LogStore.startNewSession("连接开发板 $displayLabel (${device.address})")
        try {
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            if (gatt == null) {
                failConnection("系统无法创建 BLE 连接")
                return
            }
            handler.removeCallbacks(connectionTimeout)
            handler.postDelayed(connectionTimeout, CONNECTION_TIMEOUT_MS)
            Log.d(TAG, "Connecting to ${device.address}")
        } catch (e: SecurityException) {
            pendingAddress = null
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "蓝牙权限被拒绝：${e.message}")
            onError?.invoke("蓝牙权限被拒绝: ${e.message}")
        } catch (e: Exception) {
            failConnection("发起连接失败: ${e.message}")
        }
    }

    fun disconnect() {
        val hadActive = ready || pendingAddress != null || gatt != null
        handler.removeCallbacks(connectionTimeout)
        writeQueue.clear()
        writing = false
        ready = false
        clipboardSubscribed = false
        usbMounted = null
        pendingSubscribeStep = SUB_STEP_NONE
        PcClipboardStore.resetAssembler()
        pendingAddress = null
        connectedAddress = null
        connectedDeviceName = null
        pendingCommandAck?.cancel(CancellationException("Board disconnected"))
        pendingCommandAck = null
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "disconnect error", e)
        }
        gatt = null
        cmdCharacteristic = null
        notifyCharacteristic = null
        clipboardCharacteristic = null
        publishState()
        if (hadActive) {
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.INFO, "已主动断开与开发板的蓝牙连接")
        }
    }

    fun isConnected(): Boolean = ready
    fun isClipboardBridgeReady(): Boolean = ready && clipboardSubscribed
    fun hasClipboardCharacteristic(): Boolean = ready && clipboardCharacteristic != null
    fun isUsbMounted(): Boolean? = if (ready) usbMounted else null
    fun currentAddress(): String? = connectedAddress
    fun currentDeviceName(): String? = connectedDeviceName

    /**
     * 运行时同步开启/关闭 BLE 0x1237 订阅（不中断键盘连接）。
     * 关闭后写入 CCCD = DISABLE_NOTIFICATION_VALUE，ESP32 会立刻感知并向 PC 回报未订阅状态。
     */
    @Synchronized
    fun setClipboardReceiveEnabled(enabled: Boolean): Boolean {
        val currentGatt = gatt ?: return false
        val clip = clipboardCharacteristic ?: return false
        if (!ready) return false
        if (enabled && clipboardSubscribed) return true
        if (!enabled && !clipboardSubscribed) return true

        val descriptor = clip.getDescriptor(CCCD_UUID) ?: return false
        if (enabled) {
            if (!currentGatt.setCharacteristicNotification(clip, true)) return false
            val props = clip.properties
            val cccdValue = if ((props and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) {
                BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            } else {
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            }
            pendingSubscribeStep = SUB_STEP_CLIPBOARD_TOGGLE_ON
            val ok = writeCccdDescriptor(currentGatt, descriptor, cccdValue)
            if (!ok) pendingSubscribeStep = SUB_STEP_NONE
            return ok
        } else {
            PcClipboardStore.resetAssembler()
            currentGatt.setCharacteristicNotification(clip, false)
            pendingSubscribeStep = SUB_STEP_CLIPBOARD_TOGGLE_OFF
            val ok = writeCccdDescriptor(currentGatt, descriptor, BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE)
            if (!ok) {
                pendingSubscribeStep = SUB_STEP_NONE
                clipboardSubscribed = false
                publishState()
                handler.post { onConnectionStateChanged?.invoke(true) }
            }
            return ok
        }
    }

    /** 发送一条协议命令（自动按 MTU 分包，行尾补 \n） */
    @Synchronized
    fun sendCommand(command: String) {
        val characteristic = cmdCharacteristic
        if (characteristic == null) { onError?.invoke("外接键盘板未连接"); return }
        val payload = (command + "\n").toByteArray(Charsets.UTF_8)
        val chunkSize = (mtu - 3).coerceIn(20, 244)
        var offset = 0
        while (offset < payload.size) {
            val end = minOf(offset + chunkSize, payload.size)
            writeQueue.addLast(payload.copyOfRange(offset, end))
            offset = end
        }
        writeNext(characteristic)
    }

    /**
     * STOP 必须插队：清除尚未发出的 TEXT，并先用换行结束当前分片，
     * 让板子能够立即识别 STOP 而不是排在全部文字后面。
     */
    @Synchronized
    fun stopOutput(): Boolean {
        val characteristic = cmdCharacteristic ?: run {
            onError?.invoke("外接键盘板未连接")
            return false
        }
        pendingCommandAck?.cancel(CancellationException("Board output stopped"))
        pendingCommandAck = null
        writeQueue.clear()
        val payload = "\nSTOP\n".toByteArray(Charsets.UTF_8)
        val chunkSize = (mtu - 3).coerceIn(20, 244)
        var offset = 0
        while (offset < payload.size) {
            val end = minOf(offset + chunkSize, payload.size)
            writeQueue.addLast(payload.copyOfRange(offset, end))
            offset = end
        }
        writeNext(characteristic)
        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.WARN, "已向开发板下发急停指令 (STOP)")
        return true
    }

    @Synchronized
    private fun writeNext(characteristic: BluetoothGattCharacteristic) {
        if (writing || writeQueue.isEmpty()) return
        val chunk = writeQueue.removeFirst()
        writing = true
        try {
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            characteristic.value = chunk
            val ok = gatt?.writeCharacteristic(characteristic) == true
            if (!ok) { writing = false; onError?.invoke("发送命令失败") }
        } catch (e: Exception) {
            writing = false
            onError?.invoke("发送命令出错: ${e.message}")
        }
    }

    private fun writeNextIfReady() {
        cmdCharacteristic?.let { writeNext(it) }
    }

    private fun markReady(connectedGatt: BluetoothGatt) {
        if (connectedGatt !== gatt) return
        handler.removeCallbacks(connectionTimeout)
        ready = true
        connectedAddress = connectedGatt.device.address
        connectedDeviceName = try {
            connectedGatt.device.name?.takeIf { it.isNotBlank() } ?: BOARD_NAME_HINT
        } catch (_: SecurityException) {
            BOARD_NAME_HINT
        }
        pendingAddress = null
        context.getSharedPreferences("hidble_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("board_address", connectedAddress)
            .apply()
        publishState()
        LogStore.append(
            LogChannel.PHONE_BOARD,
            LogLevel.OK,
            "蓝牙链路就绪：$connectedDeviceName (MTU=$mtu，0x1237=${if (clipboardSubscribed) "双向已订阅" else "单向/未订阅"})"
        )
        handler.post { onConnectionStateChanged?.invoke(true) }
    }

    private fun failConnection(message: String) {
        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "连接失败：$message")
        handler.removeCallbacks(connectionTimeout)
        ready = false
        clipboardSubscribed = false
        usbMounted = null
        pendingSubscribeStep = SUB_STEP_NONE
        PcClipboardStore.resetAssembler()
        connectedAddress = null
        connectedDeviceName = null
        pendingAddress = null
        pendingCommandAck?.cancel(CancellationException("Board connection failed"))
        pendingCommandAck = null
        writeQueue.clear()
        writing = false
        cmdCharacteristic = null
        notifyCharacteristic = null
        clipboardCharacteristic = null
        val failedGatt = gatt
        gatt = null
        try {
            failedGatt?.disconnect()
            failedGatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "close failed GATT", e)
        }
        publishState()
        handler.post {
            onError?.invoke(message)
            onConnectionStateChanged?.invoke(false)
        }
    }

    private fun closeCurrentGatt() {
        handler.removeCallbacks(connectionTimeout)
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "close previous GATT failed", e)
        }
        gatt = null
        cmdCharacteristic = null
        notifyCharacteristic = null
        clipboardCharacteristic = null
        ready = false
        clipboardSubscribed = false
        usbMounted = null
        pendingSubscribeStep = SUB_STEP_NONE
        PcClipboardStore.resetAssembler()
        connectedAddress = null
        connectedDeviceName = null
        pendingCommandAck?.cancel(CancellationException("Board connection closed"))
        pendingCommandAck = null
        publishState()
    }

    /**
     * 发送文本（协议用 \n 作为命令结束符，所以文本里的换行必须拆开处理）：
     *  - 按行拆分：每行发一条 TEXT；行与行之间发 KEY:ENTER
     *  - 每行再按 UTF-8 字节数切块（中文 1 字 = 3 字节），避免超过固件 1200 字节的行缓冲
     */
    fun sendText(text: String) {
        val maxBytes = 800   // 单条 TEXT 的 UTF-8 字节上限（留足前缀/结尾余量）
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        val lines = normalized.split('\n')
        for ((idx, line) in lines.withIndex()) {
            var remaining = line
            while (remaining.isNotEmpty()) {
                val chunk = takeUtf8Bytes(remaining, maxBytes)
                if (chunk.isEmpty()) break
                sendCommand("TEXT:$chunk")
                remaining = remaining.substring(chunk.length)
            }
            if (idx != lines.lastIndex) {
                sendCommand("KEY:ENTER")   // 原来的换行
            }
        }
    }

    suspend fun sendCommandAwait(command: String, timeoutMs: Long = 15_000): String =
        awaitCommandAck(timeoutMs) { sendCommand(command) }

    suspend fun sendTextAwait(text: String, timeoutMs: Long = 15_000): String =
        awaitCommandAck(timeoutMs) { sendText(text) }

    private suspend fun awaitCommandAck(
        timeoutMs: Long,
        sendAction: () -> Unit
    ): String {
        val ack = CompletableDeferred<String>()
        synchronized(this) {
            pendingCommandAck?.cancel(CancellationException("Superseded"))
            pendingCommandAck = ack
        }
        return try {
            sendAction()
            withTimeout(timeoutMs) { ack.await() }
        } catch (e: TimeoutCancellationException) {
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "等待开发板指令响应超时 (${timeoutMs}ms)")
            throw e
        } finally {
            synchronized(this) {
                if (pendingCommandAck === ack) pendingCommandAck = null
            }
        }
    }

    /** 取前若干个字符，使其 UTF-8 字节数不超过 maxBytes（不拆开一个字符） */
    private fun takeUtf8Bytes(s: String, maxBytes: Int): String {
        var bytes = 0
        val sb = StringBuilder()
        for (ch in s) {
            val b = ch.toString().toByteArray(Charsets.UTF_8).size
            if (bytes + b > maxBytes) break
            sb.append(ch)
            bytes += b
        }
        return sb.toString()
    }

    fun setSpeed(level: Int) = sendCommand("SPEED:$level")
    fun setUnicodeMode(mode: Int) = sendCommand("UMOD:$mode")
    fun setAsciiAltInGbk(enabled: Boolean) = sendCommand("ASCII_ALT:${if (enabled) 1 else 0}")
    fun setMacHexMode(enabled: Boolean) = sendCommand("MAC_HEX:${if (enabled) 1 else 0}")
    fun sendKey(key: String) = sendCommand("KEY:$key")
    fun sendMod(combo: String) = sendCommand("MOD:$combo")

    /** 手机系统蓝牙里已配对的“外接键盘板”设备（扫不到广播时的兜底：直接连） */
    fun bondedBoardDevices(): List<BluetoothDevice> {
        return try {
            bluetoothAdapter?.bondedDevices.orEmpty().filter { d ->
                val n = try { d.name } catch (_: SecurityException) { null } ?: ""
                n.contains("ESP32", true) || n.contains("Keyboard", true)
            }
        } catch (e: SecurityException) { emptyList() }
    }

    /** 上次成功连接过的板子地址（保存在 hidble_prefs.board_address） */
    fun lastBoardAddress(): String? =
        context.getSharedPreferences("hidble_prefs", Context.MODE_PRIVATE).getString("board_address", null)

    fun cleanup() { stopScan(); disconnect() }

    private val scanCallback = object : android.bluetooth.le.ScanCallback() {
        override fun onScanResult(callbackType: Int, result: android.bluetooth.le.ScanResult) {
            val device = result.device
            val name = result.scanRecord?.deviceName
                ?: try { device.name } catch (_: SecurityException) { null }
            handler.post { onDeviceFound?.invoke(device, result.rssi, name) }
        }

        override fun onBatchScanResults(results: MutableList<android.bluetooth.le.ScanResult>) {
            results.forEach { onScanResult(android.bluetooth.le.ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "BLE 扫描失败 (errorCode=$errorCode)")
            handler.post {
                onScanStateChanged?.invoke(false)
                onError?.invoke("扫描失败，错误码: $errorCode")
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(
            callbackGatt: BluetoothGatt,
            status: Int,
            newState: Int
        ) {
            if (callbackGatt !== gatt) {
                callbackGatt.close()
                return
            }
            if (status != BluetoothGatt.GATT_SUCCESS &&
                newState != BluetoothProfile.STATE_DISCONNECTED
            ) {
                failConnection("BLE 连接失败，GATT 状态码 $status")
                return
            }
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d(TAG, "Connected, requesting MTU")
                LogStore.append(LogChannel.PHONE_BOARD, LogLevel.OK, "BLE GATT 已连通，请求协商 MTU=247")
                if (!callbackGatt.requestMtu(247)) callbackGatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                handler.removeCallbacks(connectionTimeout)
                ready = false
                clipboardSubscribed = false
                usbMounted = null
                pendingSubscribeStep = SUB_STEP_NONE
                PcClipboardStore.resetAssembler()
                connectedAddress = null
                connectedDeviceName = null
                pendingAddress = null
                pendingCommandAck?.cancel(CancellationException("Board disconnected"))
                pendingCommandAck = null
                writeQueue.clear()
                writing = false
                this@BoardBleManager.gatt = null
                cmdCharacteristic = null
                notifyCharacteristic = null
                clipboardCharacteristic = null
                callbackGatt.close()
                publishState()
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    LogStore.append(LogChannel.PHONE_BOARD, LogLevel.WARN, "BLE 连接已断开 (status=0)")
                } else {
                    LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "BLE 异常断开 (GATT status=$status)")
                }
                handler.post {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        onError?.invoke("BLE 已断开，状态码 $status")
                    }
                    onConnectionStateChanged?.invoke(false)
                }
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            this@BoardBleManager.mtu = if (status == BluetoothGatt.GATT_SUCCESS) mtu else 20
            LogStore.append(
                LogChannel.PHONE_BOARD,
                if (status == BluetoothGatt.GATT_SUCCESS) LogLevel.INFO else LogLevel.WARN,
                "MTU 协商结果：mtu=${this@BoardBleManager.mtu} (status=$status)，开始发现 GATT 服务"
            )
            gatt.discoverServices()
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (gatt !== this@BoardBleManager.gatt) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                failConnection("板子服务发现失败: $status")
                return
            }
            val service = gatt.getService(SERVICE_UUID)
            if (service == null) {
                failConnection("未找到 ESP32-S3 桥接服务 1234，请确认烧录的是 Bridge 固件")
                return
            }
            cmdCharacteristic = service.getCharacteristic(CMD_CHAR_UUID)
            notifyCharacteristic = service.getCharacteristic(NOTIFY_CHAR_UUID)
            clipboardCharacteristic = service.getCharacteristic(CLIPBOARD_CHAR_UUID)
            clipboardSubscribed = false
            pendingSubscribeStep = SUB_STEP_NONE
            LogStore.append(
                LogChannel.PHONE_BOARD,
                LogLevel.INFO,
                "发现桥接服务 0x1234（0x1237=${if (clipboardCharacteristic != null) "存在·双向固件" else "无·纯单向固件"}）"
            )

            if (cmdCharacteristic == null) {
                failConnection("未找到 ESP32-S3 写入特征 1235")
                return
            }
            val notify = notifyCharacteristic
            if (notify == null) {
                subscribeClipboardIfPresent(gatt)
                return
            }
            if (!gatt.setCharacteristicNotification(notify, true)) {
                failConnection("无法启用板子状态通知")
                return
            }
            val descriptor = notify.getDescriptor(CCCD_UUID)
            if (descriptor == null) {
                subscribeClipboardIfPresent(gatt)
            } else {
                pendingSubscribeStep = SUB_STEP_STATUS
                if (!writeCccdDescriptor(gatt, descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)) {
                    pendingSubscribeStep = SUB_STEP_NONE
                    failConnection("无法订阅板子状态通知")
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (gatt !== this@BoardBleManager.gatt) return
            handleCharacteristicChanged(characteristic.uuid, value)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            if (gatt !== this@BoardBleManager.gatt) return
            @Suppress("DEPRECATION")
            val raw = characteristic.value ?: return
            handleCharacteristicChanged(characteristic.uuid, raw)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            writing = false
            if (status != BluetoothGatt.GATT_SUCCESS) {
                LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "BLE 写入特征 0x1235 失败 (GATT status=$status)")
                handler.post { onError?.invoke("特征值写入失败: $status") }
            }
            writeNextIfReady()
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (gatt !== this@BoardBleManager.gatt) return
            when (pendingSubscribeStep) {
                SUB_STEP_STATUS -> {
                    pendingSubscribeStep = SUB_STEP_NONE
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.OK, "0x1236 状态回报通道订阅成功")
                        subscribeClipboardIfPresent(gatt)
                    } else {
                        failConnection("启用板子状态通知失败: $status")
                    }
                }
                SUB_STEP_CLIPBOARD -> {
                    pendingSubscribeStep = SUB_STEP_NONE
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        clipboardSubscribed = true
                        Log.i(TAG, "Subscribed bidirectional clipboard char 0x1237")
                        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.OK, "0x1237 双向剪贴板通道订阅成功")
                    } else {
                        clipboardSubscribed = false
                        Log.w(TAG, "Failed to subscribe clipboard char 0x1237 (status=$status), continuing in 1-way keyboard mode")
                        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.WARN, "0x1237 订阅失败 (status=$status)，降级为单向键盘模式")
                    }
                    markReady(gatt)
                }
                SUB_STEP_CLIPBOARD_TOGGLE_ON -> {
                    pendingSubscribeStep = SUB_STEP_NONE
                    clipboardSubscribed = (status == BluetoothGatt.GATT_SUCCESS)
                    Log.i(TAG, "Dynamic subscribe 0x1237 result=$clipboardSubscribed status=$status")
                    LogStore.append(
                        LogChannel.PHONE_BOARD,
                        if (clipboardSubscribed) LogLevel.OK else LogLevel.ERROR,
                        "动态开启 0x1237 订阅：${if (clipboardSubscribed) "成功" else "失败 (status=$status)"}"
                    )
                    publishState()
                    handler.post { onConnectionStateChanged?.invoke(true) }
                }
                SUB_STEP_CLIPBOARD_TOGGLE_OFF -> {
                    pendingSubscribeStep = SUB_STEP_NONE
                    clipboardSubscribed = false
                    Log.i(TAG, "Dynamic unsubscribe 0x1237 status=$status")
                    LogStore.append(LogChannel.PHONE_BOARD, LogLevel.INFO, "动态退订 0x1237（已切为纯单向，status=$status）")
                    publishState()
                    handler.post { onConnectionStateChanged?.invoke(true) }
                }
                else -> {
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        markReady(gatt)
                    } else {
                        failConnection("启用板子状态通知失败: $status")
                    }
                }
            }
        }
    }

    private fun handleCharacteristicChanged(uuid: UUID, raw: ByteArray) {
        if (uuid == NOTIFY_CHAR_UUID) {
            val data = raw.toString(Charsets.UTF_8)
            if (data.isNotEmpty()) {
                when {
                    data.startsWith("STATUS:USB=1") -> {
                        val changed = usbMounted != true
                        usbMounted = true
                        publishState()
                        if (changed) {
                            LogStore.append(LogChannel.BOARD_PC, LogLevel.OK, "硬件 USB 已挂载电脑 HID (STATUS:USB=1)")
                        }
                        handler.post { onConnectionStateChanged?.invoke(true) }
                    }
                    data.startsWith("STATUS:USB=0") -> {
                        val changed = usbMounted != false
                        usbMounted = false
                        publishState()
                        if (changed) {
                            LogStore.append(LogChannel.BOARD_PC, LogLevel.WARN, "硬件 USB 未连接电脑或仅供电 (STATUS:USB=0)")
                        }
                        handler.post { onConnectionStateChanged?.invoke(true) }
                    }
                    data.startsWith("DBG:") -> {
                        if (data.contains("mount=1")) usbMounted = true
                        else if (data.contains("mount=0")) usbMounted = false
                        publishState()
                        LogStore.append(LogChannel.BOARD_PC, LogLevel.INFO, "硬件诊断回报：$data")
                    }
                    data == "OK:STOPPED" -> {
                        LogStore.append(LogChannel.BOARD_PC, LogLevel.WARN, "硬件确认已急停并释放全部按键 (OK:STOPPED)")
                    }
                    data.startsWith("ERR") -> {
                        val ch = if (data.contains("HID")) LogChannel.BOARD_PC else LogChannel.PHONE_BOARD
                        LogStore.append(ch, LogLevel.ERROR, "固件返回错误：$data")
                    }
                }
                handler.post { onDataReceived?.invoke(data) }
                if (data == "OK:STOPPED") {
                    synchronized(this@BoardBleManager) {
                        pendingCommandAck?.cancel(CancellationException("Board output stopped"))
                        pendingCommandAck = null
                    }
                } else if (!data.startsWith("STATUS")) {
                    synchronized(this@BoardBleManager) {
                        pendingCommandAck?.also { ack ->
                            pendingCommandAck = null
                            ack.complete(data)
                        }
                    }
                }
            }
        } else if (uuid == CLIPBOARD_CHAR_UUID) {
            if (raw.isNotEmpty()) {
                onClipboardPacketReceived?.invoke(raw.copyOf())
            }
        }
    }

    private fun subscribeClipboardIfPresent(gatt: BluetoothGatt) {
        val clip = clipboardCharacteristic
        if (clip == null || !PcClipboardStore.isReceiveEnabled(context)) {
            clipboardSubscribed = false
            markReady(gatt)
            return
        }
        if (!gatt.setCharacteristicNotification(clip, true)) {
            Log.w(TAG, "setCharacteristicNotification(0x1237) failed, degrading to 1-way mode")
            markReady(gatt)
            return
        }
        val descriptor = clip.getDescriptor(CCCD_UUID)
        if (descriptor == null) {
            Log.w(TAG, "0x1237 CCCD descriptor missing, degrading to 1-way mode")
            markReady(gatt)
            return
        }
        val props = clip.properties
        val cccdValue = if ((props and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) {
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        } else {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        }
        pendingSubscribeStep = SUB_STEP_CLIPBOARD
        if (!writeCccdDescriptor(gatt, descriptor, cccdValue)) {
            pendingSubscribeStep = SUB_STEP_NONE
            Log.w(TAG, "writeDescriptor(0x1237) failed, degrading to 1-way mode")
            markReady(gatt)
        }
    }

    private fun writeCccdDescriptor(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray
    ): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            descriptor.value = value
            @Suppress("DEPRECATION")
            gatt.writeDescriptor(descriptor)
        }
    }
}

/**
 * 全局外接板连接（连接管理页负责连接，主界面负责发送，两边共用同一个 GATT 连接）。
 */
object BoardLink {
    @Volatile private var manager: BoardBleManager? = null

    fun get(context: Context): BoardBleManager {
        manager?.let { return it }
        synchronized(this) {
            manager?.let { return it }
            val m = BoardBleManager(context.applicationContext)
            manager = m
            return m
        }
    }

    fun stateFlow(context: Context): StateFlow<BoardLinkSnapshot> = get(context).state

    fun isConnected(): Boolean = manager?.isConnected() == true
    fun isClipboardBridgeReady(): Boolean = manager?.isClipboardBridgeReady() == true
    fun hasClipboardCharacteristic(): Boolean = manager?.hasClipboardCharacteristic() == true
    fun isBoardUsbMounted(): Boolean? = manager?.isUsbMounted()
    fun setClipboardReceiveEnabled(enabled: Boolean): Boolean =
        manager?.setClipboardReceiveEnabled(enabled) == true
    fun connectedAddress(): String? = manager?.currentAddress()
    fun connectedName(): String? = manager?.currentDeviceName()

    fun lastAddress(context: Context): String? = manager?.lastBoardAddress() ?: get(context).lastBoardAddress()

    /** 已知的板子地址：优先上次连接保存的，其次手机系统蓝牙里已配对的板子 */
    fun knownBoardAddress(context: Context): String? {
        val m = get(context)
        m.lastBoardAddress()?.let { return it }
        return m.bondedBoardDevices().firstOrNull()?.address
    }

    /** 主界面发送前调用：若当前没连上，但之前连过板子，就自动按地址重连并等待就绪 */
    suspend fun reconnectAndWait(context: Context, timeoutMs: Long = 6000): Boolean {
        val m = get(context)
        if (m.isConnected()) return true
        val addr = m.lastBoardAddress() ?: m.bondedBoardDevices().firstOrNull()?.address ?: return false
        return try {
            val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter ?: return false
            val device = adapter.getRemoteDevice(addr)
            m.connect(device)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                if (m.isConnected()) return true
                delay(250)
            }
            false
        } catch (e: Exception) {
            false
        }
    }
    fun sendText(text: String): Boolean {
        val m = manager ?: return false
        if (!m.isConnected()) return false
        m.sendText(text)
        return true
    }
    suspend fun sendTextAwait(text: String): String {
        val m = manager ?: error("外接键盘板未连接")
        if (!m.isConnected()) error("外接键盘板未连接")
        return m.sendTextAwait(text)
    }
    suspend fun sendCommandAwait(command: String): String {
        val m = manager ?: error("外接键盘板未连接")
        if (!m.isConnected()) error("外接键盘板未连接")
        return m.sendCommandAwait(command)
    }
    fun stopOutput(): Boolean = manager?.stopOutput() == true
    fun setSpeed(level: Int) { manager?.takeIf { it.isConnected() }?.setSpeed(level) }
    fun setUnicodeMode(mode: Int) { manager?.takeIf { it.isConnected() }?.setUnicodeMode(mode) }
    fun setAsciiAltInGbk(enabled: Boolean) { manager?.takeIf { it.isConnected() }?.setAsciiAltInGbk(enabled) }
    fun setMacHexMode(enabled: Boolean) { manager?.takeIf { it.isConnected() }?.setMacHexMode(enabled) }
    fun sendKey(key: String) { manager?.takeIf { it.isConnected() }?.sendKey(key) }
    fun sendMod(combo: String) { manager?.takeIf { it.isConnected() }?.sendMod(combo) }
}
