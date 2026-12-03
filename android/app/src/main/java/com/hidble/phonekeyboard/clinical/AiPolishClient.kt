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
 * 零第三方依赖的 OpenAI / DeepSeek 兼容病历润色 HTTP 客户端。
 * 仅在用户主动点击「AI 润色」或「测试连接」时发起单次请求，绝不写入日志或泄露 API Key。
 */
object AiPolishClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 65_000

    fun resolveCompletionsUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return "${AiPolishStore.DEFAULT_BASE_URL}/chat/completions"
        return if (clean.endsWith("/chat/completions", ignoreCase = true)) {
            clean
        } else {
            "$clean/chat/completions"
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

        return callChatCompletions(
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
        return callChatCompletions(
            config = config,
            systemPrompt = "你是一个连通性测试助手。",
            userPrompt = "请仅回复 OK 两个字母。",
            maxTokens = 24
        ).map { reply ->
            "连接成功（模型 ${config.model} 响应：${reply.trim().take(24)}）"
        }
    }

    private suspend fun callChatCompletions(
        config: AiPolishConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int?
    ): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val endpoint = resolveCompletionsUrl(config.baseUrl)
            val url = URL(endpoint)
            conn = (url.openConnection() as HttpURLConnection).apply {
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
            val body = JSONObject().apply {
                put("model", config.model.trim())
                put("messages", messages)
                put("stream", false)
                // DeepSeek Reasoner 推理模型不建议传 temperature，普通对话模型用低温 0.2 降幻觉
                if (!config.model.contains("reasoner", ignoreCase = true)) {
                    put("temperature", config.temperature.toDouble())
                }
                if (maxTokens != null) {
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
                val apiMsg = runCatching {
                    JSONObject(rawResp).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                val friendly = when (code) {
                    401 -> "API Key 无效或未授权 (401)"
                    402 -> "API 账户余额不足 (402)"
                    404 -> "接口地址或模型名不存在 (404)"
                    429 -> "请求过于频繁或触发限流，请稍后再试 (429)"
                    else -> "服务返回错误 ($code)"
                }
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
            Result.failure(IllegalStateException("AI 响应超时，请稍后重试或换用非推理模型"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("润色失败：${e.message ?: "网络或解析异常"}"))
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun cleanModelOutput(raw: String): String {
        var text = raw.replace("\r\n", "\n").trim()
        // 剥离模型偶发输出的代码块围栏
        if (text.startsWith("```")) {
            val firstNl = text.indexOf('\n')
            if (firstNl > 0) text = text.substring(firstNl + 1)
            if (text.endsWith("```")) text = text.dropLast(3)
        }
        return text.trim()
    }
}
