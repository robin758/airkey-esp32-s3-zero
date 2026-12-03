package com.hidble.phonekeyboard.clinical

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AiProviderPreset(
    val id: String,
    val label: String,
    val baseUrl: String,
    val model: String
)

data class AiPolishConfig(
    val baseUrl: String = AiPolishStore.DEFAULT_BASE_URL,
    val apiKey: String = "",
    val model: String = AiPolishStore.DEFAULT_MODEL,
    val systemPrompt: String = AiPolishStore.DEFAULT_SYSTEM_PROMPT,
    val temperature: Float = 0.2f
) {
    val isConfigured: Boolean
        get() = baseUrl.trim().isNotEmpty() && apiKey.trim().isNotEmpty() && model.trim().isNotEmpty()
}

/**
 * AI 病历润色本机配置持久层（仅存本机私有目录，绝不写入日志或导出文件）。
 * 默认对齐 DeepSeek 官方 OpenAI 兼容接口（https://api.deepseek.com / deepseek-chat），
 * 同时兼容硅基流动、通义千问及任意 OpenAI Chat Completions 兼容端点。
 */
object AiPolishStore {

    private const val PREFS_NAME = "carekey_ai_polish_prefs"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_SYSTEM_PROMPT = "system_prompt"
    private const val KEY_TEMPERATURE = "temperature"

    const val DEFAULT_BASE_URL = "https://api.deepseek.com"
    const val DEFAULT_MODEL = "deepseek-chat"

    val PRESETS: List<AiProviderPreset> = listOf(
        AiProviderPreset("deepseek_chat", "DeepSeek 对话", "https://api.deepseek.com", "deepseek-chat"),
        AiProviderPreset("deepseek_reasoner", "DeepSeek 推理", "https://api.deepseek.com", "deepseek-reasoner"),
        AiProviderPreset("siliconflow", "硅基流动", "https://api.siliconflow.cn/v1", "deepseek-ai/DeepSeek-V3"),
        AiProviderPreset("dashscope", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus")
    )

    val DEFAULT_SYSTEM_PROMPT: String = """
你是一位严谨的临床住院医师病历书写规范助手。请根据用户提供的【模板参考提示】和【质控要点】，将医生语音听写或手写的【原始草稿】整理、润色为可直接填入医院 HIS 系统的规范中文病历正文。

必须严格遵守以下临床安全红线：
1. 严禁凭空编造任何临床事实：绝对不可添加原草稿中未提及的症状、体征、检验/检查数值、药名、剂量、频次、过敏史、诊断或阴性鉴别项；严禁把模板中的“参考范例”数据抄入正文！
2. 严禁前后矛盾：保持时间节点（总病程、起病时间、加重时间）、用药剂量、单位、阴阳性描述与原草稿完全一致。
3. 客观处理缺项：若模板提到某项但原草稿完全未提及，直接保持客观不编造，切勿自行补写“无发热、二便正常、心肺未见异常”等未经医生口述的阴性结论。
4. 专注专业化润色：修正语音听写同音错别字与标点，规范医学术语与计量单位（如 mmHg、mg、ng/L、mmol/L、次/分），按参考模板的临床逻辑顺序重组语序，做到精炼、客观、连贯。
5. 纯正文输出：仅输出润色后的该分块纯文本正文，不要输出 Markdown 标题（#）、加粗星号（**）、解释开场白或结语。
    """.trimIndent()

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
            _config.value = AiPolishConfig(
                baseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL).orEmpty().ifBlank { DEFAULT_BASE_URL },
                apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
                model = prefs.getString(KEY_MODEL, DEFAULT_MODEL).orEmpty().ifBlank { DEFAULT_MODEL },
                systemPrompt = prefs.getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT).orEmpty().ifBlank { DEFAULT_SYSTEM_PROMPT },
                temperature = prefs.getFloat(KEY_TEMPERATURE, 0.2f).coerceIn(0f, 1f)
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
            systemPrompt = next.systemPrompt.trim().ifEmpty { DEFAULT_SYSTEM_PROMPT },
            temperature = next.temperature.coerceIn(0f, 1f)
        )
        synchronized(lock) {
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BASE_URL, clean.baseUrl)
                .putString(KEY_API_KEY, clean.apiKey)
                .putString(KEY_MODEL, clean.model)
                .putString(KEY_SYSTEM_PROMPT, clean.systemPrompt)
                .putFloat(KEY_TEMPERATURE, clean.temperature)
                .apply()
            _config.value = clean
        }
    }
}
