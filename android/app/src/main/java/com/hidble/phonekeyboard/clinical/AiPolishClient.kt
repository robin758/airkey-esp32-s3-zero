package com.hidble.phonekeyboard.clinical

import org.json.JSONArray
import org.json.JSONObject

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
 * 临床 AI 统一门面（内部已拆分为 AiHttpTransport / AiPromptBuilder / AiResultParser）：
 *  - 全部 9 个业务场景的提示词与规则实时读取自 AiPolishConfig；
 *  - API 直连与手机 AI App 接力共享 Prompt 构建与结果解析，对外保持 100% 兼容。
 */
object AiPolishClient {

    fun resolveCompletionsUrl(baseUrl: String): String = AiHttpTransport.resolveCompletionsUrl(baseUrl)

    fun resolveModelsUrl(baseUrl: String): String = AiHttpTransport.resolveModelsUrl(baseUrl)

    internal fun isReasonerModelName(model: String): Boolean = AiHttpTransport.isReasonerModelName(model)

    internal fun hostMatchesSuffix(endpoint: String, domain: String): Boolean =
        AiHttpTransport.hostMatchesSuffix(endpoint, domain)

    internal fun validateApiKeyHeader(rawKey: String): String = AiHttpTransport.validateApiKeyHeader(rawKey)

    internal fun compactTemplateHintForAdmissionSplit(target: AdmissionTargetBlock): String =
        AiPromptBuilder.compactTemplateHintForAdmissionSplit(target)

    internal fun stripThinkingTags(raw: String): String = AiResultParser.stripThinkingTags(raw)

    internal fun cleanPlainAiText(raw: String): String = AiResultParser.cleanPlainAiText(raw)

    internal fun parseJsonBlockMap(raw: String, keyTitlePairs: List<Pair<String, String>>): Map<String, String> =
        AiResultParser.parseJsonBlockMap(raw, keyTitlePairs)

    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> =
        AiHttpTransport.fetchModels(baseUrl, apiKey)

    fun buildQuickPolishPrompt(config: AiPolishConfig, rawText: String): Result<AiPromptPayload> =
        AiPromptBuilder.buildQuickPolishPrompt(config, rawText)

    suspend fun polishQuickText(config: AiPolishConfig, rawText: String): Result<String> {
        if (!config.isApiConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val payload = buildQuickPolishPrompt(config, rawText).getOrElse { return Result.failure(it) }
        return AiHttpTransport.callChatCompletionsWithFallback(
            config = config,
            messages = AiHttpTransport.buildChatMessages(payload),
            maxTokens = payload.maxTokens,
            readTimeoutMs = AiHttpTransport.READ_TIMEOUT_MS,
            expectJsonObject = false
        ).map { cleanPlainAiText(it) }
    }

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
        hasRecentCourses: Boolean = false,
        hasDischargeRecord: Boolean = false,
        hasDischargeCourse: Boolean = false,
        attachedImageCount: Int = 0
    ): ResolvedAiPlan = AiPromptBuilder.resolveBlockAiPlan(
        blockTitle = blockTitle,
        stage = stage,
        sectionKey = sectionKey,
        aiSceneMode = aiSceneMode,
        aiContextFlags = aiContextFlags,
        draftText = draftText,
        courseTitle = courseTitle,
        hasAdmission = hasAdmission,
        hasPrelimDx = hasPrelimDx,
        hasFirstCourse = hasFirstCourse,
        hasSameGroupFindings = hasSameGroupFindings,
        hasAllCourses = hasAllCourses,
        hasRecentCourses = hasRecentCourses,
        hasDischargeRecord = hasDischargeRecord,
        hasDischargeCourse = hasDischargeCourse,
        attachedImageCount = attachedImageCount
    )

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
        structuredFindingsContext: String = "",
        hasDischargeCourse: Boolean = false,
        courseTitle: String = "",
        careLevel: com.hidble.phonekeyboard.PatientCareLevel = com.hidble.phonekeyboard.PatientCareLevel.NORMAL,
        attachedImageCount: Int = 0
    ): Result<AiPromptPayload> = AiPromptBuilder.buildClinicalBlockPrompt(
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
        structuredFindingsContext = structuredFindingsContext,
        hasDischargeCourse = hasDischargeCourse,
        courseTitle = courseTitle,
        careLevel = careLevel,
        attachedImageCount = attachedImageCount
    )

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
        structuredFindingsContext: String = "",
        hasDischargeCourse: Boolean = false,
        courseTitle: String = "",
        careLevel: com.hidble.phonekeyboard.PatientCareLevel = com.hidble.phonekeyboard.PatientCareLevel.NORMAL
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
            structuredFindingsContext = structuredFindingsContext,
            hasDischargeCourse = hasDischargeCourse,
            courseTitle = courseTitle,
            careLevel = careLevel
        ).getOrElse { return Result.failure(it) }

        return AiHttpTransport.callChatCompletionsWithFallback(
            config = config,
            messages = AiHttpTransport.buildChatMessages(payload),
            maxTokens = payload.maxTokens,
            readTimeoutMs = AiHttpTransport.READ_TIMEOUT_MS,
            expectJsonObject = false
        ).map { raw ->
            val cleaned = cleanPlainAiText(raw)
            if (sectionKey == SectionKeys.PRELIM_DX) AiResultParser.cleanPrelimDxOutput(cleaned) else cleaned
        }
    }

    fun buildAdmissionSplitPrompt(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>,
        attachedImageCount: Int = 0
    ): Result<AiPromptPayload> = AiPromptBuilder.buildAdmissionSplitPrompt(
        config = config,
        deptDiseaseLabel = deptDiseaseLabel,
        rawCapture = rawCapture,
        targets = targets,
        attachedImageCount = attachedImageCount
    )

    fun parseAdmissionJsonResult(
        content: String,
        targets: List<AdmissionTargetBlock>
    ): Map<String, String> = AiResultParser.parseAdmissionJsonResult(content, targets)

    fun parseAdmissionJsonResultDetailed(
        content: String,
        targets: List<AdmissionTargetBlock>
    ): ParsedBlockResult = AiResultParser.parseAdmissionJsonResultDetailed(content, targets)

    suspend fun parseAdmissionCapture(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>
    ): Result<Map<String, String>> = parseAdmissionCaptureDetailed(
        config = config,
        deptDiseaseLabel = deptDiseaseLabel,
        rawCapture = rawCapture,
        targets = targets
    ).map { it.values }

    suspend fun parseAdmissionCaptureDetailed(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>
    ): Result<ParsedBlockResult> {
        if (!config.isApiConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val payload = buildAdmissionSplitPrompt(
            config = config,
            deptDiseaseLabel = deptDiseaseLabel,
            rawCapture = rawCapture,
            targets = targets
        ).getOrElse { return Result.failure(it) }

        return AiHttpTransport.callChatCompletionsWithFallback(
            config = config,
            messages = AiHttpTransport.buildChatMessages(payload),
            maxTokens = payload.maxTokens,
            readTimeoutMs = AiHttpTransport.READ_TIMEOUT_MS,
            expectJsonObject = true
        ).mapCatching { content ->
            val res = parseAdmissionJsonResultDetailed(content, targets)
            if (res.values.isEmpty()) error("AI 返回格式未能解析出分块内容，请重试或检查拆块提示词")
            res
        }
    }

    fun buildDailyCourseSplitPrompt(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        careLevel: com.hidble.phonekeyboard.PatientCareLevel,
        rawCapture: String,
        firstCourseContext: String,
        recentCoursesContext: String,
        existingLabsContext: String,
        targets: List<CourseTargetBlock>,
        attachedImageCount: Int = 0
    ): Result<AiPromptPayload> = AiPromptBuilder.buildDailyCourseSplitPrompt(
        config = config,
        deptDiseaseLabel = deptDiseaseLabel,
        careLevel = careLevel,
        rawCapture = rawCapture,
        firstCourseContext = firstCourseContext,
        recentCoursesContext = recentCoursesContext,
        existingLabsContext = existingLabsContext,
        targets = targets,
        attachedImageCount = attachedImageCount
    )

    fun parseDailyCourseJsonResult(
        content: String,
        targets: List<CourseTargetBlock>
    ): Map<String, String> = AiResultParser.parseDailyCourseJsonResult(content, targets)

    suspend fun parseDailyCourseCapture(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        careLevel: com.hidble.phonekeyboard.PatientCareLevel,
        rawCapture: String,
        firstCourseContext: String,
        recentCoursesContext: String,
        existingLabsContext: String,
        targets: List<CourseTargetBlock>
    ): Result<Map<String, String>> {
        if (!config.isApiConfigured) {
            return Result.failure(IllegalStateException("请先在「AI 配置」中填写接口与 API Key"))
        }
        val payload = buildDailyCourseSplitPrompt(
            config = config,
            deptDiseaseLabel = deptDiseaseLabel,
            careLevel = careLevel,
            rawCapture = rawCapture,
            firstCourseContext = firstCourseContext,
            recentCoursesContext = recentCoursesContext,
            existingLabsContext = existingLabsContext,
            targets = targets
        ).getOrElse { return Result.failure(it) }

        return AiHttpTransport.callChatCompletionsWithFallback(
            config = config,
            messages = AiHttpTransport.buildChatMessages(payload),
            maxTokens = payload.maxTokens,
            readTimeoutMs = AiHttpTransport.READ_TIMEOUT_MS,
            expectJsonObject = true
        ).mapCatching { content ->
            val map = parseDailyCourseJsonResult(content, targets)
            if (map.isEmpty()) error("AI 返回格式未能解析出日常病程 3 块内容，请重试")
            map
        }
    }

    fun buildFirstCoursePrompt(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        admissionSummary: String,
        targets: List<CourseTargetBlock>,
        fixedPrelimDx: String = ""
    ): Result<AiPromptPayload> = AiPromptBuilder.buildFirstCoursePrompt(
        config = config,
        deptDiseaseLabel = deptDiseaseLabel,
        admissionSummary = admissionSummary,
        targets = targets,
        fixedPrelimDx = fixedPrelimDx
    )

    fun parseFirstCourseJsonResult(
        content: String,
        targets: List<CourseTargetBlock>,
        fixedPrelimDx: String = ""
    ): Map<String, String> = AiResultParser.parseFirstCourseJsonResult(content, targets, fixedPrelimDx)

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

        return AiHttpTransport.callChatCompletionsWithFallback(
            config = config,
            messages = AiHttpTransport.buildChatMessages(payload),
            maxTokens = payload.maxTokens,
            readTimeoutMs = AiHttpTransport.READ_TIMEOUT_MS,
            expectJsonObject = true
        ).mapCatching { content ->
            val map = parseFirstCourseJsonResult(content, targets, fixedPrelimDx)
            if (map.isEmpty()) error("AI 返回格式未能解析出首程分块，请重试")
            map
        }
    }

    suspend fun testConnection(config: AiPolishConfig): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("请完整填写 Base URL、API Key 和模型名称"))
        }
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "user").put("content", "请只回复：OK"))
        }
        return AiHttpTransport.callChatCompletionsWithFallback(
            config = config,
            messages = messages,
            maxTokens = 32,
            readTimeoutMs = 25_000,
            expectJsonObject = false
        ).map { reply ->
            val cleaned = cleanPlainAiText(reply)
            val effortTag = if (config.thinkingEffort == ThinkingEffort.DEFAULT) "" else " · 思考：${config.thinkingEffort.label}"
            "连接成功（${config.model}$effortTag，响应：${cleaned.take(24)}）"
        }
    }
}
