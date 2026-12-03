package com.hidble.phonekeyboard.clinical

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

/**
 * 住院医师个人自定义模板本地存储（纯离线 JSON，便于按科室/病种持续沉淀与 SAF 导入导出）。
 */
object CustomTemplateStore {
    private const val TAG = "CustomTemplateStore"
    private const val FILE_NAME = "carekey_custom_templates_v1.json"

    private val lock = Any()
    private var initialized = false
    private val _templates = MutableStateFlow<List<CustomBlockTemplate>>(emptyList())
    val templates: StateFlow<List<CustomBlockTemplate>> = _templates.asStateFlow()

    fun initialize(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (initialized) return
            initialized = true
            _templates.value = loadFromDiskLocked(app)
        }
    }

    fun addOrUpdate(
        context: Context,
        id: String? = null,
        title: String,
        department: String = "心血管内科",
        diseaseProfileId: String = "",
        stage: RecordStage = RecordStage.ADMISSION,
        sectionKey: String = SectionKeys.FREE,
        content: String
    ): CustomBlockTemplate {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val cleanTitle = title.trim().ifEmpty { "自定义模板" }
            val cleanDept = department.trim().ifEmpty { "通用" }
            val current = _templates.value
            val existing = id?.let { target -> current.firstOrNull { it.id == target } }
            val item = CustomBlockTemplate(
                id = existing?.id ?: UUID.randomUUID().toString(),
                title = cleanTitle,
                department = cleanDept,
                diseaseProfileId = diseaseProfileId,
                stage = stage,
                sectionKey = sectionKey,
                content = content,
                updatedAtMs = now
            )
            val next = if (existing != null) {
                current.map { if (it.id == item.id) item else it }
            } else {
                listOf(item) + current
            }
            saveToDiskLocked(app, next)
            _templates.value = next
            return item
        }
    }

    fun delete(context: Context, id: String) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val next = _templates.value.filterNot { it.id == id }
            saveToDiskLocked(app, next)
            _templates.value = next
        }
    }

    /** 导出全部自定义模板为标准 JSON，可通过 SAF 备份或跨设备分享 */
    fun exportToJson(): String = toJsonArray(_templates.value).toString(2)

    /** 从 JSON 导入并合并（按 id 去重更新，返回导入条数） */
    fun importFromJson(context: Context, rawJson: String): Int {
        val app = context.applicationContext
        initialize(app)
        val parsed = parseJsonArray(rawJson)
        if (parsed.isEmpty()) return 0
        synchronized(lock) {
            val byId = _templates.value.associateBy { it.id }.toMutableMap()
            parsed.forEach { byId[it.id] = it }
            val merged = byId.values.sortedByDescending { it.updatedAtMs }
            saveToDiskLocked(app, merged)
            _templates.value = merged
            return parsed.size
        }
    }

    fun suggestedExportFileName(): String {
        val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        return "CareKey_Templates_$date.json"
    }

    private fun toJsonArray(list: List<CustomBlockTemplate>): JSONArray {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("department", t.department)
                    put("disease", t.diseaseProfileId)
                    put("stage", t.stage.id)
                    put("sectionKey", t.sectionKey)
                    put("content", t.content)
                    put("updated", t.updatedAtMs)
                }
            )
        }
        return arr
    }

    private fun parseJsonArray(raw: String): List<CustomBlockTemplate> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val content = obj.optString("content", "")
                if (content.isBlank()) continue
                add(
                    CustomBlockTemplate(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = obj.optString("title").ifBlank { "自定义模板 ${i + 1}" },
                        department = obj.optString("department").ifBlank { "通用" },
                        diseaseProfileId = obj.optString("disease", ""),
                        stage = RecordStage.fromId(obj.optString("stage")),
                        sectionKey = obj.optString("sectionKey", ""),
                        content = content,
                        updatedAtMs = obj.optLong("updated", System.currentTimeMillis())
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun loadFromDiskLocked(context: Context): List<CustomBlockTemplate> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return runCatching {
            parseJsonArray(file.readText(Charsets.UTF_8))
        }.onFailure {
            Log.e(TAG, "Failed to load custom templates", it)
        }.getOrDefault(emptyList())
    }

    private fun saveToDiskLocked(context: Context, list: List<CustomBlockTemplate>) {
        runCatching {
            val target = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            val payload = toJsonArray(list).toString()
            tmp.writeText(payload, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(payload, Charsets.UTF_8)
                tmp.delete()
            }
        }.onFailure {
            Log.e(TAG, "Failed to save custom templates", it)
        }
    }
}
