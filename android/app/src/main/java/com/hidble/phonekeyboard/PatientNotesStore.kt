package com.hidble.phonekeyboard

import android.content.Context
import android.util.Log
import androidx.core.util.AtomicFile
import com.hidble.phonekeyboard.clinical.AiContextFlags
import com.hidble.phonekeyboard.clinical.AiSceneModes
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
import java.io.FileNotFoundException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/** 编辑器规则提示条专用的轻量上下文就绪快照（不含大字符串，避免每敲一字重算全患者摘要） */
data class BlockEditorContextPresence(
    val hasAdmission: Boolean,
    val hasPrelimDx: Boolean,
    val hasFirstCourse: Boolean,
    val hasSameGroup: Boolean,
    val hasAllCourses: Boolean,
    val hasDischargeRecord: Boolean,
    val hasDischargeCourse: Boolean,
    val quickImportLabel: String?,
    val quickImportText: String
)

/** 点击「AI」按钮时才按需惰性构建的完整上下文载荷 */
data class BlockAiContextPayload(
    val admissionContext: String,
    val prelimDxContext: String,
    val firstCourseContext: String,
    val firstCourseDdxContext: String,
    val currentCourseFindings: String,
    val allCoursesContext: String,
    val recentCoursesContext: String,
    val dischargeRecordContext: String,
    val hasDischargeCourse: Boolean
)

/** 批量 AI 写回的增量撤销补丁：只回滚本次实际修改/新增的分块，绝不抹除后续手改的其他分块或新增病程 */
data class BatchUndoPatch(
    val patientId: String,
    val scopeTag: String,
    val previousContents: Map<String, String>,
    val previousTitles: Map<String, String> = emptyMap(),
    val addedBlockIds: Set<String> = emptySet()
)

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
    val courseTitle: String = "",
    val aiSceneMode: String = AiSceneModes.AUTO,
    val aiContextFlags: List<String> = emptyList()
)

/** 按日期归组的单次病历记录（统一服务病程 / 评估 / 沟通 / 其他 4 个多条记录栏目） */
data class CourseNoteGroup(
    val groupId: String,
    val dateText: String,
    val title: String,
    val blocks: List<PatientBlock>,
    val stage: RecordStage = RecordStage.COURSE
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
    private const val FILE_NAME = "airkey_patients_v1.json"
    private const val PREFS_NAME = "hidble_prefs"
    private const val KEY_ACTIVE_PATIENT_ID = "active_patient_id"
    private const val DEBOUNCE_SAVE_MS = 350L
    private const val MAX_CORRUPT_BACKUPS = 3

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
    private val ioScheduler = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "airkey-patients-io").apply { isDaemon = false }
    }
    private var pendingSaveFuture: ScheduledFuture<*>? = null
    private var pendingDirtySnapshot: List<PatientRecord>? = null
    private var writeGeneration: Long = 0L
    private var lastWrittenGeneration: Long = 0L
    @Volatile private var lastAppContext: Context? = null
    private var initialized = false
    private val _state = MutableStateFlow(PatientWorkspaceState())
    val state: StateFlow<PatientWorkspaceState> = _state.asStateFlow()
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    fun initialize(context: Context) {
        val app = context.applicationContext
        lastAppContext = app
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

    /** 立即把防抖队列中待写盘的数据通过单线程写盘队列同步落盘（在退出编辑器或 Activity onPause 时调用） */
    fun flushSync(context: Context? = null) {
        val app = context?.applicationContext ?: lastAppContext ?: return
        synchronized(lock) {
            pendingSaveFuture?.cancel(false)
            pendingSaveFuture = null
        }
        val barrier = ioScheduler.submit {
            drainPendingWriteOnIoThread(app)
        }
        runCatching {
            barrier.get(2_000L, TimeUnit.MILLISECONDS)
        }.onFailure {
            Log.w(TAG, "flushSync timed out or interrupted", it)
        }
    }

    private fun drainPendingWriteOnIoThread(app: Context) {
        val toWrite: Pair<Long, List<PatientRecord>>? = synchronized(lock) {
            val snap = pendingDirtySnapshot ?: return@synchronized null
            val gen = writeGeneration
            pendingDirtySnapshot = null
            pendingSaveFuture = null
            if (gen <= lastWrittenGeneration) null else (gen to snap)
        }
        if (toWrite != null) {
            val saved = saveToDiskAtomic(app, toWrite.second)
            synchronized(lock) {
                if (saved) {
                    if (toWrite.first > lastWrittenGeneration) {
                        lastWrittenGeneration = toWrite.first
                    }
                    if (_loadError.value?.startsWith("病历保存失败") == true) {
                        _loadError.value = null
                    }
                } else {
                    // 写盘失败时保留待落盘快照且绝不推进 lastWrittenGeneration，避免静默丢稿
                    if (pendingDirtySnapshot == null) {
                        pendingDirtySnapshot = toWrite.second
                    }
                    _loadError.value = "病历保存失败（可能是存储空间不足），请清理空间后及时导出备份"
                }
            }
        }
    }

    private fun scheduleDebouncedSaveLocked(app: Context, list: List<PatientRecord>) {
        lastAppContext = app
        pendingDirtySnapshot = list
        writeGeneration++
        pendingSaveFuture?.cancel(false)
        pendingSaveFuture = ioScheduler.schedule({
            drainPendingWriteOnIoThread(app)
        }, DEBOUNCE_SAVE_MS, TimeUnit.MILLISECONDS)
    }

    private fun saveImmediateAsyncLocked(app: Context, list: List<PatientRecord>) {
        lastAppContext = app
        pendingSaveFuture?.cancel(false)
        pendingSaveFuture = null
        pendingDirtySnapshot = list
        writeGeneration++
        ioScheduler.execute {
            drainPendingWriteOnIoThread(app)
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
        courseTitle: String = "",
        aiSceneMode: String = AiSceneModes.AUTO,
        aiContextFlags: List<String> = emptyList()
    ): PatientBlock {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val cleanTitle = title.trim().ifEmpty { "信息块" }
            val isDatedStage = stage.isDatedMultiRecord
            val resolvedGroupId = if (isDatedStage && courseGroupId.isBlank()) {
                "${groupPrefixForStage(stage)}_${UUID.randomUUID().toString().take(8)}"
            } else courseGroupId
            val resolvedDate = if (isDatedStage && courseDate.isBlank()) {
                currentCourseDateTimeString()
            } else courseDate
            val resolvedCourseTitle = if (isDatedStage && courseTitle.isBlank()) {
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
                courseTitle = resolvedCourseTitle,
                aiSceneMode = AiSceneModes.normalize(aiSceneMode),
                aiContextFlags = AiContextFlags.sanitize(aiContextFlags)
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
        val targetStage = templates.first().stage
        return if (targetStage.isDatedMultiRecord) {
            addDatedNoteGroup(
                context = context,
                patientId = patientId,
                stage = targetStage,
                recordDate = currentCourseDateTimeString(),
                recordTitle = docCategoryTitle.ifBlank { "${targetStage.recordNoun}记录" },
                templates = templates
            ).second
        } else {
            val app = context.applicationContext
            initialize(app)
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val existingPatient = _state.value.patients.firstOrNull { it.id == patientId }
                val firstCourseCaseSummary = if (targetStage == RecordStage.DISCHARGE) {
                    existingPatient?.let { findFirstCourseCaseSummary(it) }.orEmpty()
                } else ""
                val created = templates.map { tpl ->
                    val initialContent = when {
                        targetStage == RecordStage.DISCHARGE &&
                            (tpl.sectionKey == SectionKeys.DISCHARGE_ADMIT || tpl.title.contains("入院时情况")) &&
                            firstCourseCaseSummary.isNotBlank() -> firstCourseCaseSummary
                        tpl.prefillContent -> tpl.promptText
                        else -> ""
                    }
                    PatientBlock(
                        id = UUID.randomUUID().toString(),
                        title = tpl.title,
                        content = initialContent,
                        templateHint = tpl.promptText,
                        stage = tpl.stage,
                        docCategoryTitle = docCategoryTitle,
                        sectionKey = tpl.sectionKey,
                        updatedAtMs = now,
                        aiSceneMode = AiSceneModes.normalize(tpl.aiSceneMode),
                        aiContextFlags = AiContextFlags.sanitize(tpl.aiContextFlags)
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

    private fun groupPrefixForStage(stage: RecordStage): String = when (stage) {
        RecordStage.COURSE -> "crs"
        RecordStage.ASSESSMENT -> "ass"
        RecordStage.COMMUNICATION -> "com"
        RecordStage.OTHER -> "oth"
        else -> "grp"
    }

    private fun effectiveGroupKey(block: PatientBlock): String {
        if (block.courseGroupId.isNotBlank()) return block.courseGroupId
        return if (block.stage == RecordStage.COURSE) {
            "legacy_${block.docCategoryTitle.ifBlank { "病程记录" }}"
        } else {
            "legacy_${block.stage.id}_${block.id}"
        }
    }

    /** 生成标准可排序的病程日期时间字符串（yyyy-MM-dd HH:mm，固定 Locale.US 防非拉丁数字破坏排序） */
    fun currentCourseDateTimeString(daysOffset: Int = 0): String {
        val cal = Calendar.getInstance()
        if (daysOffset != 0) cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(cal.time)
    }

    /** 提取某患者指定多条记录栏目（病程 / 评估 / 沟通 / 其他）的按日期分组列表（100% 兼容旧版未分组记录） */
    fun extractDatedGroups(
        patient: PatientRecord,
        stage: RecordStage,
        ascending: Boolean = true
    ): List<CourseNoteGroup> {
        val stageBlocks = patient.blocks.filter { it.stage == stage }
        if (stageBlocks.isEmpty()) return emptyList()
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val grouped = linkedMapOf<String, MutableList<PatientBlock>>()
        stageBlocks.forEach { b ->
            grouped.getOrPut(effectiveGroupKey(b)) { mutableListOf() }.add(b)
        }
        val groups = grouped.map { (gid, blks) ->
            val first = blks.first()
            val dateText = first.courseDate.ifBlank { fmt.format(Date(first.updatedAtMs)) }
            val fallbackTitle = if (stage == RecordStage.COURSE) {
                first.docCategoryTitle.ifBlank { "病程记录" }
            } else {
                first.title.ifBlank { first.docCategoryTitle.ifBlank { "${stage.recordNoun}记录" } }
            }
            val title = first.courseTitle.ifBlank { fallbackTitle }
            CourseNoteGroup(groupId = gid, dateText = dateText, title = title, blocks = blks, stage = stage)
        }
        return if (ascending) groups.sortedBy { it.dateText } else groups.sortedByDescending { it.dateText }
    }

    /** 提取某患者全部按日期分组排序的病程记录（自动兼容旧版未分组的病程块） */
    fun extractCourseGroups(patient: PatientRecord, ascending: Boolean = true): List<CourseNoteGroup> =
        extractDatedGroups(patient, RecordStage.COURSE, ascending)

    /** 按临床顺位，智能推荐某多条记录栏目下一次要添加的类型预设 */
    fun nextSuggestedPresetForStage(
        patient: PatientRecord,
        disease: com.hidble.phonekeyboard.clinical.DiseaseNode,
        stage: RecordStage
    ): ClinicalTemplateCatalog.CourseTypePreset {
        val presets = ClinicalTemplateCatalog.presetsForStage(disease, stage)
        if (presets.isEmpty()) {
            return ClinicalTemplateCatalog.CourseTypePreset("default", "${stage.recordNoun}记录", "", "default")
        }
        val titles = extractDatedGroups(patient, stage).map { it.title }
        return when (stage) {
            RecordStage.COURSE -> nextSuggestedCoursePreset(patient)
            RecordStage.ASSESSMENT -> when {
                titles.none { it.contains("入院") } -> presets.firstOrNull { it.title.contains("入院") } ?: presets.first()
                titles.none { it.contains("出院") } -> presets.firstOrNull { it.title.contains("出院") } ?: presets.first()
                else -> presets.firstOrNull { it.title.contains("病情变化") } ?: presets.first()
            }
            RecordStage.COMMUNICATION -> when {
                titles.isEmpty() -> presets.first()
                else -> presets.getOrNull(1) ?: presets.first()
            }
            else -> presets.first()
        }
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

    /** 更新某患者的「入院病史统一语音采集框」草稿内容（350ms IO 防抖落盘，不阻塞主线程） */
    fun updateAdmissionRawCapture(context: Context, patientId: String, rawText: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val target = _state.value.patients.firstOrNull { it.id == patientId } ?: return
            if (target.admissionRawCapture == rawText) return
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(admissionRawCapture = rawText, updatedAtMs = now) else p
            }
            _state.value = _state.value.copy(patients = nextList)
            scheduleDebouncedSaveLocked(app, nextList)
        }
    }

    /** 汇总当前患者的入院记录信息（优先取已录入的入院各块；若尚未拆块则回退读取统一语音采集大框） */
    fun buildAdmissionContextSummary(patient: PatientRecord): String =
        buildCompactAdmissionContextSummary(patient, includePrelimDx = true)

    /**
     * 精简版入院记录摘要（面向 AI 省 token 且不丢阳性事实）：
     * - 纯阴性常规模板的个人史/婚育史/家族史自动压缩为 1 行，保留所有含阳性/数字/特异性记录的段落；
     * - 可通过 includePrelimDx = false 避免与独立传入的「初步诊断」重复。
     */
    fun buildCompactAdmissionContextSummary(
        patient: PatientRecord,
        includePrelimDx: Boolean = true
    ): String {
        val parts = mutableListOf<String>()
        if (patient.note.isNotBlank()) {
            parts += "【患者备注/概况】\n${patient.note.trim()}"
        }
        val admBlocks = patient.blocks.filter { it.stage == RecordStage.ADMISSION && it.content.isNotBlank() }
        if (admBlocks.isNotEmpty()) {
            val omittedRoutineNegatives = mutableListOf<String>()
            admBlocks.forEach { b ->
                val text = b.content.trim()
                val isPrelim = b.sectionKey == SectionKeys.PRELIM_DX ||
                    b.title == "初步诊断" ||
                    b.title.contains("初步诊断") ||
                    b.title.contains("入院诊断")
                if (!includePrelimDx && isPrelim) return@forEach
                if (isPureRoutineNegativeHistory(b.sectionKey, text)) {
                    omittedRoutineNegatives += b.title.ifBlank { b.sectionKey }
                } else {
                    parts += "【${b.title.ifBlank { "入院记录" }}】\n$text"
                }
            }
            if (omittedRoutineNegatives.isNotEmpty()) {
                parts += "【${omittedRoutineNegatives.joinToString("/")}】无特殊阳性史。"
            }
        } else if (patient.admissionRawCapture.isNotBlank()) {
            parts += "【入院采集原始记录】\n${patient.admissionRawCapture.trim()}"
        }
        return parts.joinToString("\n\n")
    }

    /** 极保守判断某条个人/婚育/家族史是否为纯常规阴性模板（凡含任何阳性线索或数值一律原样保留） */
    private fun isPureRoutineNegativeHistory(sectionKey: String, text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 160) return false
        return when (sectionKey) {
            SectionKeys.PERSONAL_HISTORY -> {
                val hasNoSmokeDrink = clean.contains("否认吸烟") && clean.contains("否认饮酒")
                val hasPositiveClue = clean.contains("戒烟") || clean.contains("支") ||
                    clean.contains("两") || clean.contains("ml", ignoreCase = true) ||
                    clean.contains("职业") || clean.any { it.isDigit() }
                hasNoSmokeDrink && !hasPositiveClue
            }
            SectionKeys.MARRIAGE_HISTORY -> {
                val isRoutine = clean.contains("配偶及子女均体健") || clean.contains("未婚未育")
                val hasDetail = clean.any { it.isDigit() } || clean.contains("痛经") ||
                    clean.contains("流产") || clean.contains("绝经") || clean.contains("异常")
                isRoutine && !hasDetail
            }
            SectionKeys.FAMILY_HISTORY -> {
                val strippedAgeNote = clean
                    .replace("男<55岁", "")
                    .replace("女<65岁", "")
                    .replace("男＜55岁", "")
                    .replace("女＜65岁", "")
                val hasDenial = strippedAgeNote.contains("否认") && strippedAgeNote.contains("遗传")
                val hasPositiveClue = strippedAgeNote.any { it.isDigit() } ||
                    strippedAgeNote.contains("已故") || strippedAgeNote.contains("死于") ||
                    strippedAgeNote.contains("病逝") || strippedAgeNote.contains("有高血压") ||
                    strippedAgeNote.contains("有糖尿病") || strippedAgeNote.contains("有冠心病")
                hasDenial && !hasPositiveClue
            }
            else -> false
        }
    }

    /** 读取入院记录中已确认的「初步诊断 / 入院诊断」正文（用于与首次病程保持一致） */
    fun findAdmissionPrelimDx(patient: PatientRecord): String =
        patient.blocks.firstOrNull { b ->
            b.stage == RecordStage.ADMISSION &&
                b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.PRELIM_DX ||
                    b.title == "初步诊断" ||
                    b.title.contains("初步诊断") ||
                    b.title.contains("入院诊断"))
        }?.content?.trim().orEmpty()

    /** 查找患者的首次病程分组（按日期正序取最早的首次病程卡片） */
    fun findFirstCourseGroup(patient: PatientRecord): CourseNoteGroup? {
        val groups = extractCourseGroups(patient, ascending = true)
        return groups.firstOrNull { g ->
            g.title.contains("首次病程") ||
                g.blocks.any { it.sectionKey == SectionKeys.CASE_SUMMARY || it.sectionKey == SectionKeys.DX_BASIS }
        }
    }

    /**
     * 获取当前应作为锚点的「初步诊断」：
     * 优先取指定病程组（或首次病程）中医生已确认/修改的「初步诊断」，若为空则回退读取入院记录「初步诊断」。
     */
    fun findFirstCoursePrelimDx(patient: PatientRecord, preferGroupId: String = ""): String {
        val groups = extractCourseGroups(patient, ascending = true)
        val preferred = if (preferGroupId.isNotBlank()) {
            groups.firstOrNull { it.groupId == preferGroupId }
        } else null
        val candidateGroups = listOfNotNull(preferred, findFirstCourseGroup(patient)).distinctBy { it.groupId }
        for (grp in candidateGroups) {
            val hit = grp.blocks.firstOrNull { b ->
                b.content.isNotBlank() &&
                    (b.sectionKey == SectionKeys.PRELIM_DX || b.title == "初步诊断")
            }?.content?.trim().orEmpty()
            if (hit.isNotEmpty()) return hit
        }
        return findAdmissionPrelimDx(patient)
    }

    /** 汇总首次病程的「初步诊断 + 诊断依据」，供主治/主任查房「病情分析与诊断依据」一键导入后微调 */
    fun buildFirstCourseAnalysisImportText(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient)
        val prelimDx = findFirstCoursePrelimDx(patient)
        val dxBasis = first?.blocks?.firstOrNull { b ->
            b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.DX_BASIS || b.title.contains("诊断依据"))
        }?.content?.trim().orEmpty()
        val parts = mutableListOf<String>()
        if (prelimDx.isNotEmpty()) {
            parts += "初步诊断：\n$prelimDx"
        }
        if (dxBasis.isNotEmpty()) {
            parts += "诊断依据：\n$dxBasis"
        }
        return parts.joinToString("\n\n")
    }

    /** 读取首次病程「病例特点」正文，供「出院 · 入院时情况」自动预填与一键同步 */
    fun findFirstCourseCaseSummary(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient) ?: return ""
        return first.blocks.firstOrNull { b ->
            b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.CASE_SUMMARY || b.title.contains("病例特点"))
        }?.content?.trim().orEmpty()
    }

    private fun isUneditedPlaceholderDraft(block: PatientBlock): Boolean {
        val content = block.content.trim()
        val hint = block.templateHint.trim()
        if (content.isEmpty() || hint.isEmpty()) return false
        return content == hint && (
            content.contains("___") ||
                content.contains("【医师姓名】") ||
                content.contains("【请按出院处方")
            )
    }

    private fun isDdxBlock(block: PatientBlock): Boolean =
        block.sectionKey == SectionKeys.DDX ||
            block.sectionKey == SectionKeys.ROUND_DDX ||
            block.title.contains("鉴别诊断")

    private fun isDxBasisBlock(block: PatientBlock): Boolean =
        block.sectionKey == SectionKeys.DX_BASIS ||
            (block.sectionKey != SectionKeys.ROUND_ANALYSIS &&
                block.title.contains("诊断依据") &&
                !block.title.contains("病情分析"))

    /**
     * 汇总患者住院期间精简病程时间轴（首程 + 历次查房 + 日常病程），供出院诊疗经过、出院评估与出院沟通 AI 使用：
     * - 自动剔除鉴别诊断、首程冗长诊断依据及未修改的空白占位模板，显著节省输入 token 并减少 AI 跑题。
     */
    fun buildAllCoursesTimelineSummary(patient: PatientRecord): String {
        val groups = extractCourseGroups(patient, ascending = true)
        val firstGroupId = findFirstCourseGroup(patient)?.groupId
        val parts = mutableListOf<String>()
        groups.forEach { grp ->
            val isFirst = grp.groupId == firstGroupId
            val filled = grp.blocks.filter { b ->
                b.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(b) &&
                    !isDdxBlock(b) &&
                    !(isFirst && isDxBasisBlock(b))
            }
            if (filled.isNotEmpty()) {
                val entry = buildString {
                    appendLine("【${grp.dateText} · ${grp.title}】")
                    filled.forEach { b ->
                        appendLine("- ${b.title}：${b.content.trim()}")
                    }
                }.trimEnd()
                parts += entry
            }
        }
        return parts.joinToString("\n\n")
    }

    /** 提取最近若干次非首程查房/日常病程进展（供病程中结果回报、病情变化沟通与评估使用，避免送入全住院冗余记录） */
    fun buildRecentCoursesSummary(patient: PatientRecord, maxCount: Int = 2): String {
        val groups = extractCourseGroups(patient, ascending = true)
        val firstGroupId = findFirstCourseGroup(patient)?.groupId
        val recent = groups
            .filter { it.groupId != firstGroupId }
            .mapNotNull { grp ->
                val filled = grp.blocks.filter { b ->
                    b.content.isNotBlank() &&
                        !isUneditedPlaceholderDraft(b) &&
                        !isDdxBlock(b)
                }
                if (filled.isEmpty()) null
                else buildString {
                    appendLine("【${grp.dateText} · ${grp.title}】")
                    filled.forEach { b ->
                        appendLine("- ${b.title}：${b.content.trim()}")
                    }
                }.trimEnd()
            }
            .takeLast(maxCount.coerceAtLeast(1))
        return recent.joinToString("\n\n")
    }

    /** 判断患者是否已填写「出院 · 诊疗经过」（用于出院评估/出院沟通去重，避免重复送入全病程与入院全文） */
    fun hasFilledDischargeCourse(patient: PatientRecord): Boolean =
        patient.blocks.any { b ->
            b.stage == RecordStage.DISCHARGE &&
                (b.sectionKey == SectionKeys.DISCHARGE_COURSE || b.title.contains("诊疗经过")) &&
                b.content.isNotBlank() &&
                !isUneditedPlaceholderDraft(b)
        }

    /** 汇总患者已录入的「出院记录」核心分块（跳过宣教块、未编辑占位草稿与当前块），供出院评估、沟通与诊疗经过 AI 参照 */
    fun buildDischargeRecordSummary(patient: PatientRecord, excludeBlockId: String = ""): String {
        val parts = mutableListOf<String>()
        patient.blocks
            .filter {
                it.stage == RecordStage.DISCHARGE &&
                    it.id != excludeBlockId &&
                    it.sectionKey != SectionKeys.HEALTH_EDU &&
                    it.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(it)
            }
            .forEach { b ->
                parts += "【${b.title}】\n${b.content.trim()}"
            }
        return parts.joinToString("\n\n")
    }

    /** 读取首次病程「鉴别诊断」正文，供主治/主任查房「鉴别诊断」一键导入或 AI 递进缩小范围 */
    fun findFirstCourseDdxImportText(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient) ?: return ""
        return first.blocks.firstOrNull { b ->
            b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.DDX || b.title.contains("鉴别诊断"))
        }?.content?.trim().orEmpty()
    }

    /** 判断首次病程是否已包含实质性患者内容（病例特点 / 诊断依据 / 初步诊断，或已被医生修改过的诊疗计划） */
    fun hasSubstantiveFirstCourse(patient: PatientRecord): Boolean {
        val first = findFirstCourseGroup(patient) ?: return false
        return first.blocks.any { b ->
            if (b.content.isBlank() || isUneditedPlaceholderDraft(b)) return@any false
            val isUneditedDefaultPlan = b.sectionKey == SectionKeys.PLAN &&
                b.templateHint.isNotBlank() &&
                b.content.trim() == b.templateHint.trim()
            !isUneditedDefaultPlan
        }
    }

    /**
     * 汇总患者「首次病程记录」精简基线资料（保留病例特点、初步诊断与诊疗计划，剔除鉴别诊断与重复诊断依据；
     * 若首程尚未填写「病例特点」，自动补入入院精简摘要兜底，防止仅含默认预填诊疗计划时丢失病史）。
     */
    fun buildFirstCourseContextSummary(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient)
        val parts = mutableListOf<String>()
        if (patient.note.isNotBlank()) {
            parts += "【患者备注/概况】\n${patient.note.trim()}"
        }
        if (first != null && hasSubstantiveFirstCourse(patient)) {
            val nonBlank = first.blocks.filter { it.content.isNotBlank() && !isUneditedPlaceholderDraft(it) }
            val hasCaseSummary = nonBlank.any {
                it.sectionKey == SectionKeys.CASE_SUMMARY || it.title.contains("病例特点")
            }
            val hasFirstPrelimDx = nonBlank.any {
                it.sectionKey == SectionKeys.PRELIM_DX || it.title == "初步诊断"
            }
            if (!hasCaseSummary) {
                val admFallback = buildCompactAdmissionContextSummary(patient, includePrelimDx = !hasFirstPrelimDx)
                if (admFallback.isNotBlank()) {
                    parts += admFallback
                }
            }
            val core = nonBlank.filter { b -> !isDdxBlock(b) && !isDxBasisBlock(b) }
            val chosen = if (core.isNotEmpty()) core else nonBlank.filterNot { isDdxBlock(it) }
            chosen.forEach { b ->
                parts += "【首次病程 · ${b.title}】\n${b.content.trim()}"
            }
            if (parts.isNotEmpty()) {
                return parts.joinToString("\n\n")
            }
        }
        return buildCompactAdmissionContextSummary(patient, includePrelimDx = true)
    }

    /**
     * 查房「鉴别诊断」专用基线（首程病例特点 + 首程原鉴别诊断，无首程病例特点时回退精简入院摘要），
     * 让 AI 基于原鉴别清单与今日新辅检完成规范的「递进缩小范围」而非重起炉灶。
     */
    fun buildFirstCourseDdxBaselineSummary(patient: PatientRecord): String {
        val parts = mutableListOf<String>()
        if (patient.note.isNotBlank()) {
            parts += "【患者备注/概况】\n${patient.note.trim()}"
        }
        val caseSummary = findFirstCourseCaseSummary(patient)
        if (caseSummary.isNotBlank()) {
            parts += "【首次病程 · 病例特点】\n$caseSummary"
        } else {
            val adm = buildCompactAdmissionContextSummary(patient, includePrelimDx = false)
            if (adm.isNotBlank()) parts += adm
        }
        val origDdx = findFirstCourseDdxImportText(patient)
        if (origDdx.isNotBlank()) {
            parts += "【首次病程 · 原鉴别诊断（供递进更新，严禁照搬）】\n$origDdx"
        }
        return parts.joinToString("\n\n")
    }

    /** 轻量计算编辑器规则提示条所需的上下文就绪标志与快捷导入文本，避免逐字输入时反复构建整份病历大字符串 */
    fun computeBlockEditorContextPresence(
        patient: PatientRecord,
        block: PatientBlock
    ): BlockEditorContextPresence {
        val prelimDx = findFirstCoursePrelimDx(patient, block.courseGroupId)
        val hasPrelimDx = prelimDx.isNotBlank()
        val omitAdmPrelimDx = hasPrelimDx && block.sectionKey in setOf(
            SectionKeys.DX_BASIS,
            SectionKeys.DDX,
            SectionKeys.ROUND_DDX
        )
        val hasAdmission = patient.note.isNotBlank() ||
            patient.admissionRawCapture.isNotBlank() ||
            patient.blocks.any { b ->
                if (b.stage != RecordStage.ADMISSION || b.content.isBlank()) return@any false
                if (!omitAdmPrelimDx) return@any true
                !(b.sectionKey == SectionKeys.PRELIM_DX ||
                    b.title == "初步诊断" ||
                    b.title.contains("初步诊断") ||
                    b.title.contains("入院诊断"))
            }
        val firstGroupId = findFirstCourseGroup(patient)?.groupId
        val hasFirstCourse = hasSubstantiveFirstCourse(patient)
        val hasSameGroup = block.stage.isDatedMultiRecord &&
            block.courseGroupId.isNotBlank() &&
            patient.blocks.any { b ->
                b.stage == block.stage &&
                    b.id != block.id &&
                    effectiveGroupKey(b) == block.courseGroupId &&
                    b.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(b)
            }
        val hasAllCourses = patient.blocks.any { b ->
            b.stage == RecordStage.COURSE &&
                b.content.isNotBlank() &&
                !isUneditedPlaceholderDraft(b) &&
                !isDdxBlock(b) &&
                !(firstGroupId != null && effectiveGroupKey(b) == firstGroupId && isDxBasisBlock(b))
        }
        val hasDischargeRecord = patient.blocks.any { b ->
            b.stage == RecordStage.DISCHARGE &&
                b.id != block.id &&
                b.sectionKey != SectionKeys.HEALTH_EDU &&
                b.content.isNotBlank() &&
                !isUneditedPlaceholderDraft(b)
        }
        val hasDischargeCourse = hasFilledDischargeCourse(patient)
        val (quickImportLabel, quickImportText) = when {
            block.stage == RecordStage.COURSE &&
                (block.sectionKey == SectionKeys.PRELIM_DX || block.title == "初步诊断") ->
                "同步入院初步诊断" to findAdmissionPrelimDx(patient)
            block.sectionKey == SectionKeys.ROUND_ANALYSIS ||
                (block.stage == RecordStage.COURSE && block.title.contains("病情分析") && block.title.contains("依据")) ->
                "从首程导入诊断与依据" to buildFirstCourseAnalysisImportText(patient)
            block.sectionKey == SectionKeys.ROUND_DDX ||
                (block.stage == RecordStage.COURSE && block.title.contains("鉴别诊断") && !block.courseTitle.contains("首次病程")) ->
                "从首程导入鉴别诊断" to findFirstCourseDdxImportText(patient)
            block.sectionKey == SectionKeys.DISCHARGE_ADMIT ||
                (block.stage == RecordStage.DISCHARGE && block.title.contains("入院时情况")) ->
                "从首程导入病例特点" to findFirstCourseCaseSummary(patient)
            else -> null to ""
        }
        return BlockEditorContextPresence(
            hasAdmission = hasAdmission,
            hasPrelimDx = hasPrelimDx,
            hasFirstCourse = hasFirstCourse,
            hasSameGroup = hasSameGroup,
            hasAllCourses = hasAllCourses,
            hasDischargeRecord = hasDischargeRecord,
            hasDischargeCourse = hasDischargeCourse,
            quickImportLabel = quickImportLabel,
            quickImportText = quickImportText
        )
    }

    /** 仅在点击「AI」按钮时按需惰性构建完整上下文文本载荷 */
    fun buildBlockAiContextPayload(
        patient: PatientRecord,
        block: PatientBlock
    ): BlockAiContextPayload {
        val prelimDxContext = findFirstCoursePrelimDx(patient, block.courseGroupId)
        val omitAdmPrelimDx = prelimDxContext.isNotBlank() && block.sectionKey in setOf(
            SectionKeys.DX_BASIS,
            SectionKeys.DDX,
            SectionKeys.ROUND_DDX
        )
        val admContextSummary = buildCompactAdmissionContextSummary(
            patient = patient,
            includePrelimDx = !omitAdmPrelimDx
        )
        val hasRealFirstCourse = hasSubstantiveFirstCourse(patient)
        val firstCourseContext = if (hasRealFirstCourse) buildFirstCourseContextSummary(patient) else ""
        val firstCourseDdxContext = if (hasRealFirstCourse) buildFirstCourseDdxBaselineSummary(patient) else ""
        val currentCourseFindings = if (block.stage.isDatedMultiRecord) {
            buildCurrentCourseFindingsSummary(
                patient = patient,
                courseGroupId = block.courseGroupId,
                excludeBlockId = block.id,
                stage = block.stage
            )
        } else ""
        val allCoursesSummary = buildAllCoursesTimelineSummary(patient)
        val recentCoursesSummary = buildRecentCoursesSummary(patient)
        val dischargeRecordSummary = buildDischargeRecordSummary(
            patient = patient,
            excludeBlockId = block.id
        )
        val hasDischargeCourse = hasFilledDischargeCourse(patient)
        return BlockAiContextPayload(
            admissionContext = admContextSummary,
            prelimDxContext = prelimDxContext,
            firstCourseContext = firstCourseContext,
            firstCourseDdxContext = firstCourseDdxContext,
            currentCourseFindings = currentCourseFindings,
            allCoursesContext = allCoursesSummary,
            recentCoursesContext = recentCoursesSummary,
            dischargeRecordContext = dischargeRecordSummary,
            hasDischargeCourse = hasDischargeCourse
        )
    }

    /** 提取当前单次病程/评估/沟通/其他记录中已录入的同组其他模块（跳过未编辑空白占位草稿），供 AI 结合参考 */
    fun buildCurrentCourseFindingsSummary(
        patient: PatientRecord,
        courseGroupId: String,
        excludeBlockId: String = "",
        stage: RecordStage = RecordStage.COURSE
    ): String {
        if (courseGroupId.isBlank()) return ""
        val group = extractDatedGroups(patient, stage, ascending = true)
            .firstOrNull { it.groupId == courseGroupId } ?: return ""
        val parts = mutableListOf<String>()
        group.blocks.forEach { b ->
            if (b.id != excludeBlockId && b.content.isNotBlank() && !isUneditedPlaceholderDraft(b)) {
                parts += "【本次${group.title} · ${b.title}】\n${b.content.trim()}"
            }
        }
        return parts.joinToString("\n\n")
    }

    /**
     * 将 AI 从入院统一语音采集框拆解出的结果批量填入入院各独立分块：
     * - 若患者尚未创建对应入院模板块，自动补建；
     * - 返回 (增量撤销补丁 BatchUndoPatch, 实际更新的块数)，撤回时绝不抹掉后续手改的其他块或新病程。
     */
    fun applyParsedAdmissionBlocks(
        context: Context,
        patientId: String,
        templates: List<BlockTemplateNode>,
        parsedByKeyOrTitle: Map<String, String>,
        overwriteExisting: Boolean
    ): Pair<BatchUndoPatch?, Int> {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val patient = _state.value.patients.firstOrNull { it.id == patientId } ?: return null to 0
            val mutableBlocks = patient.blocks.toMutableList()
            val prevContents = linkedMapOf<String, String>()
            val addedIds = linkedSetOf<String>()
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
                        prevContents[cur.id] = cur.content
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
                    val newId = UUID.randomUUID().toString()
                    addedIds += newId
                    mutableBlocks.add(
                        PatientBlock(
                            id = newId,
                            title = tpl.title,
                            content = parsedText,
                            templateHint = tpl.promptText,
                            stage = RecordStage.ADMISSION,
                            docCategoryTitle = "入院记录",
                            sectionKey = tpl.sectionKey,
                            aiSceneMode = tpl.aiSceneMode,
                            aiContextFlags = tpl.aiContextFlags,
                            updatedAtMs = now
                        )
                    )
                    if (parsedText.isNotEmpty()) updatedCount++
                }
            }

            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(blocks = mutableBlocks, updatedAtMs = now) else p
            }
            _state.value = _state.value.copy(patients = nextList)
            saveImmediateAsyncLocked(app, nextList)
            val patch = if (prevContents.isNotEmpty() || addedIds.isNotEmpty()) {
                BatchUndoPatch(
                    patientId = patientId,
                    scopeTag = "admission",
                    previousContents = prevContents,
                    addedBlockIds = addedIds
                )
            } else null
            return patch to updatedCount
        }
    }

    /**
     * 将 AI 依据入院记录生成的「病例特点 / 初步诊断 / 诊断依据」写入指定首次病程卡片：
     * - 自动兼容旧版 4 块首次病程（缺独立「初步诊断」块时自动在「诊断依据」前插入并规范标题）；
     * - 绝不改动「诊疗计划」与「鉴别诊断」；
     * - 返回 (增量撤销补丁 BatchUndoPatch, 实际更新块数)。
     */
    fun applyGeneratedFirstCourseBlocks(
        context: Context,
        patientId: String,
        courseGroupId: String,
        generatedByKeyOrTitle: Map<String, String>,
        overwriteExisting: Boolean
    ): Pair<BatchUndoPatch?, Int> {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val patient = _state.value.patients.firstOrNull { it.id == patientId } ?: return null to 0
            val mutableBlocks = patient.blocks.toMutableList()
            val prevContents = linkedMapOf<String, String>()
            val prevTitles = linkedMapOf<String, String>()
            val addedIds = linkedSetOf<String>()
            val now = System.currentTimeMillis()
            var updatedCount = 0

            fun belongsToGroup(b: PatientBlock): Boolean {
                val effectiveKey = b.courseGroupId.ifBlank { "legacy_${b.docCategoryTitle.ifBlank { "病程记录" }}" }
                return b.stage == RecordStage.COURSE && effectiveKey == courseGroupId
            }

            val groupSample = mutableBlocks.firstOrNull { belongsToGroup(it) } ?: return null to 0
            val prelimText = (generatedByKeyOrTitle[SectionKeys.PRELIM_DX] ?: generatedByKeyOrTitle["初步诊断"]).orEmpty().trim()
            if (prelimText.isNotEmpty() &&
                mutableBlocks.none { belongsToGroup(it) && (it.sectionKey == SectionKeys.PRELIM_DX || it.title == "初步诊断") }
            ) {
                val dxIdx = mutableBlocks.indexOfFirst {
                    belongsToGroup(it) && (it.sectionKey == SectionKeys.DX_BASIS || it.title.contains("诊断依据"))
                }
                val newPrelimId = UUID.randomUUID().toString()
                addedIds += newPrelimId
                val newPrelim = PatientBlock(
                    id = newPrelimId,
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
                        prevTitles[oldDx.id] = oldDx.title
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
                    if (b.content != text) {
                        if (b.id !in addedIds && b.id !in prevContents) {
                            prevContents[b.id] = b.content
                        }
                        mutableBlocks[i] = b.copy(content = text, updatedAtMs = now)
                        updatedCount++
                    }
                }
            }

            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(blocks = mutableBlocks, updatedAtMs = now) else p
            }
            _state.value = _state.value.copy(patients = nextList)
            saveImmediateAsyncLocked(app, nextList)
            val patch = if (prevContents.isNotEmpty() || addedIds.isNotEmpty() || prevTitles.isNotEmpty()) {
                BatchUndoPatch(
                    patientId = patientId,
                    scopeTag = courseGroupId,
                    previousContents = prevContents,
                    previousTitles = prevTitles,
                    addedBlockIds = addedIds
                )
            } else null
            return patch to updatedCount
        }
    }

    /** 增量撤销批量 AI 写入：仅还原本次修改过的分块正文与标题、移除本次新创建的分块，完整保留医生后续编辑/新增的所有病历 */
    fun applyBatchUndoPatch(context: Context, patch: BatchUndoPatch) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patch.patientId) p
                else {
                    val restored = p.blocks
                        .filterNot { it.id in patch.addedBlockIds }
                        .map { b ->
                            val oldContent = patch.previousContents[b.id]
                            val oldTitle = patch.previousTitles[b.id]
                            if (oldContent != null || oldTitle != null) {
                                b.copy(
                                    title = oldTitle ?: b.title,
                                    content = oldContent ?: b.content,
                                    updatedAtMs = now
                                )
                            } else b
                        }
                    p.copy(blocks = restored, updatedAtMs = now)
                }
            }
            _state.value = _state.value.copy(patients = nextList)
            saveImmediateAsyncLocked(app, nextList)
        }
    }

    /** 创建按日期归档的一次病程记录（包含多个模板分块 + 可选自定义小分块，均为空时建 1 个空白块） */
    /** 新增一次按日期归档的病程记录（便捷委托） */
    fun addCourseNote(
        context: Context,
        patientId: String,
        courseDate: String,
        courseTitle: String,
        templates: List<BlockTemplateNode>,
        customTitles: List<String> = emptyList()
    ): Pair<String, List<PatientBlock>> = addDatedNoteGroup(
        context = context,
        patientId = patientId,
        stage = RecordStage.COURSE,
        recordDate = courseDate,
        recordTitle = courseTitle,
        templates = templates,
        customTitles = customTitles
    )

    /** 新增一次按日期归档的多条临床记录（通用支持：病程 / 评估 / 沟通 / 其他） */
    fun addDatedNoteGroup(
        context: Context,
        patientId: String,
        stage: RecordStage,
        recordDate: String,
        recordTitle: String,
        templates: List<BlockTemplateNode>,
        customTitles: List<String> = emptyList()
    ): Pair<String, List<PatientBlock>> {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val groupId = "${groupPrefixForStage(stage)}_${UUID.randomUUID().toString().take(8)}"
            val cleanDate = recordDate.trim().ifEmpty { currentCourseDateTimeString() }
            val cleanTitle = recordTitle.trim().ifEmpty { "${stage.recordNoun}记录" }
            val cleanCustom = customTitles.map { it.trim() }.filter { it.isNotEmpty() }
            val existingPatient = _state.value.patients.firstOrNull { it.id == patientId }
            val admissionPrelimDx = if (stage == RecordStage.COURSE) {
                existingPatient?.let { findAdmissionPrelimDx(it) }.orEmpty()
            } else ""
            val templateCreated = templates.map { tpl ->
                val initialContent = when {
                    stage == RecordStage.COURSE && tpl.sectionKey == SectionKeys.PRELIM_DX && admissionPrelimDx.isNotBlank() ->
                        admissionPrelimDx
                    tpl.prefillContent -> tpl.promptText
                    else -> ""
                }
                PatientBlock(
                    id = UUID.randomUUID().toString(),
                    title = tpl.title,
                    content = initialContent,
                    templateHint = tpl.promptText,
                    stage = stage,
                    docCategoryTitle = cleanTitle,
                    sectionKey = tpl.sectionKey,
                    updatedAtMs = now,
                    courseGroupId = groupId,
                    courseDate = cleanDate,
                    courseTitle = cleanTitle,
                    aiSceneMode = AiSceneModes.normalize(tpl.aiSceneMode),
                    aiContextFlags = AiContextFlags.sanitize(tpl.aiContextFlags)
                )
            }
            val customCreated = cleanCustom.map { ct ->
                PatientBlock(
                    id = UUID.randomUUID().toString(),
                    title = ct,
                    content = "",
                    templateHint = "",
                    stage = stage,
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
                        stage = stage,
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

    /** 修改某次按日期记录（病程 / 评估 / 沟通 / 其他）的日期时间与名称（自动兼容旧版未分组记录并赋予真实 groupId） */
    fun updateCourseMeta(
        context: Context,
        patientId: String,
        courseGroupId: String,
        newDate: String,
        newTitle: String,
        stage: RecordStage = RecordStage.COURSE
    ) {
        val cleanDate = newDate.trim().ifEmpty { currentCourseDateTimeString() }
        val cleanTitle = newTitle.trim().ifEmpty { "${stage.recordNoun}记录" }
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val assignedGroupId = if (courseGroupId.startsWith("legacy_")) {
                "${groupPrefixForStage(stage)}_${UUID.randomUUID().toString().take(8)}"
            } else courseGroupId
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) p
                else {
                    val nextBlocks = p.blocks.map { b ->
                        if (b.stage.isDatedMultiRecord && effectiveGroupKey(b) == courseGroupId) {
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

    /** 删除整次按日期归档记录（病程 / 评估 / 沟通 / 其他） */
    fun deleteCourseGroup(context: Context, patientId: String, courseGroupId: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) p
                else {
                    val remaining = p.blocks.filterNot { b ->
                        b.stage.isDatedMultiRecord && effectiveGroupKey(b) == courseGroupId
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
            val currentPatient = _state.value.patients.firstOrNull { it.id == patientId } ?: return
            val existing = currentPatient.blocks.firstOrNull { it.id == blockId } ?: return
            val resolvedTitle = title?.trim()?.ifEmpty { existing.title } ?: existing.title
            val resolvedContent = content ?: existing.content
            val resolvedStage = stage ?: existing.stage
            if (resolvedTitle == existing.title && resolvedContent == existing.content && resolvedStage == existing.stage) {
                return
            }
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) {
                    p
                } else {
                    val nextBlocks = p.blocks.map { b ->
                        if (b.id != blockId) b
                        else b.copy(
                            title = resolvedTitle,
                            content = resolvedContent,
                            stage = resolvedStage,
                            updatedAtMs = now
                        )
                    }
                    p.copy(blocks = nextBlocks, updatedAtMs = now)
                }
            }
            _state.value = _state.value.copy(patients = nextList)
            if (title != null || stage != null) {
                saveImmediateAsyncLocked(app, nextList)
            } else {
                scheduleDebouncedSaveLocked(app, nextList)
            }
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
            _state.value = _state.value.copy(patients = nextList)
            saveImmediateAsyncLocked(app, nextList)
        }
    }

    /**
     * 移动分块顺序：若提供 visibleBlockIds（例如当前筛选阶段或某次病程的可见列表），
     * 则与该可见列表中的相邻分块精准交换位置，彻底解决筛选视图内点击上移/下移无响应的问题。
     */
    fun moveBlock(
        context: Context,
        patientId: String,
        blockId: String,
        delta: Int,
        visibleBlockIds: List<String>? = null
    ) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id != patientId) return@map p
                val list = p.blocks.toMutableList()
                val idx = list.indexOfFirst { it.id == blockId }
                if (idx !in list.indices) return@map p
                val targetIdx = if (!visibleBlockIds.isNullOrEmpty()) {
                    val visIdx = visibleBlockIds.indexOf(blockId)
                    val visTarget = visIdx + delta
                    if (visIdx !in visibleBlockIds.indices || visTarget !in visibleBlockIds.indices) {
                        return@map p
                    }
                    val neighborId = visibleBlockIds[visTarget]
                    list.indexOfFirst { it.id == neighborId }
                } else {
                    idx + delta
                }
                if (targetIdx !in list.indices || targetIdx == idx) return@map p
                val item = list.removeAt(idx)
                list.add(targetIdx, item)
                p.copy(blocks = list, updatedAtMs = now)
            }
            _state.value = _state.value.copy(patients = nextList)
            saveImmediateAsyncLocked(app, nextList)
        }
    }

    /** 整份 / 分阶段发送全部非空块正文到电脑（带【块标题】分段；病程阶段自动按日期正序带日期头） */
    fun formatPatientForTyping(patient: PatientRecord, stageFilter: RecordStage? = null): String {
        if (stageFilter != null && stageFilter.isDatedMultiRecord) {
            return extractDatedGroups(patient, stageFilter, ascending = true)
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
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val created = fmt.format(Date(patient.createdAtMs))
        val updated = fmt.format(Date(patient.updatedAtMs))
        val dept = ClinicalTemplateStore.findDepartment(patient.departmentId)
        val disease = ClinicalTemplateStore.findDisease(dept.id, patient.diseaseId)
        val nonEmptyBlocks = patient.blocks.filter { it.content.isNotBlank() }
        val safeDeptTag = sanitizeObsidianTagSegment(dept.name)
        val safeDisTag = sanitizeObsidianTagSegment(disease.name)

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
            appendLine("created: \"$created\"")
            appendLine("updated: \"$updated\"")
            appendLine("tags:")
            appendLine("  - Airkey")
            appendLine("  - \"$safeDeptTag/$safeDisTag\"")
            appendLine("---")
            appendLine()
            appendLine("# ${patient.displayTitle}")
            appendLine()
            val cleanNote = singleLineMeta(patient.note)
            val metaLine = buildList {
                add("**科室**：${dept.name}")
                add("**疾病谱**：${disease.name}")
                if (cleanNote.isNotBlank()) add("**备注**：$cleanNote")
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
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val exportedAt = fmt.format(Date())
        return buildString {
            appendLine("---")
            appendLine("title: \"Airkey 病例汇总\"")
            appendLine("exported: \"$exportedAt\"")
            appendLine("patient_count: ${patients.size}")
            appendLine("tags:")
            appendLine("  - Airkey")
            appendLine("  - 病例汇总")
            appendLine("---")
            appendLine()
            appendLine("# Airkey 病例汇总（共 ${patients.size} 位）")
            appendLine()
            appendLine("> 导出时间：$exportedAt")
            patients.forEachIndexed { idx, p ->
                val dept = ClinicalTemplateStore.findDepartment(p.departmentId)
                val dis = ClinicalTemplateStore.findDisease(dept.id, p.diseaseId)
                val nonEmpty = p.blocks.filter { it.content.isNotBlank() }
                val cleanNote = singleLineMeta(p.note)
                appendLine()
                appendLine("---")
                appendLine()
                appendLine("# ${idx + 1}. ${p.displayTitle}")
                appendLine()
                val meta = buildList {
                    add("${dept.name} · ${dis.name}")
                    if (cleanNote.isNotBlank()) add(cleanNote)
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

    /** 按临床 6 阶段顺序输出标准 Markdown（病程 / 评估 / 沟通 / 其他均按日期时间正序归档为 H3 时间轴） */
    private fun appendPatientBodyMarkdown(sb: StringBuilder, patient: PatientRecord) {
        RecordStage.entries.forEach { stage ->
            if (stage.isDatedMultiRecord) {
                val datedGroups = extractDatedGroups(patient, stage, ascending = true)
                    .map { g -> g.copy(blocks = g.blocks.filter { it.content.isNotBlank() }) }
                    .filter { it.blocks.isNotEmpty() }
                if (datedGroups.isNotEmpty()) {
                    val sectionHeading = when (stage) {
                        RecordStage.COURSE -> "病程记录"
                        RecordStage.ASSESSMENT -> "临床评估记录"
                        RecordStage.COMMUNICATION -> "医患沟通记录"
                        RecordStage.OTHER -> "其他病历文书"
                        else -> stage.label
                    }
                    sb.appendLine()
                    sb.appendLine("## $sectionHeading")
                    datedGroups.forEach { group ->
                        sb.appendLine()
                        sb.appendLine("### ${group.dateText} · ${group.title}")
                        if (group.blocks.size == 1 && group.blocks.first().title.trim() == group.title.trim()) {
                            sb.appendLine()
                            sb.appendLine(group.blocks.first().content.replace("\r\n", "\n").replace('\r', '\n').trim())
                        } else {
                            group.blocks.forEach { block ->
                                sb.appendLine()
                                sb.appendLine("#### ${block.title.ifBlank { "记录" }}")
                                sb.appendLine()
                                sb.appendLine(block.content.replace("\r\n", "\n").replace('\r', '\n').trim())
                            }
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
        val dateStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        if (patient == null) return "Airkey_全部病例_$dateStr.md"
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
        raw.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\r", " ")
            .replace("\n", " ")

    private fun singleLineMeta(raw: String): String =
        raw.replace('\r', ' ').replace('\n', ' ').trim()

    private fun sanitizeObsidianTagSegment(raw: String): String =
        raw.replace(Regex("[\\s/\\\\:#\"']+"), "_").trim('_').ifEmpty { "通用" }

    private fun nextPatientAutoCode(existing: List<PatientRecord>): String {
        val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        for (ch in letters) {
            val candidate = "患者 $ch"
            if (existing.none { it.code == candidate }) return candidate
        }
        var n = existing.size + 1
        while (existing.any { it.code == "患者 $n" }) n++
        return "患者 $n"
    }

    private fun nextPatientAutoBed(existing: List<PatientRecord>): String {
        for (n in 1..99) {
            val candidate = String.format(Locale.US, "%02d床", n)
            if (existing.none { it.bedNumber == candidate }) return candidate
        }
        var n = 100
        while (existing.any { it.bedNumber == "${n}床" }) n++
        return "${n}床"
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
        null, "", "acs", "hf", "htn", "psvt", "af", "syncope", "athero",
        "disease_acs", "disease_hf", "disease_htn", "disease_psvt",
        "disease_af", "disease_syncope", "disease_athero" -> ClinicalTemplateCatalog.DISEASE_GENERAL_ID
        else -> raw
    }

    private fun migrateLegacyDeptId(raw: String?): String = when (raw) {
        null, "", "cardiology", ClinicalTemplateCatalog.LEGACY_DEPT_CARDIO_ID -> ClinicalTemplateCatalog.DEPT_GENERAL_ID
        else -> raw
    }

    private fun loadFromDiskLocked(context: Context): List<PatientRecord> {
        val file = File(context.filesDir, FILE_NAME)
        return try {
            // 直接通过 AtomicFile.readFully() 读取，确保中断落盘后的 .bak 自动恢复机制生效
            val raw = AtomicFile(file).readFully().toString(Charsets.UTF_8)
            val root = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until root.length()) {
                    val obj = root.optJSONObject(i) ?: continue
                    val schema = obj.optInt("schema", 1)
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
                            if (bTitle == "随记" && bContent.isBlank() && schema < 3) {
                                continue
                            }
                            val rawStage = b.optString("stage")
                            val rawSectionKey = b.optString("sectionKey", "")
                            val bCatTitle = b.optString("docCategoryTitle", "")
                            val bSectionKey = if ((bTitle.contains("出院评估") || bCatTitle.contains("出院评估")) &&
                                rawSectionKey == SectionKeys.ADMISSION_ASSESS
                            ) {
                                SectionKeys.DISCHARGE_ASSESS
                            } else {
                                rawSectionKey
                            }
                            val migratedStage = when {
                                rawStage == "comm_discharge" && (bTitle.contains("沟通") || bCatTitle.contains("沟通") || bSectionKey == SectionKeys.COMM) ->
                                    RecordStage.COMMUNICATION
                                schema < 5 && rawStage == "admission" && (bTitle.contains("评估") || bCatTitle.contains("评估") || bSectionKey == SectionKeys.ADMISSION_ASSESS) ->
                                    RecordStage.ASSESSMENT
                                else -> RecordStage.fromId(rawStage)
                            }
                            val aiFlagsArr = b.optJSONArray("aiContextFlags")
                            val aiFlags = buildList {
                                if (aiFlagsArr != null) {
                                    for (f in 0 until aiFlagsArr.length()) {
                                        val s = aiFlagsArr.optString(f).trim()
                                        if (s.isNotEmpty()) add(s)
                                    }
                                }
                            }
                            add(
                                PatientBlock(
                                    id = b.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    title = bTitle,
                                    content = bContent,
                                    templateHint = ClinicalTemplateCatalog.upgradeLegacyBlockTemplateHint(
                                        sectionKey = bSectionKey,
                                        title = bTitle,
                                        rawHint = b.optString("templateHint", "")
                                    ),
                                    stage = migratedStage,
                                    docCategoryTitle = bCatTitle,
                                    sectionKey = bSectionKey,
                                    updatedAtMs = b.optLong("updated", updated),
                                    courseGroupId = b.optString("courseGroupId", ""),
                                    courseDate = b.optString("courseDate", ""),
                                    courseTitle = b.optString("courseTitle", ""),
                                    aiSceneMode = AiSceneModes.normalize(b.optString("aiSceneMode", "")),
                                    aiContextFlags = AiContextFlags.sanitize(aiFlags)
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
            _loadError.value = null
            parsed
        } catch (_: FileNotFoundException) {
            _loadError.value = null
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load patient records, preserving backup", e)
            val backup = File(context.filesDir, "$FILE_NAME.corrupt.${System.currentTimeMillis()}.bak")
            val srcFile = if (file.exists()) file else File(context.filesDir, "$FILE_NAME.bak").takeIf { it.exists() }
            val backedUp = srcFile != null && runCatching { srcFile.copyTo(backup, overwrite = true); true }.getOrDefault(false)
            pruneOldCorruptBackups(context.filesDir)
            _loadError.value = if (backedUp) {
                "患者档案文件损坏，已自动备份至 ${backup.name}"
            } else {
                "患者档案文件损坏且未能备份原文件，请检查设备存储空间"
            }
            emptyList()
        }
    }

    private fun pruneOldCorruptBackups(dir: File) {
        runCatching {
            val prefix = "$FILE_NAME.corrupt."
            val backups = dir.listFiles { _, name ->
                name.startsWith(prefix) && name.endsWith(".bak")
            }?.sortedByDescending { it.lastModified() }.orEmpty()
            backups.drop(MAX_CORRUPT_BACKUPS).forEach { runCatching { it.delete() } }
        }
    }

    private fun saveToDiskLocked(context: Context, list: List<PatientRecord>) {
        saveImmediateAsyncLocked(context, list)
    }

    private fun saveToDiskAtomic(context: Context, list: List<PatientRecord>): Boolean {
        return runCatching {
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
                            if (b.aiSceneMode != AiSceneModes.AUTO) put("aiSceneMode", b.aiSceneMode)
                            if (b.aiContextFlags.isNotEmpty()) put("aiContextFlags", JSONArray(b.aiContextFlags))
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
            val atomic = AtomicFile(File(context.filesDir, FILE_NAME))
            val bytes = arr.toString().toByteArray(Charsets.UTF_8)
            val out = atomic.startWrite()
            try {
                out.write(bytes)
                atomic.finishWrite(out)
            } catch (e: Exception) {
                atomic.failWrite(out)
                throw e
            }
            true
        }.onFailure {
            Log.e(TAG, "Failed to save patient records", it)
        }.getOrDefault(false)
    }
}
