package com.hidble.phonekeyboard

/**
 * 外接键盘板（ESP32-S3-Zero）纯 Kotlin 协议层与状态机集合（零 Android SDK 依赖，100% JVM 可单测）：
 *  - BoardLinkSnapshot      : 对外暴露的双链路只读快照；
 *  - BleStopAckTracker      : 软件 STOP / 物理 BOOT 键急停 ACK 计数与代次状态机；
 *  - BleDebugAssembler      : 低 MTU=23 诊断回报 DBG+: / DBG:END 无损拼包器；
 *  - BleCommandChunker      : UTF-8 码点安全切分（不劈断代理对）与 ATT MTU 分片器；
 *  - BleStatusLineParser    : 0x1236 通知行结构化解析器；
 *  - BleConfigSyncPlanner   : 差量参数同步命令规划器（含新旧固件 KEY_ROLL 兼容规则）。
 */
data class BoardLinkSnapshot(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val address: String? = null,
    val deviceName: String? = null,
    val usbMounted: Boolean? = null,
    val hasClipboardChar: Boolean = false,
    val clipboardSubscribed: Boolean = false,
    val pcPasteReady: Boolean = false,
    val pcHelperOs: String? = null,
    val detectedHostOs: String? = null,
    val supportsHookMode: Boolean? = null,
    val boardClipV2MaxWireBytes: Int = 0,
    val pcHelperClipV2: Boolean = false,
    val firmwareVersion: String? = null
)

/** 纯 Kotlin BLE 急停 ACK 计数与代次状态机（脱离 BluetoothGatt，便于 JVM 单元测试覆盖） */
internal class BleStopAckTracker {
    companion object {
        /** 固件合并消费连续 STOP 或单次 OK:STOPPED 丢包时的有界自愈窗口（毫秒），杜绝链路永久假死 */
        const val STOP_ACK_EXPIRE_MS = 1500L
    }

    var stopEpoch: Long = 0L
        private set
    var pendingStopAckCount: Int = 0
        private set
    private var lastStopEnqueuedAtMs: Long = 0L

    fun onStopEnqueued(nowMs: Long = 0L, coalesceIfPending: Boolean = false): Long {
        stopEpoch++
        if (coalesceIfPending && pendingStopAckCount > 0) {
            if (nowMs > 0L) lastStopEnqueuedAtMs = nowMs
        } else {
            pendingStopAckCount++
            if (nowMs > 0L) lastStopEnqueuedAtMs = nowMs
        }
        return stopEpoch
    }

    fun onQueuedStopsDropped(count: Int) {
        if (count > 0) {
            pendingStopAckCount = (pendingStopAckCount - count).coerceAtLeast(0)
            if (pendingStopAckCount == 0) lastStopEnqueuedAtMs = 0L
        }
    }

    fun onStopDispatchFailed() {
        pendingStopAckCount = (pendingStopAckCount - 1).coerceAtLeast(0)
        if (pendingStopAckCount == 0) lastStopEnqueuedAtMs = 0L
    }

    /** 查询有效在途 STOP 计数；超过自愈窗口自动归零，防止丢包/合并导致新命令 ACK 永久被屏蔽 */
    fun effectivePendingCount(nowMs: Long): Int {
        if (pendingStopAckCount > 0 && lastStopEnqueuedAtMs > 0L && nowMs > 0L &&
            (nowMs - lastStopEnqueuedAtMs) >= STOP_ACK_EXPIRE_MS
        ) {
            pendingStopAckCount = 0
            lastStopEnqueuedAtMs = 0L
        }
        return pendingStopAckCount
    }

    /** 返回 true 表示匹配软件主动发出的 STOP；false 表示物理 BOOT 键外部急停 */
    fun onStoppedAckReceived(): Boolean {
        return if (pendingStopAckCount > 0) {
            pendingStopAckCount--
            if (pendingStopAckCount == 0) lastStopEnqueuedAtMs = 0L
            true
        } else {
            false
        }
    }

    fun reset() {
        stopEpoch++
        pendingStopAckCount = 0
        lastStopEnqueuedAtMs = 0L
    }
}

/** 纯 Kotlin 低 MTU=23 诊断回报重组器（兼容高 MTU/旧固件单包 DBG:... 与低 MTU 分包 DBG+:... + DBG:END） */
internal class BleDebugAssembler {
    private val chunks = StringBuilder()
    private var assembling = false

    fun reset() {
        chunks.setLength(0)
        assembling = false
    }

    fun feed(packet: String): String? {
        if (packet.startsWith("DBG+:")) {
            if (!assembling) {
                chunks.setLength(0)
                assembling = true
            }
            if (chunks.length < 4096) {
                chunks.append(packet.substring(5))
            }
            return null
        }
        if (packet == "DBG:END") {
            if (!assembling) return "DBG:"
            val full = "DBG:" + chunks.toString()
            reset()
            return full
        }
        if (packet.startsWith("DBG:")) {
            reset()
            return packet
        }
        return packet
    }
}

/** 纯 Kotlin 文本分条与 ATT MTU 字节分片器（严格按 Unicode 码点切分，不劈断 Emoji 代理对） */
internal object BleCommandChunker {

    fun takeUtf8Bytes(s: String, maxBytes: Int): String {
        val safeMax = maxBytes.coerceAtLeast(1)
        var bytes = 0
        var offset = 0
        val len = s.length
        while (offset < len) {
            val cp = Character.codePointAt(s, offset)
            val charCount = Character.charCount(cp)
            val cpBytes = when {
                cp <= 0x7F -> 1
                cp <= 0x7FF -> 2
                cp <= 0xFFFF -> 3
                else -> 4
            }
            if (bytes + cpBytes > safeMax) break
            bytes += cpBytes
            offset += charCount
        }
        return if (offset == 0 && len > 0) {
            s.substring(0, Character.charCount(Character.codePointAt(s, 0)))
        } else {
            s.substring(0, offset)
        }
    }

    fun splitTextToCommands(text: String, maxBytes: Int = 800): List<String> {
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        val lines = normalized.split('\n')
        val commands = mutableListOf<String>()
        for ((idx, line) in lines.withIndex()) {
            var remaining = line
            while (remaining.isNotEmpty()) {
                val chunk = takeUtf8Bytes(remaining, maxBytes)
                if (chunk.isEmpty()) break
                commands += "TEXT:$chunk"
                remaining = remaining.substring(chunk.length)
            }
            if (idx != lines.lastIndex) {
                commands += "KEY:ENTER"
            }
        }
        return commands
    }

    fun chunkCommandForMtu(command: String, mtu: Int): List<ByteArray> {
        val payload = (command + "\n").toByteArray(Charsets.UTF_8)
        val chunkSize = (mtu - 3).coerceIn(20, 509)
        val out = ArrayList<ByteArray>((payload.size + chunkSize - 1) / chunkSize)
        var offset = 0
        while (offset < payload.size) {
            val end = minOf(offset + chunkSize, payload.size)
            out += payload.copyOfRange(offset, end)
            offset = end
        }
        return out
    }
}

/** 0x1236 通知行结构化事件 */
internal sealed class BleStatusNotice {
    data class UsbState(val mounted: Boolean) : BleStatusNotice()
    data class FirmwareVersion(val version: String) : BleStatusNotice()
    data class Caps(
        val hasTextN: Boolean,
        val hasHook: Boolean,
        val raw: String,
        val clipV2MaxWireBytes: Int? = null,
        val hasHookBinary: Boolean = false
    ) : BleStatusNotice()
    data object NumLockUnknown : BleStatusNotice()
    data class HostOs(val os: String?, val raw: String) : BleStatusNotice()
    data class PasteState(
        val ready: Boolean,
        val os: String?,
        val helperV2: Boolean? = null
    ) : BleStatusNotice()
    data class PasteVersion(val v2: Boolean) : BleStatusNotice()
    data class DebugReport(
        val raw: String,
        val usbMounted: Boolean?,
        val detectedHostOs: String?,
        val hasHelperUpdate: Boolean,
        val pcPasteReady: Boolean,
        val pcHelperOs: String?,
        val hasTextN: Boolean,
        val hasHook: Boolean,
        val hasCapsField: Boolean,
        val clipV2MaxWireBytes: Int? = null,
        val pcHelperClipV2: Boolean? = null,
        val hasHookBinary: Boolean = false,
        val firmwareVersion: String? = null
    ) : BleStatusNotice()
    data object StoppedAck : BleStatusNotice()
    data class FirmwareError(val raw: String, val isHidError: Boolean) : BleStatusNotice()
    data class OtherStatus(val raw: String) : BleStatusNotice()
    data class PlainAck(val raw: String) : BleStatusNotice()
}

internal object BleStatusLineParser {

    private val CLIP2_REGEX = Regex("""CLIP2=(\d+)""", RegexOption.IGNORE_CASE)
    private val FW_REGEX = Regex("""(?:^|\s)fw=([A-Za-z0-9._-]+)""", RegexOption.IGNORE_CASE)

    fun parse(data: String): BleStatusNotice = when {
        data.startsWith("STATUS:USB=1") -> BleStatusNotice.UsbState(mounted = true)
        data.startsWith("STATUS:USB=0") -> BleStatusNotice.UsbState(mounted = false)
        data.startsWith("STATUS:FW=") -> BleStatusNotice.FirmwareVersion(
            version = data.substringAfter("STATUS:FW=").trim()
        )
        data.startsWith("STATUS:CAPS=") || data.startsWith("STATUS:CLIP2=") -> BleStatusNotice.Caps(
            hasTextN = data.contains("TEXTN", ignoreCase = true),
            hasHook = data.contains("HOOK", ignoreCase = true),
            raw = data,
            clipV2MaxWireBytes = parseClip2Bytes(data),
            hasHookBinary = data.contains("HOOKB", ignoreCase = true)
        )
        data.startsWith("STATUS:NUMLOCK=UNKNOWN") || data.startsWith("STATUS:NUMLOCK=UNK") ->
            BleStatusNotice.NumLockUnknown
        data.startsWith("STATUS:OS=") -> BleStatusNotice.HostOs(
            os = parseOsTag(data),
            raw = data
        )
        data.startsWith("STATUS:PASTE_V=") -> BleStatusNotice.PasteVersion(
            v2 = data.substringAfter("STATUS:PASTE_V=").trim().toIntOrNull()?.let { it >= 2 } == true
        )
        data.startsWith("STATUS:PASTE=1") -> BleStatusNotice.PasteState(
            ready = true,
            os = parseOsTag(data),
            helperV2 = parsePasteVersionTag(data)
        )
        data.startsWith("STATUS:PASTE=0") -> BleStatusNotice.PasteState(
            ready = false,
            os = null
        )
        data.startsWith("DBG:") -> parseDebugLine(data)
        data == "OK:STOPPED" -> BleStatusNotice.StoppedAck
        data.startsWith("ERR") -> BleStatusNotice.FirmwareError(
            raw = data,
            isHidError = data.contains("HID")
        )
        data.startsWith("STATUS") -> BleStatusNotice.OtherStatus(data)
        else -> BleStatusNotice.PlainAck(data)
    }

    private fun parseOsTag(data: String): String? = when {
        data.contains("OS=MAC", ignoreCase = true) -> "MAC"
        data.contains("OS=WIN", ignoreCase = true) -> "WIN"
        else -> null
    }

    private fun parseClip2Bytes(data: String): Int? {
        val kb = CLIP2_REGEX.find(data)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return null
        if (kb <= 0) return null
        return (kb * 1024).coerceAtMost(ClipboardCodecV2.V2_MAX_WIRE_BYTES)
    }

    private fun parsePasteVersionTag(data: String): Boolean? {
        val m = Regex("""(?:^|,)V=(\d+)""", RegexOption.IGNORE_CASE).find(data) ?: return null
        val ver = m.groupValues.getOrNull(1)?.toIntOrNull() ?: return null
        return ver >= 2
    }

    private fun parseDebugLine(data: String): BleStatusNotice.DebugReport {
        val usbMounted = when {
            data.contains("mount=1") -> true
            data.contains("mount=0") -> false
            else -> null
        }
        var detectedOs = when {
            data.contains("os=MAC", ignoreCase = true) -> "MAC"
            data.contains("os=WIN", ignoreCase = true) -> "WIN"
            else -> null
        }
        var hasHelperUpdate = false
        var pasteReady = false
        var helperOs: String? = null
        when {
            data.contains("phelp=1/2") -> {
                hasHelperUpdate = true
                pasteReady = true
                helperOs = "MAC"
                detectedOs = "MAC"
            }
            data.contains("phelp=1/1") -> {
                hasHelperUpdate = true
                pasteReady = true
                helperOs = "WIN"
                detectedOs = "WIN"
            }
            data.contains("phelp=1/") -> {
                hasHelperUpdate = true
                pasteReady = true
                helperOs = null
            }
            data.contains("phelp=0/") -> {
                hasHelperUpdate = true
                pasteReady = false
                helperOs = null
            }
        }
        val hasCapsField = data.contains("caps=", ignoreCase = true)
        val hasTextN = hasCapsField && data.contains("TEXTN", ignoreCase = true)
        val hasHook = hasCapsField && data.contains("HOOK", ignoreCase = true)
        val hasHookBinary = hasCapsField && data.contains("HOOKB", ignoreCase = true)
        val clip2Bytes = parseClip2Bytes(data)
        val hv2 = when {
            data.contains("hv2=1") -> true
            data.contains("hv2=0") -> false
            else -> null
        }
        return BleStatusNotice.DebugReport(
            raw = data,
            usbMounted = usbMounted,
            detectedHostOs = detectedOs,
            hasHelperUpdate = hasHelperUpdate,
            pcPasteReady = pasteReady,
            pcHelperOs = helperOs,
            hasTextN = hasTextN,
            hasHook = hasHook,
            hasCapsField = hasCapsField,
            clipV2MaxWireBytes = clip2Bytes,
            pcHelperClipV2 = hv2,
            hasHookBinary = hasHookBinary,
            firmwareVersion = FW_REGEX.find(data)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
        )
    }
}

internal enum class BleConfigField { SPEED, UMOD, ASCII_ALT, KEY_ROLL }

internal data class BleSyncedConfig(
    val speed: Int? = null,
    val umod: Int? = null,
    val asciiAlt: Boolean? = null,
    val keyRolling: Boolean? = null
)

internal data class BleConfigStep(
    val field: BleConfigField,
    val command: String,
    val intValue: Int = 0,
    val boolValue: Boolean = false
)

/** 纯 Kotlin 差量配置同步规划器：仅下发变更字段，并对旧固件静默跳过默认的 KEY_ROLL:0 */
internal object BleConfigSyncPlanner {

    fun plan(
        synced: BleSyncedConfig,
        speedLevel: Int? = null,
        unicodeMode: Int? = null,
        asciiAltEnabled: Boolean? = null,
        keyRollingEnabled: Boolean? = null,
        supportsTextEscaped: Boolean = false
    ): List<BleConfigStep> = buildList {
        if (speedLevel != null && synced.speed != speedLevel) {
            add(BleConfigStep(BleConfigField.SPEED, "SPEED:$speedLevel", intValue = speedLevel))
        }
        if (unicodeMode != null && synced.umod != unicodeMode) {
            add(BleConfigStep(BleConfigField.UMOD, "UMOD:$unicodeMode", intValue = unicodeMode))
        }
        if (asciiAltEnabled != null && synced.asciiAlt != asciiAltEnabled) {
            add(
                BleConfigStep(
                    BleConfigField.ASCII_ALT,
                    "ASCII_ALT:${if (asciiAltEnabled) 1 else 0}",
                    boolValue = asciiAltEnabled
                )
            )
        }
        if (keyRollingEnabled != null &&
            synced.keyRolling != keyRollingEnabled &&
            (supportsTextEscaped || keyRollingEnabled)
        ) {
            add(
                BleConfigStep(
                    BleConfigField.KEY_ROLL,
                    "KEY_ROLL:${if (keyRollingEnabled) 1 else 0}",
                    boolValue = keyRollingEnabled
                )
            )
        }
    }
}
