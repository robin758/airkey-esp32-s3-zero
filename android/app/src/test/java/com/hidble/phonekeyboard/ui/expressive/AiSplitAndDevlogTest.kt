package com.hidble.phonekeyboard.ui.expressive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSplitAndDevlogTest {

    @Test
    fun resolveSplitAiButtonLabel_relayModeShowsConciseTargetWithoutPrefix() {
        assertEquals(
            "Gemini",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 润色",
                loadingLabel = "润色中…",
                aiConfigured = true,
                externalAiRelayTag = "Gemini",
                loading = false
            )
        )
        assertEquals(
            "GPT",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 依出院记录生成",
                loadingLabel = "处理中…",
                aiConfigured = true,
                externalAiRelayTag = "GPT",
                loading = false
            )
        )
    }

    @Test
    fun resolveSplitAiButtonLabel_apiModeShortensLongClinicalLabels() {
        assertEquals(
            "AI 润色",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 润色",
                loadingLabel = "处理中…",
                aiConfigured = true,
                externalAiRelayTag = null,
                loading = false
            )
        )
        assertEquals(
            "AI 润色",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 润色鉴别",
                loadingLabel = "处理中…",
                aiConfigured = true,
                externalAiRelayTag = null,
                loading = false
            )
        )
        assertEquals(
            "AI 生成",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 依出院记录生成",
                loadingLabel = "处理中…",
                aiConfigured = true,
                externalAiRelayTag = null,
                loading = false
            )
        )
        assertEquals(
            "AI 拆块",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 拆块",
                loadingLabel = "处理中…",
                aiConfigured = true,
                externalAiRelayTag = null,
                loading = false
            )
        )
        assertEquals(
            "配置 AI",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 润色",
                loadingLabel = "处理中…",
                aiConfigured = false,
                externalAiRelayTag = null,
                loading = false
            )
        )
        assertEquals(
            "处理中…",
            resolveSplitAiButtonLabel(
                primaryLabel = "AI 润色",
                loadingLabel = "处理中…",
                aiConfigured = true,
                externalAiRelayTag = "DeepSeek",
                loading = true
            )
        )
    }

    @Test
    fun devlogDigests_areDescendingValidDatesWithNonEmptyContent() {
        val entries = AirkeyDevlogDigests.entries
        assertTrue("Expected at least 7 devlog day entries", entries.size >= 7)
        val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        entries.forEach { entry ->
            assertTrue("Invalid date format: ${entry.date}", dateRegex.matches(entry.date))
            assertTrue("Blank headline for ${entry.date}", entry.headline.isNotBlank())
            assertTrue("Empty highlights for ${entry.date}", entry.highlights.isNotEmpty())
            assertTrue("Blank highlight item in ${entry.date}", entry.highlights.all { it.isNotBlank() })
        }
        for (i in 0 until entries.lastIndex) {
            assertTrue(
                "Dates must be strictly descending: ${entries[i].date} vs ${entries[i + 1].date}",
                entries[i].date > entries[i + 1].date
            )
        }
    }
}
