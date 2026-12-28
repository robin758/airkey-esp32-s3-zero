package com.hidble.phonekeyboard.clinical

import com.hidble.phonekeyboard.ResourceJsonLoader
import org.json.JSONObject
import java.util.UUID

/**
 * 内置默认临床模板树工厂（静态文案由 resources/airkey/clinical_templates.json 离线加载，
 * 全面去院名化，按 科室 → 疾病谱[首位为通用] → 文书分类 → 分块模板 组织）。
 */
object ClinicalTemplateCatalog {

    const val DEPT_GENERAL_ID = "dept_general"
    /** 仅用于旧版本本地模板库迁移时自动清理历史内置心内科模板 */
    internal const val LEGACY_DEPT_CARDIO_ID = "dept_cardiology"
    const val DISEASE_GENERAL_ID = "disease_general"

    private const val HPI_TEMPLATE_MARKER = "一般情况常规模板："
    private const val CASE_SUMMARY_PE_MARKER = "查体概括常规模板："
    private val TRAILING_NOTE_IN_SNIPPET_REGEX =
        Regex("（(?:若有|若前文已提及|有异常阳性体征|未婚|异常阳性体征|外科/专科|如有)[^）]*）\\s*$")

    private val data: JSONObject by lazy {
        ResourceJsonLoader.loadObjectOrNull("clinical_templates.json") ?: JSONObject()
    }
    private val categoriesJson: JSONObject by lazy { data.optJSONObject("categories") ?: JSONObject() }

    val HPI_GENERAL_CONDITION_TEMPLATE: String get() = data.optString("hpiGeneralConditionTemplate")
    val CASE_SUMMARY_PE_TEMPLATE: String get() = data.optString("caseSummaryPeTemplate")
    internal val LEGACY_DEFAULT_HPI_PROMPT: String get() = data.optString("legacyDefaultHpiPrompt")
    val DEFAULT_HPI_PROMPT: String get() = data.optString("defaultHpiPrompt")
    internal val LEGACY_DEFAULT_CASE_SUMMARY_PROMPT: String get() = data.optString("legacyDefaultCaseSummaryPrompt")
    val DEFAULT_CASE_SUMMARY_PROMPT: String get() = data.optString("defaultCaseSummaryPrompt")

    internal fun isLegacyDefaultHpiPrompt(raw: String): Boolean =
        raw.trim() == LEGACY_DEFAULT_HPI_PROMPT

    internal fun isLegacyDefaultCaseSummaryPrompt(raw: String): Boolean =
        raw.trim() == LEGACY_DEFAULT_CASE_SUMMARY_PROMPT

    /** 无损刷新已有患者块中仍为旧版内置默认的 templateHint（用户自定义内容绝不改动） */
    internal fun upgradeLegacyBlockTemplateHint(sectionKey: String, title: String, rawHint: String): String {
        val trimmed = rawHint.trim()
        if (trimmed.isEmpty()) return rawHint
        if ((sectionKey == SectionKeys.HPI || title == "现病史") && isLegacyDefaultHpiPrompt(trimmed)) {
            return DEFAULT_HPI_PROMPT
        }
        if ((sectionKey == SectionKeys.CASE_SUMMARY || title.contains("病例特点")) && isLegacyDefaultCaseSummaryPrompt(trimmed)) {
            return DEFAULT_CASE_SUMMARY_PROMPT
        }
        return rawHint
    }

    /** 为编辑器「填入正文」提取纯净可入病历的模板段与按钮文案 */
    fun extractInsertableTemplateAction(templateHint: String): Pair<String, String> {
        val raw = templateHint.trim()
        if (raw.isEmpty()) return "填入正文" to ""

        fun stripTail(body: String) = TRAILING_NOTE_IN_SNIPPET_REGEX.replace(body.trim(), "").trim()

        val hpiIdx = raw.indexOf(HPI_TEMPLATE_MARKER)
        if (hpiIdx >= 0) {
            val clean = stripTail(raw.substring(hpiIdx + HPI_TEMPLATE_MARKER.length))
            if (clean.isNotEmpty()) return "填入一般情况" to clean
        }
        val peIdx = raw.indexOf(CASE_SUMMARY_PE_MARKER)
        if (peIdx >= 0) {
            val clean = stripTail(raw.substring(peIdx + CASE_SUMMARY_PE_MARKER.length))
            if (clean.isNotEmpty()) return "填入查体模板" to clean
        }
        if (raw.startsWith("常规模板：")) {
            val clean = stripTail(raw.removePrefix("常规模板："))
            if (clean.isNotEmpty()) return "填入模板" to clean
        }
        if (raw.startsWith("全科标准常规模板")) {
            val nlIdx = raw.indexOf('\n')
            if (nlIdx in 0 until raw.lastIndex) {
                val clean = stripTail(raw.substring(nlIdx + 1))
                if (clean.isNotEmpty()) return "填入模板" to clean
            }
        }
        return "填入正文" to raw
    }

    private fun loadCategory(key: String, d: String, diseaseName: String = ""): DocCategoryNode {
        val o = categoriesJson.getJSONObject(key)
        val arr = o.getJSONArray("blocks")
        val blocks = List(arr.length()) { i ->
            val b = arr.getJSONObject(i)
            val rawPrompt = b.getString("prompt")
            BlockTemplateNode(
                id = d + b.getString("id"),
                title = b.getString("title"),
                stage = RecordStage.valueOf(b.getString("stage")),
                sectionKey = b.getString("sectionKey"),
                promptText = if (diseaseName.isNotEmpty() && rawPrompt.contains("{diseaseName}")) {
                    rawPrompt.replace("{diseaseName}", diseaseName)
                } else {
                    rawPrompt
                },
                prefillContent = b.optBoolean("prefill", false)
            )
        }
        return DocCategoryNode(
            id = d + o.getString("id"),
            title = o.getString("title"),
            deadlineHint = o.getString("deadlineHint"),
            stage = RecordStage.valueOf(o.getString("stage")),
            blocks = blocks
        )
    }

    fun buildGeneralDepartment(): DepartmentNode = DepartmentNode(
        id = DEPT_GENERAL_ID,
        name = "通用科室",
        diseases = listOf(buildDiseaseNode(DISEASE_GENERAL_ID, "通用模板", isGeneral = true))
    )

    fun buildDefaultDepartments(): List<DepartmentNode> = listOf(buildGeneralDepartment())

    fun buildBlankDiseaseCategories(diseaseName: String): List<DocCategoryNode> =
        buildDiseaseNode(UUID.randomUUID().toString(), diseaseName, isGeneral = true).categories

    private fun buildDiseaseNode(diseaseId: String, diseaseName: String, isGeneral: Boolean = false): DiseaseNode =
        DiseaseNode(
            id = diseaseId,
            name = diseaseName,
            isGeneral = isGeneral,
            categories = listOf(
                loadCategory("admission", diseaseId),
                loadCategory("first_course", diseaseId),
                buildWardRoundCategory(diseaseId, diseaseName),
                buildDailyCourseCategory(diseaseId),
                loadCategory("admission_assess", diseaseId, diseaseName),
                buildDischargeAssessCategory(diseaseId, diseaseName),
                buildCommunicationCategory(diseaseId),
                loadCategory("discharge", diseaseId),
                buildOtherCategory(diseaseId)
            )
        )

    data class CourseTypePreset(val id: String, val title: String, val hint: String, val templateKind: String)

    val COURSE_TYPE_PRESETS: List<CourseTypePreset> = listOf(
        CourseTypePreset("first", "首次病程记录", "入院8小时内", "first"),
        CourseTypePreset("first_attending", "首次主治查房", "入院48小时内", "round"),
        CourseTypePreset("first_chief", "首次主任查房", "入院72小时内", "round"),
        CourseTypePreset("daily", "日常病程记录", "逐日 / 隔日记录", "daily"),
        CourseTypePreset("attending", "主治查房", "复评与方案调整", "round"),
        CourseTypePreset("chief", "主任查房", "疑难分析 / 出院前定案", "round")
    )

    val ASSESSMENT_TYPE_PRESETS: List<CourseTypePreset> = listOf(
        CourseTypePreset("assess_admit", "入院评估", "入院当天完成", "admit_assess"),
        CourseTypePreset("assess_change", "病情变化评估", "病情波动或方案调整", "change_assess"),
        CourseTypePreset("assess_preop", "术前 / 操作前评估", "有创操作或手术前", "preop_assess"),
        CourseTypePreset("assess_discharge", "出院评估", "出院前 / 出院24h内", "discharge_assess")
    )

    val COMMUNICATION_TYPE_PRESETS: List<CourseTypePreset> = listOf(
        CourseTypePreset("comm_admit", "入院首次谈话", "入院当天沟通告知", "comm_1"),
        CourseTypePreset("comm_result", "结果回报 / 方案明确", "检查回报或方案调整", "comm_2"),
        CourseTypePreset("comm_change", "病情变化 / 拒绝暂缓", "波动处置或拒查告知", "comm_3"),
        CourseTypePreset("comm_preop", "操作 / 手术与费用告知", "有创操作或自费确认", "comm_2"),
        CourseTypePreset("comm_discharge", "出院前沟通", "带药复诊与危急警示", "comm_4")
    )

    val OTHER_FALLBACK_PRESETS: List<CourseTypePreset> = listOf(
        CourseTypePreset("other_preop", "术前小结", "手术 / 有创操作前", "other_free"),
        CourseTypePreset("other_stage", "阶段小结", "住院阶段性总结", "other_free"),
        CourseTypePreset("other_transfer", "转科记录", "转出 / 转入交接", "other_free"),
        CourseTypePreset("other_consult", "会诊记录", "他科会诊与意见", "other_free"),
        CourseTypePreset("other_doc", "其他文书", "自定义专科记录", "other_default")
    )

    fun presetsForStage(disease: DiseaseNode, stage: RecordStage): List<CourseTypePreset> = when (stage) {
        RecordStage.COURSE -> COURSE_TYPE_PRESETS
        RecordStage.ASSESSMENT -> {
            val baseTitles = ASSESSMENT_TYPE_PRESETS.map { it.title }.toSet()
            ASSESSMENT_TYPE_PRESETS + disease.categories
                .filter { it.stage == RecordStage.ASSESSMENT && it.title !in baseTitles && !it.title.contains("入院评估") && !it.title.contains("出院评估") }
                .map { CourseTypePreset("cat_${it.id}", it.title, it.deadlineHint, "cat:${it.id}") }
        }
        RecordStage.COMMUNICATION -> COMMUNICATION_TYPE_PRESETS + disease.categories
            .filter { it.stage == RecordStage.COMMUNICATION && it.title != "医患沟通记录" }
            .map { CourseTypePreset("cat_${it.id}", it.title, it.deadlineHint, "cat:${it.id}") }
        RecordStage.OTHER -> {
            val customCats = disease.categories
                .filter { it.stage == RecordStage.OTHER }
                .map { CourseTypePreset("cat_${it.id}", it.title, it.deadlineHint.ifBlank { "自定义文书" }, "cat:${it.id}") }
            val existing = customCats.map { it.title }.toSet()
            customCats + OTHER_FALLBACK_PRESETS.filterNot { it.title in existing }
        }
        else -> COURSE_TYPE_PRESETS
    }

    fun blocksForDatedPreset(disease: DiseaseNode, stage: RecordStage, preset: CourseTypePreset): List<BlockTemplateNode> {
        if (preset.templateKind.startsWith("cat:")) {
            val catId = preset.templateKind.removePrefix("cat:")
            return disease.categories.firstOrNull { it.id == catId }?.blocks.orEmpty()
        }
        return when (stage) {
            RecordStage.COURSE -> blocksForCoursePreset(disease, preset)
            RecordStage.ASSESSMENT -> {
                val cat = when (preset.templateKind) {
                    "discharge_assess" ->
                        disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT && it.title.contains("出院") }
                            ?: buildDischargeAssessCategory(disease.id, disease.name)
                    "change_assess" ->
                        disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT && it.title.contains("变化") }
                            ?: loadCategory("change_assess", disease.id, disease.name)
                    "preop_assess" ->
                        disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT && (it.title.contains("术前") || it.title.contains("操作")) }
                            ?: loadCategory("preop_assess", disease.id, disease.name)
                    else ->
                        disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT && it.title.contains("入院") }
                            ?: disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT }
                            ?: loadCategory("admission_assess", disease.id, disease.name)
                }
                cat.blocks
            }
            RecordStage.COMMUNICATION -> {
                val cat = disease.categories.firstOrNull { it.stage == RecordStage.COMMUNICATION }
                    ?: buildCommunicationCategory(disease.id)
                val matched = when (preset.templateKind) {
                    "comm_1" -> cat.blocks.firstOrNull { it.id.endsWith("_comm_1") || it.title.contains("入院") }
                    "comm_2" -> cat.blocks.firstOrNull { it.id.endsWith("_comm_2") || it.title.contains("结果") || it.title.contains("方案") }
                    "comm_3" -> cat.blocks.firstOrNull { it.id.endsWith("_comm_3") || it.title.contains("变化") || it.title.contains("拒绝") }
                    "comm_4" -> cat.blocks.firstOrNull { it.id.endsWith("_comm_4") || it.title.contains("出院") }
                    else -> null
                }
                if (matched != null) listOf(matched) else cat.blocks.take(1)
            }
            RecordStage.OTHER -> {
                val exact = disease.categories.firstOrNull { it.stage == RecordStage.OTHER && it.title == preset.title }
                when {
                    exact != null -> exact.blocks
                    preset.templateKind == "other_default" -> disease.categories.firstOrNull { it.stage == RecordStage.OTHER }?.blocks.orEmpty()
                    else -> emptyList()
                }
            }
            else -> emptyList()
        }
    }

    val STANDARDIZED_ADMISSION_KEYS: Set<String> = setOf(
        SectionKeys.PAST_HISTORY,
        SectionKeys.PERSONAL_HISTORY,
        SectionKeys.MARRIAGE_HISTORY,
        SectionKeys.FAMILY_HISTORY,
        SectionKeys.PE
    )

    fun admissionBlocksForDisease(disease: DiseaseNode): List<BlockTemplateNode> {
        val cat = disease.categories.firstOrNull { it.stage == RecordStage.ADMISSION && it.title.contains("入院记录") }
            ?: disease.categories.firstOrNull { it.stage == RecordStage.ADMISSION }
            ?: loadCategory("admission", disease.id)
        return cat.blocks
    }

    fun buildFirstCoursePrelimDxBlock(d: String): BlockTemplateNode =
        loadCategory("first_course", d).blocks.first { it.sectionKey == SectionKeys.PRELIM_DX }

    fun buildFirstCoursePlanBlock(d: String): BlockTemplateNode =
        loadCategory("first_course", d).blocks.first { it.sectionKey == SectionKeys.PLAN }

    fun blocksForCoursePreset(disease: DiseaseNode, preset: CourseTypePreset): List<BlockTemplateNode> {
        val cat = when (preset.templateKind) {
            "first" -> disease.categories.firstOrNull { it.stage == RecordStage.COURSE && it.title.contains("首次病程") }
            "daily" -> disease.categories.firstOrNull { it.stage == RecordStage.COURSE && it.title.contains("日常") }
            else -> disease.categories.firstOrNull { it.stage == RecordStage.COURSE && it.title.contains("查房") }
        } ?: when (preset.templateKind) {
            "first" -> loadCategory("first_course", disease.id)
            "daily" -> buildDailyCourseCategory(disease.id)
            else -> buildWardRoundCategory(disease.id, disease.name)
        }
        return cat.blocks
    }

    fun buildDailyCourseCategory(d: String): DocCategoryNode = loadCategory("daily", d)
    fun buildWardRoundCategory(d: String, diseaseName: String): DocCategoryNode = loadCategory("ward_round", d, diseaseName)
    fun buildAdmissionAssessCategory(d: String, diseaseName: String): DocCategoryNode = loadCategory("admission_assess", d, diseaseName)
    fun buildDischargeAssessCategory(d: String, diseaseName: String): DocCategoryNode = loadCategory("discharge_assess", d, diseaseName)
    fun buildCommunicationCategory(d: String): DocCategoryNode = loadCategory("comm", d)
    fun buildDischargeOrdersBlock(d: String): BlockTemplateNode =
        loadCategory("discharge", d).blocks.first { it.sectionKey == SectionKeys.DISCHARGE_ORDERS }
    fun buildOtherCategory(d: String): DocCategoryNode = loadCategory("other", d)
}
