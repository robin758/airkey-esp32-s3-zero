package com.hidble.phonekeyboard.clinical

import java.util.UUID

/**
 * 内置默认临床模板树工厂（全面去院名化，按 科室 → 疾病谱[首位为通用] → 文书分类 → 分块模板 组织）。
 * 默认仅内置「通用科室 → 通用模板」及其全部 9 类全科标准文书分类（用户可按需自由新建任意专科与疾病谱模板）；
 * 入院记录按分块式 HIS 规范将「既往史」「个人史」「婚育史」「家族史」拆为 4 个独立分块；
 * 出院健康宣教收纳在「出院记录」最后一个分块（标记 prefillContent = true，勾选即用）。
 */
object ClinicalTemplateCatalog {

    const val DEPT_GENERAL_ID = "dept_general"
    /** 仅用于旧版本本地模板库迁移时自动清理历史内置心内科模板 */
    internal const val LEGACY_DEPT_CARDIO_ID = "dept_cardiology"
    const val DISEASE_GENERAL_ID = "disease_general"

    /** 现病史「发病以来一般情况」标准常规模板句（符合《病历书写基本规范》） */
    const val HPI_GENERAL_CONDITION_TEMPLATE =
        "患者自发病以来，一般情况可，精神状态良好，饮食、睡眠正常，大小便无明显异常，体力无明显下降，近期体重无明显增减。"

    /** 首次病程「病例特点」标准 2–3 行查体概括常规模板（与查房/日常病程保持统一风格） */
    const val CASE_SUMMARY_PE_TEMPLATE =
        "查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，神志清楚，自主体位，查体合作；口唇无发绀，双肺呼吸音清，未闻及明显干湿性啰音；心率 ___次/分，心律齐，各瓣膜听诊区未闻及明显病理性杂音；腹平软，无压痛及反跳痛；双下肢无明显水肿。"

    private const val HPI_TEMPLATE_MARKER = "一般情况常规模板："
    private const val CASE_SUMMARY_PE_MARKER = "查体概括常规模板："
    private val TRAILING_NOTE_IN_SNIPPET_REGEX =
        Regex("（(?:若有|若前文已提及|有异常阳性体征|未婚|异常阳性体征|外科/专科|如有)[^）]*）\\s*$")

    /** 旧版（v3 及以前）默认现病史提示：仅用于老用户无损升级，绝不覆盖用户手改内容 */
    internal val LEGACY_DEFAULT_HPI_PROMPT: String = """
全科通用 6 步主线（适用于任意内/外科或暂未明确单一病种的患者）：
1. 起病与诱因：起病时间（严格与主诉一致，区分总病程与本次加重时间）、缓急及明确诱因（受凉/劳累/饮食/外伤/停药漏服等）。
2. 主要症状特征与演变：部位、性质、程度、范围/放射、持续时长、发作频次、加重或缓解因素及动态变化。
3. 伴随症状与具鉴别意义的阴性症状：按鉴别需要选写关键阴性（切忌大段照抄无关阴性，前文已写尿少/黑便/腹泻时结尾勿再笼统写“二便正常”）。
4. 院前诊疗经过：就诊日期、医疗机构、主要检查结果及单位；具体药名、剂量、给药途径、频次及疗效；慢性病平素长期用药及近期停药/漏服史（入院后尚未出结果者勿写成院前）。
5. 入院目的：为进一步明确诊断及治疗拟“××”收入院。
6. 发病以来一般情况：精神、食欲/饮食、睡眠、大小便及近期体重变化。
    """.trimIndent()

    /** 新版默认现病史模板提示（含可直接套用与供 AI 补全的「发病以来一般情况」常规模板） */
    val DEFAULT_HPI_PROMPT: String = """
全科通用 6 步主线（适用于任意内/外科或暂未明确单一病种的患者）：
1. 起病与诱因：起病时间（严格与主诉一致，区分总病程与本次加重时间）、缓急及明确诱因（受凉/劳累/饮食/外伤/停药漏服等）。
2. 主要症状特征与演变：部位、性质、程度、范围/放射、持续时长、发作频次、加重或缓解因素及动态变化。
3. 伴随症状与具鉴别意义的阴性症状：按鉴别需要选写关键阴性（切忌大段照抄无关阴性，前文已写尿少/黑便/腹泻时结尾勿再笼统写“二便正常”）。
4. 院前诊疗经过：就诊日期、医疗机构、主要检查结果及单位；具体药名、剂量、给药途径、频次及疗效；慢性病平素长期用药及近期停药/漏服史（入院后尚未出结果者勿写成院前）。
5. 入院目的：为进一步明确诊断及治疗拟“××”收入院。
6. 发病以来一般情况：交代精神、饮食、睡眠、大小便、体力及体重变化。

$HPI_TEMPLATE_MARKER
$HPI_GENERAL_CONDITION_TEMPLATE（若前文已提及纳差、失眠、腹泻、少尿、黑便、乏力或消瘦等阳性表现，须如实改写对应项，严禁前后矛盾）
    """.trimIndent()

    /** 旧版（v3 及以前）默认首次病程「病例特点」提示：仅用于老用户无损升级，绝不覆盖用户手改内容 */
    internal val LEGACY_DEFAULT_CASE_SUMMARY_PROMPT: String =
        "提示（全科通用，支持一键依据入院记录 AI 生成）：\n1. 患者性别、年龄及主诉；\n2. 本次起病诱因、症状演变及院前诊治疗效（无鉴别意义的阴性项可省略）；\n3. 相关既往史、危险因素、长期用药及过敏史；\n4. 入院生命体征与重点阳性/具鉴别意义阴性体征；\n5. 已回报的关键实验室及影像检查日期与结果。"

    /** 新版默认首次病程「病例特点」模板提示（含 2–3 行生命体征与心肺腹查体概括常规模板） */
    val DEFAULT_CASE_SUMMARY_PROMPT: String = """
提示（全科通用，支持一键依据入院记录 AI 生成）：
1. 患者性别、年龄及主诉；
2. 本次起病诱因、症状演变及院前诊治疗效（无鉴别意义的阴性项可省略）；
3. 相关既往史、危险因素、长期用药及过敏史；
4. 入院生命体征与重点查体概括（2–3行：生命体征 + 阳性/具鉴别意义体征前置 + 心肺腹与双下肢常规概括）；
5. 已回报的关键实验室及影像检查日期与结果。

$CASE_SUMMARY_PE_MARKER
$CASE_SUMMARY_PE_TEMPLATE（有异常阳性体征请前置或替换对应部位，切忌整段照抄入院长体格检查）
    """.trimIndent()

    internal fun isLegacyDefaultHpiPrompt(raw: String): Boolean =
        raw.trim() == LEGACY_DEFAULT_HPI_PROMPT

    internal fun isLegacyDefaultCaseSummaryPrompt(raw: String): Boolean =
        raw.trim() == LEGACY_DEFAULT_CASE_SUMMARY_PROMPT

    /** 无损刷新已有患者块中仍为旧版内置默认的 templateHint（用户自定义内容绝不改动） */
    internal fun upgradeLegacyBlockTemplateHint(sectionKey: String, title: String, rawHint: String): String {
        val trimmed = rawHint.trim()
        if (trimmed.isEmpty()) return rawHint
        val isHpi = sectionKey == SectionKeys.HPI || title == "现病史"
        if (isHpi && isLegacyDefaultHpiPrompt(trimmed)) return DEFAULT_HPI_PROMPT
        val isCaseSummary = sectionKey == SectionKeys.CASE_SUMMARY || title.contains("病例特点")
        if (isCaseSummary && isLegacyDefaultCaseSummaryPrompt(trimmed)) return DEFAULT_CASE_SUMMARY_PROMPT
        return rawHint
    }

    /**
     * 为编辑器「填入正文」提取纯净可入病历的模板段与按钮文案：
     * - 现病史提取「一般情况常规模板」正文，按钮显示「填入一般情况」；
     * - 病例特点提取「查体概括常规模板」正文，按钮显示「填入查体模板」；
     * - 既往/个人/婚育/家族史/体格检查剥离「常规模板：」前缀与尾部括号注释，直接插入干净正文；
     * - 其他模板与用户完全自定义模板保持原样插入。
     */
    fun extractInsertableTemplateAction(templateHint: String): Pair<String, String> {
        val raw = templateHint.trim()
        if (raw.isEmpty()) return "填入正文" to ""

        val hpiIdx = raw.indexOf(HPI_TEMPLATE_MARKER)
        if (hpiIdx >= 0) {
            val body = raw.substring(hpiIdx + HPI_TEMPLATE_MARKER.length).trim()
            val clean = TRAILING_NOTE_IN_SNIPPET_REGEX.replace(body, "").trim()
            if (clean.isNotEmpty()) return "填入一般情况" to clean
        }

        val peSummaryIdx = raw.indexOf(CASE_SUMMARY_PE_MARKER)
        if (peSummaryIdx >= 0) {
            val body = raw.substring(peSummaryIdx + CASE_SUMMARY_PE_MARKER.length).trim()
            val clean = TRAILING_NOTE_IN_SNIPPET_REGEX.replace(body, "").trim()
            if (clean.isNotEmpty()) return "填入查体模板" to clean
        }

        if (raw.startsWith("常规模板：")) {
            val body = raw.removePrefix("常规模板：").trim()
            val clean = TRAILING_NOTE_IN_SNIPPET_REGEX.replace(body, "").trim()
            if (clean.isNotEmpty()) return "填入模板" to clean
        }

        if (raw.startsWith("全科标准常规模板")) {
            val nlIdx = raw.indexOf('\n')
            if (nlIdx >= 0 && nlIdx < raw.lastIndex) {
                val body = raw.substring(nlIdx + 1).trim()
                val clean = TRAILING_NOTE_IN_SNIPPET_REGEX.replace(body, "").trim()
                if (clean.isNotEmpty()) return "填入模板" to clean
            }
        }

        return "填入正文" to raw
    }

    fun buildGeneralDepartment(): DepartmentNode = DepartmentNode(
        id = DEPT_GENERAL_ID,
        name = "通用科室",
        diseases = listOf(
            buildDiseaseNode(DISEASE_GENERAL_ID, "通用模板", isGeneral = true)
        )
    )

    fun buildDefaultDepartments(): List<DepartmentNode> = listOf(
        buildGeneralDepartment()
    )

    /** 基于通用模板分类骨架为新创建的疾病谱生成一套可编辑默认文书结构 */
    fun buildBlankDiseaseCategories(diseaseName: String): List<DocCategoryNode> =
        buildDiseaseNode(UUID.randomUUID().toString(), diseaseName, isGeneral = true).categories

    private fun buildDiseaseNode(
        diseaseId: String,
        diseaseName: String,
        isGeneral: Boolean = false
    ): DiseaseNode = DiseaseNode(
        id = diseaseId,
        name = diseaseName,
        isGeneral = isGeneral,
        categories = listOf(
            buildAdmissionCategory(diseaseId),
            buildFirstCourseCategory(diseaseId),
            buildWardRoundCategory(diseaseId, diseaseName),
            buildDailyCourseCategory(diseaseId),
            buildAdmissionAssessCategory(diseaseId, diseaseName),
            buildDischargeAssessCategory(diseaseId, diseaseName),
            buildCommunicationCategory(diseaseId),
            buildDischargeCategory(diseaseId),
            buildOtherCategory(diseaseId)
        )
    )

    data class CourseTypePreset(
        val id: String,
        val title: String,
        val hint: String,
        val templateKind: String
    )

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
        CourseTypePreset("assess_change", "病情变化评估", "病情波动或方案调整", "admit_assess"),
        CourseTypePreset("assess_preop", "术前 / 操作前评估", "有创操作或手术前", "admit_assess"),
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

    /** 获取指定栏目在「+ 添加按日期记录」抽屉中的快捷类型预设（优先纳入用户在该科室/病种下自建的文书分类） */
    fun presetsForStage(disease: DiseaseNode, stage: RecordStage): List<CourseTypePreset> = when (stage) {
        RecordStage.COURSE -> COURSE_TYPE_PRESETS
        RecordStage.ASSESSMENT -> {
            val base = ASSESSMENT_TYPE_PRESETS.toMutableList()
            val baseTitles = base.map { it.title }.toSet()
            disease.categories
                .filter { it.stage == RecordStage.ASSESSMENT && it.title !in baseTitles && !it.title.contains("入院评估") && !it.title.contains("出院评估") }
                .forEach { cat ->
                    base += CourseTypePreset("cat_${cat.id}", cat.title, cat.deadlineHint, "cat:${cat.id}")
                }
            base
        }
        RecordStage.COMMUNICATION -> {
            val base = COMMUNICATION_TYPE_PRESETS.toMutableList()
            disease.categories
                .filter { it.stage == RecordStage.COMMUNICATION && it.title != "医患沟通记录" }
                .forEach { cat ->
                    base += CourseTypePreset("cat_${cat.id}", cat.title, cat.deadlineHint, "cat:${cat.id}")
                }
            base
        }
        RecordStage.OTHER -> {
            val customCats = disease.categories
                .filter { it.stage == RecordStage.OTHER }
                .map { cat ->
                    CourseTypePreset("cat_${cat.id}", cat.title, cat.deadlineHint.ifBlank { "自定义文书" }, "cat:${cat.id}")
                }
            val existingTitles = customCats.map { it.title }.toSet()
            customCats + OTHER_FALLBACK_PRESETS.filterNot { it.title in existingTitles }
        }
        else -> COURSE_TYPE_PRESETS
    }

    /** 按栏目与快捷类型匹配当前患者病种下的对应模板分块（完整复用用户自定义修改与 AI 绑定） */
    fun blocksForDatedPreset(
        disease: DiseaseNode,
        stage: RecordStage,
        preset: CourseTypePreset
    ): List<BlockTemplateNode> {
        if (preset.templateKind.startsWith("cat:")) {
            val catId = preset.templateKind.removePrefix("cat:")
            return disease.categories.firstOrNull { it.id == catId }?.blocks.orEmpty()
        }
        return when (stage) {
            RecordStage.COURSE -> blocksForCoursePreset(disease, preset)
            RecordStage.ASSESSMENT -> {
                val cat = if (preset.templateKind == "discharge_assess") {
                    disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT && it.title.contains("出院") }
                        ?: buildDischargeAssessCategory(disease.id, disease.name)
                } else {
                    disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT && it.title.contains("入院") }
                        ?: disease.categories.firstOrNull { it.stage == RecordStage.ASSESSMENT }
                        ?: buildAdmissionAssessCategory(disease.id, disease.name)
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
                val exactCat = disease.categories.firstOrNull { it.stage == RecordStage.OTHER && it.title == preset.title }
                if (exactCat != null) {
                    exactCat.blocks
                } else if (preset.templateKind == "other_default") {
                    disease.categories.firstOrNull { it.stage == RecordStage.OTHER }?.blocks.orEmpty()
                } else {
                    emptyList()
                }
            }
            else -> emptyList()
        }
    }

    /** 常规含标准模板的 5 个入院板块（AI 拆块时自动“特异性/阳性前置 + 模板去冲突补全”） */
    val STANDARDIZED_ADMISSION_KEYS: Set<String> = setOf(
        SectionKeys.PAST_HISTORY,
        SectionKeys.PERSONAL_HISTORY,
        SectionKeys.MARRIAGE_HISTORY,
        SectionKeys.FAMILY_HISTORY,
        SectionKeys.PE
    )

    /** 获取指定疾病谱的入院记录分块模板列表（复用用户自定义修改，缺失时回退标准 9 块） */
    fun admissionBlocksForDisease(disease: DiseaseNode): List<BlockTemplateNode> {
        val cat = disease.categories.firstOrNull { it.stage == RecordStage.ADMISSION && it.title.contains("入院记录") }
            ?: disease.categories.firstOrNull { it.stage == RecordStage.ADMISSION }
            ?: buildAdmissionCategory(disease.id)
        return cat.blocks
    }

    /** 首次病程默认独立「初步诊断」模板块 */
    fun buildFirstCoursePrelimDxBlock(d: String): BlockTemplateNode = BlockTemplateNode(
        id = "${d}_fc_prelim",
        title = "初步诊断",
        stage = RecordStage.COURSE,
        sectionKey = SectionKeys.PRELIM_DX,
        promptText = "提示：按主要诊断在前、并发症与伴随疾病在后的顺序逐项列出；诊断尚未完全明确者可写“××待查”。（可一键依据入院记录由 AI 自动生成）"
    )

    /** 按临床病程类型自动匹配当前患者病种下的对应模板分块（完整复用用户自定义修改） */
    fun blocksForCoursePreset(disease: DiseaseNode, preset: CourseTypePreset): List<BlockTemplateNode> {
        val cat = when (preset.templateKind) {
            "first" -> disease.categories.firstOrNull { it.stage == RecordStage.COURSE && it.title.contains("首次病程") }
            "daily" -> disease.categories.firstOrNull { it.stage == RecordStage.COURSE && it.title.contains("日常") }
            else -> disease.categories.firstOrNull { it.stage == RecordStage.COURSE && it.title.contains("查房") }
        } ?: when (preset.templateKind) {
            "first" -> buildFirstCourseCategory(disease.id)
            "daily" -> buildDailyCourseCategory(disease.id)
            else -> buildWardRoundCategory(disease.id, disease.name)
        }
        return cat.blocks
    }

    fun buildDailyCourseCategory(d: String): DocCategoryNode {
        val defaultSubj = """
患者今日一般情况尚可，精神、饮食、睡眠及大小便基本如常，无明显发热、胸闷、气促及新发疼痛不适。
查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，神志清楚，查体合作，双肺呼吸音清，未闻及明显干湿性啰音，心率 ___次/分，心律齐，各瓣膜听诊区未闻及明显病理性杂音，腹平软无压痛，双下肢无明显水肿。
        """.trimIndent()
        return DocCategoryNode(
            id = "${d}_daily",
            title = "日常病程记录",
            deadlineHint = "逐日 / 隔日记录病情演变",
            stage = RecordStage.COURSE,
            blocks = listOf(
                BlockTemplateNode(
                    id = "${d}_daily_subj",
                    title = "症状与体征",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_SUBJ,
                    promptText = defaultSubj,
                    prefillContent = true
                ),
                BlockTemplateNode(
                    id = "${d}_daily_labs",
                    title = "辅助检查",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_LABS,
                    promptText = "此处默认留空，可直接粘贴当日新回报检验、影像或心电图结果（注明检查日期与计量单位）。",
                    prefillContent = false
                ),
                BlockTemplateNode(
                    id = "${d}_daily_plan",
                    title = "病情分析与诊疗计划",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_PLAN,
                    promptText = "提示：可简要填入今日病情变化要点、新医嘱或调药意图，点击下方「AI 生成分析/计划」即可结合首程基线与今日症状体征、新辅检生成规范正文。",
                    prefillContent = false
                )
            )
        )
    }

    /* ==================== 1. 入院记录（9 个独立板块，既往/个人/婚育/家族严格拆分） ==================== */

    private fun buildAdmissionCategory(d: String): DocCategoryNode {
        val ccPrompt = "写法：促使本次就诊的主要症状（或体征）＋持续时间；慢性病急性加重者写明“总病程＋加重时间”，一般20字以内，且必须能推导第一初步诊断。\n多科示例：发热、咳嗽3天；反复上腹痛1年，加重伴黑便1天；突发右侧肢体无力4小时；胸痛2小时；发现右下腹痛6小时。"

        val hpiPrompt = DEFAULT_HPI_PROMPT

        val pePrompt = "全科标准常规模板（异常阳性体征请前置/替换对应部位，危重患者勿套“步入病房”，吸氧血氧须注明吸氧方式）：\n生命体征：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，SpO₂ ___%（未吸氧）。\n一般情况：发育正常，营养中等，神志清楚，自主体位，对答切题，查体合作。全身皮肤黏膜无黄染、皮疹及出血点，浅表淋巴结未触及肿大。\n头颈部：头颅无畸形，睑结膜无苍白，巩膜无黄染，双侧瞳孔等大等圆、直径约3 mm，对光反射灵敏；口唇无发绀，咽无充血，双侧扁桃体无肿大；颈软无抵抗，气管居中，甲状腺未触及肿大，颈静脉无怒张。\n胸肺部：胸廓对称无畸形，双侧呼吸动度对称，双肺叩诊清音，双肺呼吸音清，未闻及干湿性啰音及胸膜摩擦音。\n心脏：心前区无隆起，心界不大，心率 ___次/分，律齐，心音有力，各瓣膜听诊区未闻及病理性杂音。\n腹部：腹平软，无压痛、反跳痛及肌紧张，肝脾肋下未触及，Murphy征阴性，移动性浊音阴性，双肾区无叩击痛，肠鸣音正常（约4次/分）。\n脊柱四肢及神经：脊柱生理弯曲存在，四肢关节无红肿畸形、活动自如，双下肢无水肿；四肢肌力V级、肌张力正常，生理反射存在，病理反射未引出。（外科/专科异常情况可单列补充）"

        return DocCategoryNode(
            id = "${d}_admission",
            title = "入院记录",
            deadlineHint = "入院后24小时内完成",
            stage = RecordStage.ADMISSION,
            blocks = listOf(
                BlockTemplateNode("${d}_adm_cc", "主诉", RecordStage.ADMISSION, SectionKeys.CHIEF_COMPLAINT, ccPrompt),
                BlockTemplateNode("${d}_adm_hpi", "现病史", RecordStage.ADMISSION, SectionKeys.HPI, hpiPrompt),
                BlockTemplateNode(
                    "${d}_adm_past",
                    "既往史",
                    RecordStage.ADMISSION,
                    SectionKeys.PAST_HISTORY,
                    "常规模板：既往一般健康状况良好。否认高血压、糖尿病、冠心病、脑血管病等慢性病史；否认肝炎、结核、伤寒等传染病史；否认重大手术及外伤史；否认输血及血制品使用史；否认药物及食物过敏史；预防接种史随当地计划进行。（若有慢性病/手术/外伤/过敏等阳性史，须前置写明病程、用药名剂量频次疗效或过敏表现，并删除对应否认项）"
                ),
                BlockTemplateNode(
                    "${d}_adm_personal",
                    "个人史",
                    RecordStage.ADMISSION,
                    SectionKeys.PERSONAL_HISTORY,
                    "常规模板：生于原籍，久居本地，否认地方病流行区居住史及疫区疫水接触史，否认工业毒物、粉尘及放射性物质接触史，生活作息尚规律。否认吸烟史，否认饮酒史，否认吸毒及冶游史。（若有吸烟/饮酒/职业暴露史，须前置写明每日支数或饮酒量及年限、是否戒除及戒除年限）"
                ),
                BlockTemplateNode(
                    "${d}_adm_marriage",
                    "婚育史",
                    RecordStage.ADMISSION,
                    SectionKeys.MARRIAGE_HISTORY,
                    "常规模板：适龄结婚，配偶及子女均体健（未婚/离异/丧偶或子女情况按实际改写）。女性患者补充月经史：初潮年龄、经期/周期天数、末次月经日期或已绝经年龄，经量及有无痛经。"
                ),
                BlockTemplateNode(
                    "${d}_adm_family",
                    "家族史",
                    RecordStage.ADMISSION,
                    SectionKeys.FAMILY_HISTORY,
                    "常规模板：父母及兄弟姐妹体健（已故者注明死因及年龄），否认高血压、糖尿病、恶性肿瘤、早发心脑血管病（男<55岁、女<65岁）、猝死及家族遗传性疾病史。"
                ),
                BlockTemplateNode("${d}_adm_pe", "体格检查", RecordStage.ADMISSION, SectionKeys.PE, pePrompt),
                BlockTemplateNode(
                    "${d}_adm_labs",
                    "实验室及器械检查",
                    RecordStage.ADMISSION,
                    SectionKeys.LABS,
                    "提示：仅记录与本次住院相关、入院当时已获得的检查结果（严禁把入院后才回报的结果倒写成院前）。\n标准格式：日期＋检查机构＋检查项目＋关键阳性/重要阴性结果及计量单位（如血常规、生化、心电图、超声、CT/MRI、内镜或病理报告等）。"
                ),
                BlockTemplateNode(
                    "${d}_adm_dx",
                    "初步诊断",
                    RecordStage.ADMISSION,
                    SectionKeys.PRELIM_DX,
                    "提示：按主要疾病在前、并发症及伴随疾病在后逐项编号列出；主诉必须能推导第一诊断；诊断尚未明确者写“××待查”。另留出上级医师审核后的「入院诊断」栏位。"
                )
            )
        )
    }

    /* ==================== 2. 首次病程记录（8h 内 · 质控重点） ==================== */

    /** 首次病程「诊疗计划」默认可改写正文模板（预填正文，医生直接微调即可发送） */
    fun buildFirstCoursePlanBlock(d: String): BlockTemplateNode {
        val planDefault = """
1. 护理与监测：二级护理，清淡易消化饮食，密切监测生命体征及主要症状体征变化；
2. 完善检查：完善血常规、肝肾功能、电解质、凝血功能、心电图及相关影像学检查，进一步明确病因及评估病情，必要时请相关科室会诊；
3. 治疗方案：予对症支持及针对病因规范治疗，密切观察药物疗效及潜在不良反应；
4. 观察与病情告知：动态观察病情演变及检查回报结果，向患者及家属交代目前诊断、检查计划、治疗方案及潜在风险。
        """.trimIndent()
        return BlockTemplateNode(
            id = "${d}_fc_plan",
            title = "诊疗计划",
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.PLAN,
            promptText = planDefault,
            prefillContent = true
        )
    }

    private fun buildFirstCourseCategory(d: String): DocCategoryNode {
        val dxBasisPrompt = """
按①②③逐条对应每个主要诊断的证据（严禁写“现病史+既往史+查体+辅检”，查到属丙级病历）：
① 病史关键证据；
② 查体关键阳性/阴性证据；
③ 心电图/实验室/影像关键异常结果及单位。
        """.trimIndent()

        val ddxPrompt = "固定结构：疾病名称＋支持／不支持证据＋下一步排查或观察措施（列出 3–5 个核心鉴别诊断）。"

        return DocCategoryNode(
            id = "${d}_first_course",
            title = "首次病程记录",
            deadlineHint = "入院后8小时内完成 · 质控重点",
            stage = RecordStage.COURSE,
            blocks = listOf(
                BlockTemplateNode(
                    "${d}_fc_summary",
                    "病例特点",
                    RecordStage.COURSE,
                    SectionKeys.CASE_SUMMARY,
                    DEFAULT_CASE_SUMMARY_PROMPT
                ),
                buildFirstCoursePrelimDxBlock(d),
                BlockTemplateNode("${d}_fc_dx", "诊断依据", RecordStage.COURSE, SectionKeys.DX_BASIS, dxBasisPrompt),
                BlockTemplateNode("${d}_fc_ddx", "鉴别诊断", RecordStage.COURSE, SectionKeys.DDX, ddxPrompt),
                buildFirstCoursePlanBlock(d)
            )
        )
    }

    /* ==================== 3. 主治 / 主任查房记录（48h / 72h） ==================== */

    fun buildWardRoundCategory(d: String, diseaseName: String): DocCategoryNode {
        val defaultRoundSubj = """
今日【医师姓名】【主治/主任医师】查房，患者诉目前一般情况尚可，精神、饮食、睡眠及大小便基本如常，无明显发热、胸闷、气促及新发疼痛不适。
查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，神志清楚，自主体位，查体合作；口唇无发绀，双肺呼吸音清，未闻及明显干湿性啰音；心率 ___次/分，心律齐，各瓣膜听诊区未闻及明显病理性杂音；腹平软，无压痛及反跳痛；双下肢无明显水肿。
        """.trimIndent()
        return DocCategoryNode(
            id = "${d}_ward_round",
            title = "主治 / 主任查房记录",
            deadlineHint = "主治48h / 主任72h 内完成",
            stage = RecordStage.COURSE,
            blocks = listOf(
                BlockTemplateNode(
                    id = "${d}_wr_subj",
                    title = "症状与查体",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_SUBJ,
                    promptText = defaultRoundSubj,
                    prefillContent = true
                ),
                BlockTemplateNode(
                    id = "${d}_wr_labs",
                    title = "辅助检查",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_LABS,
                    promptText = "此处默认留空，可直接粘贴或回传电脑 HIS 新回报的检验、影像或心电图结果（注明检查日期与计量单位）。",
                    prefillContent = false
                ),
                BlockTemplateNode(
                    id = "${d}_wr_analysis",
                    title = "病情分析与诊断依据",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_ANALYSIS,
                    promptText = "提示（${diseaseName}方向）：\n可点「从首程导入」沿用首程诊断与诊断依据后微调；也可录入今日变化要点后点「AI 生成分析/计划」，自动结合首程基线与今日症状查体、新辅检生成查房分析与诊断依据。",
                    prefillContent = false
                ),
                BlockTemplateNode(
                    id = "${d}_wr_ddx",
                    title = "鉴别诊断",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_DDX,
                    promptText = "提示：可先点「从首程导入」沿用首程鉴别诊断，再结合新增检验/影像结果与治疗反应递进修改。",
                    prefillContent = false
                ),
                BlockTemplateNode(
                    id = "${d}_wr_plan",
                    title = "诊疗计划",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_PLAN,
                    promptText = "提示：可简要录入今日上级医师指示、新医嘱或复查安排，点「AI 生成计划」自动结合首程与今日症状查体、新辅检生成规范查房诊疗计划。",
                    prefillContent = false
                )
            )
        )
    }

    /* ==================== 4. 入院评估 & 出院评估（精简对称四维） ==================== */

    private fun buildAdmissionAssessCategory(d: String, diseaseName: String): DocCategoryNode = DocCategoryNode(
        id = "${d}_assess",
        title = "入院评估",
        deadlineHint = "入院当天完成",
        stage = RecordStage.ASSESSMENT,
        blocks = listOf(
            BlockTemplateNode(
                "${d}_assess_body",
                "入院评估（四维）",
                RecordStage.ASSESSMENT,
                SectionKeys.ADMISSION_ASSESS,
                "提示（${diseaseName}方向，支持一键「AI 依首程生成」）：\n一、诊断评估：考虑诊断及待查问题；支持依据、尚缺证据及拟查项目。\n二、诊疗计划评估：（1）护理监护饮食活动；（2）检查与会诊及目的；（3）治疗方案、选择依据、主要风险及监测。\n三、疗效评估：预期目标、观察指标及复评时间；已治疗者写实际效果与不良反应。\n四、预后评估：（1）预后判断及依据；（2）主要并发症风险及观察预防措施。"
            )
        )
    )

    fun buildDischargeAssessCategory(d: String, diseaseName: String): DocCategoryNode = DocCategoryNode(
        id = "${d}_discharge_assess",
        title = "出院评估",
        deadlineHint = "出院前 / 出院24h内完成",
        stage = RecordStage.ASSESSMENT,
        blocks = listOf(
            BlockTemplateNode(
                "${d}_dis_assess_body",
                "出院评估（四维）",
                RecordStage.ASSESSMENT,
                SectionKeys.DISCHARGE_ASSESS,
                "提示（${diseaseName}方向，支持一键「AI 依出院/全病程生成」）：\n一、诊断评估：出院最终诊断；入院与出院诊断是否符合（如有修正写明依据）。\n二、疗效评估：症状体征改善情况、关键检验/影像前后对比及住院总体转归（治愈/好转/未愈）。\n三、出院状态与预后评估：生命体征平稳、切口/管路/达出院标准情况；近远期预后判断及复发/并发症风险。\n四、延续随访评估：出院带药核对、居家监测与康复指导、门诊复诊时间及患方宣教落实情况。"
            )
        )
    )

    /* ==================== 5. 医患沟通记录（4 场景可编辑预设话术底稿） ==================== */

    fun buildCommunicationCategory(d: String): DocCategoryNode {
        val admitCommDraft = """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 病情告知：已向患方详细告知患者目前主要症状、体征及初步考虑诊断【___】，目前尚需进一步完善相关检查以明确诊断及评估病情严重程度；告知疾病本身可能存在病情进展、反复或出现相关并发症等风险。
2. 诊疗方案及风险：拟予住院期间相应级别护理、监测生命体征，完善实验室及影像学检查，并予对症及规范药物治疗（必要时行有创检查或手术者将另行签署知情同意书）；已告知诊疗方案的预期效果、主要潜在风险及替代选择。
3. 费用说明：结合当前病情预估住院总费用约 ___ 元，说明实际费用将随病情演变、住院天数、检查项目及耗材使用动态调整，医保报销按相关政策核算，自费项目将提前单独告知并确认。
4. 患方意见：患方对上述病情、方案、风险及费用说明表示理解并同意配合治疗，双方签署确认。
        """.trimIndent()
        val resultCommDraft = """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 新回报结果与病情评估：已向患方通报近期关键检验及影像/器械检查结果：【___】，并结合当前症状体征说明其临床意义及诊断明确/修正情况。
2. 后续方案与风险告知：结合检查结果，后续拟调整/明确诊疗方案为【___】（含拟行检查、药物调整或操作/手术安排），已充分告知预期获益、主要并发症/不良反应风险及替代方案（有创操作另签知情同意书）。
3. 费用变化说明：已就调整方案后可能涉及的检查、药品或耗材费用变化及医保/自费政策作进一步说明。
4. 患方意见：患方充分提问并获解答，表示理解并同意按上述方案继续诊治，双方签署确认。
        """.trimIndent()
        val changeCommDraft = """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 病情变化 / 拒绝暂缓事项：已向患方如实告知患者目前病情变化表现【___】及临床判断（或记录患方因【___】原因要求暂缓/拒绝【___】检查或治疗项目）。
2. 处置措施与风险告知：已详细说明下一步应急处置/调整方案，并着重告知病情继续进展或暂缓/拒绝该项诊治可能带来的漏诊、延误治疗、病情加重甚至危及生命等不良后果及可替代的观察处理措施。
3. 费用与后续安排：已说明相关处置对费用的影响及密切监测安排，如有变化随时复评沟通。
4. 患方意见：患方表示已充分知晓上述风险与后果，确认自身选择并签字，双方签署确认。
        """.trimIndent()
        val dischargeCommDraft = """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 出院评估告知：告知患方目前患者症状体征平稳，复查关键指标较前改善，经综合评估已达出院标准，准予办理出院。
2. 出院带药核对：已逐一核对出院带药名称、规格、每次剂量、服用时间及疗程（详见出院记录/处方），重点交代不可擅自漏服、减量或停药，注意观察药物不良反应。
3. 居家康复与随访：交代清淡均衡饮食、规律作息、戒烟限酒、循序渐进活动与居家症状/指标监测；明确出院后 ___ 周至相应专科门诊复诊复查【___】，未回报告及时追踪。
4. 急症就医警示：如居家期间出现原有症状明显加重、持续高热、胸闷气促、意识障碍或其他突发不适，须立即就近急诊就诊。
5. 患方意见：患方表示已完全理解并掌握上述注意事项，同意出院安排，双方签署确认。
        """.trimIndent()
        return DocCategoryNode(
            id = "${d}_comm",
            title = "医患沟通记录",
            deadlineHint = "必写日期时间、对象关系及双方签署",
            stage = RecordStage.COMMUNICATION,
            blocks = listOf(
                BlockTemplateNode(
                    id = "${d}_comm_1",
                    title = "医患沟通 · 入院首次谈话",
                    stage = RecordStage.COMMUNICATION,
                    sectionKey = SectionKeys.COMM_ADMIT,
                    promptText = admitCommDraft,
                    prefillContent = true
                ),
                BlockTemplateNode(
                    id = "${d}_comm_2",
                    title = "医患沟通 · 结果回报 / 方案明确",
                    stage = RecordStage.COMMUNICATION,
                    sectionKey = SectionKeys.COMM,
                    promptText = resultCommDraft,
                    prefillContent = true
                ),
                BlockTemplateNode(
                    id = "${d}_comm_3",
                    title = "医患沟通 · 病情变化 / 拒绝暂缓",
                    stage = RecordStage.COMMUNICATION,
                    sectionKey = SectionKeys.COMM,
                    promptText = changeCommDraft,
                    prefillContent = true
                ),
                BlockTemplateNode(
                    id = "${d}_comm_4",
                    title = "医患沟通 · 出院前谈话",
                    stage = RecordStage.COMMUNICATION,
                    sectionKey = SectionKeys.COMM_DISCHARGE,
                    promptText = dischargeCommDraft,
                    prefillContent = true
                )
            )
        )
    }

    /* ==================== 6. 出院记录（含全科通用出院健康宣教于最后一块） ==================== */

    fun buildDischargeOrdersBlock(d: String): BlockTemplateNode {
        val draft = """
出院情况：患者目前一般情况良好，精神、饮食、睡眠及大小便基本如常，原有主要症状明显缓解，无明显发热、胸闷、气促及新发疼痛不适。查体：生命体征平稳，神志清楚，双肺呼吸音清，未闻及明显干湿性啰音，心率齐、未闻及明显病理性杂音，腹平软无压痛，双下肢无明显水肿（切口/穿刺处愈合良好、无渗血渗液）。综合评估达出院标准，予办理出院。

出院医嘱：
1. 饮食与生活方式：清淡均衡饮食，规律作息，戒烟限酒，避免劳累受凉，循序渐进恢复日常活动，居家监测体温、血压及症状变化。
2. 出院带药：【请按出院处方逐药核对通用名、规格、每次剂量、途径、频次及疗程，遵医嘱规范服药，切勿擅自停药或调量】。
3. 门诊随访与复查：出院后 ___ 周携出院记录至相应专科门诊复诊，复查【___】；尚未回报之检查结果请按时追踪并携结果复诊。
4. 急症警示：如出现原有症状反复加重、持续高热、胸闷气促、明显疼痛、意识改变或其他突发不适，请立即就近急诊就诊。
        """.trimIndent()
        return BlockTemplateNode(
            id = "${d}_dis_orders",
            title = "出院 · 出院情况与医嘱",
            stage = RecordStage.DISCHARGE,
            sectionKey = SectionKeys.DISCHARGE_ORDERS,
            promptText = draft,
            prefillContent = true
        )
    }

    private fun buildDischargeCategory(d: String): DocCategoryNode {
        val (eduTitle, eduContent) = dischargeEducationGeneral()
        return DocCategoryNode(
            id = "${d}_discharge",
            title = "出院记录",
            deadlineHint = "出院后24小时内完成",
            stage = RecordStage.DISCHARGE,
            blocks = listOf(
                BlockTemplateNode(
                    "${d}_dis_admit",
                    "出院 · 入院时情况",
                    RecordStage.DISCHARGE,
                    SectionKeys.DISCHARGE_ADMIT,
                    "提示：套用时若已填写首次病程「病例特点」将自动预填，也可点上方「从首程导入病例特点」随时重新同步；随后核对入院/出院日期、诊断及手术名称即可。"
                ),
                BlockTemplateNode(
                    "${d}_dis_course",
                    "出院 · 诊疗经过",
                    RecordStage.DISCHARGE,
                    SectionKeys.DISCHARGE_COURSE,
                    "提示（支持一键「AI 汇总病程生成」）：\n【实验室检查】日期、关键结果及动态变化；\n【器械检查】日期、项目、主要所见及结论（含病理）；\n【诊疗经过】主要治疗及调整原因 → 手术/操作日期、名称、发现与结果 → 疗效 → 并发症及处理 → 出院依据。"
                ),
                buildDischargeOrdersBlock(d),
                BlockTemplateNode(
                    id = "${d}_dis_edu",
                    title = eduTitle,
                    stage = RecordStage.DISCHARGE,
                    sectionKey = SectionKeys.HEALTH_EDU,
                    promptText = eduContent,
                    prefillContent = true // 固定指南宣教文本默认直接填入正文，免重复口述、可一键直发 HIS
                )
            )
        )
    }

    /* ==================== 7. 其他文书（术前/阶段小结、会诊转科、特殊记录） ==================== */

    fun buildOtherCategory(d: String): DocCategoryNode = DocCategoryNode(
        id = "${d}_other",
        title = "其他文书",
        deadlineHint = "术前小结 / 会诊转科 / 特殊操作",
        stage = RecordStage.OTHER,
        blocks = listOf(
            BlockTemplateNode(
                "${d}_other_summary",
                "阶段小结 / 术前小结",
                RecordStage.OTHER,
                SectionKeys.FREE,
                "提示：简要病史与目前诊断 → 入院后重要检查及治疗经过 → 拟行手术/操作名称、指征、术前准备及风险防范措施。"
            ),
            BlockTemplateNode(
                "${d}_other_consult",
                "会诊 / 转科记录",
                RecordStage.OTHER,
                SectionKeys.FREE,
                "提示：简要病情摘要 → 关键阳性体征及辅助检查 → 已行主要治疗及疗效 → 请求会诊目的 / 转科原因及目前注意事项。"
            ),
            BlockTemplateNode(
                "${d}_other_proc",
                "操作 / 抢救记录",
                RecordStage.OTHER,
                SectionKeys.FREE,
                "提示：具体日期时间 → 操作/抢救指征与病情变化 → 过程、用药剂量途径与生命体征变化 → 结果及后续监测交代。"
            )
        )
    )

    private fun dischargeEducationGeneral(): Pair<String, String> =
        "出院健康宣教（全科通用）" to """
1. 规范用药：严格按出院带药清单按时按量服药，切勿因症状好转自行停药、漏服或增减剂量；若需合用其他处方药、止痛药或保健品，请先咨询医师。
2. 饮食与作息：保持清淡均衡饮食，控制油盐摄入，多选新鲜蔬菜水果、全谷物及优质蛋白；戒烟并远离二手烟，限制或避免饮酒；规律作息，注意保暖、预防感染，避免熬夜与过度劳累。
3. 活动与康复：病情稳定后循序渐进恢复日常活动与适度锻炼，避免突然剧烈运动或负重；有手术切口或穿刺部位者保持局部清洁干燥，按医嘱换药拆线，如出现红肿、渗液、疼痛加重或发热应及时复诊。
4. 居家监测与复诊：按病情记录血压、心率、血糖、体温或体重变化，携带出院记录与监测记录按时至对应专科门诊复诊，并及时追踪出院时尚未回报的检验/病理结果。
5. 急症识别：如出院后出现持续剧烈疼痛、明显胸闷气促、高热不退、黑便呕血、意识障碍、突发言语不清或肢体无力等警示症状，请立即前往急诊就诊或呼叫120。
        """.trimIndent()
}
