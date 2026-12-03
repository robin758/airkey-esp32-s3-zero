package com.hidble.phonekeyboard.clinical

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 临床文书阶段分组（工作台筛选胶囊 & 安全发送边界）。
 * RETROSPECTIVE 标记 sendableToHis = false，绝不参与整段/批量发入医院 HIS。
 */
enum class RecordStage(
    val id: String,
    val label: String,
    val shortLabel: String,
    val sendableToHis: Boolean
) {
    ADMISSION("admission", "初始与入院", "入院", true),
    COURSE("course", "病程查房", "病程", true),
    COMM_DISCHARGE("comm_discharge", "沟通与出院", "沟通出院", true),
    RETROSPECTIVE("retrospective", "学习复盘", "复盘", false);

    companion object {
        fun fromId(raw: String?): RecordStage =
            entries.firstOrNull { it.id == raw } ?: ADMISSION
    }
}

/** 信息块语义槽位键（用于跨文书自动复用、动态快捷短语与定向质控校验） */
object SectionKeys {
    const val CHIEF_COMPLAINT = "chief_complaint"
    const val HPI = "hpi"
    const val PAST_HISTORY = "past_history"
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

    const val RETRO_NOTE = "retro_note"
    const val FREE = ""
}

/** 住院核心文书类型（含国家/临床常规时限提示） */
enum class DocumentType(
    val id: String,
    val title: String,
    val subtitle: String,
    val deadlineHint: String,
    val stage: RecordStage
) {
    ADMISSION_NOTE(
        id = "admission_note",
        title = "入院记录",
        subtitle = "主诉 / 现病史 / 既往个人家族史 / 查体 / 辅检 / 初诊",
        deadlineHint = "入院后24小时内完成",
        stage = RecordStage.ADMISSION
    ),
    FIRST_COURSE(
        id = "first_course",
        title = "首次病程记录",
        subtitle = "病例特点 / 条列诊断依据 / 鉴别诊断 / 诊疗计划",
        deadlineHint = "入院后8小时内完成 · 质控重点",
        stage = RecordStage.COURSE
    ),
    WARD_ROUND(
        id = "ward_round",
        title = "主治 / 主任查房记录",
        subtitle = "症状查体变化 / 病情分析 / 递进鉴别 / 计划调整",
        deadlineHint = "主治48h / 主任72h内完成",
        stage = RecordStage.COURSE
    ),
    ADMISSION_ASSESS(
        id = "admission_assess",
        title = "入院评估",
        subtitle = "诊断评估 / 诊疗计划评估 / 疗效评估 / 预后评估",
        deadlineHint = "入院当天完成",
        stage = RecordStage.ADMISSION
    ),
    COMM_ADMISSION(
        id = "comm_admission",
        title = "医患沟通 · 入院首次谈话",
        subtitle = "病情 / 方案风险及替代 / 费用区间 / 患方意见",
        deadlineHint = "入院时完成双方签署",
        stage = RecordStage.COMM_DISCHARGE
    ),
    COMM_RESULT(
        id = "comm_result",
        title = "医患沟通 · 结果回报 / 方案明确",
        subtitle = "新结果意义 / 后续方案调整 / 风险与费用更新",
        deadlineHint = "结果回报后及时沟通",
        stage = RecordStage.COMM_DISCHARGE
    ),
    COMM_CHANGE(
        id = "comm_change",
        title = "医患沟通 · 病情变化 / 拒绝暂缓",
        subtitle = "病情变化处置或拒绝检查/治疗的风险告知",
        deadlineHint = "变化或拒检时及时记录",
        stage = RecordStage.COMM_DISCHARGE
    ),
    COMM_DISCHARGE(
        id = "comm_discharge",
        title = "医患沟通 · 出院前谈话",
        subtitle = "出院带药核对 / 生活管理 / 复查与警示症状",
        deadlineHint = "出院前完成双方签署",
        stage = RecordStage.COMM_DISCHARGE
    ),
    DISCHARGE_NOTE(
        id = "discharge_note",
        title = "出院记录",
        subtitle = "入院情况 / 诊疗经过 / 出院情况与医嘱 / 健康宣教",
        deadlineHint = "出院后24小时内完成",
        stage = RecordStage.COMM_DISCHARGE
    ),
    RETRO_NOTE(
        id = "retro_note",
        title = "临床复盘笔记",
        subtitle = "入院初判 vs 最终确诊 / 鉴别转折 / 上级查房收获",
        deadlineHint = "仅供个人回顾学习 · 不发送给电脑",
        stage = RecordStage.RETROSPECTIVE
    );

    companion object {
        fun fromId(raw: String?): DocumentType? = entries.firstOrNull { it.id == raw }
    }
}

/** 疾病谱模型（保留 departmentId 便于未来无缝扩展至其他临床科室） */
data class DiseaseProfile(
    val id: String,
    val departmentId: String,
    val departmentName: String,
    val name: String,
    val shortLabel: String,
    val obsidianTag: String,
    val defaultPrelimDx: String
)

object DiseaseProfiles {
    const val DEPT_CARDIOLOGY = "cardiology"
    const val ID_ACS = "acs"
    const val ID_HF = "hf"
    const val ID_HTN = "htn"
    const val ID_PSVT = "psvt"
    const val ID_AF = "af"
    const val ID_SYNCOPE = "syncope"
    const val ID_ATHERO = "athero"

    val all: List<DiseaseProfile> = listOf(
        DiseaseProfile(
            id = ID_ACS,
            departmentId = DEPT_CARDIOLOGY,
            departmentName = "心血管内科",
            name = "胸痛 / 急性冠脉综合征",
            shortLabel = "胸痛/ACS",
            obsidianTag = "心内科/ACS",
            defaultPrelimDx = "急性冠脉综合征"
        ),
        DiseaseProfile(
            id = ID_HF,
            departmentId = DEPT_CARDIOLOGY,
            departmentName = "心血管内科",
            name = "心力衰竭",
            shortLabel = "心衰",
            obsidianTag = "心内科/心力衰竭",
            defaultPrelimDx = "慢性心力衰竭急性加重"
        ),
        DiseaseProfile(
            id = ID_HTN,
            departmentId = DEPT_CARDIOLOGY,
            departmentName = "心血管内科",
            name = "高血压",
            shortLabel = "高血压",
            obsidianTag = "心内科/高血压",
            defaultPrelimDx = "高血压病"
        ),
        DiseaseProfile(
            id = ID_PSVT,
            departmentId = DEPT_CARDIOLOGY,
            departmentName = "心血管内科",
            name = "心悸 / 阵发性室上速",
            shortLabel = "室上速",
            obsidianTag = "心内科/心律失常-室上速",
            defaultPrelimDx = "阵发性室上性心动过速"
        ),
        DiseaseProfile(
            id = ID_AF,
            departmentId = DEPT_CARDIOLOGY,
            departmentName = "心血管内科",
            name = "房颤 / 心律失常",
            shortLabel = "房颤",
            obsidianTag = "心内科/心律失常-房颤",
            defaultPrelimDx = "心房颤动"
        ),
        DiseaseProfile(
            id = ID_SYNCOPE,
            departmentId = DEPT_CARDIOLOGY,
            departmentName = "心血管内科",
            name = "晕厥 / 头晕",
            shortLabel = "晕厥头晕",
            obsidianTag = "心内科/晕厥头晕",
            defaultPrelimDx = "晕厥／头晕待查"
        ),
        DiseaseProfile(
            id = ID_ATHERO,
            departmentId = DEPT_CARDIOLOGY,
            departmentName = "心血管内科",
            name = "动脉粥样硬化 / 通用",
            shortLabel = "动脉硬化/通用",
            obsidianTag = "心内科/动脉粥样硬化",
            defaultPrelimDx = "动脉粥样硬化"
        )
    )

    fun byId(id: String?): DiseaseProfile =
        all.firstOrNull { it.id == id } ?: all.first()
}

/**
 * 患者入院初始状态快照：
 * 1) 记录患者入院第一时间的基线情况，供后续回顾性对比学习；
 * 2) 作为跨文书共享数据源，自动预填至入院记录、首次病程、入院评估与出院记录中。
 */
data class InitialBaseline(
    val admissionDate: String = "",
    val chiefComplaint: String = "",
    val tempC: String = "",
    val pulseBpm: String = "",
    val heartRateBpm: String = "",
    val respRpm: String = "",
    val bp: String = "",
    val spo2: String = "",
    val oxygenStatus: String = "未吸氧",
    val keyExams: String = "",
    val allergy: String = "",
    val initialDiagnosis: String = ""
) {
    fun hasAnyClinicalData(): Boolean =
        chiefComplaint.isNotBlank() ||
            tempC.isNotBlank() ||
            pulseBpm.isNotBlank() ||
            heartRateBpm.isNotBlank() ||
            respRpm.isNotBlank() ||
            bp.isNotBlank() ||
            spo2.isNotBlank() ||
            keyExams.isNotBlank() ||
            allergy.isNotBlank() ||
            initialDiagnosis.isNotBlank()

    /** 拼装规范生命体征句，未填项保留【占位槽】防漏填 */
    fun formatVitalsSentence(): String {
        val t = tempC.trim().ifEmpty { "【体温】" }
        val p = pulseBpm.trim().ifEmpty { "【脉搏】" }
        val r = respRpm.trim().ifEmpty { "【呼吸】" }
        val bpVal = bp.trim().ifEmpty { "【血压】" }
        val oxy = oxygenStatus.trim().ifEmpty { "未吸氧" }
        val spo = spo2.trim().ifEmpty { "【血氧】" }
        val hrExtra = if (heartRateBpm.isNotBlank() && heartRateBpm.trim() != pulseBpm.trim()) {
            "，心率${heartRateBpm.trim()}次/分（存在脉搏短绌）"
        } else {
            ""
        }
        return "体温${t}℃，脉搏${p}次/分${hrExtra}，呼吸${r}次/分，血压${bpVal} mmHg，${oxy}时SpO₂ ${spo}%"
    }

    /** 工作台折叠单行摘要 */
    fun formatCompactSummary(): String {
        val parts = mutableListOf<String>()
        if (chiefComplaint.isNotBlank()) parts += "主诉：${chiefComplaint.trim()}"
        val vitals = buildList {
            if (bp.isNotBlank()) add("BP ${bp.trim()}")
            if (heartRateBpm.isNotBlank()) add("HR ${heartRateBpm.trim()}")
            else if (pulseBpm.isNotBlank()) add("P ${pulseBpm.trim()}")
            if (spo2.isNotBlank()) add("${oxygenStatus.ifBlank { "未吸氧" }}SpO₂ ${spo2.trim()}%")
            if (tempC.isNotBlank()) add("T ${tempC.trim()}℃")
        }
        if (vitals.isNotEmpty()) parts += vitals.joinToString(" · ")
        if (keyExams.isNotBlank()) parts += "初检：${keyExams.trim()}"
        if (initialDiagnosis.isNotBlank()) parts += "初诊：${initialDiagnosis.trim()}"
        return if (parts.isEmpty()) {
            "点击录入入院初始态（主诉 / 生命体征 / 关键初检），将自动预填后续文书并留档复盘"
        } else {
            parts.joinToString(" ｜ ")
        }
    }

    companion object {
        fun nowTimestamp(): String =
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    }
}

/** 临床回顾性学习摘要（用于患者归档复盘与 Obsidian 导出，绝不自动发往 HIS） */
data class RetrospectiveSummary(
    val finalDiagnosis: String = "",
    val diagnosisChanged: Boolean = false,
    val keyTakeaway: String = ""
)

/** 文书模板里的单个信息块定义 */
data class TemplateBlockSpec(
    val title: String,
    val stage: RecordStage,
    val docTypeId: String,
    val sectionKey: String,
    val rawTemplate: String,
    val hint: String = ""
)

/** 附录健康宣教专题 */
data class HealthEducationSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val linkedDiseaseIds: List<String>,
    val content: String
)

/** 用户自定义模板（支持自由扩展到任意科室） */
data class CustomBlockTemplate(
    val id: String,
    val title: String,
    val department: String = "心血管内科",
    val diseaseProfileId: String = "",
    val stage: RecordStage = RecordStage.ADMISSION,
    val sectionKey: String = SectionKeys.FREE,
    val content: String,
    val updatedAtMs: Long
)
