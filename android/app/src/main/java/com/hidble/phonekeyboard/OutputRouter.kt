package com.hidble.phonekeyboard

import android.bluetooth.BluetoothDevice
import android.content.Context

/**
 * 统一输出路由：收敛手机直连 HID 与 ESP32-S3-Zero 桥接板的连接判定、快捷按键与参数下发。
 */
object OutputRouter {
    private const val PREFS_NAME = "hidble_prefs"
    private const val KEY_SPEED_LEVEL = "speed_level"
    private const val KEY_UNICODE_MODE = "unicode_mode"

    fun selected(context: Context): TerminalDefinition = TerminalRegistry.selected(context)

    fun isConnected(context: Context, terminal: TerminalDefinition): Boolean =
        if (terminal.id == TerminalRegistry.PHONE_HID) {
            KeyboardRuntime.snapshot().connected
        } else {
            // 只要已连通任意 ESP32 桥接板即视为已连接，避免多来源地址记忆分裂造成误判
            BoardLink.isConnected()
        }

    fun connectBoard(context: Context, terminal: TerminalDefinition, device: BluetoothDevice) {
        TerminalRegistry.saveAddress(context, terminal, device)
        BoardLink.get(context).connect(device)
    }

    /** 统一发送单个快捷微键（同时支持 ESP32 与手机直连蓝牙 HID） */
    fun sendQuickKey(context: Context, keyName: String): Boolean {
        val terminal = selected(context)
        return when {
            terminal.isBoard && BoardLink.isConnected() -> {
                BoardLink.sendKey(keyName)
                true
            }
            !terminal.isBoard && KeyboardRuntime.snapshot().connected -> {
                KeyboardRuntime.sendQuickKey(keyName)
            }
            BoardLink.isConnected() -> {
                BoardLink.sendKey(keyName)
                true
            }
            KeyboardRuntime.snapshot().connected -> {
                KeyboardRuntime.sendQuickKey(keyName)
            }
            else -> false
        }
    }

    /** 统一发送组合快捷键（同时支持 ESP32 与手机直连蓝牙 HID） */
    fun sendQuickMod(context: Context, combo: String): Boolean {
        val terminal = selected(context)
        return when {
            terminal.isBoard && BoardLink.isConnected() -> {
                BoardLink.sendMod(combo)
                true
            }
            !terminal.isBoard && KeyboardRuntime.snapshot().connected -> {
                KeyboardRuntime.sendQuickMod(combo)
            }
            BoardLink.isConnected() -> {
                BoardLink.sendMod(combo)
                true
            }
            KeyboardRuntime.snapshot().connected -> {
                KeyboardRuntime.sendQuickMod(combo)
            }
            else -> false
        }
    }

    fun applySettingsToBoard(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val speed = prefs.getInt(KEY_SPEED_LEVEL, 5).coerceIn(1, 10)
        val mode = TypingEngine.sanitizeMode(prefs.getInt(KEY_UNICODE_MODE, TypingEngine.MODE_GBK))
        val asciiAlt = PcClipboardStore.isAsciiAltEnabled(context)
        val macHex = PcClipboardStore.isMacHexEnabled(context)
        val keyRolling = PcClipboardStore.isKeyRollingEnabled(context)
        KeyboardRuntime.hidProtocol()?.setSpeed(speed)
        KeyboardRuntime.hidProtocol()?.setUnicodeMode(mode)
        KeyboardRuntime.hidProtocol()?.setMacHexEnabled(macHex)
        BoardLink.syncAllSettings(
            speedLevel = speed,
            unicodeMode = mode,
            asciiAltEnabled = asciiAlt,
            macHexEnabled = macHex,
            keyRollingEnabled = keyRolling
        )
    }
}
