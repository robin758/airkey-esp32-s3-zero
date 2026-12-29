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
    const val THUMBS_DIR_NAME: String = "clipboard_thumbs"
    const val MIN_FREE_STORAGE_BYTES: Long = 200L * 1024L * 1024L

    data class BatchExportResult(
        val succeeded: Int,
        val failed: Int,
        val lastError: String? = null
    )

    fun imagesDir(context: Context): File =
        File(context.applicationContext.filesDir, IMAGES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun thumbsDir(context: Context): File =
        File(context.applicationContext.cacheDir, THUMBS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun getThumbFile(context: Context, imageFileName: String?): File? {
        val rawName = imageFileName?.takeIf { it.isNotBlank() } ?: return null
        val safeName = File(rawName).name
        if (safeName != rawName || safeName.startsWith(".")) return null
        return File(thumbsDir(context), "th_$safeName")
    }

    /** 检查手机内部存储是否留有安全余量（默认 >= 200 MB），避免无限存图把系统空间写满 */
    fun hasEnoughStorageForNewImage(
        context: Context,
        minFreeBytes: Long = MIN_FREE_STORAGE_BYTES
    ): Boolean = runCatching {
        imagesDir(context).usableSpace >= minFreeBytes
    }.getOrDefault(true)

    /** O(1) 精准删除单张原图 + 对应微缩略图 + 驱逐内存缓存（免全目录扫描） */
    fun deleteImageAndThumb(context: Context, imageFileName: String?) {
        val rawName = imageFileName?.takeIf { it.isNotBlank() } ?: return
        val safeName = File(rawName).name
        if (safeName != rawName || safeName.startsWith(".")) return
        ClipboardImageCache.evict(safeName)
        runCatching { File(imagesDir(context), safeName).delete() }
        runCatching { getThumbFile(context, safeName)?.delete() }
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

    /** 批量零权限导出多张图片到系统相册（Pictures/Airkey），支持逐张进度回调 */
    fun exportImagesToGalleryBatch(
        context: Context,
        items: List<ReceivedClipboardItem>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): BatchExportResult {
        val images = items.filter { it.isImage }
        if (images.isEmpty()) return BatchExportResult(0, 0, "没有可导出的图片")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return BatchExportResult(0, images.size, "Android 9 请使用「批量分享」保存图片（免存储权限）")
        }
        var okCount = 0
        var failCount = 0
        var lastErr: String? = null
        val total = images.size
        images.forEachIndexed { idx, item ->
            val (ok, msg) = saveImageToGallery(context, item)
            if (ok) okCount++ else {
                failCount++
                lastErr = msg
            }
            onProgress(idx + 1, total)
        }
        return BatchExportResult(okCount, failCount, lastErr)
    }

    /** 建议的 ZIP 导出文件名（如 Airkey_20261229_12张.zip） */
    fun suggestedZipFileName(imageCount: Int, nowMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMs))
        return "Airkey_${stamp}_${imageCount}张.zip"
    }

    /** 建议的单分组独立 ZIP 文件名（如 1229-病例01_6张.zip） */
    fun suggestedSingleBatchZipFileName(baseName: String, imageCount: Int, textCount: Int): String {
        val safe = InboxGrouping.sanitizeFileNameSegment(baseName, fallback = "分组")
        val countTag = when {
            imageCount > 0 && textCount > 0 -> "${imageCount}图${textCount}文"
            imageCount > 0 -> "${imageCount}张"
            else -> "${textCount}条文字"
        }
        return "${safe}_${countTag}.zip"
    }

    /** 建议的多分组总 ZIP 文件名（如 Airkey_分包导出_20261229_6组.zip） */
    fun suggestedMasterBatchesZipFileName(batchCount: Int, nowMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMs))
        return "Airkey_分包导出_${stamp}_${batchCount}组.zip"
    }

    /** 将单个分组内的图片（按时间正序）与可选文字汇总写入一个 ZIP 流 */
    fun writeSingleBatchToZipStream(
        context: Context,
        section: InboxBatchSection,
        includeTexts: Boolean,
        outStream: java.io.OutputStream,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): BatchExportResult {
        val images = section.images.sortedWith(compareBy<ReceivedClipboardItem>({ it.timestampMs }, { it.id }))
        val texts = if (includeTexts) {
            section.texts
                .filter { it.text.isNotBlank() }
                .sortedWith(compareBy<ReceivedClipboardItem>({ it.timestampMs }, { it.id }))
        } else {
            emptyList()
        }
        val totalOps = images.size + if (texts.isNotEmpty()) 1 else 0
        if (totalOps == 0) return BatchExportResult(0, 0, "该分组没有可导出的内容")
        val fmt = SimpleDateFormat("HHmmss", Locale.US)
        val usedNames = HashSet<String>(images.size + 1)
        var okCount = 0
        var failCount = 0
        var lastErr: String? = null
        var doneOps = 0
        val buf = ByteArray(16 * 1024)
        java.util.zip.ZipOutputStream(java.io.BufferedOutputStream(outStream)).use { zos ->
            zos.setLevel(java.util.zip.Deflater.NO_COMPRESSION)
            images.forEachIndexed { idx, item ->
                val src = getImageFile(context, item)
                if (src == null || !src.exists() || !src.isFile) {
                    failCount++
                    lastErr = "部分图片文件缺失"
                } else {
                    runCatching {
                        val stamp = fmt.format(Date(item.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()))
                        var entryName = String.format(Locale.US, "%03d_%s.jpg", idx + 1, stamp)
                        var suffix = 2
                        while (!usedNames.add(entryName)) {
                            entryName = String.format(Locale.US, "%03d_%s_%d.jpg", idx + 1, stamp, suffix++)
                        }
                        zos.putNextEntry(java.util.zip.ZipEntry(entryName))
                        src.inputStream().use { input ->
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                zos.write(buf, 0, read)
                            }
                        }
                        zos.closeEntry()
                        okCount++
                    }.onFailure { err ->
                        failCount++
                        lastErr = err.message ?: "打包写入失败"
                    }
                }
                doneOps++
                onProgress(doneOps, totalOps)
            }
            if (texts.isNotEmpty()) {
                runCatching {
                    val notesBytes = buildBatchNotesText(section.label, texts).toByteArray(Charsets.UTF_8)
                    zos.putNextEntry(java.util.zip.ZipEntry("notes.txt"))
                    zos.write(notesBytes)
                    zos.closeEntry()
                    okCount++
                }.onFailure { err ->
                    failCount++
                    lastErr = err.message ?: "写入文字记录失败"
                }
                doneOps++
                onProgress(doneOps, totalOps)
            }
            zos.finish()
        }
        return BatchExportResult(okCount, failCount, lastErr)
    }

    /** 将多个分组一次性写入单个总 ZIP（按组建立独立子文件夹，内部图片按时间正序 + 可选 notes.txt） */
    fun writeBatchesToMasterZipStream(
        context: Context,
        sections: List<InboxBatchSection>,
        includeTexts: Boolean,
        outStream: java.io.OutputStream,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): BatchExportResult {
        val ordered = sections.sortedWith(
            compareBy<InboxBatchSection>({ it.isUngrouped }, { it.latestTimestampMs })
        )
        val nonEmpty = ordered.filter { sec ->
            sec.images.isNotEmpty() || (includeTexts && sec.texts.any { it.text.isNotBlank() })
        }
        if (nonEmpty.isEmpty()) return BatchExportResult(0, 0, "所选分组没有可导出的内容")
        val folderNames = InboxGrouping.buildUniqueExportBaseNames(nonEmpty, includeIndexPrefix = true)
        val totalOps = nonEmpty.sumOf { sec ->
            sec.images.size + if (includeTexts && sec.texts.any { it.text.isNotBlank() }) 1 else 0
        }
        val fmt = SimpleDateFormat("HHmmss", Locale.US)
        var okCount = 0
        var failCount = 0
        var lastErr: String? = null
        var doneOps = 0
        val buf = ByteArray(16 * 1024)
        java.util.zip.ZipOutputStream(java.io.BufferedOutputStream(outStream)).use { zos ->
            zos.setLevel(java.util.zip.Deflater.NO_COMPRESSION)
            nonEmpty.forEachIndexed { secIdx, sec ->
                val folder = folderNames[secIdx]
                val usedNames = HashSet<String>(sec.images.size + 1)
                val images = sec.images.sortedWith(compareBy<ReceivedClipboardItem>({ it.timestampMs }, { it.id }))
                images.forEachIndexed { idx, item ->
                    val src = getImageFile(context, item)
                    if (src == null || !src.exists() || !src.isFile) {
                        failCount++
                        lastErr = "部分图片文件缺失"
                    } else {
                        runCatching {
                            val stamp = fmt.format(Date(item.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()))
                            var fileName = String.format(Locale.US, "%03d_%s.jpg", idx + 1, stamp)
                            var suffix = 2
                            while (!usedNames.add(fileName)) {
                                fileName = String.format(Locale.US, "%03d_%s_%d.jpg", idx + 1, stamp, suffix++)
                            }
                            zos.putNextEntry(java.util.zip.ZipEntry("$folder/$fileName"))
                            src.inputStream().use { input ->
                                while (true) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    zos.write(buf, 0, read)
                                }
                            }
                            zos.closeEntry()
                            okCount++
                        }.onFailure { err ->
                            failCount++
                            lastErr = err.message ?: "打包写入失败"
                        }
                    }
                    doneOps++
                    onProgress(doneOps, totalOps)
                }
                val texts = if (includeTexts) {
                    sec.texts
                        .filter { it.text.isNotBlank() }
                        .sortedWith(compareBy<ReceivedClipboardItem>({ it.timestampMs }, { it.id }))
                } else {
                    emptyList()
                }
                if (texts.isNotEmpty()) {
                    runCatching {
                        val notesBytes = buildBatchNotesText(sec.label, texts).toByteArray(Charsets.UTF_8)
                        zos.putNextEntry(java.util.zip.ZipEntry("$folder/notes.txt"))
                        zos.write(notesBytes)
                        zos.closeEntry()
                        okCount++
                    }.onFailure { err ->
                        failCount++
                        lastErr = err.message ?: "写入文字记录失败"
                    }
                    doneOps++
                    onProgress(doneOps, totalOps)
                }
            }
            zos.finish()
        }
        return BatchExportResult(okCount, failCount, lastErr)
    }

    private fun buildBatchNotesText(batchLabel: String, texts: List<ReceivedClipboardItem>): String {
        val timeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            append("# ").append(batchLabel).append('\n')
            texts.forEachIndexed { idx, item ->
                if (idx > 0) append("\n---\n")
                val ts = if (item.timestampMs > 0L) timeFmt.format(Date(item.timestampMs)) else ""
                if (ts.isNotEmpty()) append('[').append(ts).append("]\n")
                append(item.text.trimEnd()).append('\n')
            }
        }
    }

    /** 原生流式将多张图片原图打包写入 ZIP OutputStream（零外部依赖、零全量内存拷贝） */
    fun writeImagesToZipStream(
        context: Context,
        items: List<ReceivedClipboardItem>,
        outStream: java.io.OutputStream,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): BatchExportResult {
        val images = items.filter { it.isImage }
        if (images.isEmpty()) return BatchExportResult(0, 0, "没有可打包的图片")
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        val usedNames = HashSet<String>(images.size)
        var okCount = 0
        var failCount = 0
        var lastErr: String? = null
        val buf = ByteArray(16 * 1024)
        java.util.zip.ZipOutputStream(java.io.BufferedOutputStream(outStream)).use { zos ->
            zos.setLevel(java.util.zip.Deflater.NO_COMPRESSION) // JPEG 本身已压缩，免重复 CPU 压缩秒级打包
            images.forEachIndexed { idx, item ->
                val src = getImageFile(context, item)
                if (src == null || !src.exists() || !src.isFile) {
                    failCount++
                    lastErr = "部分图片文件缺失"
                } else {
                    runCatching {
                        val stamp = fmt.format(Date(item.timestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()))
                        var entryName = String.format(Locale.US, "%03d_Airkey_%s.jpg", idx + 1, stamp)
                        var suffix = 1
                        while (!usedNames.add(entryName)) {
                            entryName = String.format(Locale.US, "%03d_Airkey_%s_%d.jpg", idx + 1, stamp, suffix++)
                        }
                        zos.putNextEntry(java.util.zip.ZipEntry(entryName))
                        src.inputStream().use { input ->
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                zos.write(buf, 0, read)
                            }
                        }
                        zos.closeEntry()
                        okCount++
                    }.onFailure { err ->
                        failCount++
                        lastErr = err.message ?: "打包写入失败"
                    }
                }
                onProgress(idx + 1, images.size)
            }
            zos.finish()
        }
        return BatchExportResult(okCount, failCount, lastErr)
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

    fun formatSizeKb(byteCount: Int): String = formatSizeBytes(byteCount.toLong())

    fun formatSizeBytes(byteCount: Long): String {
        val safe = byteCount.coerceAtLeast(0L)
        val kb = (safe + 512L) / 1024L
        return when {
            kb >= 1024L * 1024L -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            kb >= 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            else -> "${kb.coerceAtLeast(1L)} KB"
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
