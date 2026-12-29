package com.hidble.phonekeyboard

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class InboxFilter {
    ALL,
    IMAGES,
    TEXT
}

enum class InboxViewMode {
    BY_DATE,
    BY_BATCH
}

data class InboxDateSection(
    val dayKey: String,
    val label: String,
    val images: List<ReceivedClipboardItem>,
    val texts: List<ReceivedClipboardItem>
) {
    val allIds: List<Long>
        get() = ArrayList<Long>(images.size + texts.size).apply {
            images.forEach { add(it.id) }
            texts.forEach { add(it.id) }
        }

    val totalCount: Int get() = images.size + texts.size
}

data class InboxBatchSection(
    val batchId: String?,
    val label: String,
    val images: List<ReceivedClipboardItem>,
    val texts: List<ReceivedClipboardItem>,
    val latestTimestampMs: Long
) {
    val isUngrouped: Boolean get() = batchId == null

    val allIds: List<Long>
        get() = ArrayList<Long>(images.size + texts.size).apply {
            images.forEach { add(it.id) }
            texts.forEach { add(it.id) }
        }

    val totalCount: Int get() = images.size + texts.size

    val totalImageBytes: Long
        get() {
            var sum = 0L
            for (img in images) {
                sum += img.byteCount.coerceAtLeast(0).toLong()
            }
            return sum
        }
}

data class InboxBatchSummary(
    val batchId: String,
    val label: String,
    val imageCount: Int,
    val textCount: Int,
    val latestTimestampMs: Long
) {
    val totalCount: Int get() = imageCount + textCount
}

data class InboxStorageStats(
    val totalCount: Int,
    val imageCount: Int,
    val textCount: Int,
    val totalImageBytes: Long
)

/**
 * 纯 Kotlin 收件箱日期分组、统计与多条文字合并工具（零 Android SDK 依赖，100% JVM 可单测）。
 */
object InboxGrouping {

    fun computeStorageStats(items: List<ReceivedClipboardItem>): InboxStorageStats {
        var imgCount = 0
        var textCount = 0
        var imgBytes = 0L
        for (item in items) {
            if (item.isImage) {
                imgCount++
                imgBytes += item.byteCount.coerceAtLeast(0).toLong()
            } else {
                textCount++
            }
        }
        return InboxStorageStats(
            totalCount = items.size,
            imageCount = imgCount,
            textCount = textCount,
            totalImageBytes = imgBytes
        )
    }

    /**
     * 按本地日历日期降序聚合收件箱条目：
     *  - 同日内图片排在网格区，文字紧跟其后；
     *  - 日期标题自动人性化展示：「今天 · M月d日」「昨天 · M月d日」「M月d日」（跨年附带「yyyy年」）。
     */
    fun groupByDate(
        items: List<ReceivedClipboardItem>,
        filter: InboxFilter = InboxFilter.ALL,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<InboxDateSection> {
        val filtered = when (filter) {
            InboxFilter.ALL -> items
            InboxFilter.IMAGES -> items.filter { it.isImage }
            InboxFilter.TEXT -> items.filter { !it.isImage }
        }
        if (filtered.isEmpty()) return emptyList()

        val nowCal = Calendar.getInstance(timeZone, Locale.US).apply { timeInMillis = nowMs }
        val todayYear = nowCal.get(Calendar.YEAR)
        val todayDayOfYear = nowCal.get(Calendar.DAY_OF_YEAR)
        val yestCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yestYear = yestCal.get(Calendar.YEAR)
        val yestDayOfYear = yestCal.get(Calendar.DAY_OF_YEAR)

        data class DayBucket(
            val dayKey: String,
            val label: String,
            val images: MutableList<ReceivedClipboardItem> = ArrayList(),
            val texts: MutableList<ReceivedClipboardItem> = ArrayList()
        )

        val buckets = LinkedHashMap<String, DayBucket>()
        val cal = Calendar.getInstance(timeZone, Locale.US)

        for (item in filtered) {
            val ts = if (item.timestampMs > 0L) item.timestampMs else nowMs
            cal.timeInMillis = ts
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val doy = cal.get(Calendar.DAY_OF_YEAR)
            val key = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            val bucket = buckets.getOrPut(key) {
                val label = when {
                    year == todayYear && doy == todayDayOfYear -> "今天 · ${month}月${day}日"
                    year == yestYear && doy == yestDayOfYear -> "昨天 · ${month}月${day}日"
                    year == todayYear -> "${month}月${day}日"
                    else -> "${year}年${month}月${day}日"
                }
                DayBucket(dayKey = key, label = label)
            }
            if (item.isImage) {
                bucket.images.add(item)
            } else {
                bucket.texts.add(item)
            }
        }

        return buckets.values.map { b ->
            InboxDateSection(
                dayKey = b.dayKey,
                label = b.label,
                images = b.images,
                texts = b.texts
            )
        }
    }

    /** 按用户勾选顺序以空行拼接多条文字条目，自动跳过图片和纯空白项 */
    fun mergeTextItems(items: List<ReceivedClipboardItem>): String =
        items
            .asSequence()
            .filter { !it.isImage && it.text.isNotBlank() }
            .map { it.text.trimEnd() }
            .joinToString("\n\n")

    /** 按批次/患者分组聚合收件箱条目：最近活跃的分组排前，「未分组」自动沉底 */
    fun groupByBatch(
        items: List<ReceivedClipboardItem>,
        filter: InboxFilter = InboxFilter.ALL
    ): List<InboxBatchSection> {
        val filtered = when (filter) {
            InboxFilter.ALL -> items
            InboxFilter.IMAGES -> items.filter { it.isImage }
            InboxFilter.TEXT -> items.filter { !it.isImage }
        }
        if (filtered.isEmpty()) return emptyList()

        data class BatchBucket(
            val batchId: String?,
            var label: String,
            val images: MutableList<ReceivedClipboardItem> = ArrayList(),
            val texts: MutableList<ReceivedClipboardItem> = ArrayList(),
            var latestTs: Long = 0L
        )

        val grouped = LinkedHashMap<String, BatchBucket>()
        var ungrouped: BatchBucket? = null

        for (item in filtered) {
            val bid = item.batchId?.trim()?.takeIf { it.isNotEmpty() }
            val bucket = if (bid == null) {
                ungrouped ?: BatchBucket(batchId = null, label = "未分组").also { ungrouped = it }
            } else {
                grouped.getOrPut(bid) {
                    BatchBucket(
                        batchId = bid,
                        label = item.batchLabel?.trim()?.takeIf { it.isNotEmpty() } ?: "未命名分组"
                    )
                }.also { existing ->
                    if (existing.label == "未命名分组") {
                        val candidate = item.batchLabel?.trim()?.takeIf { it.isNotEmpty() }
                        if (candidate != null) existing.label = candidate
                    }
                }
            }
            if (item.timestampMs > bucket.latestTs) bucket.latestTs = item.timestampMs
            if (item.isImage) bucket.images.add(item) else bucket.texts.add(item)
        }

        val result = ArrayList<InboxBatchSection>(grouped.size + if (ungrouped != null) 1 else 0)
        grouped.values.forEach { b ->
            result.add(
                InboxBatchSection(
                    batchId = b.batchId,
                    label = b.label,
                    images = b.images,
                    texts = b.texts,
                    latestTimestampMs = b.latestTs
                )
            )
        }
        ungrouped?.let { u ->
            result.add(
                InboxBatchSection(
                    batchId = null,
                    label = u.label,
                    images = u.images,
                    texts = u.texts,
                    latestTimestampMs = u.latestTs
                )
            )
        }
        return result
    }

    /** 列出所有去重后的已建分组摘要（按最近活跃降序，用于「移至分组」与批量导出勾选） */
    fun listDistinctBatches(items: List<ReceivedClipboardItem>): List<InboxBatchSummary> =
        groupByBatch(items, filter = InboxFilter.ALL)
            .filter { !it.isUngrouped && it.batchId != null }
            .map { sec ->
                InboxBatchSummary(
                    batchId = sec.batchId!!,
                    label = sec.label,
                    imageCount = sec.images.size,
                    textCount = sec.texts.size,
                    latestTimestampMs = sec.latestTimestampMs
                )
            }

    /** 当日标准日期键（yyyy-MM-dd） */
    fun formatDateKey(nowMs: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone, Locale.US).apply { timeInMillis = nowMs }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** 当日短日期前缀（MMdd，如 1229） */
    fun formatShortDatePrefix(nowMs: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone, Locale.US).apply { timeInMillis = nowMs }
        return String.format(
            Locale.US,
            "%02d%02d",
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** 默认脱敏分组名：MMdd-病例NN（如 1229-病例01） */
    fun formatDefaultBatchLabel(shortDatePrefix: String, seq: Int): String =
        "${shortDatePrefix}-病例${String.format(Locale.US, "%02d", seq.coerceAtLeast(1))}"

    /** 生成全局唯一 batchId（编码当天日期键与序号，改名或重装后仍可识别同天序号） */
    fun buildBatchId(dateKey: String, seq: Int, nowMs: Long): String =
        "b_${dateKey}_${String.format(Locale.US, "%02d", seq.coerceAtLeast(0))}_$nowMs"

    private fun extractSeqFromBatchLabel(label: String?, shortDatePrefix: String): Int {
        val raw = label?.trim().orEmpty()
        val prefix = "${shortDatePrefix}-病例"
        if (!raw.startsWith(prefix)) return 0
        val tail = raw.removePrefix(prefix)
        if (tail.isEmpty() || !tail.all { it in '0'..'9' }) return 0
        return tail.toIntOrNull() ?: 0
    }

    private fun extractSeqFromBatchId(batchId: String?, dateKey: String): Int {
        val raw = batchId?.trim().orEmpty()
        val prefix = "b_${dateKey}_"
        if (!raw.startsWith(prefix)) return 0
        val rest = raw.removePrefix(prefix)
        val seqPart = rest.substringBefore('_')
        if (seqPart.isEmpty() || !seqPart.all { it in '0'..'9' }) return 0
        return seqPart.toIntOrNull() ?: 0
    }

    /**
     * 计算当天的下一个安全顺延编号（支持同天多次间断采集、改名/清收件箱后仍不撞号、跨天自动归 01）：
     *  - 返回 Pair(todayDateKey, nextSeq) 与对应默认标签。
     */
    fun computeNextDailyBatch(
        items: List<ReceivedClipboardItem>,
        persistedDateKey: String?,
        persistedSeq: Int,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Triple<String, Int, String> {
        val todayKey = formatDateKey(nowMs, timeZone)
        val shortPrefix = formatShortDatePrefix(nowMs, timeZone)
        val basePersisted = if (persistedDateKey == todayKey) persistedSeq.coerceAtLeast(0) else 0
        var maxInItems = 0
        for (item in items) {
            val fromLabel = extractSeqFromBatchLabel(item.batchLabel, shortPrefix)
            val fromId = extractSeqFromBatchId(item.batchId, todayKey)
            val m = maxOf(fromLabel, fromId)
            if (m > maxInItems) maxInItems = m
        }
        val nextSeq = maxOf(basePersisted, maxInItems) + 1
        return Triple(todayKey, nextSeq, formatDefaultBatchLabel(shortPrefix, nextSeq))
    }

    /** 用于按日期网格缩略图左上角的超短角标（不遮图：如 "1229-病例01" -> "病例01"） */
    fun shortBatchBadge(label: String): String {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return ""
        val afterDash = if (trimmed.length >= 6 && trimmed[4] == '-' && trimmed.substring(0, 4).all { it in '0'..'9' }) {
            trimmed.substring(5)
        } else {
            trimmed
        }
        return if (afterDash.length <= 6) afterDash else afterDash.take(5) + "…"
    }

    /** 清洗导出文件名/文件夹名中的非法字符，防路径穿越与 Windows/Android 保留字符 */
    fun sanitizeFileNameSegment(raw: String, fallback: String = "分组"): String {
        val cleaned = buildString(raw.length) {
            for (ch in raw.trim()) {
                when {
                    ch < ' ' -> Unit
                    ch == '/' || ch == '\\' || ch == ':' || ch == '*' ||
                        ch == '?' || ch == '"' || ch == '<' || ch == '>' || ch == '|' -> append('_')
                    else -> append(ch)
                }
            }
        }.trim('.', ' ', '_').take(48)
        return cleaned.ifEmpty { fallback }
    }

    /** 为一组待导出分组生成绝对不重名的目录/ZIP 基名（同标签两分组自动防覆盖） */
    fun buildUniqueExportBaseNames(
        sections: List<InboxBatchSection>,
        includeIndexPrefix: Boolean
    ): List<String> {
        val used = HashSet<String>(sections.size)
        return sections.mapIndexed { idx, sec ->
            val safe = sanitizeFileNameSegment(sec.label, fallback = "分组${idx + 1}")
            val candidateBase = if (includeIndexPrefix) {
                String.format(Locale.US, "%02d_%s", idx + 1, safe)
            } else {
                safe
            }
            var finalName = candidateBase
            var suffix = 2
            while (!used.add(finalName.lowercase(Locale.US))) {
                finalName = "${candidateBase}_$suffix"
                suffix++
            }
            finalName
        }
    }
}
