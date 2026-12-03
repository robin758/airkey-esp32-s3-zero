package com.hidble.phonekeyboard.clinical

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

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
    val baseUrl: String = AiPolishStore.DEFAULT_BASE_URL,
    val apiKey: String = "",
    val model: String = AiPolishStore.DEFAULT_MODEL,
    val thinkingEffort: ThinkingEffort = ThinkingEffort.DEFAULT,
    val systemPrompt: String = AiPolishStore.DEFAULT_SYSTEM_PROMPT,
    val quickPolishPrompt: String = AiPolishStore.DEFAULT_QUICK_POLISH_PROMPT,
    val blockPolishPrompt: String = AiPolishStore.DEFAULT_BLOCK_POLISH_PROMPT,
    val admissionSplitPrompt: String = AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT,
    val firstCoursePrompt: String = AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
    val ddxPrompt: String = AiPolishStore.DEFAULT_DDX_PROMPT,
    val temperature: Float = 0.2f,
    val cachedModels: List<String> = emptyList()
) {
    val isConfigured: Boolean
        get() = baseUrl.trim().isNotEmpty() && apiKey.trim().isNotEmpty() && model.trim().isNotEmpty()
}

/**
 * AI 配置本机持久层（仅存本机私有目录，绝不写入日志或导出文件）。
 * - 全局系统提示词默认留空，由医生按需选用预设或自行编写；
 * - App 内全部 5 个 AI 场景的提示词与规则均独立持久化、在「AI 配置」页透明展示并支持自由编辑/恢复推荐/清空。
 */
object AiPolishStore {

    private const val PREFS_NAME = "carekey_ai_polish_prefs"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_THINKING_EFFORT = "thinking_effort"
    private const val KEY_SYSTEM_PROMPT = "system_prompt"
    private const val KEY_QUICK_POLISH_PROMPT = "quick_polish_prompt"
    private const val KEY_BLOCK_POLISH_PROMPT = "block_polish_prompt"
    private const val KEY_ADMISSION_SPLIT_PROMPT = "admission_split_prompt"
    private const val KEY_FIRST_COURSE_PROMPT = "first_course_prompt"
    private const val KEY_DDX_PROMPT = "ddx_prompt"
    private const val KEY_TEMPERATURE = "temperature"
    private const val KEY_CACHED_MODELS = "cached_models"
    private const val KEY_PROMPT_EMPTY_MIGRATED = "prompt_empty_default_migrated_v1"

    const val DEFAULT_BASE_URL = "https://api.deepseek.com"
    const val DEFAULT_MODEL = "deepseek-chat"
    const val DEFAULT_SYSTEM_PROMPT = ""

    val DEFAULT_QUICK_POLISH_PROMPT: String =
        "请帮我将以下文字润色通顺、修正语音听写错别字与标点，保持原意不变，仅直接输出润色后的纯文本（不要 Markdown 井号、星号或多余解释）。"

    val DEFAULT_BLOCK_POLISH_PROMPT: String =
        "请对照本模块的临床书写规范与语言风格润色上述原始草稿：忠于原事实不编造数据、修正语音听写同音错别字与计量单位，直接输出可粘贴进医院 HIS 系统的纯文本正文（不要 Markdown 标题或星号）。"

    val DEFAULT_ADMISSION_SPLIT_PROMPT: String = """
1. 标记为【忠实提炼块】（主诉、现病史、实验室及器械检查、初步诊断等）：严格忠于原始记录提炼整理，规范医学术语与计量单位；若原始记录完全未提及辅助检查内容，对应值输出空字符串 ""；初步诊断若原文未明说但病史充分，可给出倾向性拟诊。
2. 标记为【模板特异性前置块】（既往史、个人史、婚育史、家族史、体格检查）：
   - 第一步：务必把原始记录中提及的该患者特异性/阳性信息（如已有慢病、手术外伤史、过敏史、烟酒史、月经异常、家族病史、实测生命体征与异常阳性体征）醒目放在该段最前面；
   - 第二步：紧随其后，参照该块的「参考模板」补全其余常规阴性/常规查体表述，并自动剔除或改写与前面阳性发现相矛盾的阴性语句（例如前面写了高血压10年，后面绝不能出现“否认高血压”）。
    """.trimIndent()

    val DEFAULT_FIRST_COURSE_PROMPT: String = """
1. 病例特点：高度浓缩提炼入院记录，依次涵盖患者概况与主诉、起病及演变、相关既往史/危险因素、重点阳性及具鉴别意义的阴性体征、关键辅助检查结果；严禁编造入院记录未提及的检查数值或体征。
2. 初步诊断：按主要诊断在前、并发症及伴随病在后的顺序列出，未完全确诊者可写“××待查”。
3. 诊断依据：按①②③逐条结合具体病史、查体发现与辅助检查证据支撑初步诊断，严禁写“现病史+既往史+查体+辅检”这类空洞套话。
    """.trimIndent()

    val DEFAULT_DDX_PROMPT: String =
        "请结合上述患者入院信息与医学临床知识，围绕医生口述的疾病（若未指定具体病名则结合入院记录列出最需鉴别的 3–5 种常见疾病），逐一展开规范的「鉴别诊断」（说明疾病名称、支持依据、不支持/排除要点及必要时的进一步排查检查）；格式自然清晰，直接输出纯文本正文（勿用 Markdown 井号或星号）。"

    private const val LEGACY_AUTO_PROMPT_PREFIX = "你是一位严谨的临床住院医师病历书写规范助手。"

    val PRESETS: List<AiProviderPreset> = listOf(
        AiProviderPreset("deepseek_chat", "DeepSeek 对话", "https://api.deepseek.com", "deepseek-chat"),
        AiProviderPreset("deepseek_reasoner", "DeepSeek 推理", "https://api.deepseek.com", "deepseek-reasoner"),
        AiProviderPreset("siliconflow", "硅基流动", "https://api.siliconflow.cn/v1", "deepseek-ai/DeepSeek-V3"),
        AiProviderPreset("dashscope", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus")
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

            fun readScenePrompt(key: String, defaultValue: String): String =
                if (prefs.contains(key)) prefs.getString(key, "").orEmpty() else defaultValue

            _config.value = AiPolishConfig(
                baseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL).orEmpty().ifBlank { DEFAULT_BASE_URL },
                apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
                model = prefs.getString(KEY_MODEL, DEFAULT_MODEL).orEmpty().ifBlank { DEFAULT_MODEL },
                thinkingEffort = ThinkingEffort.fromId(prefs.getString(KEY_THINKING_EFFORT, ThinkingEffort.DEFAULT.id)),
                systemPrompt = savedPrompt,
                quickPolishPrompt = readScenePrompt(KEY_QUICK_POLISH_PROMPT, DEFAULT_QUICK_POLISH_PROMPT),
                blockPolishPrompt = readScenePrompt(KEY_BLOCK_POLISH_PROMPT, DEFAULT_BLOCK_POLISH_PROMPT),
                admissionSplitPrompt = readScenePrompt(KEY_ADMISSION_SPLIT_PROMPT, DEFAULT_ADMISSION_SPLIT_PROMPT),
                firstCoursePrompt = readScenePrompt(KEY_FIRST_COURSE_PROMPT, DEFAULT_FIRST_COURSE_PROMPT),
                ddxPrompt = readScenePrompt(KEY_DDX_PROMPT, DEFAULT_DDX_PROMPT),
                temperature = prefs.getFloat(KEY_TEMPERATURE, 0.2f).coerceIn(0f, 1f),
                cachedModels = models
            )
        }
    }

    fun current(context: Context): AiPolishConfig {
        initialize(context)
        return _config.value
    }

    fun save(context: Context, next: AiPolishConfig) {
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
            ddxPrompt = next.ddxPrompt.trim(),
            temperature = next.temperature.coerceIn(0f, 1f),
            cachedModels = next.cachedModels.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        )
        synchronized(lock) {
            val arr = JSONArray()
            clean.cachedModels.forEach(arr::put)
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BASE_URL, clean.baseUrl)
                .putString(KEY_API_KEY, clean.apiKey)
                .putString(KEY_MODEL, clean.model)
                .putString(KEY_THINKING_EFFORT, clean.thinkingEffort.id)
                .putString(KEY_SYSTEM_PROMPT, clean.systemPrompt)
                .putString(KEY_QUICK_POLISH_PROMPT, clean.quickPolishPrompt)
                .putString(KEY_BLOCK_POLISH_PROMPT, clean.blockPolishPrompt)
                .putString(KEY_ADMISSION_SPLIT_PROMPT, clean.admissionSplitPrompt)
                .putString(KEY_FIRST_COURSE_PROMPT, clean.firstCoursePrompt)
                .putString(KEY_DDX_PROMPT, clean.ddxPrompt)
                .putFloat(KEY_TEMPERATURE, clean.temperature)
                .putString(KEY_CACHED_MODELS, arr.toString())
                .putBoolean(KEY_PROMPT_EMPTY_MIGRATED, true)
                .apply()
            _config.value = clean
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
}
