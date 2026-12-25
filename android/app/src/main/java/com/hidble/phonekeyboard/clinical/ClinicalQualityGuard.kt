package com.hidble.phonekeyboard.clinical

data class QcChecklist(
    val title: String,
    val items: List<String>
)

/**
 * 轻量临床质控要点速查（纯提醒，不做发送前拦截弹窗，不打断录入节奏）。
 * 融合国家《病历书写基本规范》与心血管内科住院病历高频质控红线。
 */
object ClinicalQualityGuard {

    fun checklistFor(sectionKey: String): QcChecklist? = when (sectionKey) {
        SectionKeys.CHIEF_COMPLAINT -> QcChecklist(
            title = "主诉质控要点",
            items = listOf(
                "主要症状或体征＋持续时间，加重者注明加重时间，一般控制在20字以内，且须能推导第一初步诊断。",
                "确保与现病史起病时间、总病程及本次加重时间完全一致。"
            )
        )
        SectionKeys.HPI -> QcChecklist(
            title = "现病史高频质控要点",
            items = listOf(
                "避免时间矛盾：分清总病程与本次加重时间，且与主诉完全一致；未核实内容勿当既成事实。",
                "写全症状关键特征：胸痛（部位/性质/放射/时长/诱发缓解）、心悸（起止/时长/节律感）、心衰（活动耐量/平卧憋醒/尿量/体重）、高血压（非同日血压/漏停药）。",
                "按鉴别需要选写阴性症状，避免前写尿少/黑便/腹泻、后写“二便正常”的自相矛盾。",
                "院前诊疗写全日期+机构+结果单位、药名剂量频次及疗效；严禁把入院后才回报的结果倒写成院前资料。",
                "末尾交代本次入院目的及发病以来精神、饮食、睡眠、大小便、体力及体重一般情况。"
            )
        )
        SectionKeys.PAST_HISTORY -> QcChecklist(
            title = "既往史质控要点（HIS 增量阳性）",
            items = listOf(
                "慢性病须写全病程、具体使用药名、剂量、频次及控制效果。",
                "阳性传染病、手术外伤、输血及药物/食物过敏史（含具体过敏反应表现）须写明；HIS 已有常规否认模板时仅修改阳性项。"
            )
        )
        SectionKeys.PERSONAL_HISTORY -> QcChecklist(
            title = "个人史质控要点",
            items = listOf(
                "有吸烟/饮酒史者须写明每日量及年限（及是否戒除）；如有疫区/职业毒物接触史须写明。"
            )
        )
        SectionKeys.MARRIAGE_HISTORY -> QcChecklist(
            title = "婚育 / 月经史质控要点",
            items = listOf(
                "女性患者重点核对初潮、经期/周期、末次月经日期或绝经年龄。"
            )
        )
        SectionKeys.FAMILY_HISTORY -> QcChecklist(
            title = "家族史质控要点",
            items = listOf(
                "重点追问并记录亲属早发心血管病、猝死、遗传性疾病史及直系亲属明确病史/死因。"
            )
        )
        SectionKeys.PE, SectionKeys.ROUND_SUBJ -> QcChecklist(
            title = "体格检查重点红线",
            items = listOf(
                "房颤患者须分别测量心率与脉率（有脉搏短绌必体现），严禁直接复制同一数值；严格区分心率（次/分）与心律（齐/不齐）。",
                "水肿写部位、对称性及程度；啰音写部位、性质及范围；杂音写部位/时相/强度/性质/传导，严禁把超声结论写成听诊杂音。",
                "心衰必查颈静脉、双肺底及双下肢；危重患者切忌套写“步入病房”；记录 SpO₂ 须注明吸氧方式或未吸氧。",
                "核对左右与阴阳性，确保体征与心脏超声/胸部影像/检验结果前后一致。"
            )
        )
        SectionKeys.PRELIM_DX -> QcChecklist(
            title = "初步诊断质控要点",
            items = listOf(
                "逐项编号列出，主诉须能推导第一诊断，诊断未明者写“××待查”；仅列诊断清单，勿混入标题前缀或解释。",
                "住院病历中上级医师审核后的「入院诊断」不可遗漏。"
            )
        )
        SectionKeys.CASE_SUMMARY -> QcChecklist(
            title = "病例特点质控要点（入院 8h 内）",
            items = listOf(
                "高度浓缩病史主线、相关既往史/用药/过敏史与关键辅检（日期+关键结果），无意义阴性项可省略，严禁照抄现病史。",
                "保留 2–3 行基本生命体征与以心肺、颈静脉、水肿为主的查体概括（房颤分写心率与脉率）。"
            )
        )
        SectionKeys.DX_BASIS, SectionKeys.ROUND_ANALYSIS -> QcChecklist(
            title = "诊断依据 · 丙级病历红线提醒",
            items = listOf(
                "每个主要诊断须按①②③逐条对应病史、体征和检查证据（含数值、单位与动态变化）。",
                "严禁简写为“现病史+既往史+查体+辅检”或“见现病史”，属丙级病历必查红线！",
                "上级医师审核后的入院诊断不可留空；查房若诊断变更须说明依据并明确列出目前诊断。"
            )
        )
        SectionKeys.DDX, SectionKeys.ROUND_DDX -> QcChecklist(
            title = "鉴别诊断递进与安全红线",
            items = listOf(
                "固定结构：疾病名称＋支持／不支持证据＋下一步排查或观察措施。",
                "主动脉夹层、肺栓塞、恶性心律失常等高危致命疾病，严禁仅凭单一阴性症状下“已排除”结论。",
                "三级递进：首程提出需排查疾病；主治结合新结果缩小范围；主任分析仍未解问题定后续方案，严禁机械照搬首程。"
            )
        )
        SectionKeys.PLAN, SectionKeys.ROUND_PLAN -> QcChecklist(
            title = "诊疗计划质控要点",
            items = listOf(
                "按顺序写全：护理监护饮食活动 → 检查目的与会诊 → 治疗及选择依据（含缺血/出血风险评估）→ 监测指标、复查时机与病情告知。",
                "查房计划写明继续/调整方案理由、待回结果、介入/有创风险沟通及再发胸痛/低血压等紧急复评触发条件。"
            )
        )
        SectionKeys.ADMISSION_ASSESS -> QcChecklist(
            title = "入院评估要点（当天完成）",
            items = listOf(
                "逐项覆盖诊断评估、诊疗计划评估、疗效评估与预后评估，写明尚缺证据、拟查项目及并发症防范。"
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
            title = "医患沟通必查四要素",
            items = listOf(
                "必写实际日期时间、沟通对象及关系、患方提问答复及意见，并完成双方签署（病情稳定住院建议每周至少沟通 1 次）。",
                "首次谈话涵盖：1.病情及高危风险 → 2.方案/效果/风险及替代 → 3.费用说明 → 4.患方提问、答复及意见。",
                "拒绝或暂缓项目须写明具体项目、原因、风险后果告知及后续安排。"
            )
        )
        SectionKeys.DISCHARGE_ADMIT, SectionKeys.DISCHARGE_COURSE, SectionKeys.DISCHARGE_ORDERS -> QcChecklist(
            title = "出院记录要点（24h 内完成）",
            items = listOf(
                "仔细核对入院诊断、出院诊断、手术名称及日期（未行手术删去该行），切忌张冠李戴；注明伤口/穿刺部位愈合情况。",
                "出院带药须与出院处方一致，逐药写全通用名、规格、每次剂量、途径、频次与疗程/复评时间。",
                "写明门诊随诊时间、个体化控制目标及待回报告追踪方式。"
            )
        )
        else -> null
    }
}
