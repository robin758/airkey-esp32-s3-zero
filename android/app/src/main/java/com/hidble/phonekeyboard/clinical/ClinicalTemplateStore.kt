package com.hidble.phonekeyboard.clinical

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class TemplateImportConflictPolicy {
    OVERWRITE,
    COPY_AS_NEW
}

data class TemplateImportPreview(
    val departments: List<DepartmentNode>,
    val conflictingDeptNames: List<String>
)

/**
 * 统一三层可编辑临床模板库持久层（airkey_template_tree_v1.json）：
 *   科室（DepartmentNode）
 *     → 疾病谱（DiseaseNode，每科室默认首位带「通用模板」）
 *       → 文书分类（DocCategoryNode）
 *         → 分块模板（BlockTemplateNode）
 *
 * 支持：
 *  - 新建/重命名/删除科室、疾病谱、文书分类与模板块；
 *  - 以任意已有科室或疾病谱为蓝本，一键深拷贝衍生出新科室或新疾病谱模板；
 *  - SAF 零权限 JSON 导出备份与导入合并；
 *  - 默认仅内置「通用科室 → 通用模板」全科标准模板，不删用户自建科室。
 */
object ClinicalTemplateStore {

    private const val TAG = "ClinicalTemplateStore"
    private const val FILE_NAME = "airkey_template_tree_v1.json"
    private const val CURRENT_SCHEMA_VERSION = 6
    private const val MAX_IMPORT_JSON_BYTES = 5 * 1024 * 1024
    private const val MAX_CORRUPT_BACKUPS = 3

    private val lock = Any()
    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "airkey-template-io").apply { isDaemon = false }
    }
    private var writeGeneration = 0L
    private var initialized = false
    private val _departments = MutableStateFlow<List<DepartmentNode>>(emptyList())
    val departments: StateFlow<List<DepartmentNode>> = _departments.asStateFlow()
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private data class DiskLoadResult(
        val schemaVersion: Int,
        val departments: List<DepartmentNode>,
        val fileAbsent: Boolean
    )

    fun initialize(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (initialized) return
            initialized = true
            val loaded = loadFromDiskLocked(app)
            val list = if (loaded == null) {
                // 文件存在但解析损坏：已保留 .corrupt.<ts>.bak 备份，内存中用默认模板兜底但不立即覆写损坏原文件
                ClinicalTemplateCatalog.buildDefaultDepartments()
            } else if (loaded.departments.isEmpty()) {
                val defaults = ClinicalTemplateCatalog.buildDefaultDepartments()
                if (loaded.fileAbsent) {
                    saveToDiskLocked(app, defaults)
                }
                defaults
            } else if (loaded.schemaVersion < CURRENT_SCHEMA_VERSION) {
                val migrated = migrateLocalTemplates(loaded.departments, loaded.schemaVersion)
                saveToDiskLocked(app, migrated)
                migrated
            } else {
                loaded.departments
            }
            _departments.value = list
        }
    }

    /** 退出或退后台前等待后台模板落盘完成 */
    fun flushSync(timeoutMs: Long = 2000L) {
        runCatching { ioExecutor.submit {}.get(timeoutMs, TimeUnit.MILLISECONDS) }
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

    fun renameDocCategory(
        context: Context,
        deptId: String,
        diseaseId: String,
        categoryId: String,
        newTitle: String,
        newDeadlineHint: String? = null
    ) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        updateTree(context) { list ->
            list.map { dept ->
                if (dept.id != deptId) dept
                else dept.copy(
                    diseases = dept.diseases.map { dis ->
                        if (dis.id != diseaseId) dis
                        else dis.copy(
                            categories = dis.categories.map { cat ->
                                if (cat.id != categoryId) cat
                                else cat.copy(
                                    title = clean,
                                    deadlineHint = newDeadlineHint?.trim() ?: cat.deadlineHint
                                )
                            }
                        )
                    }
                )
            }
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
        prefillContent: Boolean = false,
        aiSceneMode: String = AiSceneModes.AUTO,
        aiContextFlags: List<String> = emptyList()
    ) {
        val cleanTitle = title.trim().ifEmpty { "模板块" }
        val cleanAiMode = AiSceneModes.normalize(aiSceneMode)
        val cleanAiFlags = AiContextFlags.sanitize(aiContextFlags)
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
                                                    prefillContent = prefillContent,
                                                    aiSceneMode = cleanAiMode,
                                                    aiContextFlags = cleanAiFlags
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
                                            prefillContent = prefillContent,
                                            aiSceneMode = cleanAiMode,
                                            aiContextFlags = cleanAiFlags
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

    fun exportToJson(): String = serializeEnvelope(_departments.value).toString(2)

    /** 纯函数解析并预处理待导入模板列表（不凭空注入通用科室、同级 ID 去重、自动升级旧默认现病史/病例特点） */
    internal fun prepareImportDepartments(rawJson: String): List<DepartmentNode> {
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_IMPORT_JSON_BYTES) {
            throw IllegalArgumentException("模板文件超过 5 MB 大小上限")
        }
        val (schemaVersion, parsedRaw) = parseDepartmentsWithVersionStrict(rawJson)
        if (parsedRaw.isEmpty()) {
            throw IllegalArgumentException("模板 JSON 中未包含有效的科室与病种数据")
        }
        val stageMigrated = if (schemaVersion < 2) {
            migrateToSixStages(parsedRaw, ensureGeneralDepartment = false)
        } else {
            parsedRaw
        }
        val upgraded = if (schemaVersion < CURRENT_SCHEMA_VERSION) {
            upgradeLegacyHpiAndCaseSummaryTemplates(stageMigrated)
        } else {
            stageMigrated
        }
        return deduplicateTemplateIds(upgraded)
    }

    /** 严格解析并预检待导入模板 JSON（限 5MB、解析异常显式上抛、检测同名/同 ID 科室冲突） */
    fun previewImportFromJson(context: Context, rawJson: String): TemplateImportPreview {
        val parsed = prepareImportDepartments(rawJson)
        val app = context.applicationContext
        initialize(app)
        val (existingIds, existingNames) = synchronized(lock) {
            _departments.value.map { it.id }.toSet() to _departments.value.map { it.name.trim() }.toSet()
        }
        val conflicts = parsed.filter { it.id in existingIds || it.name.trim() in existingNames }
            .map { it.name }
            .distinct()
        return TemplateImportPreview(departments = parsed, conflictingDeptNames = conflicts)
    }

    /** 提交已预检的模板导入，支持按冲突策略覆盖或另存为副本 */
    fun commitImport(
        context: Context,
        departments: List<DepartmentNode>,
        policy: TemplateImportConflictPolicy = TemplateImportConflictPolicy.OVERWRITE
    ): Int {
        if (departments.isEmpty()) return 0
        val safeIncoming = deduplicateTemplateIds(departments)
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val byId = _departments.value.associateBy { it.id }.toMutableMap()
            var importedCount = 0
            safeIncoming.forEach { dept ->
                val sameNameExistingId = byId.values.firstOrNull { it.name.trim() == dept.name.trim() }?.id
                val existingId = when {
                    byId.containsKey(dept.id) -> dept.id
                    sameNameExistingId != null -> sameNameExistingId
                    else -> null
                }
                if (existingId == null) {
                    byId[dept.id] = dept
                    importedCount++
                } else if (policy == TemplateImportConflictPolicy.OVERWRITE) {
                    if (existingId != dept.id) byId.remove(existingId)
                    byId[dept.id] = dept
                    importedCount++
                } else {
                    val copy = deepCloneDepartmentAsCopy(dept)
                    byId[copy.id] = copy
                    importedCount++
                }
            }
            val merged = byId.values.toList()
            saveToDiskLocked(app, merged)
            _departments.value = merged
            return importedCount
        }
    }

    fun importFromJson(
        context: Context,
        rawJson: String,
        policy: TemplateImportConflictPolicy = TemplateImportConflictPolicy.OVERWRITE
    ): Int {
        val preview = previewImportFromJson(context, rawJson)
        return commitImport(context, preview.departments, policy)
    }

    private fun deepCloneDepartmentAsCopy(src: DepartmentNode): DepartmentNode {
        val newDeptId = "dept_${UUID.randomUUID().toString().take(8)}"
        val copyName = if (src.name.endsWith("（导入副本）")) src.name else "${src.name}（导入副本）"
        return DepartmentNode(
            id = newDeptId,
            name = copyName,
            diseases = src.diseases.map { deepCloneDisease(it, it.name, it.isGeneral) }
        )
    }

    fun suggestedExportFileName(): String {
        val date = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        return "Airkey_模板库_$date.json"
    }

    /**
     * 本地模板库版本迁移：
     *  - v1 → v2：补齐通用科室与 6 栏目结构；
     *  - v2 → v3：自动移除旧版内置心血管内科（dept_cardiology），完整保留通用科室与用户自建科室；
     *  - v3 → v4：为未手改的旧版默认「现病史」补齐一般情况常规模板、为首次病程「病例特点」补齐 2–3 行查体概括模板。
     */
    internal fun migrateLocalTemplates(
        list: List<DepartmentNode>,
        fromSchemaVersion: Int
    ): List<DepartmentNode> {
        val afterStage = if (fromSchemaVersion < 2) {
            migrateToSixStages(list, ensureGeneralDepartment = true)
        } else {
            list
        }
        val afterPrune = if (fromSchemaVersion < 3) {
            afterStage.filterNot { it.id == ClinicalTemplateCatalog.LEGACY_DEPT_CARDIO_ID }
        } else {
            afterStage
        }
        val withGeneral = if (afterPrune.any { it.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID }) {
            afterPrune
        } else {
            listOf(ClinicalTemplateCatalog.buildGeneralDepartment()) + afterPrune
        }
        val afterV4 = if (fromSchemaVersion < 4) {
            upgradeLegacyHpiAndCaseSummaryTemplates(withGeneral)
        } else {
            withGeneral
        }
        return if (fromSchemaVersion < 6) {
            upgradeLegacyPrefilledFirstCoursePlan(afterV4)
        } else {
            afterV4
        }
    }

    /** v5 → v6 无损迁移：将未手改的内置默认预填首程「诊疗计划」切换为默认留空（保留通用底稿供一键填入），绝不覆盖用户自定义模板 */
    private fun upgradeLegacyPrefilledFirstCoursePlan(list: List<DepartmentNode>): List<DepartmentNode> =
        list.map { dept ->
            dept.copy(
                diseases = dept.diseases.map { dis ->
                    dis.copy(
                        categories = dis.categories.map { cat ->
                            if (cat.stage != RecordStage.COURSE || !cat.title.contains("首次病程")) cat
                            else {
                                val upgradedBlocks = cat.blocks.map { blk ->
                                    val isUntouchedDefaultPlan = (blk.sectionKey == SectionKeys.PLAN || blk.title == "诊疗计划") &&
                                        blk.prefillContent &&
                                        blk.promptText.startsWith("1. 护理与监测：二级护理，清淡易消化饮食")
                                    if (isUntouchedDefaultPlan) blk.copy(prefillContent = false) else blk
                                }
                                if (upgradedBlocks == cat.blocks) cat else cat.copy(blocks = upgradedBlocks)
                            }
                        }
                    )
                }
            )
        }

    /** v3 → v4 无损迁移：仅升级仍与旧版默认完全一致的现病史与病例特点模板，绝不覆盖用户自定义模板 */
    private fun upgradeLegacyHpiAndCaseSummaryTemplates(list: List<DepartmentNode>): List<DepartmentNode> =
        list.map { dept ->
            dept.copy(
                diseases = dept.diseases.map { dis ->
                    dis.copy(
                        categories = dis.categories.map { cat ->
                            val upgradedBlocks = cat.blocks.map { blk ->
                                val upgradedPrompt = ClinicalTemplateCatalog.upgradeLegacyBlockTemplateHint(
                                    sectionKey = blk.sectionKey,
                                    title = blk.title,
                                    rawHint = blk.promptText
                                )
                                if (upgradedPrompt != blk.promptText) blk.copy(promptText = upgradedPrompt) else blk
                            }
                            if (upgradedBlocks == cat.blocks) cat else cat.copy(blocks = upgradedBlocks)
                        }
                    )
                }
            )
        }

    /**
     * 向下兼容无损升级：
     *  1. 确保首位存在「通用科室」（不覆盖用户已自建的其他科室与病种）；
     *  2. 将旧版 3 阶段模板自动对齐到 6 栏目（入院/病程/评估/沟通/出院/其他），严格区分「出院评估(评估)」与「出院记录(出院)」；
     *  3. 自动清洗早期版本误迁移造成的重复「出院评估」节点并升级其 sectionKey 为 DISCHARGE_ASSESS。
     */
    private fun migrateToSixStages(
        list: List<DepartmentNode>,
        ensureGeneralDepartment: Boolean = true
    ): List<DepartmentNode> {
        val withGeneral = if (!ensureGeneralDepartment || list.any { it.id == ClinicalTemplateCatalog.DEPT_GENERAL_ID }) {
            list
        } else {
            listOf(ClinicalTemplateCatalog.buildGeneralDepartment()) + list
        }
        return withGeneral.map { dept ->
            dept.copy(
                diseases = dept.diseases.map { dis ->
                    val upgradedCats = dis.categories.map { cat ->
                        val isAssess = cat.title.contains("评估")
                        val isComm = cat.title.contains("沟通")
                        val targetStage = when {
                            isAssess && (cat.stage == RecordStage.ADMISSION || (cat.title.contains("出院评估") && cat.stage == RecordStage.DISCHARGE)) ->
                                RecordStage.ASSESSMENT
                            isComm && cat.stage != RecordStage.COMMUNICATION ->
                                RecordStage.COMMUNICATION
                            cat.title.contains("出院") && !isAssess && !isComm && cat.stage != RecordStage.DISCHARGE ->
                                RecordStage.DISCHARGE
                            else -> cat.stage
                        }
                        val fixedBlocks = cat.blocks.map { blk ->
                            val fixedKey = if (cat.title.contains("出院评估") && blk.sectionKey == SectionKeys.ADMISSION_ASSESS) {
                                SectionKeys.DISCHARGE_ASSESS
                            } else {
                                blk.sectionKey
                            }
                            if (targetStage != blk.stage || fixedKey != blk.sectionKey) {
                                blk.copy(stage = targetStage, sectionKey = fixedKey)
                            } else {
                                blk
                            }
                        }
                        val stageFixed = if (targetStage != cat.stage || fixedBlocks != cat.blocks) {
                            cat.copy(stage = targetStage, blocks = fixedBlocks)
                        } else {
                            cat
                        }
                        // 1. 首次病程无损升级：补齐独立「初步诊断」，并将旧版纯提示「诊疗计划」升级为默认预填正文模板（用户已手改过则保留）
                        val afterFirstCourse = if (stageFixed.stage == RecordStage.COURSE && stageFixed.title.contains("首次病程")) {
                            val nextBlocks = stageFixed.blocks.toMutableList()
                            if (nextBlocks.none { it.sectionKey == SectionKeys.PRELIM_DX }) {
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
                            }
                            val summaryIdx = nextBlocks.indexOfFirst { it.sectionKey == SectionKeys.CASE_SUMMARY || it.title == "病例特点" }
                            if (summaryIdx >= 0) {
                                val curSummary = nextBlocks[summaryIdx]
                                val isLegacyCaseSummary = ClinicalTemplateCatalog.isLegacyDefaultCaseSummaryPrompt(curSummary.promptText) ||
                                    (curSummary.promptText.contains("查体概括常规模板：") &&
                                        curSummary.promptText.contains("心肺腹与双下肢常规概括") &&
                                        !curSummary.promptText.contains("头颅无畸形"))
                                if (isLegacyCaseSummary) {
                                    nextBlocks[summaryIdx] = curSummary.copy(promptText = ClinicalTemplateCatalog.DEFAULT_CASE_SUMMARY_PROMPT)
                                }
                            }
                            val planIdx = nextBlocks.indexOfFirst { it.sectionKey == SectionKeys.PLAN || it.title == "诊疗计划" }
                            if (planIdx >= 0) {
                                val curPlan = nextBlocks[planIdx]
                                val isLegacyHintOnly = !curPlan.prefillContent && (
                                    curPlan.promptText.startsWith("按顺序写明：") ||
                                        curPlan.promptText.startsWith("1. 护理监护饮食（") ||
                                        curPlan.promptText.startsWith("1. 一级护理、心电监护、半坐位")
                                    )
                                if (isLegacyHintOnly) {
                                    nextBlocks[planIdx] = ClinicalTemplateCatalog.buildFirstCoursePlanBlock(dis.id).copy(id = curPlan.id)
                                }
                            }
                            stageFixed.copy(blocks = nextBlocks)
                        } else {
                            stageFixed
                        }

                        // 2. 主治/主任查房记录无损升级：拆出独立空白「辅助检查」并为「症状与查体」提供默认预填底稿（保留用户自定义块）
                        val afterWardRound = if (afterFirstCourse.stage == RecordStage.COURSE &&
                            afterFirstCourse.title.contains("查房") &&
                            afterFirstCourse.blocks.none { it.sectionKey == SectionKeys.ROUND_LABS } &&
                            afterFirstCourse.blocks.any { it.title == "查房 · 症状、查体与新辅检" }
                        ) {
                            val fresh = ClinicalTemplateCatalog.buildWardRoundCategory(dis.id, dis.name)
                            val legacyBuiltInTitles = setOf(
                                "查房 · 症状、查体与新辅检",
                                "查房 · 病情分析与诊断依据",
                                "查房 · 鉴别诊断（递进更新）",
                                "查房 · 诊疗计划"
                            )
                            val userExtraBlocks = afterFirstCourse.blocks.filterNot { it.title in legacyBuiltInTitles }
                            afterFirstCourse.copy(blocks = fresh.blocks + userExtraBlocks)
                        } else {
                            afterFirstCourse
                        }

                        // 3. 日常病程记录无损升级：拆为「症状与体征(预填底稿) + 辅助检查(留空) + 病情分析与诊疗计划」（保留用户自定义块）
                        val afterDaily = if (afterWardRound.stage == RecordStage.COURSE &&
                            afterWardRound.title.contains("日常") &&
                            afterWardRound.blocks.none { it.sectionKey == SectionKeys.ROUND_LABS } &&
                            afterWardRound.blocks.any { it.title == "日常 · 症状体征与新辅检" }
                        ) {
                            val fresh = ClinicalTemplateCatalog.buildDailyCourseCategory(dis.id)
                            val legacyBuiltInTitles = setOf("日常 · 症状体征与新辅检", "日常 · 病情分析与处理")
                            val userExtraBlocks = afterWardRound.blocks.filterNot { it.title in legacyBuiltInTitles }
                            afterWardRound.copy(blocks = fresh.blocks + userExtraBlocks)
                        } else {
                            afterWardRound
                        }

                        // 4. 医患沟通记录与评估模板无损升级：将未手改的旧版默认沟通/评估底稿同步至心内+国家病历规范最新版（绝不覆写用户自定义文案）
                        val afterComm = if (afterDaily.stage == RecordStage.COMMUNICATION && afterDaily.title.contains("沟通")) {
                            val freshComm = ClinicalTemplateCatalog.buildCommunicationCategory(dis.id).blocks
                            val upgradedCommBlocks = afterDaily.blocks.map { blk ->
                                val isLegacyBuiltInComm = (!blk.prefillContent && (
                                    blk.promptText.startsWith("每次必写：") ||
                                        blk.promptText.startsWith("提示：实际时间与")
                                    )) || (
                                    blk.promptText.startsWith("沟通时间：___年___月___日 ___:___    沟通对象：【患者本人 / 家属（关系：___）】") &&
                                        !blk.promptText.contains("患方签名：")
                                    )
                                val matchedFresh = when {
                                    blk.id.endsWith("_comm_1") || blk.title.contains("入院首次") -> freshComm.getOrNull(0)
                                    blk.id.endsWith("_comm_2") || blk.title.contains("结果回报") -> freshComm.getOrNull(1)
                                    blk.id.endsWith("_comm_3") || blk.title.contains("病情变化") -> freshComm.getOrNull(2)
                                    blk.id.endsWith("_comm_4") || blk.title.contains("出院前") -> freshComm.getOrNull(3)
                                    else -> null
                                }
                                if (matchedFresh != null && isLegacyBuiltInComm) {
                                    matchedFresh.copy(id = blk.id, title = blk.title)
                                } else if (matchedFresh != null && blk.sectionKey == SectionKeys.COMM && matchedFresh.sectionKey != SectionKeys.COMM) {
                                    blk.copy(sectionKey = matchedFresh.sectionKey)
                                } else {
                                    blk
                                }
                            }
                            if (upgradedCommBlocks == afterDaily.blocks) afterDaily else afterDaily.copy(blocks = upgradedCommBlocks)
                        } else if (afterDaily.stage == RecordStage.ASSESSMENT) {
                            val freshCat = if (afterDaily.title.contains("出院")) {
                                ClinicalTemplateCatalog.buildDischargeAssessCategory(dis.id, dis.name)
                            } else {
                                ClinicalTemplateCatalog.buildAdmissionAssessCategory(dis.id, dis.name)
                            }
                            val freshBlk = freshCat.blocks.firstOrNull()
                            val upgradedAssessBlocks = afterDaily.blocks.map { blk ->
                                val isLegacyAssess = freshBlk != null &&
                                    blk.promptText.startsWith("提示（") &&
                                    !blk.promptText.contains("概况：")
                                if (isLegacyAssess && freshBlk != null) {
                                    freshBlk.copy(id = blk.id, title = blk.title)
                                } else blk
                            }
                            if (upgradedAssessBlocks == afterDaily.blocks) afterDaily else afterDaily.copy(blocks = upgradedAssessBlocks)
                        } else {
                            afterDaily
                        }

                        // 5. 出院记录无损升级：将未手改的旧版「出院 · 出院情况与医嘱」纯提示语升级为预设可编辑底稿（保留用户自改内容）
                        val afterDischarge = if (afterComm.stage == RecordStage.DISCHARGE && afterComm.title.contains("出院记录")) {
                            val freshOrders = ClinicalTemplateCatalog.buildDischargeOrdersBlock(dis.id)
                            val upgradedDisBlocks = afterComm.blocks.map { blk ->
                                val isLegacyOrders = (blk.sectionKey == SectionKeys.DISCHARGE_ORDERS || blk.title.contains("出院情况与医嘱")) &&
                                    !blk.prefillContent &&
                                    blk.promptText.startsWith("提示：\n出院情况")
                                if (isLegacyOrders) {
                                    freshOrders.copy(id = blk.id, title = blk.title)
                                } else {
                                    blk
                                }
                            }
                            if (upgradedDisBlocks == afterComm.blocks) afterComm else afterComm.copy(blocks = upgradedDisBlocks)
                        } else {
                            afterComm
                        }

                        // 块级 id 去重防护，避免异常数据导致 LazyColumn 重复 Key 闪退
                        val seenBlkIds = HashSet<String>()
                        val uniqueBlocks = afterDischarge.blocks.filter { seenBlkIds.add(it.id) }
                        if (uniqueBlocks.size == afterDischarge.blocks.size) afterDischarge else afterDischarge.copy(blocks = uniqueBlocks)
                    }

                    // 去重：清除因旧版迁移 Bug 反复生成的同 id 或重复「出院评估」分类（按出现顺序保留第一份）
                    val seenCatIds = HashSet<String>()
                    var seenDischargeAssess = false
                    val dedupedCats = upgradedCats.filter { cat ->
                        val isDisAssess = cat.stage == RecordStage.ASSESSMENT && cat.title.contains("出院评估")
                        if (isDisAssess) {
                            if (seenDischargeAssess) return@filter false
                            seenDischargeAssess = true
                        }
                        seenCatIds.add(cat.id)
                    }

                    val hasDaily = dedupedCats.any { it.stage == RecordStage.COURSE && it.title.contains("日常") }
                    val withDaily = if (hasDaily) {
                        dedupedCats
                    } else {
                        val lastCourseIdx = dedupedCats.indexOfLast { it.stage == RecordStage.COURSE }
                        val dailyCat = ClinicalTemplateCatalog.buildDailyCourseCategory(dis.id)
                        if (lastCourseIdx >= 0) {
                            dedupedCats.toMutableList().apply { add(lastCourseIdx + 1, dailyCat) }
                        } else {
                            dedupedCats + dailyCat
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
                            prefillContent = b.prefillContent,
                            aiSceneMode = b.aiSceneMode,
                            aiContextFlags = b.aiContextFlags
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
                                if (b.aiSceneMode != AiSceneModes.AUTO) {
                                    put("aiSceneMode", b.aiSceneMode)
                                }
                                if (b.aiContextFlags.isNotEmpty()) {
                                    put("aiContextFlags", JSONArray(b.aiContextFlags))
                                }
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

    private fun serializeEnvelope(list: List<DepartmentNode>): JSONObject = JSONObject().apply {
        put("schemaVersion", CURRENT_SCHEMA_VERSION)
        put("departments", serializeDepartments(list))
    }

    private fun parseDepartmentsArray(root: JSONArray): List<DepartmentNode> = buildList {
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
                                    val aiFlagsArr = bObj.optJSONArray("aiContextFlags")
                                    val aiFlags = buildList {
                                        if (aiFlagsArr != null) {
                                            for (f in 0 until aiFlagsArr.length()) {
                                                val s = aiFlagsArr.optString(f).trim()
                                                if (s.isNotEmpty()) add(s)
                                            }
                                        }
                                    }
                                    add(
                                        BlockTemplateNode(
                                            id = bObj.optString("id").ifBlank { "blk_${k}_$m" },
                                            title = bObj.optString("title").ifBlank { "分块" },
                                            stage = RecordStage.fromId(bObj.optString("stage").ifBlank { catStage.id }),
                                            sectionKey = bObj.optString("sectionKey", ""),
                                            promptText = bObj.optString("promptText", ""),
                                            prefillContent = bObj.optBoolean("prefillContent", false),
                                            aiSceneMode = AiSceneModes.normalize(bObj.optString("aiSceneMode", "")),
                                            aiContextFlags = AiContextFlags.sanitize(aiFlags)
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
    }.let(::deduplicateTemplateIds)

    /** 保证四层模板树同级节点 ID 唯一（保留首次出现的原 ID，碰撞项自动重签后缀），根绝 Compose Lazy key 重复崩溃 */
    internal fun deduplicateTemplateIds(list: List<DepartmentNode>): List<DepartmentNode> {
        fun nextUnique(rawId: String, seen: MutableSet<String>): String {
            val base = rawId.ifBlank { "node" }
            if (seen.add(base)) return base
            var seq = 2
            while (true) {
                val candidate = "${base}_dup$seq"
                if (seen.add(candidate)) return candidate
                seq++
            }
        }
        val deptSeen = HashSet<String>()
        return list.map { dept ->
            val disSeen = HashSet<String>()
            val uniqueDiseases = dept.diseases.map { dis ->
                val catSeen = HashSet<String>()
                val uniqueCategories = dis.categories.map { cat ->
                    val blkSeen = HashSet<String>()
                    val uniqueBlocks = cat.blocks.map { blk ->
                        val uid = nextUnique(blk.id, blkSeen)
                        if (uid == blk.id) blk else blk.copy(id = uid)
                    }
                    val uid = nextUnique(cat.id, catSeen)
                    if (uid == cat.id && uniqueBlocks === cat.blocks) cat else cat.copy(id = uid, blocks = uniqueBlocks)
                }
                val uid = nextUnique(dis.id, disSeen)
                if (uid == dis.id && uniqueCategories === dis.categories) dis else dis.copy(id = uid, categories = uniqueCategories)
            }
            val uid = nextUnique(dept.id, deptSeen)
            if (uid == dept.id && uniqueDiseases === dept.diseases) dept else dept.copy(id = uid, diseases = uniqueDiseases)
        }
    }

    /** 支持新版带 schemaVersion 的 JSONObject 与旧版裸 JSONArray；格式损坏直接抛出异常 */
    internal fun parseDepartmentsWithVersionStrict(raw: String): Pair<Int, List<DepartmentNode>> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("JSON 内容为空")
        return when {
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                val ver = obj.optInt("schemaVersion", 1)
                val arr = obj.optJSONArray("departments")
                    ?: throw IllegalArgumentException("缺少 departments 数组字段")
                ver to parseDepartmentsArray(arr)
            }
            trimmed.startsWith("[") -> {
                1 to parseDepartmentsArray(JSONArray(trimmed))
            }
            else -> throw IllegalArgumentException("模板 JSON 顶层必须是对象或数组")
        }
    }

    /** 返回 null 表示磁盘文件存在但 JSON 损坏（已备份 .corrupt.<ts>.bak） */
    private fun loadFromDiskLocked(context: Context): DiskLoadResult? {
        val file = File(context.filesDir, FILE_NAME)
        return try {
            val raw = com.hidble.phonekeyboard.AtomicTextFileIo.readUtf8(file)
            val (ver, parsed) = parseDepartmentsWithVersionStrict(raw)
            _loadError.value = null
            DiskLoadResult(schemaVersion = ver, departments = parsed, fileAbsent = false)
        } catch (_: FileNotFoundException) {
            _loadError.value = null
            DiskLoadResult(schemaVersion = CURRENT_SCHEMA_VERSION, departments = emptyList(), fileAbsent = true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load template tree, backing up corrupt file", e)
            val backup = com.hidble.phonekeyboard.AtomicTextFileIo.backupCorruptFile(context.filesDir, FILE_NAME, MAX_CORRUPT_BACKUPS)
            _loadError.value = if (backup != null) {
                "模板库文件读取异常，已自动备份原文件至 ${backup.name}"
            } else {
                "模板库文件读取异常（原始文件备份失败）"
            }
            null
        }
    }

    private fun saveToDiskLocked(context: Context, list: List<DepartmentNode>) {
        val app = context.applicationContext
        val snapshot = list.toList()
        val gen = ++writeGeneration
        ioExecutor.execute {
            val latest = synchronized(lock) { writeGeneration }
            if (gen < latest) return@execute
            runCatching {
                com.hidble.phonekeyboard.AtomicTextFileIo.writeUtf8(
                    File(app.filesDir, FILE_NAME),
                    serializeEnvelope(snapshot).toString()
                )
            }.onFailure {
                Log.e(TAG, "Failed to save template tree", it)
                _loadError.value = "模板库保存失败，请检查设备存储空间"
            }
        }
    }
}
