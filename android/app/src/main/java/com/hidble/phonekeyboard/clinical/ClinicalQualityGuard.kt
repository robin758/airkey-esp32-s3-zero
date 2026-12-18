package com.hidble.phonekeyboard.clinical

data class QcChecklist(
    val title: String,
    val items: List<String>
)

/**
 * 轻量临床质控要点速查（纯提醒，不做发送前拦截弹窗，不打断录入节奏）。
 * 统一采用全科通用临床质控红线，不绑定特定专科条款。
 */
object ClinicalQualityGuard {

    fun checklistFor(sectionKey: String): QcChecklist? = when (sectionKey) {
        SectionKeys.CHIEF_COMPLAINT -> QcChecklist(
            title = "主诉质控要点",
            items = listOf(
                "主要症状或体征＋持续时间，加重者注明加重时间，一般控制在20字以内。",
                "确保与现病史起病时间、总病程及本次加重时间完全一致。"
            )
        )
        SectionKeys.HPI -> QcChecklist(
            title = "现病史高频质控要点",
            items = listOf(
                "避免时间矛盾：分清总病程与本次加重时间，且与主诉完全一致。",
                "症状写全关键特征：部位、性质、程度、持续时长、发作频次、诱因与加重/缓解因素。",
                "按鉴别需要写阴性症状，避免前写尿少/黑便/腹泻、后写“二便正常”的自相矛盾。",
                "院前诊疗写全检查日期+结果+单位、用药剂量及疗效，漏服/停药必写。",
                "勿把入院后的检查结果写成院前资料；末尾交代精神、饮食、睡眠、大小便、体力及体重一般情况。"
            )
        )
        SectionKeys.PAST_HISTORY -> QcChecklist(
            title = "既往史质控要点",
            items = listOf(
                "慢性病写明病程、具体药名、剂量、频次及控制情况。",
                "完整交代传染病、手术外伤、输血、预防接种及药物/食物过敏史（含过敏反应表现）。"
            )
        )
        SectionKeys.PE, SectionKeys.ROUND_SUBJ -> QcChecklist(
            title = "体格检查重点红线",
            items = listOf(
                "生命体征写全单位；阳性体征写明部位、范围、性质与程度，与影像/检验前后一致。",
                "水肿写部位、对称性及程度；啰音写部位、性质及范围；杂音写部位/时相/强度/性质/传导。",
                "危重或卧床患者切忌套写“步入病房”；记录 SpO₂ 须注明吸氧或未吸氧。"
            )
        )
        SectionKeys.CASE_SUMMARY -> QcChecklist(
            title = "病例特点质控要点",
            items = listOf(
                "高度浓缩病史主线、相关既往史与关键辅检，严禁整段照抄现病史。",
                "保留 2–3 行基本生命体征与查体概括（阳性/具鉴别意义体征前置，其余心肺腹及双下肢精炼概括）。"
            )
        )
        SectionKeys.DX_BASIS, SectionKeys.ROUND_ANALYSIS -> QcChecklist(
            title = "诊断依据 · 丙级病历红线提醒",
            items = listOf(
                "每个主要诊断须按①②③逐条对应病史、体征和检查证据。",
                "严禁简写为“现病史+既往史+查体+辅检”或“见现病史”，属丙级病历红线！",
                "上级医师审核后的入院诊断不可留空；查房若诊断变更须说明依据。"
            )
        )
        SectionKeys.DDX, SectionKeys.ROUND_DDX -> QcChecklist(
            title = "鉴别诊断递进要点",
            items = listOf(
                "固定结构：疾病名称＋支持／不支持证据＋下一步措施。",
                "首程提出需排查疾病；主治结合新结果缩小范围；主任分析未解问题定方案。",
                "主治/主任查房须随新证据递进更新，不可机械照搬首程。"
            )
        )
        SectionKeys.ADMISSION_ASSESS -> QcChecklist(
            title = "入院评估要点（当天完成）",
            items = listOf(
                "逐项覆盖诊断评估、诊疗计划评估、疗效评估与预后评估，写明尚缺证据及并发症防范。"
            )
        )
        SectionKeys.DISCHARGE_ASSESS -> QcChecklist(
            title = "出院评估要点（出院前 / 24h 内完成）",
            items = listOf(
                "核对入院诊断与出院最终诊断是否符合，修正诊断须交代依据。",
                "总结住院疗效转归、出院达标状态、近远期预后风险与延续用药/复诊宣教落实情况。"
            )
        )
        SectionKeys.COMM, SectionKeys.COMM_ADMIT, SectionKeys.COMM_DISCHARGE -> QcChecklist(
            title = "医患沟通四要素",
            items = listOf(
                "必写实际日期时间、沟通对象及关系、患方意见并双方签署。",
                "涵盖：1.病情 → 2.方案/效果/风险及替代 → 3.费用说明 → 4.患方提问答复及意见。",
                "拒绝或暂缓项目须写明具体项目、原因、风险告知及后续安排。"
            )
        )
        SectionKeys.DISCHARGE_ADMIT, SectionKeys.DISCHARGE_COURSE, SectionKeys.DISCHARGE_ORDERS -> QcChecklist(
            title = "出院记录要点（24h 内完成）",
            items = listOf(
                "仔细核对入院诊断、出院诊断、手术名称及日期，切忌张冠李戴。",
                "出院带药须与处方一致，逐药写全通用名、规格、每次剂量、途径、频次与疗程。",
                "写明门诊随诊时间及待回报告获取追踪方式。"
            )
        )
        else -> null
    }
}
