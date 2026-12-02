package com.hidble.phonekeyboard

import android.content.Context
import android.util.Log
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
    val updatedAtMs: Long
)

data class PatientRecord(
    val id: String,
    val name: String,
    val note: String,
    val blocks: List<PatientBlock>,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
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
 * 纯本地离线患者与自由分块存储中心（零网络访问，仅存本机私有目录）。
 * 支持自由增删改分块、按患者归档复盘，以及导出兼容 Obsidian 的标准 Markdown（含 YAML Frontmatter）。
 */
object PatientNotesStore {

    private const val TAG = "PatientNotesStore"
    private const val FILE_NAME = "carekey_patients_v1.json"
    private const val PREFS_NAME = "hidble_prefs"
    private const val KEY_ACTIVE_PATIENT_ID = "active_patient_id"

    val SUGGESTED_BLOCK_TITLES: List<String> = listOf(
        "现病史",
        "既往史",
        "体格检查",
        "辅助检查",
        "院外报告",
        "专科检查",
        "初步诊断",
        "诊疗计划"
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
                val starter = createDefaultPatient("患者 A")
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

    fun activePatient(context: Context): PatientRecord {
        initialize(context)
        return _state.value.activePatient ?: createPatient(context, "患者 A", "")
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

    fun createPatient(context: Context, name: String, note: String = ""): PatientRecord {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val current = _state.value
            val finalName = name.trim().ifEmpty { nextPatientAutoName(current.patients) }
            val record = createDefaultPatient(finalName, note.trim())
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

    fun updatePatientMeta(context: Context, patientId: String, name: String, note: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val trimmedName = name.trim()
            if (trimmedName.isEmpty()) return
            val nextList = _state.value.patients.map { p ->
                if (p.id == patientId) p.copy(name = trimmedName, note = note.trim(), updatedAtMs = now) else p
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
            val nextList = remaining.ifEmpty { listOf(createDefaultPatient("患者 A")) }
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
            val starter = createDefaultPatient("患者 A")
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
        initialContent: String = ""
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

    fun updateBlock(
        context: Context,
        patientId: String,
        blockId: String,
        title: String? = null,
        content: String? = null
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

    /** 整份发送全部非空块到电脑（带【块标题】分段） */
    fun formatPatientForTyping(patient: PatientRecord): String {
        val filled = patient.blocks.filter { it.content.isNotBlank() }
        if (filled.isEmpty()) return ""
        return filled.joinToString("\n\n") { block ->
            val heading = block.title.trim().ifEmpty { "记录" }
            val body = block.content.replace("\r\n", "\n").replace('\r', '\n').trimEnd()
            "【$heading】\n$body"
        }
    }

    /** 导出单个患者为 Obsidian 兼容 Markdown（含 YAML Frontmatter + H1/H2 结构） */
    fun exportPatientToMarkdown(patient: PatientRecord): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val created = fmt.format(Date(patient.createdAtMs))
        val updated = fmt.format(Date(patient.updatedAtMs))
        return buildString {
            appendLine("---")
            appendLine("title: \"${escapeYaml(patient.name)}\"")
            if (patient.note.isNotBlank()) {
                appendLine("note: \"${escapeYaml(patient.note)}\"")
            }
            appendLine("created: $created")
            appendLine("updated: $updated")
            appendLine("blocks: ${patient.blocks.size}")
            appendLine("chars: ${patient.totalChars}")
            appendLine("tags:")
            appendLine("  - CareKey")
            appendLine("  - 病历采集")
            appendLine("---")
            appendLine()
            appendLine("# ${patient.name}")
            if (patient.note.isNotBlank()) {
                appendLine()
                appendLine("> 备注：${patient.note} · 更新于 $updated")
            }
            patient.blocks.forEach { block ->
                appendLine()
                appendLine("## ${block.title.ifBlank { "未命名块" }}")
                appendLine()
                val body = block.content.replace("\r\n", "\n").replace('\r', '\n').trim()
                appendLine(body.ifEmpty { "_（空）_" })
            }
        }
    }

    /** 导出全部患者为单份 Obsidian Markdown 汇总文件 */
    fun exportAllPatientsToMarkdown(patients: List<PatientRecord>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val exportedAt = fmt.format(Date())
        return buildString {
            appendLine("---")
            appendLine("title: \"CareKey 患者采集汇总\"")
            appendLine("exported: $exportedAt")
            appendLine("patient_count: ${patients.size}")
            appendLine("tags:")
            appendLine("  - CareKey")
            appendLine("  - 病历汇总")
            appendLine("---")
            appendLine()
            appendLine("# CareKey 患者采集汇总（共 ${patients.size} 位）")
            appendLine()
            appendLine("> 导出时间：$exportedAt")
            patients.forEachIndexed { idx, p ->
                appendLine()
                appendLine("---")
                appendLine()
                appendLine("# ${idx + 1}. ${p.name}")
                if (p.note.isNotBlank()) {
                    appendLine()
                    appendLine("> 备注：${p.note} · 更新于 ${fmt.format(Date(p.updatedAtMs))}")
                }
                p.blocks.forEach { block ->
                    appendLine()
                    appendLine("## ${block.title.ifBlank { "未命名块" }}")
                    appendLine()
                    val body = block.content.replace("\r\n", "\n").replace('\r', '\n').trim()
                    appendLine(body.ifEmpty { "_（空）_" })
                }
            }
        }
    }

    fun suggestedMarkdownFileName(patient: PatientRecord?): String {
        val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        if (patient == null) return "CareKey_全部患者_$dateStr.md"
        val clean = patient.name
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .ifEmpty { "患者记录" }
            .take(36)
        return "${clean}_$dateStr.md"
    }

    private fun escapeYaml(raw: String): String =
        raw.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")

    private fun nextPatientAutoName(existing: List<PatientRecord>): String {
        val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        for (ch in letters) {
            val candidate = "患者 $ch"
            if (existing.none { it.name == candidate }) return candidate
        }
        return "患者 ${existing.size + 1}"
    }

    private fun createDefaultPatient(name: String, note: String = ""): PatientRecord {
        val now = System.currentTimeMillis()
        val firstBlock = PatientBlock(
            id = UUID.randomUUID().toString(),
            title = "随记",
            content = "",
            updatedAtMs = now
        )
        return PatientRecord(
            id = UUID.randomUUID().toString(),
            name = name,
            note = note,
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
                    val name = obj.optString("name").ifBlank { "患者 ${i + 1}" }
                    val note = obj.optString("note", "")
                    val created = obj.optLong("created", System.currentTimeMillis())
                    val updated = obj.optLong("updated", created)
                    val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
                    val blocks = buildList {
                        for (j in 0 until blocksArr.length()) {
                            val b = blocksArr.optJSONObject(j) ?: continue
                            add(
                                PatientBlock(
                                    id = b.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    title = b.optString("title").ifBlank { "信息块" },
                                    content = b.optString("content", ""),
                                    updatedAtMs = b.optLong("updated", updated)
                                )
                            )
                        }
                    }
                    add(PatientRecord(id, name, note, blocks, created, updated))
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
                            put("updated", b.updatedAtMs)
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("note", p.note)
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
