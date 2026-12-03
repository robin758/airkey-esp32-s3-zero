package com.hidble.phonekeyboard.clinical

enum class QcSeverity {
    CRITICAL, // 强烈建议先修正（未填占位槽 / 丙级病历高危套话）
    WARNING,  // 常见质控扣分逻辑矛盾提醒
    INFO      // 隐私脱敏温和提醒
}

data class QcIssue(
    val severity: QcSeverity,
    val title: String,
    val detail: String,
    val snippet: String? = null
)

data class PlaceholderSlot(
    val start: Int,
    val end: Int,
    val raw: String
)

data class QcChecklist(
    val title: String,
    val items: List<String>
)

/**
 * 纯离线临床文书质控护栏：
 *  1. 定位正文中所有未填占位槽（【...】 或 ____）；
 *  2. 为放大编辑页提供按分块精准匹配的质控红线速查清单；
 *  3. 发送至医院 HIS 电脑前执行本地零延迟逻辑矛盾与丙级红线体检（支持一键跳过放行，不卡工作流）。
 */
object ClinicalQualityGuard {

    // 匹配待填占位槽：含空括号【】、单行【待填提示】（排除作为整块分段标题单独成行的【现病史】）及连续 3 个以上下划线
    private val SLOT_REGEX = Regex("""【[^】\n]{0,42}】|_{3,}""")
    private val ID_CARD_REGEX = Regex("""(?<!\d)[1-9]\d{5}(19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx](?!\d)""")

    // 常见块分段标题（整份发送时拼接的【现病史】等不应误报为待填占位槽）
    private val KNOWN_SECTION_HEADERS = setOf(
        "【主诉】", "【现病史】", "【既往史】", "【体格检查】", "【辅助检查】",
        "【初步诊断】", "【诊断依据】", "【鉴别诊断】", "【诊疗计划】",
        "【病例特点】", "【入院评估】", "【随记】", "【出院医嘱】", "【诊疗经过】"
    )

    /** 找出编辑正文中的所有未填占位槽，供「跳到下一处待填」与发前拦截共用 */
    fun findPlaceholderSlots(text: String, ignoreStandaloneHeaders: Boolean = false): List<PlaceholderSlot> {
        if (text.isEmpty()) return emptyList()
        return buildList {
            SLOT_REGEX.findAll(text).forEach { m ->
                val raw = m.value
                if (ignoreStandaloneHeaders && isStandaloneHeading(text, m.range.first, m.range.last + 1, raw)) {
                    return@forEach
                }
                add(PlaceholderSlot(start = m.range.first, end = m.range.last + 1, raw = raw))
            }
        }
    }

    private fun isStandaloneHeading(text: String, start: Int, end: Int, raw: String): Boolean {
        val atLineStart = start == 0 || text[start - 1] == '\n'
        val atLineEnd = end == text.length || text[end] == '\n'
        if (!atLineStart || !atLineEnd) return false
        if (raw in KNOWN_SECTION_HEADERS) return true
        // 整份带标题发送生成的 "【首程 · 病例特点】" 等含 "·" 标题也视为块标题而非未填槽
        return raw.startsWith("【") && raw.endsWith("】") &&
            (raw.contains(" · ") || raw.startsWith("【来自电脑 "))
    }

    /** 根据当前分块语义返回质控红线速查清单 */
    fun checklistFor(sectionKey: String, docTypeId: String = ""): QcChecklist? = when (sectionKey) {
        SectionKeys.CHIEF_COMPLAINT -> QcChecklist(
            title = "主诉质控要点",
            items = listOf(
                "主要症状或体征＋持续时间，加重者注明加重时间，一般控制在20字以内。",
                "确保与现病史起病时间、总病程及本次加重时间完全一致。"
            )
        )
        SectionKeys.HPI -> QcChecklist(
            title = "现病史 6 大高频扣分点",
            items = listOf(
                "避免时间矛盾：分清总病程与本次加重时间，且与主诉完全一致。",
                "症状写全关键特征：胸痛(部位/性质/时长/放射/诱缓)；心悸(起止/时长/节律感)；心衰(活动耐量/平卧/尿量/体重)。",
                "按鉴别需要写阴性症状，避免前写尿少、后写“二便正常”的自相矛盾。",
                "院前诊疗写全检查日期+结果+单位、用药剂量及疗效，漏服/停药必写。",
                "勿把入院后的检查结果写成院前资料；切记交代饮食、睡眠、大小便及体重。"
            )
        )
        SectionKeys.PE, SectionKeys.ROUND_SUBJ -> QcChecklist(
            title = "体格检查重点红线（9 项易错）",
            items = listOf(
                "房颤患者必须分别测量心率与脉率，有脉搏短绌须明确体现。",
                "区分心率与心律：规范写“心率×次/分，心律齐／不齐”（房早/室早亦为不齐）。",
                "水肿须写部位、对称性及程度；啰音须写部位、性质及范围；杂音须写部位/时相/强度/性质/传导。",
                "心衰必查颈静脉、肺部啰音及双下肢；危重患者切忌套写“步入病房”。",
                "记录 SpO₂ 时必须注明吸氧或未吸氧；严禁查体与心脏超声/胸部CT结论相矛盾。"
            )
        )
        SectionKeys.DX_BASIS, SectionKeys.ROUND_ANALYSIS -> QcChecklist(
            title = "诊断依据 · 丙级病历红线警告",
            items = listOf(
                "必查重点：每个主要诊断须逐条①②③对应具体病史、体征和检查证据。",
                "严禁写“现病史+既往史+查体+辅检”或“见现病史”，查到直接判定丙级病历！",
                "上级医师审核后的「入院诊断」不可留空；查房若诊断有变更须说明理由。"
            )
        )
        SectionKeys.DDX, SectionKeys.ROUND_DDX -> QcChecklist(
            title = "鉴别诊断递进书写要点",
            items = listOf(
                "固定结构：疾病名称＋支持／不支持证据＋下一步排查措施。",
                "首程提出需排查疾病；主治结合新结果缩小范围；主任分析未解问题定方案。",
                "严禁主治/主任查房机械照搬首程鉴别诊断，必须体现新增证据更新。"
            )
        )
        SectionKeys.COMM -> QcChecklist(
            title = "医患沟通记录必查四要素",
            items = listOf(
                "每次必写实际日期时间、沟通对象及与患者关系、患方意见并完成双方签署。",
                "涵盖：1.病情 → 2.方案/效果/风险及替代 → 3.费用说明 → 4.患方提问答复及意见。",
                "拒绝或暂缓项目须写明具体项目、原因、风险告知及后续安排。"
            )
        )
        SectionKeys.DISCHARGE_ADMIT, SectionKeys.DISCHARGE_COURSE, SectionKeys.DISCHARGE_ORDERS -> QcChecklist(
            title = "出院记录质控要点（24h 内完成）",
            items = listOf(
                "核对入院诊断、出院诊断、手术名称及日期，切忌张冠李戴。",
                "出院带药须与处方完全一致，逐药写全：通用名、规格、每次剂量、途径、频次、疗程/复评时间。",
                "明确门诊随诊时间及待回报告的追踪获取方式。"
            )
        )
        else -> if (docTypeId == DocumentType.ADMISSION_ASSESS.id) {
            QcChecklist(
                title = "入院评估要点（当天完成）",
                items = listOf("逐项覆盖诊断评估、诊疗计划评估、疗效评估与预后评估，明确尚缺证据与并发症防范。")
            )
        } else null
    }

    /**
     * 发送到医院 HIS 电脑前的本地快速质控体检。
     * 返回空列表表示全部通过，可直接发送。
     */
    fun inspectBeforeSend(
        text: String,
        sectionKey: String = SectionKeys.FREE,
        docTypeId: String = "",
        isMultiBlockBatch: Boolean = false
    ): List<QcIssue> {
        if (text.isBlank()) return emptyList()
        val issues = mutableListOf<QcIssue>()

        // 1. 未填占位槽检查
        val slots = findPlaceholderSlots(text, ignoreStandaloneHeaders = isMultiBlockBatch)
        if (slots.isNotEmpty()) {
            val preview = slots.take(3).joinToString("、") { it.raw }
            val extra = if (slots.size > 3) " 等共 ${slots.size} 处" else "（共 ${slots.size} 处）"
            issues += QcIssue(
                severity = QcSeverity.CRITICAL,
                title = "存在 ${slots.size} 处未填占位槽",
                detail = "请先替换模板中的待填项，避免将括号或下划线直接打入 HIS：$preview$extra",
                snippet = slots.first().raw
            )
        }

        // 2. 诊断依据丙级病历红线
        val isDxSection = sectionKey == SectionKeys.DX_BASIS ||
            sectionKey == SectionKeys.ROUND_ANALYSIS ||
            text.contains("诊断依据")
        if (isDxSection) {
            val badDxPattern = Regex("""(现病史\s*[+＋]\s*既往史|见现病史|同现病史|详见入院记录|详见现病史)""")
            val hit = badDxPattern.find(text)
            if (hit != null) {
                issues += QcIssue(
                    severity = QcSeverity.CRITICAL,
                    title = "触发「诊断依据」丙级病历高危写法",
                    detail = "检测到“${hit.value}”。规范要求按①②③逐条列明对应病史、体征与检查证据，不可笼统引用现病史+既往史+查体+辅检。",
                    snippet = hit.value
                )
            }
        }

        // 3. 尿量减少与二便正常矛盾
        val hasOliguria = Regex("""(尿量较平时减少|尿量减少|少尿|无尿)""").containsMatchIn(text)
        val hasNormalBowelBladder = Regex("""(二便正常|大小便正常|大小便无明显异常|二便无明显异常)""").containsMatchIn(text)
        if (hasOliguria && hasNormalBowelBladder) {
            issues += QcIssue(
                severity = QcSeverity.WARNING,
                title = "尿量与「二便正常」前后矛盾",
                detail = "文中同时出现了“尿量减少/少尿”与“二便正常/大小便正常”，请核对后改为仅描述大便情况并注明尿量变化。"
            )
        }

        // 4. 水肿前后矛盾（避免可变长 lookbehind，兼容 Android 9+ 正则引擎）
        val edemaRegex = Regex("""(双下肢.{0,6}水肿|凹陷性水肿|下肢水肿)""")
        val hasPositiveEdema = edemaRegex.findAll(text).any { m ->
            val before = text.substring(maxOf(0, m.range.first - 3), m.range.first)
            val negated = before.endsWith("无") || before.endsWith("未见") ||
                before.endsWith("否认") || before.endsWith("不伴") || before.endsWith("无明显")
            !negated
        }
        val hasNoEdema = Regex("""(双下肢无水肿|下肢无水肿|无明显水肿|未见水肿)""").containsMatchIn(text)
        if (hasPositiveEdema && hasNoEdema && !text.contains("治疗后") && !text.contains("消退") && !text.contains("出院情况")) {
            issues += QcIssue(
                severity = QcSeverity.WARNING,
                title = "水肿描述可能存在前后矛盾",
                detail = "文中同时存在“水肿”与“无水肿”表述；若是治疗前后变化请注明具体时间点。"
            )
        }

        // 5. 房颤脉搏短绌核对提醒
        val isPeOrCase = sectionKey == SectionKeys.PE ||
            sectionKey == SectionKeys.CASE_SUMMARY ||
            sectionKey == SectionKeys.ROUND_SUBJ ||
            text.contains("体格检查")
        if (isPeOrCase && (text.contains("房颤") || text.contains("心房颤动"))) {
            val hasHr = text.contains("心率")
            val hasPulse = text.contains("脉率") || text.contains("脉搏")
            if (!(hasHr && hasPulse)) {
                issues += QcIssue(
                    severity = QcSeverity.WARNING,
                    title = "房颤查体请核对心率与脉率",
                    detail = "文中涉及房颤但未同时体现“心率”与“脉搏/脉率”；房颤患者须分别测量并体现有无脉搏短绌。"
                )
            }
        }

        // 6. 血氧饱和度未写吸氧状态
        val mentionsSpo2 = Regex("""(SpO2|SpO₂|血氧饱和度)""", RegexOption.IGNORE_CASE).containsMatchIn(text)
        val mentionsOxyMode = Regex("""(未吸氧|不吸氧|自然空气|吸氧|鼻导管|面罩|高流量)""").containsMatchIn(text)
        if (mentionsSpo2 && !mentionsOxyMode) {
            issues += QcIssue(
                severity = QcSeverity.WARNING,
                title = "记录 SpO₂ 时未注明吸氧状态",
                detail = "规范要求记录血氧饱和度时须写明“未吸氧”或具体吸氧方式及流量（如鼻导管吸氧 2 L/min）。"
            )
        }

        // 7. 危重体位与步入病房矛盾
        val hasCriticalState = Regex("""(休克|不能平卧|端坐呼吸|危重|意识障碍|平车)""").containsMatchIn(text)
        if (hasCriticalState && text.contains("步入病房")) {
            issues += QcIssue(
                severity = QcSeverity.WARNING,
                title = "病情状态与「步入病房」可能矛盾",
                detail = "文中包含不能平卧/端坐呼吸/休克或平车等表述，却保留了“步入病房”，请核实入院体位。"
            )
        }

        // 8. 本地隐私脱敏提醒（仅本地检测，不联网不落日志）
        if (ID_CARD_REGEX.containsMatchIn(text)) {
            issues += QcIssue(
                severity = QcSeverity.INFO,
                title = "检测到疑似 18 位证件号",
                detail = "建议勿在个人手机留存患者完整身份证号，确认无需脱敏后再发送。"
            )
        }

        return issues
    }
}
