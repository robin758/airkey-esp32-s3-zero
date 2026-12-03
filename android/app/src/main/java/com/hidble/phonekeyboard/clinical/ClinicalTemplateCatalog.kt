package com.hidble.phonekeyboard.clinical

import com.hidble.phonekeyboard.PatientRecord

/**
 * 临床文书离线模板引擎（完全去院名化，仅保留通用住院医师病历书写规范与心内科指南标准）。
 *
 * 核心能力：
 *  1. 「文书类型 × 疾病谱」二维骨架生成（入院记录、首程、查房、入院评估、医患沟通4场景、出院记录、复盘）；
 *  2. 附录 6 大心内科疾病/术后标准出院健康宣教一键套用；
 *  3. 跨文书变量自动预填（读取患者 InitialBaseline 与已有语义块，未填项保留【占位槽】）；
 *  4. 按疾病谱 + 分块类型动态输出高频阴阳性与查体快捷微短语胶囊。
 */
object ClinicalTemplateCatalog {

    /** 附录：6 大心内科疾病 / 术后出院健康宣教（已去院名化，完整保留临床指标与安全宣教） */
    val healthEducationModules: List<HealthEducationSpec> = listOf(
        HealthEducationSpec(
            id = "edu_cad_pci",
            title = "冠心病、心肌梗死及PCI术后宣教",
            subtitle = "双抗用药 · LDL-C<1.4 · 低盐<5g · 穿刺护理 · 120急症识别",
            linkedDiseaseIds = listOf(DiseaseProfiles.ID_ACS),
            content = """
1. 按出院清单服药，不要自行漏服或停用已处方的抗血小板药。可每月门诊复诊，酌情调整服药方案。黑便、呕血或明显出血立即就医；拔牙及其它手术前先与心内科医师沟通。
2. 每人每日食盐少于5 g，包括酱油、腌菜等含盐食物；少吃肥肉、动物油和油炸食品，多选蔬菜、全谷物、鱼和豆类。戒烟并避开二手烟，不饮酒，规律作息。
3. 病情稳定、经评估后逐步达到每周至少150分钟中等强度活动，可分为每周5天、每天30分钟。近期心梗或PCI术后需另按医嘱康复计划活动；胸痛、明显气促或头晕时立即停止。
4. 低密度脂蛋白胆固醇（LDL-C）控制目标低于1.4 mmol/L，并较治疗前降低超过50%；启动或调整降脂治疗后4周复查血脂及医师要求的安全性指标。血脂达标后继续用药，不可自行停药。
5. 合并高血压者通常以低于130/80 mmHg为目标；高龄、衰弱或有低血压者根据具体情况控制。
6. 合并糖尿病者，糖化血红蛋白控制目标低于6.5%；高龄、衰弱或有低血压者根据具体情况控制。血糖低于3.9 mmol/L或疑似低血糖，清醒且能吞咽时补充约15 g葡萄糖，15分钟后复测，仍低则重复；意识不清或不能吞咽时勿喂食，立即呼叫120，之后联系医师复评用药。
7. PCI术后保持穿刺处清洁；通常约1周内避免术侧负重及剧烈活动，具体按伤口恢复情况调整。持续出血时平卧、按压并求助；肿块迅速增大或肢体发凉、麻木应立即就医。
8. 持续或反复胸痛、明显气促、晕厥，立即呼叫120，勿自行驾车。已处方急救药者按医嘱使用，勿因等待药效延误呼救。
9. 注意保暖、预防感染，规律作息，避免熬夜、过度劳累及情绪激动。学会缓解压力，持续焦虑、情绪低落或失眠时及时就诊。少吃添加糖和精制糕点，多选富含膳食纤维的食物。
            """.trimIndent()
        ),
        HealthEducationSpec(
            id = "edu_pacemaker",
            title = "起搏器植入术后宣教",
            subtitle = "换药拆线 · 上肢活动阶梯 · 程控周期 · 强磁场/手机≥15cm",
            linkedDiseaseIds = listOf(DiseaseProfiles.ID_AF, DiseaseProfiles.ID_SYNCOPE),
            content = """
1. 术后每3天换药1次，术后2周拆线。保持切口清洁、干燥，未愈合前不浸泡，勿揉搓囊袋；敷料潮湿、脱落或污染时及时更换。切口红肿、渗液、破溃或发热应提前就医。
2. 术后1个月内，术侧上肢可在肩以下水平活动；1–3个月逐步增加活动幅度，3个月后可自由活动。早期避免提重物、用力推拉及牵拉切口，始终避免撞击、压迫植入部位。不要长期制动，以免出现肩关节僵硬、肩周炎。
3. 均衡饮食、保证蛋白质摄入；合并高血压、糖尿病或心衰者继续相应饮食和指标管理。规律作息，不自行停用原有心脏病药物。
4. 定期测心率、血压并记录；反复异常读数或再发黑矇、晕厥需及时就医。
5. 出院后首次起搏器程控在术后3个月，此后每年程控1次。出现异常症状应提前就诊，电池接近更换期按医师要求缩短随访间隔。随身携带起搏器识别卡；MRI、手术或其他操作前主动告知植入情况。
6. 手机及带强磁配件与植入部位至少相距15 cm，不放同侧胸前口袋；避免靠近强磁场。
            """.trimIndent()
        ),
        HealthEducationSpec(
            id = "edu_ablation",
            title = "电生理消融术后宣教",
            subtitle = "穿刺护理 · 房颤抗凝不可擅停 · 复发记录 · 食管瘘急症预警",
            linkedDiseaseIds = listOf(DiseaseProfiles.ID_PSVT, DiseaseProfiles.ID_AF),
            content = """
1. 保持穿刺处清洁、干燥；一般首周避免提重物、剧烈运动，按穿刺途径及愈合情况调整。可从轻松步行开始，逐步恢复，避免熬夜、酗酒及诱发心悸的能量饮料。
2. 按出院清单服药。房颤消融后不能因恢复窦律自行停抗凝药；按方案持续服用，复诊评估后续疗程。
3. 每日记录安静时心率、血压；心悸时记下开始时间、持续时长，并尽量留取心电图。持续发作或伴胸痛、气促、黑矇、晕厥时及时就医。
4. 合并高血压者继续控压；超重者逐步减重。房颤患者尤其应限制酒精、避免酗酒，明显打鼾或睡眠呼吸暂停者按计划评估、治疗。
5. 按安排至心律失常门诊复诊，复查心电图、动态心电图及用药相关指标。服华法林者按医嘱间隔复查INR，不自行调药。
6. 持续出血、肿块增大或肢体发凉应及时就医。房颤消融后数周内出现发热、吞咽痛、呕血、言语不清或肢体无力，应急诊就医并主动告知近期房颤消融史。
            """.trimIndent()
        ),
        HealthEducationSpec(
            id = "edu_hf",
            title = "心力衰竭健康宣教",
            subtitle = "晨起称重(3天>2kg预警) · 限盐限液1.5-2.0L · 1-2周复查肾功电解质",
            linkedDiseaseIds = listOf(DiseaseProfiles.ID_HF),
            content = """
1. 按出院清单持续用药；症状改善、心功能好转后也不自行停药。没有预先约定的调整方案时，不自行加减利尿剂；服止痛药、感冒药或保健品前先咨询。
2. 少吃腌制品、浓汤和高盐零食，避免过量盐摄入；不要自行采取极端低盐饮食。重度心衰或低钠血症需要限液者，常用每日总液体1.5–2.0 L，水、汤、奶等均计入；无须限液者不盲目限水。
3. 每天晨起排尿后、早餐前，用同一台秤称重，记录血压、心率、尿量和水肿。3天增加超过2 kg，或气促、水肿、尿少加重，及时联系医师。
4. 明显头晕、乏力、心率过慢或血压明显下降时及时联系医师。
5. 病情稳定后按康复计划活动，可分次短距离步行，逐步增加；急性加重时暂停运动。戒烟，不饮酒，注意营养、规律作息，避免感染和过度劳累。
6. 出院后1–2周复诊，复查肾功能、电解质，评估症状、体重和用药。新用或加量相关药物后按医嘱提前复查，病情稳定后仍需定期随访。
7. 静息时明显气促、不能平卧、咳粉红色泡沫痰、晕厥或意识改变，立即呼叫120。
            """.trimIndent()
        ),
        HealthEducationSpec(
            id = "edu_htn",
            title = "高血压健康宣教",
            subtitle = "达标值<140/90与<130/80 · 规范居家测压 · 食盐<5g · 急症≥180/120",
            linkedDiseaseIds = listOf(DiseaseProfiles.ID_HTN),
            content = """
1. 每日按时服药，血压正常也不自行停药；漏服时按该药的补服说明处理，不自行加倍。起床、蹲起动作放慢，避免头晕跌倒。
2. 一般先控制诊室血压低于140/90 mmHg，耐受者进一步低于130/80 mmHg；65–79岁通常同样逐步控制。80岁及以上一般先低于150/90 mmHg，耐受后低于140/90 mmHg；高龄、衰弱者根据具体情况控制。
3. 用合适袖带的上臂式血压计，测前安静坐位休息5分钟；早晚各测，每次2遍、间隔1分钟，记录血压和心率。测前30分钟不吸烟、不喝咖啡、不运动。
4. 每日食盐少于5 g，包括调味料及加工食品中的盐。多蔬菜、全谷物，少油炸和高盐食物；肾功能不全或高钾者，不自行用含钾的低钠盐。戒烟，尽量不饮酒。
5. 血压稳定后逐步达到每周至少150分钟中等强度活动，减少久坐，保证睡眠。超重者逐步减重：一般成人BMI以18.5–23.9为参考，腰围男性低于90 cm、女性低于85 cm；高龄、衰弱者按个体目标，不自行节食。
6. 定期复诊并带血压记录；血压未达标或调整药物后及时复评，按用药情况复查肾功能、电解质，同时管理血脂、血糖。
7. 收缩压≥180或舒张压≥120 mmHg、无不适时安静复测，仍高立即联系医师；伴胸痛、气促、剧烈头痛、视力或言语改变、肢体无力等，立即呼叫120，勿自行猛加药降压。
            """.trimIndent()
        ),
        HealthEducationSpec(
            id = "edu_athero",
            title = "动脉粥样硬化健康宣教",
            subtitle = "LDL-C分层目标(<2.6/<1.8/<1.4/<1.0) · 4周复查 · 卒中/缺血预警",
            linkedDiseaseIds = listOf(DiseaseProfiles.ID_ATHERO, DiseaseProfiles.ID_ACS),
            content = """
1. 戒烟并避开二手烟；少盐、少饱和脂肪和反式脂肪，多选蔬菜、全谷物、鱼、豆类，控制体重。病情允许时每周至少150分钟中等强度活动，出现胸痛、明显气促或肢体痛时停止并评估。
2. 合并高血压者通常以低于130/80 mmHg为目标；高龄、衰弱或有低血压者根据具体情况控制。
3. 合并糖尿病者，糖化血红蛋白控制目标低于6.5%；高龄、衰弱或有低血压者根据具体情况控制。
4. 低密度脂蛋白胆固醇（LDL-C）控制目标：中危患者（外周动脉斑块但未引起严重并发症者）<2.6 mmol/L；高危患者（如高血压+吸烟）<1.8 mmol/L；极高危患者（如糖尿病合并肾病、冠心病、缺血性卒中或有症状下肢动脉病）<1.4 mmol/L；极端高危患者（如心梗复发、多支血管病变）<1.0 mmol/L，并较治疗前降低超过50%。
5. 启动或调整药物后4周复查，稳定达标后定期随访。
6. 走路时腿痛、足部伤口不愈合或出现静息痛，应提前就诊。
7. 持续胸痛，突发口角歪斜、言语不清、肢体无力，或肢体突发剧痛、发凉、苍白，应立即急诊就医。
            """.trimIndent()
        )
    )

    fun defaultHealthEducationFor(diseaseId: String): HealthEducationSpec =
        healthEducationModules.firstOrNull { diseaseId in it.linkedDiseaseIds }
            ?: healthEducationModules.first()

    /** 根据「文书类型 × 疾病谱」返回应生成的分块模板列表（支持一次全套生成或单选生成） */
    fun specsFor(docType: DocumentType, diseaseId: String): List<TemplateBlockSpec> {
        val d = DiseaseProfiles.byId(diseaseId).id
        return when (docType) {
            DocumentType.ADMISSION_NOTE -> buildAdmissionNoteSpecs(d)
            DocumentType.FIRST_COURSE -> buildFirstCourseSpecs(d)
            DocumentType.WARD_ROUND -> buildWardRoundSpecs(d)
            DocumentType.ADMISSION_ASSESS -> buildAdmissionAssessSpecs(d)
            DocumentType.COMM_ADMISSION -> listOf(buildCommAdmissionSpec(d))
            DocumentType.COMM_RESULT -> listOf(buildCommResultSpec(d))
            DocumentType.COMM_CHANGE -> listOf(buildCommChangeSpec())
            DocumentType.COMM_DISCHARGE -> listOf(buildCommDischargeSpec())
            DocumentType.DISCHARGE_NOTE -> buildDischargeNoteSpecs(d)
            DocumentType.RETRO_NOTE -> listOf(buildRetrospectiveSpec(d))
        }
    }

    /** 跨块联动渲染：自动将患者 InitialBaseline 及已有关键语义块内容填入 {{变量}} */
    fun renderForPatient(rawTemplate: String, patient: PatientRecord): String {
        val b = patient.baseline
        val profile = DiseaseProfiles.byId(patient.diseaseProfileId)

        fun blockBody(sectionKey: String): String =
            patient.blocks.firstOrNull { it.sectionKey == sectionKey && it.content.isNotBlank() }
                ?.content?.trim().orEmpty()

        val chiefComplaint = b.chiefComplaint.trim()
            .ifEmpty { blockBody(SectionKeys.CHIEF_COMPLAINT) }
            .ifEmpty { defaultChiefComplaintSlot(profile.id) }

        val vitals = b.formatVitalsSentence()

        val keyExams = b.keyExams.trim()
            .ifEmpty { blockBody(SectionKeys.LABS) }
            .ifEmpty { "【日期＋检查机构＋项目＋主要结果及单位】" }

        val allergy = b.allergy.trim()
            .ifEmpty { "【否认药物及食物过敏／写明具体过敏原及反应】" }

        val prelimDx = b.initialDiagnosis.trim()
            .ifEmpty { blockBody(SectionKeys.PRELIM_DX) }
            .ifEmpty { "【${profile.defaultPrelimDx}】" }

        val finalDx = patient.retrospective.finalDiagnosis.trim()
            .ifEmpty { prelimDx }

        val admitDate = b.admissionDate.trim().ifEmpty { InitialBaseline.nowTimestamp() }
        val patientShort = patient.code.trim().ifEmpty { "患者" }
        val patientMeta = if (patient.note.isNotBlank()) "（${patient.note.trim()}）" else "【性别，年龄】"

        return rawTemplate
            .replace("{{主诉}}", chiefComplaint)
            .replace("{{生命体征}}", vitals)
            .replace("{{关键辅检}}", keyExams)
            .replace("{{过敏史}}", allergy)
            .replace("{{初步诊断}}", prelimDx)
            .replace("{{最终诊断}}", finalDx)
            .replace("{{入院时间}}", admitDate)
            .replace("{{患者简称}}", patientShort)
            .replace("{{患者概况}}", patientMeta)
            .replace("{{疾病谱}}", profile.name)
    }

    /** 根据疾病谱与分块语义动态提供快捷阴阳性/查体微短语胶囊 */
    fun quickChipsFor(diseaseId: String, sectionKey: String): List<String> {
        val peCommon = listOf(
            "心率【】次/分，心律齐",
            "心率【】次/分，心律绝对不齐，脉搏【】次/分（脉搏短绌）",
            "各瓣膜听诊区未闻及病理性杂音",
            "双肺呼吸音清，未闻及干湿啰音",
            "双肺底闻及湿啰音",
            "颈静脉无怒张",
            "颈静脉充盈",
            "双下肢无水肿",
            "双下肢对称性凹陷性水肿",
            "未吸氧时SpO₂【】%",
            "鼻导管吸氧【】L/min下SpO₂【】%"
        )
        if (sectionKey == SectionKeys.PE || sectionKey == SectionKeys.ROUND_SUBJ) {
            return peCommon
        }
        return when (diseaseId) {
            DiseaseProfiles.ID_ACS -> listOf(
                "胸骨后压榨样疼痛",
                "向左肩／背部放射",
                "持续约【】分钟",
                "含服硝酸甘油0.5mg后缓解",
                "伴大汗，无撕裂样背痛",
                "与深呼吸、转身及进食无明显关系",
                "无咯血及单侧下肢肿痛",
                "hs-cTnT【】ng/L",
                "V4–V6导联ST段水平压低【】mV"
            )
            DiseaseProfiles.ID_HF -> listOf(
                "平素步行约【】米即气促",
                "夜间不能平卧，需垫高枕头",
                "夜间阵发性呼吸困难",
                "尿量减少至约【】mL/日",
                "3天体重增加【】kg",
                "伴咳少量白痰，无发热脓痰",
                "双下肢对称性凹陷性水肿",
                "NT-proBNP【】pg/mL",
                "LVEF【】%"
            )
            DiseaseProfiles.ID_HTN -> listOf(
                "既往非同日多次诊室血压升高，最高【】mmHg",
                "近期漏服降压药【】天",
                "头部昏沉发胀，无视物旋转",
                "无突发剧烈头痛、视物模糊、言语不清及肢体无力",
                "无胸痛、呼吸困难及尿量减少",
                "查血钾、肾素-醛固酮比值(ARR)排查继发"
            )
            DiseaseProfiles.ID_PSVT -> listOf(
                "突发突止心慌，心跳快而规整",
                "每次持续【】分钟后自行停止",
                "无黑矇、晕厥及压榨样胸痛",
                "无怕热、多汗、手抖及体重下降",
                "发作时心电图示规整窄QRS波心动过速，心率【】次/分",
                "改良Valsalva动作后转为窦性心律"
            )
            DiseaseProfiles.ID_AF -> listOf(
                "自觉心跳快而不规整",
                "心率【】次/分，心律绝对不齐，脉搏【】次/分",
                "第一心音强弱不等",
                "CHA₂DS₂-VASc评分【】分",
                "HAS-BLED评分【】分",
                "无黑矇、晕厥、言语不清及偏瘫",
                "复查甲功、心脏超声评估左房大小"
            )
            DiseaseProfiles.ID_SYNCOPE -> listOf(
                "久站后伴恶心、出汗，意识丧失约【】秒",
                "平卧后迅速清醒，无抽搐及舌咬伤",
                "卧位血压【】mmHg，站立3分钟【】mmHg",
                "无运动中或平卧发作，无猝死家族史",
                "发作时指尖血糖【】mmol/L"
            )
            else -> listOf(
                "精神、饮食、睡眠及大小便正常，近期体重无明显变化",
                "否认高血压、糖尿病病史",
                "否认药物及食物过敏史",
                "LDL-C【】mmol/L",
                "无发热、咳嗽、胸痛、气促、黑矇及晕厥"
            )
        }
    }

    private fun defaultChiefComplaintSlot(diseaseId: String): String = when (diseaseId) {
        DiseaseProfiles.ID_ACS -> "【胸痛／胸闷】持续【】小时"
        DiseaseProfiles.ID_HF -> "反复活动后气促【】年，加重【】天"
        DiseaseProfiles.ID_HTN -> "发现血压升高【】年，【头晕／血压控制不佳】【】天"
        DiseaseProfiles.ID_PSVT -> "反复心悸【】周，加重【】小时"
        DiseaseProfiles.ID_AF -> "反复心悸／胸闷【】月，加重【】天"
        DiseaseProfiles.ID_SYNCOPE -> "突发【头晕／意识丧失】【】小时"
        else -> "【主要症状或体征】＋【持续时间】"
    }

    /* ==================== 1. 入院记录（24h 内） ==================== */

    private fun buildAdmissionNoteSpecs(d: String): List<TemplateBlockSpec> {
        val hpi = when (d) {
            DiseaseProfiles.ID_ACS -> """
患者于入院前【起病时间】在【诱因，如步行/情绪激动/静息】时出现【部位，如胸骨后/心前区】【性质，如压榨样/闷胀样】疼痛，范围约【大小】，向【放射部位，如左肩/背部/无明显】放射，程度【轻/中/重】，持续约【时长】分钟，【缓解方式，如休息/含服硝酸甘油后缓解情况】，随后【演变过程，如静息时再次发作】。
疼痛与深呼吸、转身及进食无明显关系，伴【大汗/恶心/无明显伴随症状】，无撕裂样背痛，无明显呼吸困难、黑矇、晕厥，无发热、咳嗽、咯血，无反酸、嗳气、呕吐及上腹痛。
院前诊疗：【急诊/外院检查日期及结果，如心电图ST-T改变、hs-cTnT数值及单位】；测血压【】mmHg，予【具体药物、剂量、途径及频次】处理后，疼痛【减轻/缓解/未缓解】，未见明显不良反应。
为进一步诊治拟“{{初步诊断}}”收入院。入院时【目前胸痛是否持续】，精神【尚可/稍差】，发病后睡眠【可/欠佳】，饮食、大小便及近期体重【无明显变化/具体变化】。
            """.trimIndent()

            DiseaseProfiles.ID_HF -> """
患者【总病程，如3年前】开始反复活动后气促，至【医院名称】就诊考虑心力衰竭，完善心脏超声示左室射血分数（LVEF）【】%；予【长期用药名称、剂量及频次，如呋塞米20mg每日1次】等治疗后气促减轻，出院后平素【日常活动耐量，如步行约300米即气促】，休息可缓解，夜间【可/不能】平卧。
【本次加重时间，如3天前】因【诱因，如受凉/劳累/漏服药】后气促加重，由活动后发展至【静息时亦有/更短距离出现】，夜间【需垫高枕头/因憋醒而坐起】；同期出现双下肢对称性水肿、尿量较平时减少，自述每日约【】mL，近【】天体重增加【】kg。伴【咳少量白痰/无明显咳嗽】，无胸痛、持续心悸、黑矇或晕厥，无发热、脓痰、咯血及单侧下肢肿痛。
本次加重后至【外院/急诊】就诊，考虑慢性心衰急性加重，予【利尿剂等药物剂量及途径】后，【小时数】小时尿量约【】mL，气促【稍缓解但仍不能平卧/明显缓解】，为进一步治疗收入院。
病程中精神及食欲【下降/尚可】，因夜间憋气睡眠【差/欠佳】，大便【正常/具体变化】（尿量变化已如前述）。
            """.trimIndent()

            DiseaseProfiles.ID_HTN -> """
患者【总病程，如10年前】发现血压升高，既往有非同日多次诊室血压升高记录，最高【】mmHg，平素规律口服【降压药名称、剂量及频次】，血压多控制在【】mmHg左右。
近【】天【漏服/停用降压药/情绪劳累/无明显诱因】，【本次症状时间，如1天前】出现【头部昏沉发胀/头痛/头晕】，无天旋地转感，自测/诊室血压【】mmHg，休息后仍高。无突发剧烈头痛、视物模糊、复视、言语不清、肢体无力，无胸痛、呼吸困难、心悸、晕厥，无恶心、呕吐及明显尿量减少。
【处理经过，如恢复原用药方案或门诊调整用药后】复测血压【】mmHg，症状【减轻但未完全消失/缓解】，为评估血压控制及病因收入院。
近期精神尚可，饮食、睡眠、大小便及体重无明显变化。
            """.trimIndent()

            DiseaseProfiles.ID_PSVT -> """
患者【总病程，如1周前】无明显诱因突发心慌，自觉心跳快而有规律，每次持续【时长，如5–10分钟】后突然自行停止，间歇期无不适。
【本次加重时间，如2小时前】再次发作，持续约【】分钟未自行缓解，伴【轻度胸闷/无明显伴随症状】，无压榨样胸痛、明显气促、黑矇、晕厥，无发热、呕吐、腹泻，无怕热、多汗、手抖及体重下降，近期无大量饮用浓茶、咖啡或服用刺激性药物。
急诊/院前发作时心电图示【规整窄QRS波心动过速，心率【】次/分、QRS时限【】ms】，血压【】mmHg；予【改良Valsalva动作/药物名称及剂量】后突然转为窦性心律，心率【】次/分，心慌及胸闷消失。
为明确心律失常类型及进一步处理收入院。现无心悸，精神、饮食、睡眠及大小便正常，近期体重无明显变化。
            """.trimIndent()

            DiseaseProfiles.ID_AF -> """
患者【总病程】开始反复出现心悸、胸闷，自觉心跳快而不规整，每次持续【数小时/持续存在】，伴【活动耐量下降/轻度乏力/无明显伴随症状】。
【本次加重时间】因【诱因，如受凉/饮酒/劳累/无明显诱因】症状加重，自觉心慌明显，伴【胸闷/轻度气促】，无压榨样胸痛、黑矇、晕厥，无言语不清、肢体偏瘫，无发热、畏寒、怕热多汗及手抖。
院前诊疗：外院/急诊心电图示心房颤动，心室率约【】次/分；既往长期服用【抗凝药/控制室率药物名称、剂量及频次，或未规律抗凝】；急诊予【处理措施】后心室率降至约【】次/分，症状【部分缓解/仍明显】。
为进一步评估节律/室率控制及抗凝方案收入院。近期精神【尚可/稍差】，饮食、睡眠、大小便及体重【无明显变化/具体情况】。
            """.trimIndent()

            DiseaseProfiles.ID_SYNCOPE -> """
患者于入院前【起病时间】在【体位/情境，如久站/起立/活动中/平卧】时突发【头晕/黑矇/意识丧失】，发作前【有/无】恶心、出汗、眼前发黑等前驱症状；意识丧失持续约【】秒，【平卧后迅速清醒/自行缓解】，清醒后无明显定向障碍。
目击者诉发作时无四肢强直抽搐、口吐白沫、舌咬伤及大小便失禁；无压榨样胸痛、剧烈头痛、复视、构音障碍、肢体无力及共济失调，无黑便、呕血。
院前诊疗：【急诊/外院测卧位及立位血压、指尖血糖、心电图及血红蛋白结果】；既往【降压/利尿剂等可能影响容量与血压的长期用药】。
为进一步明确病因收入院。目前神志清楚，无再发头晕/晕厥，精神、饮食、睡眠、大小便及近期体重【无明显变化/具体变化】。
            """.trimIndent()

            else -> """
患者于入院前【时间】在【诱因】下出现【主要症状、部位、性质、程度、持续时间及演变】。
伴【阳性伴随症状】，无【有鉴别意义的阴性症状】。
院前诊疗：【检查日期、机构、关键结果及单位】；予【药物名称、剂量、途径、频次】治疗后【疗效及有无不良反应】；平素长期用药及依从性：【具体情况】。
为进一步诊治拟“{{初步诊断}}”收入院。目前【现症状】，精神、饮食、睡眠、大小便及近期体重【具体情况】。
            """.trimIndent()
        }

        val peSpecific = when (d) {
            DiseaseProfiles.ID_HF -> "体位：【半坐位／端坐位】，神志清楚，口唇【无明显发绀／轻度发绀】。颈静脉【充盈／怒张】，肝颈静脉回流征【阳性／阴性】。双肺呼吸音【粗／清】，【双肺底／双肺】闻及【细湿啰音／干啰音】。心界【向左下扩大／无明显扩大】，心率【】次/分，心律【齐／不齐】，心音【低钝／正常】，各瓣膜听诊区【未闻及明显杂音／闻及具体杂音部位、时相、强度、性质及传导】。腹软，无压痛，肝脾肋下未及。双下肢【对称性轻/中/重度凹陷性水肿】。"
            DiseaseProfiles.ID_AF -> "神志清楚，【步入／平车推入】病房。颈静脉无怒张。双肺呼吸音清，未闻及明显干湿啰音。心率【】次/分，心律绝对不齐，脉搏【】次/分（【存在／无】脉搏短绌），第一心音强弱不等，各瓣膜听诊区【未闻及明显杂音／闻及杂音详情】。腹软，无压痛。双下肢【无水肿／对称性凹陷性水肿】。"
            DiseaseProfiles.ID_SYNCOPE -> "神志清楚，对答切题。卧位血压【】mmHg，站立3分钟血压【】mmHg（【有／无】症状再现）。颈动脉搏动对称，双上肢血压【基本对称／差值】。双肺呼吸音清，未闻及干湿啰音。心率【】次/分，心律【齐／不齐】，各瓣膜听诊区未闻及明显病理性杂音。神经系统查体：颅神经检查未见异常，无眼震，四肢肌力5级，共济运动正常，病理征阴性。"
            else -> "神志清楚，【步入病房／平车推入】，查体合作。全身皮肤黏膜无黄染、出血点，浅表淋巴结未及肿大。颈软，颈静脉【无怒张／充盈】，双臂血压及脉搏【对称／具体差值】。胸廓对称，双肺呼吸音清，未闻及干湿啰音。心前区无隆起，心界【正常／扩大】，心率【】次/分，心律【齐／不齐】，心音有力，各瓣膜听诊区【未闻及明显杂音／杂音详情】。腹平软，无压痛及反跳痛，肝脾肋下未及。脊柱四肢无畸形，双下肢【无水肿／水肿部位对称性及程度】。神经系统查体未见局灶阳性体征。"
        }

        return listOf(
            TemplateBlockSpec(
                title = "主诉",
                stage = RecordStage.ADMISSION,
                docTypeId = DocumentType.ADMISSION_NOTE.id,
                sectionKey = SectionKeys.CHIEF_COMPLAINT,
                rawTemplate = "{{主诉}}",
                hint = "主要症状或体征＋持续时间，一般20字以内"
            ),
            TemplateBlockSpec(
                title = "现病史",
                stage = RecordStage.ADMISSION,
                docTypeId = DocumentType.ADMISSION_NOTE.id,
                sectionKey = SectionKeys.HPI,
                rawTemplate = hpi,
                hint = "起病诱因→症状特点与演变→鉴别阴性症状→院前诊治→一般情况"
            ),
            TemplateBlockSpec(
                title = "既往 / 个人 / 婚育 / 家族史",
                stage = RecordStage.ADMISSION,
                docTypeId = DocumentType.ADMISSION_NOTE.id,
                sectionKey = SectionKeys.PAST_HISTORY,
                rawTemplate = """
既往史：既往【高血压/糖尿病/高脂血症/冠心病等病程、长期用药名/剂量/频次及控制情况；无则写否认】。否认肝炎、结核等传染病史；否认重大手术、外伤及输血史；预防接种史随当地。过敏史：{{过敏史}}。
个人史：久居本地，否认疫区接触史及特殊职业暴露；吸烟史：【否认／每日【】支×【】年，已戒【】年】；饮酒史：【否认／每日【】两×【】年】。
婚育、月经史：【已婚/未婚】，配偶及子女体健。【女性填写：初潮【】岁，经期/周期【】天，末次月经/绝经年龄【】岁；男性删除本句】。
家族史：否认早发心血管病、猝死及家族遗传病史【若有则注明亲属及发病年龄】。
                """.trimIndent(),
                hint = "控制情况须写明药名、剂量、频次及疗效"
            ),
            TemplateBlockSpec(
                title = "体格检查",
                stage = RecordStage.ADMISSION,
                docTypeId = DocumentType.ADMISSION_NOTE.id,
                sectionKey = SectionKeys.PE,
                rawTemplate = "{{生命体征}}。\n$peSpecific",
                hint = "重点核对心率/心律/脉率、肺部啰音、颈静脉、水肿及吸氧SpO₂"
            ),
            TemplateBlockSpec(
                title = "实验室及器械检查",
                stage = RecordStage.ADMISSION,
                docTypeId = DocumentType.ADMISSION_NOTE.id,
                sectionKey = SectionKeys.LABS,
                rawTemplate = "{{关键辅检}}",
                hint = "格式：日期＋检查机构＋项目＋主要结果及单位"
            ),
            TemplateBlockSpec(
                title = "初步诊断",
                stage = RecordStage.ADMISSION,
                docTypeId = DocumentType.ADMISSION_NOTE.id,
                sectionKey = SectionKeys.PRELIM_DX,
                rawTemplate = "初步诊断：\n1. {{初步诊断}}\n2. 【合并症／高危因素，无则删去】\n入院诊断：【待上级医师审核后补填，不可遗漏】",
                hint = "主诉须能推导第一诊断；诊断未明写××待查"
            )
        )
    }

    /* ==================== 2. 首次病程记录（8h 内 · 质控最严） ==================== */

    private fun buildFirstCourseSpecs(d: String): List<TemplateBlockSpec> {
        val dxBasis = when (d) {
            DiseaseProfiles.ID_ACS -> """
考虑【非ST段抬高型心肌梗死／不稳定型心绞痛／STEMI】：
①【胸骨后压榨样疼痛持续【】分钟、静息时再发并伴大汗】，符合缺血性胸痛特点；
②发作时心电图示【导联ST段压低/抬高【】mV或T波动态改变】；
③心肌损伤标志物【hs-cTnT由【】升至【】ng/L（第99百分位上限14 ng/L）】，提示急性心肌损伤。
结合症状、心电图与肌钙蛋白动态变化，支持上述诊断，仍需评估其他心肌损伤原因。
            """.trimIndent()

            DiseaseProfiles.ID_HF -> """
考虑【慢性心力衰竭急性失代偿，射血分数降低/保留，NYHA 【】级】：
①既往【反复活动后气促【】年、心脏超声LVEF 【】%】，有慢性心衰基础；
②本次【】天内气促加重至静息时出现、不能平卧，伴尿量减少、体重增加【】kg及下肢水肿；
③查体见【双肺底湿啰音、颈静脉充盈、双下肢对称性凹陷性水肿】；
④辅检示【NT-proBNP 【】pg/mL，胸片示肺淤血，心脏超声LVEF 【】%】。
以上支持心衰急性失代偿；诱因继续结合感染、缺血、心律及用药依从性评估。
            """.trimIndent()

            DiseaseProfiles.ID_HTN -> """
考虑【高血压【】级（【】危），目前控制不佳】：
①既往有非同日诊室血压反复≥140/90 mmHg记录，接受降压治疗【】年；
②平素服药后约【】mmHg，本次【漏服药物/诱因】后重复测量仍约【】mmHg，处理后降至【】mmHg；
③神经系统查体未见局灶异常，无急性缺血性心电改变，肌钙蛋白及肌酐未见急性异常，无肺水肿，目前【无明确急性靶器官损害证据／具体损害表现】。
            """.trimIndent()

            DiseaseProfiles.ID_PSVT -> """
考虑【阵发性室上性心动过速】：
①心悸呈突发突止特点，间歇期无症状；
②发作时心电图记录规整窄QRS心动过速，心率【】次/分，QRS时限【】ms；
③【改良Valsalva动作／药物】后突然终止，恢复窦性心律【】次/分，症状同步消失。
上述证据支持室上性心动过速，具体机制仍需结合P波与QRS关系及后续电生理评估。
            """.trimIndent()

            DiseaseProfiles.ID_AF -> """
考虑【阵发性／持续性心房颤动】：
①临床表现为反复心悸、胸闷，自觉心跳快而不规整；
②查体心率【】次/分、心律绝对不齐、第一心音强弱不等，脉搏【】次/分（【存在/无】脉搏短绌）；
③12导联心电图示P波消失，代之以f波，RR间期绝对不齐，心室率约【】次/分；
④卒中及出血风险评估：CHA₂DS₂-VASc评分【】分，HAS-BLED评分【】分。
            """.trimIndent()

            DiseaseProfiles.ID_SYNCOPE -> """
考虑【反射性晕厥／体位性低血压／心源性晕厥待查】：
①本次于【久站/起立/活动】时突发【头晕/意识丧失约【】秒】，伴【恶心出汗等前驱症状/无前驱症状】，平卧后【迅速清醒】；
②查体卧位血压【】mmHg，站立3分钟血压【】mmHg，心肺及神经系统查体【未见明确局灶异常/具体阳性所见】；
③当前心电图及指尖血糖【结果】，支持进一步排查【具体高危/常见病因】。
            """.trimIndent()

            else -> """
考虑{{初步诊断}}：
①病史依据：【对应主诉及核心现病史演化要点】；
②体征依据：【对应阳性体征及关键阴性体征】；
③检查依据：【对应心电图、实验室或影像关键异常数值及单位】。
以上证据支持目前拟诊，需继续完善相关检查进一步明确病因及危险分层。
            """.trimIndent()
        }

        val ddx = when (d) {
            DiseaseProfiles.ID_ACS -> """
①主动脉夹层：无起病即达高峰的撕裂样胸背痛，双臂血压、脉搏对称，目前支持不足；仍须结合主动脉病史和灌注体征判断，有疑点时及时行主动脉CTA检查。
②肺栓塞：无明显制动、咯血或单侧腿肿，不能仅凭阴性症状排除；结合血栓危险因素评估临床概率，必要时查D-二聚体或CTPA。
③气胸：双肺呼吸音对称、胸片未见气胸，不支持。
④急性心包炎：无呼吸/体位相关胸痛及弥漫ST段弓背向下抬高，支持不足。
⑤急性心肌炎：仍须结合近期感染史、超声及冠脉结果判断；若冠脉不能解释心肌损伤再评估心脏磁共振。反流性食管炎、胸壁痛结合进食关系及局部压痛鉴别。
            """.trimIndent()

            DiseaseProfiles.ID_HF -> """
①心衰急性加重：端坐呼吸、颈静脉充盈、双肺底湿啰音及双下肢凹陷性水肿，结合NT-proBNP升高及LVEF【】%，支持心衰，需进一步明确感染/缺血/依从性等诱因。
②肺部感染/肺炎：无发热、脓痰、白细胞显著升高或局灶实变，细菌性肺炎支持不足；出现感染线索时及时复评炎症指标及胸部影像。
③哮喘/COPD急性加重：无明确慢性气道病史及广泛哮鸣音，现有资料支持不足；病情稳定后必要时评估肺功能。
④肺栓塞：无单侧腿肿或明确血栓高危因素，仍不能仅凭阴性症状排除；低氧与肺淤血不相称时按临床概率查D-二聚体或CTPA。
⑤重度贫血：血红蛋白【】g/L，不支持其为本次呼吸困难的主要原因。
            """.trimIndent()

            DiseaseProfiles.ID_HTN -> """
①高血压急症/急性靶器官损害：目前无突发剧烈头痛、局灶神经体征、急性胸痛、急性肺水肿及急性肾损伤表现，暂不支持，仍需监测血压并复核肌钙蛋白、肾功能及心电图。
②继发性高血压（肾实质/肾动脉狭窄/原醛/嗜铬细胞瘤/OSAHS）：若年龄较轻、血压难治或伴低钾/阵发性升高，需完善肾功、肾血管超声、血钾及肾素-醛固酮比值(ARR)等排查。
③后循环缺血：无复视、构音障碍及共济失调，但不能仅凭阴性症状排除；持续新发头晕或出现神经体征时及时行头颅影像及神经科评估。
④体位性低血压/前庭性眩晕：本次头晕以头部昏沉为主、无旋转感及眼震，测卧立位血压辅助鉴别。
            """.trimIndent()

            DiseaseProfiles.ID_PSVT -> """
①阵发性室上速：本次突发突止，发作时心电图为规整窄QRS心动过速，迷走刺激后终止，高度支持；房室结折返与房室折返均可能，窦律无预激不能排除隐匿旁道。
②生理性窦性心动过速：骤起骤止及迷走终止方式不支持，仍需核对发热、贫血、甲亢或应激等诱因。
③心房颤动：本次发作时RR间期规整，不支持本次为房颤。
④房扑/房速：部分可表现为规则心动过速，须复核发作及终止时12导联心电图，辨认心房活动与QRS关系；结合复发频率与患者意愿评估电生理检查及消融。
            """.trimIndent()

            DiseaseProfiles.ID_AF -> """
①心房颤动：心悸伴心跳不规整，心电图示P波消失、f波及RR绝对不齐，支持明确；需进一步评估甲状腺功能、高血压心脏病、冠心病、瓣膜病及酒精等可逆诱因。
②房扑伴不规则下传：需复核12导联心电图寻找锯齿状F波。
③频发房性/室性早搏：早搏常有代偿间歇且存在基础窦性P波，本次心电图不支持。
④多源性房速：多见于慢阻肺/重症肺病，可见≥3种形态P波，本例心电图不支持。
            """.trimIndent()

            DiseaseProfiles.ID_SYNCOPE -> """
①反射性晕厥：久站后伴恶心、出汗，意识丧失短暂，平卧后迅速清醒，支持。
②体位性低血压：结合起立诱因，需核查卧立位血压（站立3分钟收缩压降≥20或舒张压降≥10 mmHg）及降压/利尿用药、容量状态。
③心源性晕厥：无运动中或平卧发作及猝死家族史，当前心电图未见明显高危异常，目前支持不足；单次正常心电图不能排除间歇性心律失常，需结合动态心电图及心脏超声评估。
④癫痫等非晕厥性意识丧失：无明显强直阵挛抽搐、舌咬伤及长时间意识恢复期，支持不足；补问目击者、核查发作血糖，必要时神经科评估。
⑤后循环缺血/低血糖/贫血：结合神经系统查体、血糖【】mmol/L及血红蛋白【】g/L综合排除。
            """.trimIndent()

            else -> """
①【鉴别疾病1】：【支持／不支持证据】，下一步【拟查项目或观察措施】。
②【鉴别疾病2】：【支持／不支持证据】，下一步【拟查项目或观察措施】。
③【鉴别疾病3】：【支持／不支持证据】，下一步【拟查项目或观察措施】。
            """.trimIndent()
        }

        val plan = when (d) {
            DiseaseProfiles.ID_ACS -> """
1. 护理与监测：予【一级护理】、持续心电血氧血压监护、急性期卧床休息及低盐低脂饮食；未吸氧SpO₂ 【≥95%】时暂不常规吸氧。
2. 完善检查：核查血常规、肝肾功能、电解质、血脂血糖、凝血功能、动态复查12导联心电图及hs-cTnT、心脏超声；评估缺血与出血风险，联系介入团队明确冠脉造影时机。
3. 治疗方案：排查主动脉夹层、活动性出血、过敏及肾功能后，予规范抗血小板、肠外抗凝、强化降脂及抗缺血药物（P2Y12抑制剂时机结合造影计划确定，抗缺血药物结合血压心率个体化调整）。
4. 观察与告知：密切监测血压、心率、尿量及出血征象，再发胸痛立即复查心电图；如出现持续缺血、低血压或恶性心律失常即刻复评处置；向患者及家属交代病情及造影风险。
            """.trimIndent()

            DiseaseProfiles.ID_HF -> """
1. 护理与监测：予【一级护理】、持续心电监护、半坐位休息、低盐饮食，准确记录24小时出入量及每日晨起体重；监测SpO₂，按低氧情况决定氧疗。
2. 完善检查：完善血常规、肝肾功能、电解质、NT-proBNP、心肌损伤标志物、甲功、感染指标、12导联心电图、胸片及心脏超声，排查心衰加重诱因。
3. 治疗方案：予静脉利尿减轻容量负荷，监测利尿后尿量、血钾及肾功能变化；血流动力学稳定后逐步评估并启动/滴定心衰规范化药物治疗（ARNI/ACEI/ARB、β受体阻滞剂、MRA、SGLT2i等）。
4. 观察与告知：观察气促、肺部啰音、水肿、血压、心率、尿量及电解质；如出现静息呼吸困难加重、低血压或少尿无尿及时复评处置，做好病情沟通。
            """.trimIndent()

            DiseaseProfiles.ID_HTN -> """
1. 护理与监测：予【二级护理】、低盐低脂饮食，规律监测早晚及症状时血压、心率。
2. 完善检查：完善血尿常规、肝肾功能、电解质、血脂、血糖/糖化血红蛋白、尿微量白蛋白、心电图、心脏超声及颈动脉超声，评估靶器官损害；必要时排查继发性高血压（肾血管超声、ARR等）。
3. 治疗方案：核对既往用药及漏服情况，恢复并个体化调整规范降压方案，平稳降压避免急剧低血压。
4. 观察与告知：监测血压趋势、头晕头痛及神经症状，交代高血压规范服药与急症识别。
            """.trimIndent()

            DiseaseProfiles.ID_AF -> """
1. 护理与监测：予【二级／一级护理】、心电监护，记录心室率及节律变化。
2. 完善检查：完善血常规、肝肾功能、电解质、凝血、甲功、心电图、动态心电图及心脏超声（评估左房大小、瓣膜及心功能），排查可逆诱因。
3. 治疗方案：根据CHA₂DS₂-VASc及HAS-BLED评分制定个体化抗凝策略；结合症状与心功能选择室率控制或节律控制方案，必要时评估电生理射频消融适应证。
4. 观察与告知：监测心室率、血压、出血及栓塞征象；告知抗凝获益与出血风险。
            """.trimIndent()

            else -> """
1. 护理与监测：予【护理级别】、【监护要求】、【饮食及活动安排】。
2. 完善检查：完善【血常规、肝肾功电解质、心电图、心脏超声、动态心电图等检查及目的】；必要时请【相关科室】会诊。
3. 治疗方案：予【具体治疗原则及选择依据】，按病情及安全指标个体化调整用药。
4. 观察与告知：观察【核心症状、生命体征、关键复查时间】，出现高危表现立即复评处置，向患方告知病情及风险。
            """.trimIndent()
        }

        return listOf(
            TemplateBlockSpec(
                title = "首程 · 病例特点",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.FIRST_COURSE.id,
                sectionKey = SectionKeys.CASE_SUMMARY,
                rawTemplate = """
患者{{患者简称}}{{患者概况}}，因“{{主诉}}”入院。
【概括本次起病、症状变化、院前诊疗及效果；无鉴别意义的阴性项不必堆砌】。
既往史及过敏史：【相关既往史、心血管危险因素及长期用药】；过敏史：{{过敏史}}。
体格检查：{{生命体征}}；【心肺查体、颈静脉、水肿及其他关键阳性体征】。
辅助检查：{{关键辅检}}。
                """.trimIndent(),
                hint = "精炼归纳阳性特征与有鉴别价值的阴性特征"
            ),
            TemplateBlockSpec(
                title = "首程 · 初步诊断与诊断依据",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.FIRST_COURSE.id,
                sectionKey = SectionKeys.DX_BASIS,
                rawTemplate = "1. 初步诊断：{{初步诊断}}\n   入院诊断：【按上级医师审核结果填写，不可空】\n2. 诊断依据：\n$dxBasis",
                hint = "必查红线：逐条①②③对应证据，严禁写现病史+既往史+查体+辅检"
            ),
            TemplateBlockSpec(
                title = "首程 · 鉴别诊断",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.FIRST_COURSE.id,
                sectionKey = SectionKeys.DDX,
                rawTemplate = ddx,
                hint = "疾病名称＋支持/不支持证据＋下一步措施"
            ),
            TemplateBlockSpec(
                title = "首程 · 诊疗计划",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.FIRST_COURSE.id,
                sectionKey = SectionKeys.PLAN,
                rawTemplate = plan,
                hint = "护理监护饮食→检查会诊→治疗及依据→观察复查与告知"
            )
        )
    }

    /* ==================== 3. 主治 / 主任医师查房（48h / 72h） ==================== */

    private fun buildWardRoundSpecs(d: String): List<TemplateBlockSpec> {
        val diseaseHint = DiseaseProfiles.byId(d).name
        return listOf(
            TemplateBlockSpec(
                title = "查房 · 症状查体与新辅检",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.WARD_ROUND.id,
                sectionKey = SectionKeys.ROUND_SUBJ,
                rawTemplate = """
【医师姓名】【主治／主任医师】查房，患者诉【今日症状及较前变化，如胸痛/气促/心悸是否缓解、有无出血及睡眠变化】。
体格检查：{{生命体征}}；神志清楚，【双肺呼吸音及啰音变化】，心率【】次/分、心律【齐／不齐】，【心音及有无新发杂音】，【颈静脉及双下肢水肿变化】。较入院生命体征【平稳／具体变化】。
辅助检查：【新回报结果、日期时间及动态变化，如肌钙蛋白/BNP/超声/心电图演变】。
病史特点补充：【概括本例关键病史及本次追问新获信息】。
                """.trimIndent(),
                hint = "必须注明症状、查体与辅检较前动态变化"
            ),
            TemplateBlockSpec(
                title = "查房 · 病情分析与诊断依据",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.WARD_ROUND.id,
                sectionKey = SectionKeys.ROUND_ANALYSIS,
                rawTemplate = """
病情分析：结合【主要问题、新增检查证据意义及当前治疗反应】，支持目前诊断（${diseaseHint}方向）；当前血流动力学【稳定／波动】，【有无肺淤血及出血表现】，仍需持续评估【缺血/出血/容量/心律风险】。
目前诊断：{{初步诊断}}（若诊断修正须写明修正依据：【无修正则删去本括号】）。
诊断依据：①【关键病史演变】；②【新增体征或动态变化】；③【新增辅检核心证据】。
                """.trimIndent(),
                hint = "不可整段照抄首程，诊断变动须阐明原因"
            ),
            TemplateBlockSpec(
                title = "查房 · 鉴别诊断（递进更新）",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.WARD_ROUND.id,
                sectionKey = SectionKeys.ROUND_DDX,
                rawTemplate = """
结合新增检查与治疗反应更新鉴别：
①【已新增支持证据的核心诊断】：【新结果使支持度提高/明确，下一步明确病变/病因措施】；
②【结合新结果可进一步缩小/排除的鉴别诊断】：【新增不支持证据】；
③【当前仍未完全解决的问题】：【若既定检查不足以解释，下一步评估方案】。
                """.trimIndent(),
                hint = "重点：须随新证据递进更新，严禁机械复制首程鉴别诊断"
            ),
            TemplateBlockSpec(
                title = "查房 · 诊疗计划调整",
                stage = RecordStage.COURSE,
                docTypeId = DocumentType.WARD_ROUND.id,
                sectionKey = SectionKeys.ROUND_PLAN,
                rawTemplate = """
1. 治疗调整：【继续／调整既定药物或监护方案及理由】；
2. 复核与待回检查：【今日核查血红蛋白、血小板、肾功能、电解质等，或联系介入/专科确定后续操作时机】；
3. 沟通与预警：【完成介入/调整方案风险、替代方案及费用沟通】；如再发【胸痛/呼吸困难/低血压/严重心律失常】立即复查心电图并紧急复评；
4. 复评时间：【次日／明确时间】复评症状、检查变化及治疗反应。
                """.trimIndent(),
                hint = "写明继续/调整措施及理由、监测指标与复评时间"
            )
        )
    }

    /* ==================== 4. 入院评估（当天完成） ==================== */

    private fun buildAdmissionAssessSpecs(d: String): List<TemplateBlockSpec> {
        val profile = DiseaseProfiles.byId(d)
        return listOf(
            TemplateBlockSpec(
                title = "入院评估（四维评估）",
                stage = RecordStage.ADMISSION,
                docTypeId = DocumentType.ADMISSION_ASSESS.id,
                sectionKey = SectionKeys.ADMISSION_ASSESS,
                rawTemplate = """
入院时间：{{入院时间}}
患者{{患者简称}}{{患者概况}}，因“{{主诉}}”入院，入院后予以病情评估（${profile.name}方向）。

一、诊断评估
考虑诊断：{{初步诊断}}；待查问题：【尚待明确的病因或并发症】。
诊断依据：【支持目前诊断的核心病史、体征及初检结果】；尚缺证据及拟查项目：【待完善的关键检查】。

二、诊疗计划评估
（1）护理与基础支持：【护理级别、监护、饮食及活动安排】。
（2）检查与会诊：【拟完善检查及会诊项目与目的】。
（3）治疗方案：【核心治疗选择依据、主要不良反应风险及监测安排】。

三、疗效评估
预期目标：【症状缓解、生命体征稳定及关键化验/指标改善目标】；观察指标：【具体指标】；复评时间：【如24–48小时】；院前已治疗效果及不良反应：【具体情况】。

四、预后评估
（1）预后判断及依据：【近期及远期预后评估与主要影响因素】。
（2）主要并发症风险及防控：【如恶性心律失常、心衰加重、出血、肾损伤等观察与预防措施】。
                """.trimIndent(),
                hint = "入院当天完成：诊断/计划/疗效/预后四维结构化评估"
            )
        )
    }

    /* ==================== 5. 医患沟通记录（4 场景） ==================== */

    private fun buildCommAdmissionSpec(d: String): TemplateBlockSpec {
        val focus = when (d) {
            DiseaseProfiles.ID_ACS -> "考虑急性冠脉综合征，需动态复查12导联心电图及肌钙蛋白判断是否心梗；说明症状缓解后仍可能再发缺血，存在严重心律失常、心衰及猝死风险，需住院监护。方案：心电监护、抗栓降脂及根据缺血风险决定冠脉造影及是否PCI；已告知出血、造影剂肾损伤及过敏风险与保守药物局限。费用参考：仅药物及冠脉造影预计住院总费用【8000–12000】元，如需PCI预计【30000–50000】元（随病情天数及耗材调整，自付按医保核算）。"
            DiseaseProfiles.ID_HF -> "考虑心力衰竭急性加重，说明存在肺水肿加重、低氧、低血压、恶性心律失常、肾功能恶化及猝死风险，需住院监护与利尿调整容量。方案：记出入量与体重、静脉利尿及病因检查、稳定后滴定心衰规范药物；告知电解质紊乱、低血压、肾功能波动等风险。预计住院总费用约【】元（按实际诊疗及医保核算）。"
            DiseaseProfiles.ID_AF -> "考虑心房颤动，说明存在血栓栓塞（脑卒中）、心衰及心动过速性心肌病风险。方案：评估抗凝指征、控制心室率或评估转律/射频消融；告知抗凝出血风险及药物副作用。预计住院总费用约【】元（如需消融另行告知及签署同意书）。"
            else -> "考虑{{初步诊断}}，已说明当前病情特点、进一步明确病因的必要性及住院期间可能出现的病情进展与心血管不良事件风险。方案：【监护、检查及初步治疗方案、主要风险与替代选择】。预计住院总费用约【】元（随病情、住院天数及检查调整，个人自付按医保待遇核算）。"
        }
        return TemplateBlockSpec(
            title = "医患沟通 · 第1次（入院首次）",
            stage = RecordStage.COMM_DISCHARGE,
            docTypeId = DocumentType.COMM_ADMISSION.id,
            sectionKey = SectionKeys.COMM,
            rawTemplate = """
于{{入院时间}}，与【患者本人及家属（写明关系）】沟通：
1. 病情：患者{{患者简称}}{{患者概况}}，因“{{主诉}}”入院。$focus
2. 方案与风险：已说明拟行监护、检查及药物治疗方案、预期效果、主要风险及替代方案；如需有创介入操作将另行签署专项知情同意。
3. 费用说明：已说明预计住院总费用区间随病情、住院天数及耗材动态调整，自费项目及金额确认后单独告知并征求意见。
4. 患方提问及意见：患方询问“【具体疑问，无则写无特殊疑问】”，已逐一解答。患方表示理解，同意目前监护、检查及治疗方案；仍有疑问可随时沟通，双方签署。
            """.trimIndent(),
            hint = "必写：实际时间、沟通对象及关系、病情/方案风险/费用/患方意见"
        )
    }

    private fun buildCommResultSpec(d: String): TemplateBlockSpec = TemplateBlockSpec(
        title = "医患沟通 · 结果回报与方案明确",
        stage = RecordStage.COMM_DISCHARGE,
        docTypeId = DocumentType.COMM_RESULT.id,
        sectionKey = SectionKeys.COMM,
        rawTemplate = """
于【年-月-日 时:分】，与【患者本人及家属（写明关系）】沟通：
1. 新结果及临床意义：已告知【最新回报检查结果，如肌钙蛋白动态/超声/动态心电图等】，结合临床目前考虑【{{初步诊断}}】。
2. 后续方案与风险/费用变化：建议【进一步检查或治疗方案，如冠脉造影/消融/调整用药】，已说明目的、预期获益、主要风险及替代方案；预计费用按新方案核算为【】元（自费项目另行确认）。
3. 患方意见：患方表示理解，【同意上述安排，有创操作知情同意另行签署／表示暂缓，详见说明】。
        """.trimIndent(),
        hint = "新结果意义→后续方案→风险与费用变化→患方意见"
    )

    private fun buildCommChangeSpec(): TemplateBlockSpec = TemplateBlockSpec(
        title = "医患沟通 · 病情变化 / 拒绝暂缓",
        stage = RecordStage.COMM_DISCHARGE,
        docTypeId = DocumentType.COMM_CHANGE.id,
        sectionKey = SectionKeys.COMM,
        rawTemplate = """
于【年-月-日 时:分】，与【患者本人及家属（写明关系）】沟通：
1. 病情变化／核心事项：【实际发生的病情变化，或患方拟拒绝/暂缓的具体检查及治疗项目】。
2. 判断、处置与风险告知：已说明目前临床判断、拟采取的调整处置及替代方案，以及【病情恶化风险／拒绝或暂缓该项目可能导致的漏诊、延误治疗及不良后果】；费用变化：【具体说明】。
3. 患方意见及后续安排：患方充分了解相关风险后，表示【理解并同意调整处置／坚持拒绝或暂缓，原因：【】】，已告知观察警示症状及随时复评通道，双方签署。
        """.trimIndent(),
        hint = "拒绝/暂缓须写明具体项目、原因、风险告知及后续安排"
    )

    private fun buildCommDischargeSpec(): TemplateBlockSpec = TemplateBlockSpec(
        title = "医患沟通 · 出院前谈话",
        stage = RecordStage.COMM_DISCHARGE,
        docTypeId = DocumentType.COMM_DISCHARGE.id,
        sectionKey = SectionKeys.COMM,
        rawTemplate = """
于【年-月-日 时:分】，与【患者本人及家属（写明关系）】沟通：
患者现无明显胸闷、胸痛及肩背部放射痛，无明显气促、心悸、头晕或晕厥，无恶心、呕吐及腹痛、腹泻，精神尚可，饮食、睡眠及大小便无明显异常，生命体征稳定，结合治疗反应及复查结果评估可出院。
已向患者及家属说明本次诊疗经过、目前病情及后续管理重点，逐药核对出院带药的名称、剂量、服法及复评安排，强调出院带药不可自行漏服或停用。
交代低盐低脂饮食、戒烟、限制饮酒，注意保暖、预防感染，规律作息，避免熬夜、过度劳累及情绪激动；按康复安排循序渐进恢复活动，按病情监测血压、心率和体重，管理血脂、血糖。
已说明门诊随访时间、复查项目及待回报告追踪方式；如出院后出现胸痛、气促加重、晕厥、明显出血等警示症状，立即就医。患者及家属表示理解并同意出院安排，双方签署。
        """.trimIndent(),
        hint = "交代诊断疗效、逐药核对、生活管理、复查与警示症状"
    )

    /* ==================== 6. 出院记录（24h 内） ==================== */

    private fun buildDischargeNoteSpecs(d: String): List<TemplateBlockSpec> {
        val edu = defaultHealthEducationFor(d)
        return listOf(
            TemplateBlockSpec(
                title = "出院 · 入院时情况",
                stage = RecordStage.COMM_DISCHARGE,
                docTypeId = DocumentType.DISCHARGE_NOTE.id,
                sectionKey = SectionKeys.DISCHARGE_ADMIT,
                rawTemplate = """
入院诊断：{{初步诊断}}    入院日期：{{入院时间}}
出院诊断：{{最终诊断}}    出院日期：【年-月-日】
手术／操作名称：【实际名称及日期；未行手术者删去本行】
入院时情况：患者因“{{主诉}}”入院，【简要概括主要症状及相关既往史】；入院查体：{{生命体征}}，【心肺及水肿等重点阳性/关键阴性体征】；入院初检：{{关键辅检}}。
                """.trimIndent(),
                hint = "核对入院/出院诊断与日期，切忌张冠李戴"
            ),
            TemplateBlockSpec(
                title = "出院 · 诊疗经过",
                stage = RecordStage.COMM_DISCHARGE,
                docTypeId = DocumentType.DISCHARGE_NOTE.id,
                sectionKey = SectionKeys.DISCHARGE_COURSE,
                rawTemplate = """
实验室检查：【日期、关键指标及住院期间动态变化】。
器械检查：【日期、心电图/心脏超声/CT/造影等主要所见及结论】。
诊疗经过：入院后予【主要药物治疗及调整原因】；【若行介入/手术：于某日行某术，术中所见及结果】；经治疗后症状【明显缓解/控制平稳】，住院期间【无明显并发症／并发症及处理经过】，复查指标稳定，符合出院指征。
                """.trimIndent(),
                hint = "实验室动态 + 器械检查 + 治疗/手术结果 + 出院依据"
            ),
            TemplateBlockSpec(
                title = "出院 · 出院情况与医嘱",
                stage = RecordStage.COMM_DISCHARGE,
                docTypeId = DocumentType.DISCHARGE_NOTE.id,
                sectionKey = SectionKeys.DISCHARGE_ORDERS,
                rawTemplate = """
出院情况：患者病情好转，目前无明显【原主要症状】，生命体征平稳，【心肺查体及水肿转归】；尚存问题：【无／具体待追踪项】。伤口愈合：【穿刺点/切口干燥无渗血／不适用】。
出院医嘱：
1. 生活与指标管理：【低盐低脂饮食、戒烟限酒、居家监测血压/心率/体重及个体化达标值】。
2. 活动与警示：循序渐进恢复活动；出现持续胸痛、明显气促、晕厥或明显出血立即就医；【需复查异常项或他科就诊安排】。
3. 出院带药（与处方一致，逐药写全通用名、规格、每次剂量、途径、频次、疗程/复评时间）：
   ①【药名 规格 每次剂量 口服 每日几次 疗程】
   ②【药名 规格 每次剂量 口服 每日几次 疗程】
4. 门诊随诊：出院后【1–2周／4周】至心内科门诊复诊，复查【血常规/肝肾功/电解质/血脂/心电图等】；待回报告获取方式：【】。
                """.trimIndent(),
                hint = "出院带药须含通用名、规格、每次剂量、途径、频次与疗程"
            ),
            TemplateBlockSpec(
                title = "出院 · ${edu.title}",
                stage = RecordStage.COMM_DISCHARGE,
                docTypeId = DocumentType.DISCHARGE_NOTE.id,
                sectionKey = SectionKeys.HEALTH_EDU,
                rawTemplate = edu.content,
                hint = "已按当前疾病谱自动匹配对应指南宣教，可直接单块发入 HIS"
            )
        )
    }

    /* ==================== 7. 临床复盘笔记（学习专用，不发 HIS） ==================== */

    private fun buildRetrospectiveSpec(d: String): TemplateBlockSpec = TemplateBlockSpec(
        title = "临床复盘与学习笔记",
        stage = RecordStage.RETROSPECTIVE,
        docTypeId = DocumentType.RETRO_NOTE.id,
        sectionKey = SectionKeys.RETRO_NOTE,
        rawTemplate = """
【仅供个人临床复盘，本块不会发送到电脑 HIS】
一、入院初始态 vs 最终诊断
- 入院初判：{{初步诊断}}（主诉：{{主诉}}）
- 最终确诊：{{最终诊断}}
- 诊断演变／修正原因：【入院后哪项关键检查、体征或治疗反应改变了判断？】

二、鉴别诊断与临床思维转折
- 当初最容易误诊/漏诊的点：【】
- 上级医师查房核心思路：【】

三、指南要点与下次改进
- 关键指南目标／评分／用药滴定：【】
- 下次遇到类似病例的问诊/查体/文书改进点：【】
        """.trimIndent(),
        hint = "仅供个人回顾学习与 Obsidian 沉淀，不发送给电脑"
    )
}
