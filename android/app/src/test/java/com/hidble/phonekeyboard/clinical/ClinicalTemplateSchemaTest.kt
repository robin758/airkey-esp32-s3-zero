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
                "name": "心血管内科",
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
        assertEquals("心血管内科", v1List[0].name)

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
}
