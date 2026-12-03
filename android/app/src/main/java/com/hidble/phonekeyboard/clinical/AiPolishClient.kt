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

/**
 * 零第三方依赖的 OpenAI / DeepSeek 兼容病历润色 HTTP 客户端：
 *  - 支持 `GET /models` 动态拉取可用模型列表；
 *  - 支持思考强度（`reasoning_effort` / DeepSeek `thinking`）并在不支持该参数的端点上自动降级重试；
 *  - 仅在用户主动操作时发起请求，绝不写入日志或泄露 API Key。
 */
object AiPolishClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 75_000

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

    suspend fun polishClinicalBlock(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String
    ): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请先在「设置 → AI 病历润色设置」中填入 API Key"))
        }
        if (rawDraft.isBlank()) {
            return Result.failure(IllegalArgumentException("下方正文框为空，请先语音输入或输入草稿后再润色"))
        }

        val userPrompt = buildString {
            appendLine("【科室与疾病谱】$deptDiseaseLabel")
            appendLine("【当前病历分块】$blockTitle")
            if (templateHint.isNotBlank()) {
                appendLine()
                appendLine("【上方模板参考提示（仅作结构与规范表达参考，严禁把范例中的虚构数值抄入正文）】")
                appendLine(templateHint.trim())
            }
            if (qcItems.isNotEmpty()) {
                appendLine()
                appendLine("【该分块质控要点】")
                qcItems.forEachIndexed { idx, tip ->
                    appendLine("${idx + 1}. $tip")
                }
            }
            appendLine()
            appendLine("【医生原始口述草稿（请严格忠于以下事实润色，勿凭空编造未提及内容）】")
            append(rawDraft.trim())
        }

        return callChatCompletionsWithFallback(
            config = config,
            systemPrompt = config.systemPrompt.ifBlank { AiPolishStore.DEFAULT_SYSTEM_PROMPT },
            userPrompt = userPrompt,
            maxTokens = null
        ).map { cleanModelOutput(it) }
    }

    suspend fun testConnection(config: AiPolishConfig): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请先填写完整的 Base URL、API Key 与模型名称"))
        }
        return callChatCompletionsWithFallback(
            config = config,
            systemPrompt = "你是一个连通性测试助手。",
            userPrompt = "请仅回复 OK 两个字母。",
            maxTokens = 32
        ).map { reply ->
            val effortTag = if (config.thinkingEffort == ThinkingEffort.DEFAULT) "" else " · 思考:${config.thinkingEffort.label}"
            "连接成功（${config.model}$effortTag，响应：${reply.trim().take(20)}）"
        }
    }

    private suspend fun callChatCompletionsWithFallback(
        config: AiPolishConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int?
    ): Result<String> {
        val includeThinkingParams = config.thinkingEffort != ThinkingEffort.DEFAULT
        val first = callChatCompletionsOnce(
            config = config,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            maxTokens = maxTokens,
            includeThinkingParams = includeThinkingParams
        )
        // 若用户选了特定思考强度，但当前模型/中转不支持 reasoning_effort 或 thinking 字段返回 400，则自动无感降级重试一次
        if (first.isFailure && includeThinkingParams) {
            val msg = first.exceptionOrNull()?.message.orEmpty()
            val unsupportedThinking = msg.contains("400") && (
                msg.contains("reasoning", ignoreCase = true) ||
                    msg.contains("thinking", ignoreCase = true) ||
                    msg.contains("unknown", ignoreCase = true) ||
                    msg.contains("invalid", ignoreCase = true) ||
                    msg.contains("not support", ignoreCase = true)
                )
            if (unsupportedThinking) {
                return callChatCompletionsOnce(
                    config = config,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    maxTokens = maxTokens,
                    includeThinkingParams = false
                )
            }
        }
        return first
    }

    private suspend fun callChatCompletionsOnce(
        config: AiPolishConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int?,
        includeThinkingParams: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val endpoint = resolveCompletionsUrl(config.baseUrl)
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
            }

            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", userPrompt))
            }
            val isReasoningModel = config.model.contains("reasoner", ignoreCase = true)
            val isDeepSeekHost = config.baseUrl.contains("deepseek.com", ignoreCase = true)
            val activeThinking = includeThinkingParams &&
                config.thinkingEffort in setOf(ThinkingEffort.LOW, ThinkingEffort.MEDIUM, ThinkingEffort.HIGH)

            val body = JSONObject().apply {
                put("model", config.model.trim())
                put("messages", messages)
                put("stream", false)
                if (!isReasoningModel && !activeThinking) {
                    put("temperature", config.temperature.toDouble())
                }
                if (includeThinkingParams) {
                    put("reasoning_effort", config.thinkingEffort.id)
                    if (isDeepSeekHost) {
                        val tType = if (config.thinkingEffort == ThinkingEffort.NONE) "disabled" else "enabled"
                        put("thinking", JSONObject().put("type", tType))
                    }
                }
                if (maxTokens != null && !isReasoningModel && !activeThinking) {
                    put("max_tokens", maxTokens)
                }
            }

            conn.outputStream.use { out ->
                out.write(body.toString().toByteArray(Charsets.UTF_8))
                out.flush()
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
                return@withContext Result.failure(IllegalStateException(detail))
            }

            val json = JSONObject(rawResp)
            val choices = json.optJSONArray("choices")
            val content = choices
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()

            if (content.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI 返回内容为空，请重试"))
            }
            Result.success(content)
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            Result.failure(IllegalStateException("无法连接服务器，请检查手机网络或 Base URL"))
        } catch (e: SocketTimeoutException) {
            Result.failure(IllegalStateException("AI 响应超时，请稍后重试或调低思考强度"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("润色失败：${e.message ?: "网络或解析异常"}"))
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun extractErrorMessage(rawResp: String): String = runCatching {
        JSONObject(rawResp).optJSONObject("error")?.optString("message").orEmpty()
    }.getOrDefault("")

    private fun mapHttpError(code: Int): String = when (code) {
        400 -> "请求参数不被接口接受 (400)"
        401 -> "API Key 无效或未授权 (401)"
        402 -> "API 账户余额不足 (402)"
        404 -> "接口地址或模型名不存在 (404)"
        429 -> "请求过于频繁或触发限流，请稍后再试 (429)"
        else -> "服务返回错误 ($code)"
    }

    private fun cleanModelOutput(raw: String): String {
        var text = raw.replace("\r\n", "\n").trim()
        if (text.startsWith("```")) {
            val firstNl = text.indexOf('\n')
            if (firstNl > 0) text = text.substring(firstNl + 1)
            if (text.endsWith("```")) text = text.dropLast(3)
        }
        return text.trim()
    }
}
