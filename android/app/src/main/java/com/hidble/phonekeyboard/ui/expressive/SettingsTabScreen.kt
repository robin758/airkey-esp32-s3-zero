package com.hidble.phonekeyboard.ui.expressive

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import kotlin.math.roundToInt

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
    themeMode: Int,
    paletteId: String,
    dynamicColor: Boolean,
    logCount: Int,
    logErrorCount: Int,
    templateDeptCount: Int,
    templateDiseaseCount: Int,
    aiConfig: AiPolishConfig,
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
    onOpenOfflineScriptDeploy: () -> Unit,
    onOpenHookScript: () -> Unit = onOpenOfflineScriptDeploy,
    onSelectThemeMode: (Int) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val appVersionLabel = remember(context) {
        val raw = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
        if (raw.isBlank()) "v4.0" else "v${raw.substringBefore('-')}"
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
        verticalArrangement = Arrangement.spacedBy(18.dp)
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

        // 分组 0：临床模板库与 AI 润色助手（最常用，置顶方便管理）
        OrionSection(title = "临床模板与 AI 助手") {
            OrionRow(
                title = "临床模板库管理",
                subtitle = "已存 $templateDeptCount 个科室 · $templateDiseaseCount 个疾病谱，支持增删改、复制衍生与 JSON 备份",
                icon = Icons.Rounded.Description,
                iconAccent = ExpressiveAccents.Teal,
                iconShape = MaterialShapes.Cookie6Sided.toShape(),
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
                subtitle = if (aiConfig.isConfigured) {
                    "已配置 · ${aiConfig.model}（思考：${aiConfig.thinkingEffort.label}），管理模型与各场景提示词"
                } else {
                    "配置接口、API Key、模型及全部场景 AI 提示词与规则"
                },
                icon = Icons.Rounded.AutoAwesome,
                iconAccent = ExpressiveAccents.Indigo,
                iconShape = MaterialShapes.SoftBurst.toShape(),
                onClick = onOpenAiSettings
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (aiConfig.isConfigured) {
                        ExpressiveAccents.Safe.copy(alpha = 0.16f)
                    } else {
                        cs.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = if (aiConfig.isConfigured) "已就绪" else "未配置",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (aiConfig.isConfigured) ExpressiveAccents.Safe else cs.onSurfaceVariant,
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
        }

        // 分组 1：工作模式（临床分块 vs 极简快速输入，自动持久化记忆）
        OrionSection(title = "工作模式") {
            OrionToggleRow(
                title = "极简模式（单框快速输入）",
                subtitle = "隐藏患者档案与分块，仅保留单输入框、收件箱与设置；下次打开自动记住",
                checked = minimalMode,
                onCheckedChange = onToggleMinimalMode,
                icon = Icons.Rounded.Bolt,
                iconAccent = ExpressiveAccents.Ocean,
                iconShape = MaterialShapes.SoftBurst.toShape()
            )
        }

        // 分组 1：连接与硬件
        OrionSection(title = "连接与硬件") {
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
                iconShape = MaterialShapes.Cookie9Sided.toShape(),
                onClick = onOpenConnection
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }

            OrionRow(
                title = "硬件状态诊断 (DEBUG)",
                subtitle = "查询固件 USB 挂载、NumLock/CapsLock、模式与序列号",
                icon = Icons.Rounded.BugReport,
                iconAccent = ExpressiveAccents.Orange,
                iconShape = MaterialShapes.SoftBurst.toShape(),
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
                iconShape = MaterialShapes.Pill.toShape(),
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

        // 分组 2：输入与打字
        OrionSection(title = "输入与打字") {
            // 2×2 中文输入模式选择卡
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
                        shape = MaterialShapes.Cookie6Sided.toShape(),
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
                            color = ExpressiveAccents.Safe,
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
                        text = "Win 打中文全出「?」（开了 UTF-8）或 Mac 不想切输入法？点此一键部署翻译钩子脚本 →",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            // 打字速度滑杆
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
                        shape = MaterialShapes.Sunny.toShape(),
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("打字速度", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "1000Hz 卡帧同步：5档稳妥兼容老 HIS，7–8档高速，9–10档极限极速（约55–65汉字/秒）",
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

            val autoSwitchSub = when (detectedHostOs) {
                "MAC" -> "当前已识别 macOS：自动切为通用 · 钩子翻译，手动切换可临时覆盖"
                "WIN" -> "当前已识别 Windows：自动切为 Windows · GBK（十进制），手动切换可临时覆盖"
                else -> "仅在确认宿主机系统（Win LED / PC 助手 / 蓝牙 Mac）时自动切码，未确认时保持当前模式防误切"
            }
            OrionToggleRow(
                title = "按电脑系统自动切换编码",
                subtitle = autoSwitchSub,
                checked = autoSwitchEncodingEnabled,
                onCheckedChange = onToggleAutoSwitchEncoding,
                icon = Icons.Rounded.SyncAlt,
                iconAccent = if (detectedHostOs != null) ExpressiveAccents.Safe else ExpressiveAccents.Sky,
                iconShape = MaterialShapes.Clover4Leaf.toShape()
            )

            val instantPasteSub = when {
                boardState.connected && boardState.pcPasteReady -> {
                    val osLabel = when (boardState.pcHelperOs) {
                        "MAC" -> "macOS"
                        "WIN" -> "Windows"
                        else -> "电脑"
                    }
                    "已检测到 $osLabel 助手在线：点击发送约 0.2 秒整段粘贴；离线自动降级极速打字"
                }
                else -> "电脑运行 Airkey 助手后自动整段秒贴；未开助手（如医院裸机）自动走极速键盘打字"
            }
            OrionToggleRow(
                title = "优先瞬发粘贴（整段秒出）",
                subtitle = instantPasteSub,
                checked = instantPasteEnabled,
                onCheckedChange = onToggleInstantPaste,
                icon = Icons.Rounded.Bolt,
                iconAccent = if (boardState.connected && boardState.pcPasteReady) ExpressiveAccents.Safe else ExpressiveAccents.Orange,
                iconShape = MaterialShapes.SoftBurst.toShape()
            )

            OrionToggleRow(
                title = "单行防回车跳转（浏览器搜索框安全）",
                subtitle = "开启后发送前自动将换行/制表符转为空格，防止在 Edge 搜索框或单行框中途发 Enter 跳转",
                checked = singleLineSafeEnabled,
                onCheckedChange = onToggleSingleLineSafe,
                icon = Icons.Rounded.Description,
                iconAccent = if (singleLineSafeEnabled) ExpressiveAccents.Safe else ExpressiveAccents.Sky,
                iconShape = MaterialShapes.Pill.toShape()
            )

            OrionToggleRow(
                title = "防中文输入法截胡 (ASCII_ALT)",
                subtitle = "GBK 模式下用 Alt 码输出英文标点，防中文输入法吞字",
                checked = asciiAltEnabled,
                onCheckedChange = onToggleAsciiAlt,
                icon = Icons.Rounded.Shield,
                iconAccent = ExpressiveAccents.Green,
                iconShape = MaterialShapes.Gem.toShape()
            )

            OrionToggleRow(
                title = "实验性：滚键极速输出 (KEY_ROLL)",
                subtitle = "默认关闭。相邻不同编码键单帧切换（10档可达 ~75–85 汉字/秒）；仅建议现代 Win/Mac 使用，老旧 HIS 或远程桌面请关闭",
                checked = keyRollingEnabled,
                onCheckedChange = onToggleKeyRolling,
                icon = Icons.Rounded.Speed,
                iconAccent = if (keyRollingEnabled) ExpressiveAccents.Orange else ExpressiveAccents.Sky,
                iconShape = MaterialShapes.SoftBurst.toShape()
            )

        }

        // 分组 3：双向剪贴板与离线工具
        OrionSection(title = "双向剪贴板与离线工具") {
            OrionToggleRow(
                title = "接收电脑剪贴板 (BLE 0x1237)",
                subtitle = "实时同步订阅/退订板子回传通道，关闭即纯单向键盘模式",
                checked = receiveEnabled,
                onCheckedChange = onToggleReceive,
                icon = Icons.Rounded.SyncAlt,
                iconAccent = ExpressiveAccents.Teal,
                iconShape = MaterialShapes.Clover4Leaf.toShape()
            )

            OrionToggleRow(
                title = "前台自动写入手机剪贴板",
                subtitle = "关闭后仅存至收件箱，不覆盖手机当前剪贴板",
                checked = autoCopyEnabled,
                onCheckedChange = onToggleAutoCopy,
                enabled = receiveEnabled,
                icon = Icons.Rounded.ContentPasteGo,
                iconAccent = ExpressiveAccents.Purple,
                iconShape = MaterialShapes.Flower.toShape()
            )

            OrionRow(
                title = "离线部署电脑脚本",
                subtitle = "无网/无 U 盘时，用键盘把内置纯 ASCII 自校验脚本一键打入 Win / Mac",
                icon = Icons.Rounded.Terminal,
                iconAccent = ExpressiveAccents.Pink,
                iconShape = MaterialShapes.Cookie6Sided.toShape(),
                onClick = onOpenOfflineScriptDeploy
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }

        // 分组 4：外观与调色板（Orion 招牌多主题 + 多调色板）
        OrionSection(title = "外观与调色板") {
            // 5 档明暗模式分段胶囊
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
                        shape = MaterialShapes.Cookie6Sided.toShape(),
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
                    iconShape = MaterialShapes.Flower.toShape()
                )
            }

            // 精选调色板预览球（默认 Ocean 海洋青）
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
                                    .clip(MaterialShapes.Cookie6Sided.toShape())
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
                                                shape = MaterialShapes.Cookie6Sided.toShape()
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
    }
}

fun formatSpeedBadge(level: Int): String = when {
    level <= 3 -> "${level}档 · 稳妥"
    level <= 5 -> "${level}档 · 兼容推荐"
    level <= 7 -> "${level}档 · 高速"
    level == 8 -> "${level}档 · 极速稳定"
    level == 9 -> "${level}档 · 超速"
    else -> "${level}档 · 极限极速"
}
