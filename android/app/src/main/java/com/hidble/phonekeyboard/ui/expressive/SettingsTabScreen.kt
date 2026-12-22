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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.TypingEngine
import com.hidble.phonekeyboard.clinical.AiPolishConfig
import com.hidble.phonekeyboard.ui.pet.PetMotionMode
import com.hidble.phonekeyboard.ui.pet.PetSkins
import com.hidble.phonekeyboard.ui.pet.PixelPetDialogues
import com.hidble.phonekeyboard.ui.pet.PixelPetPreviewTile
import kotlin.math.roundToInt

enum class SettingsSubPage(
    val title: String,
    val subtitle: String
) {
    CONNECTION("连接与硬件诊断", "蓝牙双链路、硬件诊断与本次运行日志"),
    TYPING("打字、编码与速度", "中文输入模式、10 档速度、瞬发粘贴与防误触"),
    CLIPBOARD("双向剪贴板", "BLE 0x1237 接收控制、自动复制与电脑助手"),
    APPEARANCE("外观与主题", "明暗模式、调色板与像素陪伴宠物")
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
                pixelPetEnabled = pixelPetEnabled,
                pixelPetMotionMode = pixelPetMotionMode,
                pixelPetSkinId = pixelPetSkinId,
                bottomPadding = bottomPadding,
                onBack = onCloseSubPage,
                onSelectThemeMode = onSelectThemeMode,
                onToggleDynamicColor = onToggleDynamicColor,
                onSelectPalette = onSelectPalette,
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
            "${shortenBoardLabel(boardState.deviceName)} · $usb · ${if (boardState.clipboardSubscribed) "双向就绪" else "单向"}"
        }
        phoneHidState.connected -> "直连电脑：${phoneHidState.deviceName ?: "已连接"}"
        else -> "未连接设备 · 点击连接、诊断或查日志"
    }

    val typingSummary = remember(unicodeMode, speedLevel, boardState.connected, boardState.pcPasteReady, instantPasteEnabled) {
        val modeLabel = if (TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK) {
            "钩子翻译"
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

    val appearanceSummary = remember(themeMode, paletteId, dynamicColor, pixelPetEnabled, pixelPetSkinId) {
        val modeName = when (themeMode) {
            PcClipboardStore.THEME_DUSK -> "暮灰"
            PcClipboardStore.THEME_DARK -> "深色"
            PcClipboardStore.THEME_OLED -> "纯黑 OLED"
            PcClipboardStore.THEME_SYSTEM -> "跟随系统"
            else -> "浅色"
        }
        val palName = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "壁纸动态取色"
        } else {
            ExpressivePalettes.byId(paletteId).name
        }
        if (pixelPetEnabled) {
            "$modeName · $palName · ${PetSkins.byId(pixelPetSkinId).shortLabel}"
        } else {
            "$modeName · $palName"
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
            "已识别 macOS · 按需一键离线部署剪贴板助手或翻译钩子"
        detectedHostOs == "WIN" ->
            "已识别 Windows · 一键试打测 GBK，或按需部署秒贴助手 / 翻译钩子"
        else ->
            "换新电脑时：Win 试打测 GBK、Win/Mac 选装剪贴板助手或翻译钩子"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 顶部大标题
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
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
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenDevlogDigest()
                },
                shape = CircleShape,
                color = cs.primaryContainer
            ) {
                Text(
                    text = appVersionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // 高频置顶卡：电脑适配与离线脚本向导
        OrionSection(title = "电脑适配与离线部署") {
            OrionRow(
                title = "电脑适配向导与脚本部署",
                subtitle = pcGuideSubtitle,
                icon = Icons.Rounded.LaptopMac,
                iconAccent = if (boardState.connected && boardState.pcPasteReady) ExpressiveAccents.Safe else ExpressiveAccents.Pink,
                iconShape = ExpressiveShapes.Cookie6Sided,
                onClick = onOpenOfflineScriptDeploy
            ) {
                val badgeText = when {
                    boardState.connected && boardState.pcPasteReady -> "已就绪"
                    detectedHostOs == "MAC" -> "去配置"
                    else -> null
                }
                if (badgeText != null) {
                    val isOk = boardState.connected && boardState.pcPasteReady
                    Surface(
                        shape = CircleShape,
                        color = if (isOk) ExpressiveAccents.Safe.copy(alpha = 0.16f) else cs.tertiaryContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isOk) ExpressiveAccents.safeText(cs.isLightSurface) else cs.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }

        // 高频核心：临床模板、AI 与工作模式
        OrionSection(title = "临床与工作模式") {
            OrionRow(
                title = "临床模板库管理",
                subtitle = "$templateDeptCount 个科室 · $templateDiseaseCount 个疾病谱，支持编辑与 JSON 备份",
                icon = Icons.Rounded.Description,
                iconAccent = ExpressiveAccents.Teal,
                iconShape = ExpressiveShapes.Cookie6Sided,
                onClick = onOpenTemplateManager
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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
                        "配置 DeepSeek API，或切换为手机 AI（GPT / Gemini / 豆包）接力"
                },
                icon = Icons.Rounded.AutoAwesome,
                iconAccent = ExpressiveAccents.Indigo,
                iconShape = ExpressiveShapes.SoftBurst,
                onClick = onOpenAiSettings
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (aiConfig.isReadyForDefaultAction) {
                        ExpressiveAccents.Safe.copy(alpha = 0.16f)
                    } else {
                        cs.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = when {
                            aiConfig.isExternalRelayMode -> "接力就绪"
                            aiConfig.isApiConfigured -> "已就绪"
                            else -> "未配置"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (aiConfig.isReadyForDefaultAction) ExpressiveAccents.safeText(cs.isLightSurface) else cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
            OrionToggleRow(
                title = "极简模式（单框快速输入）",
                subtitle = "隐藏患者档案与分块，仅保留单输入框、收件箱与设置",
                checked = minimalMode,
                onCheckedChange = onToggleMinimalMode,
                icon = Icons.Rounded.Bolt,
                iconAccent = ExpressiveAccents.Ocean,
                iconShape = ExpressiveShapes.SoftBurst
            )
        }

        // 4 个带实时摘要的分类二级页
        OrionSection(title = "设备、输入与外观") {
            OrionRow(
                title = SettingsSubPage.CONNECTION.title,
                subtitle = connSummary,
                icon = Icons.Rounded.Bluetooth,
                iconAccent = ExpressiveAccents.Ocean,
                iconShape = ExpressiveShapes.Cookie9Sided,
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
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = SettingsSubPage.TYPING.title,
                subtitle = typingSummary,
                icon = Icons.Rounded.Keyboard,
                iconAccent = ExpressiveAccents.Indigo,
                iconShape = ExpressiveShapes.Cookie6Sided,
                onClick = { onOpenSubPage(SettingsSubPage.TYPING) }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = SettingsSubPage.CLIPBOARD.title,
                subtitle = clipboardSummary,
                icon = Icons.Rounded.SyncAlt,
                iconAccent = ExpressiveAccents.Teal,
                iconShape = ExpressiveShapes.Clover4Leaf,
                onClick = { onOpenSubPage(SettingsSubPage.CLIPBOARD) }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = SettingsSubPage.APPEARANCE.title,
                subtitle = appearanceSummary,
                icon = Icons.Rounded.Palette,
                iconAccent = ExpressiveAccents.Purple,
                iconShape = ExpressiveShapes.Flower,
                onClick = { onOpenSubPage(SettingsSubPage.APPEARANCE) }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }

        // 右下角低调入口：按日期开发摘要
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenDevlogDigest()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Article,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Airkey $appVersionLabel · 开发摘要",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant.copy(alpha = 0.78f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(14.dp)
                )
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回设置首页",
                        tint = cs.onSurface
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsConnectionSubPage(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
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
                icon = Icons.Rounded.Bluetooth,
                iconAccent = ExpressiveAccents.Ocean,
                iconShape = ExpressiveShapes.Cookie9Sided,
                onClick = onOpenConnection
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = "电脑适配向导与脚本部署",
                subtitle = "检测 Windows GBK 或一键部署 Win / Mac 离线脚本",
                icon = Icons.Rounded.Terminal,
                iconAccent = ExpressiveAccents.Pink,
                iconShape = ExpressiveShapes.Cookie6Sided,
                onClick = onOpenOfflineScriptDeploy
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }

        OrionSection(title = "状态排查与日志") {
            OrionRow(
                title = "硬件状态诊断 (DEBUG)",
                subtitle = "查询固件 USB 挂载、NumLock/CapsLock、模式与序列号",
                icon = Icons.Rounded.BugReport,
                iconAccent = ExpressiveAccents.Orange,
                iconShape = ExpressiveShapes.SoftBurst,
                onClick = onRunDiagnostics
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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
                icon = Icons.Rounded.Article,
                iconAccent = if (logErrorCount > 0) ExpressiveAccents.Danger else ExpressiveAccents.Indigo,
                iconShape = ExpressiveShapes.Pill,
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
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrionTonalIcon(
                        icon = Icons.Rounded.Translate,
                        accent = ExpressiveAccents.Indigo,
                        shape = ExpressiveShapes.Cookie6Sided,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("中文输入模式", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "固件自动 NVS 断电记忆，支持 Win / Mac 随时切换",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                val effectiveMode = TypingEngine.sanitizeMode(unicodeMode)
                if (boardState.connected && boardState.pcPasteReady && instantPasteEnabled) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Safe.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "双向瞬发粘贴已就绪：发送时自动绕过键盘编码（以下仅用于未开助手时的纯键盘打字）",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpressiveAccents.safeText(cs.isLightSurface),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                OrionSelectableCard(
                    selected = effectiveMode == TypingEngine.MODE_GBK,
                    title = "Windows · GBK（十进制）",
                    subtitle = "默认中文 Win / 医院老 HIS 首选，零脚本即插即用（未开 Beta UTF-8）",
                    onClick = { onSelectUnicodeMode(TypingEngine.MODE_GBK) },
                    modifier = Modifier.fillMaxWidth()
                )
                val boardHookUnsupported = boardState.connected && boardState.supportsHookMode == false
                OrionSelectableCard(
                    selected = effectiveMode == TypingEngine.MODE_HOOK,
                    title = "通用 · 钩子翻译（Win / Mac 零误触）",
                    subtitle = if (boardHookUnsupported) {
                        "当前开发板固件版本较旧，暂不支持钩子翻译；请刷写最新固件或使用瞬发粘贴"
                    } else {
                        "跨 Win UTF-8 与 macOS 免切输入法，零快捷键误触（电脑需运行翻译钩子）"
                    },
                    onClick = { onSelectUnicodeMode(TypingEngine.MODE_HOOK) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (boardHookUnsupported && effectiveMode == TypingEngine.MODE_HOOK) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.errorContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "提示：已连接的开发板固件未声明 HOOK 能力，直接打字将报错；请刷写最新固件、切回 GBK 或改用双向瞬发粘贴。",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenHookScript()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = cs.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Win 打中文全出「?」（开了 UTF-8）或 Mac 不想切输入法？点此部署翻译钩子 →",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrionTonalIcon(
                        icon = Icons.Rounded.Speed,
                        accent = ExpressiveAccents.Teal,
                        shape = ExpressiveShapes.Sunny,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("打字速度", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "1000Hz 卡帧同步：默认 10 档物理满速（GBK ~92 字/秒、钩子 V3 千字约 0.7 秒），老旧 HIS 可调至 5–7 档",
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
                    "已检测到 $osLabel 助手在线：点击发送约 0.2 秒整段粘贴；离线自动降级打字"
                }
                else -> "电脑运行 Airkey 助手后自动整段秒贴；未开助手（如医院裸机）自动走键盘打字"
            }
            OrionToggleRow(
                title = "优先瞬发粘贴（整段秒出）",
                subtitle = instantPasteSub,
                checked = instantPasteEnabled,
                onCheckedChange = onToggleInstantPaste,
                icon = Icons.Rounded.Bolt,
                iconAccent = if (boardState.connected && boardState.pcPasteReady) ExpressiveAccents.Safe else ExpressiveAccents.Orange,
                iconShape = ExpressiveShapes.SoftBurst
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
                icon = Icons.Rounded.Tune,
                iconAccent = ExpressiveAccents.Sky,
                iconShape = ExpressiveShapes.Pill,
                onClick = { showAdvanced = !showAdvanced }
            ) {
                Icon(
                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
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
                        "MAC" -> "当前已识别 macOS：自动切为通用 · 钩子翻译，手动切换可临时覆盖"
                        "WIN" -> "当前已识别 Windows：自动切为 Windows · GBK（十进制），手动切换可临时覆盖"
                        else -> "仅在确认宿主机系统时自动切码，未确认时保持当前模式防误切"
                    }
                    OrionToggleRow(
                        title = "按电脑系统自动切换编码",
                        subtitle = autoSwitchSub,
                        checked = autoSwitchEncodingEnabled,
                        onCheckedChange = onToggleAutoSwitchEncoding,
                        icon = Icons.Rounded.SyncAlt,
                        iconAccent = if (detectedHostOs != null) ExpressiveAccents.Safe else ExpressiveAccents.Sky,
                        iconShape = ExpressiveShapes.Clover4Leaf
                    )

                    OrionToggleRow(
                        title = "单行防回车跳转（搜索框安全）",
                        subtitle = "发送前自动将换行/制表符转为空格，防止在 Edge 搜索框或聊天框中途发 Enter 跳转",
                        checked = singleLineSafeEnabled,
                        onCheckedChange = onToggleSingleLineSafe,
                        icon = Icons.Rounded.Description,
                        iconAccent = if (singleLineSafeEnabled) ExpressiveAccents.Safe else ExpressiveAccents.Sky,
                        iconShape = ExpressiveShapes.Pill
                    )

                    OrionToggleRow(
                        title = "防中文输入法截胡 (ASCII_ALT)",
                        subtitle = "默认开启。GBK 模式下用 Alt 码输出英文标点，防中文输入法吞字",
                        checked = asciiAltEnabled,
                        onCheckedChange = onToggleAsciiAlt,
                        icon = Icons.Rounded.Shield,
                        iconAccent = ExpressiveAccents.Green,
                        iconShape = ExpressiveShapes.Gem
                    )

                    OrionToggleRow(
                        title = "滚键极速输出 (KEY_ROLL)",
                        subtitle = "默认开启。GBK 异位数字滚键、零 Shift 离线部署与钩子 V3 双键和弦单帧直切；极老 HIS 偶发漏字时可关闭",
                        checked = keyRollingEnabled,
                        onCheckedChange = onToggleKeyRolling,
                        icon = Icons.Rounded.Speed,
                        iconAccent = if (keyRollingEnabled) ExpressiveAccents.Orange else ExpressiveAccents.Sky,
                        iconShape = ExpressiveShapes.SoftBurst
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
                icon = Icons.Rounded.SyncAlt,
                iconAccent = ExpressiveAccents.Teal,
                iconShape = ExpressiveShapes.Clover4Leaf
            )

            OrionToggleRow(
                title = "前台自动写入手机剪贴板",
                subtitle = "关闭后仅存至收件箱，不覆盖手机当前剪贴板",
                checked = autoCopyEnabled,
                onCheckedChange = onToggleAutoCopy,
                enabled = receiveEnabled,
                icon = Icons.Rounded.ContentPasteGo,
                iconAccent = ExpressiveAccents.Purple,
                iconShape = ExpressiveShapes.Flower
            )

            OrionToggleRow(
                title = "隐藏后台通知正文预览",
                subtitle = "开启后通知栏仅显示字数与一键复制按钮，防止旁观者看到剪贴板正文",
                checked = hideNotifPreview,
                onCheckedChange = onToggleHideNotifPreview,
                enabled = receiveEnabled,
                icon = Icons.Rounded.Shield,
                iconAccent = ExpressiveAccents.Indigo,
                iconShape = ExpressiveShapes.Pill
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
                icon = Icons.Rounded.Terminal,
                iconAccent = ExpressiveAccents.Pink,
                iconShape = ExpressiveShapes.Cookie6Sided,
                onClick = onOpenClipboardScript
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsAppearanceSubPage(
    themeMode: Int,
    paletteId: String,
    dynamicColor: Boolean,
    pixelPetEnabled: Boolean,
    pixelPetMotionMode: Int,
    pixelPetSkinId: String,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onSelectThemeMode: (Int) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (String) -> Unit,
    onTogglePixelPet: (Boolean) -> Unit,
    onSelectPixelPetMotionMode: (Int) -> Unit,
    onSelectPixelPetSkin: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    SettingsSubPageScaffold(
        page = SettingsSubPage.APPEARANCE,
        bottomPadding = bottomPadding,
        onBack = onBack
    ) {
        OrionSection(title = "明暗与色彩") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrionTonalIcon(
                        icon = Icons.Rounded.DarkMode,
                        accent = ExpressiveAccents.Indigo,
                        shape = ExpressiveShapes.Cookie6Sided,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("界面明暗", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text("支持浅色、暮灰柔暗（Dusk）、深色与纯黑 OLED", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                val modes = listOf(
                    PcClipboardStore.THEME_LIGHT to "浅色",
                    PcClipboardStore.THEME_DUSK to "暮灰",
                    PcClipboardStore.THEME_DARK to "深色",
                    PcClipboardStore.THEME_OLED to "纯黑",
                    PcClipboardStore.THEME_SYSTEM to "自动"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    modes.forEach { (mode, label) ->
                        val active = themeMode == mode
                        val bg by animateColorAsState(
                            if (active) cs.primaryContainer else Color.Transparent,
                            label = "theme_tab_$mode"
                        )
                        val fg by animateColorAsState(
                            if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            label = "theme_fg_$mode"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(bg)
                                .selectable(
                                    selected = active,
                                    role = Role.Tab
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectThemeMode(mode)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = fg
                            )
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                OrionToggleRow(
                    title = "Material You 壁纸动态取色",
                    subtitle = "开启后跟随手机系统壁纸自动生成配色，关闭可使用下方精选色板",
                    checked = dynamicColor,
                    onCheckedChange = onToggleDynamicColor,
                    icon = Icons.Rounded.Palette,
                    iconAccent = ExpressiveAccents.Ocean,
                    iconShape = ExpressiveShapes.Flower
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(cs.surfaceContainerLow)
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
                                        imageVector = Icons.Rounded.Check,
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
                subtitle = "停靠在底部悬浮导航栏上沿，随连接、打字、AI 与剪贴板状态互动，支持轻点看台词与手指拎起拖拽",
                checked = pixelPetEnabled,
                onCheckedChange = onTogglePixelPet,
                icon = Icons.Rounded.Pets,
                iconAccent = ExpressiveAccents.Orange,
                iconShape = ExpressiveShapes.Cookie6Sided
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
                        .clip(RoundedCornerShape(4.dp))
                        .background(cs.surfaceContainerLow)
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
                                if (selected) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerHigh,
                                label = "pet_skin_bg_${skin.id}"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(cardBg)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = cs.primary,
                                                shape = RoundedCornerShape(20.dp)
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
                                    modifier = Modifier.size(56.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PixelPetPreviewTile(
                                        skin = skin,
                                        animate = pixelPetEnabled,
                                        size = 48.dp
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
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

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = "「${activeDialogue.previewEasterEggLine}」",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    val activeMotion = PetMotionMode.fromCode(pixelPetMotionMode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PetMotionMode.entries.forEach { mode ->
                            val selected = activeMotion == mode
                            val bg by animateColorAsState(
                                if (selected) cs.primaryContainer else Color.Transparent,
                                label = "pet_motion_bg_${mode.code}"
                            )
                            val fg by animateColorAsState(
                                if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                label = "pet_motion_fg_${mode.code}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .selectable(
                                        selected = selected,
                                        role = Role.Tab
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectPixelPetMotionMode(mode.code)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = fg
                                )
                            }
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
