package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.hidble.phonekeyboard.ui.liquid.components.GlassDetailTopBar
import com.hidble.phonekeyboard.ui.liquid.foundation.AmbientThemeGlow
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScreenBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.airkeyLayerBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * 全屏「AI 病历润色设置页」（支持 DeepSeek 官方 / OpenAI 兼容 API 直连 与 手机 AI 接力双模式）：
 *  - 顶部 M3 分段切换主模式，仅展开当前主模式配置，备用模式收纳为单行摘要卡；
 *  - 9 处临床场景规则统一收纳为单层 M3 分段手风琴列表。
 */
@OptIn(
    ExperimentalMaterial3Api::class,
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
    var showStandbyConfig by remember { mutableStateOf(false) }
    var modelSearch by remember { mutableStateOf("") }
    var showAllModels by remember { mutableStateOf(false) }
    var showUnsavedConfirm by remember { mutableStateOf(false) }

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

    val showApiSection = executionMode == AiExecutionMode.API || showStandbyConfig
    val showRelaySection = executionMode == AiExecutionMode.EXTERNAL_APP || showStandbyConfig
    val density = LocalDensity.current
    val hazeState = rememberHazeState()
    val screenBackdrop = rememberAirkeyBackdrop(cs.background)
    val glassEnabled = LocalLiquidGlassEnabled.current
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val atTop by remember { derivedStateOf { scrollState.value <= 8 } }
    val topSpacerDp = with(density) { topBarHeightPx.toDp() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AmbientThemeGlow(
                    tint = cs.primary,
                    modifier = Modifier.graphicsLayer {
                        translationY = -scrollState.value.toFloat().coerceAtMost(size.height)
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState)
                        .then(if (glassEnabled) Modifier.airkeyLayerBackdrop(screenBackdrop) else Modifier)
                        .verticalScroll(scrollState)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (topBarHeightPx > 0) topSpacerDp + 6.dp else 82.dp,
                            bottom = 12.dp
                        ),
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
                                        text = "未填新 Key 时保存会保留原加密密钥",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onErrorContainer.copy(alpha = 0.85f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onRetryKeyStoreDecrypt) {
                                        Text(
                                            text = "重试读取",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 顶部 M3 分段切换主模式（仅展开当前主模式，备用模式折叠为单行摘要卡）
                val modes = AiExecutionMode.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = executionMode == mode,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (executionMode != mode) {
                                    executionMode = mode
                                    showStandbyConfig = false
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            icon = {},
                            label = {
                                Text(text = mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }

                // 主模式区块 A：手机 AI 接力（当其为主模式时置顶展示）
                if (executionMode == AiExecutionMode.EXTERNAL_APP) {
                    RelayConfigCard(
                        externalAiApp = externalAiApp,
                        installedExternalApps = installedExternalApps,
                        preferShareIntentForRelay = preferShareIntentForRelay,
                        onSelectApp = { externalAiApp = it },
                        onToggleShare = { preferShareIntentForRelay = it }
                    )
                }

                // 主模式区块 B：API 直连（当为主模式或用户点开备用配置时展开）
                if (showApiSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("API 接口与模型", style = MaterialTheme.typography.titleSmall, color = cs.primary)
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
                                    color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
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
                                    Text("Android 禁止明文 HTTP，请填写以 https:// 开头的地址", color = cs.error)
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
                            label = { Text("API Key") },
                            placeholder = { Text("sk-...") },
                            isError = apiKeyHasControlChars,
                            supportingText = if (apiKeyHasControlChars) {
                                { Text("包含换行或非法控制字符，请重新粘贴", color = cs.error) }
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "模型",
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
                                        Icon(AirkeyIcons.AutoAwesome, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("拉取可用模型", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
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
                                    placeholder = { Text("筛选模型（共 ${selectableModels.size} 个）") },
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
                                    text = "未匹配到「${modelSearch.trim()}」，可直接手填下方输入框",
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
                                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = m,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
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
                                                text = if (showAllModels) "收起" else "展开全部 (${filteredModels.size})",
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
                            label = { Text("当前模型 (Model)") },
                            placeholder = { Text("点上方拉取后点选，或手填") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 思考强度：M3 一体分段按钮
                        Text("思考强度", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                        val efforts = ThinkingEffort.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            efforts.forEachIndexed { idx, eff ->
                                val shortLabel = when (eff) {
                                    ThinkingEffort.DEFAULT -> "默认"
                                    ThinkingEffort.NONE -> "关闭"
                                    ThinkingEffort.LOW -> "轻"
                                    ThinkingEffort.MEDIUM -> "中"
                                    ThinkingEffort.HIGH -> "深"
                                }
                                SegmentedButton(
                                    selected = thinkingEffort == eff,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        thinkingEffort = eff
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = efforts.size),
                                    icon = {},
                                    label = {
                                        Text(text = shortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                )
                            }
                        }
                        Text(
                            text = "${thinkingEffort.label}：${thinkingEffort.desc}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // 备用模式折叠摘要条（默认收起，点开可微调备用方案）
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showStandbyConfig = !showStandbyConfig
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (executionMode == AiExecutionMode.API) {
                                    "备用：手机 AI 接力"
                                } else {
                                    "备用：API 直连"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (executionMode == AiExecutionMode.API) {
                                    "默认目标 ${externalAiApp.label} · 各病历页随时单次接力"
                                } else {
                                    if (apiKey.isNotBlank() && model.isNotBlank()) "已配置 $model" else "可选配置 DeepSeek / OpenAI 兼容接口"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showStandbyConfig) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                            contentDescription = if (showStandbyConfig) "收起" else "展开",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (executionMode == AiExecutionMode.API && showRelaySection) {
                    RelayConfigCard(
                        externalAiApp = externalAiApp,
                        installedExternalApps = installedExternalApps,
                        preferShareIntentForRelay = preferShareIntentForRelay,
                        onSelectApp = { externalAiApp = it },
                        onToggleShare = { preferShareIntentForRelay = it }
                    )
                }

                // 全局基础提示词
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "全局基础提示词（默认留空）",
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
                            color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    placeholder = { Text("适用于全部 AI 场景的通用文风要求，留空不发送…") },
                    minLines = 2,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 9 处场景专属规则：统一收纳为单层 M3 分段手风琴列表
                Text(
                    text = "各场景提示词与规则（共 9 项）",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.primary
                )

                val sceneBindings: Map<String, Triple<String, String, (String) -> Unit>> = mapOf(
                    "quick" to Triple(quickPolishPrompt, AiPolishStore.DEFAULT_QUICK_POLISH_PROMPT, { quickPolishPrompt = it }),
                    "block" to Triple(blockPolishPrompt, AiPolishStore.DEFAULT_BLOCK_POLISH_PROMPT, { blockPolishPrompt = it }),
                    "admission" to Triple(admissionSplitPrompt, AiPolishStore.DEFAULT_ADMISSION_SPLIT_PROMPT, { admissionSplitPrompt = it }),
                    "first_course" to Triple(firstCoursePrompt, AiPolishStore.DEFAULT_FIRST_COURSE_PROMPT, { firstCoursePrompt = it }),
                    "dx_basis" to Triple(dxBasisPrompt, AiPolishStore.DEFAULT_DX_BASIS_PROMPT, { dxBasisPrompt = it }),
                    "ddx" to Triple(ddxPrompt, AiPolishStore.DEFAULT_DDX_PROMPT, { ddxPrompt = it }),
                    "course_analysis_plan" to Triple(courseAnalysisPlanPrompt, AiPolishStore.DEFAULT_COURSE_ANALYSIS_PLAN_PROMPT, { courseAnalysisPlanPrompt = it }),
                    "assess_comm" to Triple(assessCommPrompt, AiPolishStore.DEFAULT_ASSESS_COMM_PROMPT, { assessCommPrompt = it }),
                    "discharge_course" to Triple(dischargeCoursePrompt, AiPolishStore.DEFAULT_DISCHARGE_COURSE_PROMPT, { dischargeCoursePrompt = it })
                )
                val sceneMetas = AiPolishStore.SCENE_METAS
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    sceneMetas.forEachIndexed { idx, meta ->
                        val (curVal, defVal, onChange) = sceneBindings.getValue(meta.id)
                        ScenePromptAccordionCard(
                            title = meta.title,
                            triggerLocation = meta.triggerLocation,
                            autoInputs = meta.autoInputs,
                            outputTarget = meta.outputTarget,
                            value = curVal,
                            defaultValue = defVal,
                            expanded = expandedSceneId == meta.id,
                            shape = segmentedCardShape(idx, sceneMetas.lastIndex, outerCorner = 22.dp, innerCorner = 4.dp),
                            onToggle = { expandedSceneId = if (expandedSceneId == meta.id) null else meta.id },
                            onValueChange = onChange,
                            modifier = Modifier.bringIntoViewRequester(sceneRequesters.getValue(meta.id))
                        )
                    }
                }

                // 底部轻量隐私脚注
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AirkeyIcons.Shield,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "API Key 仅存于本机加密目录，不写入日志；临床使用请务必脱敏。",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
                }

                CompositionLocalProvider(
                    LocalScreenBackdrop provides if (glassEnabled) screenBackdrop else null
                ) {
                    GlassDetailTopBar(
                        title = "AI 配置",
                        subtitle = "运行模式、接口模型与 9 项场景规则",
                        hazeState = hazeState,
                        atTop = atTop,
                        onBack = { requestBack() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .onSizeChanged { topBarHeightPx = it.height }
                    )
                }
            }

            // 底部固定操作栏
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cs.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (testStatus != null) {
                        val (ok, msg) = testStatus
                        OrionInlineNoteBox(
                            text = msg,
                            containerColor = if (ok) ExpressiveAccents.Safe.copy(alpha = 0.16f) else cs.errorContainer.copy(alpha = 0.65f),
                            contentColor = if (ok) safeFg else cs.onErrorContainer
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showApiSection) {
                            OrionActionButton(
                                text = if (testing) "测试中" else "测试连接",
                                icon = AirkeyIcons.AutoAwesome,
                                tonal = true,
                                loading = testing,
                                enabled = !testing && canTestApi,
                                onClick = { onTestConnection(currentDraftConfig()) },
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                        OrionActionButton(
                            text = "保存配置",
                            icon = AirkeyIcons.Save,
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
        OrionConfirmDialog(
            title = "有未保存的 AI 配置修改",
            message = "离开页面将丢失刚才修改的接口、模型或提示词规则，是否先保存再返回？",
            confirmLabel = "保存并返回",
            dismissLabel = "继续编辑",
            confirmEnabled = canSaveOrTest,
            onConfirm = {
                showUnsavedConfirm = false
                onSave(currentDraftConfig())
            },
            onDismiss = { showUnsavedConfirm = false },
            secondaryLabel = "不保存离开",
            secondaryDanger = true,
            onSecondary = {
                showUnsavedConfirm = false
                onBack()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelayConfigCard(
    externalAiApp: ExternalAiApp,
    installedExternalApps: Map<ExternalAiApp, Boolean>,
    preferShareIntentForRelay: Boolean,
    onSelectApp: (ExternalAiApp) -> Unit,
    onToggleShare: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AirkeyIcons.PhoneAndroid, null, tint = cs.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "手机 AI 接力默认目标",
                    style = MaterialTheme.typography.titleSmall,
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
                            onSelectApp(app)
                        },
                        shape = CircleShape,
                        color = if (active) cs.primaryContainer else cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "优先系统分享预填",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = "无论开关均同步复制提示词，切回自动弹窗回填",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = preferShareIntentForRelay,
                    onCheckedChange = onToggleShare
                )
            }
        }
    }
}

/** 折叠式分场景 AI 提示词与规则行（单层分段列表项，去掉每行状态胶囊与展开态嵌套色盒） */
@Composable
private fun ScenePromptAccordionCard(
    title: String,
    triggerLocation: String,
    autoInputs: String,
    outputTarget: String,
    value: String,
    defaultValue: String,
    expanded: Boolean,
    shape: Shape,
    onToggle: () -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val haptic = LocalHapticFeedback.current
    val statusText = when {
        value.trim().isEmpty() -> "已留空"
        value.trim() == defaultValue.trim() -> "默认"
        else -> "已自定义"
    }
    val statusColor = when {
        value.trim().isEmpty() -> cs.onSurfaceVariant.copy(alpha = 0.72f)
        value.trim() == defaultValue.trim() -> cs.onSurfaceVariant
        else -> safeFg
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = cs.surfaceContainerLowest,
        border = if (expanded) BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)) else null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (statusText == "已自定义") FontWeight.Bold else FontWeight.Normal
                    ),
                    color = statusColor
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "入口：$triggerLocation",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = "上下文：$autoInputs",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = "回填：$outputTarget",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        label = { Text("本场景专属规则") },
                        placeholder = { Text("留空时不附带此场景专属规则…") },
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
