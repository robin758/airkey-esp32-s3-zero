package com.hidble.phonekeyboard.clinical

/**
 * 临床 9 大场景 AI 路由规划与 Prompt 构建器（纯 JVM 可测，供 API 直连与手机 AI App 接力共用）。
 */
internal object AiPromptBuilder {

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
        return clean.startsWith("固定结构：") && clean.length < 160
    }

    private fun isGenericFirstCoursePlanHint(hint: String): Boolean {
        val clean = hint.trim()
        return clean.startsWith("1. 护理与监测：二级护理，清淡易消化饮食")
    }

    private fun isBuiltInAssessCommTemplate(hint: String): Boolean {
        val clean = hint.trim()
        if (clean.isEmpty()) return true
        return clean.startsWith("提示（") ||
            clean.startsWith("沟通时间：___年___月___日") ||
            clean.startsWith("于 ___年___月___日 ___:___")
    }

    /** 单块润色专属微规则派发（替代大杂烩提示词，杜绝跨块规则串台） */
    internal fun blockMicroRuleFor(
        sectionKey: String,
        stage: RecordStage,
        blockTitle: String,
        courseTitle: String = ""
    ): String? = when {
        sectionKey == SectionKeys.CHIEF_COMPLAINT || blockTitle == "主诉" ->
            "主诉≤20字（主要症状/体征+持续时长，加重者注加重时间，须能推导第一初步诊断）。"
        sectionKey == SectionKeys.HPI || blockTitle == "现病史" ->
            "现病史按时间序写全起病诱因、症状特征演变、具鉴别意义阴性及院前诊治（仅简述影响诊疗的关键院前结论与药名剂量频次疗效，严禁把入院后结果倒写成院前），末尾参照「一般情况常规模板」精炼收尾并自动改写与前文阳性症状（尿少、黑便、纳差、失眠等）冲突的表述。"
        stage == RecordStage.ADMISSION && sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS ->
            positiveOnlyFocusHintFor(sectionKey)
        sectionKey == SectionKeys.PRELIM_DX || blockTitle == "初步诊断" || blockTitle.contains("入院诊断") ->
            "初步诊断仅按主病在前、伴随病在后逐项编号列出诊断名称（未确诊写「××待查」），严禁加「初步诊断：」「入院诊断：」标题前缀、空栏位或括号解释。"
        sectionKey == SectionKeys.LABS || sectionKey == SectionKeys.ROUND_LABS || blockTitle.contains("辅助检查") ->
            "按「检查日期 + 机构/项目 + 关键异常数值及单位（标明↑/↓）+ 重要阴性/核心结论」结构化整理；完整保留非血检查（超声、内镜、影像、心电图、病理）关键结论，听写不清数值标「【待核对】」，严禁编造。"
        sectionKey == SectionKeys.CASE_SUMMARY || blockTitle.contains("病例特点") ->
            "高度浓缩病史主线、相关既往史/用药/过敏史与关键辅检；查体必须保留阴性+阳性完整简短版（类似日常病程查体风格，2–3行覆盖：T/P/R/BP及SpO₂(注吸氧)+神志体位+头颈口唇颈静脉+双肺+心脏心率心律杂音[房颤分写心率脉率]+腹部+双下肢水肿），异常阳性部位前置替换，未提及异常的常规部位补全简短阴性查体，严禁照抄整段现病史。"
        sectionKey == SectionKeys.ROUND_SUBJ ->
            "保留当日完整简洁的症状演变与核心生命体征、心肺腹及双下肢查体（严格区分心率与心律，房颤分写心率与脉率，SpO₂注吸氧情况，保留必要的阴性体征如双肺呼吸音清、双下肢无水肿）。"
        sectionKey == SectionKeys.PLAN ->
            "首程诊疗计划按「1.护理监护饮食活动 → 2.拟完善检查目的与会诊 → 3.核心治疗方案及选择依据（含缺血/出血/容量风险考量）→ 4.观察指标、复查时机与病情告知」分点精炼组织。"
        sectionKey == SectionKeys.DISCHARGE_ORDERS ->
            "出院情况交代症状平稳、查体（心律齐等）及达出院标准；出院医嘱分点写全生活方式、逐药核对出院带药（通用名/规格/每次剂量/途径/频次/疗程）、门诊复诊与待回报告追踪及急症警示。"
        else -> null
    }

    /** 估算鉴别诊断目标病种数量，用于动态放宽 maxTokens 防多病种（每病5–7条）截断 */
    internal fun estimateDdxTargetCount(draft: String, prelimDxContext: String): Int {
        val cleanDraft = draft.trim()
        if (cleanDraft.isNotEmpty()) {
            val tokens = cleanDraft
                .split(Regex("[、,，;；\\n]+"))
                .map { it.trim().replace(Regex("^\\d+[.、\\s]+"), "") }
                .filter { it.isNotEmpty() }
            if (tokens.isNotEmpty()) return tokens.size.coerceIn(1, 6)
        }
        val dxLines = prelimDxContext.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return dxLines.size.coerceIn(1, 4)
    }

    /** HIS 已内置正常阴性模板的入院分块：仅向 AI 传入精简的阳性采集要点，不喂常规否认长模板 */
    internal fun positiveOnlyFocusHintFor(sectionKey: String): String? = when (sectionKey) {
        SectionKeys.PAST_HISTORY ->
            "仅提炼阳性史：慢性病（病程、具体药名、剂量、频次、控制效果）、传染病、手术外伤、输血史、过敏药物/食物及反应；无阳性则输出 \"\"，严禁补写否认项。"
        SectionKeys.PERSONAL_HISTORY ->
            "仅提炼阳性史：吸烟/饮酒具体量及年限（及是否戒除）、疫区/职业毒物接触史；无阳性则输出 \"\"，严禁补写否认项。"
        SectionKeys.MARRIAGE_HISTORY ->
            "仅提炼需改写的婚育异常或女性月经/绝经年龄（初潮、经期/周期、末次月经或绝经年龄）；无特殊需改写项则输出 \"\"。"
        SectionKeys.FAMILY_HISTORY ->
            "仅提炼阳性史：直系亲属明确疾病/死因、早发心血管病、猝死、遗传病史；无阳性则输出 \"\"，严禁补写否认项。"
        SectionKeys.PE ->
            "仅提炼实测生命体征（SpO₂注吸氧/未吸氧；房颤须分写心率与脉率并体现脉搏短绌）与阳性/异常体征（水肿部位对称性程度、啰音部位性质范围、杂音部位时相强度性质传导，危重禁写步入病房）；严禁补写全身常规阴性查体，无实测及阳性则输出 \"\"。"
        else -> null
    }

    fun compactTemplateHintForAdmissionSplit(target: AdmissionTargetBlock): String {
        if (target.isTemplateStandardized) {
            positiveOnlyFocusHintFor(target.sectionKey)?.let { return it }
        }
        val raw = target.templateHint.trim()
        if (raw.isEmpty()) return ""
        return if (target.isTemplateStandardized) {
            TRAILING_TEMPLATE_NOTE_REGEX.replace(raw, "")
                .replace(Regex("\\s+"), " ")
                .trim()
        } else if (target.sectionKey == SectionKeys.HPI) {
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
        // 入院 5 块（既往/个人/婚育/家族/体格检查）单块润色时走 HIS 增量阳性要点，避免内置“常规模板：否认…”误导 AI 补齐否认句
        if (sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS &&
            (templateHint.contains("常规模板") || templateHint.contains("全科标准常规模板"))
        ) {
            positiveOnlyFocusHintFor(sectionKey)?.let { return it }
        }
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
四维结构（总计约240–340字，开头1句患者概况与入院评估目的，严格按以下四维）：
一、诊断评估：先写「考虑诊断」（目前诊断及待查问题），再写「诊断依据」（支持病史/体征/检查 + 尚缺证据及拟查项目）；
二、诊疗计划评估：（1）护理、监护、饮食及活动安排；（2）检查和会诊项目及目的；（3）治疗方案、选择依据、主要风险及监测安排；
三、疗效评估：预期目标、观察指标及复评时间（已治疗者写实际效果和不良反应）；
四、预后评估：（1）预后判断及依据；（2）主要并发症风险及观察、预防措施。
        """.trimIndent()

        AssessCommSubType.MID_ASSESS -> """
四维结构（总计约220–320字，开头1句当前变化或拟行操作概况，每维1–2句）：
一、诊断与指征/风险评估：目前诊断、变化原因或拟行操作指征、禁忌排查及脏器功能；
二、诊疗/围术期计划评估：（1）护理监护与术前准备；（2）检查/会诊或操作方案与替代沟通；（3）治疗调整依据、主要风险及监测；
三、疗效评估：前期反应及本次干预的预期目标、观察指标与复评时间；
四、预后与并发症防范：（1）近期预后及风险依据；（2）重点并发症防范与应急措施。
        """.trimIndent()

        AssessCommSubType.DISCHARGE_ASSESS -> """
四维结构（总计约240–340字，开头1句住院规范诊治拟出院评估概况）：
一、诊断评估：出院最终诊断及入/出院诊断是否符合（修正须写客观依据）；
二、疗效评估：症状体征改善、关键血检验（入院 vs 出院前复查）及影像/超声等检查前后对比、住院总体转归；
三、出院状态与预后评估：（1）生命体征平稳、切口/穿刺处及达出院标准依据；（2）近远期预后判断及复发/并发症风险防范；
四、延续随访评估：出院带药逐项核对、居家指标监测与康复、门诊复诊时间、待回报告追踪及急症警示宣教落实。
        """.trimIndent()

        AssessCommSubType.ADMIT_COMM -> """
入院首次谈话结构（约260–380字，未提项留「___」）：
首行：于 ___年___月___日 ___:___，与患者本人 / 家属（关系：___）沟通：
1. 病情：目前症状体征、初步考虑诊断、拟查项目，及症状缓解仍可能再发、进展或出现严重并发症/高危风险；
2. 方案：拟予护理监护、检查及规范药物方案、预期效果、主要风险及替代方案与适用局限（有创操作另签知情同意书）；
3. 费用：分诊疗路径预估住院总费用区间（约___元），说明随病情天数耗材动态调整、医保按政策核算、自费项目确认后单独告知；
4. 意见：记录患方具体提问/关切与医师针对性答复，患方表示理解同意配合治疗，仍有疑问可继续沟通；
末行：患方签名：____    与患者关系：____    医师签名：____    日期时间：____
        """.trimIndent()

        AssessCommSubType.MID_COMM -> """
病程中沟通结构（约140–240字，直奔核心，未提项留「___」）：
首行：于 ___年___月___日 ___:___，告知/与患者本人 / 家属（关系：___）沟通：
1. 新回报结果临床意义及诊断明确/修正，或病情变化表现/患方拒绝暂缓的具体项目与原因；
2. 后续调整方案、主要风险与替代措施（拒查/暂缓须写清漏诊、延误、加重乃至危及生命等后果告知，有创另签）；
3. 费用重新核算说明、患方意见与后续监测安排；
末行：患方签名：____    与患者关系：____    医师签名：____    日期时间：____
        """.trimIndent()

        AssessCommSubType.DISCHARGE_COMM -> """
出院前沟通结构（约260–380字，未提项留「___」）：
首行：于 ___年___月___日 ___:___，与患者本人 / 家属（关系：___）沟通：
1. 出院评估与诊疗总结：目前症状体征平稳、复查指标改善达出院标准，简要交代本次诊疗经过与管理重点；
2. 出院带药核对：逐药核对通用名/剂量/服法/复评安排，强调不可自行漏服或停药及观察不良反应；
3. 生活康复、居家监测与随访：低盐低脂/均衡饮食、戒烟限酒、保暖防感染、作息情绪与循序渐进康复，居家监测血压/心率/体重/血脂/血糖等，明确___周门诊复诊复查及待回报告追踪；
4. 急症就医警示与意见：出现不适或危急症状立即急诊/120，患方理解同意出院安排；
末行：患方签名：____    与患者关系：____    医师签名：____    日期时间：____
        """.trimIndent()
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
    ): ResolvedAiPlan {
        val normalizedMode = AiSceneModes.normalize(aiSceneMode)
        val extraFlags = AiContextFlags.sanitize(aiContextFlags).toSet()
        val isCustomBound = normalizedMode != AiSceneModes.AUTO || extraFlags.isNotEmpty()
        val draft = draftText.trim()
        val combinedTitle = "$courseTitle $blockTitle"
        val hasAttachedImages = attachedImageCount > 0

        val autoIsFirstCoursePlan = sectionKey == SectionKeys.PLAN ||
            (stage == RecordStage.COURSE && courseTitle.contains("首次病程") && blockTitle.contains("诊疗计划"))
        val autoIsDxBasis = sectionKey == SectionKeys.DX_BASIS ||
            (sectionKey != SectionKeys.ROUND_ANALYSIS && blockTitle.contains("诊断依据") && !blockTitle.contains("病情分析"))
        val autoIsDdx = sectionKey == SectionKeys.DDX ||
            sectionKey == SectionKeys.ROUND_DDX ||
            blockTitle.contains("鉴别诊断")
        val autoIsCourseAnalysisOrPlan = !autoIsFirstCoursePlan && (
            sectionKey == SectionKeys.ROUND_ANALYSIS ||
                sectionKey == SectionKeys.ROUND_PLAN ||
                (stage == RecordStage.COURSE && sectionKey == SectionKeys.FREE && (
                    blockTitle.contains("病情分析") ||
                        blockTitle.contains("查房分析") ||
                        blockTitle.contains("诊疗计划") ||
                        blockTitle.contains("处理意见")
                    ))
            )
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
            autoIsFirstCoursePlan -> AiSceneModes.FIRST_COURSE
            autoIsDxBasis -> AiSceneModes.DX_BASIS
            autoIsDdx -> AiSceneModes.DDX
            autoIsCourseAnalysisOrPlan -> AiSceneModes.COURSE_ANALYSIS_PLAN
            autoIsAssessOrComm -> AiSceneModes.ASSESS_COMM
            autoIsDischargeCourse -> AiSceneModes.DISCHARGE_COURSE
            autoIsFromAdmissionCapable && hasAdmission -> AiSceneModes.FIRST_COURSE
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
            effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN ||
            autoIsFirstCoursePlan ||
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
            autoIsFirstCoursePlan ||
            (effectiveScene == AiSceneModes.DDX && isRoundLikeDdx) ||
            (isMidStayScopedAssessComm && hasSameGroupFindings)
        val defaultUseAllCourses = effectiveScene == AiSceneModes.DISCHARGE_COURSE ||
            (isDischargeScopedAssessComm && !hasDischargeCourse) ||
            (isMidStayScopedAssessComm && hasAllCourses) ||
            (effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN && hasRecentCourses)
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

        val missingTip = if (draft.isEmpty() && !hasAttachedImages) {
            when (effectiveScene) {
                AiSceneModes.DX_BASIS -> if (hasPrelimDx || hasAdmission || hasAnyBoundContext) null
                else "请先填写「初步诊断」或完善入院记录后再生成诊断依据"
                AiSceneModes.COURSE_ANALYSIS_PLAN -> if (hasPrelimDx || hasSameGroupFindings || hasFirstCourse || hasAdmission || hasAnyBoundContext) null
                else "请先录入当日症状查体/辅助检查、挂载照片、输入主诊断或完善首次病程后再点击 AI"
                AiSceneModes.DDX -> if (hasAdmission || hasFirstCourse || hasPrelimDx || hasAnyBoundContext) null
                else "请先完善入院记录或在正文框输入拟鉴别疾病后再点击 AI"
                AiSceneModes.FIRST_COURSE -> if (autoIsFirstCoursePlan) {
                    if (hasPrelimDx || hasAdmission || hasSameGroupFindings || hasAnyBoundContext) null
                    else "请先填写初步诊断/入院病史，或直接在此框输入主诊断（亦可挂载照片）后再生成计划"
                } else if (hasAdmission) null
                else "请先完善入院记录或在此语音输入内容后再点击 AI"
                AiSceneModes.ASSESS_COMM -> if (hasAnyBoundContext) null
                else if (isDischargeScopedAssessComm) "请先完善出院记录或住院病程后再点击 AI 生成"
                else "请先完善首次病程记录或入院记录后再点击 AI 生成"
                AiSceneModes.DISCHARGE_COURSE -> if (hasAllCourses || hasAdmission || hasAnyBoundContext) null
                else "请先完善入院记录或住院病程记录后再汇总生成诊疗经过"
                else -> if (extraFlags.isNotEmpty() && hasAnyBoundContext) null
                else if (autoIsFromAdmissionCapable) "请先完善入院记录或在此语音输入内容后再点击 AI"
                else "请先在下方正文框语音输入、填入内容或挂载照片后再点 AI"
            }
        } else null

        val ruleLabel = when (effectiveScene) {
            AiSceneModes.DX_BASIS -> "⑤ 依初步诊断精炼生成「诊断依据」"
            AiSceneModes.DDX -> if (isRoundLikeDdx) "⑥ 查房鉴别 · 递进缩小范围" else "⑥ 鉴别诊断 · 精炼展开"
            AiSceneModes.COURSE_ANALYSIS_PLAN -> if (courseTitle.contains("日常") || (blockTitle.contains("分析") && blockTitle.contains("计划"))) {
                "⑦ 日常病程 · 按活跃问题写（变→因→效→调）"
            } else {
                "⑦ 查房分析/计划 · 依指南纠偏（验→改→拍→防）"
            }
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
            AiSceneModes.FIRST_COURSE -> if (autoIsFirstCoursePlan) {
                "④ 首程诊疗计划 · 依主诊断与指南生成（保→查→治→盯）"
            } else {
                "④ 首次病程 · 依入院精炼生成"
            }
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
            AiSceneModes.FIRST_COURSE -> if (autoIsFirstCoursePlan) {
                if (hasPrelimDx || draft.isNotEmpty()) "AI 依诊断生成计划" else "AI 生成首程计划"
            } else {
                "AI 依入院生成"
            }
            else -> if (draft.isEmpty() && (hasAttachedImages || (extraFlags.isNotEmpty() && hasAnyBoundContext))) "AI 依资料生成" else "AI 润色"
        }

        val contextStatuses = buildList {
            if (usePrelimDx) add("初步诊断" to hasPrelimDx)
            if (useDischargeRecord) add("出院记录" to hasDischargeRecord)
            if (useAllCourses) {
                val label = if (
                    (isMidStayScopedAssessComm || effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN) &&
                    AiContextFlags.ALL_COURSES !in extraFlags
                ) {
                    "前次病程"
                } else {
                    "精简病程轴"
                }
                val ready = if (effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN && AiContextFlags.ALL_COURSES !in extraFlags) {
                    hasRecentCourses
                } else {
                    hasAllCourses
                }
                add(label to ready)
            }
            if (useFirstCourse && (!useAllCourses || isMidStayScopedAssessComm || effectiveScene == AiSceneModes.COURSE_ANALYSIS_PLAN)) {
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
    ): Result<AiPromptPayload> {
        val draft = rawDraft.trim()
        val hasAdm = admissionContext.isNotBlank()
        val hasPrelimDx = prelimDxContext.isNotBlank()
        val hasFirstCourse = firstCourseContext.isNotBlank()
        val hasCourseFindings = currentCourseFindings.isNotBlank()
        val hasRecentCourses = recentCoursesContext.isNotBlank()
        val hasAllCourses = allCoursesContext.isNotBlank() || hasRecentCourses || structuredFindingsContext.isNotBlank()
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
            hasRecentCourses = hasRecentCourses,
            hasDischargeRecord = hasDischargeRec,
            hasDischargeCourse = effectiveHasDischargeCourse,
            attachedImageCount = attachedImageCount
        )

        if (draft.isEmpty() && attachedImageCount <= 0 && !plan.allowEmptyDraft) {
            return Result.failure(IllegalStateException(plan.missingInputTip ?: "请先输入正文或挂载照片后再点击 AI"))
        }

        val isFirstCoursePlan = sectionKey == SectionKeys.PLAN ||
            (stage == RecordStage.COURSE && courseTitle.contains("首次病程") && blockTitle.contains("诊疗计划"))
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
            if (attachedImageCount > 0) {
                appendLine()
                appendLine("【随附现场照片综合解读要求（共 $attachedImageCount 张，可能包含患者症状/查体记录、床旁生命体征/监护仪、出入量、检验化验单、心电/超声/内镜/CT/MRI报告或今日医嘱）】")
                appendLine("请先完整识别全部随附照片中的关键临床信息，再与下方病历上下文及医生输入融合（遇冲突以照片实测报告数值及医生最新输入为准，看不清处标「【模糊待核】」，严禁编造未拍到的检查数值或未下达的具体药物剂量），最终仅输出本模块可直接录入 HIS 的规范纯文本正文。")
            }

            when (plan.sceneId) {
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
                        appendLine("【本次子类型】查房递进鉴别（主治结合新增结果缩小范围，主任分析仍未解决的问题并定后续方案；仅更新支持度变化与下一步检查，严禁机械照搬首程）")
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
                        if (draft.isNotEmpty()) {
                            appendLine("【本次子类型】首次病程鉴别（下方医生输入的是“需要分别做鉴别诊断的目标疾病”，请严格按医生输入的每一个疾病分大项，如「一、关于『疾病A』的鉴别诊断」「二、关于『疾病B』的鉴别诊断」，分别为每个目标疾病列出 5–7 个最需要与之鉴别的其他疾病；每条严格精炼控制在 1–2 句、约 45–80 字，写清「鉴别病名 + 紧扣本例核心支持/不支持点 + 1 句下一步排查」，勿写教科书长篇科普，危重致命疾病严禁仅凭单一阴性症状下排除定论）")
                        } else {
                            appendLine("【本次子类型】首次病程鉴别（以当前【初步诊断】中的主要疾病为目标，按每个主要疾病分大项，分别列出 5–7 个最需要与之鉴别的其他疾病；每条严格精炼控制在 1–2 句、约 45–80 字，写清「鉴别病名 + 紧扣本例核心支持/不支持点 + 1 句下一步排查」，勿写教科书长篇科普，危重致命疾病严禁仅凭单一阴性症状下排除定论）")
                        }
                    }
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine(
                            if (isRoundLikeDdx) {
                                "【医生补充的查房鉴别思路 / 重点疾病】"
                            } else {
                                "【医生指定需要分别做鉴别诊断的目标疾病（请对以下每个疾病分别列出 5–7 个与之鉴别的疾病）】"
                            }
                        )
                        appendLine(draft)
                    }
                    val rule = config.ddxPrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【鉴别诊断规则】")
                        appendLine(rule)
                    }
                }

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
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine("【当前主诊断 / 初步诊断（请结合该诊断最新权威临床诊疗指南分析与调整）】")
                        appendLine(prelimDxContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【本次记录已录入的当日症状、查体与新辅助检查】")
                        appendLine(currentCourseFindings.trim())
                    }
                    if (hasRecentCourses) {
                        appendLine()
                        appendLine("【前次病程 / 查房 / 介入会诊进展（供体现连续演变）】")
                        appendLine(recentCoursesContext.trim())
                    }
                    val subTypeHint = when {
                        sectionKey == SectionKeys.ROUND_ANALYSIS ||
                            (blockTitle.contains("分析") && !blockTitle.contains("计划")) ->
                            "上级查房「病情分析与诊断依据」（约120–210字，结合最新诊疗指南与新回报验证初诊/揪出诱因、评疗效与风险并说明诊断维持或修正依据，禁复述已写查体或照搬首程）"
                        courseTitle.contains("日常") || (blockTitle.contains("分析") && blockTitle.contains("计划")) ->
                            "日常病程「病情分析与诊疗计划」（按活跃问题写 POMR：提炼1–3个活跃问题，每题紧扣「变→因→效→调」追问原发病/药物作用/隐匿诱因三条因果链） · 当前患者病情分级：${careLevel.aiHint}"
                        else ->
                            "上级查房「诊疗计划」（约130–210字，采用「验→改→拍→防」结合主诊断最新临床指南分点写清维持/调药理由、待回与操作会诊拍板、并发症警戒线与复评触发条件，禁照搬首程）"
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
                        appendLine("【医生录入的当日变化、主诊断补充、新医嘱要点或现有草稿】")
                        appendLine(draft)
                    }
                    val rule = config.courseAnalysisPlanPrompt.trim()
                    if (rule.isNotEmpty()) {
                        appendLine()
                        appendLine("【查房 / 日常病程分析与诊疗计划规则】")
                        appendLine(rule)
                    }
                }

                AiSceneModes.FIRST_COURSE -> {
                    if (plan.usePrelimDx && hasPrelimDx) {
                        appendLine()
                        appendLine(
                            if (isFirstCoursePlan) {
                                "【当前主诊断 / 初步诊断（请以此诊断对应的最新权威诊疗指南与基础医学逻辑起草首程计划）】"
                            } else {
                                "【当前初步诊断】"
                            }
                        )
                        appendLine(prelimDxContext.trim())
                    }
                    if (hasAdm) {
                        appendLine()
                        appendLine("【患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useSameGroup && hasCourseFindings) {
                        appendLine()
                        appendLine("【首次病程同组已录入其他分块（如病例特点等）】")
                        appendLine(currentCourseFindings.trim())
                    }
                    if (isFirstCoursePlan) {
                        appendLine()
                        appendLine("【本次子类型】首次病程「诊疗计划」（约180–280字，结合主诊断最新权威临床诊疗指南、本例入院真实病史体征与已获检查，按「保→查→治→盯」四段个体化生成：①保：个体化护理监护吸氧饮食活动出入量；②查：定诊断/找诱因排鉴别/核用药安全底线及会诊目的；③治：先核查出血过敏血压肾功血钾等禁忌前提再写指南治本方向与对症支持，未下达的具体药只写方向与药物大类、严禁编造毫克数与频次；④盯：监测指标、复查时机、紧急复评红旗触发条件与病情告知）")
                    }
                    val cleanHint = stripUiActionHints(stripReferenceExamples(templateHint.trim()))
                    if (cleanHint.isNotBlank() && !isUiGuidanceOnlyHint(cleanHint) && !(isFirstCoursePlan && isGenericFirstCoursePlanHint(cleanHint))) {
                        appendLine()
                        appendLine("【本模块精简要求】")
                        appendLine(cleanHint)
                    }
                    if (draft.isNotEmpty()) {
                        appendLine()
                        appendLine(
                            if (isFirstCoursePlan) {
                                "【医生直接输入的主诊断、医嘱关键词或补充说明（请优先围绕此处主诊断与已开要点结合指南生成）】"
                            } else {
                                "【医生补充要点或现有草稿（请优先融合保留）】"
                            }
                        )
                        appendLine(draft)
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

                AiSceneModes.DISCHARGE_COURSE -> {
                    if (structuredFindingsContext.isNotBlank()) {
                        appendLine()
                        appendLine("【入院初次及住院历次辅助检查专项汇总（血检请对比入院初次与出院前最近复查；影像/超声/内镜/心电/病理等非血检查一律全部纳入、勿遗漏）】")
                        appendLine(structuredFindingsContext.trim())
                    }
                    if (plan.useAdmission && hasAdm) {
                        appendLine()
                        appendLine("【患者入院精简资料】")
                        appendLine(admissionContext.trim())
                    }
                    if (plan.useAllCourses && hasAllCourses && allCoursesContext.isNotBlank()) {
                        appendLine()
                        appendLine("【住院期间精简病程与特殊文书时间轴（已剔除鉴别诊断）】")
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
                    val microRule = blockMicroRuleFor(sectionKey, stage, blockTitle, courseTitle)
                    if (!microRule.isNullOrBlank()) {
                        appendLine()
                        appendLine("【本模块专属规则】")
                        appendLine(microRule)
                    }
                    val cleanHint = compactTemplateHintForBlockPolish(templateHint, draft, sectionKey)
                    if (cleanHint.isNotBlank() && cleanHint != microRule) {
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
            AiSceneModes.DX_BASIS -> 1200
            AiSceneModes.DDX -> if (isRoundLikeDdx) {
                900
            } else {
                val targetCount = estimateDdxTargetCount(draft, prelimDxContext)
                (targetCount * 750).coerceIn(2400, 4200)
            }
            AiSceneModes.COURSE_ANALYSIS_PLAN -> when (careLevel) {
                com.hidble.phonekeyboard.PatientCareLevel.CRITICAL -> 1450
                com.hidble.phonekeyboard.PatientCareLevel.SERIOUS -> 1250
                com.hidble.phonekeyboard.PatientCareLevel.NORMAL -> 1050
            }
            AiSceneModes.FIRST_COURSE -> 1200
            AiSceneModes.ASSESS_COMM -> when (assessCommSubType) {
                AssessCommSubType.MID_COMM -> 600
                AssessCommSubType.ADMIT_ASSESS, AssessCommSubType.MID_ASSESS, AssessCommSubType.DISCHARGE_ASSESS -> 850
                else -> 900
            }
            AiSceneModes.DISCHARGE_COURSE -> 1800
            else -> if (draft.isNotEmpty()) (draft.length * 2).coerceIn(650, 1600) else 950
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

    fun buildAdmissionSplitPrompt(
        config: AiPolishConfig,
        deptDiseaseLabel: String,
        rawCapture: String,
        targets: List<AdmissionTargetBlock>,
        attachedImageCount: Int = 0
    ): Result<AiPromptPayload> {
        val capture = rawCapture.trim()
        if (capture.isEmpty() && attachedImageCount <= 0) {
            return Result.failure(IllegalStateException("请先在统一语音采集框中输入或粘贴病史内容，或挂载报告图片"))
        }

        val userPrompt = buildString {
            appendLine("【任务】将医生一次性语音录入的入院采集记录${if (attachedImageCount > 0) "与随附的 $attachedImageCount 张医疗报告图片融合" else ""}，精炼拆解并填入下方各入院病历分块。")
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine()
            appendLine("【医生一次性采集的原始病史与查体记录】")
            if (capture.isNotEmpty()) {
                appendLine(capture)
            } else {
                appendLine("（医生未另行口述，请直接完整阅读随附的 $attachedImageCount 张医疗报告图片并拆解填入对应入院分块）")
            }
            if (attachedImageCount > 0) {
                appendLine()
                appendLine("【随附医疗报告图片综合解读要求（共 $attachedImageCount 张，可能混杂检验单、心电图、超声、内镜、CT/MRI、诊断或用药清单）】")
                appendLine("请先完整识别全部图片中的信息再与上方医生口述融合（遇冲突以报告实测值及医生最新口述为准，模糊不清处标「【模糊待核】」，严禁编造或猜数）：")
                appendLine("- 血/尿/体液检验：按「检查日期 + 项目名称 + 关键异常数值及单位（标明↑/↓）+ 重要阴性参考」归入「实验室及器械检查」分块；")
                appendLine("- 心电/超声/内镜/CT/MRI/造影/病理等非血检查：按「检查日期 + 检查项目 + 核心阳性/测量值 + 报告结论」完整归入「实验室及器械检查」分块；")
                appendLine("- 报告中的外院诊断或长期用药若有助于病史完整性，请同步自然融入对应分块（严禁把入院后才出结果倒写成院前）。")
            }
            appendLine()
            appendLine("【目标分块清单与各块规范要点】")
            targets.forEachIndexed { idx, t ->
                val modeTag = if (t.isTemplateStandardized) "【HIS增量阳性块·仅提阳性项，无阳性输出\"\"，严禁补写否认模板】" else "【忠实提炼块】"
                appendLine("${idx + 1}. key=\"${t.sectionKey}\" 名称=「${t.title}」 $modeTag")
                val compactHint = compactTemplateHintForAdmissionSplit(t)
                if (compactHint.isNotBlank()) {
                    val label = if (t.isTemplateStandardized) "阳性提炼要点" else "书写要点"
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
                maxTokens = 3200,
                expectJsonObject = true
            )
        )
    }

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
                maxTokens = 2200,
                expectJsonObject = true
            )
        )
    }

    /** 日常病程「一句话口述（可选附报告图） → 自动拆填 3 个独立分块（症状与体征 / 辅助检查 / 病情分析与诊疗计划）」 */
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
    ): Result<AiPromptPayload> {
        val capture = rawCapture.trim()
        if (capture.isEmpty() && attachedImageCount <= 0) {
            return Result.failure(IllegalStateException("请先在日常病程语音框中口述今日病情变化、查体或调药要点，或挂载报告图片"))
        }
        val userPrompt = buildString {
            appendLine("【任务】将医生口述的今日日常病程变化${if (attachedImageCount > 0) "与随附的 $attachedImageCount 张检查/化验报告图片融合" else ""}，按规范拆解并填入「症状与体征」「辅助检查」「病情分析与诊疗计划」3 个独立分块。")
            appendLine("【科室与病种】$deptDiseaseLabel")
            appendLine("【患者当前病情分级】${careLevel.aiHint}")
            if (firstCourseContext.isNotBlank()) {
                appendLine()
                appendLine("【患者首程 / 入院精简基线】")
                appendLine(firstCourseContext.trim())
            }
            if (recentCoursesContext.isNotBlank()) {
                appendLine()
                appendLine("【前次病程 / 查房 / 介入会诊进展（供写出连续变化）】")
                appendLine(recentCoursesContext.trim())
            }
            if (existingLabsContext.isNotBlank()) {
                appendLine()
                appendLine("【本次病程已录入的辅助检查（供分析计划结合参考）】")
                appendLine(existingLabsContext.trim())
            }
            appendLine()
            appendLine("【医生口述的今日变化、查体、新化验与调药要点】")
            if (capture.isNotEmpty()) {
                appendLine(capture)
            } else {
                appendLine("（医生未另行口述，请直接解读随附的 $attachedImageCount 张报告图片并结合首程/前次病程完成日常 3 块拆填；未提及的新症状/查体保持简洁客观勿编造）")
            }
            if (attachedImageCount > 0) {
                appendLine()
                appendLine("【随附现场照片综合解读要求（共 $attachedImageCount 张，可能包含患者今日症状/查体笔记、床旁生命体征/监护仪/出入量、检验化验单、心电/超声/内镜/CT/MRI报告或今日医嘱）】")
                appendLine("请完整识别全部照片信息并与上方口述融合（遇冲突以照片实测报告数值及医生最新口述为准，看不清处标「【模糊待核】」，严禁编造未拍到的数值或未下达的具体剂量）：将症状/体征/生命体征与出入量整理进 \"round_subj\"，将血检异常值与非血检查结论完整整理进 \"round_labs\"，并在 \"round_plan\" 中按「按活跃问题写 POMR：变→因→效→调」结合首程基线与前次进展推理因果、生成规范诊疗计划。")
            }
            appendLine()
            appendLine("【目标分块与规则】")
            appendLine("1. key=\"round_subj\"（症状与体征）：自动纠正语音同音错字与改口${if (attachedImageCount > 0) "并融合照片中的实测生命体征/查体/出入量" else ""}；写清今日一般情况、核心症状较前变化、实测生命体征（SpO₂注吸氧情况，房颤分写心率与脉率，严格区分心率与心律）及心肺腹双下肢查体（保留简洁必要的阴性描述，未测数值留「___」勿编造）。")
            appendLine("2. key=\"round_labs\"（辅助检查）：${if (attachedImageCount > 0) "综合提取随附图片与口述中的今日新回报检验及心电/超声/内镜/影像结果，按「日期+项目+关键异常数值单位（标↑/↓）+核心结论」清晰分类输出；" else "仅当上方口述明确提到今日新回报检验/心电图/超声/内镜/影像结果时，按「日期+项目+数值单位（标↑/↓）+结论」整理输出；若口述未提新化验则必须输出空字符串 \"\"（保护已有粘贴结果，严禁编造）。"}")
            appendLine("3. key=\"round_plan\"（病情分析与诊疗计划）：采用普通病房「按活跃问题写 POMR：提炼今日1–3个活跃问题（主病 + 新冒出的异常或药物副反应 + 波动的基础病，平稳基础病不硬凑）」，每题按「变→因（沿原发病进展/药物作用/隐匿新诱因三条因果链分析）→效→调（理由+下次复查验证时间）」写出因果闭环，并严格匹配患者当前病情分级（${careLevel.aiHint}）。")
            val rule = config.courseAnalysisPlanPrompt.trim()
            if (rule.isNotEmpty()) {
                appendLine()
                appendLine("【病程分析与诊疗计划总规则】")
                appendLine(rule)
            }
            val keyListText = targets.joinToString("、") { "\"${it.sectionKey}\"" }
            appendLine()
            appendLine("【程序自动填回格式要求】严格仅输出一个合法的 JSON 对象，键名为 $keyListText，键值为纯文本字符串（无新辅助检查时 \"round_labs\" 输出 \"\"，不要 Markdown # 或 **，不要在 JSON 外输出任何解释）。")
        }
        return Result.success(
            AiPromptPayload(
                systemPrompt = config.systemPrompt.trim(),
                userPrompt = userPrompt,
                maxTokens = 2200,
                expectJsonObject = true
            )
        )
    }
}
