package com.hidble.phonekeyboard.ui.liquid.foundation

import com.hidble.phonekeyboard.TypingEngine
import kotlin.math.ceil

data class DeliveryEstimate(
    val badgeText: String,
    val primaryButtonLabel: String,
    val isInstantPaste: Boolean
)

/**
 * 纯 Kotlin 发送通道与预计耗时估算器：
 * 结合当前是否命中电脑剪贴板助手 0.2s 瞬发粘贴、编码模式（GBK / 钩子翻译）与速度档位，
 * 在用户点击「发送」前即时预览本次输出方式与粗略耗时，避免长文纯键盘误判等待。
 */
object DeliveryEstimator {

    // 基于 ESP32-S3-Zero 1000Hz 实测各速度档典型有效吞吐（字/秒，按中英混排临床文本保守估算）
    private val GBK_CHARS_PER_SEC = floatArrayOf(
        5f,   // 1 档
        7f,   // 2 档
        9f,   // 3 档
        12f,  // 4 档
        16f,  // 5 档
        22f,  // 6 档
        30f,  // 7 档
        42f,  // 8 档
        54f,  // 9 档
        65f   // 10 档
    )

    private val HOOK_CHARS_PER_SEC = floatArrayOf(
        6f,   // 1 档
        9f,   // 2 档
        12f,  // 3 档
        16f,  // 4 档
        22f,  // 5 档
        32f,  // 6 档
        45f,  // 7 档
        65f,  // 8 档
        85f,  // 9 档
        105f  // 10 档
    )

    fun estimate(
        charCount: Int,
        pcPasteActive: Boolean,
        unicodeMode: Int,
        speedLevel: Int
    ): DeliveryEstimate {
        if (charCount <= 0) {
            return DeliveryEstimate(
                badgeText = if (pcPasteActive) "瞬发就绪" else "",
                primaryButtonLabel = if (pcPasteActive) "瞬发到电脑" else "发送到电脑",
                isInstantPaste = pcPasteActive
            )
        }
        if (pcPasteActive) {
            return DeliveryEstimate(
                badgeText = "瞬发 ~0.2s",
                primaryButtonLabel = "瞬发到电脑",
                isInstantPaste = true
            )
        }
        val idx = (speedLevel.coerceIn(1, 10) - 1)
        val isHook = TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK
        val cps = if (isHook) HOOK_CHARS_PER_SEC[idx] else GBK_CHARS_PER_SEC[idx]
        val sec = ceil(charCount / cps).toInt().coerceAtLeast(1)
        val modeTag = if (isHook) "钩子" else "GBK"
        val timeText = if (sec < 60) {
            "~${sec}s"
        } else {
            val m = sec / 60
            val s = sec % 60
            if (s == 0) "~${m}分" else "~${m}分${s}秒"
        }
        return DeliveryEstimate(
            badgeText = "$modeTag $timeText",
            primaryButtonLabel = "发送到电脑",
            isInstantPaste = false
        )
    }
}
