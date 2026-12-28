package com.hidble.phonekeyboard

import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.clinical.SectionKeys
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 患者病情级别与默认日常病程周期（符合《病历书写基本规范》：病危每日、病重至少2天、普通稳定至少3天） */
enum class PatientCareLevel(
    val id: String,
    val label: String,
    val shortLabel: String,
    val defaultIntervalDays: Int,
    val aiHint: String
) {
    NORMAL(
        id = "normal",
        label = "普通稳定",
        shortLabel = "普通",
        defaultIntervalDays = 3,
        aiHint = "普通稳定（每3天）：按活跃问题写约 100–180 字（1–2个活跃问题），每题套「变→因→效→调」写清演变、因果与延续/微调"
    ),
    SERIOUS(
        id = "serious",
        label = "病重",
        shortLabel = "病重",
        defaultIntervalDays = 2,
        aiHint = "病重（每2天）：按活跃问题写约 160–280 字（2–3个活跃问题），必含较前1–2日动态、心率/血压/血氧/出入量体重容量平衡、关键化验前后对比、因果分析、调药依据与高危风险预警"
    ),
    CRITICAL(
        id = "critical",
        label = "病危",
        shortLabel = "病危",
        defaultIntervalDays = 1,
        aiHint = "病危（每日/随时）：按活跃问题写约 220–360 字，突出生命体征/监护/抢救或血管活性药物滴定反应、危急值动态、脏器功能因果评估与下一步抢救及沟通预案"
    );

    companion object {
        fun fromId(raw: String?): PatientCareLevel =
            entries.firstOrNull { it.id == raw } ?: NORMAL
    }
}

/** 分块面向医院 HIS 粘贴的发送状态 */
enum class BlockSendStatus {
    EMPTY,
    EMPTY_POSITIVE_OPTIONAL,
    UNSENT,
    SENT_UP_TO_DATE,
    MODIFIED_AFTER_SEND
}

/** 住院患者病程到期状态快照（用于患者列表高亮提醒与待办筛选） */
data class CourseDueStatus(
    val daysSinceLastCourse: Int?,
    val intervalDays: Int,
    val isDue: Boolean,
    val isUrgent: Boolean,
    val hasAnyCourse: Boolean,
    val badgeText: String
)

/**
 * 临床病历上下文组装器与病房排班辅助纯逻辑（纯 JVM 可测，无 Android Context 依赖）：
 * - 统一管理患者病情周期到期计算、自然床号排序、分块发送状态指纹；
 * - 组装精简入院摘要、首程基线、三级查房递进鉴别、全病程+其他文书时间轴（含长住院 token 预算）；
 * - 专门面向「出院 · 诊疗经过」汇总入院初次辅助检查、住院期间全部辅助检查与非血检查（超声/内镜/影像/心电/病理）。
 */
object ClinicalContextAssembler {

    private const val ALL_COURSES_CHAR_BUDGET = 4200
    private const val DISCHARGE_COURSE_MIN_SUBSTANTIVE_CHARS = 120

    private val POSITIVE_HISTORY_KEYWORDS = listOf(
        "心梗", "心肌梗死", "脑梗", "脑出血", "卒中", "冠心病", "高血压", "糖尿病",
        "房颤", "心衰", "心肌病", "猝死", "肿瘤", "恶性", "癌症", "癌", "哮喘",
        "慢阻肺", "肝炎", "结核", "肾衰", "尿毒症", "过敏", "手术", "支架",
        "搭桥", "起搏器", "外伤", "骨折", "输血", "已故", "死于", "病逝",
        "吸烟", "抽烟", "饮酒", "喝酒", "戒烟", "戒酒", "职业", "毒物", "疫区"
    )

    private val NEGATION_PREFIXES = listOf("否认", "无", "未", "不", "非")
    private val BED_NUMBER_REGEX = Regex("(\\d+)")
    private val PLACEHOLDER_REGEX = Regex("___|【待核对】|【模糊待核】|【医师姓名】|【请按出院处方[^】]*】")

    /** 64 位 FNV-1a 确定性正文指纹（跨进程/跨 JVM 恒定，用于判断发电脑后正文是否再被修改） */
    fun blockContentFingerprint(content: String): String {
        val normalized = content.replace("\r\n", "\n").trim()
        if (normalized.isEmpty()) return ""
        var hash = -0x340d631b7bdddcdbL // 0xcbf29ce484222325L
        val prime = 0x100000001b3L
        for (i in normalized.indices) {
            hash = hash xor normalized[i].code.toLong()
            hash *= prime
        }
        return java.lang.Long.toUnsignedString(hash, 16)
    }

    /** 查找文本中全部未填占位符区间（供编辑器一键跳转选中与发前温和提醒） */
    fun findPlaceholderRanges(text: String): List<IntRange> =
        PLACEHOLDER_REGEX.findAll(text).map { it.range }.toList()

    /** 计算分块面向 HIS 逐框发送的状态 */
    fun resolveBlockSendStatus(block: PatientBlock): BlockSendStatus {
        val trimmed = block.content.trim()
        if (trimmed.isEmpty()) {
            val isHisPositiveOptional = block.stage == RecordStage.ADMISSION &&
                block.sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS
            return if (isHisPositiveOptional) BlockSendStatus.EMPTY_POSITIVE_OPTIONAL else BlockSendStatus.EMPTY
        }
        if (block.lastSentAtMs <= 0L || block.lastSentContentFingerprint.isBlank()) {
            return BlockSendStatus.UNSENT
        }
        return if (blockContentFingerprint(trimmed) == block.lastSentContentFingerprint) {
            BlockSendStatus.SENT_UP_TO_DATE
        } else {
            BlockSendStatus.MODIFIED_AFTER_SEND
        }
    }

    /** 提取自然床号排序键（1床 < 2床 < 10床 < 12床，无床号者排在末尾） */
    fun naturalBedSortKey(bedNumber: String): Pair<Int, String> {
        val clean = bedNumber.trim()
        if (clean.isEmpty()) return Int.MAX_VALUE to ""
        val num = BED_NUMBER_REGEX.find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return (num ?: (Int.MAX_VALUE - 1)) to clean
    }

    /** 病房在院患者排序：按自然床号升序（无床号者按最近更新时间倒序兜底） */
    fun sortPatientsForWard(patients: List<PatientRecord>): List<PatientRecord> =
        patients.sortedWith(
            compareBy<PatientRecord>(
                { naturalBedSortKey(it.bedNumber).first },
                { naturalBedSortKey(it.bedNumber).second },
                { -it.updatedAtMs }
            )
        )

    /** 计算某患者距上次病程/查房的日历天数及是否到期（兼容普通3天 / 病重2天 / 病危每日 / 自定义天数） */
    fun computeCourseDueStatus(
        patient: PatientRecord,
        nowMs: Long = System.currentTimeMillis()
    ): CourseDueStatus {
        val interval = patient.effectiveCourseIntervalDays
        if (patient.archived) {
            return CourseDueStatus(
                daysSinceLastCourse = null,
                intervalDays = interval,
                isDue = false,
                isUrgent = false,
                hasAnyCourse = extractCourseGroups(patient, ascending = true).isNotEmpty(),
                badgeText = "已归档"
            )
        }
        val groups = extractCourseGroups(patient, ascending = true)
            .filter { g -> g.blocks.any { it.content.isNotBlank() && !isUneditedPlaceholderDraft(it) } }
        val latestMs = groups.lastOrNull()?.let { grp ->
            parseDateTimeMillis(grp.dateText) ?: grp.blocks.maxOfOrNull { it.updatedAtMs }
        }
        if (latestMs == null) {
            val daysFromCreated = calendarDaysBetween(patient.createdAtMs, nowMs).coerceAtLeast(0)
            val isDue = when (patient.careLevel) {
                PatientCareLevel.CRITICAL -> true
                else -> daysFromCreated >= 1
            }
            val badge = when {
                patient.careLevel == PatientCareLevel.CRITICAL -> "病危 · 待建首程/病程"
                daysFromCreated >= 1 -> "待建病程"
                else -> ""
            }
            return CourseDueStatus(
                daysSinceLastCourse = null,
                intervalDays = interval,
                isDue = isDue,
                isUrgent = patient.careLevel == PatientCareLevel.CRITICAL,
                hasAnyCourse = false,
                badgeText = badge
            )
        }

        val days = calendarDaysBetween(latestMs, nowMs).coerceAtLeast(0)
        val isDue = days >= interval
        val isUrgent = isDue && (
            patient.careLevel == PatientCareLevel.CRITICAL ||
                patient.careLevel == PatientCareLevel.SERIOUS ||
                days > interval
            )
        val badgeText = when {
            isDue && patient.careLevel == PatientCareLevel.CRITICAL ->
                if (days <= 1) "病危 · 今日必记" else "病危 · 已${days}天未记"
            isDue && patient.careLevel == PatientCareLevel.SERIOUS ->
                "病重 · 满${days}天待补"
            isDue ->
                "满${days}天 · 待补日常"
            days == 0 -> "今日已记"
            else -> "距上次${days}天"
        }
        return CourseDueStatus(
            daysSinceLastCourse = days,
            intervalDays = interval,
            isDue = isDue,
            isUrgent = isUrgent,
            hasAnyCourse = true,
            badgeText = badgeText
        )
    }

    private fun parseDateTimeMillis(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val patterns = listOf("yyyy-MM-dd HH:mm", "yyyy-MM-dd")
        for (p in patterns) {
            val parsed = runCatching { SimpleDateFormat(p, Locale.US).parse(clean)?.time }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun calendarDaysBetween(fromMs: Long, toMs: Long): Int {
        val fromCal = Calendar.getInstance().apply {
            timeInMillis = fromMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val toCal = Calendar.getInstance().apply {
            timeInMillis = toMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = toCal.timeInMillis - fromCal.timeInMillis
        return Math.round(diffMs.toDouble() / 86_400_000.0).toInt()
    }

    internal fun effectiveGroupKey(block: PatientBlock): String {
        if (block.courseGroupId.isNotBlank()) return block.courseGroupId
        return if (block.stage == RecordStage.COURSE) {
            "legacy_${block.docCategoryTitle.ifBlank { "病程记录" }}"
        } else {
            "legacy_${block.stage.id}_${block.id}"
        }
    }

    /** 提取某患者指定多条记录栏目（病程 / 评估 / 沟通 / 其他）的按日期分组列表（100% 兼容旧版未分组记录） */
    fun extractDatedGroups(
        patient: PatientRecord,
        stage: RecordStage,
        ascending: Boolean = true
    ): List<CourseNoteGroup> {
        val stageBlocks = patient.blocks.filter { it.stage == stage }
        if (stageBlocks.isEmpty()) return emptyList()
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val grouped = linkedMapOf<String, MutableList<PatientBlock>>()
        stageBlocks.forEach { b ->
            grouped.getOrPut(effectiveGroupKey(b)) { mutableListOf() }.add(b)
        }
        val groups = grouped.map { (gid, blks) ->
            val first = blks.first()
            val dateText = first.courseDate.ifBlank { fmt.format(Date(first.updatedAtMs)) }
            val fallbackTitle = if (stage == RecordStage.COURSE) {
                first.docCategoryTitle.ifBlank { "病程记录" }
            } else {
                first.title.ifBlank { first.docCategoryTitle.ifBlank { "${stage.recordNoun}记录" } }
            }
            val title = first.courseTitle.ifBlank { fallbackTitle }
            CourseNoteGroup(groupId = gid, dateText = dateText, title = title, blocks = blks, stage = stage)
        }
        return if (ascending) groups.sortedBy { it.dateText } else groups.sortedByDescending { it.dateText }
    }

    fun extractCourseGroups(patient: PatientRecord, ascending: Boolean = true): List<CourseNoteGroup> =
        extractDatedGroups(patient, RecordStage.COURSE, ascending)

    /** 汇总当前患者的入院记录信息（优先取已录入的入院各块；若尚未拆块则回退读取统一语音采集大框） */
    fun buildAdmissionContextSummary(patient: PatientRecord): String =
        buildCompactAdmissionContextSummary(patient, includePrelimDx = true)

    /**
     * 精简版入院记录摘要（面向 AI 省 token 且不丢阳性事实）：
     * - 仅填少量入院块（如仅写 15 字主诉但未拆现病史）时，自动保留统一语音采集大框兜底；
     * - HIS 增量阳性模式下，未填写的常规既往/个人/婚育/家族史/查体块附注一行说明，防止首程 AI 误以为漏问；
     * - 纯阴性常规模板的个人史/婚育史/家族史保守压缩为 1 行，绝不误删无数字的阳性家族/个人史。
     */
    fun buildCompactAdmissionContextSummary(
        patient: PatientRecord,
        includePrelimDx: Boolean = true
    ): String {
        val parts = mutableListOf<String>()
        if (patient.note.isNotBlank()) {
            parts += "【患者备注/概况】\n${patient.note.trim()}"
        }
        val allAdmBlocks = patient.blocks.filter { it.stage == RecordStage.ADMISSION }
        val filledAdmBlocks = allAdmBlocks.filter { it.content.isNotBlank() }
        val hasFilledHpi = filledAdmBlocks.any { it.sectionKey == SectionKeys.HPI || it.title == "现病史" }
        val totalAdmChars = filledAdmBlocks.sumOf { it.content.trim().length }

        if (filledAdmBlocks.isNotEmpty()) {
            val omittedRoutineNegatives = mutableListOf<String>()
            filledAdmBlocks.forEach { b ->
                val text = b.content.trim()
                val isPrelim = b.sectionKey == SectionKeys.PRELIM_DX ||
                    b.title == "初步诊断" ||
                    b.title.contains("初步诊断") ||
                    b.title.contains("入院诊断")
                if (!includePrelimDx && isPrelim) return@forEach
                if (isPureRoutineNegativeHistory(b.sectionKey, text)) {
                    omittedRoutineNegatives += b.title.ifBlank { b.sectionKey }
                } else {
                    parts += "【${b.title.ifBlank { "入院记录" }}】\n$text"
                }
            }
            if (omittedRoutineNegatives.isNotEmpty()) {
                parts += "【${omittedRoutineNegatives.joinToString("/")}】无特殊阳性史。"
            }
            // HIS 增量阳性模式：若已拆分出主诉/现病史，而其余标准阴性模板块留空，显式声明按常规阴性处理
            if (hasFilledHpi) {
                val blankHisPositiveKeys = allAdmBlocks
                    .filter { it.sectionKey in ClinicalTemplateCatalog.STANDARDIZED_ADMISSION_KEYS && it.content.isBlank() }
                    .map { it.title.ifBlank { it.sectionKey } }
                if (blankHisPositiveKeys.isNotEmpty()) {
                    parts += "【其余常规入院史与查体（${blankHisPositiveKeys.joinToString("/")}）】未见需修改之阳性异常（按 HIS 常规阴性模板处理，勿误判为漏问）。"
                }
            }
            // 若仅填写了主诉等极短字段且无现病史，同时保留尚未拆完的统一语音采集原稿兜底
            if (!hasFilledHpi && totalAdmChars < 80 && patient.admissionRawCapture.isNotBlank()) {
                parts += "【入院采集原始记录（尚未完全拆块）】\n${patient.admissionRawCapture.trim()}"
            }
        } else if (patient.admissionRawCapture.isNotBlank()) {
            parts += "【入院采集原始记录】\n${patient.admissionRawCapture.trim()}"
        }
        return parts.joinToString("\n\n")
    }

    /** 检测文本中是否存在未被否定词修饰的阳性关键词（防止误压缩“父亲心肌梗死病史，否认家族遗传病”等句子） */
    internal fun containsUnnegatedPositiveClue(text: String): Boolean {
        val clean = text.trim()
        for (kw in POSITIVE_HISTORY_KEYWORDS) {
            var idx = clean.indexOf(kw)
            while (idx >= 0) {
                val windowStart = (idx - 8).coerceAtLeast(0)
                val prefix = clean.substring(windowStart, idx)
                val negated = NEGATION_PREFIXES.any { neg ->
                    val negPos = prefix.lastIndexOf(neg)
                    if (negPos < 0) false
                    else {
                        val between = prefix.substring(negPos + neg.length)
                        !between.contains('，') && !between.contains('。') && !between.contains('；') && !between.contains(',')
                    }
                }
                if (!negated) return true
                idx = clean.indexOf(kw, idx + kw.length)
            }
        }
        return false
    }

    /** 极保守判断某条个人/婚育/家族史是否为纯常规阴性模板（凡含任何阳性线索或数值一律原样保留） */
    internal fun isPureRoutineNegativeHistory(sectionKey: String, text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 160) return false
        return when (sectionKey) {
            SectionKeys.PERSONAL_HISTORY -> {
                val hasNoSmokeDrink = clean.contains("否认吸烟") && clean.contains("否认饮酒")
                val hasDigitOrUnit = clean.any { it.isDigit() } || clean.contains("支") ||
                    clean.contains("两") || clean.contains("ml", ignoreCase = true)
                hasNoSmokeDrink && !hasDigitOrUnit && !containsUnnegatedPositiveClue(clean)
            }
            SectionKeys.MARRIAGE_HISTORY -> {
                val isRoutine = clean.contains("配偶及子女均体健") || clean.contains("未婚未育")
                val hasDetail = clean.any { it.isDigit() } || clean.contains("痛经") ||
                    clean.contains("流产") || clean.contains("绝经") || clean.contains("异常")
                isRoutine && !hasDetail && !containsUnnegatedPositiveClue(clean)
            }
            SectionKeys.FAMILY_HISTORY -> {
                val strippedAgeNote = clean
                    .replace("男<55岁", "")
                    .replace("女<65岁", "")
                    .replace("男＜55岁", "")
                    .replace("女＜65岁", "")
                    .replace("早发心血管病", "")
                val hasDenial = strippedAgeNote.contains("否认") && strippedAgeNote.contains("遗传")
                val hasDigit = strippedAgeNote.any { it.isDigit() }
                hasDenial && !hasDigit && !containsUnnegatedPositiveClue(strippedAgeNote)
            }
            else -> false
        }
    }

    fun findAdmissionPrelimDx(patient: PatientRecord): String =
        patient.blocks.firstOrNull { b ->
            b.stage == RecordStage.ADMISSION &&
                b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.PRELIM_DX ||
                    b.title == "初步诊断" ||
                    b.title.contains("初步诊断") ||
                    b.title.contains("入院诊断"))
        }?.content?.trim().orEmpty()

    fun findFirstCourseGroup(patient: PatientRecord): CourseNoteGroup? {
        val groups = extractCourseGroups(patient, ascending = true)
        return groups.firstOrNull { g ->
            g.title.contains("首次病程") ||
                g.blocks.any { it.sectionKey == SectionKeys.CASE_SUMMARY || it.sectionKey == SectionKeys.DX_BASIS }
        }
    }

    fun findFirstCoursePrelimDx(patient: PatientRecord, preferGroupId: String = ""): String {
        val groups = extractCourseGroups(patient, ascending = true)
        val preferred = if (preferGroupId.isNotBlank()) {
            groups.firstOrNull { it.groupId == preferGroupId }
        } else null
        val candidateGroups = listOfNotNull(preferred, findFirstCourseGroup(patient)).distinctBy { it.groupId }
        for (grp in candidateGroups) {
            val hit = grp.blocks.firstOrNull { b ->
                b.content.isNotBlank() &&
                    (b.sectionKey == SectionKeys.PRELIM_DX || b.title == "初步诊断")
            }?.content?.trim().orEmpty()
            if (hit.isNotEmpty()) return hit
        }
        return findAdmissionPrelimDx(patient)
    }

    fun buildFirstCourseAnalysisImportText(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient)
        val prelimDx = findFirstCoursePrelimDx(patient)
        val dxBasis = first?.blocks?.firstOrNull { b ->
            b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.DX_BASIS || b.title.contains("诊断依据"))
        }?.content?.trim().orEmpty()
        val parts = mutableListOf<String>()
        if (prelimDx.isNotEmpty()) parts += "初步诊断：\n$prelimDx"
        if (dxBasis.isNotEmpty()) parts += "诊断依据：\n$dxBasis"
        return parts.joinToString("\n\n")
    }

    fun findFirstCourseCaseSummary(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient) ?: return ""
        return first.blocks.firstOrNull { b ->
            b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.CASE_SUMMARY || b.title.contains("病例特点"))
        }?.content?.trim().orEmpty()
    }

    internal fun isUneditedPlaceholderDraft(block: PatientBlock): Boolean {
        val content = block.content.trim()
        val hint = block.templateHint.trim()
        if (content.isEmpty() || hint.isEmpty()) return false
        return content == hint && (
            content.contains("___") ||
                content.contains("【医师姓名】") ||
                content.contains("【请按出院处方")
            )
    }

    internal fun isDdxBlock(block: PatientBlock): Boolean =
        block.sectionKey == SectionKeys.DDX ||
            block.sectionKey == SectionKeys.ROUND_DDX ||
            block.title.contains("鉴别诊断")

    internal fun isDxBasisBlock(block: PatientBlock): Boolean =
        block.sectionKey == SectionKeys.DX_BASIS ||
            (block.sectionKey != SectionKeys.ROUND_ANALYSIS &&
                block.title.contains("诊断依据") &&
                !block.title.contains("病情分析"))

    /** 合并「病程」与「其他文书（术前小结/介入PCI/抢救/会诊/阶段小结）」按日期时间正序排列 */
    private fun extractChronologicalClinicalEvents(patient: PatientRecord): List<CourseNoteGroup> {
        val courseGroups = extractDatedGroups(patient, RecordStage.COURSE, ascending = true)
        val otherGroups = extractDatedGroups(patient, RecordStage.OTHER, ascending = true)
        return (courseGroups + otherGroups).sortedBy { it.dateText }
    }

    /**
     * 汇总患者住院期间精简临床时间轴（首程 + 历次查房 + 日常病程 + 介入/会诊/抢救等「其他」文书），
     * 带长住院字符预算控制：始终保留首程、全部「其他」关键事件及最近 4 次病程，中间冗长常规病程超预算时精简截断。
     */
    fun buildAllCoursesTimelineSummary(
        patient: PatientRecord,
        maxChars: Int = ALL_COURSES_CHAR_BUDGET
    ): String {
        val events = extractChronologicalClinicalEvents(patient)
        val firstGroupId = findFirstCourseGroup(patient)?.groupId

        data class Entry(
            val text: String,
            val compactText: String,
            val priorityHigh: Boolean
        )

        val rawEntries = mutableListOf<Entry>()
        val nonFirstCourseIndices = mutableListOf<Int>()

        events.forEach { grp ->
            val isFirst = grp.stage == RecordStage.COURSE && grp.groupId == firstGroupId
            val isOther = grp.stage == RecordStage.OTHER
            val filled = grp.blocks.filter { b ->
                b.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(b) &&
                    !isDdxBlock(b) &&
                    !(isFirst && isDxBasisBlock(b))
            }
            if (filled.isNotEmpty()) {
                val stagePrefix = if (isOther) "其他文书 · " else ""
                val fullEntry = buildString {
                    appendLine("【${grp.dateText} · ${stagePrefix}${grp.title}】")
                    filled.forEach { b ->
                        appendLine("- ${b.title}：${b.content.trim()}")
                    }
                }.trimEnd()
                val compactEntry = buildString {
                    appendLine("【${grp.dateText} · ${stagePrefix}${grp.title}】")
                    filled.forEach { b ->
                        val body = b.content.trim().replace("\n", " ")
                        val clipped = if (body.length > 90) body.take(90) + "…" else body
                        appendLine("- ${b.title}：$clipped")
                    }
                }.trimEnd()
                val idx = rawEntries.size
                rawEntries += Entry(
                    text = fullEntry,
                    compactText = compactEntry,
                    priorityHigh = isFirst || isOther
                )
                if (!isFirst && !isOther) {
                    nonFirstCourseIndices += idx
                }
            }
        }
        if (rawEntries.isEmpty()) return ""
        val joined = rawEntries.joinToString("\n\n") { it.text }
        if (joined.length <= maxChars) return joined

        // 超长住院（如住 20 天写 10 次病程）：保留首程 + 全部 OTHER + 最近 4 次病程全文，其余中间病程自动压缩
        val keepFullSet = nonFirstCourseIndices.takeLast(4).toSet()
        val budgeted = rawEntries.mapIndexed { idx, entry ->
            if (entry.priorityHigh || idx in keepFullSet) entry.text else entry.compactText
        }.joinToString("\n\n")
        return if (budgeted.length <= maxChars + 800) budgeted else budgeted.take(maxChars + 800) + "\n…（更早常规病程已按预算精简）"
    }

    /**
     * 提取最近若干次非首程查房 / 日常病程 / 介入会诊进展：
     * - 支持 excludeGroupId，写今日日常病程时自动带入「前 1–2 次病程与介入/会诊」，实现真正的连续动态对比。
     */
    fun buildRecentCoursesSummary(
        patient: PatientRecord,
        maxCount: Int = 2,
        excludeGroupId: String = ""
    ): String {
        val events = extractChronologicalClinicalEvents(patient)
        val firstGroupId = findFirstCourseGroup(patient)?.groupId
        val recent = events
            .filter { grp ->
                grp.groupId != firstGroupId &&
                    (excludeGroupId.isBlank() || grp.groupId != excludeGroupId)
            }
            .mapNotNull { grp ->
                val filled = grp.blocks.filter { b ->
                    b.content.isNotBlank() &&
                        !isUneditedPlaceholderDraft(b) &&
                        !isDdxBlock(b)
                }
                if (filled.isEmpty()) null
                else buildString {
                    val prefix = if (grp.stage == RecordStage.OTHER) "其他文书 · " else ""
                    appendLine("【${grp.dateText} · ${prefix}${grp.title}】")
                    filled.forEach { b ->
                        appendLine("- ${b.title}：${b.content.trim()}")
                    }
                }.trimEnd()
            }
            .takeLast(maxCount.coerceAtLeast(1))
        return recent.joinToString("\n\n")
    }

    /**
     * 专供「出院 · 诊疗经过」汇总的完整检验与非血检查时间轴：
     * - 完整收集入院「实验室及器械检查」+ 历次病程/查房的「辅助检查」+ 全部「其他文书（介入/超声/内镜/会诊/术前小结）」；
     * - 供 AI 精准落实“血检取入院初次 vs 出院前最近一次对比，影像/超声/内镜/心电/病理等非血检查一律全部纳入”。
     */
    fun buildStructuredFindingsForDischarge(patient: PatientRecord): String {
        val parts = mutableListOf<String>()

        val admissionLabs = patient.blocks.filter { b ->
            b.stage == RecordStage.ADMISSION &&
                b.content.isNotBlank() &&
                !isUneditedPlaceholderDraft(b) &&
                (b.sectionKey == SectionKeys.LABS ||
                    b.title.contains("检查") ||
                    b.title.contains("化验") ||
                    b.title.contains("检验"))
        }
        if (admissionLabs.isNotEmpty()) {
            val admText = admissionLabs.joinToString("\n") { b ->
                "- ${b.title}：${b.content.trim()}"
            }
            parts += "【入院初次辅助检查】\n$admText"
        }

        val courseLabEntries = extractCourseGroups(patient, ascending = true).mapNotNull { grp ->
            val labBlocks = grp.blocks.filter { b ->
                b.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(b) &&
                    (b.sectionKey == SectionKeys.ROUND_LABS ||
                        b.sectionKey == SectionKeys.LABS ||
                        b.title.contains("辅助检查") ||
                        b.title.contains("化验") ||
                        b.title.contains("超声") ||
                        b.title.contains("内镜") ||
                        b.title.contains("心电") ||
                        b.title.contains("影像"))
            }
            if (labBlocks.isEmpty()) null
            else buildString {
                appendLine("【${grp.dateText} · ${grp.title} · 辅助检查】")
                labBlocks.forEach { b ->
                    appendLine(b.content.trim())
                }
            }.trimEnd()
        }
        if (courseLabEntries.isNotEmpty()) {
            parts += "【住院期间历次病程已录辅助检查（按日期正序）】\n" + courseLabEntries.joinToString("\n\n")
        }

        val otherRecords = extractDatedGroups(patient, RecordStage.OTHER, ascending = true).mapNotNull { grp ->
            val filled = grp.blocks.filter { it.content.isNotBlank() && !isUneditedPlaceholderDraft(it) }
            if (filled.isEmpty()) null
            else buildString {
                appendLine("【${grp.dateText} · ${grp.title}】")
                filled.forEach { b ->
                    appendLine("- ${b.title}：${b.content.trim()}")
                }
            }.trimEnd()
        }
        if (otherRecords.isNotEmpty()) {
            parts += "【住院期间特殊操作 / 影像超声内镜 / 会诊记录】\n" + otherRecords.joinToString("\n\n")
        }

        return parts.joinToString("\n\n")
    }

    /** 供「出院 · 诊疗经过」编辑页一键导入：汇总已录入的全部检验检查原文方便医生直观核对或补充 */
    fun buildQuickDischargeFindingsImport(patient: PatientRecord): String =
        buildStructuredFindingsForDischarge(patient)

    /** 查找当前病程之前最近一次同类型病程分块内容（供日常病程/查房一键「沿用上次查体」或「沿用上次计划」） */
    fun findPreviousCourseBlockContent(
        patient: PatientRecord,
        currentGroupId: String,
        sectionKey: String
    ): String {
        val groups = extractCourseGroups(patient, ascending = true)
        val curIdx = groups.indexOfFirst { it.groupId == currentGroupId }
        val earlierGroups = if (curIdx > 0) groups.subList(0, curIdx) else groups.filterNot { it.groupId == currentGroupId }
        for (grp in earlierGroups.asReversed()) {
            val hit = grp.blocks.firstOrNull { b ->
                b.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(b) &&
                    (b.sectionKey == sectionKey ||
                        (sectionKey == SectionKeys.ROUND_SUBJ && (b.title.contains("症状") || b.title.contains("体征"))) ||
                        (sectionKey == SectionKeys.ROUND_PLAN && b.title.contains("计划")))
            }
            if (hit != null) return hit.content.trim()
        }
        return ""
    }

    /** 判断患者是否已实质性填写「出院 · 诊疗经过」（至少 120 字，防刚写两行备忘就跳过全部病程） */
    fun hasFilledDischargeCourse(patient: PatientRecord): Boolean =
        patient.blocks.any { b ->
            b.stage == RecordStage.DISCHARGE &&
                (b.sectionKey == SectionKeys.DISCHARGE_COURSE || b.title.contains("诊疗经过")) &&
                b.content.trim().length >= DISCHARGE_COURSE_MIN_SUBSTANTIVE_CHARS &&
                !isUneditedPlaceholderDraft(b)
        }

    fun buildDischargeRecordSummary(patient: PatientRecord, excludeBlockId: String = ""): String {
        val parts = mutableListOf<String>()
        patient.blocks
            .filter {
                it.stage == RecordStage.DISCHARGE &&
                    it.id != excludeBlockId &&
                    it.sectionKey != SectionKeys.HEALTH_EDU &&
                    it.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(it)
            }
            .forEach { b ->
                parts += "【${b.title}】\n${b.content.trim()}"
            }
        return parts.joinToString("\n\n")
    }

    fun findFirstCourseDdxImportText(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient) ?: return ""
        return first.blocks.firstOrNull { b ->
            b.content.isNotBlank() &&
                (b.sectionKey == SectionKeys.DDX || b.title.contains("鉴别诊断"))
        }?.content?.trim().orEmpty()
    }

    fun hasSubstantiveFirstCourse(patient: PatientRecord): Boolean {
        val first = findFirstCourseGroup(patient) ?: return false
        return first.blocks.any { b ->
            if (b.content.isBlank() || isUneditedPlaceholderDraft(b)) return@any false
            val isUneditedDefaultPlan = b.sectionKey == SectionKeys.PLAN &&
                b.templateHint.isNotBlank() &&
                b.content.trim() == b.templateHint.trim()
            !isUneditedDefaultPlan
        }
    }

    fun buildFirstCourseContextSummary(patient: PatientRecord): String {
        val first = findFirstCourseGroup(patient)
        val parts = mutableListOf<String>()
        if (patient.note.isNotBlank()) {
            parts += "【患者备注/概况】\n${patient.note.trim()}"
        }
        if (first != null && hasSubstantiveFirstCourse(patient)) {
            val nonBlank = first.blocks.filter { it.content.isNotBlank() && !isUneditedPlaceholderDraft(it) }
            val hasCaseSummary = nonBlank.any {
                it.sectionKey == SectionKeys.CASE_SUMMARY || it.title.contains("病例特点")
            }
            val hasFirstPrelimDx = nonBlank.any {
                it.sectionKey == SectionKeys.PRELIM_DX || it.title == "初步诊断"
            }
            if (!hasCaseSummary) {
                val admFallback = buildCompactAdmissionContextSummary(patient, includePrelimDx = !hasFirstPrelimDx)
                if (admFallback.isNotBlank()) {
                    parts += admFallback
                }
            }
            val core = nonBlank.filter { b -> !isDdxBlock(b) && !isDxBasisBlock(b) }
            val chosen = if (core.isNotEmpty()) core else nonBlank.filterNot { isDdxBlock(it) }
            chosen.forEach { b ->
                parts += "【首次病程 · ${b.title}】\n${b.content.trim()}"
            }
            if (parts.isNotEmpty()) {
                return parts.joinToString("\n\n")
            }
        }
        return buildCompactAdmissionContextSummary(patient, includePrelimDx = true)
    }

    /**
     * 查房「鉴别诊断」专用三级递进基线（首程病例特点 + 首程原鉴别诊断 + 最近一次上级查房已缩小的鉴别诊断），
     * 确保主任查房在主治查房缩小后的基础上继续递进，而非退回首程重来。
     */
    fun buildFirstCourseDdxBaselineSummary(
        patient: PatientRecord,
        excludeGroupId: String = ""
    ): String {
        val parts = mutableListOf<String>()
        if (patient.note.isNotBlank()) {
            parts += "【患者备注/概况】\n${patient.note.trim()}"
        }
        val caseSummary = findFirstCourseCaseSummary(patient)
        if (caseSummary.isNotBlank()) {
            parts += "【首次病程 · 病例特点】\n$caseSummary"
        } else {
            val adm = buildCompactAdmissionContextSummary(patient, includePrelimDx = false)
            if (adm.isNotBlank()) parts += adm
        }
        val origDdx = findFirstCourseDdxImportText(patient)
        if (origDdx.isNotBlank()) {
            parts += "【首次病程 · 原鉴别诊断（供递进更新，严禁照搬）】\n$origDdx"
        }
        val firstGroupId = findFirstCourseGroup(patient)?.groupId
        val latestRoundDdx = extractCourseGroups(patient, ascending = true)
            .filter { g ->
                g.groupId != firstGroupId &&
                    (excludeGroupId.isBlank() || g.groupId != excludeGroupId)
            }
            .mapNotNull { g ->
                val hit = g.blocks.firstOrNull { b ->
                    b.content.isNotBlank() &&
                        !isUneditedPlaceholderDraft(b) &&
                        isDdxBlock(b)
                }
                if (hit != null) g to hit.content.trim() else null
            }
            .lastOrNull()
        if (latestRoundDdx != null) {
            val (grp, txt) = latestRoundDdx
            parts += "【前次查房（${grp.dateText} · ${grp.title}）已递进更新的鉴别诊断】\n$txt"
        }
        return parts.joinToString("\n\n")
    }

    fun buildCurrentCourseFindingsSummary(
        patient: PatientRecord,
        courseGroupId: String,
        excludeBlockId: String = "",
        stage: RecordStage = RecordStage.COURSE
    ): String {
        if (courseGroupId.isBlank()) return ""
        val group = extractDatedGroups(patient, stage, ascending = true)
            .firstOrNull { it.groupId == courseGroupId } ?: return ""
        val parts = mutableListOf<String>()
        group.blocks.forEach { b ->
            if (b.id != excludeBlockId && b.content.isNotBlank() && !isUneditedPlaceholderDraft(b)) {
                parts += "【本次${group.title} · ${b.title}】\n${b.content.trim()}"
            }
        }
        return parts.joinToString("\n\n")
    }

    /** 轻量计算编辑器规则提示条所需的上下文就绪标志与快捷导入文本，避免逐字输入时反复构建整份病历大字符串 */
    fun computeBlockEditorContextPresence(
        patient: PatientRecord,
        block: PatientBlock
    ): BlockEditorContextPresence {
        val prelimDx = findFirstCoursePrelimDx(patient, block.courseGroupId)
        val hasPrelimDx = prelimDx.isNotBlank()
        val omitAdmPrelimDx = hasPrelimDx && block.sectionKey in setOf(
            SectionKeys.DX_BASIS,
            SectionKeys.DDX,
            SectionKeys.ROUND_DDX
        )
        val hasAdmission = patient.note.isNotBlank() ||
            patient.admissionRawCapture.isNotBlank() ||
            patient.blocks.any { b ->
                if (b.stage != RecordStage.ADMISSION || b.content.isBlank()) return@any false
                if (!omitAdmPrelimDx) return@any true
                !(b.sectionKey == SectionKeys.PRELIM_DX ||
                    b.title == "初步诊断" ||
                    b.title.contains("初步诊断") ||
                    b.title.contains("入院诊断"))
            }
        val firstGroupId = findFirstCourseGroup(patient)?.groupId
        val hasFirstCourse = hasSubstantiveFirstCourse(patient)
        val hasSameGroup = block.stage.isDatedMultiRecord &&
            block.courseGroupId.isNotBlank() &&
            patient.blocks.any { b ->
                b.stage == block.stage &&
                    b.id != block.id &&
                    effectiveGroupKey(b) == block.courseGroupId &&
                    b.content.isNotBlank() &&
                    !isUneditedPlaceholderDraft(b)
            }
        val hasAllCourses = patient.blocks.any { b ->
            (b.stage == RecordStage.COURSE || b.stage == RecordStage.OTHER) &&
                b.content.isNotBlank() &&
                !isUneditedPlaceholderDraft(b) &&
                !isDdxBlock(b) &&
                !(b.stage == RecordStage.COURSE && firstGroupId != null && effectiveGroupKey(b) == firstGroupId && isDxBasisBlock(b))
        }
        val hasRecentCourses = extractChronologicalClinicalEvents(patient).any { grp ->
            grp.groupId != firstGroupId &&
                grp.groupId != block.courseGroupId &&
                grp.blocks.any { it.content.isNotBlank() && !isUneditedPlaceholderDraft(it) && !isDdxBlock(it) }
        }
        val hasDischargeRecord = patient.blocks.any { b ->
            b.stage == RecordStage.DISCHARGE &&
                b.id != block.id &&
                b.sectionKey != SectionKeys.HEALTH_EDU &&
                b.content.isNotBlank() &&
                !isUneditedPlaceholderDraft(b)
        }
        val hasDischargeCourse = hasFilledDischargeCourse(patient)
        val (quickImportLabel, quickImportText) = when {
            block.stage == RecordStage.COURSE &&
                (block.sectionKey == SectionKeys.PRELIM_DX || block.title == "初步诊断") ->
                "同步入院初步诊断" to findAdmissionPrelimDx(patient)
            block.sectionKey == SectionKeys.ROUND_ANALYSIS ||
                (block.stage == RecordStage.COURSE && block.title.contains("病情分析") && block.title.contains("依据")) ->
                "从首程导入诊断与依据" to buildFirstCourseAnalysisImportText(patient)
            block.sectionKey == SectionKeys.ROUND_DDX ||
                (block.stage == RecordStage.COURSE && block.title.contains("鉴别诊断") && !block.courseTitle.contains("首次病程")) ->
                "从首程导入鉴别诊断" to findFirstCourseDdxImportText(patient)
            block.sectionKey == SectionKeys.ROUND_SUBJ && block.stage == RecordStage.COURSE -> {
                val prev = findPreviousCourseBlockContent(patient, block.courseGroupId, SectionKeys.ROUND_SUBJ)
                if (prev.isNotBlank()) "沿用上次病程症状与查体" to prev else null to ""
            }
            block.sectionKey == SectionKeys.ROUND_PLAN && block.stage == RecordStage.COURSE -> {
                val prev = findPreviousCourseBlockContent(patient, block.courseGroupId, SectionKeys.ROUND_PLAN)
                if (prev.isNotBlank()) "沿用上次诊疗计划" to prev else null to ""
            }
            block.sectionKey == SectionKeys.DISCHARGE_ADMIT ||
                (block.stage == RecordStage.DISCHARGE && block.title.contains("入院时情况")) ->
                "从首程导入病例特点" to findFirstCourseCaseSummary(patient)
            block.sectionKey == SectionKeys.DISCHARGE_COURSE ||
                (block.stage == RecordStage.DISCHARGE && block.title.contains("诊疗经过")) -> {
                val compiled = buildQuickDischargeFindingsImport(patient)
                if (compiled.isNotBlank()) "一键汇总历次辅助检查（血检+影像/超声/内镜）" to compiled else null to ""
            }
            else -> null to ""
        }
        return BlockEditorContextPresence(
            hasAdmission = hasAdmission,
            hasPrelimDx = hasPrelimDx,
            hasFirstCourse = hasFirstCourse,
            hasSameGroup = hasSameGroup,
            hasAllCourses = hasAllCourses,
            hasRecentCourses = hasRecentCourses,
            hasDischargeRecord = hasDischargeRecord,
            hasDischargeCourse = hasDischargeCourse,
            quickImportLabel = quickImportLabel,
            quickImportText = quickImportText
        )
    }

    /** 仅在点击「AI」按钮时按需惰性构建完整上下文文本载荷 */
    fun buildBlockAiContextPayload(
        patient: PatientRecord,
        block: PatientBlock
    ): BlockAiContextPayload {
        val prelimDxContext = findFirstCoursePrelimDx(patient, block.courseGroupId)
        val omitAdmPrelimDx = prelimDxContext.isNotBlank() && block.sectionKey in setOf(
            SectionKeys.DX_BASIS,
            SectionKeys.DDX,
            SectionKeys.ROUND_DDX
        )
        val admContextSummary = buildCompactAdmissionContextSummary(
            patient = patient,
            includePrelimDx = !omitAdmPrelimDx
        )
        val hasRealFirstCourse = hasSubstantiveFirstCourse(patient)
        val firstCourseContext = if (hasRealFirstCourse) buildFirstCourseContextSummary(patient) else ""
        val firstCourseDdxContext = if (hasRealFirstCourse) {
            buildFirstCourseDdxBaselineSummary(patient, excludeGroupId = block.courseGroupId)
        } else ""
        val currentCourseFindings = if (block.stage.isDatedMultiRecord) {
            buildCurrentCourseFindingsSummary(
                patient = patient,
                courseGroupId = block.courseGroupId,
                excludeBlockId = block.id,
                stage = block.stage
            )
        } else ""
        val allCoursesSummary = buildAllCoursesTimelineSummary(patient)
        val recentCoursesSummary = buildRecentCoursesSummary(
            patient = patient,
            maxCount = 2,
            excludeGroupId = block.courseGroupId
        )
        val dischargeRecordSummary = buildDischargeRecordSummary(
            patient = patient,
            excludeBlockId = block.id
        )
        val structuredFindingsSummary = if (
            block.stage == RecordStage.DISCHARGE ||
            block.sectionKey == SectionKeys.DISCHARGE_COURSE ||
            block.sectionKey == SectionKeys.DISCHARGE_ASSESS
        ) {
            buildStructuredFindingsForDischarge(patient)
        } else ""
        val hasDischargeCourse = hasFilledDischargeCourse(patient)
        return BlockAiContextPayload(
            admissionContext = admContextSummary,
            prelimDxContext = prelimDxContext,
            firstCourseContext = firstCourseContext,
            firstCourseDdxContext = firstCourseDdxContext,
            currentCourseFindings = currentCourseFindings,
            allCoursesContext = allCoursesSummary,
            recentCoursesContext = recentCoursesSummary,
            dischargeRecordContext = dischargeRecordSummary,
            structuredFindingsContext = structuredFindingsSummary,
            hasDischargeCourse = hasDischargeCourse,
            careLevel = patient.careLevel
        )
    }
}
