package com.hidble.phonekeyboard.clinical

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPolishClientTest {

    @Test
    fun stripThinkingTagsHandlesClosedUnclosedAndStrayTags() {
        assertEquals(
            "主诉：胸闷3天。",
            AiPolishClient.stripThinkingTags("<think>先分析一下症状...</think>\n主诉：胸闷3天。")
        )
        assertEquals(
            "",
            AiPolishClient.stripThinkingTags("<think>思考被 max_tokens 截断未闭合...")
        )
        assertEquals(
            "保留思考前正文",
            AiPolishClient.stripThinkingTags("保留思考前正文\n<think>尾部未闭合思考")
        )
        assertEquals(
            "最终正文",
            AiPolishClient.stripThinkingTags("残留思考内容</think>\n最终正文")
        )
    }

    @Test
    fun hostMatchesSuffixBlocksSubdomainSpoofing() {
        assertTrue(AiPolishClient.hostMatchesSuffix("https://api.deepseek.com/v1/chat/completions", "deepseek.com"))
        assertTrue(AiPolishClient.hostMatchesSuffix("https://deepseek.com/chat/completions", "deepseek.com"))
        assertFalse(AiPolishClient.hostMatchesSuffix("https://deepseek.com.evil.example/v1/chat/completions", "deepseek.com"))
        assertFalse(AiPolishClient.hostMatchesSuffix("https://evil.example/deepseek.com/chat", "deepseek.com"))
        assertTrue(AiPolishClient.hostMatchesSuffix("https://dashscope.aliyuncs.com/compatible-mode/v1", "aliyuncs.com"))
    }

    @Test
    fun isReasonerModelNameEnforcesWordBoundaries() {
        assertTrue(AiPolishClient.isReasonerModelName("deepseek-reasoner"))
        assertTrue(AiPolishClient.isReasonerModelName("deepseek-r1"))
        assertTrue(AiPolishClient.isReasonerModelName("o3-mini"))
        assertTrue(AiPolishClient.isReasonerModelName("o1"))
        assertTrue(AiPolishClient.isReasonerModelName("qwq-32b"))
        // Must NOT false-positive on model names containing "o1"/"o3"/"o4" inside tokens
        assertFalse(AiPolishClient.isReasonerModelName("gpt-4o-mini"))
        assertFalse(AiPolishClient.isReasonerModelName("qwen-turbo1"))
        assertFalse(AiPolishClient.isReasonerModelName("deepseek-chat"))
    }

    @Test
    fun validateApiKeyHeaderRejectsControlCharsAndCrlf() {
        assertEquals("sk-valid-123", AiPolishClient.validateApiKeyHeader("  sk-valid-123  "))

        for (bad in listOf("", "   ", "sk-abc\r\nX-Injected: 1", "sk-abc\ndef", "sk-abc\u0000")) {
            var threw = false
            try {
                AiPolishClient.validateApiKeyHeader(bad)
            } catch (_: IllegalStateException) {
                threw = true
            }
            assertTrue("Expected rejection for key: ${bad.replace("\n", "\\n")}", threw)
        }
    }

    @Test
    fun parseJsonBlockMapPrefersFencedJsonAndDropsJsonNull() {
        val raw = """
            <think>推理中提到 {"chief_complaint": "噪声"}</think>
            说明文字如下：
            ```json
            {
              "chief_complaint": "反复胸痛2小时",
              "hpi": "患者2小时前无明显诱因出现胸痛。",
              "past_history": null
            }
            ```
        """.trimIndent()
        val pairs = listOf(
            SectionKeys.CHIEF_COMPLAINT to "主诉",
            SectionKeys.HPI to "现病史",
            SectionKeys.PAST_HISTORY to "既往史"
        )
        val parsed = AiPolishClient.parseJsonBlockMap(raw, pairs)
        assertEquals("反复胸痛2小时", parsed[SectionKeys.CHIEF_COMPLAINT])
        assertEquals("患者2小时前无明显诱因出现胸痛。", parsed[SectionKeys.HPI])
        assertFalse("JSON null must not become literal 'null'", parsed.containsKey(SectionKeys.PAST_HISTORY))
    }

    @Test
    fun parseJsonBlockMapSelectsBestCandidateAmongMultipleJsonObjectsAndFlattensNestedObjects() {
        val raw = """
            先看状态：{"status": "ok"}
            实际病历拆分如下：
            {
              "chief_complaint": "发热伴咳嗽3天",
              "pe": {
                "生命体征": "T 38.5℃，P 96次/分",
                "肺部": ["双肺呼吸音粗", "右下肺可闻及湿啰音"]
              }
            }
        """.trimIndent()
        val pairs = listOf(
            SectionKeys.CHIEF_COMPLAINT to "主诉",
            SectionKeys.PE to "体格检查"
        )
        val parsed = AiPolishClient.parseJsonBlockMap(raw, pairs)
        assertEquals("发热伴咳嗽3天", parsed[SectionKeys.CHIEF_COMPLAINT])
        val pe = parsed[SectionKeys.PE].orEmpty()
        assertTrue("Nested object keys should be flattened", pe.contains("生命体征：T 38.5℃，P 96次/分"))
        assertTrue("Nested array items should be flattened", pe.contains("右下肺可闻及湿啰音"))
    }

    @Test
    fun buildAdmissionSplitPromptPreservesHpiGeneralConditionTemplateWithout160CharTruncation() {
        val hpiTarget = AdmissionTargetBlock(
            sectionKey = SectionKeys.HPI,
            title = "现病史",
            templateHint = ClinicalTemplateCatalog.DEFAULT_HPI_PROMPT,
            isTemplateStandardized = false
        )
        val payload = AiPolishClient.buildAdmissionSplitPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            rawCapture = "患者3天前受凉后发热咳嗽咳白痰，最高体温38.6℃，自服感冒药效果不佳入院。",
            targets = listOf(hpiTarget)
        ).getOrThrow()

        assertTrue(
            "HPI general condition template must survive admission split prompt compaction",
            payload.userPrompt.contains(ClinicalTemplateCatalog.HPI_GENERAL_CONDITION_TEMPLATE)
        )
        assertTrue(
            "Admission split rule should instruct general condition completion",
            payload.userPrompt.contains("一般情况常规模板")
        )
    }

    @Test
    fun buildFirstCoursePromptIncludesCaseSummaryPeSummaryTemplateAndRule() {
        val payload = AiPolishClient.buildFirstCoursePrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            admissionSummary = "【主诉】发热、咳嗽3天。\n【现病史】3天前受凉后发热咳嗽。",
            targets = listOf(
                CourseTargetBlock(
                    sectionKey = SectionKeys.CASE_SUMMARY,
                    title = "病例特点",
                    templateHint = ClinicalTemplateCatalog.DEFAULT_CASE_SUMMARY_PROMPT
                ),
                CourseTargetBlock(
                    sectionKey = SectionKeys.DX_BASIS,
                    title = "诊断依据",
                    templateHint = ""
                )
            ),
            fixedPrelimDx = "1. 社区获得性肺炎"
        ).getOrThrow()

        assertTrue(
            "First course prompt should include concise 2-3 line PE summary template",
            payload.userPrompt.contains(ClinicalTemplateCatalog.CASE_SUMMARY_PE_TEMPLATE)
        )
        assertTrue(
            "First course rule should require retaining 2-3 line complete negative+positive PE summary",
            payload.userPrompt.contains("阴性+阳性完整简短版") && payload.userPrompt.contains("2–3行覆盖")
        )
    }

    @Test
    fun legacyV2ToV3PromptMigrationCoversAllUpdatedDefaultPrompts() {
        assertEquals(3, AiPolishStore.LEGACY_V2_TO_V3_PROMPTS.size)
        assertEquals(
            AiPolishStore.DEFAULT_BLOCK_POLISH_PROMPT,
            AiPolishStore.LEGACY_V2_TO_V3_PROMPTS["block_polish_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT,
            AiPolishStore.LEGACY_V2_TO_V3_PROMPTS["admission_split_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
            AiPolishStore.LEGACY_V2_TO_V3_PROMPTS["first_course_prompt"]?.second
        )
    }

    @Test
    fun legacyV3ToV4PromptMigrationCoversAllNineDefaultPrompts() {
        assertEquals(9, AiPolishStore.LEGACY_V3_TO_V4_PROMPTS.size)
        assertEquals(
            AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT,
            AiPolishStore.LEGACY_V3_TO_V4_PROMPTS["admission_split_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_DDX_PROMPT,
            AiPolishStore.LEGACY_V3_TO_V4_PROMPTS["ddx_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
            AiPolishStore.LEGACY_V3_TO_V4_PROMPTS["first_course_prompt"]?.second
        )
    }

    @Test
    fun admissionSplitAndBlockPolishUsePositiveOnlyHintsForHisTemplateBlocks() {
        val pastTarget = AdmissionTargetBlock(
            sectionKey = SectionKeys.PAST_HISTORY,
            title = "既往史",
            templateHint = "常规模板：既往一般健康状况良好。否认高血压、糖尿病、冠心病。",
            isTemplateStandardized = true
        )
        val peTarget = AdmissionTargetBlock(
            sectionKey = SectionKeys.PE,
            title = "体格检查",
            templateHint = "全科标准常规模板：头颅无畸形，双肺呼吸音清。",
            isTemplateStandardized = true
        )
        val payload = AiPolishClient.buildAdmissionSplitPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            rawCapture = "既往高血压10年，口服氨氯地平5mg每日1次。",
            targets = listOf(pastTarget, peTarget)
        ).getOrThrow()

        assertFalse(
            "Admission split must not feed negative boilerplate templates to AI",
            payload.userPrompt.contains("否认高血压、糖尿病")
        )
        assertFalse(
            "Admission split must not feed normal full-body PE boilerplate to AI",
            payload.userPrompt.contains("头颅无畸形")
        )
        assertTrue(
            "Admission split should explicitly mark positive-only incremental blocks",
            payload.userPrompt.contains("HIS增量阳性块")
        )
        assertTrue(
            "PE positive-only hint should include AF heart rate / pulse rate red line",
            payload.userPrompt.contains("脉搏短绌")
        )

        val singleBlockPayload = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "既往史",
            templateHint = "常规模板：既往一般健康状况良好。否认高血压、糖尿病、冠心病。",
            qcItems = ClinicalQualityGuard.checklistFor(SectionKeys.PAST_HISTORY)?.items.orEmpty(),
            rawDraft = "高血压10年，吃氨氯地平每天5毫克",
            stage = RecordStage.ADMISSION,
            sectionKey = SectionKeys.PAST_HISTORY
        ).getOrThrow()
        assertFalse(
            "Single-block polish of past history must not inject negative denial template",
            singleBlockPayload.userPrompt.contains("否认高血压、糖尿病")
        )
    }

    @Test
    fun cleanPrelimDxOutputStripsHeaderPrefixesAndBlankAdmissionDxLines() {
        val dirty = """
            初步诊断：
            1. 急性非ST段抬高型心肌梗死
            2. 原发性高血压3级
            入院诊断：
            入院诊断：___
        """.trimIndent()
        assertEquals(
            "1. 急性非ST段抬高型心肌梗死\n2. 原发性高血压3级",
            AiResultParser.cleanPrelimDxOutput(dirty)
        )

        val inlinePrefixed = "初步诊断：1. 慢性心力衰竭急性加重\n2. 心房颤动"
        assertEquals(
            "1. 慢性心力衰竭急性加重\n2. 心房颤动",
            AiResultParser.cleanPrelimDxOutput(inlinePrefixed)
        )

        val json = """{"prelim_dx": "初步诊断：\n1. 急性冠脉综合征\n入院诊断："}"""
        val parsed = AiResultParser.parseJsonBlockMap(json, listOf(SectionKeys.PRELIM_DX to "初步诊断"))
        assertEquals("1. 急性冠脉综合征", parsed[SectionKeys.PRELIM_DX])
    }

    @Test
    fun legacyV4ToV5DdxPromptMigrationCoversUpdatedDdxDefault() {
        assertEquals(1, AiPolishStore.LEGACY_V4_TO_V5_PROMPTS.size)
        assertEquals(
            AiPolishStore.DEFAULT_DDX_PROMPT,
            AiPolishStore.LEGACY_V4_TO_V5_PROMPTS["ddx_prompt"]?.second
        )
    }

    @Test
    fun buildDdxPromptCoversDoctorSpecifiedDiseasesAndExpandsTokenBudget() {
        val targetDiseases = "扩张型心肌病、慢性心功能不全"
        val payload = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "鉴别诊断",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = targetDiseases,
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.DDX,
            courseTitle = "首次病程记录",
            prelimDxContext = "1. 扩张型心肌病\n2. 慢性心功能不全",
            admissionContext = "【主诉】反复活动后气促3年，加重3天"
        ).getOrThrow()

        assertTrue(
            "DDX prompt should differentiate EACH doctor-entered target disease with 5-7 differentials",
            payload.userPrompt.contains("分别为每个目标疾病列出 5–7 个")
        )
        assertTrue(
            "DDX prompt should embed doctor target diseases",
            payload.userPrompt.contains(targetDiseases)
        )
        assertFalse(
            "DDX prompt must no longer cap at old 200-280 char limit",
            payload.userPrompt.contains("200–280字")
        )
        assertTrue(
            "DDX prompt should forbid ruling out high-risk disease by single negative symptom",
            payload.userPrompt.contains("严禁仅凭单一阴性症状")
        )
        assertTrue(
            "DDX first-course maxTokens should be expanded for multi-disease per-item differentials",
            (payload.maxTokens ?: 0) >= 2000
        )
    }

    @Test
    fun clinicalQualityGuardCoversCardiologyAndNationalRedLines() {
        val peItems = ClinicalQualityGuard.checklistFor(SectionKeys.PE)?.items.orEmpty().joinToString("\n")
        assertTrue("PE checklist should warn AF HR vs pulse rate", peItems.contains("脉搏短绌"))
        assertTrue("PE checklist should forbid copying echo as auscultation", peItems.contains("超声"))
        val ddxItems = ClinicalQualityGuard.checklistFor(SectionKeys.DDX)?.items.orEmpty().joinToString("\n")
        assertTrue("DDX checklist should warn against ruling out high-risk diseases by single negative symptom", ddxItems.contains("主动脉夹层"))
        assertTrue("Personal history checklist should exist", ClinicalQualityGuard.checklistFor(SectionKeys.PERSONAL_HISTORY) != null)
        assertTrue("Family history checklist should exist", ClinicalQualityGuard.checklistFor(SectionKeys.FAMILY_HISTORY) != null)
        assertTrue("Prelim Dx checklist should exist", ClinicalQualityGuard.checklistFor(SectionKeys.PRELIM_DX) != null)
    }

    @Test
    fun apiKeySaveActionPreservesExistingCiphertextOnKeystoreTransientError() {
        assertEquals(
            AiPolishStore.ApiKeySaveAction.PRESERVE_EXISTING,
            AiPolishStore.resolveApiKeySaveAction(
                newApiKey = "",
                hasPreservedCiphertext = true,
                explicitClearApiKey = false,
                encryptSucceeded = false
            )
        )
        assertEquals(
            AiPolishStore.ApiKeySaveAction.CLEAR,
            AiPolishStore.resolveApiKeySaveAction(
                newApiKey = "",
                hasPreservedCiphertext = true,
                explicitClearApiKey = true,
                encryptSucceeded = false
            )
        )
        assertEquals(
            AiPolishStore.ApiKeySaveAction.CLEAR,
            AiPolishStore.resolveApiKeySaveAction(
                newApiKey = "",
                hasPreservedCiphertext = false,
                explicitClearApiKey = false,
                encryptSucceeded = false
            )
        )
        assertEquals(
            AiPolishStore.ApiKeySaveAction.WRITE_NEW,
            AiPolishStore.resolveApiKeySaveAction(
                newApiKey = "sk-new-key",
                hasPreservedCiphertext = true,
                explicitClearApiKey = false,
                encryptSucceeded = true
            )
        )
        assertEquals(
            AiPolishStore.ApiKeySaveAction.REJECT_ENCRYPT_FAILURE,
            AiPolishStore.resolveApiKeySaveAction(
                newApiKey = "sk-new-key",
                hasPreservedCiphertext = false,
                explicitClearApiKey = false,
                encryptSucceeded = false
            )
        )
    }

    @Test
    fun parseJsonBlockMapIgnoresStrayQuotesBeforeJsonObject() {
        val raw = """
            伤口约 3" 大小，已按病历规范整理如下：
            {"chief_complaint": "发热伴咳嗽3天", "hpi": "患者3天前受凉后出现发热，最高体温>38.5℃。"}
        """.trimIndent()
        val parsed = AiResultParser.parseJsonBlockMap(
            raw = raw,
            keyTitlePairs = listOf("chief_complaint" to "主诉", "hpi" to "现病史")
        )
        assertEquals("发热伴咳嗽3天", parsed["chief_complaint"])
        assertEquals("患者3天前受凉后出现发热，最高体温>38.5℃。", parsed["hpi"])
    }

    @Test(expected = IllegalStateException::class)
    fun validateApiKeyHeaderRejectsNonAsciiCharacters() {
        AiHttpTransport.validateApiKeyHeader("sk-test\u3000key")
    }

    @Test
    fun legacyV5ToV6PromptMigrationCoversAllUpdatedV6Prompts() {
        assertEquals(6, AiPolishStore.LEGACY_V5_TO_V6_PROMPTS.size)
        assertEquals(
            AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT,
            AiPolishStore.LEGACY_V5_TO_V6_PROMPTS["admission_split_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT,
            AiPolishStore.LEGACY_V5_TO_V6_PROMPTS["course_analysis_plan_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_DISCHARGE_COURSE_PROMPT,
            AiPolishStore.LEGACY_V5_TO_V6_PROMPTS["discharge_course_prompt"]?.second
        )
    }

    @Test
    fun parseJsonBlockMapDetailedRepairsGlitchesPreservesEmptyKeysAndSupportsHeadingFallback() {
        val glitchyJson = """
            ```json
            {
              "chief_complaint": "反复胸痛2小时",
              "hpi": "患者2小时前胸痛
伴大汗。",
              "past_history": "",
            }
            ```
        """.trimIndent()
        val pairs = listOf(
            SectionKeys.CHIEF_COMPLAINT to "主诉",
            SectionKeys.HPI to "现病史",
            SectionKeys.PAST_HISTORY to "既往史"
        )
        val detailed = AiResultParser.parseJsonBlockMapDetailed(glitchyJson, pairs)
        assertEquals("反复胸痛2小时", detailed.values[SectionKeys.CHIEF_COMPLAINT])
        assertTrue(detailed.values[SectionKeys.HPI].orEmpty().contains("伴大汗"))
        assertTrue(
            "Explicit empty string must be tracked for HIS positive-only overwrite clear",
            SectionKeys.PAST_HISTORY in detailed.explicitEmptyKeys
        )

        val headingOnlyReply = """
            【主诉】
            活动后气促3天。
            【现病史】
            患者3天前劳累后气促，夜间高枕卧位。
        """.trimIndent()
        val fallback = AiResultParser.parseJsonBlockMap(headingOnlyReply, pairs)
        assertEquals("活动后气促3天。", fallback[SectionKeys.CHIEF_COMPLAINT])
        assertTrue(fallback[SectionKeys.HPI].orEmpty().contains("夜间高枕卧位"))
    }

    @Test
    fun buildDailyCourseSplitPromptRespectsCareLevelAndRecentCourses() {
        val payload = AiPolishClient.buildDailyCourseSplitPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            careLevel = com.hidble.phonekeyboard.PatientCareLevel.SERIOUS,
            rawCapture = "今天胸闷好转，昨夜尿量1800，BP 122/74，BNP降到420，呋塞米改口服。",
            firstCourseContext = "【首次病程 · 病例特点】老年男性，急性心衰入院。",
            recentCoursesContext = "【2026-04-02 · 首次主治查房】- 诊疗计划：予静脉利尿。",
            existingLabsContext = "04-03 心超：LVEF 38%",
            targets = listOf(
                CourseTargetBlock(SectionKeys.ROUND_SUBJ, "症状与体征", ""),
                CourseTargetBlock(SectionKeys.ROUND_LABS, "辅助检查", ""),
                CourseTargetBlock(SectionKeys.ROUND_PLAN, "病情分析与诊疗计划", "")
            )
        ).getOrThrow()

        assertTrue(payload.expectJsonObject)
        assertTrue("Serious care level hint must be injected", payload.userPrompt.contains("病重（每2天）"))
        assertTrue("Recent courses must be passed for continuity", payload.userPrompt.contains("首次主治查房"))
        assertTrue("Existing labs context should be included", payload.userPrompt.contains("LVEF 38%"))
        assertTrue("All 3 daily block keys must be requested", payload.userPrompt.contains("\"round_subj\"") && payload.userPrompt.contains("\"round_labs\"") && payload.userPrompt.contains("\"round_plan\""))
    }

    @Test
    fun buildDischargeCoursePromptIncludesStructuredFindingsAndBloodVsNonBloodRules() {
        val payload = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "出院 · 诊疗经过",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "",
            stage = RecordStage.DISCHARGE,
            sectionKey = SectionKeys.DISCHARGE_COURSE,
            allCoursesContext = "【2026-04-01 · 首次病程】抗心衰治疗。",
            structuredFindingsContext = "【入院初次辅助检查】04-01 BNP 3200 pg/ml\n【住院期间历次病程已录辅助检查】04-05 心脏超声：LVEF 40%；04-07 BNP 480 pg/ml"
        ).getOrThrow()

        assertTrue("Structured findings must be passed to discharge course", payload.userPrompt.contains("心脏超声：LVEF 40%"))
        assertTrue("Discharge prompt should compare admission vs pre-discharge labs", payload.userPrompt.contains("入院初次结果 vs 出院前最近一次复查结果"))
        assertTrue("Discharge prompt must require including all non-blood exams", payload.userPrompt.contains("非血相关检查"))
        assertTrue("Discharge course maxTokens should be expanded", (payload.maxTokens ?: 0) >= 1600)
    }

    @Test
    fun buildClinicalBlockPromptDispatchesSectionMicroRuleAndKeepsCaseSummaryDraft() {
        val ccPayload = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "主诉",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "胸痛两小时",
            stage = RecordStage.ADMISSION,
            sectionKey = SectionKeys.CHIEF_COMPLAINT
        ).getOrThrow()
        assertTrue("Chief complaint micro-rule should be injected", ccPayload.userPrompt.contains("【本模块专属规则】"))
        assertFalse("Chief complaint polish should not carry unrelated PE boilerplate rule", ccPayload.userPrompt.contains("危重禁写步入病房"))

        val caseSummaryPayload = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "病例特点",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "重点突出房颤病史",
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.CASE_SUMMARY,
            admissionContext = "【主诉】心悸3天。"
        ).getOrThrow()
        assertTrue("Non-empty draft in case summary must still route to first course and include draft", caseSummaryPayload.userPrompt.contains("重点突出房颤病史"))
        assertTrue(caseSummaryPayload.userPrompt.contains("患者入院精简资料"))
    }

    @Test
    fun legacyV6ToV7PromptMigrationCoversFirstCourseDdxAndAssessComm() {
        assertEquals(3, AiPolishStore.LEGACY_V6_TO_V7_PROMPTS.size)
        assertEquals(
            AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
            AiPolishStore.LEGACY_V6_TO_V7_PROMPTS["first_course_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_DDX_PROMPT,
            AiPolishStore.LEGACY_V6_TO_V7_PROMPTS["ddx_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_ASSESS_COMM_PROMPT,
            AiPolishStore.LEGACY_V6_TO_V7_PROMPTS["assess_comm_prompt"]?.second
        )
    }

    @Test
    fun ddxPromptEnforcesConcisePerItemLengthWhilePreservingSafetyRedLine() {
        val payload = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "鉴别诊断",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "扩张型心肌病、慢性心功能不全",
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.DDX,
            courseTitle = "首次病程记录",
            prelimDxContext = "1. 扩张型心肌病\n2. 慢性心功能不全",
            admissionContext = "【主诉】气促3年，加重3天"
        ).getOrThrow()

        assertTrue("DDX should limit each item to 1-2 sentences / 45-80 chars", payload.userPrompt.contains("45–80"))
        assertTrue("DDX should preserve 5-7 items per target disease", payload.userPrompt.contains("5–7 个"))
        assertTrue("DDX should preserve high-risk disease safety red line", payload.userPrompt.contains("严禁仅凭单一阴性症状"))
    }

    @Test
    fun firstCourseCaseSummaryRequiresCompleteNegativeAndPositiveConcisePe() {
        val fcRule = AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT
        assertTrue("First course prompt must mandate negative+positive concise PE", fcRule.contains("阴性+阳性完整简短版"))
        assertTrue("First course prompt must cover head/neck/lungs/heart/abdomen/limbs", fcRule.contains("头颈") && fcRule.contains("双下肢水肿"))
        val micro = AiPromptBuilder.blockMicroRuleFor(SectionKeys.CASE_SUMMARY, RecordStage.COURSE, "病例特点").orEmpty()
        assertTrue("Case summary micro rule must also enforce negative+positive concise PE", micro.contains("阴性+阳性完整简短版"))
    }

    @Test
    fun admissionAndDailySplitPromptsSupportAttachedMixedReportImagesWithOptionalEmptyDraft() {
        val admPayload = AiPolishClient.buildAdmissionSplitPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            rawCapture = "",
            targets = listOf(
                AdmissionTargetBlock(SectionKeys.CHIEF_COMPLAINT, "主诉", "", false),
                AdmissionTargetBlock(SectionKeys.LABS, "实验室及器械检查", "", false)
            ),
            attachedImageCount = 3
        ).getOrThrow()
        assertTrue(admPayload.expectJsonObject)
        assertTrue("Admission prompt should describe attached mixed report images", admPayload.userPrompt.contains("共 3 张"))
        assertTrue("Admission prompt should mention both blood labs and non-blood exams", admPayload.userPrompt.contains("心电/超声/内镜/CT/MRI"))

        val dailyPayload = AiPolishClient.buildDailyCourseSplitPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            careLevel = com.hidble.phonekeyboard.PatientCareLevel.SERIOUS,
            rawCapture = "",
            firstCourseContext = "【首次病程】心衰",
            recentCoursesContext = "",
            existingLabsContext = "",
            targets = listOf(
                CourseTargetBlock(SectionKeys.ROUND_SUBJ, "症状与体征", ""),
                CourseTargetBlock(SectionKeys.ROUND_LABS, "辅助检查", ""),
                CourseTargetBlock(SectionKeys.ROUND_PLAN, "病情分析与诊疗计划", "")
            ),
            attachedImageCount = 2
        ).getOrThrow()
        assertTrue(dailyPayload.expectJsonObject)
        assertTrue("Daily split prompt should embed attached image count", dailyPayload.userPrompt.contains("共 2 张"))
        assertTrue("Daily split with images should instruct writing into round_labs", dailyPayload.userPrompt.contains("\"round_labs\""))
    }

    @Test
    fun assessCommPromptsAlignWithCardiologyAndNationalSpec() {
        val admitAssess = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "入院评估（四维）",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "",
            stage = RecordStage.ASSESSMENT,
            sectionKey = SectionKeys.ADMISSION_ASSESS,
            firstCourseContext = "【病例特点】胸痛2小时"
        ).getOrThrow()
        assertTrue(admitAssess.userPrompt.contains("考虑诊断"))
        assertTrue(admitAssess.userPrompt.contains("预期目标、观察指标及复评时间"))

        val admitComm = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "医患沟通 · 入院首次谈话",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "",
            stage = RecordStage.COMMUNICATION,
            sectionKey = SectionKeys.COMM_ADMIT,
            firstCourseContext = "【病例特点】胸痛2小时"
        ).getOrThrow()
        assertTrue(admitComm.userPrompt.contains("患方具体提问/关切"))
        assertTrue(admitComm.userPrompt.contains("患方签名："))
    }

    @Test
    fun legacyV7ToV8PromptMigrationCoversFirstCourseAndCourseAnalysisPlan() {
        assertEquals(2, AiPolishStore.LEGACY_V7_TO_V8_PROMPTS.size)
        assertEquals(
            AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
            AiPolishStore.LEGACY_V7_TO_V8_PROMPTS["first_course_prompt"]?.second
        )
        assertEquals(
            AiPolishStore.DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT,
            AiPolishStore.LEGACY_V7_TO_V8_PROMPTS["course_analysis_plan_prompt"]?.second
        )
    }

    @Test
    fun firstCoursePlanGeneratesByMainDiagnosisHistoryAndGuidelinesOrDirectBoxDiagnosis() {
        val genericPlanHint = ClinicalTemplateCatalog.buildFirstCoursePlanBlock("d").promptText
        val planFromContext = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "诊疗计划",
            templateHint = genericPlanHint,
            qcItems = emptyList(),
            rawDraft = "",
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.PLAN,
            courseTitle = "首次病程记录",
            prelimDxContext = "1. 慢性心力衰竭急性加重",
            admissionContext = "【主诉】反复气促3年，加重3天。"
        ).getOrThrow()

        assertTrue("First course plan should include main diagnosis", planFromContext.userPrompt.contains("慢性心力衰竭急性加重"))
        assertTrue("First course plan should include admission history", planFromContext.userPrompt.contains("反复气促3年"))
        assertTrue("First course plan should enforce 保→查→治→盯 + guideline logic", planFromContext.userPrompt.contains("保→查→治→盯") && planFromContext.userPrompt.contains("诊疗指南"))
        assertFalse("Generic 二级护理 boilerplate hint must not be fed back to AI", planFromContext.userPrompt.contains("二级护理，清淡易消化饮食"))

        // Doctor can also type main diagnosis directly into the blank box without prior admission record
        val planFromDirectDraft = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "诊疗计划",
            templateHint = genericPlanHint,
            qcItems = emptyList(),
            rawDraft = "非ST段抬高型心肌梗死，已给一级护理、阿司匹林",
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.PLAN,
            courseTitle = "首次病程记录"
        ).getOrThrow()
        assertTrue(planFromDirectDraft.userPrompt.contains("非ST段抬高型心肌梗死"))
        assertTrue(planFromDirectDraft.userPrompt.contains("严禁编造"))
    }

    @Test
    fun wardRoundLocksPrelimDxWithYanGaiPaiFangAndDailyUsesPomrAndUnlimitedPhotos() {
        val roundPlan = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "诊疗计划",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "",
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.ROUND_PLAN,
            courseTitle = "首次主治查房",
            prelimDxContext = "1. 慢性心力衰竭急性加重",
            firstCourseContext = "【首次病程 · 病例特点】68岁男性，气促不能平卧。",
            currentCourseFindings = "【本次首次主治查房 · 辅助检查】胸部CT示双下肺炎性渗出，K+ 3.5 mmol/L。"
        ).getOrThrow()
        assertTrue("Ward round plan must always include prelimDx", roundPlan.userPrompt.contains("慢性心力衰竭急性加重"))
        assertTrue("Ward round plan must use 验→改→拍→防 + guidelines", roundPlan.userPrompt.contains("验→改→拍→防") && roundPlan.userPrompt.contains("临床指南"))

        // Single-block editor with >9 attached photos (e.g. 15 photos) and empty text draft must succeed
        val dailyPlanWith15Photos = AiPolishClient.buildClinicalBlockPrompt(
            config = AiPolishConfig(),
            deptDiseaseLabel = "通用科室 · 通用模板",
            blockTitle = "病情分析与诊疗计划",
            templateHint = "",
            qcItems = emptyList(),
            rawDraft = "",
            stage = RecordStage.COURSE,
            sectionKey = SectionKeys.ROUND_PLAN,
            courseTitle = "日常病程记录",
            prelimDxContext = "1. 慢性心力衰竭急性加重",
            attachedImageCount = 15
        ).getOrThrow()
        assertTrue("Daily plan should support >9 attached images without cap", dailyPlanWith15Photos.userPrompt.contains("共 15 张"))
        assertTrue("Daily plan should instruct POMR problem-oriented causal loop", dailyPlanWith15Photos.userPrompt.contains("按活跃问题写 POMR") && dailyPlanWith15Photos.userPrompt.contains("变→因→效→调"))
    }
}
