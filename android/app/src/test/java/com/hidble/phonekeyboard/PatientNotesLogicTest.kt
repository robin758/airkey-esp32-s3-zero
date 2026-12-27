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

    @Test
    fun courseDueStatusSupportsNormalSeriousCriticalCustomAndArchived() {
        val dayMs = 86_400_000L
        val baseNow = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
            .parse("2026-04-05 10:00")!!.time

        val seriousPatient = samplePatient().copy(
            careLevel = PatientCareLevel.SERIOUS,
            blocks = listOf(
                PatientBlock(
                    id = "c1",
                    title = "症状与体征",
                    content = "胸闷缓解。",
                    stage = RecordStage.COURSE,
                    courseGroupId = "g1",
                    courseDate = "2026-04-03 09:00",
                    courseTitle = "日常病程记录",
                    updatedAtMs = baseNow - 2 * dayMs
                )
            )
        )
        val seriousDue = ClinicalContextAssembler.computeCourseDueStatus(seriousPatient, nowMs = baseNow)
        assertTrue("Serious patient at 2 days should be due", seriousDue.isDue)
        assertTrue("Serious due should be urgent", seriousDue.isUrgent)
        assertEquals(2, seriousDue.intervalDays)

        val normalSameCourse = seriousPatient.copy(careLevel = PatientCareLevel.NORMAL)
        val normalNotYetDue = ClinicalContextAssembler.computeCourseDueStatus(normalSameCourse, nowMs = baseNow)
        assertTrue("Normal patient at 2 days should not yet be due", !normalNotYetDue.isDue)
        assertEquals(3, normalNotYetDue.intervalDays)

        val normalDueAt3d = ClinicalContextAssembler.computeCourseDueStatus(normalSameCourse, nowMs = baseNow + dayMs)
        assertTrue("Normal patient at 3 days should be due", normalDueAt3d.isDue)

        val archivedSerious = seriousPatient.copy(archived = true)
        assertTrue("Archived patient must never be due", !ClinicalContextAssembler.computeCourseDueStatus(archivedSerious, nowMs = baseNow).isDue)
    }

    @Test
    fun sortPatientsForWardSortsBedNumbersNaturally() {
        val p10 = samplePatient().copy(id = "p10", bedNumber = "10床")
        val p2 = samplePatient().copy(id = "p2", bedNumber = "2床")
        val p1 = samplePatient().copy(id = "p1", bedNumber = "01床")
        val pBlank = samplePatient().copy(id = "pb", bedNumber = "")
        val sorted = ClinicalContextAssembler.sortPatientsForWard(listOf(pBlank, p10, p2, p1))
        assertEquals(listOf("p1", "p2", "p10", "pb"), sorted.map { it.id })
    }

    @Test
    fun blockSendStatusTracksUnsentSentModifiedAndEmptyPositiveOptional() {
        val emptyPast = PatientBlock(
            id = "b_past",
            title = "既往史",
            content = "",
            stage = RecordStage.ADMISSION,
            sectionKey = SectionKeys.PAST_HISTORY,
            updatedAtMs = 100L
        )
        assertEquals(BlockSendStatus.EMPTY_POSITIVE_OPTIONAL, emptyPast.sendStatus)

        val unsent = emptyPast.copy(content = "高血压10年。")
        assertEquals(BlockSendStatus.UNSENT, unsent.sendStatus)

        val fp = ClinicalContextAssembler.blockContentFingerprint(unsent.content)
        val sent = unsent.copy(lastSentAtMs = 200L, lastSentContentFingerprint = fp)
        assertEquals(BlockSendStatus.SENT_UP_TO_DATE, sent.sendStatus)

        val modified = sent.copy(content = "高血压10年，氨氯地平5mg qd。")
        assertEquals(BlockSendStatus.MODIFIED_AFTER_SEND, modified.sendStatus)
    }

    @Test
    fun clinicalContextAssemblerIncludesOtherStageDischargeFindingsAndProtectsPositiveFamilyHistory() {
        val p = PatientRecord(
            id = "p_full",
            code = "患者B",
            bedNumber = "05床",
            blocks = listOf(
                PatientBlock(
                    id = "b_hpi",
                    title = "现病史",
                    content = "患者3天前胸痛入院，急诊心电图提示ST段压低。",
                    stage = RecordStage.ADMISSION,
                    sectionKey = SectionKeys.HPI,
                    updatedAtMs = 1000L
                ),
                PatientBlock(
                    id = "b_fam",
                    title = "家族史",
                    content = "父亲心肌梗死病史，否认家族遗传病。",
                    stage = RecordStage.ADMISSION,
                    sectionKey = SectionKeys.FAMILY_HISTORY,
                    updatedAtMs = 1000L
                ),
                PatientBlock(
                    id = "b_past_empty",
                    title = "既往史",
                    content = "",
                    stage = RecordStage.ADMISSION,
                    sectionKey = SectionKeys.PAST_HISTORY,
                    updatedAtMs = 1000L
                ),
                PatientBlock(
                    id = "b_adm_labs",
                    title = "实验室及器械检查",
                    content = "04-01 cTnI 0.85 ng/ml，肌酐 110 umol/L",
                    stage = RecordStage.ADMISSION,
                    sectionKey = SectionKeys.LABS,
                    updatedAtMs = 1000L
                ),
                PatientBlock(
                    id = "b_c_lab",
                    title = "辅助检查",
                    content = "04-03 心脏超声：LVEF 42%；04-05 复查 cTnI 0.04 ng/ml",
                    stage = RecordStage.COURSE,
                    sectionKey = SectionKeys.ROUND_LABS,
                    courseGroupId = "g2",
                    courseDate = "2026-04-05 09:00",
                    courseTitle = "日常病程记录",
                    updatedAtMs = 2000L
                ),
                PatientBlock(
                    id = "b_other_pci",
                    title = "介入操作记录",
                    content = "04-02 冠脉造影提示前降支近段狭窄90%，植入支架1枚。",
                    stage = RecordStage.OTHER,
                    courseGroupId = "o1",
                    courseDate = "2026-04-02 14:30",
                    courseTitle = "冠脉介入记录",
                    updatedAtMs = 1500L
                )
            ),
            createdAtMs = 1000L,
            updatedAtMs = 2000L
        )

        val admSummary = ClinicalContextAssembler.buildCompactAdmissionContextSummary(p)
        assertTrue("Positive family history without digits must NOT be collapsed", admSummary.contains("父亲心肌梗死病史"))
        assertTrue("Omitted empty HIS positive blocks should be explicitly noted", admSummary.contains("未见需修改之阳性异常"))

        val timeline = ClinicalContextAssembler.buildAllCoursesTimelineSummary(p)
        assertTrue("OTHER stage PCI record must appear in timeline", timeline.contains("冠脉造影提示前降支近段狭窄90%"))

        val findings = ClinicalContextAssembler.buildStructuredFindingsForDischarge(p)
        assertTrue(findings.contains("入院初次辅助检查"))
        assertTrue(findings.contains("心脏超声：LVEF 42%"))
        assertTrue(findings.contains("冠脉造影提示前降支近段狭窄90%"))

        val placeholders = ClinicalContextAssembler.findPlaceholderRanges("T ___℃，心率【待核对】次/分")
        assertEquals(2, placeholders.size)
    }
}
