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
}
