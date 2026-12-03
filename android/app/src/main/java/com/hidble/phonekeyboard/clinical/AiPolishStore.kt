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
    val temperature: Float = 0.2f,
    val cachedModels: List<String> = emptyList()
) {
    val isConfigured: Boolean
        get() = baseUrl.trim().isNotEmpty() && apiKey.trim().isNotEmpty() && model.trim().isNotEmpty()
}

/**
 * AI 病历润色本机配置持久层（仅存本机私有目录，绝不写入日志或导出文件）。
 * - 系统提示词默认留空，由医生在设置页按需选用预设或自行编写；
 * - 支持 DeepSeek 官方与任意 OpenAI Chat Completions 兼容端点，缓存 `/models` 模型列表与思考强度。
 */
object AiPolishStore {

    private const val PREFS_NAME = "carekey_ai_polish_prefs"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_THINKING_EFFORT = "thinking_effort"
    private const val KEY_SYSTEM_PROMPT = "system_prompt"
    private const val KEY_TEMPERATURE = "temperature"
    private const val KEY_CACHED_MODELS = "cached_models"
    private const val KEY_PROMPT_EMPTY_MIGRATED = "prompt_empty_default_migrated_v1"

    const val DEFAULT_BASE_URL = "https://api.deepseek.com"
    const val DEFAULT_MODEL = "deepseek-chat"
    const val DEFAULT_SYSTEM_PROMPT = ""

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
                // 仅迁移旧版自动强填的默认提示词为留空；若用户自己写过自定义提示词则原样保留
                if (savedPrompt.startsWith(LEGACY_AUTO_PROMPT_PREFIX) && savedPrompt.contains("严禁凭空编造任何临床事实")) {
                    savedPrompt = DEFAULT_SYSTEM_PROMPT
                }
                prefs.edit()
                    .putString(KEY_SYSTEM_PROMPT, savedPrompt)
                    .putBoolean(KEY_PROMPT_EMPTY_MIGRATED, true)
                    .apply()
            }

            _config.value = AiPolishConfig(
                baseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL).orEmpty().ifBlank { DEFAULT_BASE_URL },
                apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
                model = prefs.getString(KEY_MODEL, DEFAULT_MODEL).orEmpty().ifBlank { DEFAULT_MODEL },
                thinkingEffort = ThinkingEffort.fromId(prefs.getString(KEY_THINKING_EFFORT, ThinkingEffort.DEFAULT.id)),
                systemPrompt = savedPrompt,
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
                .putFloat(KEY_TEMPERATURE, clean.temperature)
                .putString(KEY_CACHED_MODELS, arr.toString())
                .putBoolean(KEY_PROMPT_EMPTY_MIGRATED, true)
                .apply()
            _config.value = clean
        }
    }

    fun updateCachedModels(context: Context, models: List<String>) {
        val cur = current(context)
        save(context, cur.copy(cachedModels = models))
    }
}
