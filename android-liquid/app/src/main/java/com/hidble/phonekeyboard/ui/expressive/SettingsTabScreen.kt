package com.hidble.phonekeyboard.ui.expressive

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.TypingEngine
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.ui.liquid.components.AirkeyHardwareBentoGrid
import com.hidble.phonekeyboard.ui.liquid.components.GlassDetailTopBar
import com.hidble.phonekeyboard.ui.liquid.components.GlassSearchBarField
import com.hidble.phonekeyboard.ui.liquid.components.LocalSettingSearch
import com.hidble.phonekeyboard.ui.liquid.components.RegisterSharedTopBar
import com.hidble.phonekeyboard.ui.liquid.components.glassGroupRowDivider
import com.hidble.phonekeyboard.ui.liquid.components.normalizeSettingQuery
import com.hidble.phonekeyboard.ui.liquid.components.sharedTopBarInsetDp
import com.hidble.phonekeyboard.ui.liquid.foundation.AirkeyTextSize
import com.hidble.phonekeyboard.ui.liquid.foundation.AmbientThemeGlow
import com.hidble.phonekeyboard.ui.liquid.foundation.BindScrollInProgress
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassIconButton
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassLook
import com.hidble.phonekeyboard.ui.liquid.foundation.airkeyLayerBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.isOpticalGlassSupported
import com.hidble.phonekeyboard.ui.liquid.foundation.isRenderEffectBlurSupported
import com.hidble.phonekeyboard.ui.liquid.foundation.liquidGlass
import com.hidble.phonekeyboard.ui.liquid.foundation.rememberAirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import com.hidble.phonekeyboard.ui.pet.PetMotionMode
import com.hidble.phonekeyboard.ui.pet.PetSkins
import com.hidble.phonekeyboard.ui.pet.PixelPetDialogues
import com.hidble.phonekeyboard.ui.pet.PixelPetPreviewTile
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SettingsSubPage(
    val title: String,
    val subtitle: String
) {
    CONNECTION("连接与硬件诊断", "蓝牙双链路、硬件诊断与本次运行日志"),
    TYPING("打字、编码与速度", "中文输入模式、10 档速度、瞬发粘贴与防误触"),
    CLIPBOARD("双向剪贴板", "BLE 0x1237 接收控制、自动复制与电脑助手"),
    APPEARANCE("外观、液态玻璃与主题", "液态玻璃通透度、字号、明暗主题与像素陪伴宠物")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsTabScreen(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    minimalMode: Boolean,
    unicodeMode: Int,
    speedLevel: Int,
    asciiAltEnabled: Boolean,
    autoSwitchEncodingEnabled: Boolean,
    detectedHostOs: String?,
    instantPasteEnabled: Boolean,
    singleLineSafeEnabled: Boolean,
    keyRollingEnabled: Boolean = false,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    hideNotifPreview: Boolean = false,
    themeMode: Int,
    paletteId: String,
    dynamicColor: Boolean,
    liquidGlassEnabled: Boolean = true,
    liquidGlassTint: Float = LiquidGlassLook.DEFAULT,
    performanceMode: Boolean = false,
    chromaticAberrationEnabled: Boolean = true,
    textSize: AirkeyTextSize = AirkeyTextSize.DEFAULT,
    pixelPetEnabled: Boolean = true,
    pixelPetMotionMode: Int = PetMotionMode.ROAM.code,
    pixelPetSkinId: String = PetSkins.DEFAULT_SKIN_ID,
    logCount: Int,
    logErrorCount: Int,
    templateDeptCount: Int,
    templateDiseaseCount: Int,
    aiConfig: AiPolishConfig,
    activeSubPage: SettingsSubPage? = null,
    onOpenSubPage: (SettingsSubPage) -> Unit = {},
    onCloseSubPage: () -> Unit = {},
    bottomPadding: PaddingValues,
    onToggleMinimalMode: (Boolean) -> Unit,
    onOpenTemplateManager: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenConnection: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onOpenRuntimeLog: () -> Unit,
    onSelectUnicodeMode: (Int) -> Unit,
    onChangeSpeed: (Int) -> Unit,
    onToggleAsciiAlt: (Boolean) -> Unit,
    onToggleAutoSwitchEncoding: (Boolean) -> Unit,
    onToggleInstantPaste: (Boolean) -> Unit,
    onToggleSingleLineSafe: (Boolean) -> Unit,
    onToggleKeyRolling: (Boolean) -> Unit = {},
    onToggleReceive: (Boolean) -> Unit,
    onToggleAutoCopy: (Boolean) -> Unit,
    onToggleHideNotifPreview: (Boolean) -> Unit = {},
    onOpenOfflineScriptDeploy: () -> Unit,
    onOpenHookScript: () -> Unit = onOpenOfflineScriptDeploy,
    onOpenClipboardScript: () -> Unit = onOpenOfflineScriptDeploy,
    onSelectThemeMode: (Int) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (String) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit = {},
    onChangeLiquidGlassTint: (Float) -> Unit = {},
    onTogglePerformanceMode: (Boolean) -> Unit = {},
    onToggleChromaticAberration: (Boolean) -> Unit = {},
    onSelectTextSize: (AirkeyTextSize) -> Unit = {},
    onTogglePixelPet: (Boolean) -> Unit = {},
    onSelectPixelPetMotionMode: (Int) -> Unit = {},
    onSelectPixelPetSkin: (String) -> Unit = {},
    onOpenDevlogDigest: () -> Unit = {}
) {
    AnimatedContent(
        targetState = activeSubPage,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "settings_sub_page"
    ) { page ->
        when (page) {
            null -> SettingsHomeOverview(
                boardState = boardState,
                phoneHidState = phoneHidState,
                minimalMode = minimalMode,
                unicodeMode = unicodeMode,
                speedLevel = speedLevel,
                detectedHostOs = detectedHostOs,
                instantPasteEnabled = instantPasteEnabled,
                receiveEnabled = receiveEnabled,
                autoCopyEnabled = autoCopyEnabled,
                themeMode = themeMode,
                paletteId = paletteId,
                dynamicColor = dynamicColor,
                liquidGlassEnabled = liquidGlassEnabled,
                performanceMode = performanceMode,
                pixelPetEnabled = pixelPetEnabled,
                pixelPetSkinId = pixelPetSkinId,
                logErrorCount = logErrorCount,
                templateDeptCount = templateDeptCount,
                templateDiseaseCount = templateDiseaseCount,
                aiConfig = aiConfig,
                bottomPadding = bottomPadding,
                onOpenSubPage = onOpenSubPage,
                onToggleMinimalMode = onToggleMinimalMode,
                onOpenTemplateManager = onOpenTemplateManager,
                onOpenAiSettings = onOpenAiSettings,
                onOpenOfflineScriptDeploy = onOpenOfflineScriptDeploy,
                onOpenDevlogDigest = onOpenDevlogDigest
            )

            SettingsSubPage.CONNECTION -> SettingsConnectionSubPage(
                boardState = boardState,
                phoneHidState = phoneHidState,
                receiveEnabled = receiveEnabled,
                logCount = logCount,
                logErrorCount = logErrorCount,
                bottomPadding = bottomPadding,
                onBack = onCloseSubPage,
                onOpenConnection = onOpenConnection,
                onRunDiagnostics = onRunDiagnostics,
                onOpenRuntimeLog = onOpenRuntimeLog,
                onOpenOfflineScriptDeploy = onOpenOfflineScriptDeploy
            )

            SettingsSubPage.TYPING -> SettingsTypingSubPage(
                boardState = boardState,
                unicodeMode = unicodeMode,
                speedLevel = speedLevel,
                asciiAltEnabled = asciiAltEnabled,
                autoSwitchEncodingEnabled = autoSwitchEncodingEnabled,
                detectedHostOs = detectedHostOs,
                instantPasteEnabled = instantPasteEnabled,
                singleLineSafeEnabled = singleLineSafeEnabled,
                keyRollingEnabled = keyRollingEnabled,
                bottomPadding = bottomPadding,
                onBack = onCloseSubPage,
                onSelectUnicodeMode = onSelectUnicodeMode,
                onChangeSpeed = onChangeSpeed,
                onToggleAsciiAlt = onToggleAsciiAlt,
                onToggleAutoSwitchEncoding = onToggleAutoSwitchEncoding,
                onToggleInstantPaste = onToggleInstantPaste,
                onToggleSingleLineSafe = onToggleSingleLineSafe,
                onToggleKeyRolling = onToggleKeyRolling,
                onOpenHookScript = onOpenHookScript
            )

            SettingsSubPage.CLIPBOARD -> SettingsClipboardSubPage(
                boardState = boardState,
                receiveEnabled = receiveEnabled,
                autoCopyEnabled = autoCopyEnabled,
                hideNotifPreview = hideNotifPreview,
                bottomPadding = bottomPadding,
                onBack = onCloseSubPage,
                onToggleReceive = onToggleReceive,
                onToggleAutoCopy = onToggleAutoCopy,
                onToggleHideNotifPreview = onToggleHideNotifPreview,
                onOpenClipboardScript = onOpenClipboardScript
            )

            SettingsSubPage.APPEARANCE -> SettingsAppearanceSubPage(
                themeMode = themeMode,
                paletteId = paletteId,
                dynamicColor = dynamicColor,
                liquidGlassEnabled = liquidGlassEnabled,
                liquidGlassTint = liquidGlassTint,
                performanceMode = performanceMode,
                chromaticAberrationEnabled = chromaticAberrationEnabled,
                textSize = textSize,
                pixelPetEnabled = pixelPetEnabled,
                pixelPetMotionMode = pixelPetMotionMode,
                pixelPetSkinId = pixelPetSkinId,
                bottomPadding = bottomPadding,
                onBack = onCloseSubPage,
                onSelectThemeMode = onSelectThemeMode,
                onToggleDynamicColor = onToggleDynamicColor,
                onSelectPalette = onSelectPalette,
                onToggleLiquidGlass = onToggleLiquidGlass,
                onChangeLiquidGlassTint = onChangeLiquidGlassTint,
                onTogglePerformanceMode = onTogglePerformanceMode,
                onToggleChromaticAberration = onToggleChromaticAberration,
                onSelectTextSize = onSelectTextSize,
                onTogglePixelPet = onTogglePixelPet,
                onSelectPixelPetMotionMode = onSelectPixelPetMotionMode,
                onSelectPixelPetSkin = onSelectPixelPetSkin
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsHomeOverview(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    minimalMode: Boolean,
    unicodeMode: Int,
    speedLevel: Int,
    detectedHostOs: String?,
    instantPasteEnabled: Boolean,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    themeMode: Int,
    paletteId: String,
    dynamicColor: Boolean,
    liquidGlassEnabled: Boolean = true,
    performanceMode: Boolean = false,
    pixelPetEnabled: Boolean = true,
    pixelPetSkinId: String = PetSkins.DEFAULT_SKIN_ID,
    logErrorCount: Int,
    templateDeptCount: Int,
    templateDiseaseCount: Int,
    aiConfig: AiPolishConfig,
    bottomPadding: PaddingValues,
    onOpenSubPage: (SettingsSubPage) -> Unit,
    onToggleMinimalMode: (Boolean) -> Unit,
    onOpenTemplateManager: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenOfflineScriptDeploy: () -> Unit,
    onOpenDevlogDigest: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val atTop by remember { derivedStateOf { scrollState.value <= 8 } }
    BindScrollInProgress(scrollState.isScrollInProgress)
    val topInsetDp = sharedTopBarInsetDp(key = "tab_settings_home", fallback = 92.dp)
    val appVersionLabel = remember(context) {
        val raw = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
        if (raw.isBlank()) "v4.3" else "v${raw.substringBefore('-')}"
    }

    val connSummary = when {
        boardState.connected -> {
            val usb = when (boardState.usbMounted) {
                true -> "USB 已连"
                false -> "USB 未插"
                null -> "USB 未知"
            }
            val fwTag = boardState.firmwareVersion?.let { " · FW v$it" }.orEmpty()
            "${shortenBoardLabel(boardState.deviceName)}$fwTag · $usb · ${if (boardState.clipboardSubscribed) "双向就绪" else "单向"}"
        }
        phoneHidState.connected -> "直连电脑：${phoneHidState.deviceName ?: "已连接"}"
        else -> "未连接设备 · 点击连接、诊断或查日志"
    }

    val typingSummary = remember(unicodeMode, speedLevel, boardState.connected, boardState.pcPasteReady, instantPasteEnabled) {
        val modeLabel = if (TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK) {
            "兜底钩子"
        } else {
            "Win GBK"
        }
        val pasteLabel = when {
            boardState.connected && boardState.pcPasteReady && instantPasteEnabled -> " · 瞬发在线"
            instantPasteEnabled -> " · 瞬发优先"
            else -> " · 纯键盘"
        }
        "$modeLabel · ${speedLevel}档$pasteLabel"
    }

    val clipboardSummary = when {
        !receiveEnabled -> "已关闭接收（纯单向键盘模式）"
        autoCopyEnabled -> "接收已开启 · 前台自动写入手机剪贴板"
        else -> "接收已开启 · 仅存至收件箱"
    }

    val appearanceSummary = remember(themeMode, paletteId, dynamicColor, liquidGlassEnabled, performanceMode, pixelPetEnabled, pixelPetSkinId) {
        val modeName = when (themeMode) {
            PcClipboardStore.THEME_DUSK -> "暮灰"
            PcClipboardStore.THEME_DARK -> "深色"
            PcClipboardStore.THEME_OLED -> "纯黑 OLED"
            PcClipboardStore.THEME_SYSTEM -> "跟随系统"
            else -> "浅色"
        }
        val glassName = when {
            performanceMode -> "性能模式"
            liquidGlassEnabled -> "液态玻璃"
            else -> "纯平"
        }
        val palName = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "动态取色"
        } else {
            ExpressivePalettes.byId(paletteId).name
        }
        if (pixelPetEnabled) {
            "$glassName · $modeName · $palName · ${PetSkins.byId(pixelPetSkinId).shortLabel}"
        } else {
            "$glassName · $modeName · $palName"
        }
    }

    val pcGuideSubtitle = when {
        boardState.connected && boardState.pcPasteReady -> {
            val osLabel = when (boardState.pcHelperOs) {
                "MAC" -> "macOS"
                "WIN" -> "Windows"
                else -> "电脑"
            }
            "已检测到 $osLabel 剪贴板助手在线（如需换新电脑可随时重配）"
        }
        detectedHostOs == "MAC" ->
            "已识别 macOS · 推荐一键离线部署免权限双向剪贴板助手"
        detectedHostOs == "WIN" ->
            "已识别 Windows · 一键试打测 GBK，或推荐部署双向剪贴板助手"
        else ->
            "换新电脑时：Win 免脚本测 GBK，或推荐部署 Win/Mac 双向剪贴板助手"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientThemeGlow(
            tint = cs.primary,
            modifier = Modifier.graphicsLayer {
                translationY = -scrollState.value.toFloat().coerceAtMost(size.height)
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topInsetDp,
                    bottom = bottomPadding.calculateBottomPadding() + 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedVisibility(
                visible = searchExpanded || searchQuery.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                GlassSearchBarField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "搜索设置项（蓝牙、速度、液态玻璃、AI…）"
                )
            }

            CompositionLocalProvider(
                LocalSettingSearch provides normalizeSettingQuery(searchQuery)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

        // 高频核心：临床模板、AI 与工作模式
        OrionSection(title = "临床与工作模式") {
            OrionRow(
                title = "临床模板库管理",
                subtitle = "$templateDeptCount 个科室 · $templateDiseaseCount 个疾病谱，支持编辑与 JSON 备份",
                icon = AirkeyIcons.Description,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = onOpenTemplateManager
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
            OrionRow(
                title = "AI 配置",
                subtitle = when {
                    aiConfig.isExternalRelayMode -> {
                        val apiSuffix = if (aiConfig.isApiConfigured) " · 已备 API" else ""
                        "手机 AI 接力 · ${aiConfig.externalAiApp.label}$apiSuffix"
                    }
                    aiConfig.isApiConfigured ->
                        "API 直连 · ${aiConfig.model}（思考：${aiConfig.thinkingEffort.label}）"
                    else ->
                        "配置 DeepSeek API，或切换为手机 AI 接力"
                },
                icon = AirkeyIcons.AutoAwesome,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = onOpenAiSettings
            ) {
                if (!aiConfig.isReadyForDefaultAction) {
                    Text(
                        text = "未配置",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
            OrionToggleRow(
                title = "极简模式（单框快速输入）",
                subtitle = "隐藏患者档案与分块，仅保留单输入框、收件箱与设置",
                checked = minimalMode,
                onCheckedChange = onToggleMinimalMode,
                icon = AirkeyIcons.Bolt,
                iconAccent = cs.primary,
                iconShape = CircleShape
            )
        }

        // 电脑适配 + 4 个带实时摘要的分类二级页
        OrionSection(title = "设备、输入与外观") {
            OrionRow(
                title = "电脑适配向导与脚本部署",
                subtitle = pcGuideSubtitle,
                icon = AirkeyIcons.LaptopMac,
                iconAccent = if (boardState.connected && boardState.pcPasteReady) ExpressiveAccents.Safe else cs.primary,
                iconShape = CircleShape,
                onClick = onOpenOfflineScriptDeploy
            ) {
                if (detectedHostOs == "MAC" && !(boardState.connected && boardState.pcPasteReady)) {
                    Surface(shape = CircleShape, color = cs.tertiaryContainer) {
                        Text(
                            text = "去配置",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = SettingsSubPage.CONNECTION.title,
                subtitle = connSummary,
                icon = AirkeyIcons.Bluetooth,
                iconAccent = if (boardState.connected) ExpressiveAccents.Safe else cs.primary,
                iconShape = CircleShape,
                onClick = { onOpenSubPage(SettingsSubPage.CONNECTION) }
            ) {
                if (logErrorCount > 0) {
                    Surface(shape = CircleShape, color = cs.errorContainer) {
                        Text(
                            text = "${logErrorCount}错",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = SettingsSubPage.TYPING.title,
                subtitle = typingSummary,
                icon = AirkeyIcons.Keyboard,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = { onOpenSubPage(SettingsSubPage.TYPING) }
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = SettingsSubPage.CLIPBOARD.title,
                subtitle = clipboardSummary,
                icon = AirkeyIcons.SyncAlt,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = { onOpenSubPage(SettingsSubPage.CLIPBOARD) }
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

                OrionRow(
                    title = SettingsSubPage.APPEARANCE.title,
                    subtitle = appearanceSummary,
                    icon = AirkeyIcons.Palette,
                    iconAccent = cs.primary,
                    iconShape = CircleShape,
                    onClick = { onOpenSubPage(SettingsSubPage.APPEARANCE) }
                ) {
                    Icon(
                        imageVector = AirkeyIcons.KeyboardArrowRight,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant
                    )
                }
            }
                }
            }
        }

        // 注册到根级单次捕获共享顶栏（复用 appBackdrop，0 额外 FBO）
        RegisterSharedTopBar(key = "tab_settings_home", atTop = atTop) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Airkey · ESP32-S3-Zero 双向键鼠桥接",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                LiquidGlassIconButton(
                    icon = AirkeyIcons.Search,
                    contentDescription = if (searchExpanded) "收起搜索" else "搜索设置项",
                    modifier = Modifier.size(36.dp),
                    iconSize = 18.dp,
                    tint = if (searchExpanded || searchQuery.isNotEmpty()) cs.primary else cs.onSurface,
                    onClick = {
                        if (searchExpanded && searchQuery.isNotEmpty()) {
                            searchQuery = ""
                        }
                        searchExpanded = !searchExpanded
                    }
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenDevlogDigest()
                    },
                    shape = CircleShape,
                    color = cs.primaryContainer.copy(alpha = 0.88f)
                ) {
                    Text(
                        text = "$appVersionLabel ›",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSubPageScaffold(
    page: SettingsSubPage,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val atTop by remember { derivedStateOf { scrollState.value <= 8 } }
    val barKey = "tab_settings_${page.name}"
    BindScrollInProgress(scrollState.isScrollInProgress)
    val topInsetDp = sharedTopBarInsetDp(key = barKey, fallback = 80.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientThemeGlow(
            tint = cs.primary,
            modifier = Modifier.graphicsLayer {
                translationY = -scrollState.value.toFloat().coerceAtMost(size.height)
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topInsetDp,
                    bottom = bottomPadding.calculateBottomPadding() + 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
        }

        RegisterSharedTopBar(key = barKey, atTop = atTop) {
            GlassDetailTopBar(
                title = page.title,
                subtitle = page.subtitle,
                onBack = onBack
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsConnectionSubPage(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    receiveEnabled: Boolean,
    logCount: Int,
    logErrorCount: Int,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenConnection: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onOpenRuntimeLog: () -> Unit,
    onOpenOfflineScriptDeploy: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    SettingsSubPageScaffold(
        page = SettingsSubPage.CONNECTION,
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        AirkeyHardwareBentoGrid(
            boardState = boardState,
            phoneHidState = phoneHidState,
            receiveEnabled = receiveEnabled,
            logCount = logCount,
            logErrorCount = logErrorCount,
            onClickLinkTile = onOpenConnection,
            onClickUsbTile = onRunDiagnostics,
            onClickBidirectionalTile = onOpenOfflineScriptDeploy,
            onClickFourthTile = onOpenRuntimeLog
        )

        OrionSection(title = "蓝牙与 USB 链路") {
            val connDesc = when {
                boardState.connected -> {
                    val usb = when (boardState.usbMounted) {
                        true -> "USB 已连电脑"
                        false -> "USB 未插电脑"
                        null -> "USB 状态未知"
                    }
                    "${shortenBoardLabel(boardState.deviceName)} · $usb · ${if (boardState.clipboardSubscribed) "双向就绪" else "单向模式"}"
                }
                phoneHidState.connected -> "直连电脑：${phoneHidState.deviceName ?: "已连接"}"
                else -> "当前未连接设备，点击扫描或一键重连"
            }
            OrionRow(
                title = "蓝牙设备与双链路",
                subtitle = connDesc,
                icon = AirkeyIcons.Bluetooth,
                iconAccent = if (boardState.connected) ExpressiveAccents.Safe else cs.primary,
                iconShape = CircleShape,
                onClick = onOpenConnection
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = "电脑适配向导与脚本部署",
                subtitle = "检测 Windows GBK 或一键部署 Win / Mac 离线脚本",
                icon = AirkeyIcons.Terminal,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = onOpenOfflineScriptDeploy
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }

        OrionSection(title = "状态排查与日志") {
            OrionRow(
                title = "硬件状态诊断 (DEBUG)",
                subtitle = "查询固件 USB 挂载、NumLock/CapsLock、模式与序列号",
                icon = AirkeyIcons.BugReport,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = onRunDiagnostics
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            val logSub = when {
                logErrorCount > 0 -> "本次已记录 $logCount 条（含 $logErrorCount 条错误），点击复制或导出排查"
                logCount > 0 -> "本次已记录 $logCount 条（上限 300 条），可复制或导出 .txt 分析"
                else -> "记录手机↔硬件与硬件↔电脑连接及错误，下次新连接自动清空"
            }
            OrionRow(
                title = "运行日志（本次连接）",
                subtitle = logSub,
                icon = AirkeyIcons.Article,
                iconAccent = if (logErrorCount > 0) ExpressiveAccents.Danger else cs.primary,
                iconShape = CircleShape,
                onClick = onOpenRuntimeLog
            ) {
                if (logErrorCount > 0) {
                    Surface(shape = CircleShape, color = cs.errorContainer) {
                        Text(
                            text = "${logErrorCount}错",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsTypingSubPage(
    boardState: BoardLinkSnapshot,
    unicodeMode: Int,
    speedLevel: Int,
    asciiAltEnabled: Boolean,
    autoSwitchEncodingEnabled: Boolean,
    detectedHostOs: String?,
    instantPasteEnabled: Boolean,
    singleLineSafeEnabled: Boolean,
    keyRollingEnabled: Boolean,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onSelectUnicodeMode: (Int) -> Unit,
    onChangeSpeed: (Int) -> Unit,
    onToggleAsciiAlt: (Boolean) -> Unit,
    onToggleAutoSwitchEncoding: (Boolean) -> Unit,
    onToggleInstantPaste: (Boolean) -> Unit,
    onToggleSingleLineSafe: (Boolean) -> Unit,
    onToggleKeyRolling: (Boolean) -> Unit,
    onOpenHookScript: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    SettingsSubPageScaffold(
        page = SettingsSubPage.TYPING,
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        OrionSection(title = "核心打字与瞬发") {
            val effectiveMode = TypingEngine.sanitizeMode(unicodeMode)
            val boardHookUnsupported = boardState.connected && boardState.supportsHookMode == false
            val instantReady = boardState.connected && boardState.pcPasteReady && instantPasteEnabled
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassGroupRowDivider()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrionTonalIcon(
                        icon = AirkeyIcons.Translate,
                        accent = cs.primary,
                        shape = CircleShape,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("中文输入模式", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            text = if (instantReady) {
                                "双向瞬发已就绪 · 以下仅用于纯键盘打字"
                            } else {
                                "固件 NVS 断电记忆，支持 Win / Mac 随时切换"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (instantReady) ExpressiveAccents.safeText(cs.isLightSurface) else cs.onSurfaceVariant
                        )
                    }
                }
                OrionSelectableCard(
                    selected = effectiveMode == TypingEngine.MODE_GBK,
                    title = "Windows · GBK（默认免脚本）",
                    subtitle = "中文 Win / 医院 HIS 首选，即插即用",
                    onClick = { onSelectUnicodeMode(TypingEngine.MODE_GBK) },
                    modifier = Modifier.fillMaxWidth()
                )
                OrionSelectableCard(
                    selected = effectiveMode == TypingEngine.MODE_HOOK,
                    title = "兜底 · 钩子翻译（需钩子脚本）",
                    subtitle = if (boardHookUnsupported) {
                        "当前固件偏旧暂不支持，请更新固件"
                    } else {
                        "仅作纯键盘兜底，需电脑开钩子脚本"
                    },
                    onClick = { onSelectUnicodeMode(TypingEngine.MODE_HOOK) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (boardHookUnsupported && effectiveMode == TypingEngine.MODE_HOOK) {
                    OrionInlineNoteBox(
                        text = "当前开发板固件偏旧未声明 HOOK 能力，请刷写最新固件、切回 GBK 或改用双向瞬发粘贴。",
                        containerColor = cs.errorContainer.copy(alpha = 0.72f),
                        contentColor = cs.onErrorContainer
                    )
                }
            }

            OrionRow(
                title = "电脑输入适配向导",
                subtitle = "Win 打字乱码排查、Mac 适配或一键部署剪贴板助手",
                icon = AirkeyIcons.LaptopMac,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = onOpenHookScript
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassGroupRowDivider()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrionTonalIcon(
                        icon = AirkeyIcons.Speed,
                        accent = cs.primary,
                        shape = CircleShape,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("打字速度", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "默认 10 档物理满速，老旧 HIS 偶发漏字可降为 5–7 档",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Surface(shape = CircleShape, color = cs.primaryContainer) {
                        Text(
                            text = formatSpeedBadge(speedLevel),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = speedLevel.toFloat(),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(1, 10)
                        if (next != speedLevel) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onChangeSpeed(next)
                        }
                    },
                    valueRange = 1f..10f,
                    steps = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val instantPasteSub = when {
                boardState.connected && boardState.pcPasteReady -> {
                    val osLabel = when (boardState.pcHelperOs) {
                        "MAC" -> "macOS"
                        "WIN" -> "Windows"
                        else -> "电脑"
                    }
                    "$osLabel 助手在线：发送约 0.2 秒整段粘贴；离线自动降级打字"
                }
                else -> "电脑开助手自动整段秒贴；未开助手（如医院裸机）自动走键盘打字"
            }
            OrionToggleRow(
                title = "优先瞬发粘贴（整段秒出）",
                subtitle = instantPasteSub,
                checked = instantPasteEnabled,
                onCheckedChange = onToggleInstantPaste,
                icon = AirkeyIcons.Bolt,
                iconAccent = if (boardState.connected && boardState.pcPasteReady) ExpressiveAccents.Safe else cs.primary,
                iconShape = CircleShape
            )
        }

        // 默认折叠的进阶与防误触选项
        val advancedActiveTags = remember(autoSwitchEncodingEnabled, singleLineSafeEnabled, asciiAltEnabled, keyRollingEnabled) {
            buildList {
                if (autoSwitchEncodingEnabled) add("自动切码")
                if (singleLineSafeEnabled) add("单行防回车")
                if (asciiAltEnabled) add("ASCII_ALT")
                if (keyRollingEnabled) add("滚键极速")
            }.joinToString(" · ").ifEmpty { "当前均为关闭" }
        }
        OrionSection(title = "进阶与防误触微调") {
            OrionRow(
                title = if (showAdvanced) "收起进阶选项" else "展开进阶与防误触选项",
                subtitle = "已开启：$advancedActiveTags",
                icon = AirkeyIcons.Tune,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = { showAdvanced = !showAdvanced }
            ) {
                Icon(
                    imageVector = if (showAdvanced) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = showAdvanced,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val autoSwitchSub = when (detectedHostOs) {
                        "MAC" -> "已识别 macOS：助手在线走瞬发，未在线切兜底钩子"
                        "WIN" -> "已识别 Windows：自动保底切回 GBK，防误留钩子乱码"
                        else -> "识别到 Windows 时自动保底回 GBK，防误切乱码"
                    }
                    OrionToggleRow(
                        title = "按电脑系统自动切换编码",
                        subtitle = autoSwitchSub,
                        checked = autoSwitchEncodingEnabled,
                        onCheckedChange = onToggleAutoSwitchEncoding,
                        icon = AirkeyIcons.SyncAlt,
                        iconAccent = if (detectedHostOs != null) ExpressiveAccents.Safe else cs.primary,
                        iconShape = CircleShape
                    )

                    OrionToggleRow(
                        title = "单行防回车跳转（搜索框安全）",
                        subtitle = "发送前将换行转为空格，防止搜索框或聊天框中途回车提交",
                        checked = singleLineSafeEnabled,
                        onCheckedChange = onToggleSingleLineSafe,
                        icon = AirkeyIcons.Description,
                        iconAccent = cs.primary,
                        iconShape = CircleShape
                    )

                    OrionToggleRow(
                        title = "防中文输入法截胡 (ASCII_ALT)",
                        subtitle = "默认开启。GBK 模式下用 Alt 码输出英文标点，防输入法吞字",
                        checked = asciiAltEnabled,
                        onCheckedChange = onToggleAsciiAlt,
                        icon = AirkeyIcons.Shield,
                        iconAccent = cs.primary,
                        iconShape = CircleShape
                    )

                    OrionToggleRow(
                        title = "滚键极速输出 (KEY_ROLL)",
                        subtitle = "默认开启。开启异位滚键与和弦直切；极老 HIS 偶发漏字时可关闭",
                        checked = keyRollingEnabled,
                        onCheckedChange = onToggleKeyRolling,
                        icon = AirkeyIcons.Speed,
                        iconAccent = cs.primary,
                        iconShape = CircleShape
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsClipboardSubPage(
    boardState: BoardLinkSnapshot,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    hideNotifPreview: Boolean,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onToggleReceive: (Boolean) -> Unit,
    onToggleAutoCopy: (Boolean) -> Unit,
    onToggleHideNotifPreview: (Boolean) -> Unit,
    onOpenClipboardScript: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    SettingsSubPageScaffold(
        page = SettingsSubPage.CLIPBOARD,
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        OrionSection(title = "电脑 → 手机回传") {
            OrionToggleRow(
                title = "接收电脑剪贴板 (BLE 0x1237)",
                subtitle = "实时同步订阅/退订板子回传通道，关闭即纯单向键盘模式",
                checked = receiveEnabled,
                onCheckedChange = onToggleReceive,
                icon = AirkeyIcons.SyncAlt,
                iconAccent = cs.primary,
                iconShape = CircleShape
            )

            OrionToggleRow(
                title = "前台自动写入手机剪贴板",
                subtitle = "关闭后仅存至收件箱，不覆盖手机当前剪贴板",
                checked = autoCopyEnabled,
                onCheckedChange = onToggleAutoCopy,
                enabled = receiveEnabled,
                icon = AirkeyIcons.ContentPasteGo,
                iconAccent = cs.primary,
                iconShape = CircleShape
            )

            OrionToggleRow(
                title = "隐藏后台通知正文预览",
                subtitle = "开启后通知栏仅显示字数与一键复制按钮，防止旁观者看到剪贴板正文",
                checked = hideNotifPreview,
                onCheckedChange = onToggleHideNotifPreview,
                enabled = receiveEnabled,
                icon = AirkeyIcons.Shield,
                iconAccent = cs.primary,
                iconShape = CircleShape
            )
        }

        OrionSection(title = "电脑端助手脚本") {
            OrionRow(
                title = "部署电脑双向剪贴板助手",
                subtitle = if (boardState.connected && boardState.pcPasteReady) {
                    "当前电脑助手已在线 · 如需在新电脑部署可点此查看步骤"
                } else {
                    "支持 Win Ctrl+Alt+C 与 Mac Control+Option+C 一键回传，以及 0.2s 瞬发粘贴"
                },
                icon = AirkeyIcons.Terminal,
                iconAccent = cs.primary,
                iconShape = CircleShape,
                onClick = onOpenClipboardScript
            ) {
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun SettingsAppearanceSubPage(
    themeMode: Int,
    paletteId: String,
    dynamicColor: Boolean,
    liquidGlassEnabled: Boolean,
    liquidGlassTint: Float,
    performanceMode: Boolean,
    chromaticAberrationEnabled: Boolean,
    textSize: AirkeyTextSize,
    pixelPetEnabled: Boolean,
    pixelPetMotionMode: Int,
    pixelPetSkinId: String,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onSelectThemeMode: (Int) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (String) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onChangeLiquidGlassTint: (Float) -> Unit,
    onTogglePerformanceMode: (Boolean) -> Unit,
    onToggleChromaticAberration: (Boolean) -> Unit,
    onSelectTextSize: (AirkeyTextSize) -> Unit,
    onTogglePixelPet: (Boolean) -> Unit,
    onSelectPixelPetMotionMode: (Int) -> Unit,
    onSelectPixelPetSkin: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val effectiveGlass = LocalLiquidGlassEnabled.current
    SettingsSubPageScaffold(
        page = SettingsSubPage.APPEARANCE,
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        OrionSection(title = "液态玻璃与性能") {
            OrionToggleRow(
                title = "液态玻璃材质 (Liquid Glass)",
                subtitle = if (performanceMode) {
                    "当前已开启性能模式，关闭性能模式后恢复光学折射"
                } else {
                    "单次离屏捕获渲染顶栏、底栏与弹层；关闭后真·零离屏卸载"
                },
                checked = liquidGlassEnabled && !performanceMode,
                enabled = !performanceMode,
                onCheckedChange = onToggleLiquidGlass,
                icon = AirkeyIcons.AutoAwesome,
                iconAccent = cs.primary,
                iconShape = CircleShape
            )

            OrionToggleRow(
                title = "极速性能模式（零离屏捕获）",
                subtitle = "彻底卸载全屏离屏缓冲、拉平波浪与高频形变，回到纯 M3 流畅省电基准",
                checked = performanceMode,
                onCheckedChange = onTogglePerformanceMode,
                icon = AirkeyIcons.Speed,
                iconAccent = if (performanceMode) ExpressiveAccents.Safe else cs.primary,
                iconShape = CircleShape
            )

            AnimatedVisibility(
                visible = effectiveGlass,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val previewBackdrop = rememberAirkeyBackdrop(cs.background)
                val opticalSupported = isOpticalGlassSupported()
                var stageCanvas by rememberSaveable { mutableIntStateOf(0) }
                var lensOffsetPx by remember { mutableFloatStateOf(0f) }
                val stageLabels = remember { listOf("极光渐变", "浅底病历", "暗黑高对比") }
                val tintLabel = when {
                    liquidGlassTint < 0.2f -> "通透 Clear"
                    liquidGlassTint > 0.8f -> "浓雾 Tinted"
                    abs(liquidGlassTint - LiquidGlassLook.DEFAULT) < 0.05f -> "平衡默认"
                    else -> "${(liquidGlassTint * 100).roundToInt()}%"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassGroupRowDivider()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "交互式液态玻璃实验室",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = "左右拖动透镜实测清晰度；滑块实时调参（0 重组）",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Surface(shape = CircleShape, color = cs.primaryContainer) {
                            Text(
                                text = tintLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        stageLabels.forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = stageCanvas == idx,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    stageCanvas = idx
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, stageLabels.size),
                                icon = {},
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }

                    // 实时光学折射交互舞台（可水平拖拽液态玻璃透镜实测折射与可读性）
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val maxShiftPx = with(LocalDensity.current) { ((maxWidth - 180.dp).coerceAtLeast(24.dp) / 2f).toPx() }
                        val stageBgModifier = when (stageCanvas) {
                            1 -> Modifier.background(Color(0xFFFAFAFA))
                            2 -> Modifier.background(Color(0xFF10131A))
                            else -> Modifier.background(
                                Brush.linearGradient(
                                    listOf(
                                        cs.primary.copy(alpha = 0.85f),
                                        cs.tertiary.copy(alpha = 0.76f),
                                        cs.secondary.copy(alpha = 0.82f)
                                    )
                                )
                            )
                        }
                        val stageTextPrimary = if (stageCanvas == 1) Color(0xFF16181D) else Color.White.copy(alpha = 0.94f)
                        val stageTextSecondary = if (stageCanvas == 1) Color(0xFF4B505B) else Color.White.copy(alpha = 0.76f)

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (opticalSupported) Modifier.airkeyLayerBackdrop(previewBackdrop) else Modifier)
                                .then(stageBgModifier)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "主诉：反复胸闷 3 天",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = stageTextPrimary
                                )
                                Text(
                                    text = "BP 138/86",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = stageTextSecondary
                                )
                            }
                            Text(
                                text = "ESP32-S3-Zero · BLE 0x1237 · V2 384KB · 0.2s 瞬发",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = stageTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Aa 128 字", style = MaterialTheme.typography.labelLarge, color = stageTextPrimary)
                                Text("左右拖动透镜测试", style = MaterialTheme.typography.labelSmall, color = stageTextSecondary)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(lensOffsetPx.roundToInt(), 0) }
                                .pointerInput(maxShiftPx) {
                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            lensOffsetPx = (lensOffsetPx + dragAmount).coerceIn(-maxShiftPx, maxShiftPx)
                                        }
                                    )
                                }
                                .liquidGlass(
                                    backdrop = if (opticalSupported) previewBackdrop else null,
                                    shape = CircleShape,
                                    interactive = true,
                                    chromaticAberration = chromaticAberrationEnabled
                                )
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "↔ 液态折射透镜",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                    }

                    Slider(
                        value = liquidGlassTint,
                        onValueChange = { raw ->
                            val snapped = if (abs(raw - LiquidGlassLook.DEFAULT) < 0.045f) {
                                LiquidGlassLook.DEFAULT
                            } else {
                                raw
                            }
                            if (snapped == LiquidGlassLook.DEFAULT && liquidGlassTint != LiquidGlassLook.DEFAULT) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onChangeLiquidGlassTint(snapped)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("通透 Clear", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text("默认 50%", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text("浓雾 Tinted", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            AnimatedVisibility(
                visible = effectiveGlass && isOpticalGlassSupported(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OrionToggleRow(
                    title = "拖拽透镜棱镜色散",
                    subtitle = "仅横向拖拽底栏滑块或实验透镜时开启色散，静止零额外着色器开销",
                    checked = chromaticAberrationEnabled,
                    onCheckedChange = onToggleChromaticAberration,
                    icon = AirkeyIcons.Palette,
                    iconAccent = cs.tertiary,
                    iconShape = CircleShape
                )
            }

            // 本机图形渲染能力与当前离屏预算自检条（对齐 SimpMusic-UI GlassLab 诊断面板）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassGroupRowDivider()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val blurTag = if (isRenderEffectBlurSupported()) "模糊✓" else "模糊×"
                val agslTag = if (isOpticalGlassSupported()) "AGSL✓" else "AGSL×"
                val fboTag = if (effectiveGlass && isRenderEffectBlurSupported()) "1 FBO" else "0 FBO"
                Text(
                    text = "API ${Build.VERSION.SDK_INT} · $blurTag · $agslTag",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = cs.onSurfaceVariant
                )
                Surface(
                    shape = CircleShape,
                    color = if (fboTag == "0 FBO") ExpressiveAccents.Safe.copy(alpha = 0.14f) else cs.surfaceContainerHigh
                ) {
                    Text(
                        text = fboTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (fboTag == "0 FBO") ExpressiveAccents.safeText(cs.isLightSurface) else cs.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassGroupRowDivider()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrionTonalIcon(
                        icon = AirkeyIcons.Description,
                        accent = cs.primary,
                        shape = CircleShape,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("应用字号缩放", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text("独立调节界面文字比例，方便高密度临床浏览", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                val sizes = AirkeyTextSize.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    sizes.forEachIndexed { idx, sz ->
                        SegmentedButton(
                            selected = textSize == sz,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTextSize(sz)
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = sizes.size),
                            icon = {},
                            label = {
                                Text(text = sz.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }
            }
        }

        OrionSection(title = "明暗与色彩") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassGroupRowDivider()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrionTonalIcon(
                        icon = AirkeyIcons.DarkMode,
                        accent = cs.primary,
                        shape = CircleShape,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("界面明暗", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text("支持浅色、暮灰、深色、纯黑 OLED 与跟随系统", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                val modes = listOf(
                    PcClipboardStore.THEME_LIGHT to "浅色",
                    PcClipboardStore.THEME_DUSK to "暮灰",
                    PcClipboardStore.THEME_DARK to "深色",
                    PcClipboardStore.THEME_OLED to "纯黑",
                    PcClipboardStore.THEME_SYSTEM to "自动"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectThemeMode(mode)
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            icon = {},
                            label = {
                                Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                OrionToggleRow(
                    title = "Material You 壁纸动态取色",
                    subtitle = "跟随手机系统壁纸生成配色，关闭可使用下方精选色板",
                    checked = dynamicColor,
                    onCheckedChange = onToggleDynamicColor,
                    icon = AirkeyIcons.Palette,
                    iconAccent = cs.primary,
                    iconShape = CircleShape
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassGroupRowDivider()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "精选调色板（点击将自动切回手动色板）"
                    } else {
                        "精选调色板"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressivePalettes.all.forEach { pal ->
                        val selected = !dynamicColor && paletteId == pal.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPalette(pal.id)
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(ExpressiveShapes.Cookie6Sided)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(pal.previewSeed, pal.previewAccent)
                                        )
                                    )
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 2.5.dp,
                                                color = cs.onSurface,
                                                shape = ExpressiveShapes.Cookie6Sided
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = AirkeyIcons.Check,
                                        contentDescription = "已选",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = pal.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selected) cs.primary else cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        OrionSection(title = "像素陪伴宠物") {
            OrionToggleRow(
                title = "底部像素陪伴宠物",
                subtitle = "停靠底栏上沿，随连接、打字与 AI 状态互动，支持点击与拖拽",
                checked = pixelPetEnabled,
                onCheckedChange = onTogglePixelPet,
                icon = AirkeyIcons.Pets,
                iconAccent = cs.primary,
                iconShape = CircleShape
            )

            AnimatedVisibility(
                visible = pixelPetEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val activeSkin = PetSkins.byId(pixelPetSkinId)
                val activeDialogue = PixelPetDialogues.forSkin(activeSkin.id)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassGroupRowDivider()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "选择宠物角色",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PetSkins.all.forEach { skin ->
                            val selected = activeSkin.id == skin.id
                            val cardBg by animateColorAsState(
                                if (selected) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLowest,
                                label = "pet_skin_bg_${skin.id}"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 1.6.dp,
                                                color = cs.primary,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectPixelPetSkin(skin.id)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PixelPetPreviewTile(
                                        skin = skin,
                                        animate = pixelPetEnabled,
                                        size = 46.dp
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = AirkeyIcons.Check,
                                            contentDescription = "已选",
                                            tint = cs.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = skin.shortLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) cs.primary else cs.onSurface
                                    )
                                }
                                Text(
                                    text = skin.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = "「${activeDialogue.previewEasterEggLine}」",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )

                    val activeMotion = PetMotionMode.fromCode(pixelPetMotionMode)
                    val motionModes = PetMotionMode.entries
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        motionModes.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = activeMotion == mode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPixelPetMotionMode(mode.code)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = motionModes.size),
                                icon = {},
                                label = {
                                    Text(text = mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            )
                        }
                    }

                    Text(
                        text = activeMotion.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

fun formatSpeedBadge(level: Int): String = when {
    level <= 3 -> "${level}档 · 稳妥"
    level <= 5 -> "${level}档 · 老机兼容"
    level <= 7 -> "${level}档 · 高速"
    level == 8 -> "${level}档 · 高兼容极速"
    level == 9 -> "${level}档 · 稳态极速"
    else -> "${level}档 · 物理满速"
}
