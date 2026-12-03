package com.hidble.phonekeyboard.clinical

/**
 * 精简后的 3 阶段文书分组（首页顶部胶囊：全部 / 入院 / 病程 / 出院与沟通）。
 */
enum class RecordStage(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    ADMISSION("admission", "入院", "入院"),
    COURSE("course", "病程", "病程"),
    COMM_DISCHARGE("comm_discharge", "出院与沟通", "出院沟通");

    companion object {
        fun fromId(raw: String?): RecordStage = when (raw) {
            "admission" -> ADMISSION
            "course" -> COURSE
            "comm_discharge" -> COMM_DISCHARGE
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
    const val ROUND_ANALYSIS = "round_analysis"
    const val ROUND_DDX = "round_ddx"
    const val ROUND_PLAN = "round_plan"

    const val ADMISSION_ASSESS = "admission_assess"
    const val COMM = "comm"

    const val DISCHARGE_ADMIT = "discharge_admit"
    const val DISCHARGE_COURSE = "discharge_course"
    const val DISCHARGE_ORDERS = "discharge_orders"
    const val HEALTH_EDU = "health_edu"

    const val FREE = ""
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
    val prefillContent: Boolean = false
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
