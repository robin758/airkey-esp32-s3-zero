package com.hidble.phonekeyboard

import androidx.core.util.AtomicFile
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * 统一本地 AtomicFile 原子文本读写、损坏备份与单线程非守护写盘队列辅助，
 * 消除患者档案、模板树、剪贴板历史/草稿与外部 AI 接力持久化中的 5 份重复样板代码。
 */
internal object AtomicTextFileIo {

    fun newSingleIoExecutor(threadName: String): ExecutorService =
        Executors.newSingleThreadExecutor { r -> Thread(r, threadName).apply { isDaemon = false } }

    fun flush(executor: ExecutorService, timeoutMs: Long = 1500L) {
        runCatching { executor.submit {}.get(timeoutMs, TimeUnit.MILLISECONDS) }
    }

    /** 直接经 AtomicFile.readFully() 读取，自动保留内置 .bak 备份恢复能力 */
    fun readUtf8(file: File): String = AtomicFile(file).readFully().toString(Charsets.UTF_8)

    fun writeUtf8(file: File, text: String) {
        val atomic = AtomicFile(file)
        val out = atomic.startWrite()
        try {
            out.write(text.toByteArray(Charsets.UTF_8))
            atomic.finishWrite(out)
        } catch (e: Exception) {
            atomic.failWrite(out)
            throw e
        }
    }

    /** 当磁盘主文件或 .bak 损坏时自动留存 .corrupt.<ts>.bak 并裁剪旧备份，返回备份文件或 null */
    fun backupCorruptFile(dir: File, fileName: String, maxBackups: Int = 3): File? {
        val file = File(dir, fileName)
        val bakFile = File(dir, "$fileName.bak")
        val source = when {
            file.exists() -> file
            bakFile.exists() -> bakFile
            else -> null
        } ?: return null
        val backup = File(dir, "$fileName.corrupt.${System.currentTimeMillis()}.bak")
        val ok = runCatching { source.copyTo(backup, overwrite = true); true }.getOrDefault(false)
        runCatching {
            val prefix = "$fileName.corrupt."
            dir.listFiles { _, name -> name.startsWith(prefix) && name.endsWith(".bak") }
                ?.sortedByDescending { it.lastModified() }
                .orEmpty()
                .drop(maxBackups)
                .forEach { runCatching { it.delete() } }
        }
        return if (ok) backup else null
    }
}
