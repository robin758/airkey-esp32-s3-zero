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
        hasDischargeRecord: Boolean = false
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

        val autoIsAdmitAssess = sectionKey == SectionKeys.ADMISSION_ASSESS ||
            (stage == RecordStage.ASSESSMENT && combinedTitle.contains("入院") && !combinedTitle.contains("出院"))
        val autoIsDischargeAssess = sectionKey == SectionKeys.DISCHARGE_ASSESS ||
            (stage == RecordStage.ASSESSMENT && combinedTitle.contains("出院"))
        val autoIsAdmitComm = sectionKey == SectionKeys.COMM_ADMIT ||
            (stage == RecordStage.COMMUNICATION && combinedTitle.contains("入院") && !combinedTitle.contains("出院"))
        val autoIsDischargeComm = sectionKey == SectionKeys.COMM_DISCHARGE ||
            (stage == RecordStage.COMMUNICATION && combinedTitle.contains("出院"))
        val autoIsAssessOrComm = autoIsAdmitAssess || autoIsDischargeAssess || autoIsAdmitComm || autoIsDischargeComm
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
            (stage == RecordStage.COURSE && !blockTitle.contains("首次病程") && autoIsDdx)
        val isDischargeScopedAssessComm = effectiveScene == AiSceneModes.ASSESS_COMM &&
            (autoIsDischargeAssess || autoIsDischargeComm || combinedTitle.contains("出院"))

        val defaultUsePrelimDx = effectiveScene == AiSceneModes.DX_BASIS || effectiveScene == AiSceneModes.DDX
        val defaultUseAdmission = effectiveScene == AiSceneModes.DX_BASIS ||
            effectiveScene == AiSceneModes.DDX ||
            effectiveScene == AiSceneModes.FIRST_COURSE ||
            effectiveScene == AiSceneModes.DISCHARGE_COURSE ||
            effectiveScene == AiSceneModes.ASSESS_COMM ||
            (effectiveScene == AiSceneModes.BLOCK_POLISH && autoIsFromAdmissionCapable)
        val defaultUseFirstCourse = effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN ||
            (effectiveScene == AiSceneModes.ASSESS_COMM && !isDischargeScopedAssessComm)
        val defaultUseSameGroup = effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN ||
            (effectiveScene == AiSceneModes.DDX && isRoundLikeDdx)
        val defaultUseAllCourses = effectiveScene == AiSceneModes.DISCHARGE_COURSE || isDischargeScopedAssessComm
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
            AiSceneModes.DX_BASIS -> "⑤ 依初步诊断生成「诊断依据」"
            AiSceneModes.DDX -> "⑥ 鉴别诊断 · 润色/展开"
            AiSceneModes.COURSE_ANALYSIS_PLAN -> "⑦ 查房/病程 · 分析与计划"
            AiSceneModes.ASSESS_COMM -> when {
                autoIsAdmitAssess -> "⑧ 入院评估 · 依首程自动生成"
                autoIsDischargeAssess -> "⑧ 出院评估 · 汇总出院与全病程"
                autoIsAdmitComm -> "⑧ 入院沟通 · 依首程自动生成"
                autoIsDischargeComm -> "⑧ 出院沟通 · 汇总出院与全病程"
                else -> "⑧ 评估与医患沟通 · 依病历生成"
            }
            AiSceneModes.DISCHARGE_COURSE -> "⑨ 出院诊疗经过 · 汇总全病程"
            AiSceneModes.FIRST_COURSE -> "④ 首次病程 · 依入院生成"
            else -> "② 单块病历 · 通用 AI 润色"
        }

        val actionLabel = when (effectiveScene) {
            AiSceneModes.DX_BASIS -> if (hasPrelimDx) "AI 依诊断生成" else "AI 生成依据"
            AiSceneModes.COURSE_ANALYSIS_PLAN -> if (blockTitle.contains("计划") && !blockTitle.contains("分析")) {
                "AI 生成计划"
            } else {
                "AI 生成分析/计划"
            }
            AiSceneModes.ASSESS_COMM -> when {
                isDischargeScopedAssessComm -> "AI 依出院/病程生成"
                autoIsAdmitComm -> "AI 依首程生成沟通"
                else -> "AI 依首程生成"
            }
            AiSceneModes.DISCHARGE_COURSE -> "AI 汇总病程生成"
            AiSceneModes.DDX -> if (draft.isNotEmpty()) "AI 润色鉴别" else "AI 生成鉴别"
            AiSceneModes.FIRST_COURSE -> "AI 依入院生成"
            else -> if (draft.isEmpty() && extraFlags.isNotEmpty() && hasAnyBoundContext) "AI 依前文生成" else "AI 润色"
        }

        val contextStatuses = buildList {
            if (usePrelimDx) add("初步诊断" to hasPrelimDx)
            if (useDischargeRecord) add("出院记录" to hasDischargeRecord)
            if (useAllCourses) add("全病程时间轴" to hasAllCourses)
            if (useFirstCourse && !useAllCourses) {
                if (hasFirstCourse) add("首程基线" to true)
                else if (hasAdmission) add("入院基线(兜底)" to true)
                else add("首程/入院基线" to false)
            }
            if (useAdmission && (!useFirstCourse || AiContextFlags.ADMISSION in extraFlags) && !useAllCourses) {
                add("入院记录" to hasAdmission)
            } else if (useAdmission && useAllCourses) {
                add("入院基线" to hasAdmission)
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
        currentCourseFindings: String = "",
        allCoursesContext: String = "",
        dischargeRecordContext: String = "",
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
        val hasAllCourses = allCoursesContext.isNotBlank()
        val hasDischargeRec = dischargeRecordContext.isNotBlank()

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
            hasDischargeRecord = hasDischargeRec
        )

        if (draft.isEmpty() && !plan.allowEmptyDraft) {
            return Result.failure(IllegalStateException(plan.missingInputTip ?: "请先输入正文后再点击 AI"))
        }

        val userPrompt = buildString {
            appendLine("【科室与病种】$deptDiseaseLabel")
            if (courseTitle.isNotBlank()) {
                appendLine("【所属记录】$courseTitle")
            }
            appendLine("【当前病历模块】$blockTitle")

            when (plan.sceneId) {
                // 场景 ⑤：首次病程「诊断依据」独立专项 AI（围绕最新初步诊断 + 入院信息逐条生成）
                AiSceneModes.DX_BASIS -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前已确认的初步诊断（请严格围绕以下每一条诊断生成依据）】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【患者入院记录 / 入院采集信息】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useFirstCourse && hasFirstCourse) {
                        appendLine()
                        appendLine("【患者首次病程基线资料】")
                        appendLine(firstCourseContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次同组已录入其他分块】")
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
                AiSceneModes.DDX -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【患者入院病史与检查信息】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useFirstCourse && hasFirstCourse) {
                        appendLine()
                        appendLine("【患者首次病程基线资料】")
                        appendLine(firstCourseContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次记录当日症状、查体与新辅助检查】")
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
                        appendLine("【患者首次病程 / 入院基线资料】")
                        appendLine(baseline.trim())
                    }
                    if (plan.useAdmission && hasAdm && hasFirstCourse && AiContextFlags.ADMISSION in aiContextFlags) {
                        appendLine()
                        appendLine("【患者入院记录信息】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次记录已录入的当日症状、查体、新辅助检查及其他分块】")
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

                // 场景 ④单块：首次病程「病例特点 / 初步诊断」空白时依入院记录生成
                AiSceneModes.FIRST_COURSE -> {
                    if (hasAdm) {
                        appendLine()
                        appendLine("【患者入院记录信息】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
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
                    val rule = config.firstCoursePrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【生成规则】")
                        appendLine(rule)
                    }
                    appendLine()
                    appendLine("本次请仅输出「$blockTitle」这一模块的纯文本正文（不要 Markdown 井号、星号或多余解释）。")
                }

                // 场景 ⑧：入院/出院评估 & 入院/出院医患沟通 · 依病历自动生成
                AiSceneModes.ASSESS_COMM -> {
                    if (plan.useDischargeRecord && hasDischargeRec) {
                        appendLine()
                        appendLine("【患者出院记录已录入内容】")
                        appendLine(dischargeRecordContext.trim())
                    }
                    if (plan.useAllCourses && hasAllCourses) {
                        appendLine()
                        appendLine("【患者住院期间全部病程时间轴（首程与历次查房/日常病程）】")
                        appendLine(allCoursesContext.trim())
                    }
                    if (plan.useFirstCourse && !plan.useAllCourses) {
                        val baseline = if (hasFirstCourse) firstCourseContext else admissionContext
                        if (baseline.isNotBlank()) {
                            appendLine()
                            appendLine("【患者首次病程 / 入院基线资料】")
                            appendLine(baseline.trim())
                        }
                    }
                    if (plan.useAdmission && hasAdm && (plan.useAllCourses || (!plan.useFirstCourse || AiContextFlags.ADMISSION in aiContextFlags))) {
                        appendLine()
                        appendLine("【患者入院记录信息】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次同组已录入其他分块】")
                        appendLine(currentCourseFindings.trim())
                    }
                    if (templateHint.isNotBlank()) {
                        appendLine()
                        appendLine("【本模块标准模板结构与话术参考】")
                        appendLine(templateHint.trim())
                    }
                    if (qcItems.isNotEmpty()) {
                        appendLine()
                        appendLine("【临床质控要点】")
                        qcItems.forEachIndexed { idx, tip -> appendLine("${idx + 1}. $tip") }
                    }
                    val customDraft = if (draft.isNotEmpty() && draft != templateHint.trim()) draft else ""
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

                // 场景 ⑨：出院记录「诊疗经过」· 汇总住院全病程生成
                AiSceneModes.DISCHARGE_COURSE -> {
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【患者入院记录基线】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useAllCourses && hasAllCourses) {
                        appendLine()
                        appendLine("【住院期间全部病程时间轴（首程、查房与日常病程）】")
                        appendLine(allCoursesContext.trim())
                    }
                    if (plan.useDischargeRecord && hasDischargeRec) {
                        appendLine()
                        appendLine("【已录入的其他出院记录分块（供核对一致）】")
                        appendLine(dischargeRecordContext.trim())
                    }
                    if (templateHint.isNotBlank()) {
                        appendLine()
                        appendLine("【本模块模板结构参考】")
                        appendLine(templateHint.trim())
                    }
                    if (qcItems.isNotEmpty()) {
                        appendLine()
                        appendLine("【临床质控要点】")
                        qcItems.forEachIndexed { idx, tip -> appendLine("${idx + 1}. $tip") }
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

                // 场景 ②：通用单块病历编辑 AI 润色（同时完整支持模板块勾选的任意前文上下文）
                else -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【参考：当前初步诊断】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useDischargeRecord && hasDischargeRec) {
                        appendLine()
                        appendLine("【参考：患者出院记录汇总】")
                        appendLine(dischargeRecordContext.trim())
                    }
                    if (plan.useAllCourses && hasAllCourses) {
                        appendLine()
                        appendLine("【参考：住院全部病程时间轴】")
                        appendLine(allCoursesContext.trim())
                    }
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【参考：患者入院记录】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useFirstCourse && hasFirstCourse) {
                        appendLine()
                        appendLine("【参考：患者首次病程基线】")
                        appendLine(firstCourseContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【参考：本次同组已录入其他分块】")
                        appendLine(currentCourseFindings.trim())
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
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine("【医生原始语音/草稿】")
                        appendLine(draft)
                    } else {
                        appendLine()
                        appendLine("【任务说明】当前正文框为空，请仅基于上方提供的患者已录入参考资料与模板结构，严谨拟出「$blockTitle」纯文本正文，严禁杜撰资料中未提及的症状、数值或用药。")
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
