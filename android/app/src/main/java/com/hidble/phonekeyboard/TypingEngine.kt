package com.hidble.phonekeyboard

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale

/**
 * HID 键位常量与查找（1:1 移植自 v11 固件 usb_hid.c）。
 */
object HidKeys {
    // 修饰键位掩码
    const val MOD_LEFTCTRL = 0x01
    const val MOD_LEFTSHIFT = 0x02
    const val MOD_LEFTALT = 0x04
    const val MOD_LEFTGUI = 0x08
    const val MOD_RIGHTCTRL = 0x10
    const val MOD_RIGHTSHIFT = 0x20
    const val MOD_RIGHTALT = 0x40
    const val MOD_RIGHTGUI = 0x80

    // 常用 HID Usage keycode
    const val KEY_A = 0x04
    const val KEY_Z = 0x1D
    const val KEY_1 = 0x1E
    const val KEY_9 = 0x26
    const val KEY_0 = 0x27
    const val KEY_X = 0x1B
    const val KEY_RETURN = 0x28
    const val KEY_ESCAPE = 0x29
    const val KEY_BACKSPACE = 0x2A
    const val KEY_TAB = 0x2B
    const val KEY_SPACE = 0x2C
    const val KEY_MINUS = 0x2D
    const val KEY_EQUAL = 0x2E
    const val KEY_LBRACKET = 0x2F
    const val KEY_RBRACKET = 0x30
    const val KEY_BACKSLASH = 0x31
    const val KEY_SEMICOLON = 0x33
    const val KEY_APOSTROPHE = 0x34
    const val KEY_GRAVE = 0x35
    const val KEY_COMMA = 0x36
    const val KEY_PERIOD = 0x37
    const val KEY_SLASH = 0x38
    const val KEY_CAPS_LOCK = 0x39
    const val KEY_F1 = 0x3A
    const val KEY_F12 = 0x45
    const val KEY_PRINT_SCREEN = 0x46
    const val KEY_SCROLL_LOCK = 0x47
    const val KEY_PAUSE = 0x48
    const val KEY_INSERT = 0x49
    const val KEY_HOME = 0x4A
    const val KEY_PAGE_UP = 0x4B
    const val KEY_DELETE = 0x4C
    const val KEY_END = 0x4D
    const val KEY_PAGE_DOWN = 0x4E
    const val KEY_RIGHT = 0x4F
    const val KEY_LEFT = 0x50
    const val KEY_DOWN = 0x51
    const val KEY_UP = 0x52
    const val KEY_NUM_LOCK = 0x53
    const val KEY_KP_DIVIDE = 0x54
    const val KEY_KP_MULTIPLY = 0x55
    const val KEY_KP_SUBTRACT = 0x56
    const val KEY_KP_PLUS = 0x57
    const val KEY_KP_ENTER = 0x58
    const val KEY_KP_1 = 0x59
    const val KEY_KP_9 = 0x61
    const val KEY_KP_0 = 0x62
    const val KEY_KP_DECIMAL = 0x63
    const val KEY_MENU = 0x65
    const val KEY_F13 = 0x68
    const val KEY_F19 = 0x6E
    const val KEY_F20 = 0x6F

    // 小键盘 0-9 的 HID keycode（Windows Alt 码输入必须用小键盘键位）
    val KP_DIGITS = intArrayOf(
        KEY_KP_0, KEY_KP_1, KEY_KP_1 + 1, KEY_KP_1 + 2, KEY_KP_1 + 3,
        KEY_KP_1 + 4, KEY_KP_1 + 5, KEY_KP_1 + 6, KEY_KP_1 + 7, KEY_KP_1 + 8
    )

    private val specialKeys = mapOf(
        "ENTER" to KEY_RETURN, "RETURN" to KEY_RETURN,
        "ESC" to KEY_ESCAPE, "ESCAPE" to KEY_ESCAPE,
        "BACKSPACE" to KEY_BACKSPACE, "BACK" to KEY_BACKSPACE,
        "TAB" to KEY_TAB, "SPACE" to KEY_SPACE,
        "CAPSLOCK" to KEY_CAPS_LOCK, "NUMLOCK" to KEY_NUM_LOCK, "SCROLLLOCK" to KEY_SCROLL_LOCK,
        "PRINTSCREEN" to KEY_PRINT_SCREEN, "PAUSE" to KEY_PAUSE, "INSERT" to KEY_INSERT,
        "HOME" to KEY_HOME, "PAGEUP" to KEY_PAGE_UP, "PAGEDOWN" to KEY_PAGE_DOWN,
        "DELETE" to KEY_DELETE, "DEL" to KEY_DELETE, "END" to KEY_END,
        "UP" to KEY_UP, "DOWN" to KEY_DOWN, "LEFT" to KEY_LEFT, "RIGHT" to KEY_RIGHT,
        "MENU" to KEY_MENU, "APP" to KEY_MENU,
        "MINUS" to KEY_MINUS, "EQUALS" to KEY_EQUAL, "COMMA" to KEY_COMMA,
        "PERIOD" to KEY_PERIOD, "SLASH" to KEY_SLASH, "BACKSLASH" to KEY_BACKSLASH,
        "SEMICOLON" to KEY_SEMICOLON, "APOSTROPHE" to KEY_APOSTROPHE, "GRAVE" to KEY_GRAVE,
        "LEFTBRACKET" to KEY_LBRACKET, "RIGHTBRACKET" to KEY_RBRACKET,
        "KP_0" to KEY_KP_0, "KP_1" to KEY_KP_1, "KP_2" to KEY_KP_1 + 1,
        "KP_3" to KEY_KP_1 + 2, "KP_4" to KEY_KP_1 + 3, "KP_5" to KEY_KP_1 + 4,
        "KP_6" to KEY_KP_1 + 5, "KP_7" to KEY_KP_1 + 6, "KP_8" to KEY_KP_1 + 7,
        "KP_9" to KEY_KP_1 + 8, "KP_DECIMAL" to KEY_KP_DECIMAL,
        "KP_MULTIPLY" to KEY_KP_MULTIPLY, "KP_ADD" to KEY_KP_PLUS,
        "KP_SUBTRACT" to KEY_KP_SUBTRACT, "KP_DIVIDE" to KEY_KP_DIVIDE,
        "KP_ENTER" to KEY_KP_ENTER
    )

    private val modifiers = mapOf(
        "CTRL" to MOD_LEFTCTRL, "CONTROL" to MOD_LEFTCTRL,
        "LEFTCTRL" to MOD_LEFTCTRL, "RIGHTCTRL" to MOD_RIGHTCTRL,
        "SHIFT" to MOD_LEFTSHIFT, "LEFTSHIFT" to MOD_LEFTSHIFT, "RIGHTSHIFT" to MOD_RIGHTSHIFT,
        "ALT" to MOD_LEFTALT, "LEFTALT" to MOD_LEFTALT, "RIGHTALT" to MOD_RIGHTALT,
        "GUI" to MOD_LEFTGUI, "WIN" to MOD_LEFTGUI, "WINDOWS" to MOD_LEFTGUI,
        "LEFTGUI" to MOD_LEFTGUI, "CMD" to MOD_LEFTGUI, "COMMAND" to MOD_LEFTGUI,
        "SUPER" to MOD_LEFTGUI, "RIGHTGUI" to MOD_RIGHTGUI
    )

    /** 按名称查特殊键 keycode（ENUM 名或协议名，均大写） */
    fun specialKeyCode(name: String): Int? {
        val upper = name.uppercase(Locale.ROOT)
        if (upper.length == 1) {
            val ch = upper[0]
            if (ch in 'A'..'Z') return KEY_A + (ch - 'A')
            if (ch in '1'..'9') return KEY_1 + (ch - '1')
            if (ch == '0') return KEY_0
        }
        if (upper.startsWith("F") && upper.length > 1) {
            val n = upper.substring(1).toIntOrNull()
            if (n != null && n in 1..12) return KEY_F1 + (n - 1)
            if (n != null && n in 13..24) return KEY_F13 + (n - 13)
        }
        if (upper.startsWith("NUM_")) {
            val n = upper.substring(4).toIntOrNull()
            if (n != null && n in 0..9) return if (n == 0) KEY_0 else KEY_1 + (n - 1)
        }
        return specialKeys[upper]
    }

    /** 按名称查修饰键掩码 */
    fun modifierMask(name: String): Int? = modifiers[name.uppercase(Locale.ROOT)]
}

class TextOutputControl {
    @Volatile
    var paused: Boolean = false

    @Volatile
    var cancelled: Boolean = false

    var onProgress: ((Int, Int) -> Unit)? = null

    suspend fun checkpoint() {
        while (paused && !cancelled) delay(40)
        if (cancelled) throw CancellationException("HID output stopped")
    }

    fun cancel() {
        cancelled = true
        paused = false
    }
}

/**
 * HID 打字引擎：把文本/按键/Unicode 转成标准键盘 HID 报告序列。
 * 逻辑与 ESP32-S3-Zero 固件对齐（支持 Windows GBK 十进制与跨平台 F19/F20 翻译钩子 + SPEED 调速）。
 * 标准键盘报告：8 字节 [modifier, 0, key0..key5]。
 */
class TypingEngine(
    private val send: (ByteArray) -> Boolean,
    private val onSendInterrupted: ((Int) -> Unit)? = null
) {

    companion object {
        // 中文输入模式（与固件 UMOD 一致）
        const val MODE_GBK = 2     // Windows GBK 十进制（Alt+小键盘机内码，默认免脚本）
        const val MODE_HOOK = 4    // 通用 · 钩子翻译 V3（F19 + 双键 16x16 零序和弦 + Raw Deflate + F20，Win/Mac 零误触）
        const val DEFAULT_SPEED_LEVEL = 10

        /** 将旧版本残留的 Hex(1) 平滑迁移至通用钩子翻译(4)，Decimal(0)/Alt+X(3) 迁移回 GBK(2) */
        fun sanitizeMode(mode: Int): Int = if (mode == MODE_HOOK || mode == 1) MODE_HOOK else MODE_GBK

        private const val KEY_DOWN_MS = 15
        private const val KEY_UP_MS = 15
        // 字符抬起后不再额外等待：下一键的按下延迟负责拉开间距
        private const val CHAR_GAP_MS = 0
        // Alt 组合收尾：按松开 Alt 前先停顿，让宿主应用把最后一位数字写进文档（随速度缩放）
        private const val ALT_PRE_MS = 100
        private const val ALT_FINAL_MS = 40
        // 蓝牙直连 HID L2CAP 安全底线：1-8 档 8ms，9 档 6ms，10 档 5ms（配合 GBK 滚键与钩子 V3 双键和弦，绝不溢包）
        private const val STABLE_MIN_DELAY_MS = 8L
        private const val LEVEL_9_MIN_DELAY_MS = 6L
        private const val LEVEL_10_MIN_DELAY_MS = 5L
        /** 长文本自动分段：每段字符数 */
        const val CHUNK_SIZE = 40
        /** 段间暂停，让蓝牙发送缓冲消化，避免长文本高速发送时丢字 */
        private const val CHUNK_FLUSH_MS = 40L
        /** 单份报告发送失败的最大重试次数（约 1 秒），仍失败视为连接中断 */
        private const val SEND_MAX_RETRIES = 50
        private const val SEND_RETRY_WAIT_MS = 20L
        // 每一档速度相对上版再提高约 10%，即延迟系数除以 1.1；9/10 档继续突破保护下限。
        private val SPEED_SCALES = intArrayOf(1339, 1105, 905, 704, 535, 385, 261, 168, 87, 27)
    }

    @Volatile
    var unicodeMode: Int = MODE_GBK

    @Volatile
    var speedLevel: Int = DEFAULT_SPEED_LEVEL

    @Volatile
    private var capsLock = false
    @Volatile
    private var numLock = false
    @Volatile
    private var ledKnown = false
    @Volatile
    private var numLockToggleFailed = false
    private var gbkNumLockWarned = false
    private var lastWasAltCombo = false
    private val mutex = Mutex()
    // 仅在 mutex 锁内使用的实例级编码器，避免 companion 静态共享导致线程安全问题
    private val gbkEncoder by lazy {
        Charset.forName("GBK").newEncoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
    }

    /** GBK 模式需要目标机 NumLock 开启；未开启时回调（每次发送最多提示一次） */
    var onGbkNumLockWarning: (() -> Unit)? = null

    /** 由 HID 输出报告（LED）更新键盘状态；bit0 = NumLock，bit1 = CapsLock */
    fun onLedReport(led: Int) {
        capsLock = (led and 0x02) != 0
        numLock = (led and 0x01) != 0
        if (numLock) numLockToggleFailed = false
        ledKnown = true
    }

    /** 蓝牙断连或切换宿主机时重置旧主机 LED 记忆，防止跨机大小写反转与 NumLock 退避残留 */
    fun resetHostLedState() {
        capsLock = false
        numLock = false
        ledKnown = false
        numLockToggleFailed = false
        gbkNumLockWarned = false
        lastWasAltCombo = false
    }

    /**
     * 输入一段文本（自动按当前中文模式逐字输出）。
     * 长文本自动分段发送（每 CHUNK_SIZE 字暂停一下让蓝牙缓冲消化）；
     * 报告发送失败自动重试，连接中断则停止并回调 onSendInterrupted。
     */
    suspend fun typeText(text: String) = typeText(text, null)

    suspend fun typeText(
        text: String,
        control: TextOutputControl?,
        speedOverride: Int? = null,
        unicodeModeOverride: Int? = null
    ) = mutex.withLock {
        speedOverride?.let { speedLevel = it.coerceIn(1, 10) }
        unicodeModeOverride?.let { unicodeMode = sanitizeMode(it) }
        val activeMode = sanitizeMode(unicodeMode)
        val cleaned = text.replace("\r\n", "\n").replace("\r", "\n")
        val cps = cleaned.codePoints().toArray()
        var sent = 0
        try {
            gbkNumLockWarned = false
            lastWasAltCombo = false
            // 发送前先清掉目标端可能残留的按键/修饰键状态（避免误触全选/快捷键导致删光文本）
            releaseAll()
            if (activeMode == MODE_HOOK) {
                val frames = HookCodecV3.encodeTextToFrames(cleaned)
                for (frame in frames) {
                    control?.checkpoint()
                    typeHookV3FrameLocked(frame.body, control)
                    sent = frame.endCodePointCount
                    control?.onProgress?.invoke(sent, cps.size)
                }
                releaseAll()
                return@withLock
            }
            var prevAsciiKey = 0
            for (rawCp in cps) {
                control?.checkpoint()
                val cp = if (activeMode == MODE_GBK && rawCp >= 0x80 && gbkValue(rawCp) == null) {
                    gbkClinicalFallback(rawCp) ?: rawCp
                } else {
                    rawCp
                }
                if (cp == '\n'.code) {
                    waitAfterAltBeforePlainLocked()
                    if (prevAsciiKey == HidKeys.KEY_RETURN) {
                        delay(maxOf(scaled(KEY_UP_MS), 4L))
                    }
                    queue(0, HidKeys.KEY_RETURN, KEY_DOWN_MS, control)
                    queue(0, 0, CHAR_GAP_MS, control)
                    prevAsciiKey = HidKeys.KEY_RETURN
                } else if (cp < 0x80) {
                    val hit = asciiToHid(cp.toChar())
                    if (hit != null) {
                        waitAfterAltBeforePlainLocked()
                        if (prevAsciiKey == hit.second) {
                            // 同键连续敲击（如 ll / 00）补足最小释放间隔，避免蓝牙 HID 合帧吞字
                            delay(maxOf(scaled(KEY_UP_MS), 4L))
                        }
                        queue(hit.first, hit.second, KEY_DOWN_MS, control)
                        queue(0, 0, CHAR_GAP_MS, control)
                        prevAsciiKey = hit.second
                    } else {
                        // 与固件保持一致：跳过未映射的 ASCII 控制字符，不误触发 Alt+小键盘
                        prevAsciiKey = 0
                    }
                } else {
                    prevAsciiKey = 0
                    typeUnicodeLocked(cp, control)
                }
                sent++
                control?.onProgress?.invoke(sent, cps.size)
                if (sent % CHUNK_SIZE == 0) delay(scaled(CHUNK_FLUSH_MS.toInt()))
            }
        } catch (e: HidSendInterruptedException) {
            releaseAll()
            onSendInterrupted?.invoke(sent)
            throw IllegalStateException("输出中断：电脑连接可能已断开（已输入 $sent 字）", e)
        } catch (e: CancellationException) {
            releaseAll()
            throw e
        }
        releaseAll()
    }

    /** 发送全释放报告（尽力而为），清空目标端可能残留的按键/修饰键状态 */
    fun releaseAll() {
        try {
            send(ByteArray(8))
        } catch (e: Exception) {
            // 忽略：尽力而为
        }
    }

    /** 按一个键（可带修饰键） */
    suspend fun pressKey(key: Int, modifiers: Int = 0) = mutex.withLock {
        try {
            queue(modifiers, key, KEY_DOWN_MS, null)
            queue(0, 0, KEY_UP_MS, null)
        } catch (e: HidSendInterruptedException) {
            // 发送失败（连接断开等）：忽略单键操作
        }
    }

    /** 医院 GBK 码表缺失的高频临床上下标与项目符号安全降级，与固件 protocol_core.c 24 项严格对齐 */
    internal fun gbkClinicalFallback(cp: Int): Int? = when (cp) {
        0x2080 -> '0'.code
        0x2081 -> '1'.code
        0x2082 -> '2'.code // ₂ (SpO₂ / CO₂)
        0x2083 -> '3'.code // ₃ (HCO₃⁻)
        0x2084 -> '4'.code
        0x2085 -> '5'.code
        0x2086 -> '6'.code
        0x2087 -> '7'.code
        0x2088 -> '8'.code
        0x2089 -> '9'.code
        0x2070 -> '0'.code // ⁰
        0x00B9 -> '1'.code
        0x00B2 -> '2'.code // ² (kg/m²)
        0x00B3 -> '3'.code // ³ (cm³)
        0x2074 -> '4'.code
        0x2075 -> '5'.code
        0x2076 -> '6'.code
        0x2077 -> '7'.code
        0x2078 -> '8'.code
        0x2079 -> '9'.code
        0x207A -> '+'.code // ⁺ (K⁺ / Na⁺)
        0x207B -> '-'.code // ⁻ (Cl⁻ / HCO₃⁻)
        0x2022 -> 0x00B7   // • -> ·
        0x00A0 -> ' '.code
        else -> null
    }

    private suspend fun ensureNumLockOnLocked(control: TextOutputControl?) {
        // 主机回报 NumLock 关闭时，单次连接周期内最多尝试切换一次并等待 LED 更新；未确认则锁存退避，避免每字阻塞 800ms
        if (ledKnown && !numLock && !numLockToggleFailed) {
            queue(0, HidKeys.KEY_NUM_LOCK, KEY_DOWN_MS, control)
            queue(0, 0, KEY_UP_MS, control)
            val deadline = SystemClock.elapsedRealtime() + 800L
            while (!numLock && SystemClock.elapsedRealtime() < deadline) {
                control?.checkpoint()
                delay(20)
            }
            if (!numLock) {
                numLockToggleFailed = true
            }
        }
        if (ledKnown && !numLock && !gbkNumLockWarned) {
            gbkNumLockWarned = true
            onGbkNumLockWarning?.invoke()
        }
    }

    /** 汉字 Alt 组合刚结束紧跟普通 ASCII/Enter 时，补足清空缓冲防浏览器误判为 Alt+键 / Alt+Enter */
    private suspend fun waitAfterAltBeforePlainLocked() {
        if (!lastWasAltCombo) return
        lastWasAltCombo = false
        delay(maxOf(scaled(KEY_UP_MS), 14L))
    }

    /** 发送双键和弦 8 字节报告（modifier=0, key0=hiKey, key1=loKey） */
    private suspend fun queueChord(hiKey: Int, loKey: Int, delayMs: Int, control: TextOutputControl?) {
        if (control?.cancelled == true) throw CancellationException("HID output stopped")
        val report = ByteArray(8)
        report[2] = hiKey.toByte()
        report[3] = loKey.toByte()
        sendReportWithRetry(report, control)
        val waitMs = scaled(delayMs)
        if (waitMs > 0L) delay(waitMs)
    }

    /** 跨平台纯键盘钩子 V3 协议：F19 + 2-Key 16x16 零序双键和弦(Body + CRC16-BE) + F20（全程无修饰键，兼容蓝牙安全底线） */
    private suspend fun typeHookV3FrameLocked(body: ByteArray, control: TextOutputControl?) {
        if (body.isEmpty()) return
        waitAfterAltBeforePlainLocked()
        val wire = HookCodecV3.wrapFrameWithCrc(body)
        var f19Sent = false
        var f20Sent = false
        try {
            queue(0, HidKeys.KEY_F19, KEY_DOWN_MS, control)
            f19Sent = true
            queue(0, 0, KEY_UP_MS, control)
            var prevHi = 0
            var prevLo = 0
            for (rawByte in wire) {
                control?.checkpoint()
                val b = rawByte.toInt() and 0xFF
                val hiKey = HookCodecV3.hiNibbleToKey((b ushr 4) and 0x0F)
                val loKey = HookCodecV3.loNibbleToKey(b and 0x0F)
                if (hiKey == 0 || loKey == 0) continue
                if (prevHi != 0 && (hiKey == prevHi || loKey == prevLo)) {
                    queue(0, 0, KEY_UP_MS, control)
                }
                queueChord(hiKey, loKey, KEY_DOWN_MS, control)
                prevHi = hiKey
                prevLo = loKey
            }
            if (prevHi != 0) {
                queue(0, 0, KEY_UP_MS, control)
            }
            control?.checkpoint()
            queue(0, HidKeys.KEY_F20, KEY_DOWN_MS, control)
            f20Sent = true
            queue(0, 0, KEY_UP_MS, control)
            delay(6L)
        } finally {
            // 急停或异常中断时在 NonCancellable 下分步清键并补发收尾 F20（留 10ms 间隔防蓝牙 L2CAP 丢包）
            if (f19Sent && !f20Sent) {
                withContext(NonCancellable) {
                    releaseAll()
                    delay(10L)
                    runCatching {
                        val press = ByteArray(8).apply { this[2] = HidKeys.KEY_F20.toByte() }
                        send(press)
                    }
                    delay(10L)
                    releaseAll()
                }
            }
        }
    }

    /** GBK 滚键输入单数字位：相邻不同数字单帧直切，同数字连击先释放再按，报告数由 12 降至 ~7.4 */
    private suspend fun altHoldKeyLocked(key: Int, prevKey: Int, isLast: Boolean, control: TextOutputControl?): Int {
        if (prevKey == key) {
            queue(HidKeys.MOD_LEFTALT, 0, KEY_UP_MS, control)
            delay(2L)
        }
        queue(HidKeys.MOD_LEFTALT, key, KEY_DOWN_MS, control)
        if (isLast) {
            queue(HidKeys.MOD_LEFTALT, 0, KEY_UP_MS, control)
        }
        return key
    }

    private suspend fun typeUnicodeLocked(cp: Int, control: TextOutputControl?) {
        when (sanitizeMode(unicodeMode)) {
            MODE_HOOK -> {
                val u8 = String(Character.toChars(cp)).toByteArray(Charsets.UTF_8)
                typeHookV3FrameLocked(u8, control)
            }
            else -> { // MODE_GBK：Alt + 小键盘 GBK 十进制机内码（不同位数字滚键）
                val gbk = gbkValue(cp)
                val digits = if (gbk != null) gbk.toString() else "0$cp"
                ensureNumLockOnLocked(control)
                queue(HidKeys.MOD_LEFTALT, 0, KEY_UP_MS, control)
                var prevKey = 0
                for (i in digits.indices) {
                    val ch = digits[i]
                    prevKey = altHoldKeyLocked(HidKeys.KP_DIGITS[ch - '0'], prevKey, i == digits.lastIndex, control)
                }
                delay(scaled(ALT_PRE_MS))
                queue(0, 0, ALT_FINAL_MS, control)
                lastWasAltCombo = true
            }
        }
    }

    /** GBK(CP936) 机内码：(lead<<8)|trail；无法映射返回 null（回退 "0"+码点） */
    private fun gbkValue(cp: Int): Int? {
        if (cp < 0 || cp > 0x10FFFF) return null
        val bytes = try {
            gbkEncoder.reset()
            val buf = gbkEncoder.encode(CharBuffer.wrap(String(Character.toChars(cp))))
            val arr = ByteArray(buf.remaining())
            buf.get(arr)
            arr
        } catch (e: CharacterCodingException) {
            return null
        }
        return when (bytes.size) {
            2 -> ((bytes[0].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
            1 -> bytes[0].toInt() and 0xFF
            else -> null
        }
    }

    /** ASCII 字符 -> (修饰键, keycode)；与固件 ascii_to_hid 一致，考虑 CapsLock */
    private fun asciiToHid(ch: Char): Pair<Int, Int>? {
        var modifier = 0
        var key = 0
        when {
            ch in 'a'..'z' -> {
                key = HidKeys.KEY_A + (ch - 'a')
                if (capsLock) modifier = HidKeys.MOD_LEFTSHIFT
            }
            ch in 'A'..'Z' -> {
                key = HidKeys.KEY_A + (ch - 'A')
                if (!capsLock) modifier = HidKeys.MOD_LEFTSHIFT
            }
            ch in '1'..'9' -> key = HidKeys.KEY_1 + (ch - '1')
            else -> when (ch) {
                '0' -> key = HidKeys.KEY_0
                ' ' -> key = HidKeys.KEY_SPACE
                '-' -> key = HidKeys.KEY_MINUS
                '=' -> key = HidKeys.KEY_EQUAL
                '[' -> key = HidKeys.KEY_LBRACKET
                ']' -> key = HidKeys.KEY_RBRACKET
                '\\' -> key = HidKeys.KEY_BACKSLASH
                ';' -> key = HidKeys.KEY_SEMICOLON
                '\'' -> key = HidKeys.KEY_APOSTROPHE
                '`' -> key = HidKeys.KEY_GRAVE
                ',' -> key = HidKeys.KEY_COMMA
                '.' -> key = HidKeys.KEY_PERIOD
                '/' -> key = HidKeys.KEY_SLASH
                '\t' -> key = HidKeys.KEY_TAB
                '\b' -> key = HidKeys.KEY_BACKSPACE
                '!' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 }
                '@' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 1 }
                '#' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 2 }
                '$' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 3 }
                '%' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 4 }
                '^' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 5 }
                '&' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 6 }
                '*' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 7 }
                '(' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_1 + 8 }
                ')' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_0 }
                '_' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_MINUS }
                '+' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_EQUAL }
                '{' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_LBRACKET }
                '}' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_RBRACKET }
                '|' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_BACKSLASH }
                ':' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_SEMICOLON }
                '"' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_APOSTROPHE }
                '~' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_GRAVE }
                '<' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_COMMA }
                '>' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_PERIOD }
                '?' -> { modifier = HidKeys.MOD_LEFTSHIFT; key = HidKeys.KEY_SLASH }
                else -> return null
            }
        }
        return Pair(modifier, key)
    }

    /** 发送一份 8 字节报告并等待（速度缩放）；每次发送前严格检查急停标志，避免残留 Alt 序列继续输出 */
    private suspend fun queue(modifier: Int, key: Int, delayMs: Int, control: TextOutputControl?) {
        if (control?.cancelled == true) throw CancellationException("HID output stopped")
        val report = ByteArray(8)
        report[0] = modifier.toByte()
        report[2] = key.toByte()
        sendReportWithRetry(report, control)
        val waitMs = scaled(delayMs)
        if (waitMs > 0L) delay(waitMs)
    }

    private suspend fun sendReportWithRetry(report: ByteArray, control: TextOutputControl?) {
        var attempts = 0
        while (true) {
            if (control?.cancelled == true) throw CancellationException("HID output stopped")
            if (send(report)) return
            attempts++
            if (attempts >= SEND_MAX_RETRIES) throw HidSendInterruptedException()
            delay(SEND_RETRY_WAIT_MS)
        }
    }

    private fun scaled(ms: Int): Long {
        if (ms <= 0) return 0L
        val idx = speedLevel.coerceIn(1, 10) - 1
        val v = ms.toLong() * SPEED_SCALES[idx] / 1000L
        val minimum = when (speedLevel.coerceIn(1, 10)) {
            9 -> LEVEL_9_MIN_DELAY_MS
            10 -> LEVEL_10_MIN_DELAY_MS
            else -> STABLE_MIN_DELAY_MS
        }
        return if (v < minimum) minimum else v
    }

    /** 发送彻底失败（连接中断）时抛出，用于终止长文本输入 */
    private class HidSendInterruptedException : Exception()
}
