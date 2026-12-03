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
 *  - `GET /models` 动态拉取模型；
 *  - 极简快速输入润色（`polishQuickText`）；
 *  - 单块病历润色 / 鉴别诊断扩展 / 单块依入院生成（`polishClinicalBlock`）；
 *  - 入院病史统一语音采集一键智能拆块 + 既往/个人/婚育/家族/查体“特异性前置 + 模板去冲突补全”（`parseAdmissionCapture`）；
 *  - 首次病程依入院记录一键生成「病例特点 + 初步诊断 + 诊断依据」（`generateFirstCourseFromAdmission`，诊疗计划保持留空）；
 *  - 自动透传思考强度并在 HTTP 400 拒绝思考字段时无感降级重试，绝不泄露 API Key。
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

    /** 极简 / 快速输入模式润色（若用户未设置提示词则使用最轻量润色指令） */
    suspend fun polishQuickText(
        config: AiPolishConfig,
        rawText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在设置中配置 AI 接口与 API Key"))
        }
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("输入框为空，请先输入或粘贴需要润色的文字"))
        }
        val messages = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt.trim()))
                put(JSONObject().put("role", "user").put("content", clean))
            } else {
                put(
                    JSONObject().put("role", "user").put(
                        "content",
                        "请帮我将以下文字润色通顺、修正语音听写错别字与标点，保持原意不变，仅直接输出润色后的纯文本（不要 Markdown 或解释）：\n\n$clean"
                    )
                )
            }
        }
        callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = null,
            readTimeoutMs = READ_TIMEOUT_MS
        )
    }

    /**
     * 单块病历 AI 润色 / 鉴别诊断扩展 / 单块依据入院记录生成：
     * - 仅当用户在设置页填写了 systemPrompt 时才附带 system 提示词；
     * - 鉴别诊断块：自动结合入院记录与医生口述病名生成“与哪些疾病相鉴别”分析；
     * - 病例特点/初步诊断/诊断依据块：空正文且已有入院信息时直接依据入院记录生成；
     * - 其余分块（含诊疗计划）：结合参考模板与质控要点润色医生原始草稿。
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
            return@withContext Result.failure(IllegalStateException("请先在设置中配置 AI 接口与 API Key"))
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
                    appendLine()
                    appendLine("请结合上述患者入院信息与医学临床知识，围绕医生提到的疾病逐一展开规范的「鉴别诊断」（说明支持点、不支持/排除要点及必要时的进一步排查检查）；格式自然清晰、纯文本直接输出（勿用 Markdown 井号或星号）。")
                } else {
                    appendLine()
                    appendLine("请结合上述患者入院信息，列出最需要鉴别的 3–5 种临床常见疾病，逐一说明支持与不支持该疾病的依据及进一步排查建议；格式自然清晰、纯文本直接输出（勿用 Markdown 井号或星号）。")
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
                appendLine()
                val taskDesc = when (sectionKey) {
                    SectionKeys.CASE_SUMMARY -> "请依据上述入院记录，高度浓缩提炼出规范的首次病程「病例特点」（涵盖患者概况、主诉、核心现病史演变、关键既往/用药史、重点阳性与有鉴别价值的阴性体征及主要辅助检查结果）。严禁编造入院记录中未提及的数值或体征。"
                    SectionKeys.PRELIM_DX -> "请依据上述入院记录，逐条列出规范的「初步诊断」（主要诊断在前，伴随疾病/合并症在后；尚未完全确诊者可标“待查”）。"
                    else -> "请依据上述入院记录，按①②③逐条写出规范的「诊断依据」（严格结合具体病史、查体阳性/阴性体征及辅助检查结果论证，严禁出现“现病史+既往史+查体+辅检”这类空洞套话，严禁编造未提及数据）。"
                }
                appendLine(taskDesc)
                appendLine("仅直接输出纯文本正文，不要 Markdown 标题（#）、加粗星号（**）或额外开场白。")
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
                appendLine()
                appendLine("请对照本模块的临床书写规范与语言风格润色上述原始草稿，忠于原事实不编造数据，直接输出可粘贴进病历系统的纯文本正文（不要 Markdown 标题或星号）。")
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

    /**
     * 入院病史统一语音采集 → 一键拆解并填入入院各独立分块：
     * - 常规病史块（主诉/现病史/辅检/初步诊断）忠实提炼整理；
     * - 模板化块（既往史/个人史/婚育史/家族史/体格检查）执行「特异性/阳性前置 + 参照模板自动剔除冲突项补全其余常规阴性项」。
     */
    suspend fun parseAdmissionCapture(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在设置中配置 AI 接口与 API Key"))
        }
        val capture = rawCapture.trim()
        if (capture.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("请先在统一语音采集框中输入或粘贴病史内容"))
        }

        val userPrompt = buildString {
            appendLine("【任务】将医生在床边一次性语音录入的完整入院采集记录，拆解、规范润色并映射到下方各入院病历分块中。")
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine()
            appendLine("【医生一次性采集的原始病史与查体记录】")
            appendLine(capture)
            appendLine()
            appendLine("【目标分块清单与各块参考模板】")
            targets.forEachIndexed { idx, t ->
                val modeTag = if (t.isTemplateStandardized) {
                    "【模板特异性前置块】"
                } else {
                    "【忠实提炼块】"
                }
                appendLine("${idx + 1}. key=\"${t.sectionKey}\" 名称=「${t.title}」 $modeTag")
                if (t.templateHint.isNotBlank()) {
                    appendLine("   参考模板：${t.templateHint.replace("\n", " / ")}")
                }
            }
            appendLine()
            appendLine("【拆解与书写规则】")
            appendLine("1. 标记为【忠实提炼块】（主诉、现病史、实验室及器械检查、初步诊断等）：严格忠于原始记录提炼整理，规范医学术语与计量单位；若原始记录完全未提及辅助检查内容，对应值输出空字符串 \"\"；初步诊断若原文未明说但病史充分，可给出倾向性拟诊。")
            appendLine("2. 标记为【模板特异性前置块】（既往史、个人史、婚育史、家族史、体格检查）：")
            appendLine("   - 第一步：务必把原始记录中提及的该患者特异性/阳性信息（如已有慢病、手术外伤史、过敏史、烟酒史、月经异常、家族病史、实测生命体征与异常阳性体征）醒目放在该段最前面；")
            appendLine("   - 第二步：紧随其后，参照该块的「参考模板」补全其余常规阴性/常规查体表述，并自动剔除或改写与前面阳性发现相矛盾的阴性语句（例如前面写了高血压10年，后面绝不能出现“否认高血压”）。")
            appendLine("3. 输出格式：严格仅输出一个合法的 JSON 对象，键名为上述每个分块的 key（如 \"chief_complaint\"、\"hpi\"、\"past_history\" 等），键值为可直接填入 HIS 的纯文本正文（不要在正文里使用 Markdown # 或 **，不要在 JSON 外输出任何解释文字）。")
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
            if (map.isEmpty()) error("AI 返回格式未能解析出分块内容，请重试或适当提高思考强度")
            map
        }
    }

    /**
     * 依据入院记录一键生成首次病程记录的「病例特点」「初步诊断」「诊断依据」（不改动诊疗计划与鉴别诊断）。
     */
    suspend fun generateFirstCourseFromAdmission(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        admissionSummary: String,
        targets: List<CourseTargetBlock>
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在设置中配置 AI 接口与 API Key"))
        }
        val summary = admissionSummary.trim()
        if (summary.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("当前患者尚未录入入院记录（或入院统一采集内容），请先完善入院病史"))
        }

        val userPrompt = buildString {
            appendLine("【任务】依据该患者的入院记录，自动生成首次病程记录中的核心三块内容：病例特点、初步诊断、诊断依据。")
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
            appendLine()
            appendLine("【生成要求】")
            appendLine("1. 病例特点（case_summary）：高度浓缩提炼入院记录，依次涵盖患者概况与主诉、起病及演变、相关既往史/危险因素、重点阳性及具鉴别意义的阴性体征、关键辅助检查结果；严禁编造入院记录未提及的检查数值或体征。")
            appendLine("2. 初步诊断（prelim_dx）：按主要诊断在前、并发症及伴随病在后的顺序列出，未完全确诊者可写“××待查”。")
            appendLine("3. 诊断依据（dx_basis）：按①②③逐条结合具体病史、查体发现与辅助检查证据支撑初步诊断，严禁写“现病史+既往史+查体+辅检”这类空洞套话。")
            appendLine("4. 输出格式：严格仅输出一个合法的 JSON 对象，键名为上述每个分块的 key（如 \"case_summary\"、\"prelim_dx\"、\"dx_basis\"），键值为纯文本正文（不要 Markdown # 或 **，不要输出 JSON 以外的解释）。")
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

    /**
     * 执行 `/chat/completions` 调用：
     * 若开启了思考强度参数且服务端返回 400（例如不支持 `reasoning_effort`/`thinking` 的旧模型或中转），自动降级去掉思考参数再试一次。
     */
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
