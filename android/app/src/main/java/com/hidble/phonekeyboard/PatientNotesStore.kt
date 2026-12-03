package com.hidble.phonekeyboard

import android.content.Context
import android.util.Log
import com.hidble.phonekeyboard.clinical.BlockTemplateNode
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.ClinicalTemplateStore
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PatientBlock(
    val id: String,
    val title: String,
    val content: String,
    val templateHint: String = "",
    val stage: RecordStage = RecordStage.ADMISSION,
    val docCategoryTitle: String = "",
    val sectionKey: String = SectionKeys.FREE,
    val updatedAtMs: Long,
    val courseGroupId: String = "",
    val courseDate: String = "",
    val courseTitle: String = ""
)

/** 按日期归组的单次病程记录（如 2026-12-03 14:30 · 首次病程记录，展开后包含其下各小分块） */
data class CourseNoteGroup(
    val groupId: String,
    val dateText: String,
    val title: String,
    val blocks: List<PatientBlock>
) {
    val filledCount: Int get() = blocks.count { it.content.isNotBlank() }
    val totalChars: Int get() = blocks.sumOf { it.content.length }
}

data class PatientRecord(
    val id: String,
    val code: String,
    val bedNumber: String = "",
    val note: String = "",
    val departmentId: String = ClinicalTemplateCatalog.DEPT_GENERAL_ID,
    val diseaseId: String = ClinicalTemplateCatalog.DISEASE_GENERAL_ID,
    val admissionRawCapture: String = "",
    val blocks: List<PatientBlock> = emptyList(),
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    val displayTitle: String
        get() = listOf(bedNumber.trim(), code.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
            .ifEmpty { "未命名患者" }

    val totalChars: Int
        get() = blocks.sumOf { it.content.length }

    val nonEmptyBlockCount: Int
        get() = blocks.count { it.content.isNotBlank() }
}

data class PatientWorkspaceState(
    val patients: List<PatientRecord> = emptyList(),
    val activePatientId: String = ""
) {
    val activePatient: PatientRecord?
        get() = patients.firstOrNull { it.id == activePatientId } ?: patients.firstOrNull()
}

/**
 * 纯本地离线患者与分块文书存储中心（向下兼容旧版 JSON）。
 * - 零联网权限、零存储权限，原子写盘保存至本机私有目录；
 * - 新建患者自动生成可修改的默认床号与脱敏代号，不再自动塞入多余的「随记」空白块；
 * - 支持一键导出干净标准的 Markdown 病历文件（兼容 Obsidian）。
 */
object PatientNotesStore {

    private const val TAG = "PatientNotesStore"
    private const val FILE_NAME = "carekey_patients_v1.json"
    private const val PREFS_NAME = "hidble_prefs"
    private const val KEY_ACTIVE_PATIENT_ID = "active_patient_id"

    val SUGGESTED_BLOCK_TITLES: List<String> = listOf(
        "主诉",
        "现病史",
        "既往史",
        "个人史",
        "婚育史",
        "家族史",
        "体格检查",
        "实验室及器械检查",
        "初步诊断",
        "诊断依据",
        "鉴别诊断",
        "诊疗计划"
    )

    val SUGGESTED_COURSE_BLOCK_TITLES: List<String> = listOf(
        "病例特点",
        "初步诊断",
        "诊断依据",
        "鉴别诊断",
        "诊疗计划",
        "查房记录",
        "病情变化",
        "会诊记录",
        "有创操作记录",
        "阶段小结"
    )

    private val lock = Any()
    private var initialized = false
    private val _state = MutableStateFlow(PatientWorkspaceState())
    val state: StateFlow<PatientWorkspaceState> = _state.asStateFlow()

    fun initialize(context: Context) {
        val app = context.applicationContext
        ClinicalTemplateStore.initialize(app)
        synchronized(lock) {
            if (initialized) return
            initialized = true
            val loaded = loadFromDiskLocked(app)
            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedActive = prefs.getString(KEY_ACTIVE_PATIENT_ID, "").orEmpty()
            val activeId = loaded.firstOrNull { it.id == savedActive }?.id ?: loaded.firstOrNull()?.id.orEmpty()
            prefs.edit().putString(KEY_ACTIVE_PATIENT_ID, activeId).apply()
            _state.value = PatientWorkspaceState(patients = loaded, activePatientId = activeId)
        }
    }

    /** 为新建患者弹窗预生成默认代号（患者 A/B/C…）与默认床号（01床/02床…），可随时自由修改 */
    fun nextSuggestedIdentity(context: Context): Pair<String, String> {
        initialize(context)
        val existing = _state.value.patients
        return nextPatientAutoCode(existing) to nextPatientAutoBed(existing)
    }

    fun activePatient(context: Context): PatientRecord? {
        initialize(context)
        return _state.value.activePatient
    }

    fun selectPatient(context: Context, patientId: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val current = _state.value
            if (current.patients.none { it.id == patientId }) return
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PATIENT_ID, patientId)
                .apply()
            _state.value = current.copy(activePatientId = patientId)
        }
    }

    fun createPatient(
        context: Context,
        code: String = "",
        bedNumber: String = "",
        note: String = "",
        departmentId: String = ClinicalTemplateCatalog.DEPT_GENERAL_ID,
        diseaseId: String = ClinicalTemplateCatalog.DISEASE_GENERAL_ID,
        allowBlankBed: Boolean = false
    ): PatientRecord {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val current = _state.value
            val finalCode = code.trim().ifEmpty { nextPatientAutoCode(current.patients) }
            val finalBed = if (allowBlankBed) {
                bedNumber.trim()
            } else {
                bedNumber.trim().ifEmpty { nextPatientAutoBed(current.patients) }
            }
            val dept = ClinicalTemplateStore.findDepartment(departmentId)
            val dis = ClinicalTemplateStore.findDisease(dept.id, diseaseId)
            val record = createEmptyPatient(
                code = finalCode,
                bedNumber = finalBed,
                note = note.trim(),
                departmentId = dept.id,
                diseaseId = dis.id
            )
            val nextList = listOf(record) + current.patients
            saveToDiskLocked(app, nextList)
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PATIENT_ID, record.id)
                .apply()
            _state.value = PatientWorkspaceState(patients = nextList, activePatientId = record.id)
            return record
        }
    }

    fun updatePatientMeta(
        context: Context,
        patientId: String,
        code: String,
        bedNumber: String,
        note: String,
        departmentId: String,
        diseaseId: String
    ) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val trimmedCode = code.trim()
            if (trimmedCode.isEmpty()) return
            val dept = ClinicalTemplateStore.findDepartment(departmentId)
            val dis = ClinicalTemplateStore.findDisease(dept.id, diseaseId)
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) {
                    p.copy(
                        code = trimmedCode,
                        bedNumber = bedNumber.trim(),
                        note = note.trim(),
                        departmentId = dept.id,
                        diseaseId = dis.id,
                        updatedAtMs = now
                    )
                } else {
                    p
                }
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    fun deletePatient(context: Context, patientId: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val nextList = _state.value.patients.filterNot { it.id == patientId }
            val nextActive = if (_state.value.activePatientId == patientId) {
                nextList.firstOrNull()?.id.orEmpty()
            } else {
                nextList.firstOrNull { it.id == _state.value.activePatientId }?.id
                    ?: nextList.firstOrNull()?.id.orEmpty()
            }
            saveToDiskLocked(app, nextList)
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PATIENT_ID, nextActive)
                .apply()
            _state.value = PatientWorkspaceState(patients = nextList, activePatientId = nextActive)
        }
    }

    fun clearAllPatients(context: Context) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val nextList = emptyList<PatientRecord>()
            saveToDiskLocked(app, nextList)
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PATIENT_ID, "")
                .apply()
            _state.value = PatientWorkspaceState(patients = nextList, activePatientId = "")
        }
    }

    fun addBlock(
        context: Context,
        patientId: String,
        title: String,
        initialContent: String = "",
        templateHint: String = "",
        stage: RecordStage = RecordStage.ADMISSION,
        docCategoryTitle: String = "",
        sectionKey: String = SectionKeys.FREE,
        courseGroupId: String = "",
        courseDate: String = "",
        courseTitle: String = ""
    ): PatientBlock {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val cleanTitle = title.trim().ifEmpty { "信息块" }
            val resolvedGroupId = if (stage == RecordStage.COURSE && courseGroupId.isBlank()) {
                "crs_${UUID.randomUUID().toString().take(8)}"
            } else courseGroupId
            val resolvedDate = if (stage == RecordStage.COURSE && courseDate.isBlank()) {
                currentCourseDateTimeString()
            } else courseDate
            val resolvedCourseTitle = if (stage == RecordStage.COURSE && courseTitle.isBlank()) {
                docCategoryTitle.ifBlank { cleanTitle }
            } else courseTitle

            val block = PatientBlock(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                content = initialContent,
                templateHint = templateHint,
                stage = stage,
                docCategoryTitle = docCategoryTitle.ifBlank { resolvedCourseTitle },
                sectionKey = sectionKey,
                updatedAtMs = now,
                courseGroupId = resolvedGroupId,
                courseDate = resolvedDate,
                courseTitle = resolvedCourseTitle
            )
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(blocks = p.blocks + block, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
            return block
        }
    }

    /**
     * 批量套用模板块：
     *  - 常规书写块：templateHint 保存参考模板提示，content 保持空白供医生直接对着上方提示语音输入；
     *  - 固定宣教块（prefillContent = true）：直接将正文填入 content，方便一键发进 HIS；
     *  - 若属于「病程」栏目，自动按当前日期时间打成独立一次病程卡片，归入日期时间轴。
     */
    fun addTemplateBlocks(
        context: Context,
        patientId: String,
        docCategoryTitle: String,
        templates: List<BlockTemplateNode>
    ): List<PatientBlock> {
        if (templates.isEmpty()) return emptyList()
        val isCourse = templates.first().stage == RecordStage.COURSE
        return if (isCourse) {
            addCourseNote(
                context = context,
                patientId = patientId,
                courseDate = currentCourseDateTimeString(),
                courseTitle = docCategoryTitle.ifBlank { "病程记录" },
                templates = templates
            ).second
        } else {
            val app = context.applicationContext
            initialize(app)
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val created = templates.map { tpl ->
                    PatientBlock(
                        id = UUID.randomUUID().toString(),
                        title = tpl.title,
                        content = if (tpl.prefillContent) tpl.promptText else "",
                        templateHint = tpl.promptText,
                        stage = tpl.stage,
                        docCategoryTitle = docCategoryTitle,
                        sectionKey = tpl.sectionKey,
                        updatedAtMs = now
                    )
                }
                val nextList = _state.value.patients.map { p ->
                    if (p.id == patientId) p.copy(blocks = p.blocks + created, updatedAtMs = now) else p
                }
                saveToDiskLocked(app, nextList)
                _state.value = _state.value.copy(patients = nextList)
                created
            }
        }
    }

    /** 生成标准可排序的病程日期时间字符串（yyyy-MM-dd HH:mm） */
    fun currentCourseDateTimeString(daysOffset: Int = 0): String {
        val cal = Calendar.getInstance()
        if (daysOffset != 0) cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(cal.time)
    }

    /** 提取某患者全部按日期分组排序的病程记录（自动兼容旧版未分组的病程块） */
    fun extractCourseGroups(patient: PatientRecord, ascending: Boolean = true): List<CourseNoteGroup> {
        val courseBlocks = patient.blocks.filter { it.stage == RecordStage.COURSE }
        if (courseBlocks.isEmpty()) return emptyList()
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val grouped = linkedMapOf<String, MutableList<PatientBlock>>()
        courseBlocks.forEach { b ->
            val key = b.courseGroupId.ifBlank { "legacy_${b.docCategoryTitle.ifBlank { "病程记录" }}" }
            grouped.getOrPut(key) { mutableListOf() }.add(b)
        }
        val groups = grouped.map { (gid, blks) ->
            val first = blks.first()
            val dateText = first.courseDate.ifBlank { fmt.format(Date(first.updatedAtMs)) }
            val title = first.courseTitle.ifBlank { first.docCategoryTitle.ifBlank { "病程记录" } }
            CourseNoteGroup(groupId = gid, dateText = dateText, title = title, blocks = blks)
        }
        return if (ascending) groups.sortedBy { it.dateText } else groups.sortedByDescending { it.dateText }
    }

    /** 按住院临床常规顺位，智能推荐下一次要添加的病程类型（首程 → 首次主治 → 首次主任 → 日常病程） */
    fun nextSuggestedCoursePreset(patient: PatientRecord): ClinicalTemplateCatalog.CourseTypePreset {
        val presets = ClinicalTemplateCatalog.COURSE_TYPE_PRESETS
        val titles = extractCourseGroups(patient).map { it.title }
        return when {
            titles.isEmpty() -> presets[0] // 首次病程记录
            titles.none { it.contains("主治") } -> presets[1] // 首次主治查房
            titles.none { it.contains("主任") } -> presets[2] // 首次主任查房
            else -> presets[3] // 日常病程记录
        }
    }

    /** 更新某患者的「入院病史统一语音采集框」草稿内容 */
    fun updateAdmissionRawCapture(context: Context, patientId: String, rawText: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(admissionRawCapture = rawText, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    /** 汇总当前患者的入院记录信息（优先取已录入的入院各块；若尚未拆块则回退读取统一语音采集大框） */
    fun buildAdmissionContextSummary(patient: PatientRecord): String {
        val parts = mutableListOf<String>()
        if (patient.note.isNotBlank()) {
            parts += "【患者备注/概况】\n${patient.note.trim()}"
        }
        val admBlocks = patient.blocks.filter { it.stage == RecordStage.ADMISSION && it.content.isNotBlank() }
        if (admBlocks.isNotEmpty()) {
            admBlocks.forEach { b ->
                parts += "【${b.title.ifBlank { "入院记录" }}】\n${b.content.trim()}"
            }
        } else if (patient.admissionRawCapture.isNotBlank()) {
            parts += "【入院采集原始记录】\n${patient.admissionRawCapture.trim()}"
        }
        return parts.joinToString("\n\n")
    }

    /**
     * 将 AI 从入院统一语音采集框拆解出的结果批量填入入院各独立分块：
     * - 若患者尚未创建对应入院模板块，自动补建；
     * - 返回 (修改前 blocks 快照, 实际更新的块数)，供 UI 提供整批一键撤销。
     */
    fun applyParsedAdmissionBlocks(
        context: Context,
        patientId: String,
        templates: List<BlockTemplateNode>,
        parsedByKeyOrTitle: Map<String, String>,
        overwriteExisting: Boolean
    ): Pair<List<PatientBlock>, Int> {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val patient = _state.value.patients.firstOrNull { it.id == patientId } ?: return emptyList<PatientBlock>() to 0
            val backup = patient.blocks
            val mutableBlocks = patient.blocks.toMutableList()
            val now = System.currentTimeMillis()
            var updatedCount = 0

            templates.forEach { tpl ->
                val parsedText = (parsedByKeyOrTitle[tpl.sectionKey] ?: parsedByKeyOrTitle[tpl.title]).orEmpty().trim()
                val existingIdx = mutableBlocks.indexOfFirst { b ->
                    b.stage == RecordStage.ADMISSION && (
                        (tpl.sectionKey.isNotBlank() && b.sectionKey == tpl.sectionKey) ||
                            b.title == tpl.title
                        )
                }
                if (existingIdx >= 0) {
                    val cur = mutableBlocks[existingIdx]
                    val nextHint = cur.templateHint.ifBlank { tpl.promptText }
                    if (parsedText.isNotEmpty() && (overwriteExisting || cur.content.isBlank())) {
                        mutableBlocks[existingIdx] = cur.copy(
                            content = parsedText,
                            templateHint = nextHint,
                            updatedAtMs = now
                        )
                        updatedCount++
                    } else if (nextHint != cur.templateHint) {
                        mutableBlocks[existingIdx] = cur.copy(templateHint = nextHint)
                    }
                } else {
                    mutableBlocks.add(
                        PatientBlock(
                            id = UUID.randomUUID().toString(),
                            title = tpl.title,
                            content = parsedText,
                            templateHint = tpl.promptText,
                            stage = RecordStage.ADMISSION,
                            docCategoryTitle = "入院记录",
                            sectionKey = tpl.sectionKey,
                            updatedAtMs = now
                        )
                    )
                    if (parsedText.isNotEmpty()) updatedCount++
                }
            }

            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(blocks = mutableBlocks, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
            return backup to updatedCount
        }
    }

    /**
     * 将 AI 依据入院记录生成的「病例特点 / 初步诊断 / 诊断依据」写入指定首次病程卡片：
     * - 自动兼容旧版 4 块首次病程（缺独立「初步诊断」块时自动在「诊断依据」前插入并规范标题）；
     * - 绝不改动「诊疗计划」与「鉴别诊断」；
     * - 返回 (修改前 blocks 快照, 实际更新块数) 供整批一键撤销。
     */
    fun applyGeneratedFirstCourseBlocks(
        context: Context,
        patientId: String,
        courseGroupId: String,
        generatedByKeyOrTitle: Map<String, String>,
        overwriteExisting: Boolean
    ): Pair<List<PatientBlock>, Int> {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val patient = _state.value.patients.firstOrNull { it.id == patientId } ?: return emptyList<PatientBlock>() to 0
            val backup = patient.blocks
            val mutableBlocks = patient.blocks.toMutableList()
            val now = System.currentTimeMillis()
            var updatedCount = 0

            fun belongsToGroup(b: PatientBlock): Boolean {
                val effectiveKey = b.courseGroupId.ifBlank { "legacy_${b.docCategoryTitle.ifBlank { "病程记录" }}" }
                return b.stage == RecordStage.COURSE && effectiveKey == courseGroupId
            }

            val groupSample = mutableBlocks.firstOrNull { belongsToGroup(it) } ?: return backup to 0
            val prelimText = (generatedByKeyOrTitle[SectionKeys.PRELIM_DX] ?: generatedByKeyOrTitle["初步诊断"]).orEmpty().trim()
            if (prelimText.isNotEmpty() &&
                mutableBlocks.none { belongsToGroup(it) && (it.sectionKey == SectionKeys.PRELIM_DX || it.title == "初步诊断") }
            ) {
                val dxIdx = mutableBlocks.indexOfFirst {
                    belongsToGroup(it) && (it.sectionKey == SectionKeys.DX_BASIS || it.title.contains("诊断依据"))
                }
                val newPrelim = PatientBlock(
                    id = UUID.randomUUID().toString(),
                    title = "初步诊断",
                    content = prelimText,
                    templateHint = ClinicalTemplateCatalog.buildFirstCoursePrelimDxBlock(patient.diseaseId).promptText,
                    stage = RecordStage.COURSE,
                    docCategoryTitle = groupSample.docCategoryTitle,
                    sectionKey = SectionKeys.PRELIM_DX,
                    updatedAtMs = now,
                    courseGroupId = groupSample.courseGroupId,
                    courseDate = groupSample.courseDate,
                    courseTitle = groupSample.courseTitle
                )
                if (dxIdx >= 0) {
                    val oldDx = mutableBlocks[dxIdx]
                    if (oldDx.title == "初步诊断与诊断依据") {
                        mutableBlocks[dxIdx] = oldDx.copy(title = "诊断依据")
                    }
                    mutableBlocks.add(dxIdx, newPrelim)
                } else {
                    mutableBlocks.add(newPrelim)
                }
                updatedCount++
            }

            val allowedKeys = setOf(SectionKeys.CASE_SUMMARY, SectionKeys.PRELIM_DX, SectionKeys.DX_BASIS)
            for (i in mutableBlocks.indices) {
                val b = mutableBlocks[i]
                if (!belongsToGroup(b)) continue
                val key = when {
                    b.sectionKey in allowedKeys -> b.sectionKey
                    b.title.contains("病例特点") -> SectionKeys.CASE_SUMMARY
                    b.title == "初步诊断" -> SectionKeys.PRELIM_DX
                    b.title.contains("诊断依据") -> SectionKeys.DX_BASIS
                    else -> null
                } ?: continue
                val text = (generatedByKeyOrTitle[key] ?: generatedByKeyOrTitle[b.title]).orEmpty().trim()
                if (text.isNotEmpty() && (overwriteExisting || b.content.isBlank())) {
                    // 防止刚新插的 prelim 重复计数
                    if (b.content != text) {
                        mutableBlocks[i] = b.copy(content = text, updatedAtMs = now)
                        updatedCount++
                    }
                }
            }

            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(blocks = mutableBlocks, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
            return backup to updatedCount
        }
    }

    /** 整批撤销还原患者全部信息块到操作前快照 */
    fun restorePatientBlocks(context: Context, patientId: String, backupBlocks: List<PatientBlock>) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(blocks = backupBlocks, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    /** 创建按日期归档的一次病程记录（包含多个模板分块 + 可选自定义小分块，均为空时建 1 个空白块） */
    fun addCourseNote(
        context: Context,
        patientId: String,
        courseDate: String,
        courseTitle: String,
        templates: List<BlockTemplateNode>,
        customTitles: List<String> = emptyList()
    ): Pair<String, List<PatientBlock>> {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val groupId = "crs_${UUID.randomUUID().toString().take(8)}"
            val cleanDate = courseDate.trim().ifEmpty { currentCourseDateTimeString() }
            val cleanTitle = courseTitle.trim().ifEmpty { "病程记录" }
            val cleanCustom = customTitles.map { it.trim() }.filter { it.isNotEmpty() }
            val templateCreated = templates.map { tpl ->
                PatientBlock(
                    id = UUID.randomUUID().toString(),
                    title = tpl.title,
                    content = if (tpl.prefillContent) tpl.promptText else "",
                    templateHint = tpl.promptText,
                    stage = RecordStage.COURSE,
                    docCategoryTitle = cleanTitle,
                    sectionKey = tpl.sectionKey,
                    updatedAtMs = now,
                    courseGroupId = groupId,
                    courseDate = cleanDate,
                    courseTitle = cleanTitle
                )
            }
            val customCreated = cleanCustom.map { ct ->
                PatientBlock(
                    id = UUID.randomUUID().toString(),
                    title = ct,
                    content = "",
                    templateHint = "",
                    stage = RecordStage.COURSE,
                    docCategoryTitle = cleanTitle,
                    sectionKey = SectionKeys.FREE,
                    updatedAtMs = now,
                    courseGroupId = groupId,
                    courseDate = cleanDate,
                    courseTitle = cleanTitle
                )
            }
            val created = (templateCreated + customCreated).ifEmpty {
                listOf(
                    PatientBlock(
                        id = UUID.randomUUID().toString(),
                        title = cleanTitle,
                        content = "",
                        templateHint = "",
                        stage = RecordStage.COURSE,
                        docCategoryTitle = cleanTitle,
                        sectionKey = SectionKeys.FREE,
                        updatedAtMs = now,
                        courseGroupId = groupId,
                        courseDate = cleanDate,
                        courseTitle = cleanTitle
                    )
                )
            }
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(blocks = p.blocks + created, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
            return groupId to created
        }
    }

    /** 修改某次病程的日期时间与名称（自动兼容旧版未分组病程并赋予真实 groupId） */
    fun updateCourseMeta(
        context: Context,
        patientId: String,
        courseGroupId: String,
        newDate: String,
        newTitle: String
    ) {
        val cleanDate = newDate.trim().ifEmpty { currentCourseDateTimeString() }
        val cleanTitle = newTitle.trim().ifEmpty { "病程记录" }
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val assignedGroupId = if (courseGroupId.startsWith("legacy_")) {
                "crs_${UUID.randomUUID().toString().take(8)}"
            } else courseGroupId
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) p
                else {
                    val nextBlocks = p.blocks.map { b ->
                        val effectiveKey = b.courseGroupId.ifBlank { "legacy_${b.docCategoryTitle.ifBlank { "病程记录" }}" }
                        if (b.stage == RecordStage.COURSE && effectiveKey == courseGroupId) {
                            b.copy(
                                courseGroupId = assignedGroupId,
                                courseDate = cleanDate,
                                courseTitle = cleanTitle,
                                docCategoryTitle = cleanTitle,
                                updatedAtMs = now
                            )
                        } else b
                    }
                    p.copy(blocks = nextBlocks, updatedAtMs = now)
                }
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    /** 删除整次按日期归档的病程记录 */
    fun deleteCourseGroup(context: Context, patientId: String, courseGroupId: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) p
                else {
                    val remaining = p.blocks.filterNot { b ->
                        val effectiveKey = b.courseGroupId.ifBlank { "legacy_${b.docCategoryTitle.ifBlank { "病程记录" }}" }
                        b.stage == RecordStage.COURSE && effectiveKey == courseGroupId
                    }
                    p.copy(blocks = remaining, updatedAtMs = now)
                }
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    /** 格式化单次按日期病程记录用于一键发送到电脑 */
    fun formatCourseGroupForTyping(group: CourseNoteGroup): String {
        val filled = group.blocks.filter { it.content.isNotBlank() }
        if (filled.isEmpty()) return ""
        val header = "${group.dateText} ${group.title}".trim()
        val body = filled.joinToString("\n\n") { b ->
            val heading = b.title.trim().ifEmpty { "记录" }
            val text = b.content.replace("\r\n", "\n").replace('\r', '\n').trimEnd()
            if (filled.size == 1 && heading == group.title) text else "【$heading】\n$text"
        }
        return "$header\n$body"
    }

    fun updateBlock(
        context: Context,
        patientId: String,
        blockId: String,
        title: String? = null,
        content: String? = null,
        stage: RecordStage? = null
    ) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) {
                    p
                } else {
                    val nextBlocks = p.blocks.map { b ->
                        if (b.id != blockId) b
                        else b.copy(
                            title = title?.trim()?.ifEmpty { b.title } ?: b.title,
                            content = content ?: b.content,
                            stage = stage ?: b.stage,
                            updatedAtMs = now
                        )
                    }
                    p.copy(blocks = nextBlocks, updatedAtMs = now)
                }
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    fun deleteBlock(context: Context, patientId: String, blockId: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) p
                else p.copy(blocks = p.blocks.filterNot { it.id == blockId }, updatedAtMs = now)
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    fun moveBlock(context: Context, patientId: String, blockId: String, delta: Int) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) return@map p
                val list = p.blocks.toMutableList()
                val idx = list.indexOfFirst { it.id == blockId }
                val target = idx + delta
                if (idx !in list.indices || target !in list.indices) return@map p
                val item = list.removeAt(idx)
                list.add(target, item)
                p.copy(blocks = list, updatedAtMs = now)
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    /** 整份 / 分阶段发送全部非空块正文到电脑（带【块标题】分段；病程阶段自动按日期正序带日期头） */
    fun formatPatientForTyping(patient: PatientRecord, stageFilter: RecordStage? = null): String {
        if (stageFilter == RecordStage.COURSE) {
            return extractCourseGroups(patient, ascending = true)
                .map { formatCourseGroupForTyping(it) }
                .filter { it.isNotBlank() }
                .joinToString("\n\n\n")
        }
        val filled = patient.blocks.filter { block ->
            block.content.isNotBlank() && (stageFilter == null || block.stage == stageFilter)
        }
        if (filled.isEmpty()) return ""
        return filled.joinToString("\n\n") { block ->
            val heading = block.title.trim().ifEmpty { "记录" }
            val body = block.content.replace("\r\n", "\n").replace('\r', '\n').trimEnd()
            "【$heading】\n$body"
        }
    }

    /**
     * 导出单个患者为干净标准的 Markdown（兼容 Obsidian / Typora / Notion）。
     * 自动按文书大类分组，仅输出已填写的非空正文（自动跳过空白块与参考提示）。
     */
    fun exportPatientToMarkdown(patient: PatientRecord): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val created = fmt.format(Date(patient.createdAtMs))
        val updated = fmt.format(Date(patient.updatedAtMs))
        val dept = ClinicalTemplateStore.findDepartment(patient.departmentId)
        val disease = ClinicalTemplateStore.findDisease(dept.id, patient.diseaseId)
        val nonEmptyBlocks = patient.blocks.filter { it.content.isNotBlank() }

        return buildString {
            appendLine("---")
            appendLine("title: \"${escapeYaml(patient.displayTitle)}\"")
            if (patient.bedNumber.isNotBlank()) {
                appendLine("bed: \"${escapeYaml(patient.bedNumber)}\"")
            }
            appendLine("code: \"${escapeYaml(patient.code)}\"")
            appendLine("department: \"${escapeYaml(dept.name)}\"")
            appendLine("disease: \"${escapeYaml(disease.name)}\"")
            if (patient.note.isNotBlank()) {
                appendLine("note: \"${escapeYaml(patient.note)}\"")
            }
            appendLine("created: $created")
            appendLine("updated: $updated")
            appendLine("tags:")
            appendLine("  - CareKey")
            appendLine("  - ${dept.name}/${disease.name.replace(" ", "")}")
            appendLine("---")
            appendLine()
            appendLine("# ${patient.displayTitle}")
            appendLine()
            val metaLine = buildList {
                add("**科室**：${dept.name}")
                add("**疾病谱**：${disease.name}")
                if (patient.note.isNotBlank()) add("**备注**：${patient.note}")
                add("**更新时间**：$updated")
            }.joinToString(" ｜ ")
            appendLine("> $metaLine")

            if (nonEmptyBlocks.isEmpty()) {
                appendLine()
                appendLine("_暂无已录入病历内容_")
            } else {
                appendPatientBodyMarkdown(this, patient)
            }
        }
    }

    /** 导出全部患者为单份干净标准 Markdown 汇总文件 */
    fun exportAllPatientsToMarkdown(patients: List<PatientRecord>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val exportedAt = fmt.format(Date())
        return buildString {
            appendLine("---")
            appendLine("title: \"CareKey 病例汇总\"")
            appendLine("exported: $exportedAt")
            appendLine("patient_count: ${patients.size}")
            appendLine("tags:")
            appendLine("  - CareKey")
            appendLine("  - 病例汇总")
            appendLine("---")
            appendLine()
            appendLine("# CareKey 病例汇总（共 ${patients.size} 位）")
            appendLine()
            appendLine("> 导出时间：$exportedAt")
            patients.forEachIndexed { idx, p ->
                val dept = ClinicalTemplateStore.findDepartment(p.departmentId)
                val dis = ClinicalTemplateStore.findDisease(dept.id, p.diseaseId)
                val nonEmpty = p.blocks.filter { it.content.isNotBlank() }
                appendLine()
                appendLine("---")
                appendLine()
                appendLine("# ${idx + 1}. ${p.displayTitle}")
                appendLine()
                val meta = buildList {
                    add("${dept.name} · ${dis.name}")
                    if (p.note.isNotBlank()) add(p.note)
                    add("更新于 ${fmt.format(Date(p.updatedAtMs))}")
                }.joinToString(" ｜ ")
                appendLine("> $meta")

                if (nonEmpty.isEmpty()) {
                    appendLine()
                    appendLine("_暂无已录入内容_")
                } else {
                    appendPatientBodyMarkdown(this, p)
                }
            }
        }
    }

    /** 按临床 6 阶段顺序输出标准 Markdown（其中「病程记录」自动按日期时间正序归档为 H3 次级时间轴 + H4 小分块） */
    private fun appendPatientBodyMarkdown(sb: StringBuilder, patient: PatientRecord) {
        RecordStage.entries.forEach { stage ->
            if (stage == RecordStage.COURSE) {
                val courseGroups = extractCourseGroups(patient, ascending = true)
                    .map { g -> g.copy(blocks = g.blocks.filter { it.content.isNotBlank() }) }
                    .filter { it.blocks.isNotEmpty() }
                if (courseGroups.isNotEmpty()) {
                    sb.appendLine()
                    sb.appendLine("## 病程记录")
                    courseGroups.forEach { group ->
                        sb.appendLine()
                        sb.appendLine("### ${group.dateText} · ${group.title}")
                        group.blocks.forEach { block ->
                            sb.appendLine()
                            sb.appendLine("#### ${block.title.ifBlank { "记录" }}")
                            sb.appendLine()
                            sb.appendLine(block.content.replace("\r\n", "\n").replace('\r', '\n').trim())
                        }
                    }
                }
            } else {
                val inStage = patient.blocks.filter { it.stage == stage && it.content.isNotBlank() }
                if (inStage.isNotEmpty()) {
                    val grouped = linkedMapOf<String, MutableList<PatientBlock>>()
                    inStage.forEach { b ->
                        val cat = b.docCategoryTitle.trim().ifEmpty { stage.label }
                        grouped.getOrPut(cat) { mutableListOf() }.add(b)
                    }
                    grouped.forEach { (catName, blocks) ->
                        sb.appendLine()
                        sb.appendLine("## $catName")
                        blocks.forEach { block ->
                            sb.appendLine()
                            sb.appendLine("### ${block.title.ifBlank { "未命名模块" }}")
                            sb.appendLine()
                            sb.appendLine(block.content.replace("\r\n", "\n").replace('\r', '\n').trim())
                        }
                    }
                }
            }
        }
    }

    fun suggestedMarkdownFileName(patient: PatientRecord?): String {
        val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        if (patient == null) return "CareKey_全部病例_$dateStr.md"
        val dis = ClinicalTemplateStore.findDisease(patient.departmentId, patient.diseaseId)
        val raw = "${patient.displayTitle}_${dis.name}"
        val clean = raw
            .replace(Regex("[\\\\/:*?\"<>|\\s·]+"), "_")
            .trim('_')
            .ifEmpty { "患者记录" }
            .take(40)
        return "${clean}_$dateStr.md"
    }

    private fun escapeYaml(raw: String): String =
        raw.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")

    private fun nextPatientAutoCode(existing: List<PatientRecord>): String {
        val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        for (ch in letters) {
            val candidate = "患者 $ch"
            if (existing.none { it.code == candidate }) return candidate
        }
        return "患者 ${existing.size + 1}"
    }

    private fun nextPatientAutoBed(existing: List<PatientRecord>): String {
        for (n in 1..99) {
            val candidate = String.format(Locale.US, "%02d床", n)
            if (existing.none { it.bedNumber == candidate }) return candidate
        }
        return "${existing.size + 1}床"
    }

    private fun createEmptyPatient(
        code: String,
        bedNumber: String,
        note: String,
        departmentId: String,
        diseaseId: String
    ): PatientRecord {
        val now = System.currentTimeMillis()
        return PatientRecord(
            id = UUID.randomUUID().toString(),
            code = code,
            bedNumber = bedNumber,
            note = note,
            departmentId = departmentId,
            diseaseId = diseaseId,
            blocks = emptyList(),
            createdAtMs = now,
            updatedAtMs = now
        )
    }

    private fun migrateLegacyDiseaseId(raw: String?): String = when (raw) {
        "acs" -> ClinicalTemplateCatalog.DISEASE_ACS_ID
        "hf" -> ClinicalTemplateCatalog.DISEASE_HF_ID
        "htn" -> ClinicalTemplateCatalog.DISEASE_HTN_ID
        "psvt" -> ClinicalTemplateCatalog.DISEASE_PSVT_ID
        "af" -> ClinicalTemplateCatalog.DISEASE_AF_ID
        "syncope" -> ClinicalTemplateCatalog.DISEASE_SYNCOPE_ID
        "athero" -> ClinicalTemplateCatalog.DISEASE_ATHERO_ID
        null, "" -> ClinicalTemplateCatalog.DISEASE_GENERAL_ID
        else -> raw
    }

    private fun migrateLegacyDeptId(raw: String?): String = when (raw) {
        null, "", "cardiology" -> ClinicalTemplateCatalog.DEPT_CARDIO_ID
        else -> raw
    }

    private fun loadFromDiskLocked(context: Context): List<PatientRecord> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return runCatching {
            val root = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until root.length()) {
                    val obj = root.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val code = obj.optString("code").ifBlank {
                        obj.optString("name").ifBlank { "患者 ${i + 1}" }
                    }
                    val bedNumber = obj.optString("bedNumber", "")
                    val note = obj.optString("note", "")
                    val rawDept = migrateLegacyDeptId(obj.optString("departmentId"))
                    val rawDisease = obj.optString("diseaseId").ifBlank {
                        migrateLegacyDiseaseId(obj.optString("diseaseProfileId"))
                    }
                    val dept = ClinicalTemplateStore.findDepartment(rawDept)
                    val dis = ClinicalTemplateStore.findDisease(dept.id, rawDisease)
                    val admissionRawCapture = obj.optString("admissionRawCapture", "")
                    val created = obj.optLong("created", System.currentTimeMillis())
                    val updated = obj.optLong("updated", created)

                    val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
                    val blocks = buildList {
                        for (j in 0 until blocksArr.length()) {
                            val b = blocksArr.optJSONObject(j) ?: continue
                            val bTitle = b.optString("title").ifBlank { "信息块" }
                            val bContent = b.optString("content", "")
                            // 升级清理旧版自动生成的空「随记」占位块（若用户已写过内容则完整保留）
                            if (bTitle == "随记" && bContent.isBlank() && obj.optInt("schema", 1) < 3) {
                                continue
                            }
                            val rawStage = b.optString("stage")
                            val bSectionKey = b.optString("sectionKey", "")
                            val bCatTitle = b.optString("docCategoryTitle", "")
                            val migratedStage = when {
                                rawStage == "comm_discharge" && (bTitle.contains("沟通") || bCatTitle.contains("沟通") || bSectionKey == SectionKeys.COMM) ->
                                    RecordStage.COMMUNICATION
                                rawStage == "admission" && (bTitle.contains("评估") || bCatTitle.contains("评估") || bSectionKey == SectionKeys.ADMISSION_ASSESS) ->
                                    RecordStage.ASSESSMENT
                                else -> RecordStage.fromId(rawStage)
                            }
                            add(
                                PatientBlock(
                                    id = b.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    title = bTitle,
                                    content = bContent,
                                    templateHint = b.optString("templateHint", ""),
                                    stage = migratedStage,
                                    docCategoryTitle = bCatTitle,
                                    sectionKey = bSectionKey,
                                    updatedAtMs = b.optLong("updated", updated),
                                    courseGroupId = b.optString("courseGroupId", ""),
                                    courseDate = b.optString("courseDate", ""),
                                    courseTitle = b.optString("courseTitle", "")
                                )
                            )
                        }
                    }
                    add(
                        PatientRecord(
                            id = id,
                            code = code,
                            bedNumber = bedNumber,
                            note = note,
                            departmentId = dept.id,
                            diseaseId = dis.id,
                            admissionRawCapture = admissionRawCapture,
                            blocks = blocks,
                            createdAtMs = created,
                            updatedAtMs = updated
                        )
                    )
                }
            }
        }.onFailure {
            Log.e(TAG, "Failed to load patient records", it)
        }.getOrDefault(emptyList())
    }

    private fun saveToDiskLocked(context: Context, list: List<PatientRecord>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { p ->
                val blocksArr = JSONArray()
                p.blocks.forEach { b ->
                    blocksArr.put(
                        JSONObject().apply {
                            put("id", b.id)
                            put("title", b.title)
                            put("content", b.content)
                            put("templateHint", b.templateHint)
                            put("stage", b.stage.id)
                            put("docCategoryTitle", b.docCategoryTitle)
                            put("sectionKey", b.sectionKey)
                            put("updated", b.updatedAtMs)
                            if (b.courseGroupId.isNotBlank()) put("courseGroupId", b.courseGroupId)
                            if (b.courseDate.isNotBlank()) put("courseDate", b.courseDate)
                            if (b.courseTitle.isNotBlank()) put("courseTitle", b.courseTitle)
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("schema", 5)
                        put("id", p.id)
                        put("code", p.code)
                        put("name", p.displayTitle)
                        put("bedNumber", p.bedNumber)
                        put("note", p.note)
                        put("departmentId", p.departmentId)
                        put("diseaseId", p.diseaseId)
                        if (p.admissionRawCapture.isNotBlank()) {
                            put("admissionRawCapture", p.admissionRawCapture)
                        }
                        put("created", p.createdAtMs)
                        put("updated", p.updatedAtMs)
                        put("blocks", blocksArr)
                    }
                )
            }
            val target = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(arr.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }.onFailure {
            Log.e(TAG, "Failed to save patient records", it)
        }
    }
}
