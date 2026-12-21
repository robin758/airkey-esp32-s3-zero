package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.clinical.AiExecutionMode
import com.hidble.phonekeyboard.clinical.AiPolishClient
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.clinical.AiPolishStore
import com.hidble.phonekeyboard.clinical.ExternalAiApp
import com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper
import com.hidble.phonekeyboard.clinical.ThinkingEffort

/**
 * 全屏「AI 病历润色设置页」（支持 DeepSeek 官方与任意 OpenAI 兼容接口）：
 *  - 一键拉取 `/models` 可用模型列表并手动点选（保留输入框兜底）；
 *  - 5 档思考强度选择（默认 / 关闭思考 / 轻度 / 中度 / 深度）；
 *  - 测试连接结果固定显示在底部按钮正上方，一眼可见。
 */
@OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun AiSettingsScreen(
    config: AiPolishConfig,
    keyStoreWarning: String? = null,
    hasPreservedEncryptedKey: Boolean = false,
    onRetryKeyStoreDecrypt: (() -> Unit)? = null,
    availableModels: List<String>,
    fetchingModels: Boolean,
    modelsFetchStatus: Pair<Boolean, String>?,
    testing: Boolean,
    testStatus: Pair<Boolean, String>?,
    initialExpandedSceneId: String? = null,
    onFetchModels: (baseUrl: String, apiKey: String) -> Unit,
    onTestConnection: (AiPolishConfig) -> Unit,
    onSave: (AiPolishConfig) -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val context = LocalContext.current
    val installedExternalApps = remember(context) { ExternalAiRelayHelper.installedStates(context) }
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    // 关键修复：草稿编辑状态仅在进入页面时初始化一次，不绑定 remember(config)，
    // 彻底避免点「获取可用模型」更新缓存时把刚填还没保存的 API Key / Base URL 清空。
    var executionMode by remember { mutableStateOf(config.executionMode) }
    var externalAiApp by remember { mutableStateOf(config.externalAiApp) }
    var preferShareIntentForRelay by remember { mutableStateOf(config.preferShareIntentForRelay) }
    var baseUrl by remember { mutableStateOf(config.baseUrl) }
    var apiKey by remember { mutableStateOf(config.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf(config.model) }
    var thinkingEffort by remember { mutableStateOf(config.thinkingEffort) }
    var systemPrompt by remember { mutableStateOf(config.systemPrompt) }
    var quickPolishPrompt by remember { mutableStateOf(config.quickPolishPrompt) }
    var blockPolishPrompt by remember { mutableStateOf(config.blockPolishPrompt) }
    var admissionSplitPrompt by remember { mutableStateOf(config.admissionSplitPrompt) }
    var firstCoursePrompt by remember { mutableStateOf(config.firstCoursePrompt) }
    var dxBasisPrompt by remember { mutableStateOf(config.dxBasisPrompt) }
    var ddxPrompt by remember { mutableStateOf(config.ddxPrompt) }
    var courseAnalysisPlanPrompt by remember { mutableStateOf(config.courseAnalysisPlanPrompt) }
    var assessCommPrompt by remember { mutableStateOf(config.assessCommPrompt) }
    var dischargeCoursePrompt by remember { mutableStateOf(config.dischargeCoursePrompt) }
    var expandedSceneId by remember(initialExpandedSceneId) { mutableStateOf(initialExpandedSceneId) }
    var modelSearch by remember { mutableStateOf("") }
    var showAllModels by remember { mutableStateOf(false) }
    var showUnsavedConfirm by remember { mutableStateOf(false) }

    // 重试 Keystore 解密成功后，若草稿中 API Key 仍为空则自动回填已恢复的密钥
    LaunchedEffect(config.apiKey) {
        if (apiKey.isBlank() && config.apiKey.isNotBlank()) {
            apiKey = config.apiKey
        }
    }

    val sceneRequesters = remember {
        mapOf(
            "quick" to BringIntoViewRequester(),
            "block" to BringIntoViewRequester(),
            "admission" to BringIntoViewRequester(),
            "first_course" to BringIntoViewRequester(),
            "dx_basis" to BringIntoViewRequester(),
            "ddx" to BringIntoViewRequester(),
            "course_analysis_plan" to BringIntoViewRequester(),
            "assess_comm" to BringIntoViewRequester(),
            "discharge_course" to BringIntoViewRequester()
        )
    }

    val isDirty = executionMode != config.executionMode ||
        externalAiApp != config.externalAiApp ||
        preferShareIntentForRelay != config.preferShareIntentForRelay ||
        baseUrl.trim() != config.baseUrl.trim() ||
        apiKey.trim() != config.apiKey.trim() ||
        model.trim() != config.model.trim() ||
        thinkingEffort != config.thinkingEffort ||
        systemPrompt.trim() != config.systemPrompt.trim() ||
        quickPolishPrompt.trim() != config.quickPolishPrompt.trim() ||
        blockPolishPrompt.trim() != config.blockPolishPrompt.trim() ||
        admissionSplitPrompt.trim() != config.admissionSplitPrompt.trim() ||
        firstCoursePrompt.trim() != config.firstCoursePrompt.trim() ||
        dxBasisPrompt.trim() != config.dxBasisPrompt.trim() ||
        ddxPrompt.trim() != config.ddxPrompt.trim() ||
        courseAnalysisPlanPrompt.trim() != config.courseAnalysisPlanPrompt.trim() ||
        assessCommPrompt.trim() != config.assessCommPrompt.trim() ||
        dischargeCoursePrompt.trim() != config.dischargeCoursePrompt.trim()

    val trimmedBaseUrl = baseUrl.trim()
    val baseUrlInvalid = trimmedBaseUrl.isNotEmpty() && !trimmedBaseUrl.startsWith("https://", ignoreCase = true)
    val apiKeyHasControlChars = apiKey.trim().any { it == '\r' || it == '\n' || it.code < 0x20 || it.code == 0x7F }
    val canTestApi = !baseUrlInvalid && !apiKeyHasControlChars && model.trim().isNotEmpty() && apiKey.trim().isNotEmpty()
    val canSaveOrTest = if (executionMode == AiExecutionMode.EXTERNAL_APP) {
        !baseUrlInvalid && !apiKeyHasControlChars
    } else {
        !baseUrlInvalid && !apiKeyHasControlChars && model.trim().isNotEmpty()
    }

    fun requestBack() {
        if (isDirty) showUnsavedConfirm = true else onBack()
    }

    BackHandler { requestBack() }

    LaunchedEffect(initialExpandedSceneId) {
        val targetId = initialExpandedSceneId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        kotlinx.coroutines.delay(140)
        val requester = sceneRequesters[targetId]
        if (requester != null) {
            requester.bringIntoView()
        } else {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    // 合并动态拉取模型与常用推荐模型，方便直接点选
    val selectableModels = remember(availableModels, baseUrl) {
        if (availableModels.isNotEmpty()) {
            availableModels
        } else if (baseUrl.contains("deepseek.com", ignoreCase = true)) {
            listOf("deepseek-chat", "deepseek-reasoner")
        } else {
            emptyList()
        }
    }

    fun currentDraftConfig(): AiPolishConfig = AiPolishConfig(
        executionMode = executionMode,
        externalAiApp = externalAiApp,
        preferShareIntentForRelay = preferShareIntentForRelay,
        baseUrl = baseUrl.trim(),
        apiKey = apiKey.trim(),
        model = model.trim(),
        thinkingEffort = thinkingEffort,
        systemPrompt = systemPrompt.trim(),
        quickPolishPrompt = quickPolishPrompt.trim(),
        blockPolishPrompt = blockPolishPrompt.trim(),
        admissionSplitPrompt = admissionSplitPrompt.trim(),
        firstCoursePrompt = firstCoursePrompt.trim(),
        dxBasisPrompt = dxBasisPrompt.trim(),
        ddxPrompt = ddxPrompt.trim(),
        courseAnalysisPlanPrompt = courseAnalysisPlanPrompt.trim(),
        assessCommPrompt = assessCommPrompt.trim(),
        dischargeCoursePrompt = dischargeCoursePrompt.trim(),
        temperature = config.temperature,
        cachedModels = availableModels.ifEmpty { config.cachedModels }
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // 顶部栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        requestBack()
                    },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("AI 配置", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    Text(
                        text = "接口、模型、思考强度与全部场景提示词/规则",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!keyStoreWarning.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = keyStoreWarning,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onErrorContainer
                            )
                            if (hasPreservedEncryptedKey && onRetryKeyStoreDecrypt != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "未填新 Key 时保存其他配置会保留原加密密钥",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onErrorContainer.copy(alpha = 0.85f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onRetryKeyStoreDecrypt) {
                                        Text(
                                            text = "重试读取密钥",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 隐私与安全说明卡
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "API Key 仅保存于本机私有目录，绝不上传第三方或写入运行日志；无论使用 API 直连还是接力至手机 AI App（GPT / Gemini / DeepSeek / 豆包），临床使用请务必脱敏。",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface
                        )
                    }
                }

                // 0. AI 运行方式与手机 AI App 接力设置
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("0. 默认 AI 运行方式（双模式共存）", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                    Text(
                        text = "默认可保持 DeepSeek API 直连，各病历页 AI 按钮旁也随时提供「手机 AI」快捷按钮单次接力 GPT / Gemini / 豆包。",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiExecutionMode.entries.forEach { mode ->
                        val active = executionMode == mode
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                executionMode = mode
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.4.dp, cs.primary) else null
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurface
                                )
                                Text(
                                    text = if (mode == AiExecutionMode.API) "应用内一步自动出字" else "零 API 唤起手机 App",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (executionMode == AiExecutionMode.EXTERNAL_APP) cs.primary.copy(alpha = 0.35f)
                        else cs.outlineVariant.copy(alpha = 0.28f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PhoneAndroid, null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "手机 AI 接力默认目标 App",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            ExternalAiApp.entries.forEach { app ->
                                val active = externalAiApp == app
                                val installed = installedExternalApps[app]
                                val chipLabel = when {
                                    !app.isConcreteApp -> app.label
                                    installed == true -> "${app.label} · 已装"
                                    else -> "${app.label} · 未装"
                                }
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        externalAiApp = app
                                    },
                                    shape = CircleShape,
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "优先通过系统分享自动预填文本",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "关闭则直接打开目标 App 并粘贴剪贴板；无论开关均同步复制提示词兜底",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = preferShareIntentForRelay,
                                onCheckedChange = { preferShareIntentForRelay = it }
                            )
                        }

                        Text(
                            text = "三步闭环：① 点 AI 自动拼好病历上下文并打开目标 App → ② 发送并点「复制」（或「分享 → 回填到 Airkey 病历」）→ ③ 切回 Airkey 自动弹窗一键回填（支持入院 JSON 拆块与撤销）。",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // 1. 常用服务商预设
                Text("1. API 直连配置（当前 DeepSeek / OpenAI 兼容）", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AiPolishStore.PRESETS.forEach { preset ->
                        val active = baseUrl.trim() == preset.baseUrl && model.trim() == preset.model
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                baseUrl = preset.baseUrl
                                model = preset.model
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("API Base URL") },
                    placeholder = { Text("https://api.deepseek.com") },
                    isError = baseUrlInvalid,
                    supportingText = {
                        if (baseUrlInvalid) {
                            Text("Android 禁止明文 HTTP，请填写以 https:// 开头的接口地址", color = cs.error)
                        } else {
                            Text("接口：${AiPolishClient.resolveCompletionsUrl(baseUrl)}")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key（如 sk-...）") },
                    placeholder = { Text("填入 API Key") },
                    isError = apiKeyHasControlChars,
                    supportingText = if (apiKeyHasControlChars) {
                        { Text("API Key 包含换行或非法控制字符，请重新粘贴", color = cs.error) }
                    } else null,
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "隐藏" else "显示", style = MaterialTheme.typography.labelMedium)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. 获取并手动点选可用模型
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2. 选择模型（点选或手动输入）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            if (!fetchingModels) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFetchModels(baseUrl.trim(), apiKey.trim())
                            }
                        },
                        enabled = !fetchingModels && apiKey.trim().isNotEmpty(),
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (fetchingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.8.dp,
                                    color = cs.onPrimaryContainer
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("获取中…", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("获取可用模型", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                            }
                        }
                    }
                }

                if (modelsFetchStatus != null) {
                    val (ok, msg) = modelsFetchStatus
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ok) safeFg else cs.error
                    )
                }

                if (selectableModels.isNotEmpty()) {
                    if (selectableModels.size > 12) {
                        OutlinedTextField(
                            value = modelSearch,
                            onValueChange = { modelSearch = it },
                            placeholder = { Text("筛选模型名称（共 ${selectableModels.size} 个）") },
                            singleLine = true,
                            trailingIcon = if (modelSearch.isNotEmpty()) {
                                {
                                    TextButton(onClick = { modelSearch = "" }) {
                                        Text("清除", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val filteredModels = remember(selectableModels, modelSearch) {
                        val q = modelSearch.trim()
                        if (q.isEmpty()) selectableModels
                        else selectableModels.filter { it.contains(q, ignoreCase = true) }
                    }
                    val displayModels = if (showAllModels || modelSearch.isNotBlank()) {
                        filteredModels
                    } else {
                        filteredModels.take(24)
                    }
                    if (filteredModels.isEmpty()) {
                        Text(
                            text = "未匹配到包含「${modelSearch.trim()}」的模型，可直接手填下方输入框",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            displayModels.forEach { m ->
                                val active = model.trim() == m
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        model = m
                                    },
                                    shape = CircleShape,
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Text(
                                        text = m,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            if (modelSearch.isBlank() && filteredModels.size > 24) {
                                Surface(
                                    onClick = { showAllModels = !showAllModels },
                                    shape = CircleShape,
                                    color = cs.secondaryContainer
                                ) {
                                    Text(
                                        text = if (showAllModels) "收起列表" else "展开全部 (${filteredModels.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("当前选中模型 (Model)") },
                    placeholder = { Text("点上方「获取可用模型」后点选，或手填") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. 思考强度选择（支持 DeepSeek / OpenAI 兼容推理与混合思考模型）
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("3. 思考强度", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                    Text(
                        text = "${thinkingEffort.label}：${thinkingEffort.desc}（若服务端不支持将自动无感降级）",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ThinkingEffort.entries.forEach { eff ->
                        val active = thinkingEffort == eff
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                thinkingEffort = eff
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = eff.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // 4. 全局基础提示词（默认留空，适用全部 AI 场景；按需选用或自编）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4. 全局基础提示词（默认留空，适用全部场景）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (systemPrompt.isNotBlank()) {
                        Text(
                            text = "清空",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.error,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { systemPrompt = "" }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AiPolishStore.PROMPT_PRESETS.forEach { preset ->
                        val active = systemPrompt.trim() == preset.prompt.trim()
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                systemPrompt = preset.prompt
                            },
                            shape = CircleShape,
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = if (active) BorderStroke(1.2.dp, cs.primary) else null
                        ) {
                            Text(
                                text = "选用：${preset.label}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                val matchedPreset = AiPolishStore.PROMPT_PRESETS.firstOrNull { it.prompt.trim() == systemPrompt.trim() }
                Text(
                    text = matchedPreset?.desc
                        ?: if (systemPrompt.isBlank()) "当前未设自定义提示词；可点上方「选用」快速填入预设，或在下方自由编写"
                        else "当前使用您的自定义提示词",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )

                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    placeholder = { Text("默认留空；可点上方预设一键填入，或输入适用于全部场景的通用文风与要求…") },
                    minLines = 3,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 5. 全部 9 处 AI 场景的专属提示词、输入上下文与输出规则（完全透明，点开即可查看/修改/恢复推荐/清空）
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "5. 各场景 AI 提示词与规则（共 9 项，点开查看详情与编辑）",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary
                    )
                    Text(
                        text = "实际请求顺序：System（上方全局基础提示词，留空不发）→ User（临床上下文 + 下方对应场景规则 + 程序输出格式要求）。修改后点底部「保存配置」生效。",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }

                ScenePromptAccordionCard(
                    title = "① 快速输入模式 · AI 润色",
                    triggerLocation = "极简模式主输入框 / 沉浸放大页点「AI 润色」",
                    autoInputs = "仅传入您在输入框中的当前文本 + 本场景规则（不附带患者病历上下文，按原文篇幅限流防扩写）。",
                    outputTarget = "与原文篇幅相当的精炼纯文本，直接回填输入框，支持一键「撤销还原」。",
                    value = quickPolishPrompt,
                    defaultValue = AiPolishStore.DEFAULT_QUICK_POLISH_PROMPT,
                    expanded = expandedSceneId == "quick",
                    onToggle = { expandedSceneId = if (expandedSceneId == "quick") null else "quick" },
                    onValueChange = { quickPolishPrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("quick"))
                )

                ScenePromptAccordionCard(
                    title = "② 单块病历编辑 · 通用 AI 润色",
                    triggerLocation = "任意常规分块（如主诉、现病史、体格检查、出院医嘱等）编辑页点「AI 润色」",
                    autoInputs = "科室与病种 + 当前模块名称 + 自动剥离虚构参考范例后的精简规范要点 + 该块质控要点 + 医生原始草稿 + 本场景规则。",
                    outputTarget = "精炼规范的 HIS 纯文本正文（主诉≤20字、去口语赘词），回填当前信息块，支持一键「撤销还原」。",
                    value = blockPolishPrompt,
                    defaultValue = AiPolishStore.DEFAULT_BLOCK_POLISH_PROMPT,
                    expanded = expandedSceneId == "block",
                    onToggle = { expandedSceneId = if (expandedSceneId == "block") null else "block" },
                    onValueChange = { blockPolishPrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("block"))
                )

                ScenePromptAccordionCard(
                    title = "③ 入院大框 · AI 拆解填入各分块",
                    triggerLocation = "首页「入院」栏目顶部「入院病史统一语音采集」点「AI 拆解填入各块」",
                    autoInputs = "科室与病种 + 大框语音原文 + 各入院模板块精简要点/纯常规模板（自动剥离虚构参考范例，大幅节省输入 token）+ 本场景规则。",
                    outputTarget = "严格 JSON 对象，按块批量填入下方入院各分块（主诉≤20字、现病史约200–350字并按模板补齐发病以来一般情况）；已有正文时弹窗防覆盖，支持增量「整批撤销」。",
                    value = admissionSplitPrompt,
                    defaultValue = AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT,
                    expanded = expandedSceneId == "admission",
                    onToggle = { expandedSceneId = if (expandedSceneId == "admission") null else "admission" },
                    onValueChange = { admissionSplitPrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("admission"))
                )

                ScenePromptAccordionCard(
                    title = "④ 首次病程 · 联动入院生成核心块",
                    triggerLocation = "「病程」→「首次病程记录」折叠卡片顶部点「AI 生成」（以及空「病例特点/初步诊断」块内点「AI 依入院生成」）",
                    autoInputs = "科室与病种 + 精简入院摘要（自动压缩纯阴性个人/婚育/家族史）+ 已确认的入院「初步诊断」（已确认时程序直接复用，不再消耗 AI 重复输出）+ 本场景规则。",
                    outputTarget = "严格 JSON 对象，精炼回填「病例特点(约220–350字，含2–3行生命体征与查体概括) / 初步诊断 / 诊断依据(每诊断约80–130字)」，不改动诊疗计划与鉴别诊断；支持防覆盖弹窗与增量「整批撤销」。",
                    value = firstCoursePrompt,
                    defaultValue = AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT,
                    expanded = expandedSceneId == "first_course",
                    onToggle = { expandedSceneId = if (expandedSceneId == "first_course") null else "first_course" },
                    onValueChange = { firstCoursePrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("first_course"))
                )

                ScenePromptAccordionCard(
                    title = "⑤ 首次病程 · 依初步诊断生成「诊断依据」",
                    triggerLocation = "修改或增添「初步诊断」后，进入首次病程「诊断依据」编辑页点「AI 依诊断生成」",
                    autoInputs = "科室与病种 + 最新「初步诊断」+ 去重后的入院精简摘要 + 专科诊断要点 + 医生现有草稿（如有）+ 本场景规则。",
                    outputTarget = "精炼纯文本正文（按①②③逐条对应最新诊断，每条约80–120字，严禁套话与复述现病史），直接回填「诊断依据」，支持一键「撤销还原」。",
                    value = dxBasisPrompt,
                    defaultValue = AiPolishStore.DEFAULT_DX_BASIS_PROMPT,
                    expanded = expandedSceneId == "dx_basis",
                    onToggle = { expandedSceneId = if (expandedSceneId == "dx_basis") null else "dx_basis" },
                    onValueChange = { dxBasisPrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("dx_basis"))
                )

                ScenePromptAccordionCard(
                    title = "⑥ 鉴别诊断 · 首程展开 / 查房递进",
                    triggerLocation = "首次病程或查房记录的「鉴别诊断」编辑页点「AI 生成鉴别 / AI 递进更新鉴别」",
                    autoInputs = "首程鉴别带入「初步诊断 + 首程/入院精简基线」；查房鉴别自动带入「首程病例特点与原鉴别诊断 + 本次当日症状查体与新辅检」实现递进缩小范围 + 医生拟鉴病名 + 本场景规则。",
                    outputTarget = "精炼纯文本正文（首程3–5病共约200–280字；查房递进更新约80–150字，严禁照搬首程），直接回填，支持一键「撤销还原」。",
                    value = ddxPrompt,
                    defaultValue = AiPolishStore.DEFAULT_DDX_PROMPT,
                    expanded = expandedSceneId == "ddx",
                    onToggle = { expandedSceneId = if (expandedSceneId == "ddx") null else "ddx" },
                    onValueChange = { ddxPrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("ddx"))
                )

                ScenePromptAccordionCard(
                    title = "⑦ 查房与日常病程 · 病情分析 / 诊疗计划",
                    triggerLocation = "主治/主任查房（含首次）的「病情分析与诊断依据」「诊疗计划」以及日常病程「病情分析与诊疗计划」编辑页",
                    autoInputs = "科室与病种 + 首程精简基线（自动剔除鉴别诊断与重复诊断依据）+ 本次当日症状查体与新辅检 + 医生要点 + 本场景规则。",
                    outputTarget = "精炼纯文本正文（查房分析约100–180字、查房计划约100–160字、日常病程约80–150字，禁复述已写查体），直接回填，支持一键「撤销还原」。",
                    value = courseAnalysisPlanPrompt,
                    defaultValue = AiPolishStore.DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT,
                    expanded = expandedSceneId == "course_analysis_plan",
                    onToggle = { expandedSceneId = if (expandedSceneId == "course_analysis_plan") null else "course_analysis_plan" },
                    onValueChange = { courseAnalysisPlanPrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("course_analysis_plan"))
                )

                ScenePromptAccordionCard(
                    title = "⑧ 评估与医患沟通 · 分级去重精炼生成",
                    triggerLocation = "「入院/病情/术前/出院评估」及「入院首次/结果回报/病情变化/出院前沟通」卡片或编辑页点 AI（含新建自动生成开关）",
                    autoInputs = "按场景三级精准去重：入院类仅带首程精简基线（无鉴别）；结果/变化类带首程基线 + 最近1–2次病程；出院类优先出院记录（诊疗经过已填时不再重传全病程与入院全文）；不再回喂400字预设长底稿 + 本场景规则。",
                    outputTarget = "紧凑规范的 HIS 纯文本（四维评估约220–320字、入/出院沟通约220–350字、结果/变化沟通约120–220字，未提项留「___」），支持一键「撤销还原」。",
                    value = assessCommPrompt,
                    defaultValue = AiPolishStore.DEFAULT_ASSESS_COMM_PROMPT,
                    expanded = expandedSceneId == "assess_comm",
                    onToggle = { expandedSceneId = if (expandedSceneId == "assess_comm") null else "assess_comm" },
                    onValueChange = { assessCommPrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("assess_comm"))
                )

                ScenePromptAccordionCard(
                    title = "⑨ 出院记录 · 汇总全病程生成「诊疗经过」",
                    triggerLocation = "「出院」栏目 →「出院 · 诊疗经过」编辑页点「AI 汇总病程生成」",
                    autoInputs = "科室与病种 + 精简病程时间轴（自动剔除历次鉴别诊断、首程冗长依据与未编辑占位草稿；有首程时不再重传入院全文）+ 已填其他出院分块 + 医生补充要点 + 本场景规则。",
                    outputTarget = "高度概括的纯文本正文（按实验室动态→器械检查→治疗调整/操作与转归归并，常规约250–450字，禁按天流水账），直接回填，支持一键「撤销还原」。",
                    value = dischargeCoursePrompt,
                    defaultValue = AiPolishStore.DEFAULT_DISCHARGE_COURSE_PROMPT,
                    expanded = expandedSceneId == "discharge_course",
                    onToggle = { expandedSceneId = if (expandedSceneId == "discharge_course") null else "discharge_course" },
                    onValueChange = { dischargeCoursePrompt = it },
                    modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue("discharge_course"))
                )
            }

            // 底部固定区：测试反馈横幅固定紧贴按钮上方（无需滚动，一眼看到！） + 测试连接 / 保存配置
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (testStatus != null) {
                        val (ok, msg) = testStatus
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (ok) ExpressiveAccents.Safe.copy(alpha = 0.16f) else cs.errorContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (ok) safeFg else cs.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { if (!testing && canTestApi) onTestConnection(currentDraftConfig()) },
                            enabled = !testing && canTestApi,
                            shape = CircleShape,
                            color = cs.secondaryContainer,
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 13.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = cs.onSecondaryContainer
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("测试中…", style = MaterialTheme.typography.labelLarge, color = cs.onSecondaryContainer)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("测试连接", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = cs.onSecondaryContainer)
                                }
                            }
                        }
                        OrionActionButton(
                            text = "保存配置",
                            icon = Icons.Rounded.Save,
                            enabled = canSaveOrTest,
                            onClick = { onSave(currentDraftConfig()) },
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }
            }
        }
    }

    if (showUnsavedConfirm) {
        AlertDialog(
            onDismissRequest = { showUnsavedConfirm = false },
            title = { Text("有未保存的 AI 配置修改") },
            text = { Text("离开页面将丢失刚才修改的接口、模型或提示词规则，是否先保存再返回？") },
            confirmButton = {
                TextButton(
                    enabled = canSaveOrTest,
                    onClick = {
                        showUnsavedConfirm = false
                        onSave(currentDraftConfig())
                    }
                ) {
                    Text("保存并返回", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showUnsavedConfirm = false }) {
                        Text("继续编辑")
                    }
                    TextButton(onClick = {
                        showUnsavedConfirm = false
                        onBack()
                    }) {
                        Text("不保存离开", color = cs.error)
                    }
                }
            }
        )
    }
}

/** 折叠式分场景 AI 提示词与规则卡片（完整暴露触发入口、自动上下文、回填规则与可编辑提示词） */
@Composable
private fun ScenePromptAccordionCard(
    title: String,
    triggerLocation: String,
    autoInputs: String,
    outputTarget: String,
    value: String,
    defaultValue: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val haptic = LocalHapticFeedback.current
    val statusBadge = when {
        value.trim().isEmpty() -> "已留空"
        value.trim() == defaultValue.trim() -> "推荐规则"
        else -> "已自定义"
    }
    val badgeColor = when {
        value.trim().isEmpty() -> cs.onSurfaceVariant
        value.trim() == defaultValue.trim() -> cs.primary
        else -> safeFg
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = 0.28f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    }
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.14f)) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 13.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = cs.secondaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "触发位置：$triggerLocation",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "自动传入上下文：$autoInputs",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "输出与回填：$outputTarget",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        label = { Text("本场景专属提示词 / 规则（可自由改写）") },
                        placeholder = { Text("留空时不附带此场景专属规则；可自行输入或点下方恢复推荐…") },
                        minLines = 3,
                        maxLines = 12,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (value.trim().isNotEmpty()) {
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.error,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onValueChange("") }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (value.trim() != defaultValue.trim()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "恢复推荐",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onValueChange(defaultValue) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
