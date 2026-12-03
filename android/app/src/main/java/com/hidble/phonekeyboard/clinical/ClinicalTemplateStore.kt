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
 * 统一三层可编辑临床模板库持久层（carekey_template_tree_v1.json）：
 *   科室（DepartmentNode）
 *     → 疾病谱（DiseaseNode，每科室默认首位带「通用模板」）
 *       → 文书分类（DocCategoryNode）
 *         → 分块模板（BlockTemplateNode）
 *
 * 支持：
 *  - 新建/重命名/删除科室、疾病谱、文书分类与模板块；
 *  - 以任意已有科室或疾病谱为蓝本，一键深拷贝衍生出新科室或新疾病谱模板；
 *  - SAF 零权限 JSON 导出备份与导入合并；
 *  - 一键恢复内置心血管内科默认模板（不删用户自建科室）。
 */
object ClinicalTemplateStore {

    private const val TAG = "ClinicalTemplateStore"
    private const val FILE_NAME = "carekey_template_tree_v1.json"

    private val lock = Any()
    private var initialized = false
    private val _departments = MutableStateFlow<List<DepartmentNode>>(emptyList())
    val departments: StateFlow<List<DepartmentNode>> = _departments.asStateFlow()

    fun initialize(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (initialized) return
            initialized = true
            val loaded = loadFromDiskLocked(app)
            val list = if (loaded.isEmpty()) {
                val defaults = ClinicalTemplateCatalog.buildDefaultDepartments()
                saveToDiskLocked(app, defaults)
                defaults
            } else {
                val migrated = migrateToSixStages(loaded)
                if (migrated != loaded) {
                    saveToDiskLocked(app, migrated)
                }
                migrated
            }
            _departments.value = list
        }
    }

    fun allDepartments(context: Context): List<DepartmentNode> {
        initialize(context)
        return _departments.value
    }

    fun findDepartment(deptId: String?): DepartmentNode =
        _departments.value.firstOrNull { it.id == deptId }
            ?: _departments.value.firstOrNull()
            ?: ClinicalTemplateCatalog.buildDefaultDepartments().first()

    fun findDisease(deptId: String?, diseaseId: String?): DiseaseNode {
        val dept = findDepartment(deptId)
        return dept.diseases.firstOrNull { it.id == diseaseId }
            ?: dept.diseases.firstOrNull { it.isGeneral }
            ?: dept.diseases.first()
    }

    /** 新建科室：可选择基于已有科室完整复制一份作为起点，或自带一份「通用模板」空白起步 */
    fun createDepartment(
        context: Context,
        name: String,
        cloneFromDepartmentId: String? = null
    ): DepartmentNode {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val cleanName = name.trim().ifEmpty { "新科室" }
            val source = cloneFromDepartmentId?.let { srcId ->
                _departments.value.firstOrNull { it.id == srcId }
            }
            val newDiseases = if (source != null) {
                source.diseases.map { deepCloneDisease(it, it.name, it.isGeneral) }
            } else {
                listOf(
                    DiseaseNode(
                        id = "dis_${UUID.randomUUID().toString().take(8)}",
                        name = "通用模板",
                        isGeneral = true,
                        categories = ClinicalTemplateCatalog.buildBlankDiseaseCategories("通用模板")
                    )
                )
            }
            val created = DepartmentNode(
                id = "dept_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                diseases = newDiseases
            )
            val next = _departments.value + created
            saveToDiskLocked(app, next)
            _departments.value = next
            return created
        }
    }

    fun renameDepartment(context: Context, deptId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        updateTree(context) { list ->
            list.map { if (it.id == deptId) it.copy(name = clean) else it }
        }
    }

    fun deleteDepartment(context: Context, deptId: String) {
        updateTree(context) { list ->
            val remaining = list.filterNot { it.id == deptId }
            remaining.ifEmpty { ClinicalTemplateCatalog.buildDefaultDepartments() }
        }
    }

    /**
     * 在指定科室下新建疾病谱：
     * 支持选择任意已有 (sourceDeptId, sourceDiseaseId) 作为蓝本深拷贝衍生，再按需编辑修改！
     */
    fun createDisease(
        context: Context,
        targetDeptId: String,
        diseaseName: String,
        cloneFromDeptId: String? = null,
        cloneFromDiseaseId: String? = null
    ): DiseaseNode {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val cleanName = diseaseName.trim().ifEmpty { "新疾病谱" }
            val sourceDisease = if (cloneFromDeptId != null && cloneFromDiseaseId != null) {
                _departments.value
                    .firstOrNull { it.id == cloneFromDeptId }
                    ?.diseases
                    ?.firstOrNull { it.id == cloneFromDiseaseId }
            } else null

            val created = if (sourceDisease != null) {
                deepCloneDisease(sourceDisease, cleanName, isGeneral = false)
            } else {
                DiseaseNode(
                    id = "dis_${UUID.randomUUID().toString().take(8)}",
                    name = cleanName,
                    isGeneral = false,
                    categories = ClinicalTemplateCatalog.buildBlankDiseaseCategories(cleanName)
                )
            }
            val next = _departments.value.map { dept ->
                if (dept.id == targetDeptId) dept.copy(diseases = dept.diseases + created) else dept
            }
            saveToDiskLocked(app, next)
            _departments.value = next
            return created
        }
    }

    fun renameDisease(context: Context, deptId: String, diseaseId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        updateTree(context) { list ->
            list.map { dept ->
                if (dept.id != deptId) dept
                else dept.copy(
                    diseases = dept.diseases.map { dis ->
                        if (dis.id == diseaseId) dis.copy(name = clean) else dis
                    }
                )
            }
        }
    }

    fun deleteDisease(context: Context, deptId: String, diseaseId: String) {
        updateTree(context) { list ->
            list.map { dept ->
                if (dept.id != deptId) dept
                else {
                    val remaining = dept.diseases.filterNot { it.id == diseaseId }
                    dept.copy(
                        diseases = remaining.ifEmpty {
                            listOf(
                                DiseaseNode(
                                    id = "dis_${UUID.randomUUID().toString().take(8)}",
                                    name = "通用模板",
                                    isGeneral = true,
                                    categories = ClinicalTemplateCatalog.buildBlankDiseaseCategories("通用模板")
                                )
                            )
                        }
                    )
                }
            }
        }
    }

    /** 在某疾病谱下新增文书分类 */
    fun createDocCategory(
        context: Context,
        deptId: String,
        diseaseId: String,
        title: String,
        deadlineHint: String,
        stage: RecordStage
    ): DocCategoryNode {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val created = DocCategoryNode(
                id = "cat_${UUID.randomUUID().toString().take(8)}",
                title = title.trim().ifEmpty { "新文书分类" },
                deadlineHint = deadlineHint.trim(),
                stage = stage,
                blocks = emptyList()
            )
            val next = _departments.value.map { dept ->
                if (dept.id != deptId) dept
                else dept.copy(
                    diseases = dept.diseases.map { dis ->
                        if (dis.id != diseaseId) dis
                        else dis.copy(categories = dis.categories + created)
                    }
                )
            }
            saveToDiskLocked(app, next)
            _departments.value = next
            return created
        }
    }

    fun deleteDocCategory(context: Context, deptId: String, diseaseId: String, categoryId: String) {
        updateTree(context) { list ->
            list.map { dept ->
                if (dept.id != deptId) dept
                else dept.copy(
                    diseases = dept.diseases.map { dis ->
                        if (dis.id != diseaseId) dis
                        else {
                            val remaining = dis.categories.filterNot { it.id == categoryId }
                            if (remaining.isEmpty()) dis else dis.copy(categories = remaining)
                        }
                    }
                )
            }
        }
    }

    /** 在某文书分类下新增或更新模板块 */
    fun upsertBlockTemplate(
        context: Context,
        deptId: String,
        diseaseId: String,
        categoryId: String,
        blockId: String? = null,
        title: String,
        stage: RecordStage,
        promptText: String,
        prefillContent: Boolean = false
    ) {
        val cleanTitle = title.trim().ifEmpty { "模板块" }
        updateTree(context) { list ->
            list.map { dept ->
                if (dept.id != deptId) dept
                else dept.copy(
                    diseases = dept.diseases.map { dis ->
                        if (dis.id != diseaseId) dis
                        else dis.copy(
                            categories = dis.categories.map { cat ->
                                if (cat.id != categoryId) cat
                                else {
                                    val exists = blockId != null && cat.blocks.any { it.id == blockId }
                                    val nextBlocks = if (exists) {
                                        cat.blocks.map { b ->
                                            if (b.id == blockId) {
                                                b.copy(
                                                    title = cleanTitle,
                                                    stage = stage,
                                                    promptText = promptText,
                                                    prefillContent = prefillContent
                                                )
                                            } else b
                                        }
                                    } else {
                                        cat.blocks + BlockTemplateNode(
                                            id = "blk_${UUID.randomUUID().toString().take(8)}",
                                            title = cleanTitle,
                                            stage = stage,
                                            sectionKey = SectionKeys.FREE,
                                            promptText = promptText,
                                            prefillContent = prefillContent
                                        )
                                    }
                                    cat.copy(blocks = nextBlocks)
                                }
                            }
                        )
                    }
                )
            }
        }
    }

    fun deleteBlockTemplate(context: Context, deptId: String, diseaseId: String, categoryId: String, blockId: String) {
        updateTree(context) { list ->
            list.map { dept ->
                if (dept.id != deptId) dept
                else dept.copy(
                    diseases = dept.diseases.map { dis ->
                        if (dis.id != diseaseId) dis
                        else dis.copy(
                            categories = dis.categories.map { cat ->
                                if (cat.id != categoryId) cat
                                else cat.copy(blocks = cat.blocks.filterNot { it.id == blockId })
                            }
                        )
                    }
                )
            }
        }
    }

    fun exportToJson(): String = serializeDepartments(_departments.value).toString(2)

    fun importFromJson(context: Context, rawJson: String): Int {
        val parsed = migrateToSixStages(parseDepartments(rawJson))
        if (parsed.isEmpty()) return 0
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val byId = _departments.value.associateBy { it.id }.toMutableMap()
            parsed.forEach { byId[it.id] = it }
            val merged = byId.values.toList()
            saveToDiskLocked(app, merged)
            _departments.value = merged
            return parsed.size
        }
    }

    fun suggestedExportFileName(): String {
        val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        return "CareKey_模板库_$date.json"
    }

    /**
     * 向下兼容无损升级：
     *  1. 确保首位存在「通用科室」（不覆盖用户已自建的其他科室与病种）；
     *  2. 将旧版 3 阶段模板自动对齐到 6 栏目（入院/病程/评估/沟通/出院/其他），并补齐「其他文书」分类。
     */
    private fun migrateToSixStages(list: List<DepartmentNode>): List<DepartmentNode> {
        val withGeneral = if (list.any { it.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID }) {
            list
        } else {
            listOf(ClinicalTemplateCatalog.buildGeneralDepartment()) + list
        }
        return withGeneral.map { dept ->
            dept.copy(
                diseases = dept.diseases.map { dis ->
                    val upgradedCats = dis.categories.map { cat ->
                        val targetStage = when {
                            cat.title.contains("评估") && cat.stage == RecordStage.ADMISSION -> RecordStage.ASSESSMENT
                            cat.title.contains("沟通") && cat.stage != RecordStage.COMMUNICATION -> RecordStage.COMMUNICATION
                            cat.title.contains("出院") && cat.stage != RecordStage.DISCHARGE -> RecordStage.DISCHARGE
                            else -> cat.stage
                        }
                        val stageFixed = if (targetStage != cat.stage) {
                            cat.copy(
                                stage = targetStage,
                                blocks = cat.blocks.map { it.copy(stage = targetStage) }
                            )
                        } else {
                            cat
                        }
                        // 无损将旧版首次病程的「初步诊断与诊断依据」拆为独立的「初步诊断」+「诊断依据」（共 5 块）
                        if (stageFixed.stage == RecordStage.COURSE &&
                            stageFixed.title.contains("首次病程") &&
                            stageFixed.blocks.none { it.sectionKey == SectionKeys.PRELIM_DX }
                        ) {
                            val nextBlocks = stageFixed.blocks.toMutableList()
                            val dxIdx = nextBlocks.indexOfFirst {
                                it.sectionKey == SectionKeys.DX_BASIS || it.title.contains("诊断依据")
                            }
                            if (dxIdx >= 0) {
                                val oldDx = nextBlocks[dxIdx]
                                if (oldDx.title == "初步诊断与诊断依据") {
                                    nextBlocks[dxIdx] = oldDx.copy(title = "诊断依据")
                                }
                                nextBlocks.add(dxIdx, ClinicalTemplateCatalog.buildFirstCoursePrelimDxBlock(dis.id))
                            } else {
                                nextBlocks.add(ClinicalTemplateCatalog.buildFirstCoursePrelimDxBlock(dis.id))
                            }
                            stageFixed.copy(blocks = nextBlocks)
                        } else {
                            stageFixed
                        }
                    }
                    val hasDaily = upgradedCats.any { it.stage == RecordStage.COURSE && it.title.contains("日常") }
                    val withDaily = if (hasDaily) {
                        upgradedCats
                    } else {
                        val lastCourseIdx = upgradedCats.indexOfLast { it.stage == RecordStage.COURSE }
                        val dailyCat = ClinicalTemplateCatalog.buildDailyCourseCategory(dis.id)
                        if (lastCourseIdx >= 0) {
                            upgradedCats.toMutableList().apply { add(lastCourseIdx + 1, dailyCat) }
                        } else {
                            upgradedCats + dailyCat
                        }
                    }
                    val hasDisAssess = withDaily.any { it.stage == RecordStage.ASSESSMENT && it.title.contains("出院评估") }
                    val withDisAssess = if (hasDisAssess) {
                        withDaily
                    } else {
                        val lastAssessIdx = withDaily.indexOfLast { it.stage == RecordStage.ASSESSMENT }
                        val disAssessCat = ClinicalTemplateCatalog.buildDischargeAssessCategory(dis.id, dis.name)
                        if (lastAssessIdx >= 0) {
                            withDaily.toMutableList().apply { add(lastAssessIdx + 1, disAssessCat) }
                        } else {
                            withDaily + disAssessCat
                        }
                    }
                    val hasOther = withDisAssess.any { it.stage == RecordStage.OTHER }
                    val finalCats = if (hasOther) {
                        withDisAssess
                    } else {
                        withDisAssess + ClinicalTemplateCatalog.buildOtherCategory(dis.id)
                    }
                    // 对内置「通用科室 -> 通用模板」无损升级旧版残留心内科描述的出院宣教与全科骨架（不覆写用户自增分类）
                    if (dept.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID && dis.id == ClinicalTemplateCatalog.DISEASE_GENERAL_ID) {
                        val freshGeneral = ClinicalTemplateCatalog.buildGeneralDepartment().diseases.first()
                        val builtInIds = freshGeneral.categories.map { it.id }.toSet()
                        val customExtraCats = finalCats.filterNot { it.id in builtInIds }
                        val refreshedCats = finalCats.map { curCat ->
                            val freshCat = freshGeneral.categories.firstOrNull { it.id == curCat.id }
                            if (freshCat == null) curCat
                            else {
                                val hasLegacyCardioLeak = curCat.blocks.any {
                                    it.title.contains("动脉粥样硬化") || it.promptText.contains("再发缺血/心律失常/心衰/猝死") ||
                                        it.promptText.contains("心肺/颈静脉/水肿") || it.promptText.contains("胸痛/气促/出血")
                                }
                                if (hasLegacyCardioLeak) freshCat else curCat
                            }
                        }
                        val merged = refreshedCats.filter { it.id in builtInIds } + customExtraCats
                        dis.copy(categories = merged)
                    } else {
                        dis.copy(categories = finalCats)
                    }
                }
            )
        }
    }

    private fun deepCloneDisease(src: DiseaseNode, newName: String, isGeneral: Boolean): DiseaseNode {
        val newDisId = "dis_${UUID.randomUUID().toString().take(8)}"
        return DiseaseNode(
            id = newDisId,
            name = newName,
            isGeneral = isGeneral,
            categories = src.categories.map { cat ->
                DocCategoryNode(
                    id = "cat_${UUID.randomUUID().toString().take(8)}",
                    title = cat.title,
                    deadlineHint = cat.deadlineHint,
                    stage = cat.stage,
                    blocks = cat.blocks.map { b ->
                        BlockTemplateNode(
                            id = "blk_${UUID.randomUUID().toString().take(8)}",
                            title = b.title,
                            stage = b.stage,
                            sectionKey = b.sectionKey,
                            promptText = b.promptText,
                            prefillContent = b.prefillContent
                        )
                    }
                )
            }
        )
    }

    private fun updateTree(context: Context, transform: (List<DepartmentNode>) -> List<DepartmentNode>) {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val next = transform(_departments.value)
            saveToDiskLocked(app, next)
            _departments.value = next
        }
    }

    private fun serializeDepartments(list: List<DepartmentNode>): JSONArray {
        val root = JSONArray()
        list.forEach { dept ->
            val disArr = JSONArray()
            dept.diseases.forEach { dis ->
                val catArr = JSONArray()
                dis.categories.forEach { cat ->
                    val blkArr = JSONArray()
                    cat.blocks.forEach { b ->
                        blkArr.put(
                            JSONObject().apply {
                                put("id", b.id)
                                put("title", b.title)
                                put("stage", b.stage.id)
                                put("sectionKey", b.sectionKey)
                                put("promptText", b.promptText)
                                put("prefillContent", b.prefillContent)
                            }
                        )
                    }
                    catArr.put(
                        JSONObject().apply {
                            put("id", cat.id)
                            put("title", cat.title)
                            put("deadlineHint", cat.deadlineHint)
                            put("stage", cat.stage.id)
                            put("blocks", blkArr)
                        }
                    )
                }
                disArr.put(
                    JSONObject().apply {
                        put("id", dis.id)
                        put("name", dis.name)
                        put("isGeneral", dis.isGeneral)
                        put("categories", catArr)
                    }
                )
            }
            root.put(
                JSONObject().apply {
                    put("id", dept.id)
                    put("name", dept.name)
                    put("diseases", disArr)
                }
            )
        }
        return root
    }

    private fun parseDepartments(raw: String): List<DepartmentNode> = runCatching {
        val root = JSONArray(raw)
        buildList {
            for (i in 0 until root.length()) {
                val dObj = root.optJSONObject(i) ?: continue
                val dId = dObj.optString("id").ifBlank { "dept_$i" }
                val dName = dObj.optString("name").ifBlank { "未命名科室" }
                val disArr = dObj.optJSONArray("diseases") ?: JSONArray()
                val diseases = buildList {
                    for (j in 0 until disArr.length()) {
                        val disObj = disArr.optJSONObject(j) ?: continue
                        val disId = disObj.optString("id").ifBlank { "dis_${i}_$j" }
                        val disName = disObj.optString("name").ifBlank { "未命名病种" }
                        val isGeneral = disObj.optBoolean("isGeneral", false)
                        val catArr = disObj.optJSONArray("categories") ?: JSONArray()
                        val categories = buildList {
                            for (k in 0 until catArr.length()) {
                                val catObj = catArr.optJSONObject(k) ?: continue
                                val catId = catObj.optString("id").ifBlank { "cat_${j}_$k" }
                                val catTitle = catObj.optString("title").ifBlank { "未命名文书" }
                                val deadline = catObj.optString("deadlineHint", "")
                                val catStage = RecordStage.fromId(catObj.optString("stage"))
                                val blkArr = catObj.optJSONArray("blocks") ?: JSONArray()
                                val blocks = buildList {
                                    for (m in 0 until blkArr.length()) {
                                        val bObj = blkArr.optJSONObject(m) ?: continue
                                        add(
                                            BlockTemplateNode(
                                                id = bObj.optString("id").ifBlank { "blk_${k}_$m" },
                                                title = bObj.optString("title").ifBlank { "分块" },
                                                stage = RecordStage.fromId(bObj.optString("stage").ifBlank { catStage.id }),
                                                sectionKey = bObj.optString("sectionKey", ""),
                                                promptText = bObj.optString("promptText", ""),
                                                prefillContent = bObj.optBoolean("prefillContent", false)
                                            )
                                        )
                                    }
                                }
                                add(DocCategoryNode(catId, catTitle, deadline, catStage, blocks))
                            }
                        }
                        add(DiseaseNode(disId, disName, isGeneral, categories))
                    }
                }
                if (diseases.isNotEmpty()) {
                    add(DepartmentNode(dId, dName, diseases))
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun loadFromDiskLocked(context: Context): List<DepartmentNode> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return runCatching {
            parseDepartments(file.readText(Charsets.UTF_8))
        }.onFailure {
            Log.e(TAG, "Failed to load template tree", it)
        }.getOrDefault(emptyList())
    }

    private fun saveToDiskLocked(context: Context, list: List<DepartmentNode>) {
        runCatching {
            val target = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            val payload = serializeDepartments(list).toString()
            tmp.writeText(payload, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(payload, Charsets.UTF_8)
                tmp.delete()
            }
        }.onFailure {
            Log.e(TAG, "Failed to save template tree", it)
        }
    }
}
