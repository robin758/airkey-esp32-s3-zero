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
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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
 *  - 全部 7 个业务场景的提示词与规则均实时读取自「AI 配置」（AiPolishConfig），完全透明且可自由编辑；
 *  - 协程取消时立即 disconnect 底层 HttpURLConnection，杜绝 90~180s 线程挂起；
 *  - 严格屏蔽 JSON null -> "null" 污染、自动剥离推理模型 <think>...</think> 标签并限制 2MB 响应体防 OOM；
 *  - 支持 GET /models 动态拉取模型、服务商精细化思考参数透传及 HTTP 400 无感降级重试，绝不泄露 API Key。
 */
object AiPolishClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 90_000
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024

    private val SUFFIX_COMPLETIONS_REGEX = Regex("/chat/completions$", RegexOption.IGNORE_CASE)
    private val REASONER_MODEL_REGEX = Regex("(?i)(reasoner|\\br1\\b|qwq|o1|o3)")
    private val THINK_BLOCK_REGEX = Regex("(?is)<think>.*?</think>\\s*")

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

    private fun openValidatedHttpConnection(endpoint: String): HttpURLConnection {
        val parsed = runCatching { URL(endpoint) }.getOrElse {
            throw IllegalStateException("Base URL 格式无效，请以 https:// 开头")
        }
        val proto = parsed.protocol.lowercase()
        if (proto != "https" && proto != "http") {
            throw IllegalStateException("仅支持 https:// 或 http:// 协议接口地址")
        }
        val rawConn = parsed.openConnection()
        return rawConn as? HttpURLConnection
            ?: throw IllegalStateException("无法创建 HTTP 连接，请检查 Base URL")
    }

    /** 读取响应体并限制最大字节数防止异常大响应 OOM */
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

    /** 支持协程取消即时断开底层 Socket 的 HTTP 执行封装 */
    private suspend fun <T> runCancellableHttp(
        block: (AtomicReference<HttpURLConnection?>) -> T
    ): T = withContext(Dispatchers.IO) {
        val connRef = AtomicReference<HttpURLConnection?>(null)
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation {
                runCatching { connRef.getAndSet(null)?.disconnect() }
            }
            try {
                val result = block(connRef)
                if (cont.isActive) cont.resume(result)
            } catch (e: Throwable) {
                if (cont.isActive) cont.resumeWithException(e)
            } finally {
                runCatching { connRef.getAndSet(null)?.disconnect() }
            }
        }
    }

    /** 拉取当前服务商可用模型列表（OpenAI / DeepSeek 标准 GET /models） */
    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> {
        if (apiKey.trim().isEmpty()) {
            return Result.failure(IllegalStateException("请先填入 API Key 后再获取模型列表"))
        }
        return try {
            val models = runCancellableHttp { connRef ->
                val endpoint = resolveModelsUrl(baseUrl)
                val conn = openValidatedHttpConnection(endpoint).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = 20_000
                    doInput = true
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                }
                connRef.set(conn)
                val code = conn.responseCode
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

    /** 场景 ①：极简 / 快速输入润色（读取「AI 配置」里的 quickPolishPrompt） */
    suspend fun polishQuickText(
        config: AiPolishConfig,
        rawText: String
    ): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalStateException("输入框为空，请先输入或粘贴需要润色的文字"))
        }
        val rule = config.quickPolishPrompt.trim()
        val userContent = if (rule.isNotEmpty()) "$rule\n\n$clean" else clean
        val messages = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt.trim()))
            }
            put(JSONObject().put("role", "user").put("content", userContent))
        }
        return callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = null,
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = false
        ).map { cleanPlainAiText(it) }
    }

    /**
     * 单块临床 AI 引擎（完整覆盖场景 ② / ⑤ / ⑥ / ⑦ 及单块首程依入院生成）：
     * - 场景 ⑤（首次病程「诊断依据」）：读取 config.dxBasisPrompt + 当前最新初步诊断 + 患者入院信息 + 模板参考/质控红线；
     * - 场景 ⑥（鉴别诊断）：读取 config.ddxPrompt + 患者入院/首程信息 + 医生口述病名（查房鉴别同步带入当日发现）；
     * - 场景 ⑦（主治/主任查房 & 日常病程的病情分析/诊疗计划）：读取 config.courseAnalysisPlanPrompt + 首程基线 + 当日症状查体与新辅检 + 医生当日要点/新医嘱；
     * - 病例特点 / 初步诊断（空正文且已有入院信息）：读取 config.firstCoursePrompt + 入院信息；
     * - 其余任意常规分块：读取 config.blockPolishPrompt + 模板参考 + 质控要点 + 原始草稿。
     */
    suspend fun polishClinicalBlock(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String,
        sectionKey: String = SectionKeys.FREE,
        admissionContext: String = "",
        prelimDxContext: String = "",
        firstCourseContext: String = "",
        currentCourseFindings: String = "",
        courseTitle: String = ""
    ): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val draft = rawDraft.trim()
        val hasAdm = admissionContext.isNotBlank()
        val hasPrelimDx = prelimDxContext.isNotBlank()
        val hasFirstCourse = firstCourseContext.isNotBlank()
        val hasCourseFindings = currentCourseFindings.isNotBlank()

        val isRoundDdx = sectionKey == SectionKeys.ROUND_DDX
        val isDdx = sectionKey == SectionKeys.DDX || isRoundDdx || blockTitle.contains("鉴别诊断")
        val isDxBasis = sectionKey == SectionKeys.DX_BASIS ||
            (sectionKey != SectionKeys.ROUND_ANALYSIS && blockTitle.contains("诊断依据") && !blockTitle.contains("病情分析"))
        val isCourseAnalysisOrPlan = sectionKey == SectionKeys.ROUND_ANALYSIS || sectionKey == SectionKeys.ROUND_PLAN
        val isFromAdmissionCapable = sectionKey in setOf(SectionKeys.CASE_SUMMARY, SectionKeys.PRELIM_DX)

        if (draft.isEmpty()) {
            when {
                isDxBasis && !(hasPrelimDx || hasAdm) ->
                    return Result.failure(IllegalStateException("请先填写「初步诊断」或完善入院记录后再生成诊断依据"))
                isCourseAnalysisOrPlan && !(hasCourseFindings || hasFirstCourse || hasAdm) ->
                    return Result.failure(IllegalStateException("请先录入当日症状/查体/辅助检查、新医嘱要点或完善首程后再点击 AI"))
                isDdx && !hasAdm && !hasFirstCourse ->
                    return Result.failure(IllegalStateException("请先完善入院记录或在正文框口述拟鉴别疾病后再点击 AI"))
                !isDxBasis && !isCourseAnalysisOrPlan && !isDdx && !(isFromAdmissionCapable && hasAdm) ->
                    return Result.failure(IllegalStateException("请先输入或语音听写正文后再点击 AI 润色"))
            }
        }

        val userPrompt = buildString {
            appendLine("【科室与病种】$deptDiseaseLabel")
            if (courseTitle.isNotBlank()) {
                appendLine("【所属病程】$courseTitle")
            }
            appendLine("【当前病历模块】$blockTitle")

            when {
                // 场景 ⑤：首次病程「诊断依据」独立专项 AI（围绕最新初步诊断 + 入院信息逐条生成）
                isDxBasis -> {
                    if (hasPrelimDx) {
                        appendLine()
                        appendLine("【当前已确认的初步诊断（请严格围绕以下每一条诊断生成依据）】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (hasAdm) {
                        appendLine()
                        appendLine("【患者入院记录 / 入院采集信息】")
                        appendLine(admissionContext.trim())
                    }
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
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine("【医生现有草稿 / 补充说明（可参考并按最新初步诊断重新整理完善）】")
                        appendLine(draft)
                    }
                    val rule = config.dxBasisPrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【诊断依据生成规则】")
                        appendLine(rule)
                    }
                }

                // 场景 ⑥：鉴别诊断 AI 润色 / 展开鉴别
                isDdx -> {
                    if (hasPrelimDx) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (hasAdm) {
                        appendLine()
                        appendLine("【患者入院病史与检查信息】")
                        appendLine(admissionContext.trim())
                    }
                    if (isRoundDdx && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次查房当日症状、查体与新辅助检查】")
                        appendLine(currentCourseFindings.trim())
                    }
                    if (templateHint.isNotBlank() && isRoundDdx) {
                        appendLine()
                        appendLine("【查房鉴别模板提示】")
                        appendLine(templateHint.trim())
                    }
                    if (qcItems.isNotEmpty()) {
                        appendLine()
                        appendLine("【临床质控要点】")
                        qcItems.forEachIndexed { idx, tip -> appendLine("${idx + 1}. $tip") }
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
                }

                // 场景 ⑦：主治/主任查房 & 日常病程 · 病情分析 / 诊疗计划独立专项 AI
                isCourseAnalysisOrPlan -> {
                    val baseline = if (hasFirstCourse) firstCourseContext else admissionContext
                    if (baseline.isNotBlank()) {
                        appendLine()
                        appendLine("【患者首次病程 / 入院基线资料】")
                        appendLine(baseline.trim())
                    }
                    if (hasCourseFindings) {
                        appendLine()
                        appendLine("【本次病程已录入的当日症状、查体与新辅助检查】")
                        appendLine(currentCourseFindings.trim())
                    }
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
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine("【医生录入的当日变化、新医嘱要点或现有草稿】")
                        appendLine(draft)
                    }
                    val rule = config.courseAnalysisPlanPrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【查房 / 日常病程分析与诊疗计划规则】")
                        appendLine(rule)
                    }
                }

                // 单块「病例特点 / 初步诊断」空白时依入院记录生成
                draft.isEmpty() && isFromAdmissionCapable && hasAdm -> {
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
                }

                // 场景 ②：通用单块病历编辑 AI 润色
                else -> {
                    if (hasAdm && isFromAdmissionCapable) {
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
        }

        val messages = JSONArray().apply {
            if (config.systemPrompt.isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", config.systemPrompt.trim()))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        return callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = null,
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = false
        ).map { cleanPlainAiText(it) }
    }

    /** 场景 ③：入院统一采集 → AI 拆解填入各块（读取 config.admissionSplitPrompt + 自动附带填回协议） */
    suspend fun parseAdmissionCapture(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>
    ): Result<Map<String, String>> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val capture = rawCapture.trim()
        if (capture.isEmpty()) {
            return Result.failure(IllegalStateException("请先在统一语音采集框中输入或粘贴病史内容"))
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
            appendLine("【程序自动填回格式要求】严格仅输出一个合法的 JSON 对象，键名为上述每个分块的 key（如 \"chief_complaint\"、\"hpi\"、\"past_history\" 等），键值为纯文本字符串（若未提及输出空字符串 \"\"，勿输出 null，不要在正文里使用 Markdown # 或 **，不要在 JSON 外输出任何解释）。")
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
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = true
        )
        return rawRes.mapCatching { content ->
            val map = parseJsonBlockMap(content, targets.map { it.sectionKey to it.title })
            if (map.isEmpty()) error("AI 返回格式未能解析出分块内容，请重试或检查拆块提示词")
            map
        }
    }

    /** 场景 ④：首次病程联动入院记录一键生成「病例特点 / 初步诊断 / 诊断依据」（入院已有初步诊断时严格保持一致） */
    suspend fun generateFirstCourseFromAdmission(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        admissionSummary: String,
        targets: List<CourseTargetBlock>,
        fixedPrelimDx: String = ""
    ): Result<Map<String, String>> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val summary = admissionSummary.trim()
        if (summary.isEmpty()) {
            return Result.failure(IllegalStateException("当前患者尚未录入入院记录（或入院统一采集内容），请先完善入院病史"))
        }
        val lockedDx = fixedPrelimDx.trim()

        val userPrompt = buildString {
            appendLine("【任务】依据该患者的入院记录，生成首次病程记录核心分块（病例特点、初步诊断、诊断依据；诊疗计划不改动）。")
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine()
            appendLine("【患者入院记录信息】")
            appendLine(summary)
            if (lockedDx.isNotEmpty()) {
                appendLine()
                appendLine("【已确认的入院初步诊断（首程初步诊断必须与此完全一致，诊断依据必须严格围绕此诊断清单逐条展开）】")
                appendLine(lockedDx)
            }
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
            appendLine("【程序自动填回格式要求】严格仅输出一个合法的 JSON 对象，键名为上述每个分块的 key（\"case_summary\"、\"prelim_dx\"、\"dx_basis\"），键值为纯文本字符串（不要 Markdown # 或 **，不要输出 JSON 以外的解释）。")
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
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = true
        )
        return rawRes.mapCatching { content ->
            val map = parseJsonBlockMap(content, targets.map { it.sectionKey to it.title }).toMutableMap()
            if (lockedDx.isNotEmpty()) {
                // 强制确保首程「初步诊断」与入院记录已确认的初步诊断逐字一致
                map[SectionKeys.PRELIM_DX] = lockedDx
            }
            if (map.isEmpty()) error("AI 返回格式未能解析出首程分块，请重试")
            map
        }
    }

    /** 发送极简连通性测试请求（验证 Base URL、API Key、Model 与当前思考强度配置可用） */
    suspend fun testConnection(config: AiPolishConfig): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请完整填写 Base URL、API Key 和模型名称"))
        }
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "user").put("content", "请只回复：OK"))
        }
        val res = callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = 32,
            readTimeoutMs = 25_000,
            expectJsonObject = false
        )
        return res.map { reply ->
            val cleaned = cleanPlainAiText(reply)
            val effortTag = if (config.thinkingEffort == ThinkingEffort.DEFAULT) "" else " · 思考：${config.thinkingEffort.label}"
            "连接成功（${config.model}$effortTag，响应：${cleaned.take(24)}）"
        }
    }

    private fun stripThinkingTags(raw: String): String {
        var text = THINK_BLOCK_REGEX.replace(raw, "").trim()
        // 若存在未闭合的 <think> 且后面无闭合标签，避免正文被截空，仅移除起始标签行
        if (text.contains("</think>", ignoreCase = true)) {
            text = text.substringAfterLast("</think>").trim()
        }
        return text
    }

    private fun cleanPlainAiText(raw: String): String =
        stripSimpleMarkdown(stripThinkingTags(raw))

    private fun extractFirstBalancedJsonObject(text: String): String? {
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
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) start = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && start >= 0) {
                            return text.substring(start, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun parseJsonBlockMap(raw: String, keyTitlePairs: List<Pair<String, String>>): Map<String, String> {
        val cleaned = stripThinkingTags(raw)
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val jsonSlice = extractFirstBalancedJsonObject(cleaned) ?: return emptyMap()
        val obj = JSONObject(jsonSlice)
        val result = linkedMapOf<String, String>()
        keyTitlePairs.forEach { (key, title) ->
            val value = when {
                key.isNotBlank() && obj.has(key) -> obj.optFlexibleText(key)
                title.isNotBlank() && obj.has(title) -> obj.optFlexibleText(title)
                else -> ""
            }.trim()
            if (value.isNotEmpty()) {
                val targetKey = key.ifBlank { title }
                result[targetKey] = stripSimpleMarkdown(value)
            }
        }
        return result
    }

    private fun JSONObject.optNullableString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "")
    }

    /** 兼容模型输出字符串、字符串数组或 null，彻底杜绝 "null" 污染病历 */
    private fun JSONObject.optFlexibleText(key: String): String {
        if (!has(key) || isNull(key)) return ""
        val raw = opt(key) ?: return ""
        return when (raw) {
            is String -> raw
            is JSONArray -> buildList {
                for (i in 0 until raw.length()) {
                    if (!raw.isNull(i)) {
                        val line = raw.optString(i, "").trim()
                        if (line.isNotEmpty()) add(line)
                    }
                }
            }.joinToString("\n")
            is JSONObject -> ""
            else -> raw.toString()
        }
    }

    private fun stripSimpleMarkdown(text: String): String =
        text.replace("**", "").trim()

    private suspend fun callChatCompletionsWithFallback(
        config: AiPolishConfig,
        messages: JSONArray,
        maxTokens: Int?,
        readTimeoutMs: Int,
        expectJsonObject: Boolean
    ): Result<String> {
        val includeThinking = config.thinkingEffort != ThinkingEffort.DEFAULT
        val firstAttempt = executeChatRequest(
            config = config,
            messages = messages,
            maxTokens = maxTokens,
            readTimeoutMs = readTimeoutMs,
            includeThinkingParams = includeThinking,
            includeResponseFormat = expectJsonObject
        )
        if (firstAttempt.isSuccess) return firstAttempt

        currentCoroutineContext().ensureActive()
        val err = firstAttempt.exceptionOrNull()
        val shouldRetryClean = (includeThinking || expectJsonObject) &&
            err is HttpStatusException &&
            err.httpCode == 400
        if (shouldRetryClean) {
            return executeChatRequest(
                config = config,
                messages = messages,
                maxTokens = maxTokens,
                readTimeoutMs = readTimeoutMs,
                includeThinkingParams = false,
                includeResponseFormat = false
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
        includeResponseFormat: Boolean
    ): Result<String> {
        return try {
            val content = runCancellableHttp { connRef ->
                val endpoint = resolveCompletionsUrl(config.baseUrl)
                val isReasonerModel = REASONER_MODEL_REGEX.containsMatchIn(config.model)
                val isDeepSeekHost = config.baseUrl.contains("deepseek.com", ignoreCase = true)
                val isDashScopeHost = config.baseUrl.contains("dashscope.aliyuncs.com", ignoreCase = true)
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
                    setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
                }
                connRef.set(conn)
                conn.outputStream.use { os ->
                    os.write(body.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                val code = conn.responseCode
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
                if (text.isEmpty()) {
                    throw IllegalStateException("AI 返回正文为空，请重试或更换模型")
                }
                if (finishReason == "length" && includeResponseFormat) {
                    throw IllegalStateException("AI 输出被长度上限截断，导致结构不完整，请精简输入或切换长输出模型")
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
