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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

data class ReceivedClipboardItem(
    val id: Long,
    val text: String,
    val timestampMs: Long,
    val byteCount: Int,
    val imageFileName: String? = null,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val batchId: String? = null,
    val batchLabel: String? = null
) {
    val isImage: Boolean get() = !imageFileName.isNullOrBlank()
    val hasBatch: Boolean get() = !batchId.isNullOrBlank()
}

/** 当前正在进行的手机端「分包采集」会话状态（跨 Tab / 熄屏持久生效，空袋不落盘不耗号） */
data class ActiveInboxBatch(
    val batchId: String,
    val label: String,
    val dateKey: String,
    val reservedSeq: Int,
    val itemCount: Int = 0,
    val imageCount: Int = 0,
    val textCount: Int = 0,
    val isResumedExisting: Boolean = false
)

data class ClipboardReceiveProgress(
    val receivedBytes: Int,
    val totalWireBytes: Int,
    val compressed: Boolean,
    val isImage: Boolean = false,
    val imagePartIndex: Int = 0,
    val imagePartTotal: Int = 0
)

/**
 * 全局「电脑 -> 手机」剪贴板接收与状态中心（支持 V1 32 KiB 与 V2 128 KiB 压缩 / 384 KiB 明文）。
 *
 * 加固项：
 *  - BLE 0x1237 重组严格校验 24 位长度、totalChunks 上限（<= min(wireLen, 8192)）、解压上限（<= 384 KiB 防 Zip Bomb）与严格 UTF-8 解码；
 *  - 剪贴板历史迁出 hidble_prefs.xml 到独立 AtomicFile JSON，并施加 2 MiB 总字节预算防止历史膨胀；
 *  - 极简模式草稿迁出 SharedPreferences 到独立 AtomicFile，解除 32,000 字截断并避免阻塞 XML 落盘；
 *  - 后台通知 Intent 仅传 item.id（不再跨进程传完整病历正文）并设置 VISIBILITY_PRIVATE 防锁屏泄露。
 */
object PcClipboardStore {

    private const val TAG = "PcClipboardStore"
    private const val PREFS_NAME = "hidble_prefs"
    private const val LEGACY_KEY_HISTORY = "pc_clipboard_history"
    private const val HISTORY_FILE_NAME = "airkey_clipboard_history_v1.json"
    private const val MINIMAL_DRAFT_FILE_NAME = "airkey_minimal_draft_v1.txt"
    private const val MAX_MINIMAL_DRAFT_CHARS = 400_000
    private const val KEY_RECEIVE_ENABLED = "pc_clip_receive_enabled"
    private const val KEY_AUTO_COPY_ENABLED = "pc_clip_auto_copy_enabled"
    private const val KEY_HIDE_NOTIF_PREVIEW = "pc_clip_hide_notif_preview"
    private const val KEY_INSTANT_PASTE_ENABLED = "pc_instant_paste_enabled"
    private const val KEY_ASCII_ALT_ENABLED = "gbk_ascii_alt_enabled"
    private const val KEY_AUTO_SWITCH_ENCODING = "pc_auto_switch_encoding_enabled"
    private const val KEY_WIN_PREFERRED_UNICODE_MODE = "win_preferred_unicode_mode"
    private const val KEY_SINGLE_LINE_SAFE = "single_line_safe_enabled"
    private const val KEY_KEY_ROLLING = "key_rolling_enabled"
    private const val KEY_SPEED_V3_MIGRATED = "speed_v3_max_default_migrated_v1"
    private const val KEY_LEGACY_SPEED_LEVEL = "speed_level"
    private const val KEY_THEME_MODE = "lite_theme_mode" // 0=浅色, 1=深色, 2=跟随系统, 3=暮灰(Dusk), 4=纯黑(OLED)
    private const val KEY_PALETTE_ID = "lite_palette_id"
    private const val KEY_DYNAMIC_COLOR = "lite_dynamic_color"
    private const val KEY_MINIMAL_MODE = "lite_minimal_mode"
    private const val KEY_MINIMAL_DRAFT = "lite_minimal_draft_text"
    private const val KEY_PC_GUIDE_COMPLETED = "pc_setup_guide_completed_v1"
    private const val KEY_PIXEL_PET_ENABLED = "pixel_pet_enabled_v1"
    private const val KEY_PIXEL_PET_MOTION_MODE = "pixel_pet_motion_mode_v1"
    private const val KEY_PIXEL_PET_SKIN_ID = "pixel_pet_skin_id_v1"
    private const val KEY_VISION_AI_CUSTOM_PROMPT = "vision_ai_custom_prompt_v1"
    private const val KEY_INBOX_GRID_COLUMNS = "inbox_grid_columns_v1"
    private const val KEY_INBOX_BATCH_LAST_DATE = "inbox_batch_last_date_v1"
    private const val KEY_INBOX_BATCH_LAST_SEQ = "inbox_batch_last_seq_v1"
    private const val MAX_TEXT_HISTORY_ITEMS = ClipboardCodecV2.MAX_HISTORY_TEXT_ITEMS
    private const val MAX_TEXT_HISTORY_BYTES = ClipboardCodecV2.MAX_HISTORY_TEXT_BYTES
    private const val MAX_CLIP_BYTES = ClipboardCodecV2.V2_MAX_WIRE_BYTES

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
    private var orphanSweepScheduled = false
    private val history = ArrayList<ReceivedClipboardItem>()
    private var lastGeneratedId = 0L
    private var cachedMinimalDraft: String? = null

    private val _receiveProgress = MutableStateFlow<ClipboardReceiveProgress?>(null)
    val receiveProgress: StateFlow<ClipboardReceiveProgress?> = _receiveProgress.asStateFlow()

    private val _activeBatch = MutableStateFlow<ActiveInboxBatch?>(null)
    val activeBatch: StateFlow<ActiveInboxBatch?> = _activeBatch.asStateFlow()

    // 当前正在重组的 BLE 0x1237 消息状态
    private var activeMsgId: Int = -1
    private var expectedTotalLen: Int = 0
    private var expectedCrc16: Int = 0
    private var expectedTotalChunks: Int = 0
    private var activeCompressed: Boolean = false
    private var receivedChunks: Array<ByteArray?>? = null
    private var receivedChunkCount: Int = 0
    private var receivedByteCount: Int = 0
    private var lastAssemblerError: String? = null
    private val imageAssembler = ClipboardImageCodec.ImagePartAssembler()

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

    /** 将本机拍照或相册选取的化验/报告照片存入收件箱图片池，直接接入 AI 识图接力链路（零额外存储/相机权限） */
    fun addLocalImportedImage(
        context: Context,
        jpegBytes: ByteArray,
        width: Int,
        height: Int,
        sourceTag: String = "拍照"
    ): ReceivedClipboardItem? {
        if (jpegBytes.isEmpty()) return null
        val appContext = context.applicationContext
        initialize(appContext)
        var createdItem: ReceivedClipboardItem? = null
        var snapshotToPersist: List<ReceivedClipboardItem>? = null
        var persistGen = 0L

        synchronized(lock) {
            if (!ClipboardImageHelper.hasEnoughStorageForNewImage(appContext)) {
                lastAssemblerError = "手机剩余存储不足 200 MB，请先清理部分旧图后再保存"
                return null
            }
            val now = System.currentTimeMillis()
            val uniqueId = if (now > lastGeneratedId) now else (lastGeneratedId + 1L)
            lastGeneratedId = uniqueId
            val imgName = "img_${uniqueId}.jpg"
            val savedOk = runCatching {
                val dst = File(ClipboardImageHelper.imagesDir(appContext), imgName)
                val af = androidx.core.util.AtomicFile(dst)
                val fos = af.startWrite()
                try {
                    fos.write(jpegBytes)
                    fos.flush()
                    af.finishWrite(fos)
                } catch (t: Throwable) {
                    af.failWrite(fos)
                    throw t
                }
                true
            }.onFailure {
                Log.e(TAG, "Failed to save local imported image", it)
            }.getOrDefault(false)
            if (!savedOk) return null

            val kb = (jpegBytes.size + 512) / 1024
            val item = ReceivedClipboardItem(
                id = uniqueId,
                text = "[$sourceTag ${width}×${height} · ${kb.coerceAtLeast(1)} KB]",
                timestampMs = now,
                byteCount = jpegBytes.size,
                imageFileName = imgName,
                imageWidth = width,
                imageHeight = height
            )
            history.add(0, item)
            val trimmed = ClipboardCodecV2.enforceSplitHistoryBudget(
                items = history,
                maxTextItems = MAX_TEXT_HISTORY_ITEMS,
                maxTextBytes = MAX_TEXT_HISTORY_BYTES
            )
            history.clear()
            history.addAll(trimmed)
            snapshotToPersist = trimmed
            persistGen = ++historyWriteGen
            createdItem = item
        }

        val addedImgName = createdItem?.imageFileName
        snapshotToPersist?.let {
            persistHistoryAsync(
                context = appContext,
                items = it,
                gen = persistGen,
                prewarmImageName = addedImgName
            )
        }
        notifyListeners()
        return createdItem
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

    /** 滚键极速输出开关（默认开启：GBK/零 Shift 离线部署/钩子 V3 均默认满速，极老 HIS 可手动关闭） */
    fun isKeyRollingEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_KEY_ROLLING, true)

    fun setKeyRollingEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_KEY_ROLLING, enabled)
            .apply()
        notifyListeners()
    }

    /** 一次性默认极速迁移：将仍停留在旧出厂默认（8 档 + 滚键关）的老用户平滑升级至 10 档 + 滚键开，尊重手动低速档 */
    fun migrateDefaultSpeedToV3MaxIfNeeded(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SPEED_V3_MIGRATED, false)) return
        val editor = prefs.edit()
        val hasSpeed = prefs.contains(KEY_LEGACY_SPEED_LEVEL)
        val curSpeed = prefs.getInt(KEY_LEGACY_SPEED_LEVEL, TypingEngine.DEFAULT_SPEED_LEVEL)
        val hasRoll = prefs.contains(KEY_KEY_ROLLING)
        val curRoll = prefs.getBoolean(KEY_KEY_ROLLING, true)
        if (!hasSpeed || (curSpeed == 8 && (!hasRoll || !curRoll))) {
            editor.putInt(KEY_LEGACY_SPEED_LEVEL, TypingEngine.DEFAULT_SPEED_LEVEL)
            editor.putBoolean(KEY_KEY_ROLLING, true)
        }
        editor.putBoolean(KEY_SPEED_V3_MIGRATED, true)
        editor.apply()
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

    /** 极简模式单框输入草稿持久化（独立 AtomicFile，支持最高 40 万字并兼容旧 SharedPreferences 一次性迁移） */
    fun getMinimalDraft(context: Context): String {
        val appContext = context.applicationContext
        synchronized(lock) {
            cachedMinimalDraft?.let { return it }
            val file = File(appContext.filesDir, MINIMAL_DRAFT_FILE_NAME)
            val fromFile: String? = try {
                AtomicTextFileIo.readUtf8(file)
            } catch (_: FileNotFoundException) {
                null
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read minimal draft file", e)
                null
            }
            if (fromFile != null) {
                cachedMinimalDraft = fromFile
                return fromFile
            }
            val legacy = appContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_MINIMAL_DRAFT, "")
                .orEmpty()
            cachedMinimalDraft = legacy
            if (legacy.isNotEmpty()) {
                persistMinimalDraftAsync(appContext, legacy, clearLegacyKeyOnSuccess = true)
            }
            return legacy
        }
    }

    private var draftWriteGen = 0L
    private var historyWriteGen = 0L

    fun setMinimalDraft(context: Context, text: String) {
        val appContext = context.applicationContext
        val bounded = if (text.length > MAX_MINIMAL_DRAFT_CHARS) text.take(MAX_MINIMAL_DRAFT_CHARS) else text
        val gen = synchronized(lock) {
            if (cachedMinimalDraft == bounded) return
            cachedMinimalDraft = bounded
            ++draftWriteGen
        }
        persistMinimalDraftAsync(appContext, bounded, clearLegacyKeyOnSuccess = true, gen = gen)
    }

    private fun persistMinimalDraftAsync(
        context: Context,
        draft: String,
        clearLegacyKeyOnSuccess: Boolean,
        gen: Long = synchronized(lock) { ++draftWriteGen }
    ) {
        val appContext = context.applicationContext
        ioExecutor.execute {
            if (gen < synchronized(lock) { draftWriteGen }) return@execute
            runCatching {
                AtomicTextFileIo.writeUtf8(File(appContext.filesDir, MINIMAL_DRAFT_FILE_NAME), draft)
                if (clearLegacyKeyOnSuccess) {
                    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .remove(KEY_MINIMAL_DRAFT)
                        .apply()
                }
            }.onFailure {
                Log.e(TAG, "Failed to persist minimal draft", it)
            }
        }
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

    /** 记忆用户上次在「手机 AI 接力识图」里填写的自定义提示词 */
    fun getVisionAiCustomPrompt(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_VISION_AI_CUSTOM_PROMPT, "")
            .orEmpty()

    fun setVisionAiCustomPrompt(context: Context, prompt: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_VISION_AI_CUSTOM_PROMPT, prompt.take(2000))
            .apply()
    }

    /** 收件箱照片网格列数偏好（3 列或 4 列，默认 3 列） */
    fun getInboxGridColumns(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_INBOX_GRID_COLUMNS, 3)
            .let { if (it == 4) 4 else 3 }

    fun setInboxGridColumns(context: Context, columns: Int) {
        val safe = if (columns == 4) 4 else 3
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_INBOX_GRID_COLUMNS, safe)
            .apply()
    }

    /** 预测今天下一个顺延分包编号与标签（不消耗计数，用于 UI 展示与新建分组预填） */
    fun peekNextDailyBatch(context: Context, nowMs: Long = System.currentTimeMillis()): Triple<String, Int, String> {
        val appContext = context.applicationContext
        initialize(appContext)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastDate = prefs.getString(KEY_INBOX_BATCH_LAST_DATE, null)
        val lastSeq = prefs.getInt(KEY_INBOX_BATCH_LAST_SEQ, 0)
        val snapshot = synchronized(lock) { history.toList() }
        return InboxGrouping.computeNextDailyBatch(
            items = snapshot,
            persistedDateKey = lastDate,
            persistedSeq = lastSeq,
            nowMs = nowMs
        )
    }

    private fun commitDailyBatchSeq(context: Context, dateKey: String, seq: Int) {
        if (dateKey.isBlank() || seq <= 0) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val curDate = prefs.getString(KEY_INBOX_BATCH_LAST_DATE, null)
        val curSeq = if (curDate == dateKey) prefs.getInt(KEY_INBOX_BATCH_LAST_SEQ, 0) else 0
        if (curDate != dateKey || seq > curSeq) {
            prefs.edit()
                .putString(KEY_INBOX_BATCH_LAST_DATE, dateKey)
                .putInt(KEY_INBOX_BATCH_LAST_SEQ, maxOf(curSeq, seq))
                .apply()
        }
    }

    /** 开启手机端分包采集（自动顺延当日未用编号；若已在采集中则直接返回当前组） */
    fun startBatchCollection(context: Context, nowMs: Long = System.currentTimeMillis()): ActiveInboxBatch {
        val appContext = context.applicationContext
        initialize(appContext)
        synchronized(lock) {
            _activeBatch.value?.let { return it }
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val (todayKey, nextSeq, defaultLabel) = InboxGrouping.computeNextDailyBatch(
                items = history,
                persistedDateKey = prefs.getString(KEY_INBOX_BATCH_LAST_DATE, null),
                persistedSeq = prefs.getInt(KEY_INBOX_BATCH_LAST_SEQ, 0),
                nowMs = nowMs
            )
            val created = ActiveInboxBatch(
                batchId = InboxGrouping.buildBatchId(todayKey, nextSeq, nowMs),
                label = defaultLabel,
                dateKey = todayKey,
                reservedSeq = nextSeq,
                itemCount = 0,
                imageCount = 0,
                textCount = 0,
                isResumedExisting = false
            )
            _activeBatch.value = created
            return created
        }
    }

    private fun isTransferInProgressLocked(): Boolean =
        activeMsgId >= 0 || imageAssembler.hasPendingAssembly()

    /** 切换下一位患者：仅当当前无在途接收且当前组已收到内容（或续收旧组）时推进到新编号，传图中/空袋点击无效 */
    fun advanceToNextBatch(context: Context, nowMs: Long = System.currentTimeMillis()): Pair<ActiveInboxBatch, Boolean> {
        val appContext = context.applicationContext
        initialize(appContext)
        synchronized(lock) {
            val cur = _activeBatch.value
            if (isTransferInProgressLocked()) {
                val fallback = cur ?: startBatchCollection(appContext, nowMs)
                return fallback to false
            }
            if (cur != null && cur.itemCount <= 0 && !cur.isResumedExisting) {
                return cur to false
            }
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val (todayKey, nextSeq, defaultLabel) = InboxGrouping.computeNextDailyBatch(
                items = history,
                persistedDateKey = prefs.getString(KEY_INBOX_BATCH_LAST_DATE, null),
                persistedSeq = prefs.getInt(KEY_INBOX_BATCH_LAST_SEQ, 0),
                nowMs = nowMs
            )
            val next = ActiveInboxBatch(
                batchId = InboxGrouping.buildBatchId(todayKey, nextSeq, nowMs),
                label = defaultLabel,
                dateKey = todayKey,
                reservedSeq = nextSeq,
                itemCount = 0,
                imageCount = 0,
                textCount = 0,
                isResumedExisting = false
            )
            _activeBatch.value = next
            return next to true
        }
    }

    /** 续收进已有分组（给刚漏截的患者补图，不消耗新编号） */
    fun resumeBatchCollection(context: Context, batchId: String, label: String): ActiveInboxBatch {
        val appContext = context.applicationContext
        initialize(appContext)
        val cleanLabel = label.trim().take(32).ifEmpty { "未命名分组" }
        synchronized(lock) {
            var imgCount = 0
            var txtCount = 0
            history.forEach {
                if (it.batchId == batchId) {
                    if (it.isImage) imgCount++ else txtCount++
                }
            }
            val resumed = ActiveInboxBatch(
                batchId = batchId,
                label = cleanLabel,
                dateKey = InboxGrouping.formatDateKey(System.currentTimeMillis()),
                reservedSeq = 0,
                itemCount = imgCount + txtCount,
                imageCount = imgCount,
                textCount = txtCount,
                isResumedExisting = true
            )
            _activeBatch.value = resumed
            return resumed
        }
    }

    /** 结束分包采集（若当前组为 0 条空袋自动丢弃且不耗编号） */
    fun stopBatchCollection() {
        synchronized(lock) {
            _activeBatch.value = null
        }
    }

    /** 重命名分组（同步更新该分组全部历史记录与当前采集条标题） */
    fun renameBatch(context: Context, batchId: String, newLabel: String): Boolean {
        val clean = newLabel.trim().take(32)
        if (clean.isEmpty() || batchId.isBlank()) return false
        val appContext = context.applicationContext
        initialize(appContext)
        var changed = false
        val (snapshot, gen) = synchronized(lock) {
            for (i in history.indices) {
                val it = history[i]
                if (it.batchId == batchId && it.batchLabel != clean) {
                    history[i] = it.copy(batchLabel = clean)
                    changed = true
                }
            }
            val cur = _activeBatch.value
            if (cur != null && cur.batchId == batchId) {
                _activeBatch.value = cur.copy(label = clean)
                changed = true
            }
            if (changed) history.toList() to ++historyWriteGen else null to historyWriteGen
        }
        if (snapshot != null) {
            persistHistoryAsync(appContext, snapshot, gen = gen)
            notifyListeners()
        }
        return changed
    }

    /** 将多选条目移动到指定分组（batchId=null 时移出分组回未分组） */
    fun assignItemsToBatch(
        context: Context,
        ids: Collection<Long>,
        batchId: String?,
        batchLabel: String?,
        commitDateKey: String? = null,
        commitSeq: Int = 0
    ): Int {
        val idSet = ids.toSet()
        if (idSet.isEmpty()) return 0
        val appContext = context.applicationContext
        initialize(appContext)
        val cleanId = batchId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanLabel = if (cleanId != null) {
            batchLabel?.trim()?.take(32)?.ifEmpty { "未命名分组" }
        } else {
            null
        }
        val (moved, snapshot, gen) = synchronized(lock) {
            var count = 0
            for (i in history.indices) {
                val it = history[i]
                if (it.id in idSet) {
                    if (it.batchId != cleanId || it.batchLabel != cleanLabel) {
                        history[i] = it.copy(batchId = cleanId, batchLabel = cleanLabel)
                        count++
                    }
                }
            }
            if (count > 0) {
                refreshActiveBatchLocked()
                Triple(count, history.toList(), ++historyWriteGen)
            } else {
                Triple(0, null, historyWriteGen)
            }
        }
        if (moved > 0 && snapshot != null) {
            if (commitDateKey != null && commitSeq > 0) {
                commitDailyBatchSeq(appContext, commitDateKey, commitSeq)
            }
            persistHistoryAsync(appContext, snapshot, gen = gen)
            notifyListeners()
        }
        return moved
    }

    /** 解散分组（保留全部原图与文字，仅清空该组标签放回未分组） */
    fun dissolveBatch(context: Context, batchId: String): Int {
        if (batchId.isBlank()) return 0
        val appContext = context.applicationContext
        initialize(appContext)
        val (affected, snapshot, gen) = synchronized(lock) {
            var count = 0
            for (i in history.indices) {
                val it = history[i]
                if (it.batchId == batchId) {
                    history[i] = it.copy(batchId = null, batchLabel = null)
                    count++
                }
            }
            if (_activeBatch.value?.batchId == batchId) {
                _activeBatch.value = null
            }
            if (count > 0) {
                Triple(count, history.toList(), ++historyWriteGen)
            } else {
                Triple(0, null, historyWriteGen)
            }
        }
        if (affected > 0 && snapshot != null) {
            persistHistoryAsync(appContext, snapshot, gen = gen)
            notifyListeners()
        }
        return affected
    }

    /** 删除整组及其包含的全部图片与文字 */
    fun deleteBatch(context: Context, batchId: String): Int {
        if (batchId.isBlank()) return 0
        val ids = synchronized(lock) {
            if (_activeBatch.value?.batchId == batchId) {
                _activeBatch.value = null
            }
            history.filter { it.batchId == batchId }.map { it.id }
        }
        return deleteItems(context, ids)
    }

    private fun refreshActiveBatchLocked() {
        val cur = _activeBatch.value ?: return
        var imgCount = 0
        var txtCount = 0
        var latestLabel = cur.label
        history.forEach {
            if (it.batchId == cur.batchId) {
                if (it.isImage) imgCount++ else txtCount++
                it.batchLabel?.takeIf { l -> l.isNotBlank() }?.let { l -> latestLabel = l }
            }
        }
        _activeBatch.value = cur.copy(
            label = latestLabel,
            itemCount = imgCount + txtCount,
            imageCount = imgCount,
            textCount = txtCount
        )
    }

    fun deleteItem(context: Context, id: Long) {
        val appContext = context.applicationContext
        val (removedImgs, snapshot, gen) = synchronized(lock) {
            val imgs = history.filter { it.id == id }.mapNotNull { it.imageFileName }
            history.removeAll { it.id == id }
            refreshActiveBatchLocked()
            Triple(imgs, history.toList(), ++historyWriteGen)
        }
        persistHistoryAsync(appContext, snapshot, gen = gen, deletedImageNames = removedImgs)
        notifyListeners()
    }

    fun deleteItems(context: Context, ids: Collection<Long>): Int {
        val idSet = ids.toSet()
        if (idSet.isEmpty()) return 0
        val appContext = context.applicationContext
        val (removedCount, removedImgs, snapshot, gen) = synchronized(lock) {
            val before = history.size
            val imgs = history.filter { it.id in idSet }.mapNotNull { it.imageFileName }
            history.removeAll { it.id in idSet }
            val removed = before - history.size
            if (removed <= 0) {
                QuadDelete(0, emptyList(), emptyList(), historyWriteGen)
            } else {
                refreshActiveBatchLocked()
                QuadDelete(removed, imgs, history.toList(), ++historyWriteGen)
            }
        }
        if (removedCount > 0) {
            persistHistoryAsync(appContext, snapshot, gen = gen, deletedImageNames = removedImgs)
            notifyListeners()
        }
        return removedCount
    }

    /** 清理指定天数之前的旧图片（保留文字及近 N 天图片，供用户主动释放空间） */
    fun deleteImagesOlderThan(context: Context, days: Int, nowMs: Long = System.currentTimeMillis()): Int {
        val cutoffMs = nowMs - days.coerceAtLeast(1).toLong() * 86_400_000L
        val appContext = context.applicationContext
        val (removedCount, removedImgs, snapshot, gen) = synchronized(lock) {
            val toRemove = history.filter { it.isImage && it.timestampMs in 1L until cutoffMs }
            if (toRemove.isEmpty()) {
                QuadDelete(0, emptyList(), emptyList(), historyWriteGen)
            } else {
                val ids = toRemove.map { it.id }.toSet()
                val imgs = toRemove.mapNotNull { it.imageFileName }
                history.removeAll { it.id in ids }
                refreshActiveBatchLocked()
                QuadDelete(toRemove.size, imgs, history.toList(), ++historyWriteGen)
            }
        }
        if (removedCount > 0) {
            persistHistoryAsync(appContext, snapshot, gen = gen, deletedImageNames = removedImgs)
            notifyListeners()
        }
        return removedCount
    }

    fun clearHistory(context: Context) {
        val appContext = context.applicationContext
        val (removedImgs, gen) = synchronized(lock) {
            val imgs = history.mapNotNull { it.imageFileName }
            history.clear()
            _activeBatch.value = null
            imgs to ++historyWriteGen
        }
        ClipboardImageCache.clearMemory()
        persistHistoryAsync(appContext, emptyList(), gen = gen, deletedImageNames = removedImgs, sweepOrphans = true)
        notifyListeners()
    }

    private data class QuadDelete(
        val count: Int,
        val removedImgs: List<String>,
        val snapshot: List<ReceivedClipboardItem>,
        val gen: Long
    )

    fun resetAssembler() {
        synchronized(lock) {
            resetAssemblerLocked()
            imageAssembler.reset()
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
        var persistGen = 0L
        var batchSeqToCommit: Pair<String, Int>? = null

        synchronized(lock) {
            when (pktType) {
                PKT_START -> {
                    val header = ClipboardCodecV2.parseBleClipStartHeader(packet)
                    if (header == null) {
                        lastAssemblerError = "收到非法剪贴板头 (pktLen=${packet.size})"
                        Log.w(TAG, lastAssemblerError!!)
                        LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                        resetAssemblerLocked()
                        return
                    }
                    activeMsgId = header.msgId
                    expectedTotalLen = header.wireLen
                    expectedCrc16 = header.crc16
                    expectedTotalChunks = header.totalChunks
                    activeCompressed = header.compressed
                    receivedChunks = arrayOfNulls(header.totalChunks)
                    receivedChunkCount = 0
                    receivedByteCount = 0
                    lastAssemblerError = null
                    if (header.totalChunks > 2) {
                        val pendingImg = imageAssembler.pendingPartProgress()
                        _receiveProgress.value = ClipboardReceiveProgress(
                            receivedBytes = 0,
                            totalWireBytes = header.wireLen,
                            compressed = header.compressed,
                            isImage = pendingImg != null,
                            imagePartIndex = pendingImg?.first ?: 0,
                            imagePartTotal = pendingImg?.second ?: 0
                        )
                    } else if (!imageAssembler.hasPendingAssembly()) {
                        _receiveProgress.value = null
                    }
                    Log.d(
                        TAG,
                        "Clipboard RX start: msg=${header.msgId} wireLen=${header.wireLen} " +
                            "chunks=${header.totalChunks} deflate=${header.compressed} crc=0x${header.crc16.toString(16)}"
                    )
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
                        if (expectedTotalChunks > 2 &&
                            (receivedChunkCount == 1 || (receivedChunkCount and 7) == 0 || receivedChunkCount == expectedTotalChunks)
                        ) {
                            val pendingImg = imageAssembler.pendingPartProgress()
                            val chunk0 = chunks[0]
                            val looksLikeImg = pendingImg != null ||
                                (!activeCompressed && chunk0 != null && ClipboardImageCodec.isImageEnvelope(chunk0))
                            val partIdx = pendingImg?.first ?: 0
                            val partTot = pendingImg?.second ?: if (looksLikeImg && chunk0 != null && chunk0.size >= ClipboardImageCodec.HEADER_SIZE) {
                                (chunk0[11].toInt() and 0xFF).coerceIn(1, ClipboardImageCodec.MAX_PARTS)
                            } else 0
                            _receiveProgress.value = ClipboardReceiveProgress(
                                receivedBytes = receivedByteCount,
                                totalWireBytes = expectedTotalLen,
                                compressed = activeCompressed,
                                isImage = looksLikeImg,
                                imagePartIndex = partIdx,
                                imagePartTotal = partTot
                            )
                        }
                    }
                    if (receivedChunkCount == expectedTotalChunks) {
                        val out = ByteArrayOutputStream(expectedTotalLen)
                        for (part in chunks) {
                            if (part != null) out.write(part)
                        }
                        val fullBytes = out.toByteArray()
                        val actualCrc = crc16Ccitt(fullBytes)
                        val isCompressed = activeCompressed
                        if (fullBytes.size != expectedTotalLen || actualCrc != expectedCrc16) {
                            lastAssemblerError = "剪贴板校验失败 (len=${fullBytes.size}/$expectedTotalLen, crc=0x${actualCrc.toString(16)}/0x${expectedCrc16.toString(16)})"
                            Log.e(TAG, lastAssemblerError!!)
                            LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                            resetAssemblerLocked()
                        } else if (!isCompressed && ClipboardImageCodec.isImageEnvelope(fullBytes)) {
                            // 电脑 -> 手机高清图片分卷包（复用现有 128 KiB 双向通道，免重刷固件）
                            val partResult = runCatching { ClipboardImageCodec.parsePart(fullBytes) }
                            if (partResult.isFailure) {
                                lastAssemblerError = partResult.exceptionOrNull()?.message ?: "图片分卷格式异常"
                                Log.e(TAG, lastAssemblerError!!)
                                LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                                imageAssembler.reset()
                                resetAssemblerLocked()
                            } else {
                                val part = partResult.getOrThrow()
                                when (val outcome = imageAssembler.feed(part)) {
                                    is ClipboardImageCodec.AssemblyOutcome.InProgress -> {
                                        lastAssemblerError = null
                                        resetAssemblerLocked(clearProgress = false)
                                        _receiveProgress.value = ClipboardReceiveProgress(
                                            receivedBytes = outcome.receivedBytes,
                                            totalWireBytes = maxOf(
                                                outcome.receivedBytes,
                                                outcome.partTotal * ClipboardImageCodec.DEFAULT_PART_PAYLOAD_BYTES
                                            ),
                                            compressed = false,
                                            isImage = true,
                                            imagePartIndex = outcome.receivedParts,
                                            imagePartTotal = outcome.partTotal
                                        )
                                        LogStore.append(
                                            LogChannel.BOARD_PC,
                                            LogLevel.INFO,
                                            "正在接收电脑高清图片：已完成第 ${outcome.receivedParts}/${outcome.partTotal} 卷（${outcome.width}×${outcome.height}）"
                                        )
                                    }

                                    is ClipboardImageCodec.AssemblyOutcome.Completed -> {
                                        if (!ClipboardImageHelper.hasEnoughStorageForNewImage(appContext)) {
                                            lastAssemblerError = "手机剩余存储不足 200 MB，请先清理部分旧图后再接收"
                                            LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                                            resetAssemblerLocked()
                                        } else {
                                            val now = System.currentTimeMillis()
                                            val uniqueId = if (now > lastGeneratedId) now else (lastGeneratedId + 1L)
                                            lastGeneratedId = uniqueId
                                            val imgName = "img_${uniqueId}.jpg"
                                            val savedOk = runCatching {
                                                val dst = File(ClipboardImageHelper.imagesDir(appContext), imgName)
                                                val af = androidx.core.util.AtomicFile(dst)
                                                val fos = af.startWrite()
                                                try {
                                                    fos.write(outcome.jpegBytes)
                                                    fos.flush()
                                                    af.finishWrite(fos)
                                                } catch (t: Throwable) {
                                                    af.failWrite(fos)
                                                    throw t
                                                }
                                                true
                                            }.onFailure {
                                                Log.e(TAG, "Failed to persist received clipboard image", it)
                                            }.getOrDefault(false)
                                            if (!savedOk) {
                                                lastAssemblerError = "保存收到的图片失败，请检查手机剩余空间"
                                                LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                                                resetAssemblerLocked()
                                            } else {
                                                val kb = (outcome.jpegBytes.size + 512) / 1024
                                                val active = _activeBatch.value
                                                val item = ReceivedClipboardItem(
                                                    id = uniqueId,
                                                    text = "[图片 ${outcome.width}×${outcome.height} · ${kb} KB]",
                                                    timestampMs = now,
                                                    byteCount = outcome.jpegBytes.size,
                                                    imageFileName = imgName,
                                                    imageWidth = outcome.width,
                                                    imageHeight = outcome.height,
                                                    batchId = active?.batchId,
                                                    batchLabel = active?.label
                                                )
                                                history.add(0, item)
                                                if (active != null && active.reservedSeq > 0) {
                                                    batchSeqToCommit = active.dateKey to active.reservedSeq
                                                }
                                                val trimmed = ClipboardCodecV2.enforceSplitHistoryBudget(
                                                    items = history,
                                                    maxTextItems = MAX_TEXT_HISTORY_ITEMS,
                                                    maxTextBytes = MAX_TEXT_HISTORY_BYTES
                                                )
                                                history.clear()
                                                history.addAll(trimmed)
                                                refreshActiveBatchLocked()
                                                snapshotToPersist = trimmed
                                                persistGen = ++historyWriteGen
                                                lastAssemblerError = null
                                                resetAssemblerLocked()
                                                completedItem = item
                                                Log.i(TAG, "Clipboard image RX complete: ${outcome.width}x${outcome.height} (${outcome.jpegBytes.size}B, ${outcome.partTotal}p)")
                                                LogStore.append(
                                                    LogChannel.BOARD_PC,
                                                    LogLevel.OK,
                                                    "收到电脑高清图片：${outcome.width}×${outcome.height}（${kb} KB，共 ${outcome.partTotal} 卷，CRC-16 与 JPEG 校验通过）"
                                                )
                                            }
                                        }
                                    }

                                    is ClipboardImageCodec.AssemblyOutcome.Error -> {
                                        lastAssemblerError = outcome.message
                                        Log.e(TAG, outcome.message)
                                        LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, outcome.message)
                                        resetAssemblerLocked()
                                    }
                                }
                            }
                        } else {
                            val decodedResult = runCatching {
                                ClipboardCodecV2.decodeReceivedClipboardPayload(fullBytes, isCompressed)
                            }
                            if (decodedResult.isFailure) {
                                lastAssemblerError = decodedResult.exceptionOrNull()?.message ?: "剪贴板解压或 UTF-8 校验失败"
                                Log.e(TAG, lastAssemblerError!!, decodedResult.exceptionOrNull())
                                LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, lastAssemblerError!!)
                                resetAssemblerLocked()
                            } else {
                                val decoded = decodedResult.getOrThrow()
                                val plainByteCount = decoded.toByteArray(Charsets.UTF_8).size
                                val now = System.currentTimeMillis()
                                val uniqueId = if (now > lastGeneratedId) now else (lastGeneratedId + 1L)
                                lastGeneratedId = uniqueId
                                val active = _activeBatch.value
                                val item = ReceivedClipboardItem(
                                    id = uniqueId,
                                    text = decoded,
                                    timestampMs = now,
                                    byteCount = plainByteCount,
                                    batchId = active?.batchId,
                                    batchLabel = active?.label
                                )
                                history.add(0, item)
                                if (active != null && active.reservedSeq > 0) {
                                    batchSeqToCommit = active.dateKey to active.reservedSeq
                                }
                                val trimmed = ClipboardCodecV2.enforceSplitHistoryBudget(
                                    items = history,
                                    maxTextItems = MAX_TEXT_HISTORY_ITEMS,
                                    maxTextBytes = MAX_TEXT_HISTORY_BYTES
                                )
                                history.clear()
                                history.addAll(trimmed)
                                refreshActiveBatchLocked()
                                snapshotToPersist = trimmed
                                // 必须在持锁内递增写盘代次，杜绝并发 clearHistory/deleteItem 后旧快照写盘导致敏感剪贴板复活
                                persistGen = ++historyWriteGen
                                lastAssemblerError = null
                                resetAssemblerLocked()
                                completedItem = item
                                val wireInfo = if (isCompressed) "压缩 ${fullBytes.size}B -> 原文 ${plainByteCount}B" else "${plainByteCount}B"
                                Log.i(TAG, "Clipboard RX complete: ${decoded.length} chars ($wireInfo)")
                                LogStore.append(
                                    LogChannel.BOARD_PC,
                                    LogLevel.OK,
                                    "收到电脑剪贴板：${decoded.length} 字 ($wireInfo，CRC-16 与严格 UTF-8 校验通过)"
                                )
                            }
                        }
                    }
                    Unit
                }

                else -> Unit
            }
            Unit
        }

        batchSeqToCommit?.let { (dateKey, seq) ->
            commitDailyBatchSeq(appContext, dateKey, seq)
        }
        snapshotToPersist?.let {
            persistHistoryAsync(
                context = appContext,
                items = it,
                gen = persistGen,
                prewarmImageName = completedItem?.imageFileName
            )
        }
        val item = completedItem ?: return
        notifyListeners()

        mainHandler.post {
            if (InpatientApplication.isAppInForeground()) {
                val autoCopy = isAutoCopyEnabled(appContext)
                val batchHint = item.batchLabel?.takeIf { it.isNotBlank() }?.let { " · 已归入「$it」" } ?: ""
                val toastText = if (item.isImage) {
                    val sz = ClipboardImageHelper.formatSizeKb(item.byteCount)
                    val dim = if (item.imageWidth > 0 && item.imageHeight > 0) "${item.imageWidth}×${item.imageHeight} · " else ""
                    if (autoCopy && ClipboardImageHelper.copyImageToClipboard(appContext, item)) {
                        "已收到电脑图片（$dim$sz），已写入剪贴板$batchHint"
                    } else {
                        "已收到电脑图片（$dim$sz）$batchHint"
                    }
                } else if (autoCopy) {
                    val copied = copyToSystemClipboard(appContext, item.text)
                    if (copied) {
                        lastAutoCopiedFingerprint = com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper.computeTextFingerprint(item.text)
                        "已收到电脑剪贴板（${item.text.length} 字），已写入剪贴板$batchHint"
                    } else {
                        "已收到电脑剪贴板（${item.text.length} 字）$batchHint"
                    }
                } else {
                    "已收到电脑剪贴板（${item.text.length} 字）$batchHint"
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
            lastAutoCopiedFingerprint = com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper.computeTextFingerprint(text)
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
        val titleText: String
        val preview: String
        val publicText: String
        val actionLabel: String
        if (item.isImage) {
            val sz = ClipboardImageHelper.formatSizeKb(item.byteCount)
            val dim = if (item.imageWidth > 0 && item.imageHeight > 0) "${item.imageWidth}×${item.imageHeight} · " else ""
            titleText = "收到电脑高清图片（$sz）"
            preview = "已存至收件箱（$dim$sz），点击查看或发给手机 AI 识图"
            publicText = "已接收电脑图片，解锁后点击查看"
            actionLabel = "查看 / 复制"
        } else {
            titleText = "收到电脑剪贴板（${item.text.length} 字）"
            val singleLinePreview = item.text.replace('\n', ' ').trim()
            preview = if (hidePreview) {
                "已隐藏正文预览（共 ${item.text.length} 字），点击一键复制"
            } else if (singleLinePreview.length > 90) {
                singleLinePreview.substring(0, 90) + "…"
            } else {
                singleLinePreview
            }
            publicText = "已接收 ${item.text.length} 字，解锁后点击一键复制"
            actionLabel = "一键复制"
        }

        val publicNotif = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_airkey)
            .setContentTitle("收到电脑剪贴板")
            .setContentText(publicText)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val builder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_airkey)
            .setContentTitle(titleText)
            .setContentText(preview)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(0, actionLabel, pendingIntent)
        if (!hidePreview && !item.isImage) {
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

    private fun resetAssemblerLocked(clearProgress: Boolean = true) {
        activeMsgId = -1
        expectedTotalLen = 0
        expectedCrc16 = 0
        expectedTotalChunks = 0
        activeCompressed = false
        receivedChunks = null
        receivedChunkCount = 0
        receivedByteCount = 0
        if (clearProgress) {
            _receiveProgress.value = null
        }
    }

    private fun loadHistoryLocked(context: Context) {
        history.clear()
        val file = File(context.filesDir, HISTORY_FILE_NAME)
        var migratedFromLegacy = false
        val raw: String? = try {
            AtomicTextFileIo.readUtf8(file)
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
        var parsedLegacyOk = false
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val imgName = obj.optString("img", "").takeIf { it.isNotBlank() }
                val text = obj.optString("text", "")
                if (text.isEmpty() && imgName == null) continue
                val id = obj.optLong("id", i.toLong())
                if (id > lastGeneratedId) lastGeneratedId = id
                history.add(
                    ReceivedClipboardItem(
                        id = id,
                        text = text,
                        timestampMs = obj.optLong("ts", 0L),
                        byteCount = obj.optInt("bytes", text.toByteArray(Charsets.UTF_8).size),
                        imageFileName = imgName,
                        imageWidth = obj.optInt("imgW", 0),
                        imageHeight = obj.optInt("imgH", 0),
                        batchId = obj.optString("batchId", "").takeIf { it.isNotBlank() },
                        batchLabel = obj.optString("batchLabel", "").takeIf { it.isNotBlank() }
                    )
                )
            }
            parsedLegacyOk = true
        }
        if (migratedFromLegacy && parsedLegacyOk) {
            persistHistoryAsync(context, history.toList(), clearLegacyKeyOnSuccess = true, gen = ++historyWriteGen)
        }
        // 启动后仅做一次后台异步完整性巡检与孤儿清理，绝不阻塞冷启动主线程
        if (!orphanSweepScheduled) {
            orphanSweepScheduled = true
            scheduleStartupIntegritySweep(context.applicationContext)
        }
    }

    private fun scheduleStartupIntegritySweep(appContext: Context) {
        ioExecutor.execute {
            runCatching {
                val snapshot = synchronized(lock) { history.toList() }
                val imgDir = ClipboardImageHelper.imagesDir(appContext)
                val missingIds = ArrayList<Long>()
                val keptImages = HashSet<String>(snapshot.size)
                snapshot.forEach { item ->
                    val name = item.imageFileName?.let { File(it).name } ?: return@forEach
                    if (!File(imgDir, name).exists()) {
                        missingIds.add(item.id)
                    } else {
                        keptImages.add(name)
                    }
                }
                if (missingIds.isNotEmpty()) {
                    val missSet = missingIds.toSet()
                    val (updated, gen) = synchronized(lock) {
                        history.removeAll { it.id in missSet }
                        history.toList() to ++historyWriteGen
                    }
                    persistHistoryAsync(appContext, updated, gen = gen)
                    notifyListeners()
                }
                imgDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.startsWith("img_") && f.name !in keptImages) {
                        runCatching { f.delete() }
                    }
                }
                ClipboardImageHelper.thumbsDir(appContext).listFiles()?.forEach { f ->
                    if (f.isFile && f.name.startsWith("th_img_")) {
                        val orig = f.name.removePrefix("th_")
                        if (orig !in keptImages) {
                            runCatching { f.delete() }
                        }
                    }
                }
            }.onFailure {
                Log.w(TAG, "Startup inbox integrity sweep skipped", it)
            }
        }
    }

    private fun persistHistoryAsync(
        context: Context,
        items: List<ReceivedClipboardItem>,
        clearLegacyKeyOnSuccess: Boolean = false,
        gen: Long,
        deletedImageNames: List<String> = emptyList(),
        prewarmImageName: String? = null,
        sweepOrphans: Boolean = false
    ) {
        val appContext = context.applicationContext
        val snapshot = ClipboardCodecV2.enforceSplitHistoryBudget(
            items = items,
            maxTextItems = MAX_TEXT_HISTORY_ITEMS,
            maxTextBytes = MAX_TEXT_HISTORY_BYTES
        )
        ioExecutor.execute {
            // 优先精确清理本次删除的原图与微缩略图（O(k) 不扫描全目录）
            deletedImageNames.forEach { name ->
                ClipboardImageHelper.deleteImageAndThumb(appContext, name)
            }
            if (prewarmImageName != null) {
                ClipboardImageCache.prewarmThumbSync(appContext, prewarmImageName)
            }
            if (gen < synchronized(lock) { historyWriteGen }) return@execute
            runCatching {
                val arr = JSONArray()
                val keptImages = if (sweepOrphans) HashSet<String>(snapshot.size) else null
                snapshot.forEach { item ->
                    keptImages?.let { set -> item.imageFileName?.let { set.add(File(it).name) } }
                    arr.put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("ts", item.timestampMs)
                            put("bytes", item.byteCount)
                            if (item.imageFileName != null) {
                                put("img", item.imageFileName)
                                put("imgW", item.imageWidth)
                                put("imgH", item.imageHeight)
                            }
                            if (!item.batchId.isNullOrBlank()) {
                                put("batchId", item.batchId)
                                item.batchLabel?.takeIf { it.isNotBlank() }?.let { put("batchLabel", it) }
                            }
                        }
                    )
                }
                AtomicTextFileIo.writeUtf8(File(appContext.filesDir, HISTORY_FILE_NAME), arr.toString())
                if (sweepOrphans && keptImages != null) {
                    ClipboardImageHelper.imagesDir(appContext).listFiles()?.forEach { f ->
                        if (f.isFile && f.name.startsWith("img_") && f.name !in keptImages) {
                            runCatching { f.delete() }
                        }
                    }
                    ClipboardImageHelper.thumbsDir(appContext).listFiles()?.forEach { f ->
                        if (f.isFile && f.name.startsWith("th_img_")) {
                            val orig = f.name.removePrefix("th_")
                            if (orig !in keptImages) runCatching { f.delete() }
                        }
                    }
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
    fun flushSync(timeoutMs: Long = 1500L) = AtomicTextFileIo.flush(ioExecutor, timeoutMs)

    private fun notifyListeners() {
        mainHandler.post {
            listeners.forEach { listener ->
                runCatching { listener() }
            }
        }
    }
}
