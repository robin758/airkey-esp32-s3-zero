package com.hidble.phonekeyboard

import android.content.Context
import android.util.Log
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.DiseaseProfiles
import com.hidble.phonekeyboard.clinical.InitialBaseline
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.RetrospectiveSummary
import com.hidble.phonekeyboard.clinical.SectionKeys
import com.hidble.phonekeyboard.clinical.TemplateBlockSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PatientBlock(
    val id: String,
    val title: String,
    val content: String,
    val stage: RecordStage = RecordStage.ADMISSION,
    val docTypeId: String = "",
    val sectionKey: String = SectionKeys.FREE,
    val updatedAtMs: Long
)

data class PatientRecord(
    val id: String,
    val code: String,
    val bedNumber: String = "",
    val note: String = "",
    val departmentId: String = DiseaseProfiles.DEPT_CARDIOLOGY,
    val diseaseProfileId: String = DiseaseProfiles.ID_ACS,
    val baseline: InitialBaseline = InitialBaseline(),
    val retrospective: RetrospectiveSummary = RetrospectiveSummary(),
    val blocks: List<PatientBlock>,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    /** 界面统一展示名：床号 · 代号（若床号为空则仅展示代号） */
    val displayTitle: String
        get() = listOf(bedNumber.trim(), code.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
            .ifEmpty { "未命名患者" }

    val totalChars: Int
        get() = blocks.sumOf { it.content.length }

    val sendableBlocks: List<PatientBlock>
        get() = blocks.filter { it.stage.sendableToHis }

    val nonEmptySendableBlockCount: Int
        get() = blocks.count { it.stage.sendableToHis && it.content.isNotBlank() }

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
 * 纯本地离线患者、入院初始状态快照与阶段分块存储中心（Schema v2，100% 向下兼容 v1 数据）。
 * - 零网络访问、零外部存储权限，原子写盘保存至本机私有目录；
 * - 支持自动生成可修改的默认脱敏代号与床号、疾病谱归档、跨文书模板自动预填及 Obsidian Markdown 复盘导出。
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
        "体格检查",
        "辅助检查",
        "院外报告",
        "诊断依据",
        "鉴别诊断",
        "诊疗计划",
        "查房记录",
        "出院医嘱",
        "复盘心得"
    )

    private val lock = Any()
    private var initialized = false
    private val _state = MutableStateFlow(PatientWorkspaceState())
    val state: StateFlow<PatientWorkspaceState> = _state.asStateFlow()

    fun initialize(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (initialized) return
            initialized = true
            val loaded = loadFromDiskLocked(app)
            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedActive = prefs.getString(KEY_ACTIVE_PATIENT_ID, "").orEmpty()
            val list = if (loaded.isEmpty()) {
                val starter = createDefaultPatient(
                    code = "患者 A",
                    bedNumber = "01床",
                    note = "",
                    diseaseProfileId = DiseaseProfiles.ID_ACS
                )
                saveToDiskLocked(app, listOf(starter))
                listOf(starter)
            } else {
                loaded
            }
            val activeId = list.firstOrNull { it.id == savedActive }?.id ?: list.first().id
            prefs.edit().putString(KEY_ACTIVE_PATIENT_ID, activeId).apply()
            _state.value = PatientWorkspaceState(patients = list, activePatientId = activeId)
        }
    }

    /** 为新建患者弹窗预生成默认代号（患者 A/B/C…）与默认床号（01床/02床…），用户可随时自由修改 */
    fun nextSuggestedIdentity(context: Context): Pair<String, String> {
        initialize(context)
        val existing = _state.value.patients
        return nextPatientAutoCode(existing) to nextPatientAutoBed(existing)
    }

    fun activePatient(context: Context): PatientRecord {
        initialize(context)
        return _state.value.activePatient ?: createPatient(context)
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
        diseaseProfileId: String = DiseaseProfiles.ID_ACS,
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
            val cleanDisease = DiseaseProfiles.byId(diseaseProfileId).id
            val record = createDefaultPatient(
                code = finalCode,
                bedNumber = finalBed,
                note = note.trim(),
                diseaseProfileId = cleanDisease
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
        diseaseProfileId: String
    ) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val trimmedCode = code.trim()
            if (trimmedCode.isEmpty()) return
            val cleanDisease = DiseaseProfiles.byId(diseaseProfileId).id
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) {
                    p.copy(
                        code = trimmedCode,
                        bedNumber = bedNumber.trim(),
                        note = note.trim(),
                        diseaseProfileId = cleanDisease,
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

    fun updateBaseline(context: Context, patientId: String, baseline: InitialBaseline) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(baseline = baseline, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    fun updateRetrospective(context: Context, patientId: String, retrospective: RetrospectiveSummary) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(retrospective = retrospective, updatedAtMs = now) else p
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
        }
    }

    fun deletePatient(context: Context, patientId: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val remaining = _state.value.patients.filterNot { it.id == patientId }
            val nextList = remaining.ifEmpty {
                listOf(createDefaultPatient("患者 A", "01床", "", DiseaseProfiles.ID_ACS))
            }
            val nextActive = if (_state.value.activePatientId == patientId) {
                nextList.first().id
            } else {
                nextList.firstOrNull { it.id == _state.value.activePatientId }?.id ?: nextList.first().id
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
            val starter = createDefaultPatient("患者 A", "01床", "", DiseaseProfiles.ID_ACS)
            val nextList = listOf(starter)
            saveToDiskLocked(app, nextList)
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PATIENT_ID, starter.id)
                .apply()
            _state.value = PatientWorkspaceState(patients = nextList, activePatientId = starter.id)
        }
    }

    fun addBlock(
        context: Context,
        patientId: String,
        title: String,
        initialContent: String = "",
        stage: RecordStage = RecordStage.ADMISSION,
        docTypeId: String = "",
        sectionKey: String = SectionKeys.FREE
    ): PatientBlock {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val cleanTitle = title.trim().ifEmpty { "信息块" }
            val block = PatientBlock(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                content = initialContent,
                stage = stage,
                docTypeId = docTypeId,
                sectionKey = sectionKey,
                updatedAtMs = now
            )
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) {
                    p.copy(blocks = p.blocks + block, updatedAtMs = now)
                } else {
                    p
                }
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
            return block
        }
    }

    /** 批量套用文书模板块：自动渲染跨块变量（主诉/生命体征/初检/初诊等）并一次性原子落盘 */
    fun addTemplateBlocks(
        context: Context,
        patientId: String,
        specs: List<TemplateBlockSpec>
    ): List<PatientBlock> {
        if (specs.isEmpty()) return emptyList()
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val target = _state.value.patients.firstOrNull { it.id == patientId } ?: return emptyList()
            val now = System.currentTimeMillis()
            val created = specs.map { spec ->
                PatientBlock(
                    id = UUID.randomUUID().toString(),
                    title = spec.title,
                    content = ClinicalTemplateCatalog.renderForPatient(spec.rawTemplate, target),
                    stage = spec.stage,
                    docTypeId = spec.docTypeId,
                    sectionKey = spec.sectionKey,
                    updatedAtMs = now
                )
            }
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) {
                    p.copy(blocks = p.blocks + created, updatedAtMs = now)
                } else {
                    p
                }
            }
            saveToDiskLocked(app, nextList)
            _state.value = _state.value.copy(patients = nextList)
            return created
        }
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

    /** 整份/分阶段发送全部非空医疗块到电脑（自动排除 RETROSPECTIVE 复盘块，带【块标题】分段） */
    fun formatPatientForTyping(patient: PatientRecord, stageFilter: RecordStage? = null): String {
        val filled = patient.blocks.filter { block ->
            block.stage.sendableToHis &&
                block.content.isNotBlank() &&
                (stageFilter == null || block.stage == stageFilter)
        }
        if (filled.isEmpty()) return ""
        return filled.joinToString("\n\n") { block ->
            val heading = block.title.trim().ifEmpty { "记录" }
            val body = block.content.replace("\r\n", "\n").replace('\r', '\n').trimEnd()
            "【$heading】\n$body"
        }
    }

    /** 导出单个患者为 Obsidian 兼容 Markdown（含初始态基线表格、阶段分组文书与临床复盘） */
    fun exportPatientToMarkdown(patient: PatientRecord): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val created = fmt.format(Date(patient.createdAtMs))
        val updated = fmt.format(Date(patient.updatedAtMs))
        val profile = DiseaseProfiles.byId(patient.diseaseProfileId)
        val b = patient.baseline
        val r = patient.retrospective

        return buildString {
            appendLine("---")
            appendLine("title: \"${escapeYaml(patient.displayTitle)}\"")
            appendLine("code: \"${escapeYaml(patient.code)}\"")
            if (patient.bedNumber.isNotBlank()) {
                appendLine("bed: \"${escapeYaml(patient.bedNumber)}\"")
            }
            appendLine("department: \"${escapeYaml(profile.departmentName)}\"")
            appendLine("disease: \"${escapeYaml(profile.name)}\"")
            if (b.admissionDate.isNotBlank()) {
                appendLine("admission_date: \"${escapeYaml(b.admissionDate)}\"")
            }
            if (b.initialDiagnosis.isNotBlank()) {
                appendLine("initial_dx: \"${escapeYaml(b.initialDiagnosis)}\"")
            }
            if (r.finalDiagnosis.isNotBlank()) {
                appendLine("final_dx: \"${escapeYaml(r.finalDiagnosis)}\"")
            }
            appendLine("dx_changed: ${r.diagnosisChanged}")
            if (patient.note.isNotBlank()) {
                appendLine("note: \"${escapeYaml(patient.note)}\"")
            }
            appendLine("created: $created")
            appendLine("updated: $updated")
            appendLine("blocks: ${patient.blocks.size}")
            appendLine("chars: ${patient.totalChars}")
            appendLine("tags:")
            appendLine("  - CareKey")
            appendLine("  - 病例复盘")
            appendLine("  - ${profile.obsidianTag}")
            appendLine("---")
            appendLine()
            appendLine("# ${patient.displayTitle}")
            appendLine()
            appendLine("> 疾病谱：${profile.name}" +
                (if (patient.note.isNotBlank()) " · 备注：${patient.note}" else "") +
                " · 更新于 $updated")

            if (b.hasAnyClinicalData()) {
                appendLine()
                appendLine("## 入院初始状态快照")
                appendLine()
                appendLine("| 项目 | 初始记录 |")
                appendLine("| :--- | :--- |")
                if (b.admissionDate.isNotBlank()) appendLine("| 入院时间 | ${b.admissionDate} |")
                if (b.chiefComplaint.isNotBlank()) appendLine("| 主诉 | ${b.chiefComplaint} |")
                appendLine("| 初始生命体征 | ${b.formatVitalsSentence()} |")
                if (b.keyExams.isNotBlank()) appendLine("| 关键初检 | ${b.keyExams.replace("\n", "；")} |")
                if (b.allergy.isNotBlank()) appendLine("| 过敏史 | ${b.allergy} |")
                if (b.initialDiagnosis.isNotBlank()) appendLine("| 入院初诊 | ${b.initialDiagnosis} |")
            }

            RecordStage.entries.forEach { stage ->
                val stageBlocks = patient.blocks.filter { it.stage == stage }
                if (stageBlocks.isEmpty()) return@forEach
                appendLine()
                appendLine("## ${stage.label}")
                stageBlocks.forEach { block ->
                    appendLine()
                    appendLine("### ${block.title.ifBlank { "未命名块" }}")
                    appendLine()
                    val body = block.content.replace("\r\n", "\n").replace('\r', '\n').trim()
                    appendLine(body.ifEmpty { "_（空）_" })
                }
            }

            if (r.finalDiagnosis.isNotBlank() || r.keyTakeaway.isNotBlank() || r.diagnosisChanged) {
                appendLine()
                appendLine("## 临床复盘摘要")
                appendLine()
                if (r.finalDiagnosis.isNotBlank()) {
                    appendLine("- **最终诊断**：${r.finalDiagnosis}" + if (r.diagnosisChanged) "（较入院初诊有修正）" else "")
                } else if (r.diagnosisChanged) {
                    appendLine("- **诊断演变**：住院过程中诊断发生修正")
                }
                if (r.keyTakeaway.isNotBlank()) {
                    appendLine("- **核心学习收获**：${r.keyTakeaway}")
                }
            }
        }
    }

    /** 导出全部患者为单份 Obsidian Markdown 汇总文件 */
    fun exportAllPatientsToMarkdown(patients: List<PatientRecord>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val exportedAt = fmt.format(Date())
        return buildString {
            appendLine("---")
            appendLine("title: \"CareKey 临床病例与复盘汇总\"")
            appendLine("exported: $exportedAt")
            appendLine("patient_count: ${patients.size}")
            appendLine("tags:")
            appendLine("  - CareKey")
            appendLine("  - 病历汇总")
            appendLine("---")
            appendLine()
            appendLine("# CareKey 临床病例与复盘汇总（共 ${patients.size} 位）")
            appendLine()
            appendLine("> 导出时间：$exportedAt")
            patients.forEachIndexed { idx, p ->
                val profile = DiseaseProfiles.byId(p.diseaseProfileId)
                appendLine()
                appendLine("---")
                appendLine()
                appendLine("# ${idx + 1}. ${p.displayTitle}（${profile.shortLabel}）")
                if (p.note.isNotBlank() || p.baseline.chiefComplaint.isNotBlank()) {
                    appendLine()
                    val desc = listOfNotNull(
                        p.note.takeIf { it.isNotBlank() }?.let { "备注：$it" },
                        p.baseline.chiefComplaint.takeIf { it.isNotBlank() }?.let { "主诉：$it" },
                        p.retrospective.finalDiagnosis.takeIf { it.isNotBlank() }?.let { "终诊：$it" }
                    ).joinToString(" · ")
                    appendLine("> $desc · 更新于 ${fmt.format(Date(p.updatedAtMs))}")
                }
                if (p.baseline.hasAnyClinicalData()) {
                    appendLine()
                    appendLine("**初始生命体征**：${p.baseline.formatVitalsSentence()}")
                    if (p.baseline.keyExams.isNotBlank()) {
                        appendLine()
                        appendLine("**关键初检**：${p.baseline.keyExams}")
                    }
                }
                p.blocks.forEach { block ->
                    appendLine()
                    appendLine("## [${block.stage.shortLabel}] ${block.title.ifBlank { "未命名块" }}")
                    appendLine()
                    val body = block.content.replace("\r\n", "\n").replace('\r', '\n').trim()
                    appendLine(body.ifEmpty { "_（空）_" })
                }
                if (p.retrospective.keyTakeaway.isNotBlank()) {
                    appendLine()
                    appendLine("> 核心复盘收获：${p.retrospective.keyTakeaway}")
                }
            }
        }
    }

    fun suggestedMarkdownFileName(patient: PatientRecord?): String {
        val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        if (patient == null) return "CareKey_全部病例复盘_$dateStr.md"
        val profile = DiseaseProfiles.byId(patient.diseaseProfileId)
        val rawName = "${patient.displayTitle}_${profile.shortLabel}"
        val clean = rawName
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

    private fun createDefaultPatient(
        code: String,
        bedNumber: String,
        note: String,
        diseaseProfileId: String
    ): PatientRecord {
        val now = System.currentTimeMillis()
        val firstBlock = PatientBlock(
            id = UUID.randomUUID().toString(),
            title = "随记",
            content = "",
            stage = RecordStage.ADMISSION,
            docTypeId = "",
            sectionKey = SectionKeys.FREE,
            updatedAtMs = now
        )
        return PatientRecord(
            id = UUID.randomUUID().toString(),
            code = code,
            bedNumber = bedNumber,
            note = note,
            departmentId = DiseaseProfiles.DEPT_CARDIOLOGY,
            diseaseProfileId = diseaseProfileId,
            baseline = InitialBaseline(admissionDate = InitialBaseline.nowTimestamp()),
            retrospective = RetrospectiveSummary(),
            blocks = listOf(firstBlock),
            createdAtMs = now,
            updatedAtMs = now
        )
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
                    // 向下兼容 Schema v1 的 "name" 字段
                    val code = obj.optString("code").ifBlank {
                        obj.optString("name").ifBlank { "患者 ${i + 1}" }
                    }
                    val bedNumber = obj.optString("bedNumber", "")
                    val note = obj.optString("note", "")
                    val departmentId = obj.optString("departmentId").ifBlank { DiseaseProfiles.DEPT_CARDIOLOGY }
                    val diseaseProfileId = DiseaseProfiles.byId(obj.optString("diseaseProfileId")).id
                    val created = obj.optLong("created", System.currentTimeMillis())
                    val updated = obj.optLong("updated", created)

                    val baseObj = obj.optJSONObject("baseline")
                    val baseline = if (baseObj != null) {
                        InitialBaseline(
                            admissionDate = baseObj.optString("admissionDate", ""),
                            chiefComplaint = baseObj.optString("chiefComplaint", ""),
                            tempC = baseObj.optString("tempC", ""),
                            pulseBpm = baseObj.optString("pulseBpm", ""),
                            heartRateBpm = baseObj.optString("heartRateBpm", ""),
                            respRpm = baseObj.optString("respRpm", ""),
                            bp = baseObj.optString("bp", ""),
                            spo2 = baseObj.optString("spo2", ""),
                            oxygenStatus = baseObj.optString("oxygenStatus").ifBlank { "未吸氧" },
                            keyExams = baseObj.optString("keyExams", ""),
                            allergy = baseObj.optString("allergy", ""),
                            initialDiagnosis = baseObj.optString("initialDiagnosis", "")
                        )
                    } else {
                        InitialBaseline()
                    }

                    val retroObj = obj.optJSONObject("retrospective")
                    val retrospective = if (retroObj != null) {
                        RetrospectiveSummary(
                            finalDiagnosis = retroObj.optString("finalDiagnosis", ""),
                            diagnosisChanged = retroObj.optBoolean("diagnosisChanged", false),
                            keyTakeaway = retroObj.optString("keyTakeaway", "")
                        )
                    } else {
                        RetrospectiveSummary()
                    }

                    val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
                    val blocks = buildList {
                        for (j in 0 until blocksArr.length()) {
                            val b = blocksArr.optJSONObject(j) ?: continue
                            add(
                                PatientBlock(
                                    id = b.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    title = b.optString("title").ifBlank { "信息块" },
                                    content = b.optString("content", ""),
                                    stage = RecordStage.fromId(b.optString("stage")),
                                    docTypeId = b.optString("docTypeId", ""),
                                    sectionKey = b.optString("sectionKey", ""),
                                    updatedAtMs = b.optLong("updated", updated)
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
                            departmentId = departmentId,
                            diseaseProfileId = diseaseProfileId,
                            baseline = baseline,
                            retrospective = retrospective,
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
                            put("stage", b.stage.id)
                            put("docTypeId", b.docTypeId)
                            put("sectionKey", b.sectionKey)
                            put("updated", b.updatedAtMs)
                        }
                    )
                }
                val baseObj = JSONObject().apply {
                    put("admissionDate", p.baseline.admissionDate)
                    put("chiefComplaint", p.baseline.chiefComplaint)
                    put("tempC", p.baseline.tempC)
                    put("pulseBpm", p.baseline.pulseBpm)
                    put("heartRateBpm", p.baseline.heartRateBpm)
                    put("respRpm", p.baseline.respRpm)
                    put("bp", p.baseline.bp)
                    put("spo2", p.baseline.spo2)
                    put("oxygenStatus", p.baseline.oxygenStatus)
                    put("keyExams", p.baseline.keyExams)
                    put("allergy", p.baseline.allergy)
                    put("initialDiagnosis", p.baseline.initialDiagnosis)
                }
                val retroObj = JSONObject().apply {
                    put("finalDiagnosis", p.retrospective.finalDiagnosis)
                    put("diagnosisChanged", p.retrospective.diagnosisChanged)
                    put("keyTakeaway", p.retrospective.keyTakeaway)
                }
                arr.put(
                    JSONObject().apply {
                        put("schema", 2)
                        put("id", p.id)
                        put("code", p.code)
                        put("name", p.displayTitle) // 保留兼容字段
                        put("bedNumber", p.bedNumber)
                        put("note", p.note)
                        put("departmentId", p.departmentId)
                        put("diseaseProfileId", p.diseaseProfileId)
                        put("baseline", baseObj)
                        put("retrospective", retroObj)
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
