package com.hidble.phonekeyboard.clinical

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPolishClientTest {

    @Test
    fun stripThinkingTagsHandlesClosedUnclosedAndStrayTags() {
        assertEquals(
            "主诉：胸闷3天。",
            AiPolishClient.stripThinkingTags("<think>先分析一下症状...</think>\n主诉：胸闷3天。")
        )
        assertEquals(
            "",
            AiPolishClient.stripThinkingTags("<think>思考被 max_tokens 截断未闭合...")
        )
        assertEquals(
            "保留思考前正文",
            AiPolishClient.stripThinkingTags("保留思考前正文\n<think>尾部未闭合思考")
        )
        assertEquals(
            "最终正文",
            AiPolishClient.stripThinkingTags("残留思考内容</think>\n最终正文")
        )
    }

    @Test
    fun hostMatchesSuffixBlocksSubdomainSpoofing() {
        assertTrue(AiPolishClient.hostMatchesSuffix("https://api.deepseek.com/v1/chat/completions", "deepseek.com"))
        assertTrue(AiPolishClient.hostMatchesSuffix("https://deepseek.com/chat/completions", "deepseek.com"))
        assertFalse(AiPolishClient.hostMatchesSuffix("https://deepseek.com.evil.example/v1/chat/completions", "deepseek.com"))
        assertFalse(AiPolishClient.hostMatchesSuffix("https://evil.example/deepseek.com/chat", "deepseek.com"))
        assertTrue(AiPolishClient.hostMatchesSuffix("https://dashscope.aliyuncs.com/compatible-mode/v1", "aliyuncs.com"))
    }

    @Test
    fun isReasonerModelNameEnforcesWordBoundaries() {
        assertTrue(AiPolishClient.isReasonerModelName("deepseek-reasoner"))
        assertTrue(AiPolishClient.isReasonerModelName("deepseek-r1"))
        assertTrue(AiPolishClient.isReasonerModelName("o3-mini"))
        assertTrue(AiPolishClient.isReasonerModelName("o1"))
        assertTrue(AiPolishClient.isReasonerModelName("qwq-32b"))
        // Must NOT false-positive on model names containing "o1"/"o3"/"o4" inside tokens
        assertFalse(AiPolishClient.isReasonerModelName("gpt-4o-mini"))
        assertFalse(AiPolishClient.isReasonerModelName("qwen-turbo1"))
        assertFalse(AiPolishClient.isReasonerModelName("deepseek-chat"))
    }

    @Test
    fun validateApiKeyHeaderRejectsControlCharsAndCrlf() {
        assertEquals("sk-valid-123", AiPolishClient.validateApiKeyHeader("  sk-valid-123  "))

        for (bad in listOf("", "   ", "sk-abc\r\nX-Injected: 1", "sk-abc\ndef", "sk-abc\u0000")) {
            var threw = false
            try {
                AiPolishClient.validateApiKeyHeader(bad)
            } catch (_: IllegalStateException) {
                threw = true
            }
            assertTrue("Expected rejection for key: ${bad.replace("\n", "\\n")}", threw)
        }
    }

    @Test
    fun parseJsonBlockMapPrefersFencedJsonAndDropsJsonNull() {
        val raw = """
            <think>推理中提到 {"chief_complaint": "噪声"}</think>
            说明文字如下：
            ```json
            {
              "chief_complaint": "反复胸痛2小时",
              "hpi": "患者2小时前无明显诱因出现胸痛。",
              "past_history": null
            }
            ```
        """.trimIndent()
        val pairs = listOf(
            SectionKeys.CHIEF_COMPLAINT to "主诉",
            SectionKeys.HPI to "现病史",
            SectionKeys.PAST_HISTORY to "既往史"
        )
        val parsed = AiPolishClient.parseJsonBlockMap(raw, pairs)
        assertEquals("反复胸痛2小时", parsed[SectionKeys.CHIEF_COMPLAINT])
        assertEquals("患者2小时前无明显诱因出现胸痛。", parsed[SectionKeys.HPI])
        assertFalse("JSON null must not become literal 'null'", parsed.containsKey(SectionKeys.PAST_HISTORY))
    }

    @Test
    fun parseJsonBlockMapSelectsBestCandidateAmongMultipleJsonObjectsAndFlattensNestedObjects() {
        val raw = """
            先看状态：{"status": "ok"}
            实际病历拆分如下：
            {
              "chief_complaint": "发热伴咳嗽3天",
              "physical_exam": {
                "生命体征": "T 38.5℃，P 96次/分",
                "肺部": ["双肺呼吸音粗", "右下肺可闻及湿啰音"]
              }
            }
        """.trimIndent()
        val pairs = listOf(
            SectionKeys.CHIEF_COMPLAINT to "主诉",
            SectionKeys.PHYSICAL_EXAM to "体格检查"
        )
        val parsed = AiPolishClient.parseJsonBlockMap(raw, pairs)
        assertEquals("发热伴咳嗽3天", parsed[SectionKeys.CHIEF_COMPLAINT])
        val pe = parsed[SectionKeys.PHYSICAL_EXAM].orEmpty()
        assertTrue("Nested object keys should be flattened", pe.contains("生命体征：T 38.5℃，P 96次/分"))
        assertTrue("Nested array items should be flattened", pe.contains("右下肺可闻及湿啰音"))
    }
}
