package com.hidble.phonekeyboard

/**
 * 手机直连蓝牙 HID 协议轻量封装（委托给 TypingEngine）。
 */
class HidProtocol(private val engine: TypingEngine) {

    /** 由 HID 输出报告（LED）更新键盘状态（NumLock / CapsLock） */
    fun onLedReport(led: Int) {
        engine.onLedReport(led)
    }

    /** 输入文本 */
    suspend fun typeText(text: String) {
        engine.typeText(text)
    }

    /** 按下单个协议键名（如 ENTER / BACKSPACE / TAB） */
    suspend fun pressKeyByName(keyName: String): Boolean {
        val code = HidKeys.specialKeyCode(keyName.trim()) ?: return false
        engine.pressKey(code)
        return true
    }

    /** 按下协议组合键（如 CTRL+Z / GUI+A） */
    suspend fun pressComboString(combo: String): Boolean {
        val parts = combo.split('+').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return false
        var modMask = 0
        for (i in 0 until parts.lastIndex) {
            modMask = modMask or (HidKeys.modifierMask(parts[i]) ?: 0)
        }
        val keyCode = HidKeys.specialKeyCode(parts.last()) ?: return false
        engine.pressKey(keyCode, modMask)
        return true
    }

    /** 设置中文/Unicode 输入模式（与固件 UMOD 一致） */
    fun setUnicodeMode(mode: Int) {
        engine.unicodeMode = TypingEngine.sanitizeMode(mode)
    }

    /** 设置十六进制模式是否按 macOS Option+4位HEX 发送（与固件 MAC_HEX 一致） */
    fun setMacHexEnabled(enabled: Boolean) {
        engine.macHexEnabled = enabled
    }

    /** 设置输入速度 1=最慢 .. 10=最快（默认 5） */
    fun setSpeed(level: Int) {
        engine.speedLevel = level
    }

    /** 发送全释放报告，清空目标端可能残留的按键/修饰键状态 */
    fun releaseAll() {
        engine.releaseAll()
    }
}
