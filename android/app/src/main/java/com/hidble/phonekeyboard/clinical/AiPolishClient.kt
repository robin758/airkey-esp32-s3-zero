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

/** 单个病历分块最终命中的 AI 场景规则与实际带入上下文（供编辑器提示条与真实请求共用，100% 一致） */
data class ResolvedAiPlan(
    val sceneId: String,
    val ruleLabel: String,
    val actionLabel: String,
    val contextStatuses: List<Pair<String, Boolean>>,
    val useAdmission: Boolean,
    val usePrelimDx: Boolean,
    val useFirstCourse: Boolean,
    val useSameGroup: Boolean,
    val useAllCourses: Boolean,
    val useDischargeRecord: Boolean,
    val allowEmptyDraft: Boolean,
    val missingInputTip: String?,
    val isCustomBound: Boolean
)

/**
 * 零第三方依赖的 OpenAI / DeepSeek 兼容临床 AI 引擎：
 *  - 全部 9 个业务场景的提示词与规则均实时读取自「AI 配置」（AiPolishConfig），完全透明且可自由编辑；
 *  - 协程取消时立即 disconnect 底层 HttpURLConnection，杜绝 90~180s 线程挂起；
 *  - 严格屏蔽 JSON null -> "null" 污染、自动剥离推理模型 <think>...</think> 标签并限制 2MB 响应体防 OOM；
 *  - 自动精简模板虚构范例、按场景分级去重上下文，并在非思考模式下附带安全 max_tokens 兜底，省 token 且贴合病历规范；
 *  - 支持 GET /models 动态拉取模型、服务商精细化思考参数透传及 HTTP 400 无感降级重试，绝不泄露 API Key。
 */
object AiPolishClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 90_000
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024

    private val SUFFIX_COMPLETIONS_REGEX = Regex("/chat/completions$", RegexOption.IGNORE_CASE)
    private val REASONER_MODEL_REGEX = Regex("(?i)(reasoner|\\br1\\b|qwq|\\bo1\\b|\\bo3\\b|\\bo4\\b)")
    private val THINK_BLOCK_REGEX = Regex("(?is)<think>.*?</think>\\s*")
    private val FENCED_JSON_REGEX = Regex("(?is)```(?:json)?\\s*(\\{.*?\\})\\s*```")
    private val REFERENCE_EXAMPLE_REGEX = Regex("(?s)\\n?(?:参考范例|参考示例|多科示例)[：:].*$")
    private val TRAILING_TEMPLATE_NOTE_REGEX = Regex("（(?:若有|若前文已提及|有异常阳性体征|未婚|异常阳性体征|外科/专科|如有).*?）")
    private val UI_ACTION_HINT_REGEX = Regex("（(?:支持一键|可一键|全科通用，支持一键)[^）]*）")

    private val PREFILLED_LONG_TEMPLATE_KEYS: Set<String> = setOf(
        SectionKeys.DISCHARGE_ORDERS,
        SectionKeys.HEALTH_EDU,
        SectionKeys.PLAN,
        SectionKeys.ROUND_SUBJ,
        SectionKeys.COMM,
        SectionKeys.COMM_ADMIT,
        SectionKeys.COMM_DISCHARGE
    )

    private enum class AssessCommSubType {
        ADMIT_ASSESS,
        MID_ASSESS,
        DISCHARGE_ASSESS,
        ADMIT_COMM,
        MID_COMM,
        DISCHARGE_COMM
    }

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

    internal fun isReasonerModelName(model: String): Boolean =
        REASONER_MODEL_REGEX.containsMatchIn(model)

    internal fun hostMatchesSuffix(endpoint: String, domain: String): Boolean {
        val host = runCatching { URL(endpoint).host.lowercase() }.getOrDefault("")
        if (host.isBlank()) return false
        val target = domain.lowercase()
        return host == target || host.endsWith(".$target")
    }

    internal fun validateApiKeyHeader(rawKey: String): String {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("请先填入 API Key")
        }
        if (trimmed.any { it == '\r' || it == '\n' || it.code < 0x20 || it.code == 0x7F }) {
            throw IllegalStateException("API Key 包含非法换行或控制字符，请重新粘贴")
        }
        return trimmed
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

    /** 支持协程取消即时在 IO 线程断开底层 Socket 的 HTTP 执行封装（避免主线程 disconnect 抛 NetworkOnMainThreadException） */
    private suspend fun <T> runCancellableHttp(
        block: ((HttpURLConnection) -> Unit) -> T
    ): T = withContext(Dispatchers.IO) {
        val connRef = AtomicReference<HttpURLConnection?>(null)
        val cancelled = java.util.concurrent.atomic.AtomicBoolean(false)
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation {
                cancelled.set(true)
                val toClose = connRef.getAndSet(null)
                if (toClose != null) {
                    // invokeOnCancellation 可能在主线程执行，统一切到独立后台线程断开 Socket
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
                // 双重检查消除 connRef.set 与 invokeOnCancellation 之间的 TOCTOU 窗口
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

    /** 拉取当前服务商可用模型列表（OpenAI / DeepSeek 标准 GET /models） */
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

    /** 构建场景 ① 提示词载荷（供 API 直连与手机 AI App 接力共用） */
    fun buildQuickPolishPrompt(
        config: AiPolishConfig,
        rawText: String
    ): Result<AiPromptPayload> {
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalStateException("输入框为空，请先输入或粘贴需要润色的文字"))
        }
        val rule = config.quickPolishPrompt.trim()
        val userContent = if (rule.isNotEmpty()) "$rule\n\n$clean" else clean
        val dynamicMaxTokens = (clean.length * 2).coerceIn(256, 1800)
        return Result.success(
            AiPromptPayload(
                systemPrompt = config.systemPrompt.trim(),
                userPrompt = userContent,
                maxTokens = dynamicMaxTokens,
                expectJsonObject = false
            )
        )
    }

    /** 场景 ①：极简 / 快速输入润色（读取「AI 配置」里的 quickPolishPrompt） */
    suspend fun polishQuickText(
        config: AiPolishConfig,
        rawText: String
    ): Result<String> {
        if (!config.isApiConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val payload = buildQuickPolishPrompt(config, rawText).getOrElse { return Result.failure(it) }
        val messages = buildChatMessages(payload)
        return callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = payload.maxTokens,
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = false
        ).map { cleanPlainAiText(it) }
    }

    private fun buildChatMessages(payload: AiPromptPayload): JSONArray = JSONArray().apply {
        if (payload.systemPrompt.isNotBlank()) {
            put(JSONObject().put("role", "system").put("content", payload.systemPrompt))
        }
        put(JSONObject().put("role", "user").put("content", payload.userPrompt))
    }

    private fun stripReferenceExamples(hint: String): String =
        REFERENCE_EXAMPLE_REGEX.replace(hint, "").trim()

    private fun stripUiActionHints(hint: String): String =
        UI_ACTION_HINT_REGEX.replace(hint, "").trim()

    private fun isUiGuidanceOnlyHint(hint: String): Boolean {
        val clean = hint.trim()
        if (clean.isEmpty()) return true
        return clean.startsWith("提示：可先点「从首程导入」") ||
            clean.startsWith("提示：可点「从首程导入」") ||
            clean.startsWith("提示：可简要填入今日") ||
            clean.startsWith("提示：可简要录入今日") ||
            clean.startsWith("提示（支持一键「AI 汇总病程生成」") ||
            clean.startsWith("提示：套用时若已填写首次病程") ||
            (clean.contains("从首程导入") && clean.contains("AI 生成"))
    }

    private fun isGenericDxBasisHint(hint: String): Boolean {
        val clean = hint.trim()
        return clean.startsWith("按①②③逐条对应每个主要诊断的证据")
    }

    private fun isGenericDdxHint(hint: String): Boolean {
        val clean = hint.trim()
        return clean.startsWith("固定结构：疾病名称") && clean.length < 90
    }

    private fun isBuiltInAssessCommTemplate(hint: String): Boolean {
        val clean = hint.trim()
        if (clean.isEmpty()) return true
        return clean.startsWith("提示（") ||
            clean.startsWith("沟通时间：___年___月___日")
    }

    internal fun compactTemplateHintForAdmissionSplit(target: AdmissionTargetBlock): String {
        val raw = target.templateHint.trim()
        if (raw.isEmpty()) return ""
        return if (target.isTemplateStandardized) {
            TRAILING_TEMPLATE_NOTE_REGEX.replace(raw, "")
                .replace(Regex("\\s+"), " ")
                .trim()
        } else if (target.sectionKey == SectionKeys.HPI) {
            // 现病史需完整保留末尾「一般情况常规模板」，避免 160 字截断导致 AI 漏掉一般情况收尾
            val cleaned = TRAILING_TEMPLATE_NOTE_REGEX.replace(stripReferenceExamples(raw), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.length > 460) {
                val markerIdx = cleaned.indexOf("一般情况常规模板")
                if (markerIdx >= 0) {
                    val tail = cleaned.substring(markerIdx).trim()
                    val headBudget = (460 - tail.length - 2).coerceAtLeast(80)
                    cleaned.take(headBudget).trimEnd() + "… " + tail
                } else {
                    cleaned.take(460) + "…"
                }
            } else {
                cleaned
            }
        } else {
            val noExample = stripReferenceExamples(raw)
                .replace(Regex("\\s+"), " ")
                .trim()
            if (noExample.length > 160) noExample.take(160) + "…" else noExample
        }
    }

    private fun compactTemplateHintForBlockPolish(
        templateHint: String,
        draft: String,
        sectionKey: String
    ): String {
        val raw = templateHint.trim()
        if (raw.isEmpty() || isUiGuidanceOnlyHint(raw)) return ""
        if (draft.isNotEmpty() && raw.length > 220 && sectionKey in PREFILLED_LONG_TEMPLATE_KEYS) {
            return ""
        }
        return stripUiActionHints(stripReferenceExamples(raw))
    }

    private fun detectAssessCommSubType(
        blockTitle: String,
        courseTitle: String,
        stage: RecordStage,
        sectionKey: String
    ): AssessCommSubType {
        val combined = "$courseTitle $blockTitle"
        return when {
            sectionKey == SectionKeys.DISCHARGE_ASSESS ||
                (stage == RecordStage.ASSESSMENT && combined.contains("出院")) ->
                AssessCommSubType.DISCHARGE_ASSESS
            sectionKey == SectionKeys.COMM_DISCHARGE ||
                (stage == RecordStage.COMMUNICATION && combined.contains("出院")) ->
                AssessCommSubType.DISCHARGE_COMM
            sectionKey == SectionKeys.COMM_ADMIT ||
                (stage == RecordStage.COMMUNICATION && combined.contains("入院")) ->
                AssessCommSubType.ADMIT_COMM
            sectionKey == SectionKeys.COMM || stage == RecordStage.COMMUNICATION ->
                AssessCommSubType.MID_COMM
            combined.contains("变化") || combined.contains("术前") || combined.contains("操作") ->
                AssessCommSubType.MID_ASSESS
            else -> AssessCommSubType.ADMIT_ASSESS
        }
    }

    private fun compactAssessCommSkeleton(subType: AssessCommSubType): String = when (subType) {
        AssessCommSubType.ADMIT_ASSESS -> """
四维结构（总计约220–320字，开头1句简明概况，每维1–2句）：
一、诊断评估：考虑诊断、简明依据、尚缺证据及拟查项目；
二、诊疗计划评估：（1）护理监护饮食活动；（2）检查/会诊及目的；（3）核心方案依据、风险及监测；
三、疗效评估：预期目标、观察指标及复评时间（已治疗者写实际反应）；
四、预后评估：（1）预后判断及依据；（2）主要并发症风险及预防。
        """.trimIndent()

        AssessCommSubType.MID_ASSESS -> """
四维结构（总计约200–300字，紧扣当前病情变化或术前风险，每维1–2句）：
一、诊断与风险评估：目前诊断、新变化或拟行操作指征与关键风险；
二、诊疗/围术期计划评估：监测护理、拟查/准备项目及调整方案依据；
三、疗效与反应评估：前期治疗反应、观察指标与复评节点；
四、预后与并发症防范：近期预后判断及重点并发症防范措施。
        """.trimIndent()

        AssessCommSubType.DISCHARGE_ASSESS -> """
四维结构（总计约220–320字，每维1–2句）：
一、诊断评估：出院最终诊断及与入院诊断是否符合（修正须写依据）；
二、疗效评估：症状体征与关键检查前后对比、住院总体转归；
三、出院状态与预后评估：生命体征平稳达标情况、近远期预后及复发/并发症风险；
四、延续随访评估：出院带药核对、居家监测康复、门诊复诊时间及宣教落实。
        """.trimIndent()

        AssessCommSubType.ADMIT_COMM -> """
入院首次谈话结构（约220–350字，未提项留「___」）：
首行：沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 病情告知：目前主要症状体征、初步诊断、待查项目及疾病固有进展/危重风险；
2. 诊疗方案及风险：核心护理检查与治疗方案、预期获益、主要风险及替代（有创另签知情同意书）；
3. 费用说明：预估住院费用约___元，随病情天数及耗材动态调整，医保按政策核算、自费提前告知；
4. 患方意见：患方理解并同意配合治疗，双方签署确认。
        """.trimIndent()

        AssessCommSubType.MID_COMM -> """
病程中沟通结构（约120–220字，直奔核心，未提项留「___」）：
首行：沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 新结果意义或病情变化/拒绝暂缓事项（具体检查结果、变化表现或患方拒查项目及原因）；
2. 后续处置/调整方案、主要风险或拒查后果与替代措施（有创另签知情同意书）；
3. 费用变化说明及患方理解确认、双方签署。
        """.trimIndent()

        AssessCommSubType.DISCHARGE_COMM -> """
出院前沟通结构（约220–350字，未提项留「___」）：
首行：沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 出院评估告知：症状体征平稳、关键指标改善、达出院标准准予出院；
2. 诊疗经过与出院带药核对：简要诊疗与逐药核对用法，强调不可擅停漏服及观察不良反应；
3. 居家生活监测与复诊：饮食戒烟作息活动、居家指标监测、出院后___周门诊复诊复查及待回报告追踪；
4. 急症警示与患方意见：危重不适立即急诊/120，患方理解同意出院，双方签署确认。
        """.trimIndent()
    }

    /**
     * 统一解析某分块实际命中的 AI 规则与自动带入上下文（完整覆盖全部 9 大场景）：
     * 编辑器顶部「当前 AI 规则提示条」、点击前校验以及实际发送给模型的请求共用本函数，确保展示与执行 100% 一致。
     */
    fun resolveBlockAiPlan(
        blockTitle: String,
        stage: RecordStage,
        sectionKey: String = SectionKeys.FREE,
        aiSceneMode: String = AiSceneModes.AUTO,
        aiContextFlags: List<String> = emptyList(),
        draftText: String = "",
        courseTitle: String = "",
        hasAdmission: Boolean = false,
        hasPrelimDx: Boolean = false,
        hasFirstCourse: Boolean = false,
        hasSameGroupFindings: Boolean = false,
        hasAllCourses: Boolean = false,
        hasDischargeRecord: Boolean = false,
        hasDischargeCourse: Boolean = false
    ): ResolvedAiPlan {
        val normalizedMode = AiSceneModes.normalize(aiSceneMode)
        val extraFlags = AiContextFlags.sanitize(aiContextFlags).toSet()
        val isCustomBound = normalizedMode != AiSceneModes.AUTO || extraFlags.isNotEmpty()
        val draft = draftText.trim()
        val combinedTitle = "$courseTitle $blockTitle"

        val autoIsDxBasis = sectionKey == SectionKeys.DX_BASIS ||
            (sectionKey != SectionKeys.ROUND_ANALYSIS && blockTitle.contains("诊断依据") && !blockTitle.contains("病情分析"))
        val autoIsDdx = sectionKey == SectionKeys.DDX ||
            sectionKey == SectionKeys.ROUND_DDX ||
            blockTitle.contains("鉴别诊断")
        val autoIsCourseAnalysisOrPlan = sectionKey == SectionKeys.ROUND_ANALYSIS ||
            sectionKey == SectionKeys.ROUND_PLAN ||
            (stage == RecordStage.COURSE && sectionKey == SectionKeys.FREE && (
                blockTitle.contains("病情分析") ||
                    blockTitle.contains("查房分析") ||
                    blockTitle.contains("诊疗计划") ||
                    blockTitle.contains("处理意见")
                ))
        val autoIsFromAdmissionCapable = sectionKey in setOf(SectionKeys.CASE_SUMMARY, SectionKeys.PRELIM_DX) ||
            (stage == RecordStage.COURSE && sectionKey == SectionKeys.FREE &&
                (blockTitle.contains("病例特点") || blockTitle == "初步诊断"))

        val autoIsDischargeAssess = sectionKey == SectionKeys.DISCHARGE_ASSESS ||
            (stage == RecordStage.ASSESSMENT && combinedTitle.contains("出院"))
        val autoIsAdmitAssess = sectionKey == SectionKeys.ADMISSION_ASSESS ||
            (stage == RecordStage.ASSESSMENT && !autoIsDischargeAssess)
        val autoIsDischargeComm = sectionKey == SectionKeys.COMM_DISCHARGE ||
            (stage == RecordStage.COMMUNICATION && combinedTitle.contains("出院"))
        val autoIsAdmitComm = sectionKey == SectionKeys.COMM_ADMIT ||
            (stage == RecordStage.COMMUNICATION && combinedTitle.contains("入院") && !autoIsDischargeComm)
        val autoIsMidStayComm = sectionKey == SectionKeys.COMM ||
            (stage == RecordStage.COMMUNICATION && !autoIsAdmitComm && !autoIsDischargeComm)
        val autoIsAssessOrComm = autoIsAdmitAssess || autoIsDischargeAssess ||
            autoIsAdmitComm || autoIsDischargeComm || autoIsMidStayComm
        val autoIsDischargeCourse = sectionKey == SectionKeys.DISCHARGE_COURSE ||
            (stage == RecordStage.DISCHARGE && blockTitle.contains("诊疗经过"))

        val effectiveScene = when {
            normalizedMode != AiSceneModes.AUTO -> normalizedMode
            autoIsDxBasis -> AiSceneModes.DX_BASIS
            autoIsDdx -> AiSceneModes.DDX
            autoIsCourseAnalysisOrPlan -> AiSceneModes.COURSE_ANALYSIS_PLAN
            autoIsAssessOrComm -> AiSceneModes.ASSESS_COMM
            autoIsDischargeCourse -> AiSceneModes.DISCHARGE_COURSE
            autoIsFromAdmissionCapable && draft.isEmpty() && hasAdmission -> AiSceneModes.FIRST_COURSE
            else -> AiSceneModes.BLOCK_POLISH
        }

        val isRoundLikeDdx = sectionKey == SectionKeys.ROUND_DDX ||
            (stage == RecordStage.COURSE && !courseTitle.contains("首次病程") && !blockTitle.contains("首次病程") && autoIsDdx)
        val assessCommSubType = if (effectiveScene == AiSceneModes.ASSESS_COMM) {
            detectAssessCommSubType(blockTitle, courseTitle, stage, sectionKey)
        } else null
        val isDischargeScopedAssessComm = assessCommSubType == AssessCommSubType.DISCHARGE_ASSESS ||
            assessCommSubType == AssessCommSubType.DISCHARGE_COMM
        val isMidStayScopedAssessComm = assessCommSubType == AssessCommSubType.MID_ASSESS ||
            assessCommSubType == AssessCommSubType.MID_COMM

        val defaultUsePrelimDx = effectiveScene == AiSceneModes.DX_BASIS ||
            effectiveScene == AiSceneModes.DDX ||
            assessCommSubType == AssessCommSubType.DISCHARGE_ASSESS
        val defaultUseAdmission = effectiveScene == AiSceneModes.DX_BASIS ||
            (effectiveScene == AiSceneModes.DDX && !isRoundLikeDdx && !hasFirstCourse) ||
            effectiveScene == AiSceneModes.FIRST_COURSE ||
            (effectiveScene == AiSceneModes.DISCHARGE_COURSE && (!hasFirstCourse || !hasAllCourses)) ||
            (isDischargeScopedAssessComm && !hasDischargeRecord && !hasAllCourses) ||
            (effectiveScene == AiSceneModes.BLOCK_POLISH && autoIsFromAdmissionCapable)
        val defaultUseFirstCourse = effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN ||
            (effectiveScene == AiSceneModes.DDX && (isRoundLikeDdx || hasFirstCourse)) ||
            (effectiveScene == AiSceneModes.ASSESS_COMM && !isDischargeScopedAssessComm)
        val defaultUseSameGroup = effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN ||
            (effectiveScene == AiSceneModes.DDX && isRoundLikeDdx) ||
            (isMidStayScopedAssessComm && hasSameGroupFindings)
        val defaultUseAllCourses = effectiveScene == AiSceneModes.DISCHARGE_COURSE ||
            (isDischargeScopedAssessComm && !hasDischargeCourse) ||
            (isMidStayScopedAssessComm && hasAllCourses)
        val defaultUseDischargeRecord = isDischargeScopedAssessComm || effectiveScene == AiSceneModes.DISCHARGE_COURSE

        val usePrelimDx = defaultUsePrelimDx || AiContextFlags.PRELIM_DX in extraFlags
        val useAdmission = defaultUseAdmission || AiContextFlags.ADMISSION in extraFlags
        val useFirstCourse = defaultUseFirstCourse || AiContextFlags.FIRST_COURSE in extraFlags
        val useSameGroup = defaultUseSameGroup || AiContextFlags.SAME_GROUP in extraFlags
        val useAllCourses = defaultUseAllCourses || AiContextFlags.ALL_COURSES in extraFlags
        val useDischargeRecord = defaultUseDischargeRecord || AiContextFlags.DISCHARGE_RECORD in extraFlags

        val hasAnyBoundContext = (useAdmission && hasAdmission) ||
            (usePrelimDx && hasPrelimDx) ||
            (useFirstCourse && (hasFirstCourse || hasAdmission)) ||
            (useSameGroup && hasSameGroupFindings) ||
            (useAllCourses && hasAllCourses) ||
            (useDischargeRecord && hasDischargeRecord)

        val missingTip = if (draft.isEmpty()) {
            when (effectiveScene) {
                AiSceneModes.DX_BASIS -> if (hasPrelimDx || hasAdmission || hasAnyBoundContext) null
                else "请先填写「初步诊断」或完善入院记录后再生成诊断依据"
                AiSceneModes.COURSE_ANALYSIS_PLAN -> if (hasSameGroupFindings || hasFirstCourse || hasAdmission || hasAnyBoundContext) null
                else "请先录入当日症状查体/辅助检查、新医嘱要点或完善首次病程后再点击 AI"
                AiSceneModes.DDX -> if (hasAdmission || hasFirstCourse || hasPrelimDx || hasAnyBoundContext) null
                else "请先完善入院记录或在正文框输入拟鉴别疾病后再点击 AI"
                AiSceneModes.FIRST_COURSE -> if (hasAdmission) null
                else "请先完善入院记录或在此语音输入内容后再点击 AI"
                AiSceneModes.ASSESS_COMM -> if (hasAnyBoundContext) null
                else if (isDischargeScopedAssessComm) "请先完善出院记录或住院病程后再点击 AI 生成"
                else "请先完善首次病程记录或入院记录后再点击 AI 生成"
                AiSceneModes.DISCHARGE_COURSE -> if (hasAllCourses || hasAdmission || hasAnyBoundContext) null
                else "请先完善入院记录或住院病程记录后再汇总生成诊疗经过"
                else -> if (extraFlags.isNotEmpty() && hasAnyBoundContext) null
                else if (autoIsFromAdmissionCapable) "请先完善入院记录或在此语音输入内容后再点击 AI"
                else "请先在下方正文框语音输入或填入内容后再 AI 润色"
            }
        } else null

        val ruleLabel = when (effectiveScene) {
            AiSceneModes.DX_BASIS -> "⑤ 依初步诊断精炼生成「诊断依据」"
            AiSceneModes.DDX -> if (isRoundLikeDdx) "⑥ 查房鉴别 · 递进缩小范围" else "⑥ 鉴别诊断 · 精炼展开"
            AiSceneModes.COURSE_ANALYSIS_PLAN -> "⑦ 查房/病程 · 精炼分析与计划"
            AiSceneModes.ASSESS_COMM -> when (assessCommSubType) {
                AssessCommSubType.ADMIT_ASSESS -> "⑧ 入院评估 · 依首程精炼生成"
                AssessCommSubType.MID_ASSESS -> "⑧ 病情/术前评估 · 依近期进展生成"
                AssessCommSubType.DISCHARGE_ASSESS -> "⑧ 出院评估 · 依出院精炼生成"
                AssessCommSubType.ADMIT_COMM -> "⑧ 入院沟通 · 依首程精炼生成"
                AssessCommSubType.MID_COMM -> "⑧ 病程沟通 · 结果/变化精炼告知"
                AssessCommSubType.DISCHARGE_COMM -> "⑧ 出院沟通 · 依出院精炼生成"
                null -> "⑧ 评估与医患沟通 · 依病历精炼生成"
            }
            AiSceneModes.DISCHARGE_COURSE -> "⑨ 出院诊疗经过 · 精炼汇总病程"
            AiSceneModes.FIRST_COURSE -> "④ 首次病程 · 依入院精炼生成"
            else -> "② 单块病历 · 通用精炼润色"
        }

        val actionLabel = when (effectiveScene) {
            AiSceneModes.DX_BASIS -> if (hasPrelimDx) "AI 依诊断生成" else "AI 生成依据"
            AiSceneModes.COURSE_ANALYSIS_PLAN -> if (blockTitle.contains("计划") && !blockTitle.contains("分析")) {
                "AI 生成计划"
            } else {
                "AI 生成分析/计划"
            }
            AiSceneModes.ASSESS_COMM -> when (assessCommSubType) {
                AssessCommSubType.DISCHARGE_ASSESS, AssessCommSubType.DISCHARGE_COMM ->
                    if (hasDischargeCourse) "AI 依出院记录生成" else "AI 依出院/病程生成"
                AssessCommSubType.ADMIT_COMM -> "AI 依首程生成沟通"
                AssessCommSubType.MID_COMM -> "AI 依进展生成沟通"
                AssessCommSubType.MID_ASSESS -> "AI 依进展生成评估"
                else -> "AI 依首程生成"
            }
            AiSceneModes.DISCHARGE_COURSE -> "AI 汇总病程生成"
            AiSceneModes.DDX -> when {
                isRoundLikeDdx -> "AI 递进更新鉴别"
                draft.isNotEmpty() -> "AI 润色鉴别"
                else -> "AI 生成鉴别"
            }
            AiSceneModes.FIRST_COURSE -> "AI 依入院生成"
            else -> if (draft.isEmpty() && extraFlags.isNotEmpty() && hasAnyBoundContext) "AI 依前文生成" else "AI 润色"
        }

        val contextStatuses = buildList {
            if (usePrelimDx) add("初步诊断" to hasPrelimDx)
            if (useDischargeRecord) add("出院记录" to hasDischargeRecord)
            if (useAllCourses) {
                val label = if (isMidStayScopedAssessComm && AiContextFlags.ALL_COURSES !in extraFlags) {
                    "近期病程"
                } else {
                    "精简病程轴"
                }
                add(label to hasAllCourses)
            }
            if (useFirstCourse && (!useAllCourses || isMidStayScopedAssessComm)) {
                val fcLabel = if (effectiveScene == AiSceneModes.DDX && isRoundLikeDdx) "首程原鉴别" else "首程精简基线"
                if (hasFirstCourse) add(fcLabel to true)
                else if (hasAdmission) add("入院精简(兜底)" to true)
                else add("首程/入院基线" to false)
            }
            if (useAdmission && (!useFirstCourse || AiContextFlags.ADMISSION in extraFlags)) {
                add("入院精简摘要" to hasAdmission)
            }
            if (useSameGroup) add("同组其他块" to hasSameGroupFindings)
        }

        return ResolvedAiPlan(
            sceneId = effectiveScene,
            ruleLabel = ruleLabel,
            actionLabel = actionLabel,
            contextStatuses = contextStatuses,
            useAdmission = useAdmission,
            usePrelimDx = usePrelimDx,
            useFirstCourse = useFirstCourse,
            useSameGroup = useSameGroup,
            useAllCourses = useAllCourses,
            useDischargeRecord = useDischargeRecord,
            allowEmptyDraft = missingTip == null,
            missingInputTip = missingTip,
            isCustomBound = isCustomBound
        )
    }

    /**
     * 构建单块临床 AI 提示词载荷（完整覆盖全部 9 大场景，供 API 直连与手机 AI App 接力 100% 共用）
     */
    fun buildClinicalBlockPrompt(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String,
        stage: RecordStage = RecordStage.ADMISSION,
        sectionKey: String = SectionKeys.FREE,
        aiSceneMode: String = AiSceneModes.AUTO,
        aiContextFlags: List<String> = emptyList(),
        admissionContext: String = "",
        prelimDxContext: String = "",
        firstCourseContext: String = "",
        firstCourseDdxContext: String = "",
        currentCourseFindings: String = "",
        allCoursesContext: String = "",
        recentCoursesContext: String = "",
        dischargeRecordContext: String = "",
        hasDischargeCourse: Boolean = false,
        courseTitle: String = ""
    ): Result<AiPromptPayload> {
        val draft = rawDraft.trim()
        val hasAdm = admissionContext.isNotBlank()
        val hasPrelimDx = prelimDxContext.isNotBlank()
        val hasFirstCourse = firstCourseContext.isNotBlank()
        val hasCourseFindings = currentCourseFindings.isNotBlank()
        val hasAllCourses = allCoursesContext.isNotBlank() || recentCoursesContext.isNotBlank()
        val hasDischargeRec = dischargeRecordContext.isNotBlank()
        val effectiveHasDischargeCourse = hasDischargeCourse || dischargeRecordContext.contains("诊疗经过")
        val extraFlags = AiContextFlags.sanitize(aiContextFlags).toSet()

        val plan = resolveBlockAiPlan(
            blockTitle = blockTitle,
            stage = stage,
            sectionKey = sectionKey,
            aiSceneMode = aiSceneMode,
            aiContextFlags = aiContextFlags,
            draftText = draft,
            courseTitle = courseTitle,
            hasAdmission = hasAdm,
            hasPrelimDx = hasPrelimDx,
            hasFirstCourse = hasFirstCourse,
            hasSameGroupFindings = hasCourseFindings,
            hasAllCourses = hasAllCourses,
            hasDischargeRecord = hasDischargeRec,
            hasDischargeCourse = effectiveHasDischargeCourse
        )

        if (draft.isEmpty() && !plan.allowEmptyDraft) {
            return Result.failure(IllegalStateException(plan.missingInputTip ?: "请先输入正文后再点击 AI"))
        }

        val isRoundLikeDdx = sectionKey == SectionKeys.ROUND_DDX ||
            (stage == RecordStage.COURSE && !courseTitle.contains("首次病程") && !blockTitle.contains("首次病程") &&
                (sectionKey == SectionKeys.DDX || blockTitle.contains("鉴别诊断")))
        val assessCommSubType = if (plan.sceneId == AiSceneModes.ASSESS_COMM) {
            detectAssessCommSubType(blockTitle, courseTitle, stage, sectionKey)
        } else null
        val isMidStayAssessComm = assessCommSubType == AssessCommSubType.MID_ASSESS ||
            assessCommSubType == AssessCommSubType.MID_COMM

        val userPrompt = buildString {
            appendLine("【科室与病种】$deptDiseaseLabel")
            if (courseTitle.isNotBlank()) {
                appendLine("【所属记录】$courseTitle")
            }
            appendLine("【当前病历模块】$blockTitle")

            when (plan.sceneId) {
                // 场景 ⑤：首次病程「诊断依据」独立专项 AI（围绕最新初步诊断 + 精简入院信息逐条生成）
                AiSceneModes.DX_BASIS -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前已确认的初步诊断（严格围绕以下逐条生成依据）】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useFirstCourse && hasFirstCourse && AiContextFlags.FIRST_COURSE in extraFlags) {
                        appendLine()
                        appendLine("【患者首次病程基线】")
                        appendLine(firstCourseContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次同组已录入其他分块】")
                        appendLine(currentCourseFindings.trim())
                    }
                    val cleanHint = stripReferenceExamples(templateHint.trim())
                    if (cleanHint.isNotBlank() && !isGenericDxBasisHint(cleanHint) && !isUiGuidanceOnlyHint(cleanHint)) {
                        appendLine()
                        appendLine("【专科诊断证据要点】")
                        appendLine(cleanHint)
                    }
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine("【医生现有草稿 / 补充说明】")
                        appendLine(draft)
                    }
                    val rule = config.dxBasisPrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【诊断依据生成规则】")
                        appendLine(rule)
                    }
                }

                // 场景 ⑥：鉴别诊断（区分首程展开 vs 查房递进缩小范围）
                AiSceneModes.DDX -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (isRoundLikeDdx) {
                        val roundBaseline = firstCourseDdxContext.trim()
                            .ifBlank { firstCourseContext.trim() }
                            .ifBlank { admissionContext.trim() }
                        if (plan.useFirstCourse && roundBaseline.isNotBlank()) {
                            appendLine()
                            appendLine("【首程病例特点与原鉴别诊断基线】")
                            appendLine(roundBaseline)
                        }
                        if (plan.useAdmission && hasAdm && AiContextFlags.ADMISSION in extraFlags) {
                            appendLine()
                            appendLine("【患者入院精简资料】")
                            appendLine(admissionContext.trim())
                        }
                        if (plan.useSameGroup && hasCourseFindings) {
                            appendLine()
                            appendLine("【本次查房当日症状、查体与新辅助检查】")
                            appendLine(currentCourseFindings.trim())
                        }
                        appendLine()
                        appendLine("【本次子类型】查房递进鉴别（约80–150字：结合今日新证据写出已排除、聚焦或待排项，严禁照搬首程清单）")
                    } else {
                        if (plan.useFirstCourse && hasFirstCourse) {
                            appendLine()
                            appendLine("【患者首次病程基线】")
                            appendLine(firstCourseContext.trim())
                        }
                        if (plan.useAdmission && hasAdm && (!plan.useFirstCourse || AiContextFlags.ADMISSION in extraFlags)) {
                            appendLine()
                            appendLine("【患者入院精简资料】")
                            appendLine(admissionContext.trim())
                        }
                        if (plan.useSameGroup && hasCourseFindings) {
                            appendLine()
                            appendLine("【本次同组已录入其他分块】")
                            appendLine(currentCourseFindings.trim())
                        }
                        val cleanHint = stripReferenceExamples(templateHint.trim())
                        if (cleanHint.isNotBlank() && !isGenericDdxHint(cleanHint) && !isUiGuidanceOnlyHint(cleanHint)) {
                            appendLine()
                            appendLine("【本病种重点排查方向】")
                            appendLine(cleanHint)
                        }
                        appendLine()
                        appendLine("【本次子类型】首次病程鉴别（3–5种核心鉴别疾病，每病1–2句，总计约200–280字）")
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
                AiSceneModes.COURSE_ANALYSIS_PLAN -> {
                    val baseline = if (hasFirstCourse) firstCourseContext else admissionContext
                    if (plan.useFirstCourse && baseline.isNotBlank()) {
                        appendLine()
                        appendLine("【患者首程 / 入院精简基线】")
                        appendLine(baseline.trim())
                    }
                    if (plan.useAdmission && hasAdm && hasFirstCourse && AiContextFlags.ADMISSION in extraFlags) {
                        appendLine()
                        appendLine("【患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.usePrelimDx && hasPrelimDx && AiContextFlags.PRELIM_DX in extraFlags) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次记录已录入的当日症状、查体与新辅助检查】")
                        appendLine(currentCourseFindings.trim())
                    }
                    val subTypeHint = when {
                        sectionKey == SectionKeys.ROUND_ANALYSIS ||
                            (blockTitle.contains("分析") && !blockTitle.contains("计划")) ->
                            "上级查房「病情分析与诊断依据」（约100–180字，只写今日新变化/新检查意义与诊断维持或修正依据，禁复述已写查体）"
                        courseTitle.contains("日常") || (blockTitle.contains("分析") && blockTitle.contains("计划")) ->
                            "日常病程「病情分析与诊疗计划」（约80–150字，紧凑合并今日病情判断与处置调整）"
                        else ->
                            "上级查房「诊疗计划」（约100–160字，分点写继续/调整方案及理由、待回结果、复查监测与复评时间）"
                    }
                    appendLine()
                    appendLine("【本次子类型】$subTypeHint")
                    val cleanHint = stripReferenceExamples(templateHint.trim())
                    if (cleanHint.isNotBlank() && !isUiGuidanceOnlyHint(cleanHint)) {
                        appendLine()
                        appendLine("【自定义模板参考】")
                        appendLine(cleanHint)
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

                // 场景 ④单块：首次病程「病例特点 / 初步诊断」空白时依入院记录生成
                AiSceneModes.FIRST_COURSE -> {
                    if (hasAdm) {
                        appendLine()
                        appendLine("【患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    val cleanHint = stripUiActionHints(stripReferenceExamples(templateHint.trim()))
                    if (cleanHint.isNotBlank() && !isUiGuidanceOnlyHint(cleanHint)) {
                        appendLine()
                        appendLine("【本模块精简要求】")
                        appendLine(cleanHint)
                    }
                    val rule = config.firstCoursePrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【生成规则】")
                        appendLine(rule)
                    }
                    appendLine()
                    appendLine("本次请仅输出「$blockTitle」这一模块的精炼纯文本正文（不要 Markdown 井号、星号或多余解释）。")
                }

                // 场景 ⑧：评估与医患沟通（按入院 / 病程中 / 出院 3 档去重上下文 + 紧凑骨架，杜绝回喂 400 字预设底稿）
                AiSceneModes.ASSESS_COMM -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【入院 / 首程初步诊断（供核对入出院诊断符合度）】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useDischargeRecord && hasDischargeRec) {
                        appendLine()
                        appendLine("【患者出院记录核心内容】")
                        appendLine(dischargeRecordContext.trim())
                    }
                    if (plan.useAllCourses && hasAllCourses) {
                        val useRecentOnly = isMidStayAssessComm && AiContextFlags.ALL_COURSES !in extraFlags
                        val courseBody = if (useRecentOnly) {
                            recentCoursesContext.trim()
                        } else {
                            allCoursesContext.trim()
                        }
                        if (courseBody.isNotBlank()) {
                            appendLine()
                            appendLine(
                                if (useRecentOnly) {
                                    "【近期查房与病程进展】"
                                } else {
                                    "【住院精简病程时间轴】"
                                }
                            )
                            appendLine(courseBody)
                        }
                    }
                    if (plan.useFirstCourse && (!plan.useAllCourses || (isMidStayAssessComm && AiContextFlags.ALL_COURSES !in extraFlags))) {
                        val baseline = if (hasFirstCourse) firstCourseContext else admissionContext
                        if (baseline.isNotBlank()) {
                            appendLine()
                            appendLine("【患者首程 / 入院精简基线】")
                            appendLine(baseline.trim())
                        }
                    }
                    if (plan.useAdmission && hasAdm && (!plan.useFirstCourse || AiContextFlags.ADMISSION in extraFlags)) {
                        appendLine()
                        appendLine("【患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次同组已录入其他分块】")
                        appendLine(currentCourseFindings.trim())
                    }
                    if (assessCommSubType != null) {
                        appendLine()
                        appendLine("【本次规范结构与篇幅目标】")
                        appendLine(compactAssessCommSkeleton(assessCommSubType))
                    }
                    // 仅当医生在模板库中自定义了非内置底稿的简短结构时附带，绝不回喂 400 字内置预设草稿
                    val trimmedHint = templateHint.trim()
                    if (trimmedHint.isNotBlank() && !isBuiltInAssessCommTemplate(trimmedHint)) {
                        appendLine()
                        appendLine("【医生自定义模板参考】")
                        appendLine(if (trimmedHint.length > 320) trimmedHint.take(320) + "…" else trimmedHint)
                    }
                    val customDraft = if (draft.isNotEmpty() && draft != trimmedHint) draft else ""
                    if (customDraft.isNotEmpty()) {
                        appendLine()
                        appendLine("【医生补充要点或现有草稿（请优先融合保留）】")
                        appendLine(customDraft)
                    }
                    val rule = config.assessCommPrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【评估 / 医患沟通生成规则】")
                        appendLine(rule)
                    }
                }

                // 场景 ⑨：出院记录「诊疗经过」· 汇总精简全病程生成
                AiSceneModes.DISCHARGE_COURSE -> {
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useAllCourses && hasAllCourses) {
                        appendLine()
                        appendLine("【住院期间精简病程时间轴（已剔除鉴别诊断）】")
                        appendLine(allCoursesContext.trim())
                    }
                    if (plan.useDischargeRecord && hasDischargeRec) {
                        appendLine()
                        appendLine("【已录入的其他出院记录分块（供核对一致）】")
                        appendLine(dischargeRecordContext.trim())
                    }
                    val cleanHint = stripReferenceExamples(templateHint.trim())
                    if (cleanHint.isNotBlank() && !isUiGuidanceOnlyHint(cleanHint)) {
                        appendLine()
                        appendLine("【自定义模板参考】")
                        appendLine(cleanHint)
                    }
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine("【医生已写草稿或补充诊疗经过要点】")
                        appendLine(draft)
                    }
                    val rule = config.dischargeCoursePrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【出院诊疗经过汇总规则】")
                        appendLine(rule)
                    }
                }

                // 场景 ②：通用单块病历编辑 AI 润色（自动剥离虚构参考范例，按需带入绑定上下文）
                else -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【参考：当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useDischargeRecord && hasDischargeRec) {
                        appendLine()
                        appendLine("【参考：患者出院记录核心】")
                        appendLine(dischargeRecordContext.trim())
                    }
                    if (plan.useAllCourses && hasAllCourses) {
                        appendLine()
                        appendLine("【参考：住院精简病程时间轴】")
                        appendLine(allCoursesContext.trim())
                    }
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【参考：患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useFirstCourse && hasFirstCourse) {
                        appendLine()
                        appendLine("【参考：患者首次病程精简基线】")
                        appendLine(firstCourseContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【参考：本次同组已录入其他分块】")
                        appendLine(currentCourseFindings.trim())
                    }
                    val cleanHint = compactTemplateHintForBlockPolish(templateHint, draft, sectionKey)
                    if (cleanHint.isNotBlank()) {
                        appendLine()
                        appendLine("【本模块书写要点】")
                        appendLine(cleanHint)
                    }
                    if (qcItems.isNotEmpty()) {
                        appendLine()
                        appendLine("【临床质控要点】")
                        qcItems.forEachIndexed { idx, tip -> appendLine("${idx + 1}. $tip") }
                    }
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine("【医生原始语音/草稿】")
                        appendLine(draft)
                    } else {
                        appendLine()
                        appendLine("【任务说明】当前正文框为空，请仅基于上方提供的患者已录入参考资料与规范要求，严谨精炼拟出「$blockTitle」纯文本正文，严禁杜撰未提及的症状、数值或用药。")
                    }
                    val rule = config.blockPolishPrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【润色规则】")
                        appendLine(rule)
                    }
                }
            }
        }

        val sceneMaxTokens = when (plan.sceneId) {
            AiSceneModes.DX_BASIS -> 800
            AiSceneModes.DDX -> if (isRoundLikeDdx) 400 else 650
            AiSceneModes.COURSE_ANALYSIS_PLAN -> 550
            AiSceneModes.FIRST_COURSE -> 700
            AiSceneModes.ASSESS_COMM -> when (assessCommSubType) {
                AssessCommSubType.MID_COMM -> 500
                AssessCommSubType.ADMIT_ASSESS, AssessCommSubType.MID_ASSESS, AssessCommSubType.DISCHARGE_ASSESS -> 700
                else -> 750
            }
            AiSceneModes.DISCHARGE_COURSE -> 1100
            else -> if (draft.isNotEmpty()) (draft.length * 2).coerceIn(600, 1400) else 900
        }

        return Result.success(
            AiPromptPayload(
                systemPrompt = config.systemPrompt.trim(),
                userPrompt = userPrompt,
                maxTokens = sceneMaxTokens,
                expectJsonObject = false
            )
        )
    }

    /**
     * 单块临床 AI 引擎（完整覆盖全部 9 大场景及自定义模板块的 AI 角色与上下文绑定）
     */
    suspend fun polishClinicalBlock(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        blockTitle: String,
        templateHint: String,
        qcItems: List<String>,
        rawDraft: String,
        stage: RecordStage = RecordStage.ADMISSION,
        sectionKey: String = SectionKeys.FREE,
        aiSceneMode: String = AiSceneModes.AUTO,
        aiContextFlags: List<String> = emptyList(),
        admissionContext: String = "",
        prelimDxContext: String = "",
        firstCourseContext: String = "",
        firstCourseDdxContext: String = "",
        currentCourseFindings: String = "",
        allCoursesContext: String = "",
        recentCoursesContext: String = "",
        dischargeRecordContext: String = "",
        hasDischargeCourse: Boolean = false,
        courseTitle: String = ""
    ): Result<String> {
        if (!config.isApiConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val payload = buildClinicalBlockPrompt(
            config = config,
            deptDiseaseLabel = deptDiseaseLabel,
            blockTitle = blockTitle,
            templateHint = templateHint,
            qcItems = qcItems,
            rawDraft = rawDraft,
            stage = stage,
            sectionKey = sectionKey,
            aiSceneMode = aiSceneMode,
            aiContextFlags = aiContextFlags,
            admissionContext = admissionContext,
            prelimDxContext = prelimDxContext,
            firstCourseContext = firstCourseContext,
            firstCourseDdxContext = firstCourseDdxContext,
            currentCourseFindings = currentCourseFindings,
            allCoursesContext = allCoursesContext,
            recentCoursesContext = recentCoursesContext,
            dischargeRecordContext = dischargeRecordContext,
            hasDischargeCourse = hasDischargeCourse,
            courseTitle = courseTitle
        ).getOrElse { return Result.failure(it) }

        val messages = buildChatMessages(payload)
        return callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = payload.maxTokens,
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = false
        ).map { cleanPlainAiText(it) }
    }

    /** 构建场景 ③ 提示词载荷（供 API 直连与手机 AI App 接力共用） */
    fun buildAdmissionSplitPrompt(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>
    ): Result<AiPromptPayload> {
        val capture = rawCapture.trim()
        if (capture.isEmpty()) {
            return Result.failure(IllegalStateException("请先在统一语音采集框中输入或粘贴病史内容"))
        }

        val userPrompt = buildString {
            appendLine("【任务】将医生一次性语音录入的入院采集记录，精炼拆解并填入下方各入院病历分块。")
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine()
            appendLine("【医生一次性采集的原始病史与查体记录】")
            appendLine(capture)
            appendLine()
            appendLine("【目标分块清单与各块规范/常规模板】")
            targets.forEachIndexed { idx, t ->
                val modeTag = if (t.isTemplateStandardized) "【模板特异性前置块】" else "【忠实提炼块】"
                appendLine("${idx + 1}. key=\"${t.sectionKey}\" 名称=「${t.title}」 $modeTag")
                val compactHint = compactTemplateHintForAdmissionSplit(t)
                if (compactHint.isNotBlank()) {
                    val label = if (t.isTemplateStandardized) "常规模板" else "书写要点"
                    appendLine("   $label：$compactHint")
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

        return Result.success(
            AiPromptPayload(
                systemPrompt = config.systemPrompt.trim(),
                userPrompt = userPrompt,
                maxTokens = 2000,
                expectJsonObject = true
            )
        )
    }

    /** 统一解析入院拆块 JSON 返回（供 API 直连与手机 AI App 接力共用） */
    fun parseAdmissionJsonResult(
        content: String,
        targets: List<AdmissionTargetBlock>
    ): Map<String, String> = runCatching {
        parseJsonBlockMap(content, targets.map { it.sectionKey to it.title })
    }.getOrDefault(emptyMap())

    /** 场景 ③：入院统一采集 → AI 拆解填入各块（自动剥离模板虚构范例省 token，并附带严格 JSON 填回协议） */
    suspend fun parseAdmissionCapture(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>
    ): Result<Map<String, String>> {
        if (!config.isApiConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val payload = buildAdmissionSplitPrompt(
            config = config,
            deptDiseaseLabel = deptDiseaseLabel,
            rawCapture = rawCapture,
            targets = targets
        ).getOrElse { return Result.failure(it) }

        val messages = buildChatMessages(payload)
        val rawRes = callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = payload.maxTokens,
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = true
        )
        return rawRes.mapCatching { content ->
            val map = parseAdmissionJsonResult(content, targets)
            if (map.isEmpty()) error("AI 返回格式未能解析出分块内容，请重试或检查拆块提示词")
            map
        }
    }

    /** 构建场景 ④ 提示词载荷（供 API 直连与手机 AI App 接力共用） */
    fun buildFirstCoursePrompt(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        admissionSummary: String,
        targets: List<CourseTargetBlock>,
        fixedPrelimDx: String = ""
    ): Result<AiPromptPayload> {
        val summary = admissionSummary.trim()
        if (summary.isEmpty()) {
            return Result.failure(IllegalStateException("当前患者尚未录入入院记录（或入院统一采集内容），请先完善入院病史"))
        }
        val lockedDx = fixedPrelimDx.trim()
        val effectiveTargets = if (lockedDx.isNotEmpty()) {
            targets.filterNot { it.sectionKey == SectionKeys.PRELIM_DX }
        } else {
            targets
        }.ifEmpty { targets }

        val userPrompt = buildString {
            appendLine(
                if (lockedDx.isNotEmpty()) {
                    "【任务】依据该患者入院精简资料与已确认的初步诊断，精炼生成首次病程「病例特点」与「诊断依据」（初步诊断由程序直接沿用，诊疗计划不改动）。"
                } else {
                    "【任务】依据该患者入院精简资料，精炼生成首次病程核心分块（病例特点、初步诊断、诊断依据；诊疗计划不改动）。"
                }
            )
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine()
            appendLine("【患者入院精简资料】")
            appendLine(summary)
            if (lockedDx.isNotEmpty()) {
                appendLine()
                appendLine("【已确认的入院初步诊断（诊断依据必须严格围绕以下逐条展开）】")
                appendLine(lockedDx)
            }
            appendLine()
            appendLine("【需要生成的首次病程目标分块】")
            effectiveTargets.forEachIndexed { idx, t ->
                appendLine("${idx + 1}. key=\"${t.sectionKey}\" 名称=「${t.title}」")
                val cleanHint = stripUiActionHints(stripReferenceExamples(t.templateHint.trim()))
                if (cleanHint.isNotBlank() && !isGenericDxBasisHint(cleanHint) && !isUiGuidanceOnlyHint(cleanHint)) {
                    appendLine("   参考要求：${cleanHint.replace("\n", " / ")}")
                }
            }
            val rule = config.firstCoursePrompt.trim()
            if (rule.isNotEmpty()) {
                appendLine()
                appendLine("【首程生成规则】")
                appendLine(rule)
            }
            val keyListText = effectiveTargets.joinToString("、") { "\"${it.sectionKey}\"" }
            appendLine()
            appendLine("【程序自动填回格式要求】严格仅输出一个合法的 JSON 对象，键名为 $keyListText，键值为纯文本字符串（不要 Markdown # 或 **，不要输出 JSON 以外的解释）。")
        }

        return Result.success(
            AiPromptPayload(
                systemPrompt = config.systemPrompt.trim(),
                userPrompt = userPrompt,
                maxTokens = 1400,
                expectJsonObject = true
            )
        )
    }

    /** 统一解析首次病程 JSON 返回并强制对齐入院初步诊断（供 API 直连与手机 AI App 接力共用） */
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

    /** 场景 ④：首次病程联动入院记录一键生成「病例特点 / 初步诊断 / 诊断依据」（入院已填初步诊断时直接复用，不再重复消耗输出 token） */
    suspend fun generateFirstCourseFromAdmission(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        admissionSummary: String,
        targets: List<CourseTargetBlock>,
        fixedPrelimDx: String = ""
    ): Result<Map<String, String>> {
        if (!config.isApiConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val payload = buildFirstCoursePrompt(
            config = config,
            deptDiseaseLabel = deptDiseaseLabel,
            admissionSummary = admissionSummary,
            targets = targets,
            fixedPrelimDx = fixedPrelimDx
        ).getOrElse { return Result.failure(it) }

        val messages = buildChatMessages(payload)
        val rawRes = callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = payload.maxTokens,
            readTimeoutMs = READ_TIMEOUT_MS,
            expectJsonObject = true
        )
        return rawRes.mapCatching { content ->
            val map = parseFirstCourseJsonResult(content, targets, fixedPrelimDx)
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

    internal fun stripThinkingTags(raw: String): String {
        var text = THINK_BLOCK_REGEX.replace(raw, "").trim()
        if (text.contains("</think>", ignoreCase = true)) {
            text = text.substringAfterLast("</think>").trim()
        }
        val unclosedIdx = text.indexOf("<think>", ignoreCase = true)
        if (unclosedIdx >= 0) {
            // 未闭合的 <think> 说明模型被截断在思考阶段，丢弃其后全部思维链，杜绝泄露进病历
            text = text.substring(0, unclosedIdx).trim()
        }
        return text
    }

    internal fun cleanPlainAiText(raw: String): String =
        stripSimpleMarkdown(stripThinkingTags(raw))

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
                '"' -> inString = true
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

    internal fun parseJsonBlockMap(raw: String, keyTitlePairs: List<Pair<String, String>>): Map<String, String> {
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
                    mapped[targetKey] = stripSimpleMarkdown(value)
                }
            }
            if (mapped.size > bestMap.size) {
                bestMap = mapped
                if (bestMap.size >= keyTitlePairs.size) break
            }
        }
        return bestMap
    }

    private fun JSONObject.optNullableString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "")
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

    /** 兼容模型输出字符串、数组、嵌套对象或 null，杜绝嵌套子对象被静默清空或 "null" 污染病历 */
    private fun JSONObject.optFlexibleText(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return flattenJsonValue(opt(key))
    }

    private fun stripSimpleMarkdown(text: String): String =
        text.replace("**", "")
            .replace(Regex("(?m)^[ \\t]*#{1,6}[ \\t]+"), "")
            .trim()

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
            includeResponseFormat = expectJsonObject,
            expectJsonObject = expectJsonObject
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
                includeResponseFormat = false,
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
                if (text.isEmpty()) {
                    throw IllegalStateException("AI 返回正文为空，请重试或更换模型")
                }
                if (stripThinkingTags(text).isEmpty()) {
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
