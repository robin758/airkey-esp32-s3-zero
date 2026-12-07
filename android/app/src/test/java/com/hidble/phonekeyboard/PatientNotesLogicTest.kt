package com.hidble.phonekeyboard

import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatientNotesLogicTest {

    private fun samplePatient(): PatientRecord = PatientRecord(
        id = "p_1",
        code = "患者A",
        bedNumber = "12床",
        departmentId = "dept_general",
        diseaseId = "disease_general",
        blocks = listOf(
            PatientBlock(
                id = "b_cc",
                title = "主诉",
                content = "胸闷气促3天。",
                stage = RecordStage.ADMISSION,
                sectionKey = SectionKeys.CHIEF_COMPLAINT,
                updatedAtMs = 1000L
            ),
            PatientBlock(
                id = "b_dx",
                title = "初步诊断",
                content = "1. 急性心力衰竭",
                stage = RecordStage.ADMISSION,
                sectionKey = SectionKeys.PRELIM_DX,
                updatedAtMs = 1100L
            ),
            PatientBlock(
                id = "b_c2",
                title = "查房记录",
                content = "今日症状好转。",
                stage = RecordStage.COURSE,
                courseGroupId = "grp_2",
                courseDate = "2026-04-02 09:00",
                courseTitle = "上级医师查房记录",
                updatedAtMs = 2000L
            ),
            PatientBlock(
                id = "b_c1",
                title = "病例特点",
                content = "老年男性，急性起病。",
                stage = RecordStage.COURSE,
                courseGroupId = "grp_1",
                courseDate = "2026-04-01 10:00",
                courseTitle = "首次病程记录",
                updatedAtMs = 1500L
            )
        ),
        createdAtMs = 1000L,
        updatedAtMs = 2000L
    )

    @Test
    fun displayTitleCombinesBedAndCodeSafely() {
        val p = samplePatient()
        assertEquals("12床 · 患者A", p.displayTitle)
        assertEquals("未命名患者", p.copy(bedNumber = " ", code = "").displayTitle)
        assertEquals("患者A", p.copy(bedNumber = "").displayTitle)
    }

    @Test
    fun extractDatedGroupsSortsChronologicallyAscAndDesc() {
        val p = samplePatient()
        val asc = PatientNotesStore.extractDatedGroups(p, RecordStage.COURSE, ascending = true)
        assertEquals(listOf("grp_1", "grp_2"), asc.map { it.groupId })

        val desc = PatientNotesStore.extractDatedGroups(p, RecordStage.COURSE, ascending = false)
        assertEquals(listOf("grp_2", "grp_1"), desc.map { it.groupId })
    }

    @Test
    fun formatPatientForTypingAndAdmissionSummaryWorkWithoutContext() {
        val p = samplePatient()
        val admSummary = PatientNotesStore.buildAdmissionContextSummary(p)
        assertTrue(admSummary.contains("胸闷气促3天"))
        assertTrue(admSummary.contains("急性心力衰竭"))

        val admNoDx = PatientNotesStore.buildCompactAdmissionContextSummary(p, includePrelimDx = false)
        assertTrue(admNoDx.contains("胸闷气促3天"))
        assertTrue(!admNoDx.contains("急性心力衰竭"))

        val typingCourse = PatientNotesStore.formatPatientForTyping(p, RecordStage.COURSE)
        assertTrue(typingCourse.contains("首次病程记录"))
        assertTrue(typingCourse.contains("上级医师查房记录"))
    }
}
