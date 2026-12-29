package com.hidble.phonekeyboard

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class InboxFilter {
    ALL,
    IMAGES,
    TEXT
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
}
