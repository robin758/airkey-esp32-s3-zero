package com.hidble.phonekeyboard

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogChannel(val label: String) {
    PHONE_BOARD("手机↔硬件"),
    BOARD_PC("硬件↔电脑"),
    SYSTEM("系统")
}

enum class LogLevel(val badge: String) {
    INFO("INFO"),
    OK("OK"),
    WARN("WARN"),
    ERROR("ERR")
}

data class RuntimeLogEntry(
    val id: Long,
    val timestampMs: Long,
    val channel: LogChannel,
    val level: LogLevel,
    val message: String
)

/**
 * 纯内存单次连接运行诊断日志中心（环形缓冲区上限 300 条，绝不落盘拖慢软件）。
 * - 策略：下一次发起新连接时自动清空上一轮日志（断线或报错后保留，方便立即复制/导出排查）；
 * - 隐私：严禁记录患者病历或剪贴板正文，仅记录连接事件、状态码、字数与校验结果。
 */
object LogStore {
    const val MAX_ENTRIES = 300
    private const val MAX_MESSAGE_CHARS = 240

    private val lock = Any()
    private val buffer = ArrayDeque<RuntimeLogEntry>(MAX_ENTRIES + 1)
    private var nextId = 1L
    private var droppedCount = 0

    private val _entries = MutableStateFlow<List<RuntimeLogEntry>>(emptyList())
    val entries: StateFlow<List<RuntimeLogEntry>> = _entries.asStateFlow()

    /** 兼容旧订阅回调 */
    var listener: (() -> Unit)? = null

    val size: Int
        get() = synchronized(lock) { buffer.size }

    fun all(): List<RuntimeLogEntry> = _entries.value

    fun droppedEntryCount(): Int = synchronized(lock) { droppedCount }

    fun errorCount(): Int = _entries.value.count { it.level == LogLevel.ERROR }

    /** 发起新连接时调用：清空上一轮会话日志，并写入本轮会话起始标记 */
    fun startNewSession(reason: String) {
        synchronized(lock) {
            buffer.clear()
            droppedCount = 0
            addLocked(LogChannel.SYSTEM, LogLevel.INFO, "── 新连接会话：$reason ──")
            _entries.value = buffer.toList()
        }
        listener?.invoke()
    }

    fun append(channel: LogChannel, level: LogLevel, message: String) {
        synchronized(lock) {
            addLocked(channel, level, message)
            _entries.value = buffer.toList()
        }
        listener?.invoke()
    }

    /** 兼容旧单参数接口（供 KeyboardRuntime 手机直连 HID 调用） */
    fun append(message: String) {
        val level = when {
            message.contains("错误") || message.contains("失败") || message.contains("中断") -> LogLevel.ERROR
            message.contains("已连接") -> LogLevel.OK
            message.contains("断开") || message.contains("NumLock") -> LogLevel.WARN
            else -> LogLevel.INFO
        }
        append(LogChannel.PHONE_BOARD, level, message)
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            droppedCount = 0
            _entries.value = emptyList()
        }
        listener?.invoke()
    }

    /** 格式化为可直接复制或导出为 .txt 的脱敏排障日志 */
    fun formatForExport(headerPairs: List<Pair<String, String>>): String {
        val snapshot: List<RuntimeLogEntry>
        val dropped: Int
        synchronized(lock) {
            snapshot = buffer.toList()
            dropped = droppedCount
        }
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
        return buildString {
            appendLine("=== CareKey Lite 运行诊断日志 ===")
            appendLine("导出时间: ${dateFmt.format(Date())}")
            headerPairs.forEach { (k, v) -> appendLine("$k: $v") }
            appendLine("日志条数: ${snapshot.size} / 上限 $MAX_ENTRIES" + if (dropped > 0) "（已自动淘汰较早 $dropped 条）" else "")
            appendLine("隐私说明: 本日志仅含连接与协议事件，不含任何患者病历或剪贴板正文")
            appendLine("----------------------------------------")
            if (snapshot.isEmpty()) {
                appendLine("(当前尚无运行日志)")
            } else {
                snapshot.forEach { e ->
                    val ts = timeFmt.format(Date(e.timestampMs))
                    val lv = e.level.badge.padEnd(4, ' ')
                    appendLine("[$ts] [$lv] [${e.channel.label}] ${e.message}")
                }
            }
        }
    }

    fun suggestedLogFileName(): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "CareKey_Log_$ts.txt"
    }

    private fun addLocked(channel: LogChannel, level: LogLevel, rawMessage: String) {
        val clean = rawMessage
            .replace('\r', ' ')
            .replace('\n', ' ')
            .trim()
            .let { if (it.length > MAX_MESSAGE_CHARS) it.take(MAX_MESSAGE_CHARS) + "…" else it }
        if (clean.isEmpty()) return
        buffer.addLast(
            RuntimeLogEntry(
                id = nextId++,
                timestampMs = System.currentTimeMillis(),
                channel = channel,
                level = level,
                message = clean
            )
        )
        while (buffer.size > MAX_ENTRIES) {
            buffer.removeFirst()
            droppedCount++
        }
    }
}
