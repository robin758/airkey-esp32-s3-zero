package com.hidble.phonekeyboard.clinical

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 临床 AI HTTP 传输层：
 *  - 零第三方依赖，仅通过 HttpURLConnection 走强制 HTTPS（禁止重定向与明文 HTTP）；
 *  - 支持协程取消即时在独立后台线程断开底层 Socket，彻底避免主线程 NetworkOnMainThreadException 及 90s 线程挂起；
 *  - 支持 GET /models 动态拉取模型、服务商精细化思考参数透传、2MB 响应体上限防护及 HTTP 400 无感降级重试。
 */
internal object AiHttpTransport {

    const val CONNECT_TIMEOUT_MS = 15_000
    const val READ_TIMEOUT_MS = 90_000
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024

    private val SUFFIX_COMPLETIONS_REGEX = Regex("/chat/completions$", RegexOption.IGNORE_CASE)
    private val REASONER_MODEL_REGEX = Regex("(?i)(reasoner|\\br1\\b|qwq|\\bo1\\b|\\bo3\\b|\\bo4\\b)")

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
        if (SUFFIX_COMPLETIONS_REGEX.containsMatchIn(clean)) {
            clean = clean.replace(SUFFIX_COMPLETIONS_REGEX, "").trimEnd('/')
        }
        return if (clean.endsWith("/models", ignoreCase = true)) clean else "$clean/models"
    }

    fun isReasonerModelName(model: String): Boolean =
        REASONER_MODEL_REGEX.containsMatchIn(model)

    fun hostMatchesSuffix(endpoint: String, domain: String): Boolean {
        val host = runCatching { URL(endpoint).host.lowercase() }.getOrDefault("")
        if (host.isBlank()) return false
        val target = domain.lowercase()
        return host == target || host.endsWith(".$target")
    }

    fun validateApiKeyHeader(rawKey: String): String {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("请先填入 API Key")
        }
        if (trimmed.any { it.code !in 0x21..0x7E }) {
            throw IllegalStateException("API Key 包含非法空白、换行或非 ASCII 字符，请重新粘贴")
        }
        return trimmed
    }

    fun buildChatMessages(payload: AiPromptPayload): JSONArray = JSONArray().apply {
        if (payload.systemPrompt.isNotBlank()) {
            put(JSONObject().put("role", "system").put("content", payload.systemPrompt))
        }
        put(JSONObject().put("role", "user").put("content", payload.userPrompt))
    }

    private fun openValidatedHttpConnection(endpoint: String): HttpURLConnection {
        val parsed = runCatching { URL(endpoint) }.getOrElse {
            throw IllegalStateException("Base URL 格式无效，请以 https:// 开头")
        }
        val proto = parsed.protocol.lowercase()
        if (proto == "http") {
            throw IllegalStateException("Android 禁止明文 HTTP，请改用 https:// 开头的接口地址")
        }
        if (proto != "https") {
            throw IllegalStateException("仅支持 https:// 协议接口地址")
        }
        if (parsed.host.isNullOrBlank()) {
            throw IllegalStateException("Base URL 缺少有效主机名，请检查接口地址")
        }
        val rawConn = parsed.openConnection()
        val conn = rawConn as? HttpURLConnection
            ?: throw IllegalStateException("无法创建 HTTP 连接，请检查 Base URL")
        conn.instanceFollowRedirects = false
        return conn
    }

    private fun readStreamLimited(stream: InputStream?): String {
        if (stream == null) return ""
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                if (total > MAX_RESPONSE_BYTES) {
                    throw IllegalStateException("AI 响应体超过 2 MB 上限")
                }
                out.write(buf, 0, n)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private suspend fun <T> runCancellableHttp(
        block: ((HttpURLConnection) -> Unit) -> T
    ): T = withContext(Dispatchers.IO) {
        val connRef = AtomicReference<HttpURLConnection?>(null)
        val cancelled = AtomicBoolean(false)
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation {
                cancelled.set(true)
                val toClose = connRef.getAndSet(null)
                if (toClose != null) {
                    Thread({ runCatching { toClose.disconnect() } }, "airkey-http-cancel").apply {
                        isDaemon = true
                        start()
                    }
                }
            }
            val registerConn: (HttpURLConnection) -> Unit = { conn ->
                if (cancelled.get()) {
                    runCatching { conn.disconnect() }
                    throw CancellationException("AI HTTP request cancelled before connect")
                }
                connRef.set(conn)
                if (cancelled.get()) {
                    runCatching { connRef.getAndSet(null)?.disconnect() }
                    throw CancellationException("AI HTTP request cancelled")
                }
            }
            try {
                if (cancelled.get()) {
                    throw CancellationException("AI HTTP request cancelled")
                }
                val result = block(registerConn)
                if (cancelled.get()) {
                    runCatching { connRef.getAndSet(null)?.disconnect() }
                    throw CancellationException("AI HTTP request cancelled")
                } else if (cont.isActive) {
                    cont.resume(result)
                }
            } catch (e: Throwable) {
                if (cont.isActive) cont.resumeWithException(e)
            } finally {
                runCatching { connRef.getAndSet(null)?.disconnect() }
            }
        }
    }

    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> {
        if (apiKey.trim().isEmpty()) {
            return Result.failure(IllegalStateException("请先填入 API Key 后再获取模型列表"))
        }
        return try {
            val cleanKey = validateApiKeyHeader(apiKey)
            val models = runCancellableHttp { registerConn ->
                val endpoint = resolveModelsUrl(baseUrl)
                val conn = openValidatedHttpConnection(endpoint).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = 20_000
                    doInput = true
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer $cleanKey")
                }
                registerConn(conn)
                val code = conn.responseCode
                if (code in 300..399) {
                    throw IllegalStateException("接口返回重定向 (HTTP $code)，请填写最终 https:// 接口地址")
                }
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val rawResp = readStreamLimited(stream)

                if (code !in 200..299) {
                    val apiMsg = extractErrorMessage(rawResp)
                    val friendly = mapHttpError(code)
                    val detail = if (apiMsg.isNotBlank()) "$friendly：${apiMsg.take(100)}" else friendly
                    throw IllegalStateException(detail)
                }

                val json = JSONObject(rawResp)
                val dataArr = json.optJSONArray("data") ?: JSONArray()
                buildList {
                    for (i in 0 until dataArr.length()) {
                        val item = dataArr.optJSONObject(i) ?: continue
                        val id = item.optNullableString("id").trim()
                        if (id.isNotEmpty()) add(id)
                    }
                }.distinct().sorted()
            }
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
            Result.failure(IllegalStateException(mapGenericNetworkError("获取模型失败", e)))
        }
    }

    suspend fun callChatCompletionsWithFallback(
        config: AiPolishConfig,
        messages: JSONArray,
        maxTokens: Int?,
        readTimeoutMs: Int = READ_TIMEOUT_MS,
        expectJsonObject: Boolean
    ): Result<String> {
        val includeThinking = config.thinkingEffort != ThinkingEffort.DEFAULT
        val firstAttempt = executeChatRequest(
            config = config,
            messages = messages,
            maxTokens = maxTokens,
            readTimeoutMs = readTimeoutMs,
            includeThinkingParams = includeThinking,
            includeResponseFormat = expectJsonObject,
            includeTemperature = true,
            expectJsonObject = expectJsonObject
        )
        if (firstAttempt.isSuccess) return firstAttempt

        currentCoroutineContext().ensureActive()
        val err = firstAttempt.exceptionOrNull()
        val shouldRetryClean = err is HttpStatusException &&
            (err.httpCode == 400 || err.httpCode == 422)
        if (shouldRetryClean) {
            return executeChatRequest(
                config = config,
                messages = messages,
                maxTokens = maxTokens,
                readTimeoutMs = readTimeoutMs,
                includeThinkingParams = false,
                includeResponseFormat = false,
                includeTemperature = false,
                expectJsonObject = expectJsonObject
            )
        }
        return firstAttempt
    }

    private class HttpStatusException(val httpCode: Int, message: String) : IllegalStateException(message)

    private suspend fun executeChatRequest(
        config: AiPolishConfig,
        messages: JSONArray,
        maxTokens: Int?,
        readTimeoutMs: Int,
        includeThinkingParams: Boolean,
        includeResponseFormat: Boolean,
        includeTemperature: Boolean,
        expectJsonObject: Boolean
    ): Result<String> {
        return try {
            val cleanKey = validateApiKeyHeader(config.apiKey)
            val content = runCancellableHttp { registerConn ->
                val endpoint = resolveCompletionsUrl(config.baseUrl)
                val isReasonerModel = isReasonerModelName(config.model)
                val isDeepSeekHost = hostMatchesSuffix(endpoint, "deepseek.com")
                val isDashScopeHost = hostMatchesSuffix(endpoint, "dashscope.aliyuncs.com")
                val thinkingActive = includeThinkingParams &&
                    config.thinkingEffort != ThinkingEffort.DEFAULT &&
                    config.thinkingEffort != ThinkingEffort.NONE

                val body = JSONObject().apply {
                    put("model", config.model.trim())
                    put("messages", messages)
                    put("stream", false)
                    if (includeTemperature && !isReasonerModel && !thinkingActive) {
                        put("temperature", config.temperature.toDouble())
                    }
                    if (maxTokens != null && !isReasonerModel && !thinkingActive) {
                        put("max_tokens", maxTokens)
                    }
                    if (includeResponseFormat && !isReasonerModel && !thinkingActive) {
                        put("response_format", JSONObject().put("type", "json_object"))
                    }
                    if (includeThinkingParams && config.thinkingEffort != ThinkingEffort.DEFAULT) {
                        when {
                            isDeepSeekHost -> {
                                val thinkingType = if (config.thinkingEffort == ThinkingEffort.NONE) "disabled" else "enabled"
                                put("thinking", JSONObject().put("type", thinkingType))
                            }
                            isDashScopeHost -> {
                                put("enable_thinking", config.thinkingEffort != ThinkingEffort.NONE)
                            }
                            else -> {
                                if (config.thinkingEffort != ThinkingEffort.NONE) {
                                    put("reasoning_effort", config.thinkingEffort.id)
                                }
                            }
                        }
                    }
                }

                val conn = openValidatedHttpConnection(endpoint).apply {
                    requestMethod = "POST"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = readTimeoutMs
                    doInput = true
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer $cleanKey")
                }
                registerConn(conn)
                conn.outputStream.use { os ->
                    os.write(body.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                val code = conn.responseCode
                if (code in 300..399) {
                    throw HttpStatusException(code, "接口返回重定向 (HTTP $code)，请填写最终 https:// 接口地址")
                }
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val rawResp = readStreamLimited(stream)

                if (code !in 200..299) {
                    val apiMsg = extractErrorMessage(rawResp)
                    val friendly = mapHttpError(code)
                    val detail = if (apiMsg.isNotBlank()) "$friendly：${apiMsg.take(120)}" else friendly
                    throw HttpStatusException(code, detail)
                }

                val json = JSONObject(rawResp)
                val choices = json.optJSONArray("choices")
                val firstChoice = choices?.optJSONObject(0)
                val finishReason = firstChoice?.optNullableString("finish_reason").orEmpty()
                val messageObj = firstChoice?.optJSONObject("message")
                val text = messageObj?.optNullableString("content").orEmpty().trim()
                val reasoningText = messageObj?.optNullableString("reasoning_content").orEmpty().trim()
                if (text.isEmpty()) {
                    if (reasoningText.isNotEmpty()) {
                        throw IllegalStateException("AI 思考过程消耗完输出上限未产出正文，请降低思考强度或改用非思考模型")
                    }
                    throw IllegalStateException("AI 返回正文为空，请重试或更换模型")
                }
                if (AiResultParser.stripThinkingTags(text).isEmpty()) {
                    throw IllegalStateException("AI 思考过程未输出正文（可能被长度截断），请重试或降低思考强度")
                }
                if (finishReason == "length") {
                    if (expectJsonObject) {
                        throw IllegalStateException("AI 输出被长度上限截断，导致结构不完整，请精简输入或切换长输出模型")
                    }
                    if (maxTokens == null || maxTokens >= 128) {
                        return@runCancellableHttp "$text\n\n【提示：AI 输出触及长度上限，末尾可能不完整，请核对】"
                    }
                }
                text
            }
            Result.success(content)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpStatusException) {
            Result.failure(e)
        } catch (e: UnknownHostException) {
            Result.failure(IllegalStateException("无法连接 AI 服务器，请检查手机网络或 Base URL"))
        } catch (e: SocketTimeoutException) {
            Result.failure(IllegalStateException("AI 响应超时，请稍后重试或调低思考强度"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapGenericNetworkError("AI 请求失败", e)))
        }
    }

    private fun mapGenericNetworkError(prefix: String, e: Exception): String {
        val msg = e.message.orEmpty()
        if (msg.contains("CLEARTEXT", ignoreCase = true)) {
            return "$prefix：Android 禁止明文 HTTP，请改用 https:// 接口地址"
        }
        return if (msg.isNotBlank()) "$prefix：$msg" else "$prefix：网络或解析异常"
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
        obj.optJSONObject("error")?.optNullableString("message").orEmpty()
            .ifBlank { obj.optNullableString("message") }
    }.getOrDefault("")
}
