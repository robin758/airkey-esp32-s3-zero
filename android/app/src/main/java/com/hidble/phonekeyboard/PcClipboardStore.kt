package com.hidble.phonekeyboard

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class ReceivedClipboardItem(
    val id: Long,
    val text: String,
    val timestampMs: Long,
    val byteCount: Int
)

/**
 * 全局「电脑 -> 手机」剪贴板接收与状态中心。
 *
 * 加固项：
 *  - BLE 0x1237 重组严格校验 totalChunks 上限（<= min(totalLen, 2048)）与累计字节上限（<= 32KB）防内存耗尽；
 *  - 剪贴板历史迁出 hidble_prefs.xml 到独立 AtomicFile JSON，后台单线程异步落盘不阻塞主线程；
 *  - 后台通知 Intent 仅传 item.id（不再跨进程传完整病历正文）并设置 VISIBILITY_PRIVATE 防锁屏泄露。
 */
object PcClipboardStore {

    private const val TAG = "PcClipboardStore"
    private const val PREFS_NAME = "hidble_prefs"
    private const val LEGACY_KEY_HISTORY = "pc_clipboard_history"
    private const val HISTORY_FILE_NAME = "airkey_clipboard_history_v1.json"
    private const val KEY_RECEIVE_ENABLED = "pc_clip_receive_enabled"
    private const val KEY_AUTO_COPY_ENABLED = "pc_clip_auto_copy_enabled"
    private const val KEY_HIDE_NOTIF_PREVIEW = "pc_clip_hide_notif_preview"
    private const val KEY_INSTANT_PASTE_ENABLED = "pc_instant_paste_enabled"
    private const val KEY_ASCII_ALT_ENABLED = "gbk_ascii_alt_enabled"
    private const val KEY_AUTO_SWITCH_ENCODING = "pc_auto_switch_encoding_enabled"
    private const val KEY_WIN_PREFERRED_UNICODE_MODE = "win_preferred_unicode_mode"
    private const val KEY_SINGLE_LINE_SAFE = "single_line_safe_enabled"
    private const val KEY_KEY_ROLLING = "key_rolling_enabled"
    private const val KEY_THEME_MODE = "lite_theme_mode" // 0=浅色, 1=深色, 2=跟随系统, 3=暮灰(Dusk), 4=纯黑(OLED)
    private const val KEY_PALETTE_ID = "lite_palette_id"
    private const val KEY_DYNAMIC_COLOR = "lite_dynamic_color"
    private const val KEY_MINIMAL_MODE = "lite_minimal_mode"
    private const val KEY_MINIMAL_DRAFT = "lite_minimal_draft_text"
    private const val KEY_PC_GUIDE_COMPLETED = "pc_setup_guide_completed_v1"
    private const val KEY_PIXEL_PET_ENABLED = "pixel_pet_enabled_v1"
    private const val KEY_PIXEL_PET_MOTION_MODE = "pixel_pet_motion_mode_v1"
    private const val KEY_PIXEL_PET_SKIN_ID = "pixel_pet_skin_id_v1"
    private const val MAX_HISTORY = 20
    private const val MAX_CLIP_BYTES = 32 * 1024
    private const val MAX_CLIP_CHUNKS = 2048

    const val THEME_LIGHT = 0
    const val THEME_DARK = 1
    const val THEME_SYSTEM = 2
    const val THEME_DUSK = 3
    const val THEME_OLED = 4

    const val DEFAULT_PALETTE_ID = "ocean"

    private const val PKT_START: Int = 0xC1
    private const val PKT_DATA: Int = 0xC2

    const val NOTIFICATION_CHANNEL_ID = "airkey_pc_clipboard"
    private const val NOTIFICATION_ID = 4201
    const val EXTRA_COPY_CLIPBOARD_ID = "extra_copy_clipboard_id"
    const val EXTRA_COPY_CLIPBOARD_NONCE = "extra_copy_clipboard_nonce"
    private const val KEY_NOTIF_NONCE = "pc_clip_notif_nonce"
    @Volatile private var cachedNotifNonce: String? = null

    private fun getOrCreateNotifNonce(context: Context): String {
        cachedNotifNonce?.let { return it }
        synchronized(lock) {
            cachedNotifNonce?.let { return it }
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = prefs.getString(KEY_NOTIF_NONCE, null)?.takeIf { it.length >= 16 }
            if (existing != null) {
                cachedNotifNonce = existing
                return existing
            }
            val created = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_NOTIF_NONCE, created).apply()
            cachedNotifNonce = created
            return created
        }
    }

    /** 校验通知携带的安装级私有 nonce，防止外部应用伪造复制 Intent，且进程被杀冷启动后仍有效 */
    fun isValidNotificationNonce(context: Context, nonce: String?): Boolean =
        !nonce.isNullOrEmpty() && nonce == getOrCreateNotifNonce(context)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "airkey-clip-io").apply { isDaemon = false }
    }
    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private val lock = Any()

    private var initialized = false
    private val history = ArrayList<ReceivedClipboardItem>()
    private var lastGeneratedId = 0L

    // 当前正在重组的 BLE 0x1237 消息状态
    private var activeMsgId: Int = -1
    private var expectedTotalLen: Int = 0
    private var expectedCrc16: Int = 0
    private var expectedTotalChunks: Int = 0
    private var receivedChunks: Array<ByteArray?>? = null
    private var receivedChunkCount: Int = 0
    private var receivedByteCount: Int = 0
    private var lastAssemblerError: String? = null

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            if (initialized) return
            initialized = true
            loadHistoryLocked(appContext)
        }
        ensureNotificationChannel(appContext)
    }

    fun addListener(listener: () -> Unit) {
        listeners.addIfAbsent(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun latest(): ReceivedClipboardItem? = synchronized(lock) { history.firstOrNull() }

    fun allItems(): List<ReceivedClipboardItem> = synchronized(lock) { history.toList() }

    fun findById(id: Long): ReceivedClipboardItem? = synchronized(lock) {
        history.firstOrNull { it.id == id }
    }

    fun lastError(): String? = synchronized(lock) { lastAssemblerError }

    fun isReceiveEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_RECEIVE_ENABLED, true)

    fun setReceiveEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_RECEIVE_ENABLED, enabled)
            .apply()
        if (!enabled) resetAssembler()
        notifyListeners()
    }

    fun isAutoCopyEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_COPY_ENABLED, true)

    fun setAutoCopyEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_COPY_ENABLED, enabled)
            .apply()
        notifyListeners()
    }

    /** 后台收到电脑剪贴板通知时隐藏正文预览（防诊室桌面旁观者窥屏） */
    fun isNotifPreviewHidden(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HIDE_NOTIF_PREVIEW, false)

    fun setNotifPreviewHidden(context: Context, hidden: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HIDE_NOTIF_PREVIEW, hidden)
            .apply()
        notifyListeners()
    }

    fun isInstantPasteEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_INSTANT_PASTE_ENABLED, true)

    fun setInstantPasteEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INSTANT_PASTE_ENABLED, enabled)
            .apply()
        notifyListeners()
    }

    fun isAsciiAltEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ASCII_ALT_ENABLED, true)

    fun setAsciiAltEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ASCII_ALT_ENABLED, enabled)
            .apply()
        notifyListeners()
    }

    fun isAutoSwitchEncodingEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_SWITCH_ENCODING, true)

    fun setAutoSwitchEncodingEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_SWITCH_ENCODING, enabled)
            .apply()
        notifyListeners()
    }

    /** 记录 Windows 主机偏好的编码（默认 GBK；用户部署 Windows 翻译钩子后自动记为 MODE_HOOK，防重连切回 GBK） */
    fun getWinPreferredUnicodeMode(context: Context): Int =
        TypingEngine.sanitizeMode(
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_WIN_PREFERRED_UNICODE_MODE, TypingEngine.MODE_GBK)
        )

    fun setWinPreferredUnicodeMode(context: Context, mode: Int) {
        val safe = TypingEngine.sanitizeMode(mode)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WIN_PREFERRED_UNICODE_MODE, safe)
            .apply()
        notifyListeners()
    }

    fun isSingleLineSafeEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SINGLE_LINE_SAFE, false)

    fun setSingleLineSafeEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SINGLE_LINE_SAFE, enabled)
            .apply()
        notifyListeners()
    }

    /** 实验性不同位数字滚键开关（默认关闭，仅建议现代 Win/Mac 7–10 档开启） */
    fun isKeyRollingEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_KEY_ROLLING, false)

    fun setKeyRollingEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_KEY_ROLLING, enabled)
            .apply()
        notifyListeners()
    }

    fun getThemeMode(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_THEME_MODE, THEME_LIGHT)

    fun setThemeMode(context: Context, mode: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_THEME_MODE, mode.coerceIn(THEME_LIGHT, THEME_OLED))
            .apply()
        notifyListeners()
    }

    fun getPaletteId(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PALETTE_ID, DEFAULT_PALETTE_ID)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_PALETTE_ID

    fun setPaletteId(context: Context, paletteId: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PALETTE_ID, paletteId)
            .apply()
        notifyListeners()
    }

    fun isDynamicColorEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DYNAMIC_COLOR, false)

    fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DYNAMIC_COLOR, enabled)
            .apply()
        notifyListeners()
    }

    fun isMinimalModeEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_MINIMAL_MODE, true)

    fun setMinimalModeEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MINIMAL_MODE, enabled)
            .apply()
        notifyListeners()
    }

    /** 极简模式单框输入草稿持久化，防后台回收丢稿 */
    fun getMinimalDraft(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MINIMAL_DRAFT, "")
            .orEmpty()

    fun setMinimalDraft(context: Context, text: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MINIMAL_DRAFT, text.take(32_000))
            .apply()
    }

    /** 是否已完成首次使用电脑适配引导（完成后不再自动展示首次轻引导条，但仍可随时从设置手动打开） */
    fun isPcGuideCompleted(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PC_GUIDE_COMPLETED, false)

    fun setPcGuideCompleted(context: Context, completed: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PC_GUIDE_COMPLETED, completed)
            .apply()
        notifyListeners()
    }

    /** 底部像素陪伴宠物开关（默认开启，仅存低频外观偏好） */
    fun isPixelPetEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PIXEL_PET_ENABLED, true)

    fun setPixelPetEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PIXEL_PET_ENABLED, enabled)
            .apply()
        notifyListeners()
    }

    /** 像素宠物行为模式：0 = 漫步互动（默认），1 = 安静停靠 */
    fun getPixelPetMotionMode(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_PIXEL_PET_MOTION_MODE, 0)
            .coerceIn(0, 1)

    fun setPixelPetMotionMode(context: Context, mode: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_PIXEL_PET_MOTION_MODE, mode.coerceIn(0, 1))
            .apply()
        notifyListeners()
    }

    fun getPixelPetSkinId(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PIXEL_PET_SKIN_ID, "shinchan")
            ?.takeIf { it.isNotBlank() }
            ?: "shinchan"

    fun setPixelPetSkinId(context: Context, skinId: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIXEL_PET_SKIN_ID, skinId)
            .apply()
        notifyListeners()
    }

    fun deleteItem(context: Context, id: Long) {
        val appContext = context.applicationContext
        val snapshot = synchronized(lock) {
            history.removeAll { it.id == id }
            history.toList()
        }
        persistHistoryAsync(appContext, snapshot)
        notifyListeners()
    }

    fun clearHistory(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            history.clear()
        }
        persistHistoryAsync(appContext, emptyList())
        notifyListeners()
    }

    fun resetAssembler() {
        synchronized(lock) {
            resetAssemblerLocked()
        }
    }

    /** CRC-16/CCITT-FALSE (poly=0x1021, init=0xFFFF)，与固件/Windows/macOS/WebHID 严格一致 */
    fun crc16Ccitt(data: ByteArray): Int = Crc16Ccitt.compute(data)

    fun onBlePacket(context: Context, packet: ByteArray) {
        if (packet.isEmpty()) return
        val appContext = context.applicationContext
        initialize(appContext)
        if (!isReceiveEnabled(appContext)) return

        val pktType = packet[0].toInt() and 0xFF
        var completedItem: ReceivedClipboardItem? = null
        var snapshotToPersist: List<ReceivedClipboardItem>? = null

        synchronized(lock) {
            when (pktType) {
                PKT_START -> {
                    if (packet.size < 10) {
                        Log.w(TAG, "Ignoring short START packet len=${packet.size}")
                        return
                    }
                    val msgId = packet[1].toInt() and 0xFF
                    val totalLen = (packet[2].toInt() and 0xFF) or ((packet[3].toInt() and 0xFF) shl 8)
                    val crc16 = (packet[4].toInt() and 0xFF) or ((packet[5].toInt() and 0xFF) shl 8)
                    val totalChunks = (packet[6].toInt() and 0xFF) or ((packet[7].toInt() and 0xFF) shl 8)
                    val maxAllowedChunks = minOf(totalLen, MAX_CLIP_CHUNKS)
                    if (totalLen <= 0 || totalLen > MAX_CLIP_BYTES || totalChunks <= 0 || totalChunks > maxAllowedChunks) {
                        lastAssemblerError = "收到非法剪贴板头 (len=$totalLen, chunks=$totalChunks)"
                        Log.w(TAG, lastAssemblerError!!)
                        LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                        resetAssemblerLocked()
                        return
                    }
                    activeMsgId = msgId
                    expectedTotalLen = totalLen
                    expectedCrc16 = crc16
                    expectedTotalChunks = totalChunks
                    receivedChunks = arrayOfNulls(totalChunks)
                    receivedChunkCount = 0
                    receivedByteCount = 0
                    lastAssemblerError = null
                    Log.d(TAG, "Clipboard RX start: msg=$msgId len=$totalLen chunks=$totalChunks crc=0x${crc16.toString(16)}")
                }

                PKT_DATA -> {
                    if (packet.size < 4) return
                    val msgId = packet[1].toInt() and 0xFF
                    val seq = (packet[2].toInt() and 0xFF) or ((packet[3].toInt() and 0xFF) shl 8)
                    val chunks = receivedChunks
                    if (chunks == null || msgId != activeMsgId || seq !in 0 until expectedTotalChunks) {
                        Log.w(TAG, "Ignoring unexpected DATA packet msg=$msgId seq=$seq active=$activeMsgId")
                        return
                    }
                    val payloadLen = packet.size - 4
                    if (chunks[seq] == null) {
                        if (receivedByteCount + payloadLen > MAX_CLIP_BYTES || receivedByteCount + payloadLen > expectedTotalLen) {
                            lastAssemblerError = "剪贴板接收超出声明长度 (${receivedByteCount + payloadLen}/$expectedTotalLen)"
                            Log.e(TAG, lastAssemblerError!!)
                            LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                            resetAssemblerLocked()
                            return
                        }
                        chunks[seq] = packet.copyOfRange(4, packet.size)
                        receivedChunkCount++
                        receivedByteCount += payloadLen
                    }
                    if (receivedChunkCount == expectedTotalChunks) {
                        val out = ByteArrayOutputStream(expectedTotalLen)
                        for (part in chunks) {
                            if (part != null) out.write(part)
                        }
                        val fullBytes = out.toByteArray()
                        val actualCrc = crc16Ccitt(fullBytes)
                        if (fullBytes.size != expectedTotalLen || actualCrc != expectedCrc16) {
                            lastAssemblerError = "剪贴板校验失败 (len=${fullBytes.size}/$expectedTotalLen, crc=0x${actualCrc.toString(16)}/0x${expectedCrc16.toString(16)})"
                            Log.e(TAG, lastAssemblerError!!)
                            LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                            resetAssemblerLocked()
                        } else {
                            val decoded = String(fullBytes, Charsets.UTF_8)
                            val now = System.currentTimeMillis()
                            val uniqueId = if (now > lastGeneratedId) now else (lastGeneratedId + 1L)
                            lastGeneratedId = uniqueId
                            val item = ReceivedClipboardItem(
                                id = uniqueId,
                                text = decoded,
                                timestampMs = now,
                                byteCount = fullBytes.size
                            )
                            history.add(0, item)
                            while (history.size > MAX_HISTORY) {
                                history.removeAt(history.lastIndex)
                            }
                            snapshotToPersist = history.toList()
                            lastAssemblerError = null
                            resetAssemblerLocked()
                            completedItem = item
                            Log.i(TAG, "Clipboard RX complete: ${decoded.length} chars (${fullBytes.size} bytes)")
                            LogStore.append(
                                LogChannel.BOARD_PC,
                                LogLevel.OK,
                                "收到电脑剪贴板：${decoded.length} 字 (${fullBytes.size}B，CRC-16 校验通过)"
                            )
                        }
                    }
                    Unit
                }

                else -> Unit
            }
            Unit
        }

        snapshotToPersist?.let { persistHistoryAsync(appContext, it) }
        val item = completedItem ?: return
        notifyListeners()

        mainHandler.post {
            if (InpatientApplication.isAppInForeground()) {
                val autoCopy = isAutoCopyEnabled(appContext)
                val toastText = if (autoCopy) {
                    val copied = copyToSystemClipboard(appContext, item.text)
                    if (copied) {
                        lastAutoCopiedFingerprint = com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper.computeTextFingerprint(item.text)
                        "已收到电脑剪贴板（${item.text.length} 字），已写入手机剪贴板"
                    } else {
                        "已收到电脑剪贴板（${item.text.length} 字），请点击复制"
                    }
                } else {
                    "已收到电脑剪贴板（${item.text.length} 字），已存至收件箱"
                }
                Toast.makeText(appContext, toastText, Toast.LENGTH_SHORT).show()
            } else {
                showBackgroundNotification(appContext, item)
            }
        }
    }

    @Volatile
    var lastAutoCopiedFingerprint: String? = null
        private set

    fun copyToSystemClipboard(context: Context, text: String): Boolean {
        return try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            val clip = ClipData.newPlainText("Airkey PC Clipboard", text).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    description.extras = PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
            }
            cm.setPrimaryClip(clip)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write system clipboard", e)
            false
        }
    }

    private fun showBackgroundNotification(context: Context, item: ReceivedClipboardItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted; item saved to history only")
            return
        }

        ensureNotificationChannel(context)

        // 仅传 item.id + 安装级私有随机 nonce，避免跨进程暴露剪贴板正文或外部应用伪造 Intent 触发复制
        val copyIntent = Intent(context, LiteKeyboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_COPY_CLIPBOARD_ID, item.id)
            putExtra(EXTRA_COPY_CLIPBOARD_NONCE, getOrCreateNotifNonce(context))
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, NOTIFICATION_ID, copyIntent, pendingFlags)

        val hidePreview = isNotifPreviewHidden(context)
        val singleLinePreview = item.text.replace('\n', ' ').trim()
        val preview = if (hidePreview) {
            "已隐藏正文预览（共 ${item.text.length} 字），点击一键复制"
        } else if (singleLinePreview.length > 90) {
            singleLinePreview.substring(0, 90) + "…"
        } else {
            singleLinePreview
        }

        val publicNotif = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_airkey)
            .setContentTitle("收到电脑剪贴板")
            .setContentText("已接收 ${item.text.length} 字，解锁后点击一键复制")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val builder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_airkey)
            .setContentTitle("收到电脑剪贴板（${item.text.length} 字）")
            .setContentText(preview)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(0, "一键复制", pendingIntent)
        if (!hidePreview) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(preview))
        }
        val notification = builder.build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to show clipboard notification", e)
        }
    }

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(NOTIFICATION_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "电脑剪贴板回传",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "当电脑通过 ESP32-S3-Zero 发送剪贴板文本且 App 在后台时弹出通知"
        }
        manager.createNotificationChannel(channel)
    }

    private fun resetAssemblerLocked() {
        activeMsgId = -1
        expectedTotalLen = 0
        expectedCrc16 = 0
        expectedTotalChunks = 0
        receivedChunks = null
        receivedChunkCount = 0
        receivedByteCount = 0
    }

    private fun loadHistoryLocked(context: Context) {
        history.clear()
        val file = File(context.filesDir, HISTORY_FILE_NAME)
        var migratedFromLegacy = false
        // 直接经 AtomicFile.readFully() 读取，保留其内置 .bak 备份自动恢复能力
        val raw: String? = try {
            AtomicFile(file).readFully().toString(Charsets.UTF_8)
        } catch (_: FileNotFoundException) {
            // 一次性从旧版 hidble_prefs 迁移出剪贴板历史；等新文件落盘成功后再清理旧键
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val legacy = prefs.getString(LEGACY_KEY_HISTORY, null)
            if (!legacy.isNullOrBlank()) {
                migratedFromLegacy = true
            }
            legacy
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read clipboard history file", e)
            null
        }
        if (raw.isNullOrBlank()) return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("text", "")
                if (text.isEmpty()) continue
                val id = obj.optLong("id", i.toLong())
                if (id > lastGeneratedId) lastGeneratedId = id
                history.add(
                    ReceivedClipboardItem(
                        id = id,
                        text = text,
                        timestampMs = obj.optLong("ts", 0L),
                        byteCount = obj.optInt("bytes", text.toByteArray(Charsets.UTF_8).size)
                    )
                )
            }
        }
        if (migratedFromLegacy) {
            persistHistoryAsync(context, history.toList(), clearLegacyKeyOnSuccess = true)
        }
    }

    private fun persistHistoryAsync(
        context: Context,
        items: List<ReceivedClipboardItem>,
        clearLegacyKeyOnSuccess: Boolean = false
    ) {
        val appContext = context.applicationContext
        val snapshot = items.take(MAX_HISTORY)
        ioExecutor.execute {
            runCatching {
                val arr = JSONArray()
                snapshot.forEach { item ->
                    arr.put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("ts", item.timestampMs)
                            put("bytes", item.byteCount)
                        }
                    )
                }
                val atomic = AtomicFile(File(appContext.filesDir, HISTORY_FILE_NAME))
                val out = atomic.startWrite()
                try {
                    out.write(arr.toString().toByteArray(Charsets.UTF_8))
                    atomic.finishWrite(out)
                } catch (e: Exception) {
                    atomic.failWrite(out)
                    throw e
                }
                if (clearLegacyKeyOnSuccess) {
                    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .remove(LEGACY_KEY_HISTORY)
                        .apply()
                }
            }.onFailure {
                Log.e(TAG, "Failed to persist clipboard history", it)
            }
        }
    }

    /** 等待后台剪贴板历史异步写盘任务刷完，防止进程退出截断 AtomicFile */
    fun flushSync(timeoutMs: Long = 1500L) {
        runCatching {
            ioExecutor.submit {}.get(timeoutMs, TimeUnit.MILLISECONDS)
        }
    }

    private fun notifyListeners() {
        mainHandler.post {
            listeners.forEach { listener ->
                runCatching { listener() }
            }
        }
    }
}
