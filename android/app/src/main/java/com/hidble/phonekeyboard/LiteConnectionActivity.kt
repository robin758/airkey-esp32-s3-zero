package com.hidble.phonekeyboard

import android.Manifest
import android.bluetooth.BluetoothAdapter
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
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularAlt1Bar
import androidx.compose.material.icons.rounded.SignalCellularAlt2Bar
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.hidble.phonekeyboard.ui.expressive.CareKeyExpressiveTheme
import com.hidble.phonekeyboard.ui.expressive.ExpressiveAccents
import com.hidble.phonekeyboard.ui.expressive.OrionActionButton
import com.hidble.phonekeyboard.ui.expressive.OrionEmptyState
import com.hidble.phonekeyboard.ui.expressive.OrionMorphHero
import com.hidble.phonekeyboard.ui.expressive.OrionTonalIcon
import com.hidble.phonekeyboard.ui.expressive.shortenBoardLabel

class LiteConnectionActivity : AppCompatActivity() {

    companion object {
        private const val PERMISSION_REQUEST_CODE = 3201
        private const val SCAN_DURATION_MS = 15_000L
    }

    private data class ScanDevice(
        val device: BluetoothDevice,
        val address: String,
        val name: String?,
        val rssi: Int,
        val isBoard: Boolean
    )

    private val handler = Handler(Looper.getMainLooper())
    private val discoveredMap = linkedMapOf<String, ScanDevice>()
    private lateinit var boardManager: BoardBleManager
    private val scanStopRunnable = Runnable { stopUnifiedScan() }

    private val boardConnectionListener: (Boolean) -> Unit = { connected ->
        runOnUiThread {
            connectingHint = null
            if (connected) {
                errorMessage = null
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
            connectingHint = null
            errorMessage = message
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    // 响应式 UI 状态
    private var devicesList by mutableStateOf<List<ScanDevice>>(emptyList())
    private var scanning by mutableStateOf(false)
    private var connectingHint by mutableStateOf<String?>(null)
    private var errorMessage by mutableStateOf<String?>(null)
    private var phoneHidState by mutableStateOf(KeyboardSnapshot())
    private var rememberedDevice by mutableStateOf<LiteConnectionMemory.Device?>(null)

    private var themeMode by mutableIntStateOf(PcClipboardStore.THEME_LIGHT)
    private var paletteId by mutableStateOf(PcClipboardStore.DEFAULT_PALETTE_ID)
    private var dynamicColor by mutableStateOf(false)

    private var autoReconnectAttempted = false
    private var pendingComputerAddress: String? = null

    private val phoneStateListener: (KeyboardSnapshot) -> Unit = { snapshot ->
        runOnUiThread {
            phoneHidState = snapshot
            if (snapshot.connected) {
                connectingHint = null
                errorMessage = null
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
                    if (pendingComputerAddress == device.address) {
                        if (state == BluetoothDevice.BOND_BONDED) {
                            pendingComputerAddress = null
                            connectComputer(device)
                        } else if (state == BluetoothDevice.BOND_NONE) {
                            pendingComputerAddress = null
                            connectingHint = null
                            errorMessage = "配对已取消或失败，请重试"
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> Unit
            }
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
            val boardState by BoardLink.stateFlow(this@LiteConnectionActivity).collectAsState()
            CareKeyExpressiveTheme(
                themeMode = themeMode,
                paletteId = paletteId,
                dynamicColor = dynamicColor
            ) {
                ConnectionExpressiveScreen(
                    boardState = boardState,
                    phoneHidState = phoneHidState,
                    remembered = rememberedDevice,
                    scanning = scanning,
                    connectingHint = connectingHint,
                    errorMessage = errorMessage,
                    devices = devicesList,
                    receiveEnabled = PcClipboardStore.isReceiveEnabled(this@LiteConnectionActivity),
                    onBack = { finish() },
                    onToggleScan = { if (scanning) stopUnifiedScan() else startUnifiedScan() },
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
        rememberedDevice = LiteConnectionMemory.load(this)
        if (!autoReconnectAttempted && rememberedDevice != null && !BoardLink.isConnected() && !KeyboardRuntime.snapshot().connected) {
            autoReconnectAttempted = true
            handler.postDelayed({ reconnectRemembered(auto = true) }, 350)
        }
    }

    override fun onPause() {
        super.onPause()
        KeyboardRuntime.removeStateListener(phoneStateListener)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopUnifiedScan()
        runCatching { unregisterReceiver(discoveryReceiver) }
        boardManager.onDeviceFound = null
        boardManager.onScanStateChanged = null
        boardManager.removeConnectionListener(boardConnectionListener)
        boardManager.removeErrorListener(boardErrorListener)
        super.onDestroy()
    }

    private fun setupBoardCallbacks() {
        boardManager.onDeviceFound = { device, rssi, name, hasBridgeService ->
            runOnUiThread { addDevice(device, name, rssi, hasBridgeService) }
        }
        boardManager.addConnectionListener(boardConnectionListener)
        boardManager.addErrorListener(boardErrorListener)
    }

    private fun disconnectActive() {
        connectingHint = null
        errorMessage = null
        pendingComputerAddress = null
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
        if (scanning) return
        discoveredMap.clear()
        devicesList = emptyList()
        errorMessage = null
        scanning = true

        addBondedDevices(adapter)
        runCatching { adapter.startDiscovery() }
        boardManager.startScan()
        handler.removeCallbacks(scanStopRunnable)
        handler.postDelayed(scanStopRunnable, SCAN_DURATION_MS)
    }

    private fun stopUnifiedScan() {
        handler.removeCallbacks(scanStopRunnable)
        if (!scanning) return
        scanning = false
        runCatching { bluetoothAdapter()?.cancelDiscovery() }
        boardManager.stopScan()
    }

    private fun addBondedDevices(adapter: BluetoothAdapter) {
        try {
            adapter.bondedDevices.orEmpty().forEach { device ->
                addDevice(device, runCatching { device.name }.getOrNull(), 0, hasBridgeService = false)
            }
        } catch (_: SecurityException) {
            Unit
        }
    }

    private fun addDevice(device: BluetoothDevice, discoveredName: String?, rssi: Int, hasBridgeService: Boolean) {
        val existing = discoveredMap[device.address]
        val safeName = discoveredName?.takeIf { it.isNotBlank() }
            ?: runCatching { device.name }.getOrNull()
            ?: existing?.name
        val effectiveRssi = if (rssi != 0) rssi else existing?.rssi ?: 0
        val board = existing?.isBoard == true || isBoardDevice(device, safeName, hasBridgeService)
        discoveredMap[device.address] = ScanDevice(
            device = device,
            address = device.address,
            name = safeName,
            rssi = effectiveRssi,
            isBoard = board
        )
        // ESP32 开发板优先置顶，其次按 RSSI 信号从强到弱排序
        devicesList = discoveredMap.values.sortedWith(
            compareByDescending<ScanDevice> { it.isBoard }
                .thenByDescending { it.name?.contains("ESP32", ignoreCase = true) == true }
                .thenByDescending { if (it.rssi == 0) -999 else it.rssi }
        )
    }

    private fun connectSelectedDevice(entry: ScanDevice) {
        val label = entry.name?.takeIf { it.isNotBlank() } ?: entry.address
        errorMessage = null
        connectingHint = "正在连接 $label…"
        if (entry.isBoard) {
            val terminal = TerminalRegistry.byId(TerminalRegistry.ESP32_S3)
            TerminalRegistry.select(this, terminal)
            OutputRouter.connectBoard(this, terminal, entry.device)
        } else {
            connectComputer(entry.device)
        }
    }

    private fun isBoardDevice(device: BluetoothDevice, name: String?, hasBridgeService: Boolean): Boolean {
        if (hasBridgeService) return true
        val visible = name?.takeIf { it.isNotBlank() }
            ?: runCatching { device.name }.getOrNull().orEmpty()
        return listOf("ESP32", "Airkey", "CareKey", "Pico", "键盘终端").any { visible.contains(it, ignoreCase = true) }
    }

    private fun connectComputer(device: BluetoothDevice) {
        val name = runCatching { device.name }.getOrNull() ?: "电脑"
        val bondState = runCatching { device.bondState }.getOrElse {
            connectingHint = null
            errorMessage = "缺少蓝牙连接权限，请先授权"
            return
        }
        if (bondState != BluetoothDevice.BOND_BONDED) {
            pendingComputerAddress = device.address
            connectingHint = "正在与 $name 配对，请在手机和电脑上确认…"
            val started = runCatching { device.createBond() }.getOrDefault(false)
            if (!started) {
                pendingComputerAddress = null
                connectingHint = null
                Toast.makeText(this, "无法发起配对，请让电脑进入可发现状态", Toast.LENGTH_LONG).show()
            }
            return
        }
        KeyboardRuntime.enable()
        LogStore.startNewSession("直连电脑蓝牙 HID：$name (${device.address})")
        handler.postDelayed({
            KeyboardRuntime.connectComputer(device)
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.PHONE_HID))
            connectingHint = "正在主动连接 $name…"
        }, 650)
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
        errorMessage = null
        connectingHint = "正在连接 ${remembered.name.ifBlank { remembered.address }}…"
        if (remembered.kind == LiteConnectionMemory.KIND_BOARD) {
            val esp = TerminalRegistry.byId(TerminalRegistry.ESP32_S3)
            TerminalRegistry.select(this, esp)
            TerminalRegistry.saveAddress(this, esp, device)
            boardManager.connect(device)
        } else {
            TerminalRegistry.select(this, TerminalRegistry.byId(TerminalRegistry.PHONE_HID))
            KeyboardRuntime.enable()
            handler.postDelayed({ KeyboardRuntime.connectComputer(device) }, 650)
        }
    }

    private fun bluetoothAdapter(): BluetoothAdapter? =
        (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter

    private fun registerDiscoveryReceiver() {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        ContextCompat.registerReceiver(this, discoveryReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun requestBluetoothPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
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
            ActivityCompat.requestPermissions(this, denied.toTypedArray(), PERMISSION_REQUEST_CODE)
        }
    }

    private fun hasBluetoothPermissions(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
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
        connectingHint: String?,
        errorMessage: String?,
        devices: List<ScanDevice>,
        receiveEnabled: Boolean,
        onBack: () -> Unit,
        onToggleScan: () -> Unit,
        onReconnectRemembered: () -> Unit,
        onDisconnect: () -> Unit,
        onConnectDevice: (ScanDevice) -> Unit
    ) {
        val cs = MaterialTheme.colorScheme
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
            isConnected -> Icons.Rounded.BluetoothConnected
            scanning || connectingHint != null -> Icons.Rounded.BluetoothSearching
            else -> Icons.Rounded.Bluetooth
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
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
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
                            Icon(Icons.Rounded.Refresh, contentDescription = "扫描")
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
                                    StatusBadgeChip("手机↔板 蓝牙已连", ExpressiveAccents.Safe)
                                    when (boardState.usbMounted) {
                                        true -> StatusBadgeChip("板↔电脑 USB已连", ExpressiveAccents.Safe)
                                        false -> StatusBadgeChip("USB未插电脑", ExpressiveAccents.Caution)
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
                                        icon = Icons.Rounded.LinkOff,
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
                                        icon = Icons.Rounded.BluetoothConnected,
                                        tonal = true,
                                        onClick = onReconnectRemembered,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OrionActionButton(
                                    text = if (scanning) "停止扫描" else "扫描附近设备",
                                    icon = if (scanning) null else Icons.Rounded.BluetoothSearching,
                                    loading = scanning,
                                    onClick = onToggleScan,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }
                        }
                    }
                }

                // 附近设备分组标题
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
                        Text(
                            text = if (scanning) "扫描中 · ${devices.size} 个" else "共 ${devices.size} 个",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // 设备分段卡片列表（28dp 外圆角 / 6dp 内圆角）
                if (devices.isEmpty()) {
                    item {
                        OrionEmptyState(
                            icon = Icons.Rounded.BluetoothSearching,
                            title = if (scanning) "正在搜寻附近设备…" else "还没有扫描到设备",
                            body = "将 ESP32-S3-Zero 插上电脑 USB 后点击「扫描附近设备」，ESP32 终端会自动置顶显示"
                        )
                    }
                } else {
                    itemsIndexed(devices, key = { _, d -> d.address }) { index, entry ->
                        val topCorner = if (index == 0) 26.dp else 6.dp
                        val bottomCorner = if (index == devices.lastIndex) 26.dp else 6.dp
                        val cardShape = RoundedCornerShape(
                            topStart = topCorner,
                            topEnd = topCorner,
                            bottomStart = bottomCorner,
                            bottomEnd = bottomCorner
                        )
                        val isCurrent = boardState.connected && boardState.address == entry.address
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
                                    icon = if (entry.isBoard) Icons.Rounded.Memory else Icons.Rounded.Computer,
                                    accent = if (entry.isBoard) ExpressiveAccents.Safe else ExpressiveAccents.Ocean,
                                    shape = if (entry.isBoard) MaterialShapes.Cookie6Sided.toShape() else CircleShape,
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
                                            color = if (isCurrent || entry.isBoard) ExpressiveAccents.Safe else ExpressiveAccents.Ocean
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
                                        entry.rssi >= -65 -> Icons.Rounded.SignalCellularAlt
                                        entry.rssi >= -80 -> Icons.Rounded.SignalCellularAlt2Bar
                                        else -> Icons.Rounded.SignalCellularAlt1Bar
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
