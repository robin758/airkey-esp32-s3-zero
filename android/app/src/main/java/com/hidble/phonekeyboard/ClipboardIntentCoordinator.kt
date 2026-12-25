package com.hidble.phonekeyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.hidble.phonekeyboard.ui.expressive.StatusBannerState
import com.hidble.phonekeyboard.ui.expressive.StatusTone
import org.json.JSONArray
import java.util.Locale

/**
 * 封装系统剪贴板读写、外部分享/后台通知 Intent 路由、常用短语持久化、直连蓝牙宿主机 OS 推断与默认状态条计算。
 */
internal object ClipboardIntentCoordinator {

    private val MAC_WORD_REGEX = Regex("\\bmac\\b")

    fun detectPhoneHidHostOs(deviceName: String?): String? {
        val name = deviceName?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            name.contains("macbook") ||
                name.contains("imac") ||
                name.contains("mac mini") ||
                name.contains("mac studio") ||
                name.contains("mac pro") ||
                name.contains("macos") ||
                name.contains("mac-") ||
                MAC_WORD_REGEX.containsMatchIn(name) -> "MAC"
            name.contains("windows") ||
                name.contains("desktop-") ||
                name.contains("laptop-") ||
                name.contains("win10") ||
                name.contains("win11") ||
                name.contains("surface") ||
                name.contains("thinkpad") -> "WIN"
            else -> null
        }
    }

    fun computeDefaultBanner(
        board: BoardLinkSnapshot,
        phoneHidConnected: Boolean,
        instantPasteEnabled: Boolean,
        receiveEnabled: Boolean,
        silentReconnecting: Boolean
    ): StatusBannerState = when {
        board.connected && board.usbMounted == false ->
            StatusBannerState("手机已连开发板，但开发板 USB 尚未插入电脑", StatusTone.WARN)
        board.connected && board.pcPasteReady && instantPasteEnabled -> {
            val osLabel = when (board.pcHelperOs) {
                "MAC" -> "macOS"
                "WIN" -> "Windows"
                else -> "PC"
            }
            StatusBannerState("双链路正常 · $osLabel 瞬发粘贴就绪（点击即整段秒出）", StatusTone.SUCCESS)
        }
        board.connected && board.clipboardSubscribed ->
            StatusBannerState("双链路正常（手机↔板子↔电脑）· 双向剪贴板就绪", StatusTone.NORMAL)
        board.connected && board.hasClipboardChar && !receiveEnabled ->
            StatusBannerState("双链路正常（纯单向）· 双向接收已在设置中关闭", StatusTone.NORMAL)
        board.connected ->
            StatusBannerState("已连接 ESP32-S3-Zero · 可随时发送文字至电脑", StatusTone.NORMAL)
        phoneHidConnected ->
            StatusBannerState("已直连电脑蓝牙，可以发送文字", StatusTone.NORMAL)
        silentReconnecting ->
            StatusBannerState("正在后台静默重连上次记住的 ESP32-S3-Zero…", StatusTone.ACCENT)
        else ->
            StatusBannerState("点击左上角状态药丸扫描并连接 ESP32-S3-Zero", StatusTone.NORMAL)
    }

    fun copyPlainText(
        context: Context,
        text: String,
        label: String,
        onToast: (String, Boolean) -> Unit
    ) {
        if (text.isBlank()) {
            onToast("「$label」暂无文字可复制", false)
            return
        }
        val ok = PcClipboardStore.copyToSystemClipboard(context, text)
        onToast(if (ok) "已复制「$label」（${text.length} 字）" else "写入剪贴板失败", false)
    }

    fun copyItemToClipboard(
        context: Context,
        item: ReceivedClipboardItem,
        onToast: (String, Boolean) -> Unit
    ) {
        if (item.isImage) {
            val ok = ClipboardImageHelper.copyImageToClipboard(context, item)
            onToast(
                if (ok) "已复制图片到手机剪贴板（支持微信/输入法直接粘贴）" else "图片不存在或复制失败",
                false
            )
            return
        }
        val ok = PcClipboardStore.copyToSystemClipboard(context, item.text)
        onToast(if (ok) "已复制到手机剪贴板（${item.text.length} 字）" else "写入剪贴板失败", false)
    }

    fun readSystemClipboardText(
        context: Context,
        toastIfEmpty: Boolean,
        onToast: (String, Boolean) -> Unit
    ): String {
        val text = runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = cm?.primaryClip
            clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        }.getOrDefault("")
        if (text.isBlank() && toastIfEmpty) {
            onToast("手机剪贴板为空", false)
        }
        return text
    }

    fun loadPhrases(prefs: SharedPreferences, key: String): List<String> = runCatching {
        val arr = JSONArray(prefs.getString(key, "[]"))
        buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }.getOrDefault(emptyList())

    fun savePhrases(prefs: SharedPreferences, key: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach(arr::put)
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun handleIncomingSharedTextIntent(
        intent: Intent?,
        onSharedText: (String) -> Unit
    ) {
        if (intent == null) return
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return
        if (intent.action != Intent.ACTION_SEND) return
        val mime = intent.type.orEmpty()
        if (!mime.startsWith("text/", ignoreCase = true)) return
        val shared = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        intent.removeExtra(Intent.EXTRA_TEXT)
        intent.action = Intent.ACTION_MAIN
        if (shared.isNotBlank()) {
            onSharedText(shared)
        }
    }

    fun handleIncomingClipboardIntent(
        context: Context,
        intent: Intent?,
        onToast: (String, Boolean) -> Unit,
        onSyncStore: () -> Unit,
        onOpenImageItem: (ReceivedClipboardItem) -> Unit = {}
    ) {
        if (intent == null) return
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return
        val clipId = intent.getLongExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_ID, -1L)
        val nonce = intent.getStringExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_NONCE)
        if (clipId > 0L) {
            intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_ID)
        }
        if (nonce != null) {
            intent.removeExtra(PcClipboardStore.EXTRA_COPY_CLIPBOARD_NONCE)
        }
        if (clipId <= 0L || !PcClipboardStore.isValidNotificationNonce(context, nonce)) return
        val item = PcClipboardStore.findById(clipId) ?: return
        if (item.isImage) {
            val ok = ClipboardImageHelper.copyImageToClipboard(context, item)
            onToast(
                if (ok) "已复制图片到手机剪贴板，可在收件箱预览或发给 AI 识图" else "已在收件箱打开收到的图片",
                false
            )
            onSyncStore()
            onOpenImageItem(item)
            return
        }
        val text = item.text
        if (text.isEmpty()) return
        val ok = PcClipboardStore.copyToSystemClipboard(context, text)
        onToast(
            if (ok) "已复制到手机剪贴板（${text.length} 字）" else "写入剪贴板失败，请在收件箱点复制",
            false
        )
        onSyncStore()
    }
}
