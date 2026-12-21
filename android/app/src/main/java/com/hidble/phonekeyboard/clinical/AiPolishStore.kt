package com.hidble.phonekeyboard.clinical

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AiProviderPreset(
    val id: String,
    val label: String,
    val baseUrl: String,
    val model: String
)

data class AiPromptPreset(
    val id: String,
    val label: String,
    val desc: String,
    val prompt: String
)

enum class ThinkingEffort(
    val id: String,
    val label: String,
    val desc: String
) {
    DEFAULT("default", "默认", "按模型默认策略"),
    NONE("none", "关闭思考", "极速直出，日常润色推荐"),
    LOW("low", "轻度", "轻量思考，兼顾速度"),
    MEDIUM("medium", "中度", "平衡逻辑与速度"),
    HIGH("high", "深度", "复杂鉴别/查房分析");

    companion object {
        fun fromId(raw: String?): ThinkingEffort =
            entries.firstOrNull { it.id == raw } ?: DEFAULT
    }
}

data class AiPolishConfig(
    val executionMode: AiExecutionMode = AiExecutionMode.API,
    val externalAiApp: ExternalAiApp = ExternalAiApp.CHATGPT,
    val preferShareIntentForRelay: Boolean = true,
    val baseUrl: String = AiPolishStore.DEFAULT_BASE_URL,
    val apiKey: String = "",
    val model: String = AiPolishStore.DEFAULT_MODEL,
    val thinkingEffort: ThinkingEffort = ThinkingEffort.DEFAULT,
    val systemPrompt: String = AiPolishStore.DEFAULT_SYSTEM_PROMPT,
    val quickPolishPrompt: String = AiPolishStore.DEFAULT_QUICK_POLISH_PROMPT,
    val blockPolishPrompt: String = AiPolishStore.DEFAULT_BLOCK_POLISH_PROMPT,
    val admissionSplitPrompt: String = AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT,
    val firstCoursePrompt: String = AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
    val dxBasisPrompt: String = AiPolishStore.DEFAULT_DX_BASIS_PROMPT,
    val ddxPrompt: String = AiPolishStore.DEFAULT_DDX_PROMPT,
    val courseAnalysisPlanPrompt: String = AiPolishStore.DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT,
    val assessCommPrompt: String = AiPolishStore.DEFAULT_ASSESS_COMM_PROMPT,
    val dischargeCoursePrompt: String = AiPolishStore.DEFAULT_DISCHARGE_COURSE_PROMPT,
    val temperature: Float = 0.2f,
    val cachedModels: List<String> = emptyList()
) {
    val isApiConfigured: Boolean
        get() = baseUrl.trim().isNotEmpty() && apiKey.trim().isNotEmpty() && model.trim().isNotEmpty()

    val isExternalRelayMode: Boolean
        get() = executionMode == AiExecutionMode.EXTERNAL_APP

    val isConfigured: Boolean
        get() = isApiConfigured

    val isReadyForDefaultAction: Boolean
        get() = isExternalRelayMode || isApiConfigured
}

/**
 * AI 配置本机持久层（仅存本机私有目录，绝不写入日志或导出文件）。
 * - 全局系统提示词默认留空，由医生按需选用预设或自行编写；
 * - App 内全部 9 个 AI 场景的提示词与规则均独立持久化、在「AI 配置」页透明展示并支持自由编辑/恢复推荐/清空。
 */
object AiPolishStore {

    private const val TAG = "AiPolishStore"
    private const val PREFS_NAME = "airkey_ai_polish_prefs"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "airkey_ai_api_key_aes_v1"
    private const val ENC_PREFIX = "enc_v1:"
    private const val KEY_EXECUTION_MODE = "execution_mode_v1"
    private const val KEY_EXTERNAL_AI_APP = "external_ai_app_v1"
    private const val KEY_PREFER_SHARE_INTENT = "prefer_share_intent_relay_v1"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_THINKING_EFFORT = "thinking_effort"
    private const val KEY_SYSTEM_PROMPT = "system_prompt"
    private const val KEY_QUICK_POLISH_PROMPT = "quick_polish_prompt"
    private const val KEY_BLOCK_POLISH_PROMPT = "block_polish_prompt"
    private const val KEY_ADMISSION_SPLIT_PROMPT = "admission_split_prompt"
    private const val KEY_FIRST_COURSE_PROMPT = "first_course_prompt"
    private const val KEY_DX_BASIS_PROMPT = "dx_basis_prompt"
    private const val KEY_DDX_PROMPT = "ddx_prompt"
    private const val KEY_COURSE_ANALYSIS_PLAN_PROMPT = "course_analysis_plan_prompt"
    private const val KEY_ASSESS_COMM_PROMPT = "assess_comm_prompt"
    private const val KEY_DISCHARGE_COURSE_PROMPT = "discharge_course_prompt"
    private const val KEY_AUTO_AI_COMM_ENABLED = "auto_ai_comm_enabled"
    private const val KEY_TEMPERATURE = "temperature"
    private const val KEY_CACHED_MODELS = "cached_models"
    private const val KEY_PROMPT_EMPTY_MIGRATED = "prompt_empty_default_migrated_v1"
    private const val KEY_PROMPT_CONCISE_MIGRATED_V2 = "prompt_concise_v2_migrated"
    private const val KEY_PROMPT_CLINICAL_TEMPLATE_MIGRATED_V3 = "prompt_clinical_template_v3_migrated"

    const val DEFAULT_BASE_URL = "https://api.deepseek.com"
    const val DEFAULT_MODEL = "deepseek-chat"
    const val DEFAULT_SYSTEM_PROMPT = ""

    val DEFAULT_QUICK_POLISH_PROMPT: String =
        "请修正以下文字的语音错别字、标点与语病，保持原意、不扩写、不增补未提及信息，篇幅与原文基本相当；仅直接输出纯文本正文（不要 Markdown 井号、星号或解释）。"

    val DEFAULT_BLOCK_POLISH_PROMPT: String =
        "请按本病历分块规范润色上述草稿：忠于原始事实与数值单位、严禁编造或抄录模板虚构数值；去口语赘词、简明客观（主诉控制在20字以内）；若为现病史且草稿未交代发病以来一般情况，参照模板中「一般情况常规模板」精炼收尾并自动剔除与前文阳性症状冲突的表述；若为病例特点，须保留2–3行基本生命体征与查体概括；直接输出可录入 HIS 的纯文本正文，不要 Markdown 井号、星号或额外说明。"

    val DEFAULT_ADMISSION_SPLIT_PROMPT: String = """
1. 【忠实提炼块】（主诉、现病史、辅检、初步诊断等）：忠于原文，规范术语与计量单位；主诉≤20字（主症+时长，加重注加重时间）；现病史按时间序紧凑写全关键要素（约200–350字，按鉴别需要选写阴性），末尾须交代发病以来一般情况——原文未提及的常规项参照现病史「一般情况常规模板」补全，与前文阳性症状（如纳差、失眠、腹泻、少尿、黑便、消瘦等）冲突的项须如实改写，严禁前后矛盾；未提及辅检输出""；初步诊断逐项编号列出。
2. 【模板特异性前置块】（既往史、个人史、婚育史、家族史、体格检查）：先把原文提及的阳性/特异性信息（慢病用药、过敏、烟酒、实测生命体征与异常体征）前置写明，再参照参考模板精炼补全其余常规阴性项，自动剔除与前文矛盾的否认句。
3. 严禁编造未提及数据或把模板范例虚构数值抄入正文。
    """.trimIndent()

    val DEFAULT_FIRST_COURSE_PROMPT: String = """
依据入院记录精炼生成首次病程核心块，严禁编造未提及数值或体征：
1. 病例特点（约220–350字）：高度浓缩患者概况与主诉、起病演变及院前诊治疗效、相关既往/危险因素/过敏史、入院查体概括与关键辅检；其中查体须保留2–3行基本生命体征与心肺腹/双下肢概括（实测生命体征与阳性/具鉴别意义体征前置替换，其余常规部位参照「查体概括常规模板」精炼概括，未提供具体生命体征数值时保留「___」占位，严禁整段照抄入院长查体，也不要省略基本查体概括）；严禁照抄整段现病史。
2. 初步诊断：入院已明确时须逐字一致；未明确时按主病在前、伴随病在后编号列出，未确诊写“××待查”。
3. 诊断依据（每条主要诊断约80–130字）：严格对应每条初步诊断，按①②③分列具体病史、关键体征与辅检数值单位，严禁写“现病史+既往史+查体+辅检”套话，不展开鉴别或治疗。
    """.trimIndent()

    val DEFAULT_DX_BASIS_PROMPT: String = """
严格以最新【初步诊断】为唯一清单，结合患者资料逐条精炼生成「诊断依据」：
1. 每个主要诊断及重要伴随诊断独立成项，按①②③列核心病史、关键阳性/鉴别阴性体征及辅检数值单位，每条诊断约80–120字；
2. 严禁简写“现病史+既往史+查体+辅检”或“见现病史”，也不要整段复述现病史或展开鉴别/治疗；
3. 尚缺直接证据者如实写明临床线索与拟查项目，严禁编造数据；直接输出纯文本，无 Markdown 符号。
    """.trimIndent()

    val DEFAULT_DDX_PROMPT: String = """
结合患者临床资料精炼生成「鉴别诊断」，严禁编造数据，直接输出纯文本（无 Markdown 符号）：
1. 固定结构：疾病名称＋支持/不支持证据＋下一步排查或观察措施，语言简练，不写教科书式机理科普；
2. 首次病程鉴别：围绕医生拟鉴病名（未指定则选3–5种最需鉴别疾病），每病1–2句，总计约200–280字；
3. 查房递进鉴别：结合首程原鉴别与今日新增查体/检查结果缩小范围，仅写已有新证据排除、聚焦或待排项，约80–150字，严禁照搬首程。
    """.trimIndent()

    val DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT: String = """
结合基线资料、今日症状查体/新辅检及医生要点，精炼生成可直接录入 HIS 的纯文本（无 Markdown 符号，严禁编造数据或未下达医嘱）：
1. 查房「病情分析与诊断依据」（约100–180字）：紧扣今日症状变化、新检查临床意义、当前疗效风险及诊断维持/修正依据，严禁复述前文已写查体或照搬首程；
2. 查房「诊疗计划」（约100–160字）：分点写明继续或调整方案及理由、待回结果、复查/监测指标与复评时间；
3. 日常病程「病情分析与诊疗计划」（约80–150字）：紧凑合并写清今日病情判断、疗效观察与后续处置调整。
    """.trimIndent()

    val DEFAULT_ASSESS_COMM_PROMPT: String = """
严格依据已提供的患者真实资料精炼生成 HIS 纯文本正文（无 Markdown 符号，严禁编造数值、时间、费用或用药，未提供项留「___」或「【待核对】」），去套话与重复铺陈：
1. 入院/出院评估（约220–320字）：按规范四维结构紧扣本例事实提炼，每维1–2句，不复述完整病史和鉴别诊断；
2. 入院首次/出院前沟通（约220–350字）：按规范条目客观交代本例病情、核心方案与主要风险、费用/带药复诊与急症警示、患方意见签署，不写空洞安慰套话；
3. 结果回报/病情变化/拒绝暂缓沟通（约120–220字）：直奔核心通报新结果意义或变化/拒查事项、处置方案与风险替代、费用与患方确认。
    """.trimIndent()

    val DEFAULT_DISCHARGE_COURSE_PROMPT: String = """
汇总住院资料高度概括生成出院记录「诊疗经过」纯文本（无 Markdown 符号，严禁编造化验、药量或日期，缺项用「【待核对】」）：
1. 按【实验室检查】（关键异常及前后动态变化，留日期与单位）→【器械检查】（关键所见与结论）→【诊疗经过】（核心治疗及调整理由、手术/操作经过与结果、疗效转归、并发症处理及出院依据）归并提炼；
2. 常规住院控制在约250–450字（复杂或手术病例按事实适度增加），严禁按天流水账罗列、严禁抄入鉴别诊断或重复常规阴性查体。
    """.trimIndent()

    /** v1 旧版默认提示词对照表：仅用于对未手改过提示词的老用户无感升级至 v2 精简规范版，绝不覆盖用户自定义内容 */
    private val LEGACY_V1_TO_V2_PROMPTS: Map<String, Pair<String, String>> = mapOf(
        KEY_QUICK_POLISH_PROMPT to (
            "请帮我将以下文字润色通顺、修正语音听写错别字与标点，保持原意不变，仅直接输出润色后的纯文本（不要 Markdown 井号、星号或多余解释）。" to
                DEFAULT_QUICK_POLISH_PROMPT
            ),
        KEY_BLOCK_POLISH_PROMPT to (
            "请对照本模块的临床书写规范与语言风格润色上述原始草稿：忠于原事实不编造数据、修正语音听写同音错别字与计量单位，直接输出可粘贴进医院 HIS 系统的纯文本正文（不要 Markdown 标题或星号）。" to
                DEFAULT_BLOCK_POLISH_PROMPT
            ),
        KEY_ADMISSION_SPLIT_PROMPT to (
            """
1. 标记为【忠实提炼块】（主诉、现病史、实验室及器械检查、初步诊断等）：严格忠于原始记录提炼整理，规范医学术语与计量单位；若原始记录完全未提及辅助检查内容，对应值输出空字符串 ""；初步诊断若原文未明说但病史充分，可给出倾向性拟诊。
2. 标记为【模板特异性前置块】（既往史、个人史、婚育史、家族史、体格检查）：
   - 第一步：务必把原始记录中提及的该患者特异性/阳性信息（如已有慢病、手术外伤史、过敏史、烟酒史、月经异常、家族病史、实测生命体征与异常阳性体征）醒目放在该段最前面；
   - 第二步：紧随其后，参照该块的「参考模板」补全其余常规阴性/常规查体表述，并自动剔除或改写与前面阳性发现相矛盾的阴性语句（例如前面写了高血压10年，后面绝不能出现“否认高血压”）。
            """.trimIndent() to DEFAULT_ADMISSION_SPLIT_PROMPT
            ),
        KEY_FIRST_COURSE_PROMPT to (
            """
1. 病例特点：高度浓缩提炼入院记录，依次涵盖患者概况与主诉、起病及演变、相关既往史/危险因素、重点阳性及具鉴别意义的阴性体征、关键辅助检查结果；严禁编造入院记录未提及的检查数值或体征。
2. 初步诊断：若入院记录已明确初步诊断，须与入院记录完全一致；若入院记录未写，再按主要诊断在前、并发症及伴随病在后的顺序列出，未完全确诊者可写“××待查”。
3. 诊断依据：严格围绕上述初步诊断，按①②③逐条结合具体病史、查体发现与辅助检查证据支撑每个主要诊断，严禁写“现病史+既往史+查体+辅检”这类空洞套话。
            """.trimIndent() to DEFAULT_FIRST_COURSE_PROMPT
            ),
        KEY_DX_BASIS_PROMPT to (
            """
请严格以医生当前确认的【初步诊断】为唯一诊断清单，结合【患者入院记录/入院采集信息】，逐条生成规范的「诊断依据」：
1. 按①②③分别对应每一条主要诊断及重要伴随诊断，写全具体病史证据、阳性及具鉴别意义的阴性体征、以及已回报辅助检查数值与单位；
2. 严禁简写为“现病史+既往史+查体+辅检”或“见现病史”（丙级病历红线）；
3. 若医生在原入院基础上修改或增添了初步诊断，必须完整覆盖最新全部诊断；尚缺乏直接检查证据者应如实写明现有临床线索及拟完善检查，严禁编造未提及的数值或体征；
4. 直接输出可录入医院 HIS 的纯文本正文，不要 Markdown 井号（#）或星号（**）。
            """.trimIndent() to DEFAULT_DX_BASIS_PROMPT
            ),
        KEY_DDX_PROMPT to (
            "请结合上述患者入院信息与医学临床知识，围绕医生口述的疾病（若未指定具体病名则结合入院记录列出最需鉴别的 3–5 种常见疾病），逐一展开规范的「鉴别诊断」（说明疾病名称、支持依据、不支持/排除要点及必要时的进一步排查检查）；格式自然清晰，直接输出纯文本正文（勿用 Markdown 井号或星号）。" to
                DEFAULT_DDX_PROMPT
            ),
        KEY_COURSE_ANALYSIS_PLAN_PROMPT to (
            """
请结合【患者首次病程/入院基线资料】、【本次病程已录入的当日症状查体与新回报辅助检查】以及【医生录入的当日变化或新医嘱要点】，针对当前病历模块生成规范中文正文：
1. 若当前模块为「病情分析与诊断依据」：围绕今日新增症状演变、查体变化及新辅助检查结果分析临床意义，评估当前疗效与风险，明确维持或修正诊断的依据（严禁整段机械照搬首程）；
2. 若当前模块为「诊疗计划」或「病情分析与诊疗计划」：结合最新病情变化与医生给出的新医嘱/调药意图，分点清晰写明当前病情判断、继续或调整治疗的具体措施及理由、待回报告追踪、复查安排及观察沟通重点；
3. 严禁编造未提供的检查数值、药物剂量或未下达的操作医嘱；
4. 直接输出纯文本正文，不要 Markdown 井号（#）、星号（**）或多余解释。
            """.trimIndent() to DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT
            ),
        KEY_ASSESS_COMM_PROMPT to (
            """
请结合上方提供的患者病历资料与本模块结构要求，严谨生成可直接录入医院 HIS 的中文纯文本正文：
1. 若为「入院评估」：依据首次病程（或入院记录）严格按「一、诊断评估；二、诊疗计划评估；三、疗效评估；四、预后评估」四维提炼，突出该患者的具体诊断、拟查项目、核心方案与并发症防范；
2. 若为「出院评估」：综合出院记录、全部病程时间轴与入院基线，按「一、诊断评估（入/出院诊断符合度）；二、疗效评估（症状与检查前后对比及转归）；三、出院状态与预后评估；四、延续随访评估（带药核对/复诊/宣教）」四维总结；
3. 若为「入院首次谈话 / 出院前谈话」等医患沟通：贴合本患者的实际诊断、核心方案、专病风险或出院带药/复诊要点生成规范告知正文；资料中未给出的沟通时间、家属关系、预估费用及具体带药规格请保留「___」或「【待核对】」占位符，严禁编造；
4. 仅输出纯文本正文，不要 Markdown 井号（#）或星号（**）。
            """.trimIndent() to DEFAULT_ASSESS_COMM_PROMPT
            ),
        KEY_DISCHARGE_COURSE_PROMPT to (
            """
请汇总上方提供的【患者入院基线】与【住院期间全部病程时间轴（首程、查房与日常病程）】，生成规范、精炼的出院记录「诊疗经过」纯文本正文：
1. 按临床惯例依次提炼：【实验室及器械检查】（按时间序摘录住院期间关键阳性/具对比意义的阴性检查及动态复查变化，保留原日期与单位）→【诊疗经过】（入院后核心监护与药物治疗、中途调整方案及理由、有创操作/手术经过及结果（如有）、症状体征及指标好转趋势、并发症处理及达出院标准依据）；
2. 严格忠于已有病历记录，严禁编造未提及的化验数值、药物剂量、手术日期或住院天数；资料不足处用「【待核对】」留槽；
3. 直接输出纯文本正文，不要 Markdown 井号（#）或星号（**）。
            """.trimIndent() to DEFAULT_DISCHARGE_COURSE_PROMPT
            )
    )

    /** v2 旧版默认提示词对照表：用于无感升级至 v3（补齐现病史一般情况与首程病例特点 2–3 行查体概括规则），绝不覆盖用户手改内容 */
    internal val LEGACY_V2_TO_V3_PROMPTS: Map<String, Pair<String, String>> = mapOf(
        KEY_BLOCK_POLISH_PROMPT to (
            "请按本病历分块规范润色上述草稿：忠于原始事实与数值单位、严禁编造或抄录模板虚构数值；去口语赘词、简明客观，不堆砌无鉴别意义的阴性表述（主诉控制在20字以内）；直接输出可录入 HIS 的纯文本正文，不要 Markdown 井号、星号或额外说明。" to
                DEFAULT_BLOCK_POLISH_PROMPT
            ),
        KEY_ADMISSION_SPLIT_PROMPT to (
            """
1. 【忠实提炼块】（主诉、现病史、辅检、初步诊断等）：忠于原文，规范术语与计量单位；主诉≤20字（主症+时长，加重注加重时间）；现病史按时间序紧凑写全关键要素（约200–350字，按鉴别需要选写阴性，严禁前后时间或二便矛盾）；未提及辅检输出""；初步诊断逐项编号列出。
2. 【模板特异性前置块】（既往史、个人史、婚育史、家族史、体格检查）：先把原文提及的阳性/特异性信息（慢病用药、过敏、烟酒、实测生命体征与异常体征）前置写明，再参照参考模板精炼补全其余常规阴性项，自动剔除与前文矛盾的否认句。
3. 严禁编造未提及数据或把模板范例虚构数值抄入正文。
            """.trimIndent() to DEFAULT_ADMISSION_SPLIT_PROMPT
            ),
        KEY_FIRST_COURSE_PROMPT to (
            """
依据入院记录精炼生成首次病程核心块，严禁编造未提及数值或体征：
1. 病例特点（约200–300字）：高度浓缩患者概况与主诉、起病演变及院前诊治疗效、相关既往/危险因素/过敏史、重点查体与关键辅检；无鉴别意义的常规阴性项不必写入，严禁照抄整段现病史。
2. 初步诊断：入院已明确时须逐字一致；未明确时按主病在前、伴随病在后编号列出，未确诊写“××待查”。
3. 诊断依据（每条主要诊断约80–130字）：严格对应每条初步诊断，按①②③分列具体病史、关键体征与辅检数值单位，严禁写“现病史+既往史+查体+辅检”套话，不展开鉴别或治疗。
            """.trimIndent() to DEFAULT_FIRST_COURSE_PROMPT
            )
    )

    private const val LEGACY_AUTO_PROMPT_PREFIX = "你是一位严谨的临床住院医师病历书写规范助手。"

    val PRESETS: List<AiProviderPreset> = listOf(
        AiProviderPreset("deepseek", "DeepSeek", "https://api.deepseek.com", "deepseek-chat")
    )

    val PROMPT_PRESETS: List<AiPromptPreset> = listOf(
        AiPromptPreset(
            id = "clinical_block",
            label = "临床病历规范润色",
            desc = "贴合住院病历各分块规范与专业语言风格，忠于事实不编造",
            prompt = """
你是一位严谨的临床住院医师病历书写助手，请将医生语音听写或手写草稿整理、润色为可直接录入医院 HIS 系统的规范中文临床病历正文。

书写规范要求：
1. 忠于原始事实：仅基于医生提供的病史、体征、检查与用药信息整理，严禁凭空编造未提及的阳性症状、异常体征、数值、药名或剂量；严禁把模板示例里的虚构数值抄入正文。
2. 符合分块规范与语言风格：修正语音听写同音错别字与标点，统一规范医学术语与法定计量单位（如 mmHg、mg、ng/L、mmol/L、次/分），按当前病历分块的临床逻辑顺畅组织语序，客观、精炼、前后一致。
3. 纯正文输出：仅输出整理后的纯文本正文，不要输出 Markdown 标题（#）、加粗星号（**）、额外解释开场白或结语。
            """.trimIndent()
        ),
        AiPromptPreset(
            id = "concise_medical",
            label = "口语转简洁书面语",
            desc = "保留全部口述细节，快速转为简洁客观的医学书面表达",
            prompt = """
请将以下临床口述记录转为简洁、规范、客观的医学书面语：修正语音错别字与口语停顿词，规范医学术语与计量单位，完整保留原始时间节点、数值和临床事实，不添加未提及内容，仅直接输出纯文本正文。
            """.trimIndent()
        ),
        AiPromptPreset(
            id = "general_quick",
            label = "通用快速润色",
            desc = "适用于极简/快速输入模式：纠错通顺、保持原意",
            prompt = """
请帮我将以下文字修正错别字与标点、理顺语序，使其清晰自然且严格保持原意，直接输出润色后的纯文本，不要添加多余解释或 Markdown 格式。
            """.trimIndent()
        )
    )

    private val lock = Any()
    private var initialized = false
    private val _config = MutableStateFlow(AiPolishConfig())
    val config: StateFlow<AiPolishConfig> = _config.asStateFlow()
    private val _keyStoreWarning = MutableStateFlow<String?>(null)
    val keyStoreWarning: StateFlow<String?> = _keyStoreWarning.asStateFlow()
    private val _hasPreservedEncryptedKey = MutableStateFlow(false)
    val hasPreservedEncryptedKey: StateFlow<Boolean> = _hasPreservedEncryptedKey.asStateFlow()

    internal enum class ApiKeySaveAction {
        WRITE_NEW,
        CLEAR,
        PRESERVE_EXISTING,
        REJECT_ENCRYPT_FAILURE
    }

    internal fun resolveApiKeySaveAction(
        newApiKey: String,
        hasPreservedCiphertext: Boolean,
        explicitClearApiKey: Boolean,
        encryptSucceeded: Boolean
    ): ApiKeySaveAction = when {
        newApiKey.isEmpty() && hasPreservedCiphertext && !explicitClearApiKey -> ApiKeySaveAction.PRESERVE_EXISTING
        newApiKey.isEmpty() -> ApiKeySaveAction.CLEAR
        encryptSucceeded -> ApiKeySaveAction.WRITE_NEW
        else -> ApiKeySaveAction.REJECT_ENCRYPT_FAILURE
    }

    fun clearKeyStoreWarning() {
        _keyStoreWarning.value = null
    }

    /** 密钥库曾短暂繁忙导致已存密文暂未解密时，允许用户在设置页免重启重试解密 */
    fun retryKeystoreDecrypt(context: Context): Boolean {
        val app = context.applicationContext
        initialize(app)
        synchronized(lock) {
            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawSavedKey = prefs.getString(KEY_API_KEY, "").orEmpty()
            if (rawSavedKey.isEmpty() || !rawSavedKey.startsWith(ENC_PREFIX)) {
                _hasPreservedEncryptedKey.value = false
                _keyStoreWarning.value = null
                return true
            }
            val decoded = decryptApiKey(rawSavedKey, prefs)
            if (decoded.isNotEmpty()) {
                _keyStoreWarning.value = null
                _hasPreservedEncryptedKey.value = false
                _config.value = _config.value.copy(apiKey = decoded)
                return true
            }
            return false
        }
    }

    fun initialize(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (initialized) return
            initialized = true
            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val models = runCatching {
                val arr = JSONArray(prefs.getString(KEY_CACHED_MODELS, "[]"))
                buildList {
                    for (i in 0 until arr.length()) {
                        val m = arr.optString(i).trim()
                        if (m.isNotEmpty()) add(m)
                    }
                }
            }.getOrDefault(emptyList())

            var savedPrompt = prefs.getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT).orEmpty()
            if (!prefs.getBoolean(KEY_PROMPT_EMPTY_MIGRATED, false)) {
                if (savedPrompt.startsWith(LEGACY_AUTO_PROMPT_PREFIX) && savedPrompt.contains("严禁凭空编造任何临床事实")) {
                    savedPrompt = DEFAULT_SYSTEM_PROMPT
                }
                prefs.edit()
                    .putString(KEY_SYSTEM_PROMPT, savedPrompt)
                    .putBoolean(KEY_PROMPT_EMPTY_MIGRATED, true)
                    .apply()
            }

            if (!prefs.getBoolean(KEY_PROMPT_CONCISE_MIGRATED_V2, false)) {
                val editor = prefs.edit()
                LEGACY_V1_TO_V2_PROMPTS.forEach { (prefKey, pair) ->
                    val (oldDefault, newDefault) = pair
                    if (prefs.contains(prefKey)) {
                        val stored = prefs.getString(prefKey, "").orEmpty().trim()
                        if (stored == oldDefault.trim()) {
                            editor.putString(prefKey, newDefault)
                        }
                    }
                }
                editor.putBoolean(KEY_PROMPT_CONCISE_MIGRATED_V2, true).apply()
            }

            if (!prefs.getBoolean(KEY_PROMPT_CLINICAL_TEMPLATE_MIGRATED_V3, false)) {
                val editor = prefs.edit()
                LEGACY_V2_TO_V3_PROMPTS.forEach { (prefKey, pair) ->
                    val (oldDefault, newDefault) = pair
                    if (prefs.contains(prefKey)) {
                        val stored = prefs.getString(prefKey, "").orEmpty().trim()
                        if (stored == oldDefault.trim()) {
                            editor.putString(prefKey, newDefault)
                        }
                    }
                }
                editor.putBoolean(KEY_PROMPT_CLINICAL_TEMPLATE_MIGRATED_V3, true).apply()
            }

            fun readScenePrompt(key: String, defaultValue: String): String =
                if (prefs.contains(key)) prefs.getString(key, "").orEmpty() else defaultValue

            val rawSavedKey = prefs.getString(KEY_API_KEY, "").orEmpty()
            val decodedKey = decryptApiKey(rawSavedKey, prefs)
            // 自动将旧版明文 API Key 无感升级为 Android Keystore AES-GCM 密文存储
            if (rawSavedKey.isNotEmpty() && !rawSavedKey.startsWith(ENC_PREFIX) && decodedKey.isNotEmpty()) {
                val encrypted = encryptApiKey(decodedKey)
                if (encrypted != null && encrypted.startsWith(ENC_PREFIX)) {
                    prefs.edit().putString(KEY_API_KEY, encrypted).apply()
                }
            }

            _config.value = AiPolishConfig(
                executionMode = AiExecutionMode.fromId(prefs.getString(KEY_EXECUTION_MODE, AiExecutionMode.API.id)),
                externalAiApp = ExternalAiApp.fromId(prefs.getString(KEY_EXTERNAL_AI_APP, ExternalAiApp.CHATGPT.id)),
                preferShareIntentForRelay = prefs.getBoolean(KEY_PREFER_SHARE_INTENT, true),
                baseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL).orEmpty().ifBlank { DEFAULT_BASE_URL },
                apiKey = decodedKey,
                model = prefs.getString(KEY_MODEL, DEFAULT_MODEL).orEmpty().ifBlank { DEFAULT_MODEL },
                thinkingEffort = ThinkingEffort.fromId(prefs.getString(KEY_THINKING_EFFORT, ThinkingEffort.DEFAULT.id)),
                systemPrompt = savedPrompt,
                quickPolishPrompt = readScenePrompt(KEY_QUICK_POLISH_PROMPT, DEFAULT_QUICK_POLISH_PROMPT),
                blockPolishPrompt = readScenePrompt(KEY_BLOCK_POLISH_PROMPT, DEFAULT_BLOCK_POLISH_PROMPT),
                admissionSplitPrompt = readScenePrompt(KEY_ADMISSION_SPLIT_PROMPT, DEFAULT_ADMISSION_SPLIT_PROMPT),
                firstCoursePrompt = readScenePrompt(KEY_FIRST_COURSE_PROMPT, DEFAULT_FIRST_COURSE_PROMPT),
                dxBasisPrompt = readScenePrompt(KEY_DX_BASIS_PROMPT, DEFAULT_DX_BASIS_PROMPT),
                ddxPrompt = readScenePrompt(KEY_DDX_PROMPT, DEFAULT_DDX_PROMPT),
                courseAnalysisPlanPrompt = readScenePrompt(KEY_COURSE_ANALYSIS_PLAN_PROMPT, DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT),
                assessCommPrompt = readScenePrompt(KEY_ASSESS_COMM_PROMPT, DEFAULT_ASSESS_COMM_PROMPT),
                dischargeCoursePrompt = readScenePrompt(KEY_DISCHARGE_COURSE_PROMPT, DEFAULT_DISCHARGE_COURSE_PROMPT),
                temperature = prefs.getFloat(KEY_TEMPERATURE, 0.2f).coerceIn(0f, 1f),
                cachedModels = models
            )
        }
    }

    fun current(context: Context): AiPolishConfig {
        initialize(context)
        return _config.value
    }

    /** 保存 AI 配置；若系统 Keystore 加密失败则拒绝明文落盘 API Key 并返回 false（错误详情写入 keyStoreWarning） */
    fun save(context: Context, next: AiPolishConfig, explicitClearApiKey: Boolean = false): Boolean {
        val app = context.applicationContext
        initialize(app)
        val clean = next.copy(
            baseUrl = next.baseUrl.trim().ifEmpty { DEFAULT_BASE_URL },
            apiKey = next.apiKey.trim(),
            model = next.model.trim().ifEmpty { DEFAULT_MODEL },
            systemPrompt = next.systemPrompt.trim(),
            quickPolishPrompt = next.quickPolishPrompt.trim(),
            blockPolishPrompt = next.blockPolishPrompt.trim(),
            admissionSplitPrompt = next.admissionSplitPrompt.trim(),
            firstCoursePrompt = next.firstCoursePrompt.trim(),
            dxBasisPrompt = next.dxBasisPrompt.trim(),
            ddxPrompt = next.ddxPrompt.trim(),
            courseAnalysisPlanPrompt = next.courseAnalysisPlanPrompt.trim(),
            assessCommPrompt = next.assessCommPrompt.trim(),
            dischargeCoursePrompt = next.dischargeCoursePrompt.trim(),
            temperature = next.temperature.coerceIn(0f, 1f),
            cachedModels = next.cachedModels.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        )
        synchronized(lock) {
            val hasPreserved = _hasPreservedEncryptedKey.value
            val encryptedKey: String? = if (clean.apiKey.isEmpty()) {
                null
            } else {
                encryptApiKey(clean.apiKey)
            }
            val action = resolveApiKeySaveAction(
                newApiKey = clean.apiKey,
                hasPreservedCiphertext = hasPreserved,
                explicitClearApiKey = explicitClearApiKey,
                encryptSucceeded = encryptedKey != null
            )
            val arr = JSONArray()
            clean.cachedModels.forEach(arr::put)
            val editor = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EXECUTION_MODE, clean.executionMode.id)
                .putString(KEY_EXTERNAL_AI_APP, clean.externalAiApp.id)
                .putBoolean(KEY_PREFER_SHARE_INTENT, clean.preferShareIntentForRelay)
                .putString(KEY_BASE_URL, clean.baseUrl)
                .putString(KEY_MODEL, clean.model)
                .putString(KEY_THINKING_EFFORT, clean.thinkingEffort.id)
                .putString(KEY_SYSTEM_PROMPT, clean.systemPrompt)
                .putString(KEY_QUICK_POLISH_PROMPT, clean.quickPolishPrompt)
                .putString(KEY_BLOCK_POLISH_PROMPT, clean.blockPolishPrompt)
                .putString(KEY_ADMISSION_SPLIT_PROMPT, clean.admissionSplitPrompt)
                .putString(KEY_FIRST_COURSE_PROMPT, clean.firstCoursePrompt)
                .putString(KEY_DX_BASIS_PROMPT, clean.dxBasisPrompt)
                .putString(KEY_DDX_PROMPT, clean.ddxPrompt)
                .putString(KEY_COURSE_ANALYSIS_PLAN_PROMPT, clean.courseAnalysisPlanPrompt)
                .putString(KEY_ASSESS_COMM_PROMPT, clean.assessCommPrompt)
                .putString(KEY_DISCHARGE_COURSE_PROMPT, clean.dischargeCoursePrompt)
                .putFloat(KEY_TEMPERATURE, clean.temperature)
                .putString(KEY_CACHED_MODELS, arr.toString())
                .putBoolean(KEY_PROMPT_EMPTY_MIGRATED, true)
                .putBoolean(KEY_PROMPT_CONCISE_MIGRATED_V2, true)
                .putBoolean(KEY_PROMPT_CLINICAL_TEMPLATE_MIGRATED_V3, true)
            return when (action) {
                ApiKeySaveAction.PRESERVE_EXISTING -> {
                    // 保留 SharedPreferences 中暂不可解密的合法密文，避免改提示词/接力模式误删原 API Key
                    editor.apply()
                    _config.value = clean
                    true
                }
                ApiKeySaveAction.CLEAR -> {
                    editor.putString(KEY_API_KEY, "")
                    _keyStoreWarning.value = null
                    _hasPreservedEncryptedKey.value = false
                    editor.apply()
                    _config.value = clean
                    true
                }
                ApiKeySaveAction.WRITE_NEW -> {
                    editor.putString(KEY_API_KEY, encryptedKey)
                    _keyStoreWarning.value = null
                    _hasPreservedEncryptedKey.value = false
                    editor.apply()
                    _config.value = clean
                    true
                }
                ApiKeySaveAction.REJECT_ENCRYPT_FAILURE -> {
                    // 加密失败时保留原有已保存的 API Key，绝不向内存写入未落盘的明文造成状态分裂
                    _keyStoreWarning.value = "系统安全密钥库异常，API Key 未能加密保存（已拒绝明文落盘），请重试保存"
                    editor.apply()
                    _config.value = clean.copy(apiKey = _config.value.apiKey)
                    false
                }
            }
        }
    }

    /** 仅静默持久化拉取到的可用模型列表缓存，不改动其他字段 */
    fun updateCachedModels(context: Context, models: List<String>) {
        val app = context.applicationContext
        initialize(app)
        val cleanModels = models.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        synchronized(lock) {
            val arr = JSONArray()
            cleanModels.forEach(arr::put)
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHED_MODELS, arr.toString())
                .apply()
            _config.value = _config.value.copy(cachedModels = cleanModels)
        }
    }

    /** 「+ 添加沟通（入院/出院）」自动 AI 生成开关（默认开启，并记住医生上次选择） */
    fun isAutoAiCommEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_AI_COMM_ENABLED, true)

    fun setAutoAiCommEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_AI_COMM_ENABLED, enabled)
            .apply()
    }

    private fun getOrCreateKeystoreSecret(retryOnInvalid: Boolean = true): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            try {
                (ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let { return it }
            } catch (e: UnrecoverableKeyException) {
                if (retryOnInvalid) {
                    Log.w(TAG, "Keystore entry unrecoverable, recreating alias", e)
                    runCatching { ks.deleteEntry(KEYSTORE_ALIAS) }
                    return getOrCreateKeystoreSecret(retryOnInvalid = false)
                }
                throw e
            } catch (e: KeyPermanentlyInvalidatedException) {
                if (retryOnInvalid) {
                    Log.w(TAG, "Keystore key permanently invalidated, recreating alias", e)
                    runCatching { ks.deleteEntry(KEYSTORE_ALIAS) }
                    return getOrCreateKeystoreSecret(retryOnInvalid = false)
                }
                throw e
            }
            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (e: Exception) {
            Log.w(TAG, "AndroidKeyStore unavailable", e)
            null
        }
    }

    /** 使用 AndroidKeyStore AES-256-GCM 加密 API Key；失败返回 null，绝不静默降级明文落盘 */
    private fun encryptApiKey(plain: String, retryOnInvalid: Boolean = true): String? {
        if (plain.isEmpty()) return ""
        val key = getOrCreateKeystoreSecret(retryOnInvalid = retryOnInvalid) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            "$ENC_PREFIX$ivB64:$ctB64"
        } catch (e: KeyPermanentlyInvalidatedException) {
            if (retryOnInvalid) {
                Log.w(TAG, "Encrypt failed due to invalidated key, recreating and retrying", e)
                runCatching {
                    KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }.deleteEntry(KEYSTORE_ALIAS)
                }
                encryptApiKey(plain, retryOnInvalid = false)
            } else {
                Log.w(TAG, "Encrypt API key failed after key recreate", e)
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Encrypt API key failed", e)
            null
        }
    }

    private fun decryptApiKey(stored: String, prefs: SharedPreferences? = null): String {
        if (stored.isEmpty()) {
            _hasPreservedEncryptedKey.value = false
            return ""
        }
        if (!stored.startsWith(ENC_PREFIX)) {
            _hasPreservedEncryptedKey.value = false
            return stored
        }
        val body = stored.removePrefix(ENC_PREFIX)
        val sep = body.indexOf(':')
        if (sep <= 0) {
            prefs?.edit()?.remove(KEY_API_KEY)?.apply()
            _hasPreservedEncryptedKey.value = false
            _keyStoreWarning.value = "已保存的 API Key 密文格式损坏，已清理，请重新输入并保存"
            return ""
        }
        val key = getOrCreateKeystoreSecret()
        if (key == null) {
            _hasPreservedEncryptedKey.value = true
            _keyStoreWarning.value = "系统安全密钥库暂时不可用，原 API Key 密文已保留，可点下方重试读取或重新输入"
            return ""
        }
        return try {
            val iv = Base64.decode(body.substring(0, sep), Base64.NO_WRAP)
            val ct = Base64.decode(body.substring(sep + 1), Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            _hasPreservedEncryptedKey.value = false
            String(cipher.doFinal(ct), Charsets.UTF_8)
        } catch (e: javax.crypto.AEADBadTagException) {
            Log.w(TAG, "Decrypt API key AEAD mismatch, clearing invalid ciphertext", e)
            prefs?.edit()?.remove(KEY_API_KEY)?.apply()
            _hasPreservedEncryptedKey.value = false
            _keyStoreWarning.value = "已保存的 API Key 密文已失效（可能是系统安全存储重置），已清理，请重新输入并保存"
            ""
        } catch (e: KeyPermanentlyInvalidatedException) {
            Log.w(TAG, "Decrypt API key permanently invalidated, clearing ciphertext", e)
            prefs?.edit()?.remove(KEY_API_KEY)?.apply()
            _hasPreservedEncryptedKey.value = false
            _keyStoreWarning.value = "系统安全密钥已失效，已清理旧 API Key 密文，请重新输入并保存"
            ""
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Decrypt API key malformed base64/iv, clearing ciphertext", e)
            prefs?.edit()?.remove(KEY_API_KEY)?.apply()
            _hasPreservedEncryptedKey.value = false
            _keyStoreWarning.value = "已保存的 API Key 密文格式损坏，已清理，请重新输入并保存"
            ""
        } catch (e: Exception) {
            // 瞬时 Keymaster / 息屏异常不删除合法密文，保留密文并允许设置页重试读取
            Log.w(TAG, "Transient keystore error while decrypting API key (ciphertext preserved)", e)
            _hasPreservedEncryptedKey.value = true
            _keyStoreWarning.value = "系统安全密钥库暂时繁忙，原 API Key 密文已保留，请点击重试读取"
            ""
        }
    }
}
