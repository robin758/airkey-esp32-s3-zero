package com.hidble.phonekeyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class InboxGroupingTest {

    private val tzUtc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, month1Based: Int, day: Int, hour: Int, minute: Int = 0): Long {
        val cal = Calendar.getInstance(tzUtc, Locale.US).apply {
            clear()
            set(year, month1Based - 1, day, hour, minute, 0)
        }
        return cal.timeInMillis
    }

    private fun imgItem(id: Long, ts: Long, bytes: Int = 180_000): ReceivedClipboardItem =
        ReceivedClipboardItem(
            id = id,
            text = "电脑高清图片",
            timestampMs = ts,
            byteCount = bytes,
            imageFileName = "img_$id.jpg",
            imageWidth = 1600,
            imageHeight = 1000
        )

    private fun txtItem(id: Long, ts: Long, text: String): ReceivedClipboardItem =
        ReceivedClipboardItem(
            id = id,
            text = text,
            timestampMs = ts,
            byteCount = text.toByteArray(Charsets.UTF_8).size
        )

    @Test
    fun groupsByDateWithHumanLabelsAcrossTodayYesterdaySameYearAndPriorYear() {
        val now = utcMillis(2026, 12, 29, 18, 0)
        val items = listOf(
            imgItem(1, utcMillis(2026, 12, 29, 17, 30), 200_000),
            txtItem(2, utcMillis(2026, 12, 29, 16, 0), "今日化验备注"),
            imgItem(3, utcMillis(2026, 12, 29, 10, 15), 150_000),
            imgItem(4, utcMillis(2026, 12, 28, 22, 10), 120_000),
            txtItem(5, utcMillis(2026, 12, 20, 9, 0), "同月早期文字"),
            imgItem(6, utcMillis(2025, 11, 5, 14, 0), 300_000)
        )

        val sections = InboxGrouping.groupByDate(items, InboxFilter.ALL, nowMs = now, timeZone = tzUtc)
        assertEquals(4, sections.size)

        assertEquals("2026-12-29", sections[0].dayKey)
        assertEquals("今天 · 12月29日", sections[0].label)
        assertEquals(listOf(1L, 3L), sections[0].images.map { it.id })
        assertEquals(listOf(2L), sections[0].texts.map { it.id })
        assertEquals(listOf(1L, 3L, 2L), sections[0].allIds)

        assertEquals("2026-12-28", sections[1].dayKey)
        assertEquals("昨天 · 12月28日", sections[1].label)
        assertEquals(listOf(4L), sections[1].images.map { it.id })
        assertTrue(sections[1].texts.isEmpty())

        assertEquals("2026-12-20", sections[2].dayKey)
        assertEquals("12月20日", sections[2].label)
        assertTrue(sections[2].images.isEmpty())
        assertEquals(listOf(5L), sections[2].texts.map { it.id })

        assertEquals("2025-11-05", sections[3].dayKey)
        assertEquals("2025年11月5日", sections[3].label)
        assertEquals(listOf(6L), sections[3].images.map { it.id })
    }

    @Test
    fun filtersImagesAndTextCleanlyWithoutEmptySections() {
        val now = utcMillis(2026, 12, 29, 18, 0)
        val items = listOf(
            imgItem(1, utcMillis(2026, 12, 29, 17, 0)),
            txtItem(2, utcMillis(2026, 12, 28, 12, 0), "纯文字日")
        )

        val onlyImgs = InboxGrouping.groupByDate(items, InboxFilter.IMAGES, nowMs = now, timeZone = tzUtc)
        assertEquals(1, onlyImgs.size)
        assertEquals("2026-12-29", onlyImgs[0].dayKey)
        assertEquals(1, onlyImgs[0].images.size)
        assertTrue(onlyImgs[0].texts.isEmpty())

        val onlyText = InboxGrouping.groupByDate(items, InboxFilter.TEXT, nowMs = now, timeZone = tzUtc)
        assertEquals(1, onlyText.size)
        assertEquals("2026-12-28", onlyText[0].dayKey)
        assertTrue(onlyText[0].images.isEmpty())
        assertEquals(1, onlyText[0].texts.size)
    }

    @Test
    fun computesStorageStatsWith64BitByteTotals() {
        // 验证超过 2 GiB (Int.MAX_VALUE) 累计图片字节不溢出
        val oneGb = 1_073_741_824
        val items = listOf(
            imgItem(1, 1000L, oneGb),
            imgItem(2, 2000L, oneGb),
            imgItem(3, 3000L, oneGb),
            txtItem(4, 4000L, "病历文本")
        )
        val stats = InboxGrouping.computeStorageStats(items)
        assertEquals(4, stats.totalCount)
        assertEquals(3, stats.imageCount)
        assertEquals(1, stats.textCount)
        assertEquals(3L * oneGb.toLong(), stats.totalImageBytes)
    }

    @Test
    fun mergesSelectedTextItemsInSelectionOrderAndSkipsImages() {
        val mixed = listOf(
            imgItem(1, 1000L),
            txtItem(2, 2000L, "第一段检验   "),
            txtItem(3, 3000L, "   "),
            txtItem(4, 4000L, "第二段超声结论\n")
        )
        assertEquals("第一段检验\n\n第二段超声结论", InboxGrouping.mergeTextItems(mixed))
        assertEquals("", InboxGrouping.mergeTextItems(listOf(imgItem(1, 1000L))))
    }

    @Test
    fun computesIntermittentSameDayAndCrossDayBatchNumbersWithoutCollision() {
        val dec29Morning = utcMillis(2026, 12, 29, 9, 30)
        val dec29Afternoon = utcMillis(2026, 12, 29, 15, 0)
        val dec30Morning = utcMillis(2026, 12, 30, 8, 30)

        // 当天首次采集 -> 1229-病例01
        val first = InboxGrouping.computeNextDailyBatch(
            items = emptyList(),
            persistedDateKey = null,
            persistedSeq = 0,
            nowMs = dec29Morning,
            timeZone = tzUtc
        )
        assertEquals("2026-12-29", first.first)
        assertEquals(1, first.second)
        assertEquals("1229-病例01", first.third)

        // 连续采完 3 位（其中第 3 位改名成「12床」）点结束后，下午继续采集 -> 自动顺延 1229-病例04
        val dec29Items = listOf(
            imgItem(3, dec29Morning + 3000L).copy(
                batchId = InboxGrouping.buildBatchId("2026-12-29", 3, dec29Morning + 3000L),
                batchLabel = "12床"
            ),
            imgItem(2, dec29Morning + 2000L).copy(
                batchId = InboxGrouping.buildBatchId("2026-12-29", 2, dec29Morning + 2000L),
                batchLabel = "1229-病例02"
            ),
            imgItem(1, dec29Morning + 1000L).copy(
                batchId = InboxGrouping.buildBatchId("2026-12-29", 1, dec29Morning + 1000L),
                batchLabel = "1229-病例01"
            )
        )
        val sameDayContinue = InboxGrouping.computeNextDailyBatch(
            items = dec29Items,
            persistedDateKey = "2026-12-29",
            persistedSeq = 3,
            nowMs = dec29Afternoon,
            timeZone = tzUtc
        )
        assertEquals("2026-12-29", sameDayContinue.first)
        assertEquals(4, sameDayContinue.second)
        assertEquals("1229-病例04", sameDayContinue.third)

        // 即使上午导出后清空了收件箱，同一天下午仍然依据 persistedSeq 顺延为 1229-病例04 防撞名
        val sameDayAfterClear = InboxGrouping.computeNextDailyBatch(
            items = emptyList(),
            persistedDateKey = "2026-12-29",
            persistedSeq = 3,
            nowMs = dec29Afternoon,
            timeZone = tzUtc
        )
        assertEquals(4, sameDayAfterClear.second)
        assertEquals("1229-病例04", sameDayAfterClear.third)

        // 跨天（12月30日）重新起算 -> 1230-病例01
        val nextDayFirst = InboxGrouping.computeNextDailyBatch(
            items = dec29Items,
            persistedDateKey = "2026-12-29",
            persistedSeq = 6,
            nowMs = dec30Morning,
            timeZone = tzUtc
        )
        assertEquals("2026-12-30", nextDayFirst.first)
        assertEquals(1, nextDayFirst.second)
        assertEquals("1230-病例01", nextDayFirst.third)
    }

    @Test
    fun groupsByBatchWithUngroupedTrailingAndDistinctSummaries() {
        val items = listOf(
            imgItem(5, 5000L, 120_000).copy(batchId = "b2", batchLabel = "1229-病例02"),
            txtItem(4, 4000L, "未分组文字"),
            imgItem(3, 3000L, 180_000).copy(batchId = "b1", batchLabel = "1229-病例01"),
            txtItem(2, 2000L, "病例01化验结论").copy(batchId = "b1", batchLabel = "1229-病例01"),
            imgItem(1, 1000L, 90_000)
        )

        val sections = InboxGrouping.groupByBatch(items, InboxFilter.ALL)
        assertEquals(3, sections.size)
        assertEquals("b2", sections[0].batchId)
        assertEquals(listOf(5L), sections[0].allIds)

        assertEquals("b1", sections[1].batchId)
        assertEquals(listOf(3L), sections[1].images.map { it.id })
        assertEquals(listOf(2L), sections[1].texts.map { it.id })

        assertTrue(sections[2].isUngrouped)
        assertEquals("未分组", sections[2].label)
        assertEquals(listOf(1L, 4L), sections[2].allIds)

        val summaries = InboxGrouping.listDistinctBatches(items)
        assertEquals(2, summaries.size)
        assertEquals("b2", summaries[0].batchId)
        assertEquals("b1", summaries[1].batchId)
        assertEquals(2, summaries[1].totalCount)
    }

    @Test
    fun sanitizesExportNamesDeduplicatesCollisionsAndShortensBadges() {
        assertEquals("12床_心衰", InboxGrouping.sanitizeFileNameSegment(" 12床/心衰: "))
        assertEquals("分组", InboxGrouping.sanitizeFileNameSegment("...///..."))

        val duplicateLabelSections = listOf(
            InboxBatchSection("b1", "12床", listOf(imgItem(1, 1000L)), emptyList(), 1000L),
            InboxBatchSection("b2", "12床", listOf(imgItem(2, 2000L)), emptyList(), 2000L),
            InboxBatchSection("b3", "12床/复查", listOf(imgItem(3, 3000L)), emptyList(), 3000L)
        )
        assertEquals(
            listOf("01_12床", "02_12床", "03_12床_复查"),
            InboxGrouping.buildUniqueExportBaseNames(duplicateLabelSections, includeIndexPrefix = true)
        )
        assertEquals(
            listOf("12床", "12床_2", "12床_复查"),
            InboxGrouping.buildUniqueExportBaseNames(duplicateLabelSections, includeIndexPrefix = false)
        )

        assertEquals("病例01", InboxGrouping.shortBatchBadge("1229-病例01"))
        assertEquals("12床", InboxGrouping.shortBatchBadge("12床"))
        assertEquals("心内一病区…", InboxGrouping.shortBatchBadge("心内一病区12床"))
    }
}
