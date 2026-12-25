package com.hidble.phonekeyboard.clinical

import org.json.JSONArray
import org.json.JSONObject

/**
 * 临床 AI 输出解析与清洗模块（纯 JVM 可测）：
 *  - 剥离推理模型 <think>...</think>（含截断未闭合思维链）；
 *  - 从 Markdown 围栏与自然语言混排文本中平衡提取最佳 JSON 对象并兼容数组/嵌套对象/null；
 *  - 清除 Markdown 粗体/标题符号，供 API 直连与手机 AI App 接力共用。
 */
internal object AiResultParser {

    private val THINK_BLOCK_REGEX = Regex("(?is)<think>.*?</think>\\s*")
    private val FENCED_JSON_REGEX = Regex("(?is)```(?:json)?\\s*(\\{.*?\\})\\s*```")
    private val PRELIM_DX_HEADER_ONLY_REGEX = Regex("^(?:初步诊断|入院诊断|目前诊断|出院诊断)\\s*[:：]\\s*(?:[_—\\-–\\s]|【待核对】|（.*?）|\\(.*?\\))*$")
    private val PRELIM_DX_INLINE_PREFIX_REGEX = Regex("^(?:初步诊断|入院诊断)\\s*[:：]\\s*")

    /** 清洗「初步诊断」输出：剔除 AI 多余生成的“初步诊断：/入院诊断：”前缀行及空壳栏位，只保留纯净诊断清单 */
    fun cleanPrelimDxOutput(raw: String): String {
        val lines = raw.replace("\r\n", "\n").lines()
        val kept = ArrayList<String>(lines.size)
        for (line in lines) {
            val t = line.trim()
            if (t.isEmpty()) continue
            if (PRELIM_DX_HEADER_ONLY_REGEX.matches(t)) continue
            val stripped = if (kept.isEmpty()) PRELIM_DX_INLINE_PREFIX_REGEX.replaceFirst(t, "").trim() else t
            if (stripped.isNotEmpty()) {
                kept += stripped
            }
        }
        return kept.joinToString("\n").trim()
    }

    fun stripThinkingTags(raw: String): String {
        var text = THINK_BLOCK_REGEX.replace(raw, "").trim()
        if (text.contains("</think>", ignoreCase = true)) {
            text = text.substringAfterLast("</think>").trim()
        }
        val unclosedIdx = text.indexOf("<think>", ignoreCase = true)
        if (unclosedIdx >= 0) {
            text = text.substring(0, unclosedIdx).trim()
        }
        return text
    }

    fun cleanPlainAiText(raw: String): String =
        stripSimpleMarkdown(stripThinkingTags(raw))

    fun parseAdmissionJsonResult(
        content: String,
        targets: List<AdmissionTargetBlock>
    ): Map<String, String> = runCatching {
        parseJsonBlockMap(content, targets.map { it.sectionKey to it.title })
    }.getOrDefault(emptyMap())

    fun parseFirstCourseJsonResult(
        content: String,
        targets: List<CourseTargetBlock>,
        fixedPrelimDx: String = ""
    ): Map<String, String> {
        val lockedDx = fixedPrelimDx.trim()
        val effectiveTargets = if (lockedDx.isNotEmpty()) {
            targets.filterNot { it.sectionKey == SectionKeys.PRELIM_DX }
        } else {
            targets
        }.ifEmpty { targets }
        val parsed = runCatching {
            parseJsonBlockMap(content, effectiveTargets.map { it.sectionKey to it.title })
        }.getOrDefault(emptyMap())
        if (parsed.isEmpty()) return emptyMap()
        val merged = parsed.toMutableMap()
        if (lockedDx.isNotEmpty()) {
            merged[SectionKeys.PRELIM_DX] = lockedDx
        }
        return merged
    }

    private fun extractAllBalancedJsonObjects(text: String): List<String> {
        val slices = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var start = -1
        for (i in text.indices) {
            val ch = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> if (depth > 0) inString = true
                '{' -> {
                    if (depth == 0) start = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && start >= 0) {
                            slices += text.substring(start, i + 1)
                            start = -1
                        }
                    }
                }
            }
        }
        return slices
    }

    fun parseJsonBlockMap(raw: String, keyTitlePairs: List<Pair<String, String>>): Map<String, String> {
        val stripped = stripThinkingTags(raw)
        val candidates = linkedSetOf<String>()
        FENCED_JSON_REGEX.findAll(stripped).forEach { m ->
            val inner = m.groupValues.getOrNull(1)?.trim().orEmpty()
            if (inner.isNotEmpty()) {
                candidates += inner
                extractAllBalancedJsonObjects(inner).forEach { candidates += it }
            }
        }
        val cleaned = stripped
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        extractAllBalancedJsonObjects(cleaned).forEach { candidates += it }

        var bestMap: Map<String, String> = emptyMap()
        for (slice in candidates) {
            val obj = runCatching { JSONObject(slice) }.getOrNull() ?: continue
            val mapped = linkedMapOf<String, String>()
            keyTitlePairs.forEach { (key, title) ->
                val value = when {
                    key.isNotBlank() && obj.has(key) -> obj.optFlexibleText(key)
                    title.isNotBlank() && obj.has(title) -> obj.optFlexibleText(title)
                    else -> ""
                }.trim()
                if (value.isNotEmpty()) {
                    val targetKey = key.ifBlank { title }
                    val clean = stripSimpleMarkdown(value)
                    val finalVal = if (targetKey == SectionKeys.PRELIM_DX) cleanPrelimDxOutput(clean) else clean
                    if (finalVal.isNotEmpty()) {
                        mapped[targetKey] = finalVal
                    }
                }
            }
            if (mapped.size > bestMap.size) {
                bestMap = mapped
                if (bestMap.size >= keyTitlePairs.size) break
            }
        }
        return bestMap
    }

    private fun flattenJsonValue(raw: Any?): String = when (raw) {
        null, JSONObject.NULL -> ""
        is String -> raw.trim()
        is JSONArray -> buildList {
            for (i in 0 until raw.length()) {
                val item = flattenJsonValue(raw.opt(i))
                if (item.isNotEmpty()) add(item)
            }
        }.joinToString("\n")
        is JSONObject -> buildList {
            val keys = raw.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = flattenJsonValue(raw.opt(k))
                if (v.isNotEmpty()) {
                    add(if (k.isNotBlank()) "$k：$v" else v)
                }
            }
        }.joinToString("\n")
        else -> raw.toString().trim()
    }

    private fun JSONObject.optFlexibleText(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return flattenJsonValue(opt(key))
    }

    private fun stripSimpleMarkdown(text: String): String =
        text.replace("**", "")
            .replace(Regex("(?m)^[ \\t]*#{1,6}[ \\t]+"), "")
            .trim()
}

internal fun JSONObject.optNullableString(key: String): String {
    if (!has(key) || isNull(key)) return ""
    return optString(key, "")
}
