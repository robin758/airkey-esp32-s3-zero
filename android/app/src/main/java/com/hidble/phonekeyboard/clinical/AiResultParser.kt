package com.hidble.phonekeyboard.clinical

import org.json.JSONArray
import org.json.JSONObject

/** 结构化分块解析结果：同时保留非空回填项与 AI 显式返回空串 "" 的分块键（供覆盖重填清空已转阴阳性块） */
data class ParsedBlockResult(
    val values: Map<String, String>,
    val explicitEmptyKeys: Set<String> = emptySet()
)

/**
 * 临床 AI 输出解析与清洗模块（纯 JVM 可测）：
 *  - 剥离推理模型 <think>...</think>（含截断未闭合思维链）；
 *  - 从 Markdown 围栏与自然语言混排文本中平衡提取最佳 JSON 对象，支持尾逗号与未转义换行的轻量修复；
 *  - 手机消费级 AI 忘记输出 JSON 而输出「【主诉】… / ### 主诉 …」分段时自动触发二级标题兜底解析；
 *  - 清除 Markdown 粗体/标题符号，供 API 直连与手机 AI App 接力共用。
 */
internal object AiResultParser {

    private val THINK_BLOCK_REGEX = Regex("(?is)<think>.*?</think>\\s*")
    private val FENCED_JSON_REGEX = Regex("(?is)```(?:json)?\\s*(\\{.*?\\})\\s*```")
    private val PRELIM_DX_HEADER_ONLY_REGEX = Regex("^(?:初步诊断|入院诊断|目前诊断|出院诊断)\\s*[:：]\\s*(?:[_—\\-–\\s]|【待核对】|（.*?）|\\(.*?\\))*$")
    private val PRELIM_DX_INLINE_PREFIX_REGEX = Regex("^(?:初步诊断|入院诊断)\\s*[:：]\\s*")
    private val TRAILING_COMMA_REGEX = Regex(",(\\s*[}\\]])")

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
    ): Map<String, String> = parseAdmissionJsonResultDetailed(content, targets).values

    fun parseAdmissionJsonResultDetailed(
        content: String,
        targets: List<AdmissionTargetBlock>
    ): ParsedBlockResult = runCatching {
        parseJsonBlockMapDetailed(content, targets.map { it.sectionKey to it.title })
    }.getOrDefault(ParsedBlockResult(emptyMap()))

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

    fun parseDailyCourseJsonResult(
        content: String,
        targets: List<CourseTargetBlock>
    ): Map<String, String> = runCatching {
        parseJsonBlockMap(content, targets.map { it.sectionKey to it.title })
    }.getOrDefault(emptyMap())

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

    /** 修复消费级 AI 常见 JSON 小毛病：字符串字面量内未转义的原始换行符与对象/数组末尾多余逗号 */
    internal fun repairCommonJsonGlitches(slice: String): String {
        val sb = StringBuilder(slice.length + 16)
        var inString = false
        var escaped = false
        for (i in slice.indices) {
            val ch = slice[i]
            if (inString) {
                if (escaped) {
                    sb.append(ch)
                    escaped = false
                } else {
                    when (ch) {
                        '\\' -> {
                            sb.append(ch)
                            escaped = true
                        }
                        '"' -> {
                            sb.append(ch)
                            inString = false
                        }
                        '\n' -> sb.append("\\n")
                        '\r' -> Unit
                        else -> sb.append(ch)
                    }
                }
            } else {
                if (ch == '"') inString = true
                sb.append(ch)
            }
        }
        return TRAILING_COMMA_REGEX.replace(sb.toString(), "$1")
    }

    private fun tryParseJsonObject(slice: String): JSONObject? =
        runCatching { JSONObject(slice) }.getOrNull()
            ?: runCatching { JSONObject(repairCommonJsonGlitches(slice)) }.getOrNull()

    fun parseJsonBlockMap(raw: String, keyTitlePairs: List<Pair<String, String>>): Map<String, String> =
        parseJsonBlockMapDetailed(raw, keyTitlePairs).values

    fun parseJsonBlockMapDetailed(
        raw: String,
        keyTitlePairs: List<Pair<String, String>>
    ): ParsedBlockResult {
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

        var bestResult = ParsedBlockResult(emptyMap())
        var bestScore = -1
        for (slice in candidates) {
            val obj = tryParseJsonObject(slice) ?: continue
            val mapped = linkedMapOf<String, String>()
            val emptyKeys = linkedSetOf<String>()
            keyTitlePairs.forEach { (key, title) ->
                val targetKey = key.ifBlank { title }
                val matchedProp = when {
                    key.isNotBlank() && obj.has(key) -> key
                    title.isNotBlank() && obj.has(title) -> title
                    else -> null
                } ?: return@forEach

                val rawProp = obj.opt(matchedProp)
                if (rawProp == null || rawProp == JSONObject.NULL) {
                    // JSON null 不转化为字面量 "null"，不写入 values
                    return@forEach
                }
                val value = flattenJsonValue(rawProp).trim()
                if (value.isEmpty()) {
                    emptyKeys += targetKey
                    if (title.isNotBlank()) emptyKeys += title
                } else {
                    val clean = stripSimpleMarkdown(value)
                    val finalVal = if (targetKey == SectionKeys.PRELIM_DX) cleanPrelimDxOutput(clean) else clean
                    if (finalVal.isNotEmpty()) {
                        mapped[targetKey] = finalVal
                    } else {
                        emptyKeys += targetKey
                    }
                }
            }
            val score = mapped.size * 10 + emptyKeys.size
            if (mapped.isNotEmpty() && score > bestScore) {
                bestScore = score
                bestResult = ParsedBlockResult(values = mapped, explicitEmptyKeys = emptyKeys)
                if (mapped.size + emptyKeys.size >= keyTitlePairs.size && mapped.size >= keyTitlePairs.size) break
            }
        }
        if (bestResult.values.isNotEmpty()) return bestResult

        // 二级兜底：当手机消费级 AI 忘记 JSON，直接输出「【主诉】… / ### 现病史 …」分段时按标题提取
        val headingFallback = parseHeadingFallback(stripped, keyTitlePairs)
        return ParsedBlockResult(values = headingFallback)
    }

    /** 二级标题兜底解析：匹配行首【标题】、### 标题、**标题**：或「标题：」格式 */
    private fun parseHeadingFallback(
        text: String,
        keyTitlePairs: List<Pair<String, String>>
    ): Map<String, String> {
        val validPairs = keyTitlePairs.filter { it.second.isNotBlank() }
        if (validPairs.isEmpty()) return emptyMap()
        val lines = text.replace("\r\n", "\n").lines()
        val sections = linkedMapOf<String, StringBuilder>()
        var currentKey: String? = null

        for (line in lines) {
            val trimmed = line.trim()
            val strippedMd = trimmed
                .removePrefix("###").removePrefix("##").removePrefix("#").trim()
                .replace("**", "")
                .trim()
            var matchedPair: Pair<String, String>? = null
            var inlineRemainder = ""

            for (pair in validPairs) {
                val title = pair.second
                val bracketTag = "【$title】"
                when {
                    strippedMd.startsWith(bracketTag) -> {
                        matchedPair = pair
                        inlineRemainder = strippedMd.removePrefix(bracketTag).trimStart(':', '：', ' ', '\t').trim()
                    }
                    strippedMd == title || strippedMd == "$title：" || strippedMd == "$title:" -> {
                        matchedPair = pair
                        inlineRemainder = ""
                    }
                    strippedMd.startsWith("$title：") || strippedMd.startsWith("$title:") -> {
                        matchedPair = pair
                        inlineRemainder = strippedMd.substring(title.length + 1).trim()
                    }
                }
                if (matchedPair != null) break
            }

            if (matchedPair != null) {
                val targetKey = matchedPair.first.ifBlank { matchedPair.second }
                currentKey = targetKey
                val sb = sections.getOrPut(targetKey) { StringBuilder() }
                if (inlineRemainder.isNotEmpty()) {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(inlineRemainder)
                }
            } else if (currentKey != null) {
                val sb = sections[currentKey] ?: continue
                if (trimmed.isNotEmpty() || sb.isNotEmpty()) {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(line.trimEnd())
                }
            }
        }

        if (sections.size < 2 && validPairs.size >= 3) {
            // 至少命中 2 个块标题才认为有效分段，避免普通报错/闲聊误解析
            return emptyMap()
        }
        val out = linkedMapOf<String, String>()
        sections.forEach { (k, sb) ->
            val clean = stripSimpleMarkdown(sb.toString())
            val finalVal = if (k == SectionKeys.PRELIM_DX) cleanPrelimDxOutput(clean) else clean
            if (finalVal.isNotEmpty() && finalVal != "\"\"" && finalVal != "无") {
                out[k] = finalVal
            }
        }
        return out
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

    private fun stripSimpleMarkdown(text: String): String =
        text.replace("**", "")
            .replace(Regex("(?m)^[ \\t]*#{1,6}[ \\t]+"), "")
            .trim()
}

internal fun JSONObject.optNullableString(key: String): String {
    if (!has(key) || isNull(key)) return ""
    return optString(key, "")
}
