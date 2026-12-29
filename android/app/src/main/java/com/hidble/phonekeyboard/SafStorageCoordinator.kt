package com.hidble.phonekeyboard

import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.hidble.phonekeyboard.clinical.ClinicalTemplateStore
import com.hidble.phonekeyboard.clinical.TemplateImportConflictPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * 封装 Android SAF 零权限文件导出/导入（Markdown / 临床模板库 JSON / 运行诊断日志）及缓存暂存清理。
 * 必须在 Activity 初始化阶段构造，确保 registerForActivityResult 在 STARTED 前完成注册。
 */
internal class SafStorageCoordinator(
    private val activity: ComponentActivity,
    private val vmProvider: () -> LiteWorkspaceViewModel,
    private val onToast: (String, Boolean) -> Unit
) {
    private var pendingCameraTempFile: File? = null
    private var pendingCameraResultCallback: ((List<ReceivedClipboardItem>) -> Unit)? = null
    private var pendingGalleryResultCallback: ((List<ReceivedClipboardItem>) -> Unit)? = null
    private var pendingExportZipItems: List<ReceivedClipboardItem>? = null
    private var pendingExportZipProgress: ((done: Int, total: Int) -> Unit)? = null
    private var pendingExportZipDone: (() -> Unit)? = null

    private val takePictureLauncher = activity.registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val tmpFile = pendingCameraTempFile
        val callback = pendingCameraResultCallback
        pendingCameraTempFile = null
        pendingCameraResultCallback = null
        if (!success || tmpFile == null || !tmpFile.exists()) {
            tmpFile?.let { runCatching { it.delete() } }
            return@registerForActivityResult
        }
        activity.lifecycleScope.launch {
            val imported = withContext(Dispatchers.IO) {
                try {
                    val uri = Uri.fromFile(tmpFile)
                    val encoded = ClipboardImageHelper.encodeUriToJpeg(activity, uri) ?: return@withContext null
                    PcClipboardStore.addLocalImportedImage(
                        context = activity,
                        jpegBytes = encoded.first,
                        width = encoded.second,
                        height = encoded.third,
                        sourceTag = "拍照报告"
                    )
                } finally {
                    runCatching { tmpFile.delete() }
                }
            }
            if (imported != null) {
                callback?.invoke(listOf(imported))
            } else {
                onToast("读取拍照图片失败，请重试", false)
            }
        }
    }

    private val pickGalleryImagesLauncher = activity.registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        val callback = pendingGalleryResultCallback
        pendingGalleryResultCallback = null
        if (uris.isNullOrEmpty()) return@registerForActivityResult
        activity.lifecycleScope.launch {
            val imported = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val encoded = ClipboardImageHelper.encodeUriToJpeg(activity, uri) ?: return@mapNotNull null
                    PcClipboardStore.addLocalImportedImage(
                        context = activity,
                        jpegBytes = encoded.first,
                        width = encoded.second,
                        height = encoded.third,
                        sourceTag = "相册报告"
                    )
                }
            }
            if (imported.isNotEmpty()) {
                callback?.invoke(imported)
            } else {
                onToast("读取所选图片失败，请重试", false)
            }
        }
    }

    private val exportTemplatesLauncher = activity.registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val vm = vmProvider()
        val stagedPath = vm.pendingExportTemplatesPath
        vm.pendingExportTemplatesPath = null
        handleStagedSafExport(
            uri = uri,
            stagedPath = stagedPath,
            successMsg = "已导出临床模板库备份 (.json)",
            failPrefix = "模板导出失败"
        )
    }

    private val importTemplatesLauncher = activity.registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val vm = vmProvider()
        activity.lifecycleScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val raw = readSafTextWithLimit(uri, maxBytes = 5 * 1024 * 1024)
                    ClinicalTemplateStore.previewImportFromJson(activity, raw)
                }
            }.onSuccess { preview ->
                if (preview.conflictingDeptNames.isNotEmpty()) {
                    vm.pendingTemplateImportPreview = preview
                } else {
                    val count = ClinicalTemplateStore.commitImport(
                        activity,
                        preview.departments,
                        TemplateImportConflictPolicy.OVERWRITE
                    )
                    vm.sanitizePickerSelection(ClinicalTemplateStore.departments.value)
                    onToast("已成功导入 $count 个科室模板库", true)
                }
            }.onFailure { err ->
                onToast("模板导入失败：${err.message}", true)
            }
        }
    }

    private val exportMarkdownLauncher = activity.registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val vm = vmProvider()
        val stagedPath = vm.pendingExportMarkdownPath
        vm.pendingExportMarkdownPath = null
        handleStagedSafExport(
            uri = uri,
            stagedPath = stagedPath,
            successMsg = "已导出 .md 文件，可直接导入 Obsidian",
            failPrefix = "导出失败"
        )
    }

    private val exportLogLauncher = activity.registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val vm = vmProvider()
        val stagedPath = vm.pendingExportLogPath
        vm.pendingExportLogPath = null
        handleStagedSafExport(
            uri = uri,
            stagedPath = stagedPath,
            successMsg = "已导出运行诊断日志 (.txt)",
            failPrefix = "日志导出失败"
        )
    }

    private val exportImagesZipLauncher = activity.registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val items = pendingExportZipItems
        val onProgress = pendingExportZipProgress
        val onDone = pendingExportZipDone
        pendingExportZipItems = null
        pendingExportZipProgress = null
        pendingExportZipDone = null
        if (uri == null || items.isNullOrEmpty()) {
            onDone?.invoke()
            return@registerForActivityResult
        }
        activity.lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    activity.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                        ClipboardImageHelper.writeImagesToZipStream(
                            context = activity,
                            items = items,
                            outStream = out,
                            onProgress = { d, t ->
                                activity.runOnUiThread { onProgress?.invoke(d, t) }
                            }
                        )
                    } ?: ClipboardImageHelper.BatchExportResult(0, items.size, "无法打开目标 ZIP 文件")
                }.getOrElse { err ->
                    ClipboardImageHelper.BatchExportResult(0, items.size, err.message ?: "未知错误")
                }
            }
            onDone?.invoke()
            if (res.succeeded > 0 && res.failed == 0) {
                onToast("已打包导出 ${res.succeeded} 张图片 (.zip)", true)
            } else if (res.succeeded > 0) {
                onToast("已打包 ${res.succeeded} 张，${res.failed} 张跳过：${res.lastError.orEmpty()}", true)
            } else {
                onToast("打包导出失败：${res.lastError ?: "未知错误"}", true)
            }
        }
    }

    fun launchExportMarkdown(fileName: String, markdownContent: String) {
        val vm = vmProvider()
        val stagedPath = runCatching { stageExportPayload("md", markdownContent) }.getOrElse {
            onToast("准备导出缓存失败：${it.message}", true)
            return
        }
        vm.pendingExportMarkdownPath = stagedPath
        try {
            exportMarkdownLauncher.launch(fileName)
        } catch (e: Exception) {
            vm.pendingExportMarkdownPath = null
            runCatching { File(stagedPath).delete() }
            onToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    fun launchExportRuntimeLog(reportText: String) {
        val vm = vmProvider()
        val stagedPath = runCatching { stageExportPayload("log", reportText) }.getOrElse {
            onToast("准备日志缓存失败：${it.message}", true)
            return
        }
        vm.pendingExportLogPath = stagedPath
        try {
            exportLogLauncher.launch(LogStore.suggestedLogFileName())
        } catch (e: Exception) {
            vm.pendingExportLogPath = null
            runCatching { File(stagedPath).delete() }
            onToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    fun launchExportTemplateTree() {
        val vm = vmProvider()
        val stagedPath = runCatching {
            stageExportPayload("tpl", ClinicalTemplateStore.exportToJson())
        }.getOrElse {
            onToast("准备模板缓存失败：${it.message}", true)
            return
        }
        vm.pendingExportTemplatesPath = stagedPath
        try {
            exportTemplatesLauncher.launch(ClinicalTemplateStore.suggestedExportFileName())
        } catch (e: Exception) {
            vm.pendingExportTemplatesPath = null
            runCatching { File(stagedPath).delete() }
            onToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    fun launchImportTemplateTree() {
        try {
            importTemplatesLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        } catch (e: Exception) {
            onToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    /** 零权限通过 SAF 将多张收件箱图片打包导出为 ZIP 文件 */
    fun launchExportImagesZip(
        items: List<ReceivedClipboardItem>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        onDone: () -> Unit = {}
    ) {
        val images = items.filter { it.isImage }
        if (images.isEmpty()) {
            onToast("没有可打包的图片", false)
            onDone()
            return
        }
        pendingExportZipItems = images
        pendingExportZipProgress = onProgress
        pendingExportZipDone = onDone
        try {
            exportImagesZipLauncher.launch(ClipboardImageHelper.suggestedZipFileName(images.size))
        } catch (e: Exception) {
            pendingExportZipItems = null
            pendingExportZipProgress = null
            pendingExportZipDone = null
            onDone()
            onToast("无法调起系统文件选择器：${e.message}", true)
        }
    }

    /** 调起系统相机拍摄纸质化验/报告单（通过系统相机 Intent + FileProvider，零 CAMERA 权限） */
    fun launchTakePhotoForVision(onCaptured: (List<ReceivedClipboardItem>) -> Unit) {
        val target = ClipboardImageHelper.createTempCameraCaptureTarget(activity)
        if (target == null) {
            onToast("无法创建临时拍照文件，请检查存储空间", true)
            return
        }
        pendingCameraTempFile = target.first
        pendingCameraResultCallback = onCaptured
        try {
            takePictureLauncher.launch(target.second)
        } catch (e: Exception) {
            pendingCameraTempFile = null
            pendingCameraResultCallback = null
            runCatching { target.first.delete() }
            onToast("无法调起系统相机：${e.message}", true)
        }
    }

    /** 调起系统相册多选化验/检查报告照片（不限张数，零存储权限） */
    fun launchPickGalleryImagesForVision(onPicked: (List<ReceivedClipboardItem>) -> Unit) {
        pendingGalleryResultCallback = onPicked
        try {
            pickGalleryImagesLauncher.launch("image/*")
        } catch (e: Exception) {
            pendingGalleryResultCallback = null
            onToast("无法打开系统相册：${e.message}", true)
        }
    }

    fun buildRuntimeLogReport(
        board: BoardLinkSnapshot,
        phoneHidState: KeyboardSnapshot,
        unicodeMode: Int,
        speedLevel: Int,
        autoSwitchEncodingEnabled: Boolean,
        singleLineSafeEnabled: Boolean,
        keyRollingEnabled: Boolean,
        asciiAltEnabled: Boolean
    ): String {
        val versionName = runCatching {
            activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "unknown"
        }.getOrDefault("unknown")
        val bleSummary = when {
            board.connected -> "已连接 (${board.deviceName ?: "ESP32"} / ${board.address ?: "-"})"
            phoneHidState.connected -> "手机直连电脑 (${phoneHidState.deviceName ?: "-"})"
            else -> "未连接"
        }
        val usbSummary = when (board.usbMounted) {
            true -> if (board.clipboardSubscribed) "已挂载电脑 (双向 0x1237 已订阅)" else "已挂载电脑 (单向)"
            false -> "未挂载电脑 (仅供电或未插稳)"
            null -> "未知 / 待连接"
        }
        val modeName = when (TypingEngine.sanitizeMode(unicodeMode)) {
            TypingEngine.MODE_HOOK -> "通用·钩子翻译(F19/F20)"
            else -> "Windows·GBK(十进制)"
        }
        val headers = listOf(
            "应用版本" to versionName,
            "手机机型" to "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})",
            "手机↔硬件" to bleSummary,
            "硬件↔电脑" to usbSummary,
            "输入参数" to "$modeName · ${speedLevel}档 · AUTO_OS=${if (autoSwitchEncodingEnabled) 1 else 0} · OS=${board.detectedHostOs ?: board.pcHelperOs ?: "-"} · SINGLE_LINE=${if (singleLineSafeEnabled) 1 else 0} · KEY_ROLL=${if (keyRollingEnabled) 1 else 0} · ASCII_ALT=${if (asciiAltEnabled) 1 else 0}"
        )
        return LogStore.formatForExport(headers)
    }

    private fun stageExportPayload(prefix: String, content: String): String {
        val dir = File(activity.cacheDir, "saf_exports").apply { mkdirs() }
        dir.listFiles { _, name -> name.startsWith(prefix) }?.forEach { runCatching { it.delete() } }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.tmp")
        file.writeText(content, Charsets.UTF_8)
        return file.absolutePath
    }

    private fun readSafTextWithLimit(uri: Uri, maxBytes: Int): String {
        val input = activity.contentResolver.openInputStream(uri) ?: error("无法读取所选文件")
        return input.use { stream ->
            val buf = ByteArray(8192)
            val out = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val n = stream.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxBytes) error("文件超过 ${maxBytes / (1024 * 1024)} MB 大小上限")
                out.write(buf, 0, n)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }

    private fun handleStagedSafExport(
        uri: Uri?,
        stagedPath: String?,
        successMsg: String,
        failPrefix: String
    ) {
        if (uri == null) {
            if (!stagedPath.isNullOrBlank()) runCatching { File(stagedPath).delete() }
            return
        }
        val stagedFile = stagedPath?.takeIf { it.isNotBlank() }?.let { File(it) }
        if (stagedFile == null || !stagedFile.exists()) {
            runCatching { DocumentsContract.deleteDocument(activity.contentResolver, uri) }
            onToast("$failPrefix：导出缓存已失效，请重新点击导出", true)
            return
        }
        activity.lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = stagedFile.readBytes()
                    val out = activity.contentResolver.openOutputStream(uri, "wt")
                        ?: activity.contentResolver.openOutputStream(uri)
                        ?: error("无法打开目标文件写入流")
                    out.use { stream ->
                        stream.write(bytes)
                        stream.flush()
                    }
                }.also {
                    runCatching { stagedFile.delete() }
                }
            }
            result.onSuccess {
                onToast(successMsg, true)
            }.onFailure { err ->
                onToast("$failPrefix：${err.message}", true)
            }
        }
    }
}
