package com.hidble.phonekeyboard.clinical

import java.util.UUID

/**
 * 内置默认临床模板树工厂（全面去院名化，按 科室 → 疾病谱[首位为通用] → 文书分类 → 分块模板 组织）。
 * 入院记录已按分块式 HIS 规范将「既往史」「个人史」「婚育史」「家族史」拆为 4 个独立分块；
 * 附录 6 大健康宣教收纳在对应疾病谱「出院记录」分类的最后一个分块（标记 prefillContent = true，勾选即用）。
 */
object ClinicalTemplateCatalog {

    const val DEPT_GENERAL_ID = "dept_general"
    const val DEPT_CARDIO_ID = "dept_cardiology"
    const val DISEASE_GENERAL_ID = "disease_general"
    const val DISEASE_ACS_ID = "disease_acs"
    const val DISEASE_HF_ID = "disease_hf"
    const val DISEASE_HTN_ID = "disease_htn"
    const val DISEASE_PSVT_ID = "disease_psvt"
    const val DISEASE_AF_ID = "disease_af"
    const val DISEASE_SYNCOPE_ID = "disease_syncope"
    const val DISEASE_ATHERO_ID = "disease_athero"

    /** 仅以下内置心血管内科特定病种采用心内专科提示词；其余（含通用模板及任意新建科室/病种）一律采用全科通用提示词，杜绝心内模板泄漏 */
    private val CARDIO_SPECIFIC_DISEASE_IDS: Set<String> = setOf(
        DISEASE_ACS_ID,
        DISEASE_HF_ID,
        DISEASE_HTN_ID,
        DISEASE_PSVT_ID,
        DISEASE_AF_ID,
        DISEASE_SYNCOPE_ID,
        DISEASE_ATHERO_ID
    )

    private fun isGeneralLikeDisease(diseaseId: String): Boolean = diseaseId !in CARDIO_SPECIFIC_DISEASE_IDS

    fun buildGeneralDepartment(): DepartmentNode = DepartmentNode(
        id = DEPT_GENERAL_ID,
        name = "通用科室",
        diseases = listOf(
            buildDiseaseNode(DISEASE_GENERAL_ID, "通用模板", isGeneral = true)
        )
    )

    fun buildDefaultDepartments(): List<DepartmentNode> = listOf(
        buildGeneralDepartment(),
        DepartmentNode(
            id = DEPT_CARDIO_ID,
            name = "心血管内科",
            diseases = listOf(
                buildDiseaseNode(DISEASE_GENERAL_ID, "通用模板", isGeneral = true),
                buildDiseaseNode(DISEASE_ACS_ID, "胸痛 / ACS"),
                buildDiseaseNode(DISEASE_HF_ID, "心力衰竭"),
                buildDiseaseNode(DISEASE_HTN_ID, "高血压"),
                buildDiseaseNode(DISEASE_PSVT_ID, "心悸 / 阵发性室上速"),
                buildDiseaseNode(DISEASE_AF_ID, "房颤 / 心律失常"),
                buildDiseaseNode(DISEASE_SYNCOPE_ID, "晕厥 / 头晕"),
                buildDiseaseNode(DISEASE_ATHERO_ID, "动脉粥样硬化")
            )
        )
    )

    /** 基于模板分类骨架为新创建的疾病谱生成一套可编辑默认文书结构 */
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
        val isGen = isGeneralLikeDisease(d)
        val defaultSubj = if (isGen) {
            """
患者今日一般情况尚可，精神、饮食、睡眠及大小便基本如常，无明显发热、胸闷、气促及新发疼痛不适。
查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，神志清楚，查体合作，双肺呼吸音清，未闻及明显干湿性啰音，心率 ___次/分，心律齐，各瓣膜听诊区未闻及明显病理性杂音，腹平软无压痛，双下肢无明显水肿。
            """.trimIndent()
        } else {
            """
患者今日一般情况尚可，无明显胸痛、胸闷、心悸、气促及头晕黑矇，饮食、睡眠、尿量及大便基本如常。
查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，SpO₂ ___%（未吸氧），颈静脉无怒张，双肺呼吸音清，双肺底未闻及明显湿啰音，心率 ___次/分，心律齐，各瓣膜听诊区未闻及明显病理性杂音，腹平软，双下肢无明显水肿。
            """.trimIndent()
        }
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
        val isGen = isGeneralLikeDisease(d)
        val ccPrompt = when (d) {
            DISEASE_ACS_ID -> "写法：主要症状或体征＋持续时间；加重者注明加重时间（一般20字以内）。\n参考示例：胸痛2小时；反复胸闷3月，加重2小时。"
            DISEASE_HF_ID -> "写法：总病程＋加重时间（一般20字以内）。\n参考示例：反复活动后气促3年，加重3天。"
            DISEASE_HTN_ID -> "写法：血压升高年限＋本次就诊主症及持续时间（20字以内）。\n参考示例：发现血压升高10年，头晕1天。"
            DISEASE_PSVT_ID -> "写法：总病程＋本次加重时长（20字以内）。\n参考示例：反复心悸1周，加重2小时。"
            DISEASE_AF_ID -> "写法：总病程＋本次加重时长（20字以内）。\n参考示例：反复心悸、胸闷6月，加重2天。"
            DISEASE_SYNCOPE_ID -> "写法：晕厥或头晕发作特点＋时间（20字以内）。\n参考示例：突发意识丧失20秒；反复头晕3天。"
            else -> "写法：促使本次就诊的主要症状（或体征）＋持续时间；慢性病急性加重者写明“总病程＋加重时间”，一般20字以内，且必须能推导第一初步诊断。\n多科示例：发热、咳嗽3天；反复上腹痛1年，加重伴黑便1天；突发右侧肢体无力4小时；胸痛2小时；发现右下腹痛6小时。"
        }

        val hpiPrompt = when (d) {
            DISEASE_ACS_ID -> """
按时间脉络口述以下要素：
1. 起病与诱因：何时、何诱因（步行/劳累/静息）出现胸痛。
2. 症状特点：部位（胸骨后/心前区）、性质（压榨样/闷痛）、范围、放射部位（左肩/背）、程度、持续时长、缓解及再发演变；与深呼吸/转身/进食关系。
3. 伴随与鉴别阴性症状：大汗；无撕裂样背痛、无明显呼吸困难/黑矇/晕厥、无发热咳嗽咯血、无反酸呕吐上腹痛。
4. 院前诊疗：急诊心电图（导联ST-T变化）、hs-cTnT数值及单位、血压、阿司匹林/硝酸甘油剂量途径与疗效。
5. 入院目前情况：拟诊入院原因、目前有无持续胸痛、精神/饮食/睡眠/大小便及近期体重变化。

参考范例：患者于入院前2小时步行时出现胸骨后压榨样疼痛，范围约手掌大小，向左肩放射，程度较重，持续约30分钟，休息后稍缓解，随后静息时再次发作。疼痛与深呼吸、转身及进食无明显关系，伴大汗，无撕裂样背痛，无明显呼吸困难、黑矇、晕厥，无发热、咳嗽、咯血，无反酸、嗳气、呕吐及上腹痛。急诊心电图示V4–V6导联ST段水平压低0.1 mV，初测hs-cTnT 32 ng/L；血压142/86 mmHg，予阿司匹林300 mg嚼服、硝酸甘油0.5 mg舌下含服后疼痛减轻。为进一步诊治拟“急性冠脉综合征”收入院。入院时无持续胸痛，精神稍差，睡眠欠佳，饮食、大小便及近期体重无明显变化。
            """.trimIndent()

            DISEASE_HF_ID -> """
按时间脉络口述以下要素：
1. 慢性心衰基础：几年前起病、曾查心超 LVEF、平时长期用药（药名/剂量/频次）、平素活动耐量（如步行300米气促）及夜间能否平卧。
2. 本次加重：诱因（受凉/劳累/漏服药）、气促发展至静息/不能平卧/夜间憋醒、双下肢对称水肿、每日尿量、近3天体重增加公斤数。
3. 伴随与鉴别阴性症状：白痰；无胸痛、持续心悸、黑矇晕厥、发热脓痰咯血及单侧腿痛。
4. 院前诊疗：急诊静脉利尿剂量、2小时尿量及症状缓解程度。
5. 一般情况：精神、食欲、睡眠、大便情况（前文已写尿少时，切忌结尾写“二便正常”）。

参考范例：患者3年前开始反复活动后气促，外院心超示LVEF 35%，予呋塞米20 mg每日1次口服等治疗后平素步行约300米气促、夜间可平卧。3天前受凉后气促加重至静息时亦有，夜间需垫高枕头并曾憋醒坐起；双下肢对称性水肿、尿量减少至每日约600 mL，3天体重增加2 kg。伴咳少量白痰，无胸痛、持续心悸、黑矇晕厥，无发热脓痰咯血及单侧下肢疼痛。急诊予呋塞米20 mg静注后2小时尿量约500 mL，仍不能平卧遂收入院。病程中精神及食欲下降，夜间憋气睡眠差，大便正常。
            """.trimIndent()

            DISEASE_HTN_ID -> """
按时间脉络口述以下要素：
1. 既往血压基线：发现年限、最高血压、平时规律用药（药名/剂量/频次）及平时控制水平。
2. 本次诱因与症状：是否漏服/停药、头昏发胀特点（有无天旋地转感）、本次血压数值。
3. 靶器官及鉴别阴性症状：无突发剧烈头痛、视物模糊/复视、言语不清、肢体无力；无胸痛、呼吸困难、心悸、晕厥；无恶心呕吐及明显尿量减少。
4. 处理经过与目前情况：恢复用药/调整后复测血压及症状变化、入院目的、饮食睡眠大小便及体重。

参考范例：患者10年前发现血压升高，既往非同日多次诊室血压升高，最高180/100 mmHg，平素口服氨氯地平5 mg每日1次，血压多在130/80 mmHg左右。近3天漏服药物，1天前出现头部昏沉发胀，无天旋地转感，测血压180/100 mmHg，休息后仍高。无突发剧烈头痛、视物模糊、复视、言语不清、肢体无力，无胸痛、呼吸困难、心悸、晕厥，无恶心呕吐及明显尿量减少。恢复原用药当日复测156/92 mmHg，头晕减轻未完全消失遂收入院。近期精神尚可，饮食、睡眠、大小便及体重无明显变化。
            """.trimIndent()

            DISEASE_PSVT_ID -> """
按时间脉络口述以下要素：
1. 起病特点：何时起病、是否突发突止、自觉心跳快而规整还是不齐、每次持续时长及间歇期表现。
2. 本次发作：诱因（浓茶/咖啡/熬夜/无明显诱因）、持续时间、伴随轻度胸闷；无压榨痛、明显气促、黑矇、晕厥、发热呕吐腹泻、怕热多汗手抖及体重下降。
3. 急诊记录与转复：发作时心电图（规整窄QRS波、心率、QRS时限）、血压、改良Valsalva或药物转复结果（转窦后心率及症状消失）。
4. 入院目的及目前饮食、睡眠、大小便、体重情况。
            """.trimIndent()

            DISEASE_AF_ID -> """
按时间脉络口述以下要素：
1. 起病与演变：何时开始反复心悸/胸闷、自觉心跳快而不规整、阵发还是持续、活动耐量变化。
2. 伴随与鉴别阴性症状：无黑矇晕厥、压榨性胸痛、言语不清及肢体偏瘫；无怕热多汗手抖、发热感染等诱因。
3. 院前诊疗与抗凝史：发作时心电图示房颤及心室率、平时是否规律抗凝及控制室率（药名/剂量/频次）、急诊处理疗效。
4. 入院目的及目前精神、饮食、睡眠、大小便及体重情况。
            """.trimIndent()

            DISEASE_SYNCOPE_ID -> """
按时间脉络口述以下要素：
1. 发作情境与前驱：发作时体位（久站/起立/活动/平卧）、有无恶心出汗眼前发黑等前驱症状。
2. 意识丧失细节：持续秒数、自行清醒速度、有无定向障碍；目击者描述有无抽搐、舌咬伤、口吐白沫及大小便失禁。
3. 鉴别阴性症状：无胸痛、剧烈头痛、复视、构音障碍、肢体无力、黑便呕血。
4. 院前检查与用药：卧立位血压、发作时血糖、心电图、血红蛋白；平时降压/利尿剂等用药。
5. 目前神志、饮食、睡眠、大小便及体重情况。
            """.trimIndent()

            else -> """
全科通用 6 步主线（适用于任意内/外科或暂未明确单一病种的患者）：
1. 起病与诱因：起病时间（严格与主诉一致，区分总病程与本次加重时间）、缓急及明确诱因（受凉/劳累/饮食/外伤/停药漏服等）。
2. 主要症状特征与演变：部位、性质、程度、范围/放射、持续时长、发作频次、加重或缓解因素及动态变化。
3. 伴随症状与具鉴别意义的阴性症状：按鉴别需要选写关键阴性（切忌大段照抄无关阴性，前文已写尿少/黑便/腹泻时结尾勿再笼统写“二便正常”）。
4. 院前诊疗经过：就诊日期、医疗机构、主要检查结果及单位；具体药名、剂量、给药途径、频次及疗效；慢性病平素长期用药及近期停药/漏服史（入院后尚未出结果者勿写成院前）。
5. 入院目的：为进一步明确诊断及治疗拟“××”收入院。
6. 发病以来一般情况：精神、食欲/饮食、睡眠、大小便及近期体重变化。
            """.trimIndent()
        }

        val pePrompt = when (d) {
            DISEASE_HF_ID -> "常规模板：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，SpO₂ ___%（吸氧/未吸氧）。神志清楚，半坐位/端坐位，查体合作。口唇无明显发绀，颈静脉无/见充盈怒张，肝颈静脉回流征阴/阳性。双肺呼吸音粗/清，双肺底可闻及/未闻及湿啰音。心界向左下扩大/正常，心率 ___次/分，律齐/不齐，各瓣膜听诊区未闻及明显病理性杂音。腹平软，无压痛及反跳痛，肝脾肋下未触及，移动性浊音阴性。双下肢见/无对称性凹陷性水肿。生理反射存在，病理反射未引出。"
            DISEASE_AF_ID -> "常规模板：T ___℃、P ___次/分（脉率）、R ___次/分、BP ___/___ mmHg，SpO₂ ___%（未吸氧）。神志清楚，自主体位，查体合作。颈静脉无怒张，双肺呼吸音清，未闻及明显干湿啰音。心界正常，心率 ___次/分，心律绝对不齐，第一心音强弱不等，存在/无脉搏短绌，各瓣膜听诊区未闻及明显病理性杂音。腹平软，无压痛反跳痛。双下肢无水肿。神经系统查体未见明显定位体征。"
            DISEASE_SYNCOPE_ID -> "常规模板：T ___℃、P ___次/分、R ___次/分、卧位BP ___/___ mmHg、立位3分钟BP ___/___ mmHg（双上肢血压对称），SpO₂ ___%（未吸氧）。神志清楚，自主体位，对答切题。双侧瞳孔等大等圆，对光反射灵敏，无眼震，颈软。双肺呼吸音清，未闻及干湿啰音。心率 ___次/分，律齐，各瓣膜区未闻及病理性杂音。腹软无压痛。四肢肌力V级、肌张力正常，共济运动稳准，病理征阴性。"
            else -> "全科标准常规模板（异常阳性体征请前置/替换对应部位，危重患者勿套“步入病房”，吸氧血氧须注明吸氧方式）：\n生命体征：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，SpO₂ ___%（未吸氧）。\n一般情况：发育正常，营养中等，神志清楚，自主体位，对答切题，查体合作。全身皮肤黏膜无黄染、皮疹及出血点，浅表淋巴结未触及肿大。\n头颈部：头颅无畸形，睑结膜无苍白，巩膜无黄染，双侧瞳孔等大等圆、直径约3 mm，对光反射灵敏；口唇无发绀，咽无充血，双侧扁桃体无肿大；颈软无抵抗，气管居中，甲状腺未触及肿大，颈静脉无怒张。\n胸肺部：胸廓对称无畸形，双侧呼吸动度对称，双肺叩诊清音，双肺呼吸音清，未闻及干湿性啰音及胸膜摩擦音。\n心脏：心前区无隆起，心界不大，心率 ___次/分，律齐，心音有力，各瓣膜听诊区未闻及病理性杂音。\n腹部：腹平软，无压痛、反跳痛及肌紧张，肝脾肋下未触及，Murphy征阴性，移动性浊音阴性，双肾区无叩击痛，肠鸣音正常（约4次/分）。\n脊柱四肢及神经：脊柱生理弯曲存在，四肢关节无红肿畸形、活动自如，双下肢无水肿；四肢肌力V级、肌张力正常，生理反射存在，病理反射未引出。（外科/专科异常情况可单列补充）"
        }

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
                    if (isGen) {
                        "提示：仅记录与本次住院相关、入院当时已获得的检查结果（严禁把入院后才回报的结果倒写成院前）。\n标准格式：日期＋检查机构＋检查项目＋关键阳性/重要阴性结果及计量单位（如血常规、生化、心电图、超声、CT/MRI、内镜或病理报告等）。"
                    } else {
                        "提示：仅写与本次住院相关、当时已获得的结果（勿把入院后尚未出结果的内容写成院前）。\n格式：日期＋检查机构＋检查项目＋主要结果及单位（如心电图、hs-cTnT、NT-proBNP、心超、胸片等）。"
                    }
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
        val planDefault = when (d) {
            DISEASE_ACS_ID -> """
1. 护理监护与饮食：一级护理，心电、血压及血氧饱和度监测，卧床休息，低盐低脂饮食（未吸氧SpO₂正常暂不常规吸氧）；
2. 完善检查与会诊：完善血常规、肝肾功能、电解质、凝血功能、心肌损伤标志物动态复查、12导联心电图及心脏超声，评估缺血/出血风险，必要时请介入团队评估冠脉造影时机；
3. 治疗方案：排查主动脉夹层、活动性出血及过敏史后，予规范抗血小板、抗凝、调脂稳斑及抗心肌缺血治疗，密切监测血压与心率；
4. 观察复查与病情告知：严密观察胸痛再发、血压、心率、尿量及出血征象，再发胸痛即刻复查心电图；向患者及家属交代病情风险及后续诊疗方案。
            """.trimIndent()

            DISEASE_HF_ID -> """
1. 护理监护与饮食：一级护理，心电及血氧监测，半坐位休息，低盐限液饮食，准确记录24小时出入量并监测晨起体重；
2. 完善检查查诱因：完善血常规、肝肾功能、电解质、NT-proBNP、心肌损伤标志物、感染指标、12导联心电图、胸片及心脏超声，排查感染、缺血、心律失常等诱因；
3. 治疗方案：予静脉利尿减轻容量负荷及对症支持治疗，密切监测尿量、血钾及肾功能变化，病情稳定后启动或滴定心衰规范用药；
4. 观察复查与病情告知：严密观察气促、肺部啰音、水肿、血压及尿量变化，向患者及家属交代危重风险及配合事项。
            """.trimIndent()

            else -> """
1. 护理与监测：二级护理，清淡易消化饮食，密切监测生命体征及主要症状体征变化；
2. 完善检查：完善血常规、肝肾功能、电解质、凝血功能、心电图及相关影像学检查，进一步明确病因及评估病情，必要时请相关科室会诊；
3. 治疗方案：予对症支持及针对病因规范治疗，密切观察药物疗效及潜在不良反应；
4. 观察与病情告知：动态观察病情演变及检查回报结果，向患者及家属交代目前诊断、检查计划、治疗方案及潜在风险。
            """.trimIndent()
        }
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
        val dxBasisPrompt = when (d) {
            DISEASE_ACS_ID -> """
按①②③逐条列证据（严禁写“现病史+既往史+查体+辅检”）：
① 缺血性胸痛特征（部位/压榨性质/持续时长/静息再发/大汗）；
② 发作时心电图对应导联 ST-T 动态改变；
③ hs-cTnT 动态升高数值及参考上限（如第99百分位14 ng/L）。
结尾说明支持诊断及需排查其他心肌损伤原因。
            """.trimIndent()

            DISEASE_HF_ID -> """
按①②③④逐条列证据（严禁简写“现病史+查体+辅检”）：
① 既往慢性心衰基础及超声 LVEF；
② 本次短期气促加重至静息/不能平卧、尿量减少、体重增加及水肿；
③ 查体双肺底湿啰音、颈静脉充盈、双下肢凹陷性水肿；
④ NT-proBNP 数值、胸片肺淤血及复查超声 LVEF。
结尾交代拟继续排查感染、缺血、心律及依从性等诱因。
            """.trimIndent()

            DISEASE_HTN_ID -> """
按①②③逐条列证据：
① 既往非同日诊室血压反复≥140/90 mmHg 及降压治疗年限；
② 平素用药血压 vs 漏服/本次重复测量血压及处理后变化；
③ 靶器官损害评估（神经系统查体、心电图、肌钙蛋白、肌酐及肺水肿情况）。
            """.trimIndent()

            DISEASE_PSVT_ID -> """
按①②③逐条列证据：
① 心悸突发突止、间歇期无症状；
② 发作时心电图规整窄QRS心动过速、心率及QRS时限；
③ 改良Valsalva或药物后突然转窦、心率及症状同步消失；注明需结合P波与QRS关系及电生理评估机制。
            """.trimIndent()

            DISEASE_AF_ID -> """
按①②③④逐条列证据：
① 反复心悸胸闷伴心跳快而不规整；
② 查体心率、心律绝对不齐、第一心音强弱不等及脉搏短绌情况；
③ 12导联心电图示P波消失、f波、RR绝对不齐及心室率；
④ 补充 CHA₂DS₂-VASc 卒中评分与 HAS-BLED 出血评分。
            """.trimIndent()

            else -> """
按①②③逐条对应每个主要诊断的证据（严禁写“现病史+既往史+查体+辅检”，查到属丙级病历）：
① 病史关键证据；
② 查体关键阳性/阴性证据；
③ 心电图/实验室/影像关键异常结果及单位。
            """.trimIndent()
        }

        val ddxPrompt = when (d) {
            DISEASE_ACS_ID -> """
结构：疾病名称＋支持/不支持证据＋下一步措施。
参考排查 5 项：
① 主动脉夹层：无起病即达高峰撕裂样胸背痛，双臂血压脉搏对称，支持不足；有疑点及时行主动脉影像。
② 肺栓塞：无制动/咯血/单侧腿肿，不能仅凭阴性排除；按临床概率决定 D-二聚体或 CTPA。
③ 气胸：呼吸音对称、胸片未见气胸，不支持。
④ 心包炎：无呼吸/体位相关痛及弥漫 ST 抬高，支持不足。
⑤ 心肌炎：结合感染史、心超及冠脉结果；冠脉不能解释心肌损伤时再评估心脏磁共振。另酌情鉴别反流、胸壁痛。
            """.trimIndent()

            DISEASE_HF_ID -> """
结构：疾病名称＋支持/不支持证据＋下一步措施。
参考排查 5 项：
① 心衰：端坐呼吸、颈静脉充盈、湿啰音、下肢水肿 + NT-proBNP/LVEF 支持，继续查诱因。
② 肺炎：无发热、脓痰、白细胞升高或局灶实变，支持不足；有感染线索复评。
③ 哮喘/COPD：无相关病史及喘鸣，支持不足；稳定后必要时查肺功能。
④ 肺栓塞：无单侧腿肿/血栓高危因素但不能据此排除；低氧与淤血不相称时查 D-二聚体或 CTPA。
⑤ 贫血：结合血红蛋白数值评估是否为主因。
            """.trimIndent()

            DISEASE_HTN_ID -> """
结构：疾病名称＋支持/不支持证据＋下一步措施。
参考排查：
① 高血压急症/靶器官损害：结合神经体征、心电图、肌钙蛋白、肌酐及肺水肿判断。
② 继发性高血压：年轻/难治/伴低钾时排查肾实质、肾动脉狭窄、原醛(ARR)、嗜铬细胞瘤、OSAHS。
③ 后循环缺血：无复视、构音障碍及共济失调，不能仅凭阴性排除；持续新发头晕及时神经评估。
④ 体位性低血压 / 前庭性眩晕：结合卧立位血压、有无旋转感及眼震鉴别。
            """.trimIndent()

            DISEASE_PSVT_ID -> """
参考排查 4 项：
① 阵发性室上速：突发突止、规整窄QRS、迷走终止支持（AVNRT/AVRT均可能，窦律无预激不能排除隐匿旁道）。
② 生理性窦速：骤起骤止及终止方式不支持，仍核对发热、贫血、甲亢或应激。
③ 房颤：发作时 RR 规则，不支持本次为房颤。
④ 房扑/房速：部分可呈规则心动过速，复核发作及终止时12导联心电图，必要时电生理评估。
            """.trimIndent()

            DISEASE_AF_ID -> """
参考排查：
① 房颤：心电图 f 波与 RR 绝对不齐明确支持，需排查甲亢、高血压心病、冠心病、瓣膜病、饮酒等可逆诱因。
② 房扑伴不规则下传：复核12导联心电图寻找锯齿状 F 波。
③ 频发早搏 / 多源性房速：结合基础窦性 P 波及 P 波形态鉴别。
            """.trimIndent()

            DISEASE_SYNCOPE_ID -> """
参考排查（头晕/晕厥）：
① 反射性晕厥：久站后恶心出汗、短暂意识丧失、平卧迅速清醒支持。
② 体位性低血压：测卧位与站立3分钟血压，核对降压/利尿药及容量状态。
③ 心源性晕厥：问运动/平卧发作及猝死家族史；单次正常心电图不能排除间歇性心律失常，必要时延长监测。
④ 癫痫等非晕厥意识丧失：问目击者抽搐/舌咬伤/意识恢复时间，查血糖，必要时神经科评估。
⑤ 后循环缺血 / 低血糖 / 贫血：结合神经体征、血糖及血红蛋白鉴别。
            """.trimIndent()

            else -> "固定结构：疾病名称＋支持／不支持证据＋下一步排查或观察措施（列出 3–5 个核心鉴别诊断）。"
        }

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
                    if (isGeneralLikeDisease(d)) {
                        "提示（全科通用，支持一键依据入院记录 AI 生成）：\n1. 患者性别、年龄及主诉；\n2. 本次起病诱因、症状演变及院前诊治疗效（无鉴别意义的阴性项可省略）；\n3. 相关既往史、危险因素、长期用药及过敏史；\n4. 入院生命体征与重点阳性/具鉴别意义阴性体征；\n5. 已回报的关键实验室及影像检查日期与结果。"
                    } else {
                        "提示：患者概况及主诉 → 本次起病、演变及院前诊治疗效（无意义阴性项可省略） → 相关既往史、危险因素、用药和过敏史 → 生命体征与心肺/颈静脉/水肿重点查体 → 辅助检查日期与关键结果。（支持一键依据入院记录 AI 生成）"
                    }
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
        val isGen = isGeneralLikeDisease(d)
        val defaultRoundSubj = if (isGen) {
            """
今日【医师姓名】【主治/主任医师】查房，患者诉目前一般情况尚可，精神、饮食、睡眠及大小便基本如常，无明显发热、胸闷、气促及新发疼痛不适。
查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，神志清楚，自主体位，查体合作；口唇无发绀，双肺呼吸音清，未闻及明显干湿性啰音；心率 ___次/分，心律齐，各瓣膜听诊区未闻及明显病理性杂音；腹平软，无压痛及反跳痛；双下肢无明显水肿。
            """.trimIndent()
        } else {
            """
今日【医师姓名】【主治/主任医师】查房，患者诉目前一般情况尚可，无明显胸痛、胸闷、心悸、气促、黑矇及出血表现，饮食、睡眠、大小便基本如常。
查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，SpO₂ ___%（未吸氧）。神志清楚，颈静脉无充盈怒张，双肺呼吸音清，双肺底未闻及明显湿啰音；心率 ___次/分，心律齐，各瓣膜听诊区未闻及明显病理性杂音；腹平软，双下肢无明显凹陷性水肿。
            """.trimIndent()
        }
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
        val isGen = isGeneralLikeDisease(d)
        val admitCommDraft = if (isGen) {
            """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 病情告知：已向患方详细告知患者目前主要症状、体征及初步考虑诊断【___】，目前尚需进一步完善相关检查以明确诊断及评估病情严重程度；告知疾病本身可能存在病情进展、反复或出现相关并发症等风险。
2. 诊疗方案及风险：拟予住院期间相应级别护理、监测生命体征，完善实验室及影像学检查，并予对症及规范药物治疗（必要时行有创检查或手术者将另行签署知情同意书）；已告知诊疗方案的预期效果、主要潜在风险及替代选择。
3. 费用说明：结合当前病情预估住院总费用约 ___ 元，说明实际费用将随病情演变、住院天数、检查项目及耗材使用动态调整，医保报销按相关政策核算，自费项目将提前单独告知并确认。
4. 患方意见：患方对上述病情、方案、风险及费用说明表示理解并同意配合治疗，双方签署确认。
            """.trimIndent()
        } else {
            """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 病情告知：已向患方详细告知患者目前主要症状、心肺查体及初步诊断【___】，需动态监测心电、心肌标志物及相关脏器功能，同时客观告知心血管疾病可能出现症状加重、恶性心律失常、急性心衰、出血/血栓甚至猝死等危重风险。
2. 诊疗方案及风险：拟予规范监护、控制危险因素及个体化心血管药物治疗，结合检查结果评估是否需进一步行专科检查或介入治疗（有创操作另行签署专项知情同意书）；已告知方案依据、预期获益、主要风险及替代方案。
3. 费用说明：结合当前病情预估住院总费用约 ___ 元，说明实际费用随病情演变、住院天数及检查/耗材动态调整，自付部分按医保政策核算，自费项目将单独提前告知确认。
4. 患方意见：患方对上述病情、诊疗方案、风险及费用说明表示理解并同意配合治疗，双方签署确认。
            """.trimIndent()
        }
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
        val dischargeCommDraft = if (isGen) {
            """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 出院评估告知：告知患方目前患者症状体征平稳，复查关键指标较前改善，经综合评估已达出院标准，准予办理出院。
2. 出院带药核对：已逐一核对出院带药名称、规格、每次剂量、服用时间及疗程（详见出院记录/处方），重点交代不可擅自漏服、减量或停药，注意观察药物不良反应。
3. 居家康复与随访：交代清淡均衡饮食、规律作息、戒烟限酒、循序渐进活动与居家症状/指标监测；明确出院后 ___ 周至相应专科门诊复诊复查【___】，未回报告及时追踪。
4. 急症就医警示：如居家期间出现原有症状明显加重、持续高热、胸闷气促、意识障碍或其他突发不适，须立即就近急诊就诊。
5. 患方意见：患方表示已完全理解并掌握上述注意事项，同意出院安排，双方签署确认。
            """.trimIndent()
        } else {
            """
沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】
1. 出院评估告知：告知患方目前患者胸痛、胸闷、气促等症状平稳，生命体征稳定，复查相关指标好转，经综合评估已达出院标准，准予出院。
2. 出院带药核对：已逐药核对出院带药名称、规格、剂量及用法（尤其是抗血小板、抗凝、降脂、降压及改善心功能药物），强调切勿自行漏服、减量或停药，注意观察有无牙龈/黑便等出血征象及低血压、心动过缓反应。
3. 生活管理与复诊：交代低盐低脂饮食、严格戒烟限酒、保暖防感冒、避免劳累及情绪激动，居家规律监测血压、心率及体重变化；明确出院后 ___ 周携出院记录至心内科门诊随访复查【___】，未回报告及时追踪。
4. 急症就医警示：如再发持续胸痛/胸闷（含服急救药不缓解）、明显气促夜间不能平卧、心悸黑矇晕厥或明显出血，务必立即急诊或拨打 120。
5. 患方意见：患方表示充分理解并掌握上述交代，同意出院安排，双方签署确认。
            """.trimIndent()
        }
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

    /* ==================== 6. 出院记录（含对应病种出院健康宣教于最后一块） ==================== */

    fun buildDischargeOrdersBlock(d: String): BlockTemplateNode {
        val isGen = isGeneralLikeDisease(d)
        val draft = if (isGen) {
            """
出院情况：患者目前一般情况良好，精神、饮食、睡眠及大小便基本如常，原有主要症状明显缓解，无明显发热、胸闷、气促及新发疼痛不适。查体：生命体征平稳，神志清楚，双肺呼吸音清，未闻及明显干湿性啰音，心率齐、未闻及明显病理性杂音，腹平软无压痛，双下肢无明显水肿（切口/穿刺处愈合良好、无渗血渗液）。综合评估达出院标准，予办理出院。

出院医嘱：
1. 饮食与生活方式：清淡均衡饮食，规律作息，戒烟限酒，避免劳累受凉，循序渐进恢复日常活动，居家监测体温、血压及症状变化。
2. 出院带药：【请按出院处方逐药核对通用名、规格、每次剂量、途径、频次及疗程，遵医嘱规范服药，切勿擅自停药或调量】。
3. 门诊随访与复查：出院后 ___ 周携出院记录至相应专科门诊复诊，复查【___】；尚未回报之检查结果请按时追踪并携结果复诊。
4. 急症警示：如出现原有症状反复加重、持续高热、胸闷气促、明显疼痛、意识改变或其他突发不适，请立即就近急诊就诊。
            """.trimIndent()
        } else {
            """
出院情况：患者目前一般情况良好，无明显胸痛、胸闷、心悸、气促、黑矇及出血表现，饮食、睡眠及大小便如常。查体：T ___℃、P ___次/分、R ___次/分、BP ___/___ mmHg，神志清楚，颈静脉无怒张，双肺呼吸音清，双肺底未闻及明显湿啰音，心率 ___次/分、律齐、各瓣膜听诊区未闻及明显病理性杂音，腹平软，双下肢无明显水肿（如有穿刺处：局部干燥无血肿及渗血，远端动脉搏动良好）。综合评估达出院标准，予办理出院。

出院医嘱：
1. 生活方式与居家监测：低盐低脂饮食，严格戒烟限酒，注意保暖防感染、避免剧烈劳累及情绪激动；居家规律监测并记录血压、心率、症状及体重变化。
2. 出院带药：【请按出院处方逐药核对通用名、规格、每次剂量、频次及疗程；重点交代抗血小板/抗凝/降脂/降压/心衰药物不可擅自漏服或停药，注意观察出血倾向及低血压反应】。
3. 门诊复查与随访：出院后 ___ 周携出院记录至心血管内科门诊复诊，复查【血常规、肝肾功能、电解质、血脂、血糖、心电图/心脏彩超等】；待回报告及时追踪。
4. 急症就医警示：如再发持续胸痛或胸闷（含服急救药不能缓解）、明显气促夜间不能平卧、晕厥黑矇或明显出血，请立即就近急诊或拨打 120。
            """.trimIndent()
        }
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
        val (eduTitle, eduContent) = dischargeEducationFor(d)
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

    private fun dischargeEducationFor(d: String): Pair<String, String> = when (d) {
        DISEASE_ACS_ID -> "出院健康宣教（冠心病 / 心梗 / PCI术后）" to """
1. 按出院清单服药，不要自行漏服或停用已处方的抗血小板药。可每月门诊复诊，酌情调整服药方案。黑便、呕血或明显出血立即就医；拔牙及其它手术前先与心内科医师沟通。
2. 每人每日食盐少于5 g，包括酱油、腌菜等含盐食物；少吃肥肉、动物油和油炸食品，多选蔬菜、全谷物、鱼和豆类。戒烟并避开二手烟，不饮酒，规律作息。
3. 病情稳定、经评估后逐步达到每周至少150分钟中等强度活动，可分为每周5天、每天30分钟。近期心梗或PCI术后需另按医嘱康复计划活动；胸痛、明显气促或头晕时立即停止。
4. 低密度脂蛋白胆固醇（LDL-C）控制目标低于1.4 mmol/L，并较治疗前降低超过50%；启动或调整降脂治疗后4周复查血脂及医师要求的安全性指标。血脂达标后继续用药，不可自行停药。
5. 合并高血压者通常以低于130/80 mmHg为目标；高龄、衰弱或有低血压者根据具体情况控制。
6. 合并糖尿病者，糖化血红蛋白控制目标低于6.5%；高龄、衰弱或有低血压者根据具体情况控制。血糖低于3.9 mmol/L或疑似低血糖，清醒且能吞咽时补充约15 g葡萄糖，15分钟后复测，仍低则重复；意识不清或不能吞咽时勿喂食，立即呼叫120，之后联系医师复评用药。
7. PCI术后保持穿刺处清洁；通常约1周内避免术侧负重及剧烈活动，具体按伤口恢复情况调整。持续出血时平卧、按压并求助；肿块迅速增大或肢体发凉、麻木应立即就医。
8. 持续或反复胸痛、明显气促、晕厥，立即呼叫120，勿自行驾车。已处方急救药者按医嘱使用，勿因等待药效延误呼救。
9. 注意保暖、预防感染，规律作息，避免熬夜、过度劳累及情绪激动。学会缓解压力，持续焦虑、情绪低落或失眠时及时就诊。少吃添加糖和精制糕点，多选富含膳食纤维的食物。
        """.trimIndent()

        DISEASE_HF_ID -> "出院健康宣教（心力衰竭）" to """
1. 按出院清单持续用药；症状改善、心功能好转后也不自行停药。没有预先约定的调整方案时，不自行加减利尿剂；服止痛药、感冒药或保健品前先咨询。
2. 少吃腌制品、浓汤和高盐零食，避免过量盐摄入；不要自行采取极端低盐饮食。重度心衰或低钠血症需要限液者，常用每日总液体1.5–2.0 L，水、汤、奶等均计入；无须限液者不盲目限水。
3. 每天晨起排尿后、早餐前，用同一台秤称重，记录血压、心率、尿量和水肿。3天增加超过2 kg，或气促、水肿、尿少加重，及时联系医师。
4. 明显头晕、乏力、心率过慢或血压明显下降时及时联系医师。
5. 病情稳定后按康复计划活动，可分次短距离步行，逐步增加；急性加重时暂停运动。戒烟，不饮酒，注意营养、规律作息，避免感染和过度劳累。
6. 出院后1–2周复诊，复查肾功能、电解质，评估症状、体重和用药。新用或加量相关药物后按医嘱提前复查，病情稳定后仍需定期随访。
7. 静息时明显气促、不能平卧、咳粉红色泡沫痰、晕厥或意识改变，立即呼叫120。
        """.trimIndent()

        DISEASE_HTN_ID -> "出院健康宣教（高血压）" to """
1. 每日按时服药，血压正常也不自行停药；漏服时按该药的补服说明处理，不自行加倍。起床、蹲起动作放慢，避免头晕跌倒。
2. 一般先控制诊室血压低于140/90 mmHg，耐受者进一步低于130/80 mmHg；65–79岁通常同样逐步控制。80岁及以上一般先低于150/90 mmHg，耐受后低于140/90 mmHg；高龄、衰弱者根据具体情况控制。
3. 用合适袖带的上臂式血压计，测前安静坐位休息5分钟；早晚各测，每次2遍、间隔1分钟，记录血压和心率。测前30分钟不吸烟、不喝咖啡、不运动。
4. 每日食盐少于5 g，包括调味料及加工食品中的盐。多蔬菜、全谷物，少油炸和高盐食物；肾功能不全或高钾者，不自行用含钾的低钠盐。戒烟，尽量不饮酒。
5. 血压稳定后逐步达到每周至少150分钟中等强度活动，减少久坐，保证睡眠。超重者逐步减重：一般成人BMI以18.5–23.9为参考，腰围男性低于90 cm、女性低于85 cm；高龄、衰弱者按个体目标，不自行节食。
6. 定期复诊并带血压记录；血压未达标或调整药物后及时复评，按用药情况复查肾功能、电解质，同时管理血脂、血糖。
7. 收缩压≥180或舒张压≥120 mmHg、无不适时安静复测，仍高立即联系医师；伴胸痛、气促、剧烈头痛、视力或言语改变、肢体无力等，立即呼叫120，勿自行猛加药降压。
        """.trimIndent()

        DISEASE_PSVT_ID, DISEASE_AF_ID -> "出院健康宣教（电生理消融术后 / 心律失常）" to """
1. 保持穿刺处清洁、干燥；一般首周避免提重物、剧烈运动，按穿刺途径及愈合情况调整。可从轻松步行开始，逐步恢复，避免熬夜、酗酒及诱发心悸的能量饮料。
2. 按出院清单服药。房颤消融后不能因恢复窦律自行停抗凝药；按方案持续服用，复诊评估后续疗程。
3. 每日记录安静时心率、血压；心悸时记下开始时间、持续时长，并尽量留取心电图。持续发作或伴胸痛、气促、黑矇、晕厥时及时就医。
4. 合并高血压者继续控压；超重者逐步减重。房颤患者尤其应限制酒精、避免酗酒，明显打鼾或睡眠呼吸暂停者按计划评估、治疗。
5. 按安排至心律失常门诊复诊，复查心电图、动态心电图及用药相关指标。服华法林者按医嘱间隔复查INR，不自行调药。
6. 持续出血、肿块增大或肢体发凉应及时就医。房颤消融后数周内出现发热、吞咽痛、呕血、言语不清或肢体无力，应急诊就医并主动告知近期房颤消融史。
        """.trimIndent()

        DISEASE_SYNCOPE_ID -> "出院健康宣教（起搏器植入术后 / 晕厥随访）" to """
1. 术后每3天换药1次，术后2周拆线。保持切口清洁、干燥，未愈合前不浸泡，勿揉搓囊袋；敷料潮湿、脱落或污染时及时更换。切口红肿、渗液、破溃或发热应提前就医。
2. 术后1个月内，术侧上肢可在肩以下水平活动；1–3个月逐步增加活动幅度，3个月后可自由活动。早期避免提重物、用力推拉及牵拉切口，始终避免撞击、压迫植入部位。不要长期制动，以免出现肩关节僵硬、肩周炎。
3. 均衡饮食、保证蛋白质摄入；合并高血压、糖尿病或心衰者继续相应饮食和指标管理。规律作息，不自行停用原有心脏病药物。
4. 定期测心率、血压并记录；反复异常读数或再发黑矇、晕厥需及时就医。
5. 出院后首次起搏器程控在术后3个月，此后每年程控1次。出现异常症状应提前就诊，电池接近更换期按医师要求缩短随访间隔。随身携带起搏器识别卡；MRI、手术或其他操作前主动告知植入情况。
6. 手机及带强磁配件与植入部位至少相距15 cm，不放同侧胸前口袋；避免靠近强磁场。
        """.trimIndent()

        DISEASE_ATHERO_ID -> "出院健康宣教（动脉粥样硬化）" to """
1. 戒烟并避开二手烟；少盐、少饱和脂肪和反式脂肪，多选蔬菜、全谷物、鱼、豆类，控制体重。病情允许时每周至少150分钟中等强度活动，出现胸痛、明显气促或肢体痛时停止并评估。
2. 合并高血压者通常以低于130/80 mmHg为目标；高龄、衰弱或有低血压者根据具体情况控制。
3. 合并糖尿病者，糖化血红蛋白控制目标低于6.5%；高龄、衰弱或有低血压者根据具体情况控制。
4. 低密度脂蛋白胆固醇（LDL-C）控制目标：中危患者（外周动脉斑块但未引起严重并发症者）<2.6 mmol/L；高危患者（如高血压+吸烟）<1.8 mmol/L；极高危患者（如糖尿病合并肾病、冠心病、缺血性卒中或有症状下肢动脉病）<1.4 mmol/L；极端高危患者（如心梗复发、多支血管病变）<1.0 mmol/L，并较治疗前降低超过50%。
5. 启动或调整药物后4周复查，稳定达标后定期随访。
6. 走路时腿痛、足部伤口不愈合或出现静息痛，应提前就诊。
7. 持续胸痛，突发口角歪斜、言语不清、肢体无力，或肢体突发剧痛、发凉、苍白，应立即急诊就医。
        """.trimIndent()

        else -> "出院健康宣教（全科通用）" to """
1. 规范用药：严格按出院带药清单按时按量服药，切勿因症状好转自行停药、漏服或增减剂量；若需合用其他处方药、止痛药或保健品，请先咨询医师。
2. 饮食与作息：保持清淡均衡饮食，控制油盐摄入，多选新鲜蔬菜水果、全谷物及优质蛋白；戒烟并远离二手烟，限制或避免饮酒；规律作息，注意保暖、预防感染，避免熬夜与过度劳累。
3. 活动与康复：病情稳定后循序渐进恢复日常活动与适度锻炼，避免突然剧烈运动或负重；有手术切口或穿刺部位者保持局部清洁干燥，按医嘱换药拆线，如出现红肿、渗液、疼痛加重或发热应及时复诊。
4. 居家监测与复诊：按病情记录血压、心率、血糖、体温或体重变化，携带出院记录与监测记录按时至对应专科门诊复诊，并及时追踪出院时尚未回报的检验/病理结果。
5. 急症识别：如出院后出现持续剧烈疼痛、明显胸闷气促、高热不退、黑便呕血、意识障碍、突发言语不清或肢体无力等警示症状，请立即前往急诊就诊或呼叫120。
        """.trimIndent()
    }
}
