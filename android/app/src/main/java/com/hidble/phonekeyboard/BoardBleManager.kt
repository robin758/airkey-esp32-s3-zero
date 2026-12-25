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
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

/**
 * 外接键盘板（ESP32-S3-Zero）BLE 客户端。
 *
 * 协议：
 *   Service  00001234-0000-1000-8000-00805f9b34fb
 *   写特征   00001235-...（App -> 板子，命令以 \n 结束）
 *   通知特征 00001236-...（板子 -> App，OK / OK:STOPPED / ERR:xxx / STATUS:READY / STATUS:USB=0|1 / DBG:...）
 *   剪贴板   00001237-...（板子 -> App，双向剪贴板回传 Indicate/Notify）
 *
 * 加固项：
 *   - 统一 gattOpQueue 串行化特征值写入与 CCCD 描述符写入，消除 Android BluetoothGatt 并发碰撞；
 *   - 多监听 CopyOnWriteArraySet，避免连接页 onDestroy 抹除主界面回调；
 *   - STATUS:USB / 0x1237 开关仅刷新 StateFlow，不再误触连接成功回调造成配置命令串包；
 *   - sendTextAwait 逐条拆分并严格串行等待对应 ACK；按 Unicode 码点切分 UTF-8 避免劈断代理对。
 */
@SuppressLint("MissingPermission")
class BoardBleManager(private val context: Context) {

    companion object {
        private const val TAG = "BoardBleManager"
        private const val SCAN_TIMEOUT_MS = 30_000L
        private const val CONNECTION_TIMEOUT_MS = 15_000L
        private const val GATT_OP_TIMEOUT_MS = 2_500L
        private const val MTU_FALLBACK_DELAY_MS = 1_500L
        private const val SCAN_THROTTLE_PER_MAC_MS = 250L

        @JvmField val SERVICE_UUID: UUID = UUID.fromString("00001234-0000-1000-8000-00805f9b34fb")
        @JvmField val CMD_CHAR_UUID: UUID = UUID.fromString("00001235-0000-1000-8000-00805f9b34fb")
        @JvmField val NOTIFY_CHAR_UUID: UUID = UUID.fromString("00001236-0000-1000-8000-00805f9b34fb")
        @JvmField val CLIPBOARD_CHAR_UUID: UUID = UUID.fromString("00001237-0000-1000-8000-00805f9b34fb")
        private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private val SERVICE_PARCEL_UUID = ParcelUuid(SERVICE_UUID)

        private const val SUB_STEP_NONE = 0
        private const val SUB_STEP_STATUS = 1
        private const val SUB_STEP_CLIPBOARD = 2
        private const val SUB_STEP_CLIPBOARD_TOGGLE_ON = 3
        private const val SUB_STEP_CLIPBOARD_TOGGLE_OFF = 4

        /** 板子默认广播名 */
        const val BOARD_NAME_HINT = "Airkey-0001"
    }

    private sealed class GattOp {
        class WriteChar(
            val targetGatt: BluetoothGatt,
            val characteristic: BluetoothGattCharacteristic,
            val payload: ByteArray,
            val cmdId: Long,
            val isStopCommand: Boolean = false,
            val onWritten: (() -> Unit)? = null
        ) : GattOp()

        class WriteDesc(
            val targetGatt: BluetoothGatt,
            val descriptor: BluetoothGattDescriptor,
            val value: ByteArray,
            val step: Int
        ) : GattOp()
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter = bluetoothManager?.adapter
    private val handler = Handler(Looper.getMainLooper())
    private val gattLock = Any()
    private val configLock = Any()
    // 使用独立后台调度器，杜绝 Main.immediate 同步重入导致的僵尸 Job 与锁层级违规
    private val configScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val commandMutex = Mutex()
    private val cmdSeq = AtomicLong(1L)

    private data class DesiredConfigSnapshot(
        val speed: Int?,
        val umod: Int?,
        val asciiAlt: Boolean?,
        val keyRolling: Boolean?
    )

    // 以下配置同步状态均在 configLock 下读写（与 gattLock 严格独立不嵌套，杜绝死锁）
    private var desiredSpeed: Int? = null
    private var desiredUmod: Int? = null
    private var desiredAsciiAlt: Boolean? = null
    private var desiredKeyRolling: Boolean? = null
    private var configSyncDirty = false
    private var configSyncNotBeforeMs = 0L
    private var configSyncJob: Job? = null

    @Volatile private var gatt: BluetoothGatt? = null
    @Volatile private var cmdCharacteristic: BluetoothGattCharacteristic? = null
    @Volatile private var notifyCharacteristic: BluetoothGattCharacteristic? = null
    @Volatile private var clipboardCharacteristic: BluetoothGattCharacteristic? = null

    @Volatile private var scanning = false
    @Volatile private var ready = false
    @Volatile private var connecting = false
    @Volatile private var clipboardSubscribed = false
    @Volatile private var usbMounted: Boolean? = null
    @Volatile private var pcPasteReady = false
    @Volatile private var pcHelperOs: String? = null
    @Volatile private var pcHelperClipV2 = false
    @Volatile private var detectedHostOs: String? = null
    @Volatile private var supportsTextEscaped = false
    @Volatile private var supportsHookMode: Boolean? = null
    @Volatile private var supportsHookBinary = false
    @Volatile private var boardClipV2MaxWireBytes = 0
    @Volatile private var firmwareVersion: String? = null
    @Volatile private var clipCapHandshakeSent = false
    @Volatile private var syncedSpeed: Int? = null
    @Volatile private var syncedUmod: Int? = null
    @Volatile private var syncedAsciiAlt: Boolean? = null
    @Volatile private var syncedKeyRolling: Boolean? = null
    @Volatile private var connectedAddress: String? = null
    @Volatile private var connectedDeviceName: String? = null
    @Volatile private var pendingAddress: String? = null
    @Volatile private var mtu = 23

    private class PendingAck(
        val deferred: CompletableDeferred<String>,
        val filter: ((String) -> Boolean)?,
        val epoch: Long = 0L
    )

    // 以下状态均在 gattLock 下读写
    private var pendingSubscribeStep = SUB_STEP_NONE
    private var gattOpBusy = false
    private var activeOp: GattOp? = null
    private var activeOpToken = 0L
    private var activeOpTimeoutRunnable: Runnable? = null
    private val stopAckTracker = BleStopAckTracker()
    private val debugAssembler = BleDebugAssembler()
    private var servicesDiscoveryStarted = false
    private val gattOpQueue = ArrayDeque<GattOp>()
    private val pendingCommandAcks = ArrayDeque<PendingAck>()
    private var pendingConnectResult: CompletableDeferred<Boolean>? = null
    private val scanThrottleLock = Any()
    private val lastScanEmitMsByMac = HashMap<String, Long>()

    private val _state = MutableStateFlow(BoardLinkSnapshot())
    val state: StateFlow<BoardLinkSnapshot> = _state.asStateFlow()

    private val connectionListeners = CopyOnWriteArraySet<(Boolean) -> Unit>()
    private val dataListeners = CopyOnWriteArraySet<(String) -> Unit>()
    private val errorListeners = CopyOnWriteArraySet<(String) -> Unit>()

    var onScanStateChanged: ((Boolean) -> Unit)? = null
    var onDeviceFound: ((BluetoothDevice, Int, String?, Boolean) -> Unit)? = null
    var onClipboardPacketReceived: ((ByteArray) -> Unit)? = null

    fun addConnectionListener(listener: (Boolean) -> Unit) {
        connectionListeners.add(listener)
    }

    fun removeConnectionListener(listener: (Boolean) -> Unit) {
        connectionListeners.remove(listener)
    }

    fun addDataListener(listener: (String) -> Unit) {
        dataListeners.add(listener)
    }

    fun removeDataListener(listener: (String) -> Unit) {
        dataListeners.remove(listener)
    }

    fun addErrorListener(listener: (String) -> Unit) {
        errorListeners.add(listener)
    }

    fun removeErrorListener(listener: (String) -> Unit) {
        errorListeners.remove(listener)
    }

    private fun dispatchConnectionChanged(connected: Boolean) {
        handler.post {
            connectionListeners.forEach { l -> runCatching { l(connected) } }
        }
    }

    private fun dispatchError(message: String) {
        handler.post {
            errorListeners.forEach { l -> runCatching { l(message) } }
        }
    }

    private fun dispatchData(data: String) {
        handler.post {
            dataListeners.forEach { l -> runCatching { l(data) } }
        }
    }

    private fun publishState() {
        _state.value = BoardLinkSnapshot(
            connected = ready,
            connecting = connecting && !ready,
            address = connectedAddress,
            deviceName = connectedDeviceName,
            usbMounted = if (ready) usbMounted else null,
            hasClipboardChar = ready && clipboardCharacteristic != null,
            clipboardSubscribed = ready && clipboardSubscribed,
            pcPasteReady = ready && pcPasteReady,
            pcHelperOs = if (ready && pcPasteReady) pcHelperOs else null,
            detectedHostOs = if (ready) detectedHostOs else null,
            supportsHookMode = if (ready) supportsHookMode else null,
            boardClipV2MaxWireBytes = if (ready) boardClipV2MaxWireBytes else 0,
            pcHelperClipV2 = ready && pcPasteReady && pcHelperClipV2,
            firmwareVersion = if (ready) firmwareVersion else null
        )
    }

    private val scanTimeoutRunnable = Runnable { stopScan() }

    private val connectionTimeout = Runnable {
        val timedOut = synchronized(gattLock) { !ready && gatt != null }
        if (timedOut) {
            failConnection("连接 ${pendingAddress ?: "外接板"} 超时，请确认板子已运行桥接固件")
        }
    }

    private val mtuFallbackRunnable = Runnable {
        val currentGatt = synchronized(gattLock) {
            if (servicesDiscoveryStarted || gatt == null) {
                null
            } else {
                servicesDiscoveryStarted = true
                gatt
            }
        } ?: return@Runnable
        LogStore.append(
            LogChannel.PHONE_BOARD,
            LogLevel.WARN,
            "MTU 回调超时 (${MTU_FALLBACK_DELAY_MS}ms)，兜底以 MTU=$mtu 触发服务发现"
        )
        runCatching { currentGatt.discoverServices() }
    }

    private fun cancelActiveOpTimeoutLocked() {
        activeOpToken++
        activeOpTimeoutRunnable?.let { handler.removeCallbacks(it) }
        activeOpTimeoutRunnable = null
    }

    private fun scheduleActiveOpTimeoutLocked() {
        val token = ++activeOpToken
        activeOpTimeoutRunnable?.let { handler.removeCallbacks(it) }
        val r = Runnable { onGattOpTimeout(token) }
        activeOpTimeoutRunnable = r
        handler.postDelayed(r, GATT_OP_TIMEOUT_MS)
    }

    private fun onGattOpTimeout(token: Long) {
        var timedOutWriteChar = false
        synchronized(gattLock) {
            // 代次校验：若主线程队列中的旧超时任务晚于回调抵达，绝不误杀已启动的新 GATT 操作
            if (!gattOpBusy || token != activeOpToken) return
            activeOpTimeoutRunnable = null
            val op = activeOp
            gattOpBusy = false
            activeOp = null
            when (op) {
                is GattOp.WriteChar -> {
                    timedOutWriteChar = true
                    if (op.isStopCommand) {
                        stopAckTracker.onStopDispatchFailed()
                    }
                    dropRemainingChunksOfCommandLocked(op.cmdId)
                    failAllPendingAcksLocked(IllegalStateException("BLE 写入回调超时 (${GATT_OP_TIMEOUT_MS}ms)"))
                }
                is GattOp.WriteDesc -> {
                    val failedStep = pendingSubscribeStep
                    pendingSubscribeStep = SUB_STEP_NONE
                    handleDescriptorDispatchFailureLocked(op.targetGatt, failedStep)
                }
                null -> Unit
            }
            pumpNextGattOpLocked()
        }
        if (timedOutWriteChar) {
            LogStore.append(
                LogChannel.PHONE_BOARD,
                LogLevel.ERROR,
                "BLE 写入特征 0x1235 回调超时 (${GATT_OP_TIMEOUT_MS}ms)，已自动重置写队列"
            )
            dispatchError("BLE 写入超时，已重置发送队列")
        }
    }

    fun isBleAvailable(): Boolean = bluetoothAdapter != null && bluetoothAdapter.isEnabled

    fun startScan(filterByService: Boolean = false) {
        if (!isBleAvailable()) {
            dispatchError("蓝牙不可用或未开启")
            return
        }
        if (scanning) return
        scanning = true
        synchronized(scanThrottleLock) { lastScanEmitMsByMac.clear() }
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()
        val filters = if (filterByService) {
            listOf(ScanFilter.Builder().setServiceUuid(SERVICE_PARCEL_UUID).build())
        } else {
            null
        }
        try {
            val scanner = bluetoothAdapter?.bluetoothLeScanner
            if (scanner == null) {
                scanning = false
                onScanStateChanged?.invoke(false)
                dispatchError("BLE 扫描器不可用，请重新开启蓝牙")
                return
            }
            scanner.startScan(filters, settings, scanCallback)
            onScanStateChanged?.invoke(true)
        } catch (e: SecurityException) {
            dispatchError("蓝牙权限被拒绝: ${e.message}")
            scanning = false
            onScanStateChanged?.invoke(false)
            return
        } catch (e: Exception) {
            dispatchError("启动 BLE 扫描失败: ${e.message}")
            scanning = false
            onScanStateChanged?.invoke(false)
            return
        }
        handler.removeCallbacks(scanTimeoutRunnable)
        handler.postDelayed(scanTimeoutRunnable, SCAN_TIMEOUT_MS)
        Log.d(TAG, "BLE scan started (filterByService=$filterByService)")
    }

    fun stopScan() {
        handler.removeCallbacks(scanTimeoutRunnable)
        synchronized(scanThrottleLock) { lastScanEmitMsByMac.clear() }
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
        connectInternal(device, waiter = null)
    }

    private fun connectInternal(device: BluetoothDevice, waiter: CompletableDeferred<Boolean>?) {
        stopScan()
        closeCurrentGatt()
        synchronized(gattLock) {
            ready = false
            connecting = true
            mtu = 23
            pendingAddress = device.address
            if (waiter != null) {
                pendingConnectResult?.complete(false)
                pendingConnectResult = waiter
            }
        }
        publishState()
        val displayLabel = try {
            device.name?.takeIf { it.isNotBlank() }
        } catch (_: SecurityException) {
            null
        } ?: device.address
        LogStore.startNewSession("连接开发板 $displayLabel (${device.address})")
        try {
            val created = synchronized(gattLock) {
                device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
                    ?.also { gatt = it }
            }
            if (created == null) {
                failConnection("系统无法创建 BLE 连接")
                return
            }
            handler.removeCallbacks(connectionTimeout)
            handler.postDelayed(connectionTimeout, CONNECTION_TIMEOUT_MS)
            Log.d(TAG, "Connecting to ${device.address}")
        } catch (e: SecurityException) {
            synchronized(gattLock) {
                connecting = false
                pendingAddress = null
                completeConnectWaiterLocked(false)
            }
            publishState()
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "蓝牙权限被拒绝：${e.message}")
            dispatchError("蓝牙权限被拒绝: ${e.message}")
        } catch (e: Exception) {
            failConnection("发起连接失败: ${e.message}")
        }
    }

    fun disconnect() {
        handler.removeCallbacks(connectionTimeout)
        val oldGatt: BluetoothGatt?
        val hadActive: Boolean
        synchronized(gattLock) {
            hadActive = ready || connecting || pendingAddress != null || gatt != null
            oldGatt = gatt
            resetConnectionFieldsLocked("Board disconnected")
            completeConnectWaiterLocked(false)
        }
        resetDesiredConfigSync()
        PcClipboardStore.resetAssembler()
        try {
            oldGatt?.disconnect()
            oldGatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "disconnect error", e)
        }
        publishState()
        if (hadActive) {
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.INFO, "已主动断开与开发板的蓝牙连接")
            dispatchConnectionChanged(false)
        }
    }

    fun isConnected(): Boolean = ready
    fun isConnecting(): Boolean = connecting && !ready
    fun isClipboardBridgeReady(): Boolean = ready && clipboardSubscribed
    fun hasClipboardCharacteristic(): Boolean = ready && clipboardCharacteristic != null
    fun isUsbMounted(): Boolean? = if (ready) usbMounted else null
    fun isPcPasteReady(): Boolean = ready && pcPasteReady
    fun pcHelperOs(): String? = if (ready && pcPasteReady) pcHelperOs else null
    fun detectedHostOs(): String? = if (ready) detectedHostOs else null
    fun supportsTextEscaped(): Boolean = ready && supportsTextEscaped
    fun supportsHookMode(): Boolean? = if (ready) supportsHookMode else null
    fun supportsHookBinary(): Boolean = ready && supportsHookBinary
    fun boardClipV2MaxWireBytes(): Int = if (ready) boardClipV2MaxWireBytes else 0
    fun isPcHelperClipV2(): Boolean = ready && pcPasteReady && pcHelperClipV2
    fun currentAddress(): String? = connectedAddress
    fun currentDeviceName(): String? = connectedDeviceName

    /**
     * 运行时同步开启/关闭 BLE 0x1237 订阅（不中断键盘连接，通过统一 gattOpQueue 串行排队避免与打字碰撞）。
     */
    fun setClipboardReceiveEnabled(enabled: Boolean): Boolean {
        synchronized(gattLock) {
            val currentGatt = gatt ?: return false
            val clip = clipboardCharacteristic ?: return false
            if (!ready) return false
            if (enabled && clipboardSubscribed) return true
            if (!enabled && !clipboardSubscribed) return true

            val descriptor = clip.getDescriptor(CCCD_UUID) ?: return false
            if (enabled) {
                if (!currentGatt.setCharacteristicNotification(clip, true)) return false
                val props = clip.properties
                val cccdValue = if ((props and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) {
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                } else {
                    BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                }
                enqueueGattOpLocked(
                    GattOp.WriteDesc(currentGatt, descriptor, cccdValue, SUB_STEP_CLIPBOARD_TOGGLE_ON)
                )
                return true
            } else {
                PcClipboardStore.resetAssembler()
                currentGatt.setCharacteristicNotification(clip, false)
                enqueueGattOpLocked(
                    GattOp.WriteDesc(
                        currentGatt,
                        descriptor,
                        BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE,
                        SUB_STEP_CLIPBOARD_TOGGLE_OFF
                    )
                )
                return true
            }
        }
    }

    /** 发送一条协议命令（自动按 MTU 分包，行尾补 \n）。返回是否成功入队。 */
    fun sendCommand(command: String): Boolean {
        synchronized(gattLock) {
            val currentGatt = gatt
            val characteristic = cmdCharacteristic
            if (currentGatt == null || characteristic == null || !ready) {
                dispatchError("外接键盘板未连接")
                return false
            }
            val payload = (command + "\n").toByteArray(Charsets.UTF_8)
            val chunkSize = (mtu - 3).coerceIn(20, 509)
            val id = cmdSeq.getAndIncrement()
            var offset = 0
            while (offset < payload.size) {
                val end = minOf(offset + chunkSize, payload.size)
                gattOpQueue.addLast(
                    GattOp.WriteChar(currentGatt, characteristic, payload.copyOfRange(offset, end), id)
                )
                offset = end
            }
            pumpNextGattOpLocked()
            return true
        }
    }

    /**
     * STOP 必须插队：清除尚未发出的 TEXT，并先用换行结束当前分片，让板子立即识别 STOP。
     */
    fun stopOutput(): Boolean {
        synchronized(gattLock) {
            val currentGatt = gatt
            val characteristic = cmdCharacteristic
            if (currentGatt == null || characteristic == null) {
                dispatchError("外接键盘板未连接")
                return false
            }
            cancelAllPendingAcksLocked("Board output stopped")
            // 只移除排队中的字符写入（同步扣减被移除的未发 STOP 计数），保留可能存在的 CCCD 切换操作
            removeQueuedWritesLocked { true }
            enqueueStopLocked(currentGatt, characteristic)
            pumpNextGattOpLocked()
        }
        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.WARN, "已向开发板下发急停指令 (STOP)")
        return true
    }

    /** 必须在 gattLock 内调用：统一将 STOP 入队并同步递增 epoch 与待确认计数 */
    private fun enqueueStopLocked(
        targetGatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic
    ) {
        // 若已有 STOP 在途且尚未新入队其他命令，固件会合并连续 STOP 仅回 1 次 OK:STOPPED，此处合并计数防漂移
        val shouldCoalesce = pendingCommandAcks.isEmpty() && stopAckTracker.pendingStopAckCount > 0
        stopAckTracker.onStopEnqueued(
            nowMs = SystemClock.elapsedRealtime(),
            coalesceIfPending = shouldCoalesce
        )
        val id = cmdSeq.getAndIncrement()
        gattOpQueue.addLast(
            GattOp.WriteChar(
                targetGatt = targetGatt,
                characteristic = characteristic,
                payload = "\nSTOP\n".toByteArray(Charsets.UTF_8),
                cmdId = id,
                isStopCommand = true
            )
        )
    }

    /** 必须在 gattLock 内调用：移除满足条件的待写特征分片，并扣减其中未发 STOP 的待确认计数 */
    private fun removeQueuedWritesLocked(predicate: (GattOp.WriteChar) -> Boolean) {
        if (gattOpQueue.isEmpty()) return
        var droppedStops = 0
        val kept = ArrayList<GattOp>(gattOpQueue.size)
        for (op in gattOpQueue) {
            if (op is GattOp.WriteChar && predicate(op)) {
                if (op.isStopCommand) droppedStops++
            } else {
                kept.add(op)
            }
        }
        gattOpQueue.clear()
        kept.forEach { gattOpQueue.addLast(it) }
        stopAckTracker.onQueuedStopsDropped(droppedStops)
    }

    /** 必须在 gattLock 内调用 */
    private fun enqueueGattOpLocked(op: GattOp) {
        gattOpQueue.addLast(op)
        pumpNextGattOpLocked()
    }

    /** 必须在 gattLock 内调用 */
    private fun pumpNextGattOpLocked() {
        while (!gattOpBusy && gattOpQueue.isNotEmpty()) {
            val op = gattOpQueue.removeFirst()
            when (op) {
                is GattOp.WriteChar -> {
                    if (op.targetGatt !== gatt || !ready) {
                        if (op.isStopCommand) {
                            stopAckTracker.onStopDispatchFailed()
                        }
                        continue
                    }
                    gattOpBusy = true
                    activeOp = op
                    val dispatched = writeCharacteristicCompat(op.targetGatt, op.characteristic, op.payload)
                    if (!dispatched) {
                        gattOpBusy = false
                        activeOp = null
                        if (op.isStopCommand) {
                            stopAckTracker.onStopDispatchFailed()
                        }
                        dropRemainingChunksOfCommandLocked(op.cmdId)
                        failAllPendingAcksLocked(IllegalStateException("BLE 写入命令失败"))
                        handler.post {
                            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "BLE 写入特征 0x1235 调用返回失败")
                        }
                        dispatchError("发送命令失败")
                        continue
                    }
                    scheduleActiveOpTimeoutLocked()
                    return
                }
                is GattOp.WriteDesc -> {
                    if (op.targetGatt !== gatt) continue
                    gattOpBusy = true
                    activeOp = op
                    pendingSubscribeStep = op.step
                    val dispatched = writeCccdDescriptor(op.targetGatt, op.descriptor, op.value)
                    if (!dispatched) {
                        gattOpBusy = false
                        activeOp = null
                        val failedStep = pendingSubscribeStep
                        pendingSubscribeStep = SUB_STEP_NONE
                        handleDescriptorDispatchFailureLocked(op.targetGatt, failedStep)
                        continue
                    }
                    scheduleActiveOpTimeoutLocked()
                    return
                }
            }
        }
    }

    /** 写失败时移除同一条命令的后续分片，避免残缺半截帧污染协议 */
    private fun dropRemainingChunksOfCommandLocked(cmdId: Long) {
        removeQueuedWritesLocked { it.cmdId == cmdId }
    }

    private fun handleDescriptorDispatchFailureLocked(targetGatt: BluetoothGatt, step: Int) {
        when (step) {
            SUB_STEP_STATUS -> {
                handler.post { failConnection("无法订阅板子状态通知") }
            }
            SUB_STEP_CLIPBOARD -> {
                clipboardCharacteristic?.let { clip ->
                    runCatching { targetGatt.setCharacteristicNotification(clip, false) }
                }
                clipboardSubscribed = false
                Log.w(TAG, "writeDescriptor(0x1237) failed, degrading to 1-way mode")
                markReadyLocked(targetGatt)
            }
            SUB_STEP_CLIPBOARD_TOGGLE_ON -> {
                clipboardCharacteristic?.let { clip ->
                    runCatching { targetGatt.setCharacteristicNotification(clip, false) }
                }
                clipboardSubscribed = false
                publishState()
            }
            SUB_STEP_CLIPBOARD_TOGGLE_OFF -> {
                clipboardSubscribed = false
                publishState()
            }
            else -> Unit
        }
    }

    private fun writeCharacteristicCompat(
        targetGatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        chunk: ByteArray
    ): Boolean {
        return try {
            val useNoRsp =
                (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
            val writeType = if (useNoRsp) {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                targetGatt.writeCharacteristic(
                    characteristic,
                    chunk,
                    writeType
                ) == BluetoothStatusCodes.SUCCESS
            } else {
                characteristic.writeType = writeType
                @Suppress("DEPRECATION")
                characteristic.value = chunk
                @Suppress("DEPRECATION")
                targetGatt.writeCharacteristic(characteristic)
            }
        } catch (e: Exception) {
            Log.e(TAG, "writeCharacteristic error", e)
            false
        }
    }

    /** 必须在 gattLock 内调用（持久化与日志等 I/O 统一下沉到主线程异步执行，避免持锁阻塞 BLE 回调） */
    private fun markReadyLocked(connectedGatt: BluetoothGatt) {
        if (connectedGatt !== gatt) return
        handler.removeCallbacks(connectionTimeout)
        handler.removeCallbacks(mtuFallbackRunnable)
        ready = true
        connecting = false
        val addr = connectedGatt.device.address
        val name = try {
            connectedGatt.device.name?.takeIf { it.isNotBlank() } ?: BOARD_NAME_HINT
        } catch (_: SecurityException) {
            BOARD_NAME_HINT
        }
        connectedAddress = addr
        connectedDeviceName = name
        pendingAddress = null
        val negotiatedMtu = mtu
        val clipSub = clipboardSubscribed
        val shouldHandshakeV2 = clipSub && boardClipV2MaxWireBytes > 0 && !clipCapHandshakeSent
        completeConnectWaiterLocked(true)
        publishState()
        handler.post {
            if (!addr.isNullOrBlank()) {
                context.getSharedPreferences("hidble_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("board_address", addr)
                    .apply()
                TerminalRegistry.saveAddressString(context, TerminalRegistry.byId(TerminalRegistry.ESP32_S3), addr)
            }
            LogStore.append(
                LogChannel.PHONE_BOARD,
                LogLevel.OK,
                "蓝牙链路就绪：$name (MTU=$negotiatedMtu，0x1237=${if (clipSub) "双向已订阅" else "单向/未订阅"})"
            )
        }
        if (shouldHandshakeV2) {
            scheduleClipCapV2Handshake()
        }
        dispatchConnectionChanged(true)
    }

    /** 通过 commandMutex 串行下发 CLIP_CAP:2 并消费其 OK 回执，杜绝孤儿 OK 串包污染打字/粘贴流水线 */
    private fun scheduleClipCapV2Handshake() {
        configScope.launch {
            try {
                commandMutex.withLock {
                    if (!ready || !clipboardSubscribed || boardClipV2MaxWireBytes <= 0 || clipCapHandshakeSent) {
                        return@withLock
                    }
                    clipCapHandshakeSent = true
                    val resp = awaitSingleCommandAck("CLIP_CAP:2", 5_000L)
                    if (resp == "OK") {
                        LogStore.append(
                            LogChannel.PHONE_BOARD,
                            LogLevel.OK,
                            "双向剪贴板 V2 握手成功（线上限 ${boardClipV2MaxWireBytes / 1024} KiB，自动压缩最高 384 KiB）"
                        )
                    } else {
                        clipCapHandshakeSent = false
                    }
                }
            } catch (_: CancellationException) {
                clipCapHandshakeSent = false
            } catch (e: Exception) {
                clipCapHandshakeSent = false
                Log.w(TAG, "CLIP_CAP:2 handshake skipped: ${e.message}")
            }
        }
    }

    private fun failConnection(message: String) {
        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "连接失败：$message")
        handler.removeCallbacks(connectionTimeout)
        val failedGatt: BluetoothGatt?
        synchronized(gattLock) {
            failedGatt = gatt
            resetConnectionFieldsLocked("Board connection failed: $message")
            completeConnectWaiterLocked(false)
        }
        resetDesiredConfigSync()
        PcClipboardStore.resetAssembler()
        try {
            failedGatt?.disconnect()
            failedGatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "close failed GATT", e)
        }
        publishState()
        dispatchError(message)
        dispatchConnectionChanged(false)
    }

    private fun closeCurrentGatt() {
        handler.removeCallbacks(connectionTimeout)
        val oldGatt: BluetoothGatt?
        synchronized(gattLock) {
            oldGatt = gatt
            resetConnectionFieldsLocked("Board connection closed")
            completeConnectWaiterLocked(false)
        }
        resetDesiredConfigSync()
        PcClipboardStore.resetAssembler()
        try {
            oldGatt?.disconnect()
            oldGatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "close previous GATT failed", e)
        }
        publishState()
    }

    /** 必须在 gattLock 内调用：完整清空 GATT 状态、写队列与挂起 ACK，杜绝重连卡死 */
    private fun resetConnectionFieldsLocked(cancelReason: String) {
        handler.removeCallbacks(mtuFallbackRunnable)
        cancelActiveOpTimeoutLocked()
        stopAckTracker.reset()
        debugAssembler.reset()
        gatt = null
        cmdCharacteristic = null
        notifyCharacteristic = null
        clipboardCharacteristic = null
        ready = false
        connecting = false
        clipboardSubscribed = false
        usbMounted = null
        pcPasteReady = false
        pcHelperOs = null
        pcHelperClipV2 = false
        detectedHostOs = null
        supportsTextEscaped = false
        supportsHookMode = null
        supportsHookBinary = false
        boardClipV2MaxWireBytes = 0
        firmwareVersion = null
        clipCapHandshakeSent = false
        syncedSpeed = null
        syncedUmod = null
        syncedAsciiAlt = null
        syncedKeyRolling = null
        pendingSubscribeStep = SUB_STEP_NONE
        gattOpBusy = false
        activeOp = null
        servicesDiscoveryStarted = false
        gattOpQueue.clear()
        connectedAddress = null
        connectedDeviceName = null
        pendingAddress = null
        cancelAllPendingAcksLocked(cancelReason)
    }

    /** 必须在 gattLock 内调用 */
    private fun cancelAllPendingAcksLocked(reason: String) {
        val ex = CancellationException(reason)
        while (pendingCommandAcks.isNotEmpty()) {
            pendingCommandAcks.removeFirst().deferred.cancel(ex)
        }
    }

    /** 必须在 gattLock 内调用 */
    private fun failAllPendingAcksLocked(cause: Throwable) {
        while (pendingCommandAcks.isNotEmpty()) {
            pendingCommandAcks.removeFirst().deferred.completeExceptionally(cause)
        }
    }

    /** 必须在 gattLock 内调用 */
    private fun completeConnectWaiterLocked(ok: Boolean) {
        pendingConnectResult?.complete(ok)
        pendingConnectResult = null
    }

    /** 将一段文本拆为多条不超过 800 UTF-8 字节的固件命令（TEXT:... / KEY:ENTER） */
    private fun splitTextToCommands(text: String): List<String> =
        BleCommandChunker.splitTextToCommands(text, maxBytes = 800)

    /** 批量异步发送文本（不等待 ACK） */
    fun sendText(text: String) {
        for (cmd in splitTextToCommands(text)) {
            if (!sendCommand(cmd)) break
        }
    }

    /** 串行发送单条命令并等待固件返回对应应答（OK / ERR:... / DBG:...） */
    suspend fun sendCommandAwait(command: String, timeoutMs: Long = 15_000): String =
        commandMutex.withLock {
            val filter: (String) -> Boolean = if (command.equals("DEBUG", ignoreCase = true)) {
                { it.startsWith("DBG:") || it.startsWith("ERR") }
            } else {
                { it == "OK" || it.startsWith("ERR") }
            }
            awaitSingleCommandAck(command, timeoutMs, filter)
        }

    /** 串行拆分发送文本，逐条等待固件对应 ACK，消除多行/长块 ACK 错位 */
    suspend fun sendTextAwait(text: String, timeoutMs: Long = 15_000): String =
        commandMutex.withLock {
            val cmds = splitTextToCommands(text)
            if (cmds.isEmpty()) return@withLock "OK"
            var lastResp = "OK"
            for (cmd in cmds) {
                lastResp = awaitSingleCommandAck(cmd, timeoutMs)
                if (lastResp.startsWith("ERR")) return@withLock lastResp
            }
            lastResp
        }

    /** 仅在连接内参数变更时才串行同步，消除每次点击发送前的 BLE 往返延迟（对旧固件自动兼容 KEY_ROLL） */
    suspend fun ensureTypingConfigSynced(
        speedLevel: Int,
        unicodeMode: Int,
        asciiAltEnabled: Boolean,
        keyRollingEnabled: Boolean = false
    ) {
        val safeSpeed = speedLevel.coerceIn(1, 10)
        val safeMode = TypingEngine.sanitizeMode(unicodeMode)
        synchronized(configLock) {
            desiredSpeed = safeSpeed
            desiredUmod = safeMode
            desiredAsciiAlt = asciiAltEnabled
            desiredKeyRolling = keyRollingEnabled
        }
        commandMutex.withLock {
            syncConfigLocked(
                speedLevel = safeSpeed,
                unicodeMode = safeMode,
                asciiAltEnabled = asciiAltEnabled,
                keyRollingEnabled = keyRollingEnabled,
                throwOnError = true
            )
        }
    }

    /** 必须在 commandMutex 锁内调用，直接走 awaitSingleCommandAck 严禁重入 sendCommandAwait */
    private suspend fun syncConfigLocked(
        speedLevel: Int? = null,
        unicodeMode: Int? = null,
        asciiAltEnabled: Boolean? = null,
        keyRollingEnabled: Boolean? = null,
        throwOnError: Boolean = false
    ) {
        if (!ready) return
        val steps = BleConfigSyncPlanner.plan(
            synced = BleSyncedConfig(
                speed = syncedSpeed,
                umod = syncedUmod,
                asciiAlt = syncedAsciiAlt,
                keyRolling = syncedKeyRolling
            ),
            speedLevel = speedLevel,
            unicodeMode = unicodeMode,
            asciiAltEnabled = asciiAltEnabled,
            keyRollingEnabled = keyRollingEnabled,
            supportsTextEscaped = supportsTextEscaped
        )
        for (step in steps) {
            val resp = awaitSingleCommandAck(step.command, 5_000L)
            if (step.field == BleConfigField.KEY_ROLL && resp.startsWith("ERR:INVALID_CMD")) {
                syncedKeyRolling = false
                continue
            }
            if (resp.startsWith("ERR")) {
                if (throwOnError) {
                    if (step.field == BleConfigField.UMOD &&
                        step.intValue == TypingEngine.MODE_HOOK &&
                        resp.startsWith("ERR:INVALID_MODE")
                    ) {
                        error("当前开发板固件暂不支持「钩子翻译」模式，请刷写最新固件或改用 Windows GBK / 双向瞬发粘贴")
                    }
                    error(resp)
                } else {
                    return
                }
            }
            when (step.field) {
                BleConfigField.SPEED -> syncedSpeed = step.intValue
                BleConfigField.UMOD -> syncedUmod = step.intValue
                BleConfigField.ASCII_ALT -> syncedAsciiAlt = step.boolValue
                BleConfigField.KEY_ROLL -> syncedKeyRolling = step.boolValue
            }
        }
    }

    /** 将零散/高频配置变更合并并经 commandMutex 串行同步，彻底避免孤儿 OK 污染流水线 ACK 及滑杆频写 Flash */
    private fun scheduleConfigSync(
        speedLevel: Int? = null,
        unicodeMode: Int? = null,
        asciiAltEnabled: Boolean? = null,
        keyRollingEnabled: Boolean? = null,
        debounceMs: Long = 0L
    ) {
        val now = SystemClock.elapsedRealtime()
        synchronized(configLock) {
            speedLevel?.let { desiredSpeed = it.coerceIn(1, 10) }
            unicodeMode?.let { desiredUmod = TypingEngine.sanitizeMode(it) }
            asciiAltEnabled?.let { desiredAsciiAlt = it }
            keyRollingEnabled?.let { desiredKeyRolling = it }
            if (!ready) return
            configSyncDirty = true
            val safeDebounce = debounceMs.coerceAtLeast(0L)
            if (safeDebounce > 0L) {
                configSyncNotBeforeMs = now + safeDebounce
            } else if (configSyncNotBeforeMs > now) {
                configSyncNotBeforeMs = now
            }
            if (configSyncJob?.isActive == true) return
            val nextJob = configScope.launch(start = CoroutineStart.LAZY) {
                drainDesiredConfigLoop()
            }
            configSyncJob = nextJob
            nextJob.start()
        }
    }

    private suspend fun drainDesiredConfigLoop() {
        val myJob = currentCoroutineContext()[Job]
        try {
            while (true) {
                val waitMs: Long
                val snapshot: DesiredConfigSnapshot?
                synchronized(configLock) {
                    if (!ready || !configSyncDirty) {
                        configSyncDirty = false
                        if (configSyncJob === myJob) configSyncJob = null
                        return
                    }
                    val now = SystemClock.elapsedRealtime()
                    if (now < configSyncNotBeforeMs) {
                        waitMs = configSyncNotBeforeMs - now
                        snapshot = null
                    } else {
                        waitMs = 0L
                        configSyncDirty = false
                        snapshot = DesiredConfigSnapshot(
                            speed = desiredSpeed,
                            umod = desiredUmod,
                            asciiAlt = desiredAsciiAlt,
                            keyRolling = desiredKeyRolling
                        )
                    }
                }
                if (waitMs > 0L) {
                    delay(waitMs)
                    continue
                }
                val cfg = snapshot ?: continue
                try {
                    commandMutex.withLock {
                        if (!ready) return
                        syncConfigLocked(
                            speedLevel = cfg.speed,
                            unicodeMode = cfg.umod,
                            asciiAltEnabled = cfg.asciiAlt,
                            keyRollingEnabled = cfg.keyRolling,
                            throwOnError = false
                        )
                    }
                } catch (_: CancellationException) {
                    return
                } catch (e: Exception) {
                    Log.w(TAG, "Deferred config sync skipped: ${e.message}")
                    return
                }
            }
        } finally {
            synchronized(configLock) {
                if (configSyncJob === myJob) {
                    configSyncJob = null
                }
            }
        }
    }

    private fun resetDesiredConfigSync() {
        val toCancel: Job?
        synchronized(configLock) {
            toCancel = configSyncJob
            configSyncJob = null
            configSyncDirty = false
            configSyncNotBeforeMs = 0L
            desiredSpeed = null
            desiredUmod = null
            desiredAsciiAlt = null
            desiredKeyRolling = null
        }
        toCancel?.cancel()
    }

    fun invalidateConfigSync() {
        syncedSpeed = null
        syncedUmod = null
        syncedAsciiAlt = null
        syncedKeyRolling = null
    }

    private data class PipelineInFlight(
        val index: Int,
        val cmdId: Long,
        val entry: PendingAck
    )

    /**
     * BLE 滑动窗口流水线发送（默认 maxInFlight = 2）：
     * ESP32 键入第 i 批时，第 i+1 批已预存入板子 512KB PSRAM 缓冲，彻底消除批间与换行 BLE 往返停顿；
     * 暂停时立即停止预喂并自然排空在途批次；急停或断连时立即取消全部挂起等待，并清理未发残片防止 ACK 错位。
     */
    suspend fun streamCommandsPipelined(
        commands: List<String>,
        maxInFlight: Int = 2,
        timeoutMs: Long = 25_000L,
        interBatchDelayMs: Long = 0L,
        isPaused: () -> Boolean = { false },
        isCancelled: () -> Boolean = { false },
        onPauseWait: suspend () -> Unit = {},
        onCommandAck: (completedIndex: Int) -> Unit = {}
    ) = commandMutex.withLock {
        if (commands.isEmpty()) return@withLock
        val window = maxInFlight.coerceIn(1, 3)
        val inFlight = ArrayDeque<PipelineInFlight>()
        var nextSendIdx = 0
        val ackFilter: (String) -> Boolean = { it == "OK" || it.startsWith("ERR") }

        fun enqueueNext() {
            val cmd = commands[nextSendIdx]
            lateinit var entry: PendingAck
            val cmdId: Long
            synchronized(gattLock) {
                if (!ready || cmdCharacteristic == null || gatt == null) {
                    error("外接键盘板未连接")
                }
                entry = PendingAck(CompletableDeferred(), ackFilter, epoch = stopAckTracker.stopEpoch)
                pendingCommandAcks.addLast(entry)
                val pair = enqueueSingleCommandDeferredPumpLocked(cmd)
                if (pair == null) {
                    pendingCommandAcks.remove(entry)
                    error("发送命令失败：开发板未就绪")
                }
                cmdId = pair.first
                pumpNextGattOpLocked()
            }
            inFlight.addLast(PipelineInFlight(nextSendIdx, cmdId, entry))
            nextSendIdx++
        }

        try {
            while (nextSendIdx < commands.size || inFlight.isNotEmpty()) {
                if (isCancelled()) throw CancellationException("Output stopped")

                if (isPaused()) {
                    while (inFlight.isNotEmpty()) {
                        if (isCancelled()) throw CancellationException("Output stopped")
                        val item = inFlight.first()
                        val resp = withTimeout(timeoutMs) { item.entry.deferred.await() }
                        inFlight.removeFirst()
                        if (resp.startsWith("ERR")) error(resp)
                        onCommandAck(item.index)
                    }
                    onPauseWait()
                    continue
                }

                while (nextSendIdx < commands.size && inFlight.size < window && !isPaused() && !isCancelled()) {
                    enqueueNext()
                }

                if (inFlight.isNotEmpty()) {
                    val item = inFlight.first()
                    val resp = try {
                        withTimeout(timeoutMs) { item.entry.deferred.await() }
                    } catch (e: TimeoutCancellationException) {
                        LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "等待开发板流水线响应超时 (${timeoutMs}ms)")
                        throw e
                    }
                    inFlight.removeFirst()
                    if (resp.startsWith("ERR")) error(resp)
                    onCommandAck(item.index)
                    if (interBatchDelayMs > 0L && (nextSendIdx < commands.size || inFlight.isNotEmpty()) && !isCancelled()) {
                        delay(interBatchDelayMs)
                    }
                }
            }
        } finally {
            if (inFlight.isNotEmpty()) {
                val abortedCmdIds = HashSet<Long>(inFlight.size)
                synchronized(gattLock) {
                    while (inFlight.isNotEmpty()) {
                        val item = inFlight.removeFirst()
                        abortedCmdIds += item.cmdId
                        pendingCommandAcks.remove(item.entry)
                        item.entry.deferred.cancel(CancellationException("Pipeline aborted"))
                    }
                    val activeCmdId = (activeOp as? GattOp.WriteChar)?.cmdId
                    removeQueuedWritesLocked { op ->
                        op.cmdId in abortedCmdIds && op.cmdId != activeCmdId
                    }
                    // 若非主动 stopOutput 触发（如超时或错误），向板子补发 STOP 并同步计入 stopEpoch/pendingStopAckCount
                    val currentGatt = gatt
                    val characteristic = cmdCharacteristic
                    if (ready && !isCancelled() && currentGatt != null && characteristic != null) {
                        enqueueStopLocked(currentGatt, characteristic)
                        pumpNextGattOpLocked()
                    }
                }
            }
        }
    }

    /**
     * 双向 Raw HID 瞬发粘贴（支持 V1 32 KiB 与 V2 128 KiB 物理 / 384 KiB Raw Deflate 压缩）：
     * 经 BLE 0x1235 推送 Base64 分片，板子经 Raw HID (0xCC) 传给电脑剪贴板并按窗口焦点状态决定
     * 触发硬件 Ctrl+V/Cmd+V（返回 "OK:PASTED"）或仅写剪贴板防误贴（返回 "OK:PASTED_MANUAL"）。
     */
    suspend fun sendInstantPasteAwait(
        text: String,
        autoPaste: Boolean = true,
        timeoutMs: Long = 4500L,
        onProgress: ((sentPlainBytes: Int, totalPlainBytes: Int) -> Unit)? = null
    ): String = commandMutex.withLock {
        val plan = ClipboardCodecV2.encodeForInstantPaste(
            text = text,
            boardMaxWireBytes = boardClipV2MaxWireBytes,
            helperSupportsV2 = pcHelperClipV2
        )
        val readyPlan = when (plan) {
            ClipboardCodecV2.PasteEncodePlan.Empty -> return@withLock "OK:PASTED"
            is ClipboardCodecV2.PasteEncodePlan.UpgradeRequired ->
                return@withLock "ERR:UPGRADE:${plan.component}:${plan.reason}"
            is ClipboardCodecV2.PasteEncodePlan.TooLarge ->
                return@withLock "ERR:PASTE_TOO_LARGE:${plan.reason}"
            is ClipboardCodecV2.PasteEncodePlan.Ready -> plan
        }

        val wire = readyPlan.wireBytes
        val flags = (if (autoPaste) ClipboardCodecV2.PASTE_FLAG_AUTO_PASTE else 0) or
            (if (readyPlan.compressed) ClipboardCodecV2.PASTE_FLAG_DEFLATE else 0)
        val beginCmd = String.format(
            Locale.US,
            "PASTE_BEGIN:%d:%04X:%d",
            wire.size,
            readyPlan.crc16,
            flags
        )

        val enqueuedCmdIds = HashSet<Long>()
        lateinit var entry: PendingAck
        var totalGattPackets = 0
        val currentMtu: Int

        synchronized(gattLock) {
            if (!ready || cmdCharacteristic == null || gatt == null) {
                error("外接键盘板未连接")
            }
            currentMtu = mtu
            cancelAllPendingAcksLocked("Superseded")
            val startStopEpoch = stopAckTracker.stopEpoch
            entry = PendingAck(
                deferred = CompletableDeferred(),
                filter = { resp ->
                    resp == "OK:PASTED" || resp == "OK:PASTED_MANUAL" || resp.startsWith("ERR")
                },
                epoch = startStopEpoch
            )
            pendingCommandAcks.addLast(entry)

            fun enqueuePasteLine(line: String, onLastChunkWritten: (() -> Unit)? = null) {
                val pair = enqueueSingleCommandDeferredPumpLocked(line, onLastChunkWritten)
                    ?: run {
                        pendingCommandAcks.remove(entry)
                        error("发送命令失败：开发板未就绪")
                    }
                enqueuedCmdIds += pair.first
                totalGattPackets += pair.second
            }

            enqueuePasteLine(beginCmd)
            val rawChunkSize = ClipboardCodecV2.pasteRawChunkSizeForMtu(currentMtu)
            var offset = 0
            while (offset < wire.size) {
                val end = minOf(offset + rawChunkSize, wire.size)
                val b64 = Base64.encodeToString(wire, offset, end - offset, Base64.NO_WRAP)
                val reportedPlain = if (end >= wire.size) {
                    (readyPlan.plainBytes * 95L / 100L).toInt().coerceAtMost(readyPlan.plainBytes)
                } else {
                    (readyPlan.plainBytes.toLong() * end.toLong() * 95L / (wire.size.toLong() * 100L)).toInt()
                }
                val progressCb = if (onProgress != null) {
                    { onProgress.invoke(reportedPlain, readyPlan.plainBytes) }
                } else {
                    null
                }
                enqueuePasteLine("PASTE_B64:$b64", progressCb)
                offset = end
            }
            enqueuePasteLine("PASTE_END")
            pumpNextGattOpLocked()
        }

        val estimatedBleMs = totalGattPackets * 20L
        val estimatedUsbAndPcMs = 3500L + (wire.size / 12L)
        val effectiveTimeoutMs = maxOf(
            timeoutMs,
            (estimatedBleMs + estimatedUsbAndPcMs).coerceIn(4500L, 45_000L)
        )

        var completedNormally = false
        try {
            val resp = withTimeout(effectiveTimeoutMs) { entry.deferred.await() }
            completedNormally = true
            resp
        } catch (e: TimeoutCancellationException) {
            LogStore.append(
                LogChannel.PHONE_BOARD,
                LogLevel.WARN,
                "瞬发粘贴等待超时 (${effectiveTimeoutMs}ms，原文${readyPlan.plainBytes}B/线上${wire.size}B，MTU=$currentMtu，共${totalGattPackets}包)，已清理残留分片"
            )
            throw e
        } finally {
            synchronized(gattLock) {
                pendingCommandAcks.remove(entry)
                // 无论超时取消还是提前收到 ERR:*，只要队列中仍有本次粘贴未发分片，必须彻底清场防止污染后续降级打字
                var droppedAnyRemaining = false
                if (enqueuedCmdIds.isNotEmpty()) {
                    val activeCmdId = (activeOp as? GattOp.WriteChar)?.cmdId
                    val beforeSize = gattOpQueue.size
                    removeQueuedWritesLocked { op ->
                        op.cmdId in enqueuedCmdIds && op.cmdId != activeCmdId
                    }
                    droppedAnyRemaining = gattOpQueue.size < beforeSize
                }
                if (!completedNormally || droppedAnyRemaining) {
                    // 仅在非主动 stopOutput 取消（stopEpoch 未递增）时补发 \nSTOP\n，避免与急停重复发两次 STOP
                    val currentGatt = gatt
                    val characteristic = cmdCharacteristic
                    if (ready && stopAckTracker.stopEpoch == entry.epoch && currentGatt != null && characteristic != null) {
                        enqueueStopLocked(currentGatt, characteristic)
                        pumpNextGattOpLocked()
                    }
                }
            }
        }
    }

    private suspend fun awaitSingleCommandAck(
        command: String,
        timeoutMs: Long,
        accept: (String) -> Boolean = { it == "OK" || it.startsWith("ERR") }
    ): String {
        lateinit var entry: PendingAck
        val dispatched: Boolean
        synchronized(gattLock) {
            if (!ready || cmdCharacteristic == null || gatt == null) {
                error("外接键盘板未连接")
            }
            cancelAllPendingAcksLocked("Superseded")
            entry = PendingAck(CompletableDeferred(), accept, epoch = stopAckTracker.stopEpoch)
            pendingCommandAcks.addLast(entry)
            dispatched = enqueueSingleCommandLocked(command)
            if (!dispatched) {
                pendingCommandAcks.remove(entry)
            }
        }
        if (!dispatched) error("发送命令失败：开发板未就绪")
        return try {
            withTimeout(timeoutMs) { entry.deferred.await() }
        } catch (e: TimeoutCancellationException) {
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "等待开发板指令响应超时 (${timeoutMs}ms)")
            throw e
        } finally {
            synchronized(gattLock) {
                pendingCommandAcks.remove(entry)
            }
        }
    }

    /** 必须在 gattLock 内调用：仅入队不立即触发 pump，返回 (cmdId, packetCount) 供批量入队调用方统计与清理 */
    private fun enqueueSingleCommandDeferredPumpLocked(
        command: String,
        onLastChunkWritten: (() -> Unit)? = null
    ): Pair<Long, Int>? {
        val currentGatt = gatt ?: return null
        val characteristic = cmdCharacteristic ?: return null
        if (!ready) return null
        val chunks = BleCommandChunker.chunkCommandForMtu(command, mtu)
        val id = cmdSeq.getAndIncrement()
        chunks.forEachIndexed { idx, chunk ->
            val cb = if (idx == chunks.lastIndex) onLastChunkWritten else null
            gattOpQueue.addLast(GattOp.WriteChar(currentGatt, characteristic, chunk, id, onWritten = cb))
        }
        return id to chunks.size
    }

    /** 必须在 gattLock 内调用 */
    private fun enqueueSingleCommandLocked(command: String): Boolean {
        if (enqueueSingleCommandDeferredPumpLocked(command) == null) return false
        pumpNextGattOpLocked()
        return true
    }

    /** 发起重连并等待真正就绪或失败（先关旧连接再挂 waiter，超时主动断开避免后台 15s 超时再弹红条） */
    suspend fun connectAndWait(device: BluetoothDevice, timeoutMs: Long = 6000): Boolean {
        if (ready) return true
        val waiter = CompletableDeferred<Boolean>()
        connectInternal(device, waiter)
        return try {
            withTimeout(timeoutMs) { waiter.await() }
        } catch (_: TimeoutCancellationException) {
            if (!ready) {
                closeCurrentGatt()
            }
            false
        } catch (ce: CancellationException) {
            if (!ready) {
                closeCurrentGatt()
            }
            throw ce
        } finally {
            synchronized(gattLock) {
                if (pendingConnectResult === waiter) pendingConnectResult = null
            }
        }
    }

    fun setSpeed(level: Int, debounceMs: Long = 180L) {
        scheduleConfigSync(speedLevel = level, debounceMs = debounceMs)
    }
    fun setUnicodeMode(mode: Int) {
        scheduleConfigSync(unicodeMode = mode)
    }
    fun setAsciiAltInGbk(enabled: Boolean) {
        scheduleConfigSync(asciiAltEnabled = enabled)
    }
    fun setKeyRolling(enabled: Boolean) {
        scheduleConfigSync(keyRollingEnabled = enabled)
    }
    fun syncAllSettings(
        speedLevel: Int,
        unicodeMode: Int,
        asciiAltEnabled: Boolean,
        keyRollingEnabled: Boolean,
        debounceMs: Long = 100L
    ) {
        scheduleConfigSync(
            speedLevel = speedLevel,
            unicodeMode = unicodeMode,
            asciiAltEnabled = asciiAltEnabled,
            keyRollingEnabled = keyRollingEnabled,
            debounceMs = debounceMs
        )
    }
    fun sendKey(key: String) {
        if (!ready) {
            dispatchError("外接键盘板未连接")
            return
        }
        configScope.launch {
            runCatching { sendCommandAwait("KEY:$key", timeoutMs = 5_000L) }
        }
    }
    fun sendMod(combo: String) {
        if (!ready) {
            dispatchError("外接键盘板未连接")
            return
        }
        configScope.launch {
            runCatching { sendCommandAwait("MOD:$combo", timeoutMs = 5_000L) }
        }
    }

    /** 手机系统蓝牙里已配对的外接键盘板（扫不到广播时的兜底） */
    fun bondedBoardDevices(): List<BluetoothDevice> {
        return try {
            bluetoothAdapter?.bondedDevices.orEmpty().filter { d ->
                val n = try { d.name } catch (_: SecurityException) { null } ?: ""
                n.contains("ESP32", true) || n.contains("Airkey", true) || n.contains("CareKey", true) || n.contains("Keyboard", true)
            }
        } catch (_: SecurityException) { emptyList() }
    }

    /** 上次成功连接过的板子地址 */
    fun lastBoardAddress(): String? =
        context.getSharedPreferences("hidble_prefs", Context.MODE_PRIVATE).getString("board_address", null)

    private val scanCallback = object : android.bluetooth.le.ScanCallback() {
        override fun onScanResult(callbackType: Int, result: android.bluetooth.le.ScanResult) {
            val device = result.device
            val mac = device.address ?: return
            val now = SystemClock.elapsedRealtime()
            val shouldEmit = synchronized(scanThrottleLock) {
                val prev = lastScanEmitMsByMac[mac]
                if (prev == null || now - prev >= SCAN_THROTTLE_PER_MAC_MS) {
                    lastScanEmitMsByMac[mac] = now
                    true
                } else {
                    false
                }
            }
            if (!shouldEmit) return
            val record = result.scanRecord
            val name = record?.deviceName
                ?: try { device.name } catch (_: SecurityException) { null }
            val hasBridgeService = record?.serviceUuids?.any { it == SERVICE_PARCEL_UUID } == true
            handler.post { onDeviceFound?.invoke(device, result.rssi, name, hasBridgeService) }
        }

        override fun onBatchScanResults(results: MutableList<android.bluetooth.le.ScanResult>) {
            results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            handler.removeCallbacks(scanTimeoutRunnable)
            LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "BLE 扫描失败 (errorCode=$errorCode)")
            handler.post { onScanStateChanged?.invoke(false) }
            dispatchError("扫描失败，错误码: $errorCode")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(
            callbackGatt: BluetoothGatt,
            status: Int,
            newState: Int
        ) {
            val isCurrent = synchronized(gattLock) { callbackGatt === gatt }
            if (!isCurrent) {
                runCatching { callbackGatt.close() }
                return
            }
            if (status != BluetoothGatt.GATT_SUCCESS &&
                newState != BluetoothProfile.STATE_DISCONNECTED
            ) {
                failConnection("BLE 连接失败，GATT 状态码 $status")
                return
            }
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d(TAG, "Connected, requesting high priority + MTU")
                synchronized(gattLock) { servicesDiscoveryStarted = false }
                runCatching { callbackGatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH) }
                runCatching {
                    callbackGatt.setPreferredPhy(
                        BluetoothDevice.PHY_LE_2M_MASK,
                        BluetoothDevice.PHY_LE_2M_MASK,
                        BluetoothDevice.PHY_OPTION_NO_PREFERRED
                    )
                }
                LogStore.append(LogChannel.PHONE_BOARD, LogLevel.OK, "BLE GATT 已连通，启用高速连接间隔并请求 MTU=517")
                if (callbackGatt.requestMtu(517)) {
                    handler.removeCallbacks(mtuFallbackRunnable)
                    handler.postDelayed(mtuFallbackRunnable, MTU_FALLBACK_DELAY_MS)
                } else {
                    synchronized(gattLock) { servicesDiscoveryStarted = true }
                    callbackGatt.discoverServices()
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                handler.removeCallbacks(connectionTimeout)
                synchronized(gattLock) {
                    if (callbackGatt !== gatt) {
                        runCatching { callbackGatt.close() }
                        return
                    }
                    resetConnectionFieldsLocked("Board disconnected (status=$status)")
                    completeConnectWaiterLocked(false)
                }
                resetDesiredConfigSync()
                PcClipboardStore.resetAssembler()
                runCatching { callbackGatt.close() }
                publishState()
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    LogStore.append(LogChannel.PHONE_BOARD, LogLevel.WARN, "BLE 连接已断开 (status=0)")
                } else {
                    LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "BLE 异常断开 (GATT status=$status)")
                    dispatchError("BLE 已断开，状态码 $status")
                }
                dispatchConnectionChanged(false)
            }
        }

        override fun onMtuChanged(callbackGatt: BluetoothGatt, mtu: Int, status: Int) {
            handler.removeCallbacks(mtuFallbackRunnable)
            val shouldDiscover = synchronized(gattLock) {
                if (callbackGatt !== gatt) return
                this@BoardBleManager.mtu = if (status == BluetoothGatt.GATT_SUCCESS) mtu else 23
                if (servicesDiscoveryStarted) {
                    false
                } else {
                    servicesDiscoveryStarted = true
                    true
                }
            }
            LogStore.append(
                LogChannel.PHONE_BOARD,
                if (status == BluetoothGatt.GATT_SUCCESS) LogLevel.INFO else LogLevel.WARN,
                "MTU 协商结果：mtu=${this@BoardBleManager.mtu} (status=$status)${if (shouldDiscover) "，开始发现 GATT 服务" else ""}"
            )
            if (shouldDiscover) {
                callbackGatt.discoverServices()
            }
        }

        override fun onServicesDiscovered(callbackGatt: BluetoothGatt, status: Int) {
            val isCurrent = synchronized(gattLock) { callbackGatt === gatt }
            if (!isCurrent) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                failConnection("板子服务发现失败: $status")
                return
            }
            val service = callbackGatt.getService(SERVICE_UUID)
            if (service == null) {
                failConnection("未找到 ESP32-S3 桥接服务 1234，请确认烧录的是 Bridge 固件")
                return
            }
            val cmd = service.getCharacteristic(CMD_CHAR_UUID)
            val notify = service.getCharacteristic(NOTIFY_CHAR_UUID)
            val clip = service.getCharacteristic(CLIPBOARD_CHAR_UUID)
            synchronized(gattLock) {
                cmdCharacteristic = cmd
                notifyCharacteristic = notify
                clipboardCharacteristic = clip
                clipboardSubscribed = false
                pendingSubscribeStep = SUB_STEP_NONE
            }
            LogStore.append(
                LogChannel.PHONE_BOARD,
                LogLevel.INFO,
                "发现桥接服务 0x1234（0x1237=${if (clip != null) "存在·双向固件" else "无·纯单向固件"}）"
            )

            if (cmd == null) {
                failConnection("未找到 ESP32-S3 写入特征 1235")
                return
            }
            if (notify == null) {
                synchronized(gattLock) { subscribeClipboardIfPresentLocked(callbackGatt) }
                return
            }
            if (!callbackGatt.setCharacteristicNotification(notify, true)) {
                failConnection("无法启用板子状态通知")
                return
            }
            val descriptor = notify.getDescriptor(CCCD_UUID)
            if (descriptor == null) {
                synchronized(gattLock) { subscribeClipboardIfPresentLocked(callbackGatt) }
            } else {
                synchronized(gattLock) {
                    enqueueGattOpLocked(
                        GattOp.WriteDesc(
                            callbackGatt,
                            descriptor,
                            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE,
                            SUB_STEP_STATUS
                        )
                    )
                }
            }
        }

        override fun onCharacteristicChanged(
            callbackGatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleCharacteristicChanged(callbackGatt, characteristic.uuid, value)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(callbackGatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            @Suppress("DEPRECATION")
            val raw = characteristic.value ?: return
            handleCharacteristicChanged(callbackGatt, characteristic.uuid, raw)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicWrite(
            callbackGatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            var writeErr = false
            var writtenCb: (() -> Unit)? = null
            synchronized(gattLock) {
                if (callbackGatt !== gatt) return
                val finished = activeOp as? GattOp.WriteChar ?: return
                if (characteristic.uuid != finished.characteristic.uuid) return
                cancelActiveOpTimeoutLocked()
                gattOpBusy = false
                activeOp = null
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    writeErr = true
                    if (finished.isStopCommand) {
                        stopAckTracker.onStopDispatchFailed()
                    }
                    dropRemainingChunksOfCommandLocked(finished.cmdId)
                    failAllPendingAcksLocked(IllegalStateException("特征值写入失败 (GATT status=$status)"))
                } else {
                    writtenCb = finished.onWritten
                }
                pumpNextGattOpLocked()
            }
            if (writeErr) {
                LogStore.append(LogChannel.PHONE_BOARD, LogLevel.ERROR, "BLE 写入特征 0x1235 失败 (GATT status=$status)")
                dispatchError("特征值写入失败: $status")
            } else {
                writtenCb?.let { runCatching { it.invoke() } }
            }
        }

        override fun onDescriptorWrite(
            callbackGatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            var failMsg: String? = null
            var logEntry: Pair<LogLevel, String>? = null
            var triggerClipV2Handshake = false
            synchronized(gattLock) {
                if (callbackGatt !== gatt) return
                val finished = activeOp as? GattOp.WriteDesc ?: return
                if (descriptor.uuid != finished.descriptor.uuid ||
                    descriptor.characteristic?.uuid != finished.descriptor.characteristic?.uuid
                ) return
                cancelActiveOpTimeoutLocked()
                val step = pendingSubscribeStep
                pendingSubscribeStep = SUB_STEP_NONE
                gattOpBusy = false
                activeOp = null

                when (step) {
                    SUB_STEP_STATUS -> {
                        if (status == BluetoothGatt.GATT_SUCCESS) {
                            logEntry = LogLevel.OK to "0x1236 状态回报通道订阅成功"
                            subscribeClipboardIfPresentLocked(callbackGatt)
                        } else {
                            failMsg = "启用板子状态通知失败: $status"
                        }
                    }
                    SUB_STEP_CLIPBOARD -> {
                        if (status == BluetoothGatt.GATT_SUCCESS) {
                            clipboardSubscribed = true
                            Log.i(TAG, "Subscribed bidirectional clipboard char 0x1237")
                            logEntry = LogLevel.OK to "0x1237 双向剪贴板通道订阅成功"
                        } else {
                            clipboardCharacteristic?.let { clip ->
                                runCatching { callbackGatt.setCharacteristicNotification(clip, false) }
                            }
                            clipboardSubscribed = false
                            Log.w(TAG, "Failed to subscribe clipboard char 0x1237 (status=$status), continuing in 1-way keyboard mode")
                            logEntry = LogLevel.WARN to "0x1237 订阅失败 (status=$status)，降级为单向键盘模式"
                        }
                        markReadyLocked(callbackGatt)
                    }
                    SUB_STEP_CLIPBOARD_TOGGLE_ON -> {
                        if (status == BluetoothGatt.GATT_SUCCESS) {
                            clipboardSubscribed = true
                            clipCapHandshakeSent = false
                            if (ready && boardClipV2MaxWireBytes > 0) {
                                triggerClipV2Handshake = true
                            }
                            logEntry = LogLevel.OK to "动态开启 0x1237 订阅：成功"
                        } else {
                            clipboardCharacteristic?.let { clip ->
                                runCatching { callbackGatt.setCharacteristicNotification(clip, false) }
                            }
                            clipboardSubscribed = false
                            logEntry = LogLevel.ERROR to "动态开启 0x1237 订阅：失败 (status=$status)"
                        }
                        Log.i(TAG, "Dynamic subscribe 0x1237 result=$clipboardSubscribed status=$status")
                        publishState()
                    }
                    SUB_STEP_CLIPBOARD_TOGGLE_OFF -> {
                        clipboardSubscribed = false
                        clipCapHandshakeSent = false
                        Log.i(TAG, "Dynamic unsubscribe 0x1237 status=$status")
                        logEntry = LogLevel.INFO to "动态退订 0x1237（已切为纯单向，status=$status）"
                        publishState()
                    }
                    else -> {
                        if (status == BluetoothGatt.GATT_SUCCESS && !ready) {
                            markReadyLocked(callbackGatt)
                        }
                    }
                }
                pumpNextGattOpLocked()
            }
            logEntry?.let { (level, msg) -> LogStore.append(LogChannel.PHONE_BOARD, level, msg) }
            if (triggerClipV2Handshake) {
                scheduleClipCapV2Handshake()
            }
            failMsg?.let { failConnection(it) }
        }
    }

    private fun handleCharacteristicChanged(callbackGatt: BluetoothGatt, uuid: UUID, raw: ByteArray) {
        if (uuid == NOTIFY_CHAR_UUID) {
            val rawData = raw.toString(Charsets.UTF_8)
            if (rawData.isEmpty()) return
            var checkPendingKeyRollAfterLock = false
            var triggerClipV2Handshake = false
            var logEntry: Triple<LogChannel, LogLevel, String>? = null
            var resolvedData: String? = null
            val validConn = synchronized(gattLock) {
                if (callbackGatt !== gatt) return@synchronized false
                val data = debugAssembler.feed(rawData) ?: return@synchronized false
                resolvedData = data
                when (val notice = BleStatusLineParser.parse(data)) {
                    is BleStatusNotice.UsbState -> {
                        val changed = usbMounted != notice.mounted
                        usbMounted = notice.mounted
                        if (!notice.mounted) {
                            pcPasteReady = false
                            pcHelperOs = null
                            pcHelperClipV2 = false
                            detectedHostOs = null
                        }
                        publishState()
                        if (changed) {
                            logEntry = if (notice.mounted) {
                                Triple(LogChannel.BOARD_PC, LogLevel.OK, "硬件 USB 已挂载电脑 HID (STATUS:USB=1)")
                            } else {
                                Triple(LogChannel.BOARD_PC, LogLevel.WARN, "硬件 USB 未连接电脑或仅供电 (STATUS:USB=0)")
                            }
                        }
                    }
                    is BleStatusNotice.FirmwareVersion -> {
                        val ver = notice.version.takeIf { it.isNotBlank() }
                        if (ver != null && firmwareVersion != ver) {
                            firmwareVersion = ver
                            publishState()
                            logEntry = Triple(LogChannel.PHONE_BOARD, LogLevel.OK, "硬件固件版本：v$ver")
                        }
                    }
                    is BleStatusNotice.Caps -> {
                        // 兼容低 MTU=23 拆分下发 STATUS:CAPS=TEXTN / HOOK3 / HOOKB / CLIP2=128
                        if (notice.hasHook) {
                            supportsHookMode = true
                        } else if (supportsHookMode == null && notice.clipV2MaxWireBytes == null && !notice.hasHookBinary) {
                            supportsHookMode = false
                        }
                        if (notice.hasHookBinary) {
                            supportsHookBinary = true
                        }
                        if (notice.hasTextN && !supportsTextEscaped) {
                            supportsTextEscaped = true
                            logEntry = Triple(LogChannel.BOARD_PC, LogLevel.OK, "硬件支持多行流式极速输入 (${notice.raw})")
                            checkPendingKeyRollAfterLock = true
                        }
                        notice.clipV2MaxWireBytes?.let { capBytes ->
                            boardClipV2MaxWireBytes = capBytes
                            if (ready && clipboardSubscribed && !clipCapHandshakeSent) {
                                triggerClipV2Handshake = true
                            }
                        }
                        publishState()
                    }
                    BleStatusNotice.NumLockUnknown -> {
                        logEntry = Triple(
                            LogChannel.BOARD_PC,
                            LogLevel.WARN,
                            "电脑未回报 NumLock 状态，已跳过自动切换防误关；若出现方向跳转请手动确认电脑 NumLock 开启"
                        )
                    }
                    is BleStatusNotice.HostOs -> {
                        val changed = detectedHostOs != notice.os
                        detectedHostOs = notice.os
                        if (pcPasteReady && pcHelperOs == null && notice.os != null) {
                            pcHelperOs = notice.os
                        }
                        publishState()
                        if (changed && notice.os != null) {
                            val osLabel = if (notice.os == "MAC") "macOS" else "Windows"
                            logEntry = Triple(LogChannel.BOARD_PC, LogLevel.OK, "硬件识别到宿主机系统：$osLabel (${notice.raw})")
                        }
                    }
                    is BleStatusNotice.PasteVersion -> {
                        val changed = pcHelperClipV2 != notice.v2
                        pcHelperClipV2 = notice.v2
                        publishState()
                        if (changed && notice.v2) {
                            logEntry = Triple(LogChannel.BOARD_PC, LogLevel.OK, "电脑瞬发助手已就绪 V2 大文本压缩通道（最高 384 KiB）")
                        }
                    }
                    is BleStatusNotice.PasteState -> {
                        if (notice.ready) {
                            val nextV2 = notice.helperV2 ?: if (pcPasteReady) pcHelperClipV2 else false
                            val changed = !pcPasteReady ||
                                (notice.os != null && pcHelperOs != notice.os) ||
                                pcHelperClipV2 != nextV2
                            pcPasteReady = true
                            pcHelperClipV2 = nextV2
                            if (notice.os != null) {
                                pcHelperOs = notice.os
                                detectedHostOs = notice.os
                            }
                            publishState()
                            if (changed) {
                                val osLabel = when (pcHelperOs) {
                                    "MAC" -> "macOS"
                                    "WIN" -> "Windows"
                                    else -> "PC"
                                }
                                val verTag = if (pcHelperClipV2) " V2（最高 384 KiB）" else ""
                                logEntry = Triple(LogChannel.BOARD_PC, LogLevel.OK, "检测到 $osLabel 瞬发粘贴助手${verTag}在线（点击发送将秒出整段）")
                            }
                        } else {
                            val changed = pcPasteReady
                            pcPasteReady = false
                            pcHelperOs = null
                            pcHelperClipV2 = false
                            publishState()
                            if (changed) {
                                logEntry = Triple(LogChannel.BOARD_PC, LogLevel.INFO, "PC 瞬发粘贴助手已离线，自动切回极速硬件打字")
                            }
                        }
                    }
                    is BleStatusNotice.DebugReport -> {
                        notice.usbMounted?.let { usbMounted = it }
                        notice.detectedHostOs?.let { detectedHostOs = it }
                        if (notice.hasHelperUpdate) {
                            pcPasteReady = notice.pcPasteReady
                            pcHelperOs = notice.pcHelperOs
                            if (!notice.pcPasteReady) {
                                pcHelperClipV2 = false
                            }
                        }
                        notice.pcHelperClipV2?.let { pcHelperClipV2 = it }
                        notice.clipV2MaxWireBytes?.let { capBytes ->
                            boardClipV2MaxWireBytes = capBytes
                            if (ready && clipboardSubscribed && !clipCapHandshakeSent) {
                                triggerClipV2Handshake = true
                            }
                        }
                        if (notice.hasTextN) {
                            supportsTextEscaped = true
                        }
                        if (notice.hasHook) {
                            supportsHookMode = true
                        } else if (notice.hasCapsField && supportsHookMode == null) {
                            supportsHookMode = false
                        }
                        if (notice.hasHookBinary) {
                            supportsHookBinary = true
                        }
                        notice.firmwareVersion?.let { firmwareVersion = it }
                        publishState()
                        logEntry = Triple(LogChannel.BOARD_PC, LogLevel.INFO, "硬件诊断回报：${notice.raw}")
                    }
                    BleStatusNotice.StoppedAck -> {
                        logEntry = Triple(LogChannel.BOARD_PC, LogLevel.WARN, "硬件确认已急停并释放全部按键 (OK:STOPPED)")
                    }
                    is BleStatusNotice.FirmwareError -> {
                        val ch = if (notice.isHidError) LogChannel.BOARD_PC else LogChannel.PHONE_BOARD
                        logEntry = Triple(ch, LogLevel.ERROR, "固件返回错误：${notice.raw}")
                    }
                    is BleStatusNotice.OtherStatus, is BleStatusNotice.PlainAck -> Unit
                }
                if (data == "OK:STOPPED") {
                    if (stopAckTracker.onStoppedAckReceived()) {
                        val curStopEpoch = stopAckTracker.stopEpoch
                        // 仅取消本次 STOP 之前入队的旧 ACK，保留急停后立即下发的配置恢复指令 ACK
                        val it = pendingCommandAcks.iterator()
                        while (it.hasNext()) {
                            val entry = it.next()
                            if (entry.epoch < curStopEpoch) {
                                it.remove()
                                entry.deferred.cancel(CancellationException("Board output stopped"))
                            }
                        }
                    } else {
                        // 物理 BOOT 键触发的外部急停，取消全部在途 ACK
                        cancelAllPendingAcksLocked("Board output stopped")
                    }
                } else if (!data.startsWith("STATUS")) {
                    // 存在未确认 STOP 时，旧命令残余的 OK/ERR 仅能匹配 STOP 前的旧代次，严禁误杀急停后的新命令；超过自愈窗自动放行
                    val pendingStops = stopAckTracker.effectivePendingCount(SystemClock.elapsedRealtime())
                    val maxAllowedEpoch = if (pendingStops > 0) {
                        stopAckTracker.stopEpoch - pendingStops
                    } else {
                        Long.MAX_VALUE
                    }
                    val it = pendingCommandAcks.iterator()
                    while (it.hasNext()) {
                        val entry = it.next()
                        if (entry.epoch <= maxAllowedEpoch && (entry.filter == null || entry.filter.invoke(data))) {
                            it.remove()
                            entry.deferred.complete(data)
                            break
                        }
                    }
                }
                true
            }
            if (!validConn) return
            val finalData = resolvedData ?: return
            logEntry?.let { (ch, lv, msg) -> LogStore.append(ch, lv, msg) }
            if (checkPendingKeyRollAfterLock) {
                val pendingRoll = synchronized(configLock) {
                    val d = desiredKeyRolling
                    if (d != null && syncedKeyRolling != d) d else null
                }
                pendingRoll?.let { scheduleConfigSync(keyRollingEnabled = it) }
            }
            if (triggerClipV2Handshake) {
                scheduleClipCapV2Handshake()
            }
            dispatchData(finalData)
        } else if (uuid == CLIPBOARD_CHAR_UUID) {
            val active = synchronized(gattLock) { callbackGatt === gatt }
            if (active && raw.isNotEmpty()) {
                onClipboardPacketReceived?.invoke(raw.copyOf())
            }
        }
    }

    /** 必须在 gattLock 内调用 */
    private fun subscribeClipboardIfPresentLocked(targetGatt: BluetoothGatt) {
        val clip = clipboardCharacteristic
        if (clip == null || !PcClipboardStore.isReceiveEnabled(context)) {
            clipboardSubscribed = false
            markReadyLocked(targetGatt)
            return
        }
        if (!targetGatt.setCharacteristicNotification(clip, true)) {
            Log.w(TAG, "setCharacteristicNotification(0x1237) failed, degrading to 1-way mode")
            markReadyLocked(targetGatt)
            return
        }
        val descriptor = clip.getDescriptor(CCCD_UUID)
        if (descriptor == null) {
            Log.w(TAG, "0x1237 CCCD descriptor missing, degrading to 1-way mode")
            markReadyLocked(targetGatt)
            return
        }
        val props = clip.properties
        val cccdValue = if ((props and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        } else {
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        }
        enqueueGattOpLocked(GattOp.WriteDesc(targetGatt, descriptor, cccdValue, SUB_STEP_CLIPBOARD))
    }

    private fun writeCccdDescriptor(
        targetGatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray
    ): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                targetGatt.writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = value
                @Suppress("DEPRECATION")
                targetGatt.writeDescriptor(descriptor)
            }
        } catch (e: Exception) {
            Log.e(TAG, "writeDescriptor error", e)
            false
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
    fun isConnecting(): Boolean = manager?.isConnecting() == true
    fun isClipboardBridgeReady(): Boolean = manager?.isClipboardBridgeReady() == true
    fun hasClipboardCharacteristic(): Boolean = manager?.hasClipboardCharacteristic() == true
    fun isBoardUsbMounted(): Boolean? = manager?.isUsbMounted()
    fun isPcPasteReady(): Boolean = manager?.isPcPasteReady() == true
    fun pcHelperOs(): String? = manager?.pcHelperOs()
    fun detectedHostOs(): String? = manager?.detectedHostOs()
    fun supportsTextEscaped(): Boolean = manager?.supportsTextEscaped() == true
    fun supportsHookMode(): Boolean? = manager?.supportsHookMode()
    fun supportsHookBinary(): Boolean = manager?.supportsHookBinary() == true
    fun boardClipV2MaxWireBytes(): Int = manager?.boardClipV2MaxWireBytes() ?: 0
    fun isPcHelperClipV2(): Boolean = manager?.isPcHelperClipV2() == true
    fun setClipboardReceiveEnabled(enabled: Boolean): Boolean =
        manager?.setClipboardReceiveEnabled(enabled) == true
    fun connectedAddress(): String? = manager?.currentAddress()
    fun connectedName(): String? = manager?.currentDeviceName()

    /** 主界面冷启动静默重连（单调时钟 + 失败即刻返回） */
    suspend fun reconnectAndWait(context: Context, timeoutMs: Long = 6000): Boolean {
        val m = get(context)
        if (m.isConnected()) return true
        val addr = LiteConnectionMemory.load(context)
            ?.takeIf { it.kind == LiteConnectionMemory.KIND_BOARD }
            ?.address
            ?: m.lastBoardAddress()
            ?: m.bondedBoardDevices().firstOrNull()?.address
            ?: return false
        return try {
            val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
                ?: return false
            val device = adapter.getRemoteDevice(addr)
            m.connectAndWait(device, timeoutMs)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun sendTextAwait(text: String, timeoutMs: Long = 15_000): String {
        val m = manager ?: error("外接键盘板未连接")
        if (!m.isConnected()) error("外接键盘板未连接")
        return m.sendTextAwait(text, timeoutMs)
    }

    suspend fun sendCommandAwait(command: String, timeoutMs: Long = 15_000): String {
        val m = manager ?: error("外接键盘板未连接")
        if (!m.isConnected()) error("外接键盘板未连接")
        return m.sendCommandAwait(command, timeoutMs)
    }

    suspend fun sendInstantPasteAwait(
        text: String,
        autoPaste: Boolean = true,
        timeoutMs: Long = 4500L,
        onProgress: ((sentPlainBytes: Int, totalPlainBytes: Int) -> Unit)? = null
    ): String {
        val m = manager ?: error("外接键盘板未连接")
        if (!m.isConnected()) error("外接键盘板未连接")
        return m.sendInstantPasteAwait(text, autoPaste, timeoutMs, onProgress)
    }

    fun stopOutput(): Boolean = manager?.stopOutput() == true
    fun setSpeed(level: Int, debounceMs: Long = 180L) { manager?.takeIf { it.isConnected() }?.setSpeed(level, debounceMs) }
    fun setUnicodeMode(mode: Int) { manager?.takeIf { it.isConnected() }?.setUnicodeMode(mode) }
    fun setAsciiAltInGbk(enabled: Boolean) { manager?.takeIf { it.isConnected() }?.setAsciiAltInGbk(enabled) }
    fun setKeyRolling(enabled: Boolean) { manager?.takeIf { it.isConnected() }?.setKeyRolling(enabled) }
    fun invalidateConfigSync() { manager?.invalidateConfigSync() }
    fun syncAllSettings(
        speedLevel: Int,
        unicodeMode: Int,
        asciiAltEnabled: Boolean,
        keyRollingEnabled: Boolean,
        debounceMs: Long = 100L
    ) {
        manager?.takeIf { it.isConnected() }?.syncAllSettings(
            speedLevel = speedLevel,
            unicodeMode = unicodeMode,
            asciiAltEnabled = asciiAltEnabled,
            keyRollingEnabled = keyRollingEnabled,
            debounceMs = debounceMs
        )
    }
    fun sendKey(key: String) { manager?.takeIf { it.isConnected() }?.sendKey(key) }
    fun sendMod(combo: String) { manager?.takeIf { it.isConnected() }?.sendMod(combo) }
}
