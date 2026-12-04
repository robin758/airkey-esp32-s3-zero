package com.hidble.phonekeyboard

import android.bluetooth.BluetoothDevice
import android.content.Context

data class TerminalDefinition(
    val id: String,
    val displayName: String,
    val description: String,
    val protocol: String,
    val isBoard: Boolean
)

/**
 * 输出终端定义与当前选中状态管理（收敛为手机直连 HID 与 ESP32-S3-Zero 桥接板两类）。
 */
object TerminalRegistry {
    const val PHONE_HID = "phone_hid"
    const val ESP32_S3 = "esp32_s3"

    private const val PREFS_NAME = "hidble_prefs"
    private const val KEY_SELECTED_TERMINAL = "selected_output_terminal"

    val all = listOf(
        TerminalDefinition(
            id = PHONE_HID,
            displayName = "手机蓝牙 HID",
            description = "手机直接注册为标准蓝牙键盘，无需外接开发板",
            protocol = "BluetoothHidDevice",
            isBoard = false
        ),
        TerminalDefinition(
            id = ESP32_S3,
            displayName = "ESP32-S3-Zero",
            description = "ESP32-S3-Zero 桥接终端，BLE 接收数据并通过原生 USB HID 输出",
            protocol = "BLE 1234/1235/1236/1237 → USB HID",
            isBoard = true
        )
    )

    fun byId(id: String?): TerminalDefinition = when (id) {
        PHONE_HID -> all[0]
        ESP32_S3, "pico_w", "yd_esp32_s3", "esp32_legacy" -> all[1]
        else -> all[0]
    }

    fun selected(context: Context): TerminalDefinition = byId(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED_TERMINAL, PHONE_HID)
    )

    fun select(context: Context, terminal: TerminalDefinition) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_TERMINAL, terminal.id)
            .apply()
    }

    fun address(context: Context, terminal: TerminalDefinition): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(addressKey(terminal.id), null)

    fun saveAddress(context: Context, terminal: TerminalDefinition, device: BluetoothDevice) {
        saveAddressString(context, terminal, device.address)
    }

    fun saveAddressString(context: Context, terminal: TerminalDefinition, address: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(addressKey(terminal.id), address)
            .apply()
    }

    private fun addressKey(id: String) = "terminal_board_address_$id"
}
