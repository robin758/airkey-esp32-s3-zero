package com.hidble.phonekeyboard.clinical

/**
 * 6 阶段病历文书栏目（首页顶部筛选胶囊：全部 / 入院 / 病程 / 评估 / 沟通 / 出院 / 其他），
 * 与模板库中的「病历文书分类」严格绑定，点「套用模板」自动跳转到对应分类。
 */
enum class RecordStage(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    ADMISSION("admission", "入院", "入院"),
    COURSE("course", "病程", "病程"),
    ASSESSMENT("assessment", "评估", "评估"),
    COMMUNICATION("communication", "沟通", "沟通"),
    DISCHARGE("discharge", "出院", "出院"),
    OTHER("other", "其他", "其他");

    /** 是否采用「按日期多条折叠卡片」模式（病程 / 评估 / 沟通 / 其他均支持按时间点新建多次记录） */
    val isDatedMultiRecord: Boolean
        get() = this == COURSE || this == ASSESSMENT || this == COMMUNICATION || this == OTHER

    /** 对应按日期记录的单次称呼（用于按钮、工具栏与抽屉文案） */
    val recordNoun: String
        get() = when (this) {
            COURSE -> "病程"
            ASSESSMENT -> "评估"
            COMMUNICATION -> "沟通"
            OTHER -> "文书"
            ADMISSION -> "入院"
            DISCHARGE -> "出院"
        }

    companion object {
        fun fromId(raw: String?): RecordStage = when (raw) {
            "admission" -> ADMISSION
            "course" -> COURSE
            "assessment" -> ASSESSMENT
            "communication" -> COMMUNICATION
            "discharge", "comm_discharge" -> DISCHARGE
            "other" -> OTHER
            else -> ADMISSION
        }
    }
}

/** 信息块语义键（用于按分块展示可折叠的质控避坑要点） */
object SectionKeys {
    const val CHIEF_COMPLAINT = "chief_complaint"
    const val HPI = "hpi"
    const val PAST_HISTORY = "past_history"
    const val PERSONAL_HISTORY = "personal_history"
    const val MARRIAGE_HISTORY = "marriage_history"
    const val FAMILY_HISTORY = "family_history"
    const val PE = "pe"
    const val LABS = "labs"
    const val PRELIM_DX = "prelim_dx"

    const val CASE_SUMMARY = "case_summary"
    const val DX_BASIS = "dx_basis"
    const val DDX = "ddx"
    const val PLAN = "plan"

    const val ROUND_SUBJ = "round_subj"
    const val ROUND_LABS = "round_labs"
    const val ROUND_ANALYSIS = "round_analysis"
    const val ROUND_DDX = "round_ddx"
    const val ROUND_PLAN = "round_plan"

    const val ADMISSION_ASSESS = "admission_assess"
    const val DISCHARGE_ASSESS = "discharge_assess"
    const val COMM = "comm"
    const val COMM_ADMIT = "comm_admit"
    const val COMM_DISCHARGE = "comm_discharge"

    const val DISCHARGE_ADMIT = "discharge_admit"
    const val DISCHARGE_COURSE = "discharge_course"
    const val DISCHARGE_ORDERS = "discharge_orders"
    const val HEALTH_EDU = "health_edu"

    const val FREE = ""
}

/**
 * 模板块 / 信息块可选 AI 场景角色（默认 AUTO 自动识别，也可在模板编辑页显式指定；ID 与 AI 配置页手风琴一致）
 */
object AiSceneModes {
    const val AUTO = "auto"
    const val QUICK = "quick"
    const val BLOCK_POLISH = "block"
    const val ADMISSION_SPLIT = "admission"
    const val FIRST_COURSE = "first_course"
    const val DX_BASIS = "dx_basis"
    const val DDX = "ddx"
    const val COURSE_ANALYSIS_PLAN = "course_analysis_plan"
    const val ASSESS_COMM = "assess_comm"
    const val DISCHARGE_COURSE = "discharge_course"

    data class Option(val id: String, val label: String, val shortLabel: String)

    val BLOCK_OPTIONS: List<Option> = listOf(
        Option(AUTO, "自动识别（默认）", "自动"),
        Option(BLOCK_POLISH, "② 通用单块润色", "② 通用润色"),
        Option(DX_BASIS, "⑤ 依诊断生成依据", "⑤ 诊断依据"),
        Option(DDX, "⑥ 鉴别诊断展开", "⑥ 鉴别诊断"),
        Option(COURSE_ANALYSIS_PLAN, "⑦ 查房/病程分析与计划", "⑦ 分析/计划"),
        Option(ASSESS_COMM, "⑧ 评估/医患沟通生成", "⑧ 评估/沟通"),
        Option(DISCHARGE_COURSE, "⑨ 出院诊疗经过汇总", "⑨ 诊疗经过")
    )

    fun normalize(raw: String?): String = when (raw?.trim()) {
        BLOCK_POLISH, DX_BASIS, DDX, COURSE_ANALYSIS_PLAN, ASSESS_COMM, DISCHARGE_COURSE -> raw.trim()
        else -> AUTO
    }

    fun shortLabelOf(id: String): String =
        BLOCK_OPTIONS.firstOrNull { it.id == id }?.shortLabel ?: "自动"
}

/**
 * 模板块 / 信息块可选额外自动带入的患者上下文（默认留空，按场景自动决定；勾选后 AI 请求自动附带对应资料）
 */
object AiContextFlags {
    const val ADMISSION = "admission"
    const val PRELIM_DX = "prelim_dx"
    const val FIRST_COURSE = "first_course"
    const val SAME_GROUP = "same_group"
    const val ALL_COURSES = "all_courses"
    const val DISCHARGE_RECORD = "discharge_record"

    data class Option(val id: String, val label: String, val desc: String)

    val ALL_OPTIONS: List<Option> = listOf(
        Option(ADMISSION, "入院记录", "患者入院各分块或入院语音采集内容"),
        Option(PRELIM_DX, "初步诊断", "首程/入院最新确认的初步诊断"),
        Option(FIRST_COURSE, "首次病程基线", "首次病程记录汇总（无首程则回退入院）"),
        Option(SAME_GROUP, "本次同组其他分块", "同一次病程/评估/沟通/文书下已填的其他块"),
        Option(ALL_COURSES, "全部病程时间轴", "首程 + 历次查房与日常病程完整演变"),
        Option(DISCHARGE_RECORD, "出院记录汇总", "已录入的出院诊疗经过、出院情况与医嘱")
    )

    val VALID_IDS: Set<String> = ALL_OPTIONS.map { it.id }.toSet()

    fun sanitize(raw: List<String>): List<String> =
        raw.map { it.trim() }.filter { it in VALID_IDS }.distinct()
}

/**
 * 三层可编辑模板库节点模型：
 *   DepartmentNode（科室）
 *     └── DiseaseNode（疾病谱，含「通用」）
 *           └── DocCategoryNode（病历文书分类，如入院记录/首次病程/查房/入院评估/医患沟通/出院记录）
 *                 └── BlockTemplateNode（具体分块模板：默认作为上方参考提示，正文框保持空白供语音录入；
 *                                       出院健康宣教类固定宣教文本可标记 prefillContent = true 直接预填正文）
 */
data class BlockTemplateNode(
    val id: String,
    val title: String,
    val stage: RecordStage,
    val sectionKey: String = SectionKeys.FREE,
    val promptText: String,
    val prefillContent: Boolean = false,
    val aiSceneMode: String = AiSceneModes.AUTO,
    val aiContextFlags: List<String> = emptyList()
)

data class DocCategoryNode(
    val id: String,
    val title: String,
    val deadlineHint: String = "",
    val stage: RecordStage = RecordStage.ADMISSION,
    val blocks: List<BlockTemplateNode> = emptyList()
)

data class DiseaseNode(
    val id: String,
    val name: String,
    val isGeneral: Boolean = false,
    val categories: List<DocCategoryNode> = emptyList()
)

data class DepartmentNode(
    val id: String,
    val name: String,
    val diseases: List<DiseaseNode> = emptyList()
)
