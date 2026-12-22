package com.hidble.phonekeyboard

import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hidble.phonekeyboard.ui.expressive.AirkeyExpressiveTheme
import com.hidble.phonekeyboard.ui.expressive.ExpressiveAccents
import com.hidble.phonekeyboard.ui.expressive.ExpressiveShapes
import com.hidble.phonekeyboard.ui.expressive.OrionActionButton
import com.hidble.phonekeyboard.ui.expressive.OrionEmptyState
import com.hidble.phonekeyboard.ui.expressive.OrionMorphHero
import com.hidble.phonekeyboard.ui.expressive.OrionTonalIcon
import com.hidble.phonekeyboard.ui.expressive.isLightSurface
import com.hidble.phonekeyboard.ui.expressive.shortenBoardLabel

data class ConnectionScanDevice(
    val device: BluetoothDevice,
    val address: String,
    val name: String?,
    val rssi: Int,
    val isBoard: Boolean,
    val isComputer: Boolean
)

class LiteConnectionViewModel : ViewModel() {
    val discoveredMap = linkedMapOf<String, ConnectionScanDevice>()
    var devicesList by mutableStateOf<List<ConnectionScanDevice>>(emptyList())
    var totalDiscoveredCount by mutableIntStateOf(0)
    var scanning by mutableStateOf(false)
    var connectingHint by mutableStateOf<String?>(null)
    var errorMessage by mutableStateOf<String?>(null)
    var showAllBluetooth by mutableStateOf(false)
    var autoReconnectAttempted = false
    var pendingComputerAddress: String? = null
}

class LiteConnectionActivity : ComponentActivity() {

    companion object {
        private const val SCAN_DURATION_MS = 15_000L
        private const val DEVICE_LIST_THROTTLE_MS = 400L
        private const val PHONE_CONNECT_TIMEOUT_MS = 12_000L
    }

    private lateinit var vm: LiteConnectionViewModel
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var boardManager: BoardBleManager
    private val scanStopRunnable = Runnable { stopUnifiedScan() }
    private var pendingConnectRunnable: Runnable? = null
    private var phoneConnectTimeoutRunnable: Runnable? = null
    private var pendingDeviceFlushRunnable: Runnable? = null
    private var lastDeviceFlushMs = 0L
    private var firstFlushDone = false
    private var myDeviceFoundCb: ((BluetoothDevice, Int, String?, Boolean) -> Unit)? = null
    private var myScanStateCb: ((Boolean) -> Unit)? = null

    private val boardConnectionListener: (Boolean) -> Unit = { connected ->
        runOnUiThread {
            vm.connectingHint = null
            if (connected) {
                vm.errorMessage = null
                val address = BoardLink.connectedAddress().orEmpty()
                val name = BoardLink.connectedName() ?: "ESP32-S3-Zero"
                if (address.isNotBlank()) {
                    LiteConnectionMemory.save(this, LiteConnectionMemory.KIND_BOARD, address, name)
                    val esp = TerminalRegistry.byId(TerminalRegistry.ESP32_S3)
                    TerminalRegistry.select(this, esp)
                    TerminalRegistry.saveAddressString(this, esp, address)
                    rememberedDevice = LiteConnectionMemory.load(this)
                }
                OutputRouter.applySettingsToBoard(this)
                Toast.makeText(this, "连接成功", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val boardErrorListener: (String) -> Unit = { message ->
        runOnUiThread {
            vm.connectingHint = null
            vm.errorMessage = message
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    // 响应式 UI 状态（跨配置变化数据由 LiteConnectionViewModel 托管）
    private var phoneHidState by mutableStateOf(KeyboardSnapshot())
    private var rememberedDevice by mutableStateOf<LiteConnectionMemory.Device?>(null)

    private var themeMode by mutableIntStateOf(PcClipboardStore.THEME_LIGHT)
    private var paletteId by mutableStateOf(PcClipboardStore.DEFAULT_PALETTE_ID)
    private var dynamicColor by mutableStateOf(false)

    private val phoneStateListener: (KeyboardSnapshot) -> Unit = { snapshot ->
        runOnUiThread {
            phoneHidState = snapshot
            if (snapshot.connected) {
                cancelPhoneConnectTimers()
                vm.connectingHint = null
                vm.errorMessage = null
                val address = KeyboardRuntime.lastComputerAddress()
                val remembered = LiteConnectionMemory.load(this)
                val name = snapshot.deviceName
                    ?: remembered?.takeIf { it.address == address }?.name
                    ?: "已配对电脑"
                if (!address.isNullOrBlank()) {
                    LiteConnectionMemory.save(this, LiteConnectionMemory.KIND_COMPUTER, address, name)
                    rememberedDevice = LiteConnectionMemory.load(this)
                }
            }
        }
    }

    private val phoneErrorListener: (String) -> Unit = { message ->
        runOnUiThread {
            cancelPhoneConnectTimers()
            vm.connectingHint = null
            vm.errorMessage = message
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    private val discoveryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = intent.bluetoothDevice() ?: return
                    val name = intent.getStringExtra(BluetoothDevice.EXTRA_NAME)
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, 0).toInt()
                    addDevice(device, name, rssi, hasBridgeService = false)
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = intent.bluetoothDevice() ?: return
                    val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)
                    if (vm.pendingComputerAddress == device.address) {
                        if (state == BluetoothDevice.BOND_BONDED) {
                            vm.pendingComputerAddress = null
                            connectComputer(device)
                        } else if (state == BluetoothDevice.BOND_NONE) {
                            vm.pendingComputerAddress = null
                            cancelPhoneConnectTimers()
                            vm.connectingHint = null
                            vm.errorMessage = "配对已取消或失败，请重试"
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> Unit
            }
        }
    }

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            Toast.makeText(this, "蓝牙权限已授予，可点击扫描设备", Toast.LENGTH_SHORT).show()
        } else {
            vm.errorMessage = "需要蓝牙扫描与连接权限才能发现并连接设备"
        }
    }

    private val enableBluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "蓝牙已开启，请再次点击扫描", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "需要开启蓝牙才能扫描和连接", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm = ViewModelProvider(this)[LiteConnectionViewModel::class.java]
        KeyboardRuntime.initialize(this)
        PcClipboardStore.initialize(this)
        boardManager = BoardLink.get(this)

        themeMode = PcClipboardStore.getThemeMode(this)
        paletteId = PcClipboardStore.getPaletteId(this)
        dynamicColor = PcClipboardStore.isDynamicColorEnabled(this)
        rememberedDevice = LiteConnectionMemory.load(this)
        phoneHidState = KeyboardRuntime.snapshot()

        setupBoardCallbacks()
        registerDiscoveryReceiver()
        requestBluetoothPermissions()

        setContent {
            val boardState by BoardLink.stateFlow(this@LiteConnectionActivity).collectAsStateWithLifecycle()
            AirkeyExpressiveTheme(
                themeMode = themeMode,
                paletteId = paletteId,
                dynamicColor = dynamicColor
            ) {
                ConnectionExpressiveScreen(
                    boardState = boardState,
                    phoneHidState = phoneHidState,
                    remembered = rememberedDevice,
                    scanning = vm.scanning,
                    showAllBluetooth = vm.showAllBluetooth,
                    connectingHint = vm.connectingHint,
                    errorMessage = vm.errorMessage,
                    devices = vm.devicesList,
                    totalDiscoveredCount = vm.totalDiscoveredCount,
                    receiveEnabled = PcClipboardStore.isReceiveEnabled(this@LiteConnectionActivity),
                    onBack = { finish() },
                    onToggleScan = { if (vm.scanning) stopUnifiedScan() else startUnifiedScan() },
                    onToggleShowAllBluetooth = {
                        vm.showAllBluetooth = !vm.showAllBluetooth
                        flushDeviceListNow()
                    },
                    onReconnectRemembered = { reconnectRemembered(auto = false) },
                    onDisconnect = { disconnectActive() },
                    onConnectDevice = { entry ->
                        stopUnifiedScan()
                        connectSelectedDevice(entry)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        KeyboardRuntime.refreshConnection()
        KeyboardRuntime.addStateListener(phoneStateListener)
        KeyboardRuntime.addErrorListener(phoneErrorListener)
        rememberedDevice = LiteConnectionMemory.load(this)
        if (!vm.autoReconnectAttempted && rememberedDevice != null && !BoardLink.isConnected() && !KeyboardRuntime.snapshot().connected) {
            vm.autoReconnectAttempted = true
            handler.postDelayed({ reconnectRemembered(auto = true) }, 350)
        }
    }

    override fun onPause() {
        super.onPause()
        KeyboardRuntime.removeStateListener(phoneStateListener)
        KeyboardRuntime.removeErrorListener(phoneErrorListener)
    }

    override fun onDestroy() {
        cancelPhoneConnectTimers()
        pendingDeviceFlushRunnable?.let { handler.removeCallbacks(it) }
        pendingDeviceFlushRunnable = null
        handler.removeCallbacksAndMessages(null)
        stopUnifiedScan()
        runCatching { unregisterReceiver(discoveryReceiver) }
        if (boardManager.onDeviceFound === myDeviceFoundCb) {
            boardManager.onDeviceFound = null
        }
        if (boardManager.onScanStateChanged === myScanStateCb) {
            boardManager.onScanStateChanged = null
        }
        boardManager.removeConnectionListener(boardConnectionListener)
        boardManager.removeErrorListener(boardErrorListener)
        super.onDestroy()
    }

    private fun setupBoardCallbacks() {
        val foundCb: (BluetoothDevice, Int, String?, Boolean) -> Unit = { device, rssi, name, hasBridgeService ->
            runOnUiThread { addDevice(device, name, rssi, hasBridgeService) }
        }
        val scanCb: (Boolean) -> Unit = { bleScanning ->
            runOnUiThread {
                if (!bleScanning && vm.scanning) {
                    val classicActive = isClassicDiscoveringSafe()
                    if (!classicActive) {
                        vm.scanning = false
                        flushDeviceListNow()
                    }
                }
            }
        }
        myDeviceFoundCb = foundCb
        myScanStateCb = scanCb
        boardManager.onDeviceFound = foundCb
        boardManager.onScanStateChanged = scanCb
        boardManager.addConnectionListener(boardConnectionListener)
        boardManager.addErrorListener(boardErrorListener)
    }

    private fun cancelPhoneConnectTimers() {
        pendingConnectRunnable?.let { handler.removeCallbacks(it) }
        pendingConnectRunnable = null
        phoneConnectTimeoutRunnable?.let { handler.removeCallbacks(it) }
        phoneConnectTimeoutRunnable = null
    }

    private fun disconnectActive() {
        cancelPhoneConnectTimers()
        vm.connectingHint = null
        vm.errorMessage = null
        vm.pendingComputerAddress = null
        if (BoardLink.isConnected() || BoardLink.isConnecting()) {
            boardManager.disconnect()
            Toast.makeText(this, "已断开 ESP32 开发板", Toast.LENGTH_SHORT).show()
        } else if (KeyboardRuntime.snapshot().connected || KeyboardRuntime.snapshot().registered) {
            KeyboardRuntime.disable()
            Toast.makeText(this, "已断开电脑直连", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startUnifiedScan() {
        if (!hasBluetoothPermissions()) {
            requestBluetoothPermissions()
            return
        }
        val adapter = bluetoothAdapter()
        if (adapter == null || !adapter.isEnabled) {
            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return
        }
        if (vm.scanning) return
        vm.discoveredMap.clear()
        vm.devicesList = emptyList()
        vm.errorMessage = null
        vm.scanning = true
        lastDeviceFlushMs = 0L

        addBondedDevices(adapter)
        flushDeviceListNow()
        startClassicDiscoverySafe(adapter)
        boardManager.startScan(filterByService = false)
        handler.removeCallbacks(scanStopRunnable)
        handler.postDelayed(scanStopRunnable, SCAN_DURATION_MS)
    }

    private fun stopUnifiedScan() {
        handler.removeCallbacks(scanStopRunnable)
        if (!vm.scanning) return
        vm.scanning = false
        cancelClassicDiscoverySafe()
        boardManager.stopScan()
        flushDeviceListNow()
    }

    @SuppressLint("MissingPermission")
    private fun isClassicDiscoveringSafe(): Boolean =
        runCatching { bluetoothAdapter()?.isDiscovering == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    private fun startClassicDiscoverySafe(adapter: BluetoothAdapter) {
        runCatching { adapter.startDiscovery() }
    }

    @SuppressLint("MissingPermission")
    private fun cancelClassicDiscoverySafe() {
        runCatching { bluetoothAdapter()?.cancelDiscovery() }
    }

    @SuppressLint("MissingPermission")
    private fun addBondedDevices(adapter: BluetoothAdapter) {
        try {
            adapter.bondedDevices.orEmpty().forEach { device ->
                addDevice(device, runCatching { device.name }.getOrNull(), 0, hasBridgeService = false)
            }
        } catch (_: SecurityException) {
            Unit
        }
    }

    @SuppressLint("MissingPermission")
    private fun addDevice(device: BluetoothDevice, discoveredName: String?, rssi: Int, hasBridgeService: Boolean) {
        val existing = vm.discoveredMap[device.address]
        val safeName = discoveredName?.takeIf { it.isNotBlank() }
            ?: runCatching { device.name }.getOrNull()
            ?: existing?.name
        val effectiveRssi = if (rssi != 0) rssi else existing?.rssi ?: 0
        val board = existing?.isBoard == true || isBoardDevice(device, safeName, hasBridgeService)
        val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
        val computer = existing?.isComputer == true ||
            majorClass == BluetoothClass.Device.Major.COMPUTER ||
            isLikelyComputerName(safeName)
        vm.discoveredMap[device.address] = ConnectionScanDevice(
            device = device,
            address = device.address,
            name = safeName,
            rssi = effectiveRssi,
            isBoard = board,
            isComputer = computer
        )
        scheduleDeviceListFlush()
    }

    private fun isLikelyComputerName(name: String?): Boolean {
        val n = name?.trim().orEmpty()
        if (n.isEmpty()) return false
        return listOf("MacBook", "iMac", "Mac mini", "Mac Studio", "Mac Pro", "DESKTOP-", "LAPTOP-", "Windows", "ThinkPad", "Surface")
            .any { n.contains(it, ignoreCase = true) }
    }

    private fun scheduleDeviceListFlush() {
        val now = SystemClock.elapsedRealtime()
        if (!firstFlushDone || now - lastDeviceFlushMs >= DEVICE_LIST_THROTTLE_MS) {
            flushDeviceListNow()
            return
        }
        if (pendingDeviceFlushRunnable != null) return
        val delayMs = (DEVICE_LIST_THROTTLE_MS - (now - lastDeviceFlushMs)).coerceAtLeast(50L)
        val r = Runnable {
            pendingDeviceFlushRunnable = null
            flushDeviceListNow()
        }
        pendingDeviceFlushRunnable = r
        handler.postDelayed(r, delayMs)
    }

    private fun flushDeviceListNow() {
        pendingDeviceFlushRunnable?.let { handler.removeCallbacks(it) }
        pendingDeviceFlushRunnable = null
        firstFlushDone = true
        lastDeviceFlushMs = SystemClock.elapsedRealtime()
        vm.totalDiscoveredCount = vm.discoveredMap.size
        val base = if (vm.showAllBluetooth) {
            vm.discoveredMap.values
        } else {
            vm.discoveredMap.values.filter { it.isBoard || it.isComputer }
        }
        // ESP32 开发板优先置顶，其次电脑，再次按 RSSI 信号从强到弱排序
        vm.devicesList = base.sortedWith(
            compareByDescending<ConnectionScanDevice> { it.isBoard }
                .thenByDescending { it.name?.contains("ESP32", ignoreCase = true) == true }
                .thenByDescending { it.isComputer }
                .thenByDescending { if (it.rssi == 0) -999 else it.rssi }
        )
    }

    private fun connectSelectedDevice(entry: ConnectionScanDevice) {
        val label = entry.name?.takeIf { it.isNotBlank() } ?: entry.address
        vm.errorMessage = null
        vm.connectingHint = "正在连接 $label…"
        if (entry.isBoard) {
            cancelPhoneConnectTimers()
            val terminal = TerminalRegistry.byId(TerminalRegistry.ESP32_S3)
            TerminalRegistry.select(this, terminal)
            OutputRouter.connectBoard(this, terminal, entry.device)
        } else {
            connectComputer(entry.device)
        }
    }

    @SuppressLint("MissingPermission")
    private fun isBoardDevice(device: BluetoothDevice, name: String?, hasBridgeService: Boolean): Boolean {
        if (hasBridgeService) return true
        val visible = name?.takeIf { it.isNotBlank() }
            ?: runCatching { device.name }.getOrNull().orEmpty()
        return listOf("ESP32", "Airkey", "CareKey", "Pico", "键盘终端").any { visible.contains(it, ignoreCase = true) }
    }

    @SuppressLint("MissingPermission")
    private fun connectComputer(device: BluetoothDevice) {
        cancelPhoneConnectTimers()
        val name = runCatching { device.name }.getOrNull() ?: "电脑"
        val bondState = runCatching { device.bondState }.getOrElse {
            vm.connectingHint = null
            vm.errorMessage = "缺少蓝牙连接权限，请先授权"
            return
        }
        if (bondState != BluetoothDevice.BOND_BONDED) {
            vm.pendingComputerAddress = device.address
            vm.connectingHint = "正在与 $name 配对，请在手机和电脑上确认…"
            val started = runCatching { device.createBond() }.getOrDefault(false)
            if (!started) {
                vm.pendingComputerAddress = null
                vm.connectingHint = null
                Toast.makeText(this, "无法发起配对，请让电脑进入可发现状态", Toast.LENGTH_LONG).show()
            }
            return
        }
        KeyboardRuntime.enable()
        LogStore.startNewSession("直连电脑蓝牙 HID：$name (${device.address})")
        val connectTask = Runnable {
            pendingConnectRunnable = null
            KeyboardRuntime.connectComputer(device)
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.PHONE_HID))
            vm.connectingHint = "正在主动连接 $name…"
        }
        pendingConnectRunnable = connectTask
        handler.postDelayed(connectTask, 650)

        val timeoutTask = Runnable {
            phoneConnectTimeoutRunnable = null
            if (!KeyboardRuntime.snapshot().connected && vm.connectingHint != null) {
                vm.connectingHint = null
                vm.errorMessage = "直连 $name 超时，请确认电脑蓝牙已开启并处于已配对状态"
            }
        }
        phoneConnectTimeoutRunnable = timeoutTask
        handler.postDelayed(timeoutTask, PHONE_CONNECT_TIMEOUT_MS)
    }

    private fun reconnectRemembered(auto: Boolean) {
        val remembered = LiteConnectionMemory.load(this)
        if (remembered == null) {
            if (!auto) startUnifiedScan()
            return
        }
        if (remembered.kind == LiteConnectionMemory.KIND_BOARD && BoardLink.isConnected()) return
        if (remembered.kind == LiteConnectionMemory.KIND_COMPUTER && KeyboardRuntime.snapshot().connected) return
        if (!hasBluetoothPermissions()) {
            if (!auto) requestBluetoothPermissions()
            return
        }
        val adapter = bluetoothAdapter()
        if (adapter == null || !adapter.isEnabled) {
            if (!auto) enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return
        }
        val device = runCatching { adapter.getRemoteDevice(remembered.address) }.getOrNull()
        if (device == null) {
            if (!auto) startUnifiedScan()
            return
        }
        vm.errorMessage = null
        vm.connectingHint = "正在连接 ${remembered.name.ifBlank { remembered.address }}…"
        if (remembered.kind == LiteConnectionMemory.KIND_BOARD) {
            cancelPhoneConnectTimers()
            val esp = TerminalRegistry.byId(TerminalRegistry.ESP32_S3)
            TerminalRegistry.select(this, esp)
            TerminalRegistry.saveAddress(this, esp, device)
            boardManager.connect(device)
        } else {
            cancelPhoneConnectTimers()
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.PHONE_HID))
            KeyboardRuntime.enable()
            val connectTask = Runnable {
                pendingConnectRunnable = null
                KeyboardRuntime.connectComputer(device)
            }
            pendingConnectRunnable = connectTask
            handler.postDelayed(connectTask, 650)

            val timeoutTask = Runnable {
                phoneConnectTimeoutRunnable = null
                if (!KeyboardRuntime.snapshot().connected && vm.connectingHint != null) {
                    vm.connectingHint = null
                    vm.errorMessage = "重连 ${remembered.name.ifBlank { "上次电脑" }} 超时，请手动点选重试"
                }
            }
            phoneConnectTimeoutRunnable = timeoutTask
            handler.postDelayed(timeoutTask, PHONE_CONNECT_TIMEOUT_MS)
        }
    }

    private fun bluetoothAdapter(): BluetoothAdapter? =
        (getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private fun registerDiscoveryReceiver() {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        // BluetoothDevice.ACTION_FOUND / ACTION_BOND_STATE_CHANGED 由系统蓝牙进程(AID_BLUETOOTH)发送，
        // 均为系统受保护广播；Android 13+ 必须使用 RECEIVER_EXPORTED，否则会被静默丢弃
        ContextCompat.registerReceiver(this, discoveryReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    private fun requestBluetoothPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
        val denied = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (denied.isNotEmpty()) {
            requestPermissionsLauncher.launch(denied.toTypedArray())
        }
    }

    private fun hasBluetoothPermissions(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
        return permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun Intent.bluetoothDevice(): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
    @Composable
    private fun ConnectionExpressiveScreen(
        boardState: BoardLinkSnapshot,
        phoneHidState: KeyboardSnapshot,
        remembered: LiteConnectionMemory.Device?,
        scanning: Boolean,
        showAllBluetooth: Boolean,
        connectingHint: String?,
        errorMessage: String?,
        devices: List<ConnectionScanDevice>,
        totalDiscoveredCount: Int,
        receiveEnabled: Boolean,
        onBack: () -> Unit,
        onToggleScan: () -> Unit,
        onToggleShowAllBluetooth: () -> Unit,
        onReconnectRemembered: () -> Unit,
        onDisconnect: () -> Unit,
        onConnectDevice: (ConnectionScanDevice) -> Unit
    ) {
        val cs = MaterialTheme.colorScheme
        val isLight = cs.isLightSurface
        val safeFg = ExpressiveAccents.safeText(isLight)
        val cautionFg = ExpressiveAccents.cautionText(isLight)
        val haptic = LocalHapticFeedback.current
        val isConnected = boardState.connected || phoneHidState.connected

        val heroStateIdx = when {
            isConnected -> 2
            scanning || connectingHint != null -> 1
            else -> 0
        }
        val heroColor = when {
            isConnected -> ExpressiveAccents.Safe.copy(alpha = 0.2f)
            scanning || connectingHint != null -> cs.primaryContainer
            errorMessage != null -> cs.errorContainer
            else -> cs.surfaceContainerHighest
        }
        val heroIcon = when {
            isConnected -> AirkeyIcons.BluetoothConnected
            scanning || connectingHint != null -> AirkeyIcons.BluetoothSearching
            else -> AirkeyIcons.Bluetooth
        }
        val heroTint = when {
            isConnected -> ExpressiveAccents.Safe
            errorMessage != null -> cs.error
            else -> cs.primary
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = cs.background
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 顶部返回与扫描刷新栏
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBack()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(AirkeyIcons.ArrowBack, contentDescription = "返回")
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("连接设备", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                            Text("ESP32-S3-Zero 桥接终端 · 蓝牙直连", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleScan()
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(AirkeyIcons.Refresh, contentDescription = "扫描")
                        }
                    }
                }

                // Orion 招牌状态 Hero 卡片（带 90° 形变曲奇徽章 + 双链路标签）
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(30.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OrionMorphHero(
                                shapes = listOf(
                                    MaterialShapes.Cookie9Sided,
                                    MaterialShapes.Flower,
                                    MaterialShapes.SoftBurst
                                ),
                                stateIndex = heroStateIdx,
                                size = 84.dp,
                                containerColor = heroColor,
                                slowSpin = scanning || connectingHint != null
                            ) {
                                Icon(
                                    imageVector = heroIcon,
                                    contentDescription = null,
                                    tint = heroTint,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            val titleText = when {
                                connectingHint != null -> connectingHint
                                boardState.connected -> shortenBoardLabel(boardState.deviceName)
                                phoneHidState.connected -> phoneHidState.deviceName ?: "已直连电脑"
                                errorMessage != null -> "连接异常"
                                remembered != null -> remembered.name.ifBlank { "上次设备" }
                                else -> "尚未连接设备"
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            val detailText = when {
                                errorMessage != null -> errorMessage
                                boardState.connected -> buildString {
                                    append("MAC ${boardState.address ?: "-"}")
                                }
                                phoneHidState.connected -> "蓝牙 HID 直连电脑中"
                                remembered != null -> "未连接 · 上次 MAC ${remembered.address}"
                                else -> "点击下方「扫描附近设备」发现 ESP32-S3-Zero"
                            }
                            Text(
                                text = detailText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (errorMessage != null) cs.error else cs.onSurfaceVariant
                            )

                            if (boardState.connected) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusBadgeChip("手机↔板 蓝牙已连", safeFg)
                                    when (boardState.usbMounted) {
                                        true -> StatusBadgeChip("板↔电脑 USB已连", safeFg)
                                        false -> StatusBadgeChip("USB未插电脑", cautionFg)
                                        null -> Unit
                                    }
                                    StatusBadgeChip(
                                        text = when {
                                            boardState.clipboardSubscribed -> "0x1237 双向"
                                            boardState.hasClipboardChar && !receiveEnabled -> "已关接收"
                                            else -> "单向固件"
                                        },
                                        color = if (boardState.clipboardSubscribed) cs.primary else cs.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (isConnected || connectingHint != null) {
                                    OrionActionButton(
                                        text = if (isConnected) "断开连接" else "取消连接",
                                        icon = AirkeyIcons.LinkOff,
                                        tonal = true,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = cs.errorContainer,
                                            contentColor = cs.onErrorContainer
                                        ),
                                        onClick = onDisconnect,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else if (remembered != null) {
                                    OrionActionButton(
                                        text = "重连上次",
                                        icon = AirkeyIcons.BluetoothConnected,
                                        tonal = true,
                                        onClick = onReconnectRemembered,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OrionActionButton(
                                    text = if (scanning) "停止扫描" else "扫描附近设备",
                                    icon = if (scanning) null else AirkeyIcons.BluetoothSearching,
                                    loading = scanning,
                                    onClick = onToggleScan,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }
                        }
                    }
                }

                // 附近设备分组标题 + 过滤开关（默认仅展示 ESP32 板子与电脑，减少周围耳机/手表噪音）
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "发现的蓝牙设备",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleShowAllBluetooth()
                            },
                            shape = CircleShape,
                            color = if (showAllBluetooth) cs.secondaryContainer else cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = if (showAllBluetooth) "显示全部 ($totalDiscoveredCount)" else "仅板与电脑 (${devices.size}/$totalDiscoveredCount)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (showAllBluetooth) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 设备分段卡片列表（28dp 外圆角 / 6dp 内圆角）
                if (devices.isEmpty()) {
                    item {
                        OrionEmptyState(
                            icon = AirkeyIcons.BluetoothSearching,
                            title = if (scanning) "正在搜寻附近设备…" else "还没有扫描到目标设备",
                            body = if (!showAllBluetooth && totalDiscoveredCount > 0) {
                                "已过滤 $totalDiscoveredCount 个非电脑/非开发板蓝牙设备；若找不到您的电脑，可点右上角切换「显示全部」"
                            } else {
                                "将 ESP32-S3-Zero 插上电脑 USB 后点击「扫描附近设备」，ESP32 终端会自动置顶显示"
                            }
                        )
                    }
                } else {
                    val activePhoneAddr = KeyboardRuntime.lastComputerAddress()
                    itemsIndexed(devices, key = { _, d -> d.address }) { index, entry ->
                        val topCorner = if (index == 0) 26.dp else 6.dp
                        val bottomCorner = if (index == devices.lastIndex) 26.dp else 6.dp
                        val cardShape = RoundedCornerShape(
                            topStart = topCorner,
                            topEnd = topCorner,
                            bottomStart = bottomCorner,
                            bottomEnd = bottomCorner
                        )
                        val isCurrent = (boardState.connected && boardState.address == entry.address) ||
                            (phoneHidState.connected && !activePhoneAddr.isNullOrBlank() && activePhoneAddr == entry.address)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onConnectDevice(entry)
                                },
                            shape = cardShape,
                            color = if (isCurrent) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrionTonalIcon(
                                    icon = if (entry.isBoard) AirkeyIcons.Memory else AirkeyIcons.Computer,
                                    accent = if (entry.isBoard) ExpressiveAccents.Safe else ExpressiveAccents.Ocean,
                                    shape = if (entry.isBoard) ExpressiveShapes.Cookie6Sided else CircleShape,
                                    size = 42.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = entry.name?.takeIf { it.isNotBlank() } ?: "未命名蓝牙设备",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        StatusBadgeChip(
                                            text = if (isCurrent) "已连接" else if (entry.isBoard) "ESP32" else "直连电脑",
                                            color = if (isCurrent || entry.isBoard) safeFg else ExpressiveAccents.Ocean
                                        )
                                    }
                                    Text(
                                        text = entry.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                if (entry.rssi != 0) {
                                    Spacer(Modifier.width(8.dp))
                                    val sigIcon = when {
                                        entry.rssi >= -65 -> AirkeyIcons.SignalCellularAlt
                                        entry.rssi >= -80 -> AirkeyIcons.SignalCellularAlt2Bar
                                        else -> AirkeyIcons.SignalCellularAlt1Bar
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(sigIcon, contentDescription = "信号强度", tint = cs.primary, modifier = Modifier.size(18.dp))
                                        Text("${entry.rssi}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun StatusBadgeChip(text: String, color: Color) {
        Surface(
            shape = CircleShape,
            color = color.copy(alpha = 0.14f)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
