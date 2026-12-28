package com.hidble.phonekeyboard.clinical

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClinicalTemplateSchemaTest {

    @Test
    fun recordStageFromIdPreservesLegacyCompatibility() {
        assertEquals(RecordStage.ADMISSION, RecordStage.fromId("admission"))
        assertEquals(RecordStage.COURSE, RecordStage.fromId("course"))
        assertEquals(RecordStage.ASSESSMENT, RecordStage.fromId("assessment"))
        assertEquals(RecordStage.COMMUNICATION, RecordStage.fromId("communication"))
        assertEquals(RecordStage.DISCHARGE, RecordStage.fromId("discharge"))
        assertEquals(RecordStage.DISCHARGE, RecordStage.fromId("comm_discharge"))
        assertEquals(RecordStage.OTHER, RecordStage.fromId("other"))
        assertEquals(RecordStage.ADMISSION, RecordStage.fromId("unknown_legacy"))
    }

    @Test
    fun parseDepartmentsWithVersionStrictSupportsV1ArrayAndV2Envelope() {
        val v1Json = """
            [
              {
                "id": "dept_1",
                "name": "通用科室",
                "diseases": [
                  {
                    "id": "dis_1",
                    "name": "通用模板",
                    "isGeneral": true,
                    "categories": [
                      {
                        "id": "cat_1",
                        "title": "入院记录",
                        "deadlineHint": "24h",
                        "stage": "admission",
                        "blocks": [
                          {
                            "id": "blk_1",
                            "title": "主诉",
                            "stage": "admission",
                            "sectionKey": "chief_complaint",
                            "promptText": "症状+持续时间"
                          }
                        ]
                      }
                    ]
                  }
                ]
              }
            ]
        """.trimIndent()
        val (v1Ver, v1List) = ClinicalTemplateStore.parseDepartmentsWithVersionStrict(v1Json)
        assertEquals(1, v1Ver)
        assertEquals(1, v1List.size)
        assertEquals("通用科室", v1List[0].name)

        val v2Json = """{"schemaVersion": 2, "departments": $v1Json}"""
        val (v2Ver, v2List) = ClinicalTemplateStore.parseDepartmentsWithVersionStrict(v2Json)
        assertEquals(2, v2Ver)
        assertEquals(1, v2List.size)
        assertEquals("主诉", v2List[0].diseases[0].categories[0].blocks[0].title)
    }

    @Test
    fun parseDepartmentsWithVersionStrictThrowsOnCorruptOrMissingDepartments() {
        for (bad in listOf("", "  ", "not json", """{"schemaVersion": 2}""", "12345")) {
            var threw = false
            try {
                ClinicalTemplateStore.parseDepartmentsWithVersionStrict(bad)
            } catch (_: Exception) {
                threw = true
            }
            assertTrue("Expected parse failure for: $bad", threw)
        }
    }

    @Test
    fun defaultDepartmentsContainOnlyGeneralDepartmentAndGeneralTemplate() {
        val defaults = ClinicalTemplateCatalog.buildDefaultDepartments()
        assertEquals(1, defaults.size)
        val dept = defaults[0]
        assertEquals(ClinicalTemplateCatalog.DEPT_GENERAL_ID, dept.id)
        assertEquals("通用科室", dept.name)
        assertEquals(1, dept.diseases.size)
        val dis = dept.diseases[0]
        assertEquals(ClinicalTemplateCatalog.DISEASE_GENERAL_ID, dis.id)
        assertEquals("通用模板", dis.name)
        assertTrue(dis.isGeneral)
        assertEquals(9, dis.categories.size)
    }

    @Test
    fun migrateLocalTemplatesFromV2PrunesLegacyCardiologyWhileKeepingGeneralAndCustom() {
        val customDept = DepartmentNode(
            id = "dept_custom_1",
            name = "自定义科室",
            diseases = ClinicalTemplateCatalog.buildGeneralDepartment().diseases
        )
        val legacyCardio = DepartmentNode(
            id = ClinicalTemplateCatalog.LEGACY_DEPT_CARDIO_ID,
            name = "心血管内科",
            diseases = ClinicalTemplateCatalog.buildGeneralDepartment().diseases
        )
        val migrated = ClinicalTemplateStore.migrateLocalTemplates(
            list = listOf(ClinicalTemplateCatalog.buildGeneralDepartment(), legacyCardio, customDept),
            fromSchemaVersion = 2
        )
        assertEquals(listOf(ClinicalTemplateCatalog.DEPT_GENERAL_ID, "dept_custom_1"), migrated.map { it.id })
    }

    @Test
    fun defaultTemplatesIncludeHpiGeneralConditionAndCaseSummaryPe() {
        val generalDisease = ClinicalTemplateCatalog.buildGeneralDepartment().diseases.first()
        val admissionBlocks = generalDisease.categories.first { it.stage == RecordStage.ADMISSION }.blocks
        val hpiBlock = admissionBlocks.first { it.sectionKey == SectionKeys.HPI }
        assertTrue(
            "HPI template should include standard general condition template",
            hpiBlock.promptText.contains(ClinicalTemplateCatalog.HPI_GENERAL_CONDITION_TEMPLATE)
        )

        val firstCourseBlocks = generalDisease.categories
            .first { it.stage == RecordStage.COURSE && it.title.contains("首次病程") }
            .blocks
        val summaryBlock = firstCourseBlocks.first { it.sectionKey == SectionKeys.CASE_SUMMARY }
        assertTrue(
            "Case summary template should include concise 2-3 line PE template",
            summaryBlock.promptText.contains(ClinicalTemplateCatalog.CASE_SUMMARY_PE_TEMPLATE)
        )
    }

    @Test
    fun migrateLocalTemplatesFromV3UpgradesLegacyDefaultsWithoutOverwritingCustomTemplates() {
        val baseDept = ClinicalTemplateCatalog.buildGeneralDepartment()
        val baseDisease = baseDept.diseases.first()
        val legacyCategories = baseDisease.categories.map { cat ->
            cat.copy(
                blocks = cat.blocks.map { blk ->
                    when (blk.sectionKey) {
                        SectionKeys.HPI -> blk.copy(promptText = ClinicalTemplateCatalog.LEGACY_DEFAULT_HPI_PROMPT)
                        SectionKeys.CASE_SUMMARY -> blk.copy(promptText = ClinicalTemplateCatalog.LEGACY_DEFAULT_CASE_SUMMARY_PROMPT)
                        else -> blk
                    }
                }
            )
        }
        val customHpiText = "医生自定义现病史模板：按专科顺序书写。"
        val customSummaryText = "医生自定义病例特点模板：含专科阳性体征。"
        val customDisease = baseDisease.copy(
            id = "dis_custom_spec",
            name = "自定义专病",
            isGeneral = false,
            categories = baseDisease.categories.map { cat ->
                cat.copy(
                    blocks = cat.blocks.map { blk ->
                        when (blk.sectionKey) {
                            SectionKeys.HPI -> blk.copy(promptText = customHpiText)
                            SectionKeys.CASE_SUMMARY -> blk.copy(promptText = customSummaryText)
                            else -> blk
                        }
                    }
                )
            }
        )
        val v3Dept = baseDept.copy(
            diseases = listOf(baseDisease.copy(categories = legacyCategories), customDisease)
        )

        val migrated = ClinicalTemplateStore.migrateLocalTemplates(
            list = listOf(v3Dept),
            fromSchemaVersion = 3
        )
        val upgradedGeneral = migrated.first().diseases.first { it.isGeneral }
        val upgradedHpi = upgradedGeneral.categories
            .first { it.stage == RecordStage.ADMISSION }
            .blocks.first { it.sectionKey == SectionKeys.HPI }
        val upgradedSummary = upgradedGeneral.categories
            .first { it.stage == RecordStage.COURSE && it.title.contains("首次病程") }
            .blocks.first { it.sectionKey == SectionKeys.CASE_SUMMARY }

        assertEquals(ClinicalTemplateCatalog.DEFAULT_HPI_PROMPT, upgradedHpi.promptText)
        assertEquals(ClinicalTemplateCatalog.DEFAULT_CASE_SUMMARY_PROMPT, upgradedSummary.promptText)

        val preservedCustom = migrated.first().diseases.first { it.id == "dis_custom_spec" }
        assertEquals(
            customHpiText,
            preservedCustom.categories.first { it.stage == RecordStage.ADMISSION }
                .blocks.first { it.sectionKey == SectionKeys.HPI }.promptText
        )
        assertEquals(
            customSummaryText,
            preservedCustom.categories.first { it.stage == RecordStage.COURSE && it.title.contains("首次病程") }
                .blocks.first { it.sectionKey == SectionKeys.CASE_SUMMARY }.promptText
        )
    }

    @Test
    fun extractInsertableTemplateActionExtractsCleanClinicalSnippets() {
        val (hpiLabel, hpiSnippet) = ClinicalTemplateCatalog.extractInsertableTemplateAction(
            ClinicalTemplateCatalog.DEFAULT_HPI_PROMPT
        )
        assertEquals("填入一般情况", hpiLabel)
        assertEquals(ClinicalTemplateCatalog.HPI_GENERAL_CONDITION_TEMPLATE, hpiSnippet)

        val (summaryLabel, summarySnippet) = ClinicalTemplateCatalog.extractInsertableTemplateAction(
            ClinicalTemplateCatalog.DEFAULT_CASE_SUMMARY_PROMPT
        )
        assertEquals("填入查体模板", summaryLabel)
        assertEquals(ClinicalTemplateCatalog.CASE_SUMMARY_PE_TEMPLATE, summarySnippet)

        val generalDisease = ClinicalTemplateCatalog.buildGeneralDepartment().diseases.first()
        val pastBlock = generalDisease.categories.first { it.stage == RecordStage.ADMISSION }
            .blocks.first { it.sectionKey == SectionKeys.PAST_HISTORY }
        val (pastLabel, pastSnippet) = ClinicalTemplateCatalog.extractInsertableTemplateAction(pastBlock.promptText)
        assertEquals("填入模板", pastLabel)
        assertTrue(pastSnippet.startsWith("既往一般健康状况良好。"))
        assertTrue(!pastSnippet.contains("若有慢性病"))

        val (customLabel, customSnippet) = ClinicalTemplateCatalog.extractInsertableTemplateAction("自定义纯正文内容")
        assertEquals("填入正文", customLabel)
        assertEquals("自定义纯正文内容", customSnippet)
    }

    @Test
    fun upgradeLegacyBlockTemplateHintUpgradesOnlyExactLegacyDefaults() {
        assertEquals(
            ClinicalTemplateCatalog.DEFAULT_HPI_PROMPT,
            ClinicalTemplateCatalog.upgradeLegacyBlockTemplateHint(
                SectionKeys.HPI,
                "现病史",
                ClinicalTemplateCatalog.LEGACY_DEFAULT_HPI_PROMPT
            )
        )
        assertEquals(
            ClinicalTemplateCatalog.DEFAULT_CASE_SUMMARY_PROMPT,
            ClinicalTemplateCatalog.upgradeLegacyBlockTemplateHint(
                SectionKeys.CASE_SUMMARY,
                "病例特点",
                ClinicalTemplateCatalog.LEGACY_DEFAULT_CASE_SUMMARY_PROMPT
            )
        )
        assertEquals(
            "我的手写提示",
            ClinicalTemplateCatalog.upgradeLegacyBlockTemplateHint(
                SectionKeys.HPI,
                "现病史",
                "我的手写提示"
            )
        )
    }

    @Test
    fun prepareImportDepartmentsDeduplicatesIdsAndAvoidsInjectingGeneralIntoV1Backup() {
        // 1. 同级重复 ID 必须自动去重重签，防止 Compose LazyRow/LazyColumn 报重复 key 闪退
        val dupJson = """
            {
              "schemaVersion": 4,
              "departments": [
                {
                  "id": "dept_custom",
                  "name": "呼吸科",
                  "diseases": [
                    {
                      "id": "dis_1",
                      "name": "肺炎",
                      "isGeneral": false,
                      "categories": [
                        {
                          "id": "cat_dup",
                          "title": "入院记录",
                          "stage": "admission",
                          "blocks": [
                            { "id": "blk_dup", "title": "主诉", "stage": "admission" },
                            { "id": "blk_dup", "title": "现病史", "stage": "admission" }
                          ]
                        },
                        {
                          "id": "cat_dup",
                          "title": "首次病程",
                          "stage": "course",
                          "blocks": [
                            { "id": "blk_1", "title": "病例特点", "stage": "course" }
                          ]
                        }
                      ]
                    }
                  ]
                },
                {
                  "id": "dept_custom",
                  "name": "呼吸科二病区",
                  "diseases": [
                    {
                      "id": "dis_1",
                      "name": "COPD",
                      "isGeneral": false,
                      "categories": []
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val parsed = ClinicalTemplateStore.prepareImportDepartments(dupJson)
        assertEquals(2, parsed.size)
        assertEquals(2, parsed.map { it.id }.toSet().size)
        val cats = parsed.first().diseases.first().categories
        assertEquals(2, cats.map { it.id }.toSet().size)
        val blks = cats.first().blocks
        assertEquals(2, blks.map { it.id }.toSet().size)

        // 2. 仅含专病科室的 v1 备份绝不能凭空注入 dept_general（防止覆盖用户定制的通用科室）
        val v1SpecialtyOnly = """
            [
              {
                "id": "dept_neuro",
                "name": "神经内科",
                "diseases": [
                  {
                    "id": "dis_stroke",
                    "name": "脑梗死",
                    "isGeneral": false,
                    "categories": [
                      {
                        "id": "cat_admit",
                        "title": "入院记录",
                        "stage": "admission",
                        "blocks": [
                          {
                            "id": "blk_hpi",
                            "title": "现病史",
                            "stage": "admission",
                            "sectionKey": "${SectionKeys.HPI}",
                            "promptText": ${org.json.JSONObject.quote(ClinicalTemplateCatalog.LEGACY_DEFAULT_HPI_PROMPT)}
                          }
                        ]
                      }
                    ]
                  }
                ]
              }
            ]
        """.trimIndent()
        val migratedV1 = ClinicalTemplateStore.prepareImportDepartments(v1SpecialtyOnly)
        assertEquals(1, migratedV1.size)
        assertTrue(migratedV1.none { it.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID })
        assertEquals(
            ClinicalTemplateCatalog.DEFAULT_HPI_PROMPT,
            migratedV1.first().diseases.first().categories.first().blocks.first().promptText
        )
    }

    @Test
    fun assessmentPresetsReturnDedicatedTemplatesAndCommIncludesSignatures() {
        val general = ClinicalTemplateCatalog.buildGeneralDepartment().diseases.first()
        val changePreset = ClinicalTemplateCatalog.ASSESSMENT_TYPE_PRESETS.first { it.id == "assess_change" }
        val preopPreset = ClinicalTemplateCatalog.ASSESSMENT_TYPE_PRESETS.first { it.id == "assess_preop" }

        val changeBlock = ClinicalTemplateCatalog.blocksForDatedPreset(general, RecordStage.ASSESSMENT, changePreset).first()
        val preopBlock = ClinicalTemplateCatalog.blocksForDatedPreset(general, RecordStage.ASSESSMENT, preopPreset).first()

        assertTrue("Change assess should have dedicated template", changeBlock.promptText.contains("再次病情评估"))
        assertTrue("Preop assess should have dedicated template", preopBlock.promptText.contains("围术期计划评估"))

        val commBlocks = general.categories.first { it.stage == RecordStage.COMMUNICATION }.blocks
        assertEquals(4, commBlocks.size)
        commBlocks.forEach { blk ->
            assertTrue("Comm block ${blk.title} must include signature footer", blk.promptText.contains("患方签名："))
        }
        assertTrue("Admission comm must include patient question slot", commBlocks[0].promptText.contains("患方询问"))

        val peTpl = ClinicalTemplateCatalog.CASE_SUMMARY_PE_TEMPLATE
        assertTrue("Case summary PE template must cover head/neck/lungs/heart/abdomen/limbs",
            peTpl.contains("头颅无畸形") && peTpl.contains("颈静脉无怒张") && peTpl.contains("双肺呼吸音清") && peTpl.contains("腹平软") && peTpl.contains("双下肢无明显水肿"))
    }

    @Test
    fun firstCoursePlanStartsBlankByDefaultAndMigratesLegacyPrefilledDefaultWithoutTouchingCustom() {
        val freshPlan = ClinicalTemplateCatalog.buildFirstCoursePlanBlock("d")
        assertTrue("Fresh first-course plan should start blank (prefillContent=false)", !freshPlan.prefillContent)
        assertTrue("Fresh first-course plan should still retain general template in promptText for manual insert", freshPlan.promptText.contains("护理与监测"))

        val baseDept = ClinicalTemplateCatalog.buildGeneralDepartment()
        val baseDis = baseDept.diseases.first()
        val legacyPrefilledDis = baseDis.copy(
            categories = baseDis.categories.map { cat ->
                if (cat.stage == RecordStage.COURSE && cat.title.contains("首次病程")) {
                    cat.copy(blocks = cat.blocks.map { blk ->
                        if (blk.sectionKey == SectionKeys.PLAN) blk.copy(prefillContent = true) else blk
                    })
                } else cat
            }
        )
        val customPrefilledDis = baseDis.copy(
            id = "dis_custom_plan",
            name = "自定义计划科室",
            isGeneral = false,
            categories = baseDis.categories.map { cat ->
                if (cat.stage == RecordStage.COURSE && cat.title.contains("首次病程")) {
                    cat.copy(blocks = cat.blocks.map { blk ->
                        if (blk.sectionKey == SectionKeys.PLAN) blk.copy(promptText = "医生自定义预填计划模板", prefillContent = true) else blk
                    })
                } else cat
            }
        )
        val migrated = ClinicalTemplateStore.migrateLocalTemplates(
            list = listOf(baseDept.copy(diseases = listOf(legacyPrefilledDis, customPrefilledDis))),
            fromSchemaVersion = 5
        )
        val migratedGeneralPlan = migrated.first().diseases.first { it.isGeneral }
            .categories.first { it.title.contains("首次病程") }
            .blocks.first { it.sectionKey == SectionKeys.PLAN }
        assertTrue("Untouched default prefilled plan should migrate to blank (prefillContent=false)", !migratedGeneralPlan.prefillContent)

        val migratedCustomPlan = migrated.first().diseases.first { it.id == "dis_custom_plan" }
            .categories.first { it.title.contains("首次病程") }
            .blocks.first { it.sectionKey == SectionKeys.PLAN }
        assertTrue("User-customized prefilled plan must stay prefilled", migratedCustomPlan.prefillContent)
        assertEquals("医生自定义预填计划模板", migratedCustomPlan.promptText)
    }
}
