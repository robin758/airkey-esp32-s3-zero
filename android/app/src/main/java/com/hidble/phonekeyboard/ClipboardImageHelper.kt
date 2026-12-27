package com.hidble.phonekeyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PersistableBundle
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 收件箱图片私有存储、FileProvider 共享、零权限相册保存与内存安全缩略图解码工具。
 * 全链路零外部存储权限（Android 10+ 走 MediaStore 存相册；Android 9 引导走系统分享）。
 */
object ClipboardImageHelper {

    private const val TAG = "ClipboardImageHelper"
    const val IMAGES_DIR_NAME: String = "clipboard_images"

    fun imagesDir(context: Context): File =
        File(context.applicationContext.filesDir, IMAGES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun getImageFile(context: Context, item: ReceivedClipboardItem): File? {
        val rawName = item.imageFileName?.takeIf { it.isNotBlank() } ?: return null
        val safeName = File(rawName).name
        if (safeName != rawName || safeName.startsWith(".")) return null
        return File(imagesDir(context), safeName)
    }

    fun getContentUri(context: Context, item: ReceivedClipboardItem): Uri? {
        val app = context.applicationContext
        val file = getImageFile(app, item) ?: return null
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        }.onFailure {
            Log.e(TAG, "Failed to get FileProvider URI for ${file.name}", it)
        }.getOrNull()
    }

    /** 将图片写入安卓系统剪贴板（通过 FileProvider content:// URI，支持微信/输入法/部分 AI App 直接粘贴） */
    fun copyImageToClipboard(context: Context, item: ReceivedClipboardItem): Boolean {
        val app = context.applicationContext
        val uri = getContentUri(app, item) ?: return false
        return try {
            val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            val clip = ClipData.newUri(app.contentResolver, "Airkey Image", uri).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    description.extras = PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
            }
            cm.setPrimaryClip(clip)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy image URI to clipboard", e)
            false
        }
    }

    /** 零外部存储权限保存到系统相册（Pictures/Airkey） */
    fun saveImageToGallery(context: Context, item: ReceivedClipboardItem): Pair<Boolean, String> {
        val app = context.applicationContext
        val src = getImageFile(app, item)
        if (src == null || !src.exists()) {
            return false to "图片文件不存在或已被清理"
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return false to "Android 9 请点「分享」保存图片（免存储权限）"
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(item.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()))
        val displayName = "Airkey_${stamp}_${item.id % 1000}.jpg"
        val resolver = app.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Airkey")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        var insertedUri: Uri? = null
        return try {
            insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false to "创建相册文件失败"
            resolver.openOutputStream(insertedUri)?.use { out ->
                src.inputStream().use { input -> input.copyTo(out) }
            } ?: return false to "无法写入系统相册"
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(insertedUri, values, null, null)
            true to "已保存到系统相册（Pictures/Airkey）"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save image to MediaStore", e)
            insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
            false to "保存相册失败：${e.message ?: "未知错误"}"
        }
    }

    /** 系统分享单张或多张图片（自动附带 ClipData 与只读临时权限） */
    fun shareImagesToSystem(
        context: Context,
        items: List<ReceivedClipboardItem>,
        extraText: String? = null
    ): Boolean {
        val uris = ArrayList<Uri>(items.size)
        items.forEach { item ->
            getContentUri(context, item)?.let { uris.add(it) }
        }
        if (uris.isEmpty()) return false
        val baseIntent = buildImageShareIntent(uris, extraText, targetPackage = null)
        val chooser = Intent.createChooser(
            baseIntent,
            if (uris.size == 1) "分享图片" else "分享 ${uris.size} 张图片"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.onFailure {
            Log.e(TAG, "Failed to launch system image share", it)
        }.getOrDefault(false)
    }

    /** 构造标准单图 / 多图分享 Intent（供系统分享与手机 AI 接力识图共用） */
    fun buildImageShareIntent(
        uris: ArrayList<Uri>,
        extraText: String?,
        targetPackage: String?
    ): Intent {
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uris[0])
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }
        if (!extraText.isNullOrBlank()) {
            intent.putExtra(Intent.EXTRA_TEXT, extraText)
        }
        val clip = ClipData.newRawUri("Airkey Images", uris[0])
        for (i in 1 until uris.size) {
            clip.addItem(ClipData.Item(uris[i]))
        }
        intent.clipData = clip
        if (!targetPackage.isNullOrBlank()) {
            intent.setPackage(targetPackage)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return intent
    }

    /** 两阶段安全降采样解码 Bitmap，彻底防列表滚动与大图预览 OOM */
    fun decodeSampledBitmap(file: File, maxEdgePx: Int): Bitmap? {
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null
            var sample = 1
            val longest = maxOf(srcW, srcH)
            while (longest / (sample * 2) >= maxEdgePx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.onFailure {
            Log.e(TAG, "Failed to decode bitmap ${file.name}", it)
        }.getOrNull()
    }

    fun formatSizeKb(byteCount: Int): String {
        val kb = (byteCount + 512) / 1024
        return if (kb >= 1024) {
            String.format(Locale.US, "%.1f MB", byteCount / (1024f * 1024f))
        } else {
            "${kb.coerceAtLeast(1)} KB"
        }
    }

    /** 为零权限系统拍照创建临时 FileProvider URI（存放于 clipboard_images/，拍完后转码压缩为标准收件箱条目并删除原临时文件） */
    fun createTempCameraCaptureTarget(context: Context): Pair<File, Uri>? {
        val app = context.applicationContext
        val file = File(imagesDir(app), "cam_tmp_${System.currentTimeMillis()}.jpg")
        val uri = runCatching {
            FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        }.onFailure {
            Log.e(TAG, "Failed to create camera FileProvider URI", it)
        }.getOrNull() ?: return null
        return file to uri
    }

    /** 将系统拍照或相册图片安全降采样压缩为清晰 JPEG 字节流（最长边 ≤ 2048px，防大图 OOM） */
    fun encodeUriToJpeg(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = 2048,
        quality: Int = 88
    ): Triple<ByteArray, Int, Int>? {
        val app = context.applicationContext
        val resolver = app.contentResolver
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null
            var sample = 1
            val longest = maxOf(srcW, srcH)
            while (longest / (sample * 2) >= maxEdgePx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@runCatching null
            try {
                val outW = bmp.width
                val outH = bmp.height
                val baos = java.io.ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(60, 95), baos)
                Triple(baos.toByteArray(), outW, outH)
            } finally {
                bmp.recycle()
            }
        }.onFailure {
            Log.e(TAG, "Failed to encode image URI to JPEG", it)
        }.getOrNull()
    }
}
