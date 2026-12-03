package com.hidble.phonekeyboard.clinical

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

data class AdmissionTargetBlock(
    val sectionKey: String,
    val title: String,
    val templateHint: String,
    val isTemplateStandardized: Boolean
)

data class CourseTargetBlock(
    val sectionKey: String,
    val title: String,
    val templateHint: String
)

/**
 * 零第三方依赖的 OpenAI / DeepSeek 兼容临床 AI 引擎：
 *  - 全部 5 个业务场景的提示词与规则均实时读取自「AI 配置」（`AiPolishConfig`），完全透明且可自由编辑；
 *  - 支持 `GET /models` 动态拉取模型、思考强度透传及 HTTP 400 无感降级重试，绝不泄露 API Key。
 */
object AiPolishClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 90_000

    fun resolveCompletionsUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return "${AiPolishStore.DEFAULT_BASE_URL}/chat/completions"
        return if (clean.endsWith("/chat/completions", ignoreCase = true)) {
            clean
        } else {
            "$clean/chat/completions"
        }
    }

    fun resolveModelsUrl(baseUrl: String): String {
        var clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return "${AiPolishStore.DEFAULT_BASE_URL}/models"
        if (clean.endsWith("/chat/completions", ignoreCase = true)) {
            clean = clean.removeSuffix("/chat/completions").trimEnd('/')
        }
        return if (clean.endsWith("/models", ignoreCase = true)) clean else "$clean/models"
    }

    /** 拉取当前服务商可用模型列表（OpenAI / DeepSeek 标准 `GET /models`） */
    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        if (apiKey.trim().isEmpty()) {
            return@withContext Result.failure(IllegalStateException("请先填入 API Key 后再获取模型列表"))
        }
        var conn: HttpURLConnection? = null
        try {
            val endpoint = resolveModelsUrl(baseUrl)
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = 20_000
                doInput = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawResp = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                val apiMsg = extractErrorMessage(rawResp)
                val friendly = mapHttpError(code)
                val detail = if (apiMsg.isNotBlank()) "$friendly：${apiMsg.take(100)}" else friendly
                return@withContext Result.failure(IllegalStateException(detail))
            }

            val json = JSONObject(rawResp)
            val dataArr = json.optJSONArray("data") ?: JSONArray()
            val models = buildList {
                for (i in 0 until dataArr.length()) {
                    val item = dataArr.optJSONObject(i) ?: continue
                    val id = item.optString("id").trim()
                    if (id.isNotEmpty()) add(id)
                }
            }.distinct().sorted()

            if (models.isEmpty()) {
                Result.failure(IllegalStateException("接口返回成功但未列出可用模型，请手动输入模型名"))
            } else {
                Result.success(models)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            Result.failure(IllegalStateException("无法连接服务器，请检查手机网络或 Base URL"))
        } catch (e: SocketTimeoutException) {
            Result.failure(IllegalStateException("获取模型超时，请检查网络后重试"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("获取模型失败：${e.message ?: "解析异常"}"))
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    /** 场景 ①：极简 / 快速输入润色（读取「AI 配置」里的 quickPolishPrompt） */
    suspend fun polishQuickText(
        config: AiPolishConfig,
        rawText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("输入框为空，请先输入或粘贴需要润色的文字"))
        }
        val rule = config.quickPolishPrompt.trim()
        val userContent = if (rule.isNotEmpty()) "$rule\n\n$clean" else clean
        val messages = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt.trim()))
            }
            put(JSONObject().put("role", "user").put("content", userContent))
        }
        callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = null,
            readTimeoutMs = READ_TIMEOUT_MS
        )
    }

    /**
     * 场景 ② & ⑤（含单块首程依入院生成）：
     * - 鉴别诊断块：读取 `config.ddxPrompt` + 患者入院信息 + 医生口述病名；
     * - 病例特点/初步诊断/诊断依据（空正文且已有入院信息）：读取 `config.firstCoursePrompt` + 入院信息 + 模板参考；
     * - 其余任意分块（含诊疗计划）：读取 `config.blockPolishPrompt` + 模板参考 + 质控要点 + 原始草稿。
     */
    suspend fun polishClinicalBlock(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String,
        sectionKey: String = SectionKeys.FREE,
        admissionContext: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val draft = rawDraft.trim()
        val hasAdm = admissionContext.isNotBlank()
        val isDdx = sectionKey == SectionKeys.DDX || blockTitle.contains("鉴别诊断")
        val isFromAdmissionCapable = sectionKey in setOf(
            SectionKeys.CASE_SUMMARY,
            SectionKeys.PRELIM_DX,
            SectionKeys.DX_BASIS
        )

        if (draft.isEmpty() && !(hasAdm && (isDdx || isFromAdmissionCapable))) {
            return@withContext Result.failure(IllegalStateException("请先输入或语音听写正文后再点击 AI 润色"))
        }

        val userPrompt = buildString {
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine("【当前病历模块】$blockTitle")
            if (isDdx) {
                if (hasAdm) {
                    appendLine()
                    appendLine("【患者入院病史与检查信息】")
                    appendLine(admissionContext.trim())
                }
                if (draft.isNotEmpty()) {
                    appendLine()
                    appendLine("【医生口述拟鉴别疾病 / 思路】")
                    appendLine(draft)
                }
                val rule = config.ddxPrompt.trim()
                if (rule.isNotEmpty()) {
                    appendLine()
                    appendLine("【鉴别诊断规则】")
                    appendLine(rule)
                }
            } else if (draft.isEmpty() && isFromAdmissionCapable && hasAdm) {
                appendLine()
                appendLine("【患者入院记录信息】")
                appendLine(admissionContext.trim())
                if (templateHint.isNotBlank()) {
                    appendLine()
                    appendLine("【本模块模板参考】")
                    appendLine(templateHint.trim())
                }
                if (qcItems.isNotEmpty()) {
                    appendLine()
                    appendLine("【临床质控要点】")
                    qcItems.forEachIndexed { idx, tip -> appendLine("${idx + 1}. $tip") }
                }
                val rule = config.firstCoursePrompt.trim()
                if (rule.isNotEmpty()) {
                    appendLine()
                    appendLine("【生成规则】")
                    appendLine(rule)
                }
                appendLine()
                appendLine("本次请仅输出「$blockTitle」这一模块的纯文本正文（不要 Markdown 井号、星号或多余解释）。")
            } else {
                if (hasAdm && (isFromAdmissionCapable || sectionKey == SectionKeys.ROUND_ANALYSIS)) {
                    appendLine()
                    appendLine("【参考：患者入院信息】")
                    appendLine(admissionContext.trim())
                }
                if (templateHint.isNotBlank()) {
                    appendLine()
                    appendLine("【模板参考提示】")
                    appendLine(templateHint.trim())
                }
                if (qcItems.isNotEmpty()) {
                    appendLine()
                    appendLine("【临床质控要点】")
                    qcItems.forEachIndexed { idx, tip -> appendLine("${idx + 1}. $tip") }
                }
                appendLine()
                appendLine("【医生原始语音/草稿】")
                appendLine(draft)
                val rule = config.blockPolishPrompt.trim()
                if (rule.isNotEmpty()) {
                    appendLine()
                    appendLine("【润色规则】")
                    appendLine(rule)
                }
            }
        }

        val messages = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt.trim()))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = null,
            readTimeoutMs = READ_TIMEOUT_MS
        )
    }

    /** 场景 ③：入院统一采集 → AI 拆解填入各块（读取 `config.admissionSplitPrompt` + 自动附带填回协议） */
    suspend fun parseAdmissionCapture(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val capture = rawCapture.trim()
        if (capture.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("请先在统一语音采集框中输入或粘贴病史内容"))
        }

        val userPrompt = buildString {
            appendLine("【任务】将医生一次性语音录入的入院采集记录，拆解并填入下方各入院病历分块。")
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine()
            appendLine("【医生一次性采集的原始病史与查体记录】")
            appendLine(capture)
            appendLine()
            appendLine("【目标分块清单与各块参考模板】")
            targets.forEachIndexed { idx, t ->
                val modeTag = if (t.isTemplateStandardized) "【模板特异性前置块】" else "【忠实提炼块】"
                appendLine("${idx + 1}. key=\"${t.sectionKey}\" 名称=「${t.title}」 $modeTag")
                if (t.templateHint.isNotBlank()) {
                    appendLine("   参考模板：${t.templateHint.replace("\n", " / ")}")
                }
            }
            val rule = config.admissionSplitPrompt.trim()
            if (rule.isNotEmpty()) {
                appendLine()
                appendLine("【拆解与书写规则】")
                appendLine(rule)
            }
            appendLine()
            appendLine("【程序自动填回格式要求】严格仅输出一个合法的 JSON 对象，键名为上述每个分块的 key（如 \"chief_complaint\"、\"hpi\"、\"past_history\" 等），键值为纯文本正文（不要在正文里使用 Markdown # 或 **，不要在 JSON 外输出任何解释）。")
        }

        val messages = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt.trim()))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val rawRes = callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = null,
            readTimeoutMs = READ_TIMEOUT_MS
        )
        rawRes.mapCatching { content ->
            val map = parseJsonBlockMap(content, targets.map { it.sectionKey to it.title })
            if (map.isEmpty()) error("AI 返回格式未能解析出分块内容，请重试或检查拆块提示词")
            map
        }
    }

    /** 场景 ④：首次病程联动入院记录一键生成「病例特点 / 初步诊断 / 诊断依据」（读取 `config.firstCoursePrompt`） */
    suspend fun generateFirstCourseFromAdmission(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        admissionSummary: String,
        targets: List<CourseTargetBlock>
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val summary = admissionSummary.trim()
        if (summary.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("当前患者尚未录入入院记录（或入院统一采集内容），请先完善入院病史"))
        }

        val userPrompt = buildString {
            appendLine("【任务】依据该患者的入院记录，生成首次病程记录核心分块（病例特点、初步诊断、诊断依据；诊疗计划保持留空）。")
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine()
            appendLine("【患者入院记录信息】")
            appendLine(summary)
            appendLine()
            appendLine("【需要生成的首次病程目标分块】")
            targets.forEachIndexed { idx, t ->
                appendLine("${idx + 1}. key=\"${t.sectionKey}\" 名称=「${t.title}」")
                if (t.templateHint.isNotBlank()) {
                    appendLine("   参考要求：${t.templateHint.replace("\n", " / ")}")
                }
            }
            val rule = config.firstCoursePrompt.trim()
            if (rule.isNotEmpty()) {
                appendLine()
                appendLine("【首程生成规则】")
                appendLine(rule)
            }
            appendLine()
            appendLine("【程序自动填回格式要求】严格仅输出一个合法的 JSON 对象，键名为上述每个分块的 key（\"case_summary\"、\"prelim_dx\"、\"dx_basis\"），键值为纯文本正文（不要 Markdown # 或 **，不要输出 JSON 以外的解释）。")
        }

        val messages = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt.trim()))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val rawRes = callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = null,
            readTimeoutMs = READ_TIMEOUT_MS
        )
        rawRes.mapCatching { content ->
            val map = parseJsonBlockMap(content, targets.map { it.sectionKey to it.title })
            if (map.isEmpty()) error("AI 返回格式未能解析出首程分块，请重试")
            map
        }
    }

    /** 发送极简连通性测试请求（验证 Base URL、API Key、Model 与当前思考强度配置可用） */
    suspend fun testConnection(config: AiPolishConfig): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请完整填写 Base URL、API Key 和模型名称"))
        }
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "user").put("content", "请只回复：OK"))
        }
        val res = callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = 32,
            readTimeoutMs = 25_000
        )
        res.map { reply ->
            val effortTag = if (config.thinkingEffort == ThinkingEffort.DEFAULT) "" else " · 思考：${config.thinkingEffort.label}"
            "连接成功（${config.model}$effortTag，响应：${reply.take(24)}）"
        }
    }

    private fun parseJsonBlockMap(raw: String, keyTitlePairs: List<Pair<String, String>>): Map<String, String> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return emptyMap()
        val obj = JSONObject(cleaned.substring(start, end + 1))
        val result = linkedMapOf<String, String>()
        keyTitlePairs.forEach { (key, title) ->
            val value = when {
                key.isNotBlank() && obj.has(key) -> obj.optString(key)
                title.isNotBlank() && obj.has(title) -> obj.optString(title)
                else -> ""
            }.trim()
            if (value.isNotEmpty()) {
                val targetKey = key.ifBlank { title }
                result[targetKey] = stripSimpleMarkdown(value)
            }
        }
        return result
    }

    private fun stripSimpleMarkdown(text: String): String =
        text.replace("**", "").trim()

    private fun callChatCompletionsWithFallback(
        config: AiPolishConfig,
        messages: JSONArray,
        maxTokens: Int?,
        readTimeoutMs: Int
    ): Result<String> {
        val firstAttempt = executeChatRequest(
            config = config,
            messages = messages,
            maxTokens = maxTokens,
            readTimeoutMs = readTimeoutMs,
            includeThinkingParams = config.thinkingEffort != ThinkingEffort.DEFAULT
        )
        if (firstAttempt.isSuccess) return firstAttempt

        val err = firstAttempt.exceptionOrNull()
        val shouldRetryWithoutThinking = config.thinkingEffort != ThinkingEffort.DEFAULT &&
            err is HttpStatusException &&
            err.httpCode == 400
        if (shouldRetryWithoutThinking) {
            return executeChatRequest(
                config = config,
                messages = messages,
                maxTokens = maxTokens,
                readTimeoutMs = readTimeoutMs,
                includeThinkingParams = false
            )
        }
        return firstAttempt
    }

    private class HttpStatusException(val httpCode: Int, message: String) : IllegalStateException(message)

    private fun executeChatRequest(
        config: AiPolishConfig,
        messages: JSONArray,
        maxTokens: Int?,
        readTimeoutMs: Int,
        includeThinkingParams: Boolean
    ): Result<String> {
        var conn: HttpURLConnection? = null
        return try {
            val endpoint = resolveCompletionsUrl(config.baseUrl)
            val isReasonerModel = config.model.contains("reasoner", ignoreCase = true) ||
                config.model.contains("r1", ignoreCase = true)
            val isDeepSeekHost = config.baseUrl.contains("deepseek.com", ignoreCase = true)
            val thinkingActive = includeThinkingParams &&
                config.thinkingEffort != ThinkingEffort.DEFAULT &&
                config.thinkingEffort != ThinkingEffort.NONE

            val body = JSONObject().apply {
                put("model", config.model.trim())
                put("messages", messages)
                put("stream", false)
                if (!isReasonerModel && !thinkingActive) {
                    put("temperature", config.temperature.toDouble())
                }
                if (maxTokens != null && !isReasonerModel && !thinkingActive) {
                    put("max_tokens", maxTokens)
                }
                if (includeThinkingParams && config.thinkingEffort != ThinkingEffort.DEFAULT) {
                    put("reasoning_effort", config.thinkingEffort.id)
                    if (isDeepSeekHost) {
                        val thinkingType = if (config.thinkingEffort == ThinkingEffort.NONE) "disabled" else "enabled"
                        put("thinking", JSONObject().put("type", thinkingType))
                    }
                }
            }

            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = readTimeoutMs
                doInput = true
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
            }
            conn.outputStream.use { os ->
                os.write(body.toString().toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawResp = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                val apiMsg = extractErrorMessage(rawResp)
                val friendly = mapHttpError(code)
                val detail = if (apiMsg.isNotBlank()) "$friendly：${apiMsg.take(120)}" else friendly
                return Result.failure(HttpStatusException(code, detail))
            }

            val json = JSONObject(rawResp)
            val choices = json.optJSONArray("choices")
            val firstChoice = choices?.optJSONObject(0)
            val messageObj = firstChoice?.optJSONObject("message")
            val content = messageObj?.optString("content").orEmpty().trim()
            if (content.isEmpty()) {
                Result.failure(IllegalStateException("AI 返回正文为空，请重试或更换模型"))
            } else {
                Result.success(content)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            Result.failure(IllegalStateException("无法连接 AI 服务器，请检查手机网络或 Base URL"))
        } catch (e: SocketTimeoutException) {
            Result.failure(IllegalStateException("AI 响应超时，请稍后重试或调低思考强度"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("AI 请求失败：${e.message ?: "网络或解析异常"}"))
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun mapHttpError(code: Int): String = when (code) {
        400 -> "请求参数无效 (HTTP 400)"
        401 -> "API Key 无效或未授权 (HTTP 401)"
        402 -> "账户余额不足 (HTTP 402)"
        403 -> "无权限访问该模型 (HTTP 403)"
        404 -> "接口路径或模型名不存在 (HTTP 404)"
        429 -> "请求过于频繁或触发限流 (HTTP 429)"
        in 500..599 -> "AI 服务端繁忙 (HTTP $code)"
        else -> "HTTP $code 错误"
    }

    private fun extractErrorMessage(raw: String): String = runCatching {
        val obj = JSONObject(raw)
        obj.optJSONObject("error")?.optString("message").orEmpty()
            .ifBlank { obj.optString("message") }
    }.getOrDefault("")
}
