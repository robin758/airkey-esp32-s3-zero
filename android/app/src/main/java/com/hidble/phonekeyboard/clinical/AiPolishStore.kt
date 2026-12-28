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
import org.json.JSONObject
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

data class AiSceneMeta(
    val id: String,
    val title: String,
    val triggerLocation: String,
    val autoInputs: String,
    val outputTarget: String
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
    private const val KEY_PROMPT_CARDIO_STD_MIGRATED_V4 = "prompt_cardio_std_v4_migrated"
    private const val KEY_PROMPT_DDX_PER_DISEASE_MIGRATED_V5 = "prompt_ddx_per_disease_v5_migrated"
    private const val KEY_PROMPT_CLINICAL_V6_MIGRATED = "prompt_clinical_v6_migrated"
    private const val KEY_PROMPT_CLINICAL_V7_MIGRATED = "prompt_clinical_v7_migrated"
    private const val KEY_PROMPT_CLINICAL_V8_MIGRATED = "prompt_clinical_v8_migrated"

    const val DEFAULT_BASE_URL = "https://api.deepseek.com"
    const val DEFAULT_MODEL = "deepseek-chat"
    const val DEFAULT_SYSTEM_PROMPT = ""

    private val promptData by lazy {
        com.hidble.phonekeyboard.ResourceJsonLoader.loadObjectOrNull("ai_prompts.json") ?: JSONObject()
    }
    private val defaultPrompts by lazy { promptData.optJSONObject("defaults") ?: JSONObject() }

    val DEFAULT_QUICK_POLISH_PROMPT: String get() = defaultPrompts.optString(KEY_QUICK_POLISH_PROMPT)
    val DEFAULT_BLOCK_POLISH_PROMPT: String get() = defaultPrompts.optString(KEY_BLOCK_POLISH_PROMPT)
    val DEFAULT_ADMISSION_SPLIT_PROMPT: String get() = defaultPrompts.optString(KEY_ADMISSION_SPLIT_PROMPT)
    val DEFAULT_FIRST_COURSE_PROMPT: String get() = defaultPrompts.optString(KEY_FIRST_COURSE_PROMPT)
    val DEFAULT_DX_BASIS_PROMPT: String get() = defaultPrompts.optString(KEY_DX_BASIS_PROMPT)
    val DEFAULT_DDX_PROMPT: String get() = defaultPrompts.optString(KEY_DDX_PROMPT)
    val DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT: String get() = defaultPrompts.optString(KEY_COURSE_ANALYSIS_PLAN_PROMPT)
    val DEFAULT_ASSESS_COMM_PROMPT: String get() = defaultPrompts.optString(KEY_ASSESS_COMM_PROMPT)
    val DEFAULT_DISCHARGE_COURSE_PROMPT: String get() = defaultPrompts.optString(KEY_DISCHARGE_COURSE_PROMPT)

    private fun loadLegacyMigrationMap(key: String): Map<String, Pair<String, String>> {
        val o = promptData.optJSONObject(key) ?: return emptyMap()
        return buildMap {
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                val oldVal = o.optString(k)
                val newVal = defaultPrompts.optString(k)
                if (oldVal.isNotEmpty() && newVal.isNotEmpty()) {
                    put(k, oldVal to newVal)
                }
            }
        }
    }

    /** v1 旧版默认提示词对照表：仅用于无感升级至 v2 精简规范版，绝不覆盖用户自定义内容 */
    private val LEGACY_V1_TO_V2_PROMPTS: Map<String, Pair<String, String>> by lazy {
        loadLegacyMigrationMap("legacyV1")
    }

    /** v2 旧版默认提示词对照表：用于无感升级至 v3/最新默认，绝不覆盖用户手改内容 */
    internal val LEGACY_V2_TO_V3_PROMPTS: Map<String, Pair<String, String>> by lazy {
        loadLegacyMigrationMap("legacyV2")
    }

    /** v3 旧版默认提示词对照表：用于无感升级至最新默认，绝不覆盖用户手改内容 */
    internal val LEGACY_V3_TO_V4_PROMPTS: Map<String, Pair<String, String>> by lazy {
        loadLegacyMigrationMap("legacyV3")
    }

    /** v4 旧版默认鉴别提示词对照表：用于无感升级至 v5（按每个目标疾病分别列 5–7 个鉴别疾病），绝不覆盖用户手改内容 */
    internal val LEGACY_V4_TO_V5_PROMPTS: Map<String, Pair<String, String>> by lazy {
        loadLegacyMigrationMap("legacyV4")
    }

    /** v5 旧版默认提示词对照表：无感升级至 v6（床边口语听写纠错 + 日常病程分级 + 出院血检对比与非血全纳入），绝不覆盖用户手改内容 */
    internal val LEGACY_V5_TO_V6_PROMPTS: Map<String, Pair<String, String>> by lazy {
        loadLegacyMigrationMap("legacyV5")
    }

    /** v6 旧版默认提示词对照表：无感升级至 v7（首程阴性+阳性完整简短查体 + 鉴别单点45–80字精简 + 评估沟通规范强化），绝不覆盖用户手改内容 */
    internal val LEGACY_V6_TO_V7_PROMPTS: Map<String, Pair<String, String>> by lazy {
        loadLegacyMigrationMap("legacyV6")
    }

    /** v7 旧版默认提示词对照表：无感升级至 v8（首程诊疗计划保查治盯指南生成 + 查房验改拍防 + 日常病程按活跃问题POMR因果闭环），绝不覆盖用户手改内容 */
    internal val LEGACY_V7_TO_V8_PROMPTS: Map<String, Pair<String, String>> by lazy {
        loadLegacyMigrationMap("legacyV7")
    }

    private const val LEGACY_AUTO_PROMPT_PREFIX = "你是一位严谨的临床住院医师病历书写规范助手。"

    val PRESETS: List<AiProviderPreset> = listOf(
        AiProviderPreset("deepseek", "DeepSeek", "https://api.deepseek.com", "deepseek-chat")
    )

    val PROMPT_PRESETS: List<AiPromptPreset> by lazy {
        val arr = promptData.getJSONArray("presets")
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            AiPromptPreset(o.getString("id"), o.getString("label"), o.getString("desc"), o.getString("prompt"))
        }
    }

    val SCENE_METAS: List<AiSceneMeta> by lazy {
        val arr = promptData.getJSONArray("scenes")
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            AiSceneMeta(
                id = o.getString("id"),
                title = o.getString("title"),
                triggerLocation = o.getString("triggerLocation"),
                autoInputs = o.getString("autoInputs"),
                outputTarget = o.getString("outputTarget")
            )
        }
    }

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

            if (!prefs.getBoolean(KEY_PROMPT_CARDIO_STD_MIGRATED_V4, false)) {
                val editor = prefs.edit()
                LEGACY_V3_TO_V4_PROMPTS.forEach { (prefKey, pair) ->
                    val (oldDefault, newDefault) = pair
                    if (prefs.contains(prefKey)) {
                        val stored = prefs.getString(prefKey, "").orEmpty().trim()
                        if (stored == oldDefault.trim()) {
                            editor.putString(prefKey, newDefault)
                        }
                    }
                }
                editor.putBoolean(KEY_PROMPT_CARDIO_STD_MIGRATED_V4, true).apply()
            }

            if (!prefs.getBoolean(KEY_PROMPT_DDX_PER_DISEASE_MIGRATED_V5, false)) {
                val editor = prefs.edit()
                LEGACY_V4_TO_V5_PROMPTS.forEach { (prefKey, pair) ->
                    val (oldDefault, newDefault) = pair
                    if (prefs.contains(prefKey)) {
                        val stored = prefs.getString(prefKey, "").orEmpty().trim()
                        if (stored == oldDefault.trim()) {
                            editor.putString(prefKey, newDefault)
                        }
                    }
                }
                editor.putBoolean(KEY_PROMPT_DDX_PER_DISEASE_MIGRATED_V5, true).apply()
            }

            if (!prefs.getBoolean(KEY_PROMPT_CLINICAL_V6_MIGRATED, false)) {
                val editor = prefs.edit()
                LEGACY_V5_TO_V6_PROMPTS.forEach { (prefKey, pair) ->
                    val (oldDefault, newDefault) = pair
                    if (prefs.contains(prefKey)) {
                        val stored = prefs.getString(prefKey, "").orEmpty().trim()
                        if (stored == oldDefault.trim()) {
                            editor.putString(prefKey, newDefault)
                        }
                    }
                }
                editor.putBoolean(KEY_PROMPT_CLINICAL_V6_MIGRATED, true).apply()
            }

            if (!prefs.getBoolean(KEY_PROMPT_CLINICAL_V7_MIGRATED, false)) {
                val editor = prefs.edit()
                LEGACY_V6_TO_V7_PROMPTS.forEach { (prefKey, pair) ->
                    val (oldDefault, newDefault) = pair
                    if (prefs.contains(prefKey)) {
                        val stored = prefs.getString(prefKey, "").orEmpty().trim()
                        if (stored == oldDefault.trim()) {
                            editor.putString(prefKey, newDefault)
                        }
                    }
                }
                editor.putBoolean(KEY_PROMPT_CLINICAL_V7_MIGRATED, true).apply()
            }

            if (!prefs.getBoolean(KEY_PROMPT_CLINICAL_V8_MIGRATED, false)) {
                val editor = prefs.edit()
                LEGACY_V7_TO_V8_PROMPTS.forEach { (prefKey, pair) ->
                    val (oldDefault, newDefault) = pair
                    if (prefs.contains(prefKey)) {
                        val stored = prefs.getString(prefKey, "").orEmpty().trim()
                        if (stored == oldDefault.trim()) {
                            editor.putString(prefKey, newDefault)
                        }
                    }
                }
                editor.putBoolean(KEY_PROMPT_CLINICAL_V8_MIGRATED, true).apply()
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

    private sealed interface KeystoreLookup {
        data class Found(val key: SecretKey) : KeystoreLookup
        data object MissingOrInvalidated : KeystoreLookup
        data object TransientError : KeystoreLookup
    }

    /** 只读查询既有 Keystore 密钥（专供解密路径使用，严禁删旧建新，杜绝瞬态异常毁掉合法密文） */
    private fun getExistingKeystoreSecret(): KeystoreLookup {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (!ks.containsAlias(KEYSTORE_ALIAS)) {
                return KeystoreLookup.MissingOrInvalidated
            }
            val key = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (key != null) KeystoreLookup.Found(key) else KeystoreLookup.TransientError
        } catch (e: KeyPermanentlyInvalidatedException) {
            Log.w(TAG, "Keystore key permanently invalidated during read", e)
            KeystoreLookup.MissingOrInvalidated
        } catch (e: Exception) {
            Log.w(TAG, "Transient keystore error while reading existing key", e)
            KeystoreLookup.TransientError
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
        val key = when (val lookup = getExistingKeystoreSecret()) {
            is KeystoreLookup.Found -> lookup.key
            KeystoreLookup.MissingOrInvalidated -> {
                prefs?.edit()?.remove(KEY_API_KEY)?.apply()
                _hasPreservedEncryptedKey.value = false
                _keyStoreWarning.value = "系统安全密钥已失效或重置，已清理旧 API Key 密文，请重新输入并保存"
                return ""
            }
            KeystoreLookup.TransientError -> {
                _hasPreservedEncryptedKey.value = true
                _keyStoreWarning.value = "系统安全密钥库暂时不可用，原 API Key 密文已保留，可点下方重试读取或重新输入"
                return ""
            }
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
