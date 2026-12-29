package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot

private enum class WinGbkProbeOutcome {
    UNDECIDED,
    GBK_OK,
    GBK_BROKEN,
    CHOOSE_DIRECTLY
}

/**
 * 仅首次使用出现一次的单行轻量引导条（无重复关闭按钮，不打扰视线）。
 */
@Composable
fun FirstUsePcGuideBanner(
    detectedHostOs: String?,
    onOpenGuide: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val title = when (detectedHostOs) {
        "MAC" -> "首次连 macOS · 配置剪贴板助手"
        "WIN" -> "首次连 Windows · 测 GBK 或装秒贴"
        else -> "首次使用 · 电脑适配引导"
    }
    val subtitle = when (detectedHostOs) {
        "MAC" -> "免权限 0.2s 秒贴并支持回传（仅提示一次）"
        "WIN" -> "免脚本直打或按需装秒贴助手（仅提示一次）"
        else -> "10 秒选好当前电脑输入方案（仅提示一次）"
    }

    Surface(
        onClick = onOpenGuide,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cs.secondaryContainer.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 13.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AirkeyIcons.LaptopMac,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSecondaryContainer.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "配置 ›",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.primary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = AirkeyIcons.Close,
                    contentDescription = "不再提示",
                    tint = cs.onSecondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * 交互式 Win / Mac 电脑适配向导与离线部署抽屉（统一复用 OrionModalSheet）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PcSetupWizardSheet(
    options: List<OfflineScriptOption>,
    speedLevel: Int,
    boardState: BoardLinkSnapshot,
    phoneHidConnected: Boolean = false,
    hasActiveOutput: Boolean = false,
    detectedHostOs: String?,
    initialOptionId: String? = null,
    gbkTesting: Boolean = false,
    onTestGbkSample: ((Boolean, String) -> Unit) -> Unit,
    onCancelGbkProbe: () -> Unit = {},
    onForceStopOutput: () -> Unit = {},
    onOpenConnection: () -> Unit = {},
    onUseGbkDirectly: () -> Unit,
    onStartDeploy: (OfflineScriptOption) -> String?,
    onCopySource: (OfflineScriptOption) -> Unit,
    onMarkGuideCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    val optionById = remember(options) { options.associateBy { it.id } }
    var selectedOs by rememberSaveable(initialOptionId) {
        mutableStateOf(
            when {
                initialOptionId == "mac" || initialOptionId == "mac_hook" -> "MAC"
                initialOptionId == "win" || initialOptionId == "win_hook" -> "WIN"
                detectedHostOs == "MAC" -> "MAC"
                else -> "WIN"
            }
        )
    }
    var activeDeployOptionId by rememberSaveable(initialOptionId) { mutableStateOf(initialOptionId) }
    var showAllScriptsMode by rememberSaveable(initialOptionId) { mutableStateOf(false) }
    var winOutcome by remember { mutableStateOf(WinGbkProbeOutcome.UNDECIDED) }
    var gbkProbeFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val hasBidirectionalFirmware = !boardState.connected || boardState.hasClipboardChar
    val canUseClipboardHelper = hasBidirectionalFirmware && !(!boardState.connected && phoneHidConnected)
    val activeDeployOption = activeDeployOptionId?.let { optionById[it] }

    OrionModalSheet(
        onDismiss = onDismiss,
        scrollable = false,
        spacedBy = 0.dp,
        bottomPadding = 0.dp
    ) {
        BackHandler(enabled = activeDeployOption != null || showAllScriptsMode) {
            if (activeDeployOption != null) {
                activeDeployOptionId = null
            } else if (showAllScriptsMode) {
                showAllScriptsMode = false
            }
        }
        if (activeDeployOption != null) {
            SingleScriptDeployView(
                option = activeDeployOption,
                speedLevel = speedLevel,
                boardState = boardState,
                phoneHidConnected = phoneHidConnected,
                hasActiveOutput = hasActiveOutput,
                onBackToWizard = {
                    activeDeployOptionId = null
                    showAllScriptsMode = false
                },
                onSwitchToOptionId = { nextId ->
                    if (optionById.containsKey(nextId)) {
                        activeDeployOptionId = nextId
                    }
                },
                onOpenConnection = {
                    onDismiss()
                    onOpenConnection()
                },
                onForceStopOutput = onForceStopOutput,
                onCopySource = { onCopySource(activeDeployOption) },
                onStartDeploy = { onStartDeploy(activeDeployOption) },
                onCloseSheet = onDismiss
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showAllScriptsMode) {
                    AllScriptsManualListView(
                        options = options,
                        onBackToWizard = { showAllScriptsMode = false },
                        onPickOption = { opt -> activeDeployOptionId = opt.id }
                    )
                } else {
                    val helperReadySub = if (boardState.connected && boardState.pcPasteReady) {
                        val osLabel = when (boardState.pcHelperOs) {
                            "MAC" -> "macOS"
                            "WIN" -> "Windows"
                            else -> "电脑"
                        }
                        "$osLabel 双向助手已在线 · 如需换新电脑可在下方重配"
                    } else {
                        "按当前电脑系统，10 秒选出最省心的输入方案"
                    }
                    OrionSheetHeader(
                        title = "电脑适配与离线向导",
                        subtitle = helperReadySub,
                        icon = AirkeyIcons.LaptopMac,
                        accent = cs.primary
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // M3 一体分段切换：Windows / macOS
                        val osChoices = listOf("WIN" to "Windows", "MAC" to "macOS")
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            osChoices.forEachIndexed { idx, (osKey, label) ->
                                val autoTag = if (detectedHostOs == osKey) " · 已识别" else ""
                                SegmentedButton(
                                    selected = selectedOs == osKey,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedOs = osKey
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = osChoices.size),
                                    icon = {},
                                    label = {
                                        Text(text = "$label$autoTag", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                )
                            }
                        }

                        if (selectedOs == "WIN") {
                            WindowsDecisionSection(
                                winOutcome = winOutcome,
                                gbkTesting = gbkTesting,
                                gbkProbeFeedback = gbkProbeFeedback,
                                canUseClipboardHelper = canUseClipboardHelper,
                                onRunGbkProbe = {
                                    if (gbkTesting) {
                                        onCancelGbkProbe()
                                        gbkProbeFeedback = false to "已取消试打"
                                    } else {
                                        gbkProbeFeedback = null
                                        onTestGbkSample { ok, msg ->
                                            gbkProbeFeedback = ok to msg
                                        }
                                    }
                                },
                                onSelectOutcome = { winOutcome = it },
                                onUseGbkDirectly = {
                                    onMarkGuideCompleted()
                                    onUseGbkDirectly()
                                },
                                onChooseScript = { id -> activeDeployOptionId = id }
                            )
                        } else {
                            MacDecisionSection(
                                canUseClipboardHelper = canUseClipboardHelper,
                                onChooseScript = { id -> activeDeployOptionId = id }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showAllScriptsMode = true }) {
                                Text(
                                    text = "全部 ${options.size} 份脚本",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                onMarkGuideCompleted()
                                onDismiss()
                            }) {
                                Text(
                                    text = "我已了解",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WindowsDecisionSection(
    winOutcome: WinGbkProbeOutcome,
    gbkTesting: Boolean,
    gbkProbeFeedback: Pair<Boolean, String>?,
    canUseClipboardHelper: Boolean,
    onRunGbkProbe: () -> Unit,
    onSelectOutcome: (WinGbkProbeOutcome) -> Unit,
    onUseGbkDirectly: () -> Unit,
    onChooseScript: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val cautionFg = ExpressiveAccents.cautionText(cs.isLightSurface)
    val haptic = LocalHapticFeedback.current
    var showWinHookFallback by remember(canUseClipboardHelper) { mutableStateOf(!canUseClipboardHelper) }

    Text(
        text = "测试免脚本 GBK 直打",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = cs.primary
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "把电脑光标点进任意输入框，点下方试打看能否正常打出中文：",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            OrionActionButton(
                text = if (gbkTesting) "正在试打…（点此取消）" else "试打测试「你好Airkey」",
                icon = if (gbkTesting) AirkeyIcons.Close else AirkeyIcons.PlayArrow,
                tonal = true,
                onClick = onRunGbkProbe,
                modifier = Modifier.fillMaxWidth()
            )
            gbkProbeFeedback?.let { (ok, msg) ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ok) safeFg else cs.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutcomeChoiceChip(
                    selected = winOutcome == WinGbkProbeOutcome.GBK_OK,
                    label = "正常出中文",
                    sub = "支持 GBK",
                    accent = safeFg,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectOutcome(WinGbkProbeOutcome.GBK_OK)
                    },
                    modifier = Modifier.weight(1f)
                )
                OutcomeChoiceChip(
                    selected = winOutcome == WinGbkProbeOutcome.GBK_BROKEN,
                    label = "出「?」/ 乱码",
                    sub = "不支持 GBK",
                    accent = cautionFg,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectOutcome(WinGbkProbeOutcome.GBK_BROKEN)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (winOutcome == WinGbkProbeOutcome.UNDECIDED) {
                Text(
                    text = "不想试打？直接按需选 Windows 脚本 ›",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectOutcome(WinGbkProbeOutcome.CHOOSE_DIRECTLY) }
                        .padding(vertical = 3.dp)
                )
            }
        }
    }

    when (winOutcome) {
        WinGbkProbeOutcome.GBK_OK -> {
            OrionInlineNoteBox(
                text = "当前 Windows 支持免脚本 GBK 直打（医院裸机即插即用）；常用电脑也可升级双向剪贴板助手。",
                containerColor = ExpressiveAccents.Safe.copy(alpha = 0.14f),
                contentColor = safeFg
            )
            OrionActionButton(
                text = "免脚本直接使用（推荐裸机）",
                icon = AirkeyIcons.CheckCircle,
                onClick = onUseGbkDirectly,
                modifier = Modifier.fillMaxWidth()
            )
            ScriptRecommendationCard(
                title = "可选升级：Windows 双向剪贴板助手",
                badge = if (canUseClipboardHelper) "0.2s 秒贴 + 回传" else "需双向固件",
                badgeColor = if (canUseClipboardHelper) cs.primary else cs.onSurfaceVariant,
                summary = "整段 0.2s 秒贴无视输入法，支持 Ctrl+Alt+C 与截图回传，断线自动退回 GBK。",
                icon = AirkeyIcons.Bolt,
                onClick = { onChooseScript("win") }
            )
        }

        WinGbkProbeOutcome.GBK_BROKEN, WinGbkProbeOutcome.CHOOSE_DIRECTLY -> {
            if (winOutcome == WinGbkProbeOutcome.GBK_BROKEN) {
                OrionInlineNoteBox(
                    text = "该 Windows 开启了 UTF-8 或非简中代码页，推荐部署下方双向剪贴板助手（免管理员）。",
                    containerColor = ExpressiveAccents.Caution.copy(alpha = 0.16f),
                    contentColor = cautionFg
                )
            }
            Text(
                text = "推荐方案（空白 cmd 0 手敲落盘）",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.primary
            )
            ScriptRecommendationCard(
                title = "Windows 双向剪贴板助手",
                badge = if (canUseClipboardHelper) "官方默认推荐" else "需双向固件 ESP32",
                badgeColor = if (canUseClipboardHelper) safeFg else cs.onSurfaceVariant,
                summary = "绕过 GBK/UTF-8 编码与输入法，0.2s 整段秒贴；支持 Ctrl+Alt+C 与截图回传，关掉自动退回 GBK。",
                icon = AirkeyIcons.Bolt,
                recommended = canUseClipboardHelper,
                onClick = { onChooseScript("win") }
            )
            HookFallbackDisclosureBar(
                expanded = showWinHookFallback,
                promptText = if (canUseClipboardHelper) {
                    "无法使用剪贴板助手？展开纯键盘翻译钩子（兜底）"
                } else {
                    "当前通道可使用纯键盘翻译钩子（兜底）"
                },
                onToggle = { showWinHookFallback = !showWinHookFallback }
            )
            if (showWinHookFallback) {
                ScriptRecommendationCard(
                    title = "Windows 纯键盘翻译钩子",
                    badge = if (canUseClipboardHelper) "兜底备用 · 未开易乱码" else "当前可用 · 纯键盘",
                    badgeColor = if (canUseClipboardHelper) cautionFg else cs.primary,
                    summary = "不占剪贴板，适用于手机直连蓝牙或禁用剪贴板场景；重连 Windows 会自动保底回 GBK。",
                    icon = AirkeyIcons.Keyboard,
                    recommended = !canUseClipboardHelper,
                    onClick = { onChooseScript("win_hook") }
                )
            }
        }

        WinGbkProbeOutcome.UNDECIDED -> Unit
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MacDecisionSection(
    canUseClipboardHelper: Boolean,
    onChooseScript: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val cautionFg = ExpressiveAccents.cautionText(cs.isLightSurface)
    var showMacHookFallback by remember(canUseClipboardHelper) { mutableStateOf(!canUseClipboardHelper) }

    Text(
        text = "macOS 推荐方案（空白终端 0 手敲落盘）",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = cs.primary
    )

    ScriptRecommendationCard(
        title = "macOS 双向剪贴板助手",
        badge = if (canUseClipboardHelper) "官方默认推荐 · 免权限" else "需双向固件 ESP32",
        badgeColor = if (canUseClipboardHelper) safeFg else cs.onSurfaceVariant,
        summary = "免「辅助功能」权限、无视中英文输入法；0.2s 整段秒贴，支持 Control+Option+C 回传手机。",
        icon = AirkeyIcons.Bolt,
        recommended = canUseClipboardHelper,
        onClick = { onChooseScript("mac") }
    )

    HookFallbackDisclosureBar(
        expanded = showMacHookFallback,
        promptText = if (canUseClipboardHelper) {
            "无法使用剪贴板助手？展开纯键盘翻译钩子（兜底）"
        } else {
            "当前通道可使用纯键盘翻译钩子（兜底）"
        },
        onToggle = { showMacHookFallback = !showMacHookFallback }
    )

    if (showMacHookFallback) {
        ScriptRecommendationCard(
            title = "macOS 纯键盘翻译钩子",
            badge = if (canUseClipboardHelper) "兜底备用 · 需辅助功能权限" else "当前可用 · 纯键盘",
            badgeColor = if (canUseClipboardHelper) cautionFg else cs.primary,
            summary = "兼容手机蓝牙直连与单向固件；首次需给终端开启一次辅助功能权限，未开启脚本会乱码。",
            icon = AirkeyIcons.Keyboard,
            recommended = !canUseClipboardHelper,
            onClick = { onChooseScript("mac_hook") }
        )
    }
}

@Composable
private fun HookFallbackDisclosureBar(
    expanded: Boolean,
    promptText: String,
    onToggle: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = promptText,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (expanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                contentDescription = if (expanded) "收起兜底方案" else "展开兜底方案",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun OutcomeChoiceChip(
    selected: Boolean,
    label: String,
    sub: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
        border = if (selected) BorderStroke(1.3.dp, accent) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) accent else cs.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent.copy(alpha = 0.9f) else cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScriptRecommendationCard(
    title: String,
    badge: String,
    badgeColor: Color,
    summary: String,
    icon: ImageVector,
    recommended: Boolean = false,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = if (recommended) BorderStroke(1.3.dp, cs.primary.copy(alpha = 0.55f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (recommended) cs.primary else cs.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColor
                    )
                }
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SingleScriptDeployView(
    option: OfflineScriptOption,
    speedLevel: Int,
    boardState: BoardLinkSnapshot,
    phoneHidConnected: Boolean,
    hasActiveOutput: Boolean,
    onBackToWizard: () -> Unit,
    onSwitchToOptionId: (String) -> Unit,
    onOpenConnection: () -> Unit,
    onForceStopOutput: () -> Unit,
    onCopySource: () -> Unit,
    onStartDeploy: () -> String?,
    onCloseSheet: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val cautionFg = ExpressiveAccents.cautionText(cs.isLightSurface)
    val isHookOption = option.id == "win_hook" || option.id == "mac_hook"
    val isWinCmd = option.autoDeployMode == OfflineAutoDeployMode.WIN_CMD_DOWNLOADS
    var confirmingWinStart by remember(option.id) { mutableStateOf(false) }
    var deployBlockError by remember(option.id, boardState.connected, boardState.usbMounted, phoneHidConnected, hasActiveOutput) {
        mutableStateOf<String?>(null)
    }

    val hookFallbackId = if (option.id == "mac") "mac_hook" else "win_hook"
    val clipboardHelperId = if (option.id == "mac_hook") "mac" else "win"
    val phoneHidIncompatible = !boardState.connected && phoneHidConnected && !isHookOption
    val boardUsbNotMounted = boardState.connected && boardState.usbMounted == false
    val notConnected = !boardState.connected && !phoneHidConnected
    val canRecommendClipboardInstead = isHookOption &&
        (!boardState.connected || boardState.hasClipboardChar) &&
        !(!boardState.connected && phoneHidConnected)

    BackHandler(enabled = confirmingWinStart) {
        confirmingWinStart = false
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. 合并顶部栏 + 标题为单行固定头（节省约 72dp 纵向空间）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToWizard, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = AirkeyIcons.ArrowBack,
                    contentDescription = "重选方案",
                    tint = cs.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isHookOption) "兜底方案 · 翻译钩子" else "推荐 · 双向剪贴板助手",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isHookOption) cautionFg else cs.primary,
                    maxLines = 1
                )
            }
            IconButton(onClick = onCloseSheet, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = AirkeyIcons.Close,
                    contentDescription = "关闭",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // 2. 中间步骤滚动区（最多展示 1 条高优先级状态提示卡）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                notConnected -> {
                    Surface(
                        onClick = onOpenConnection,
                        shape = RoundedCornerShape(14.dp),
                        color = cs.errorContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "尚未连接 ESP32 开发板或电脑蓝牙（点此先去连接）",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
                phoneHidIncompatible -> {
                    Surface(
                        onClick = { onSwitchToOptionId(hookFallbackId) },
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Caution.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "手机直连不支持双向剪贴板助手，点此一键改用「翻译钩子」›",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cautionFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
                boardUsbNotMounted -> {
                    OrionInlineNoteBox(
                        text = "开发板已连蓝牙，但 USB 尚未插入电脑，请插好 USB 后再传输。",
                        containerColor = cs.errorContainer.copy(alpha = 0.72f),
                        contentColor = cs.onErrorContainer
                    )
                }
                canRecommendClipboardInstead -> {
                    Surface(
                        onClick = { onSwitchToOptionId(clipboardHelperId) },
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Caution.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "防误装提示：你的设备支持更稳更快的双向剪贴板助手（点此切换）›",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cautionFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
                !isHookOption && boardState.connected && boardState.pcPasteReady -> {
                    OrionInlineNoteBox(
                        text = "已检测到电脑双向剪贴板助手在线！可直接发字，或点下方重新部署更新。",
                        containerColor = ExpressiveAccents.Safe.copy(alpha = 0.14f),
                        contentColor = safeFg
                    )
                }
                isHookOption -> {
                    OrionInlineNoteBox(
                        text = "部署后仅本次会话切为钩子模式，重连 Windows 自动保底回 GBK。",
                        containerColor = cs.secondaryContainer.copy(alpha = 0.55f),
                        contentColor = cs.onSecondaryContainer
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when (option.autoDeployMode) {
                            OfflineAutoDeployMode.WIN_CMD_DOWNLOADS ->
                                "落盘：下载\\${option.restoredFileName ?: option.targetFileName}"
                            OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS ->
                                "落盘：~/Downloads/${option.restoredFileName ?: option.targetFileName}"
                            OfflineAutoDeployMode.NONE ->
                                "目标：${option.targetFileName}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = when (option.autoDeployMode) {
                            OfflineAutoDeployMode.WIN_CMD_DOWNLOADS ->
                                if (speedLevel >= 7) "自动 7 档稳健落盘（约 1.5–2 分钟，失败可改 5 档重试）"
                                else "当前 ${speedLevel} 档稳健落盘（SHA-256 校验）"
                            OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS ->
                                if (speedLevel >= 9) "自动 9 档零 Shift 落盘（约 10–14 秒，SHA-256 校验）"
                                else "当前 ${speedLevel} 档零 Shift 落盘（调至 9–10 档更快）"
                            OfflineAutoDeployMode.NONE -> "当前 ${speedLevel} 档防卡顿节拍"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (speedLevel >= 5) safeFg else cautionFg
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))
                    option.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. 底部固定安全操作栏（统一 OrionActionButton）
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.28f))
        Surface(
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                deployBlockError?.let { errMsg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onErrorContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (hasActiveOutput) {
                                    TextButton(onClick = {
                                        onForceStopOutput()
                                        deployBlockError = null
                                    }) {
                                        Text("停止旧任务", fontWeight = FontWeight.Bold, color = cs.error)
                                    }
                                }
                                if (phoneHidIncompatible) {
                                    TextButton(onClick = {
                                        deployBlockError = null
                                        onSwitchToOptionId(hookFallbackId)
                                    }) {
                                        Text("改选翻译钩子", fontWeight = FontWeight.Bold, color = cs.primary)
                                    }
                                }
                                if (notConnected) {
                                    TextButton(onClick = onOpenConnection) {
                                        Text("去连接设备", fontWeight = FontWeight.Bold, color = cs.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                if (confirmingWinStart && isWinCmd) {
                    val effectiveSpeed = speedLevel.coerceIn(1, 7)
                    val tipBody = if (speedLevel >= 7) {
                        "默认以 7 档稳健传输（普通 GBK 维持 ${speedLevel} 档），预计约 1.5–2 分钟，请切到空白 cmd 窗口等待完成；若失败可改 5 档重试。"
                    } else {
                        "将按当前 ${effectiveSpeed} 档传输，请切到电脑空白 cmd 窗口并等待完成。"
                    }
                    OrionInlineNoteBox(
                        text = tipBody,
                        containerColor = cs.primaryContainer.copy(alpha = 0.65f),
                        contentColor = cs.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrionActionButton(
                            text = "取消",
                            tonal = true,
                            onClick = { confirmingWinStart = false },
                            modifier = Modifier.weight(0.75f)
                        )
                        OrionActionButton(
                            text = "3秒后开始",
                            icon = AirkeyIcons.PlayArrow,
                            onClick = {
                                confirmingWinStart = false
                                deployBlockError = onStartDeploy()
                            },
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrionActionButton(
                            text = "复制源码",
                            icon = AirkeyIcons.ContentCopy,
                            tonal = true,
                            onClick = onCopySource,
                            modifier = Modifier.weight(0.9f)
                        )
                        OrionActionButton(
                            text = "3秒后开始输出",
                            icon = AirkeyIcons.PlayArrow,
                            onClick = {
                                deployBlockError = null
                                if (notConnected) {
                                    deployBlockError = "请先连接 ESP32-S3-Zero 开发板或手机直连蓝牙"
                                    onOpenConnection()
                                    return@OrionActionButton
                                }
                                if (phoneHidIncompatible) {
                                    deployBlockError = "双向剪贴板助手需连接 ESP32-S3-Zero；手机直连请改用「翻译钩子」"
                                    return@OrionActionButton
                                }
                                if (boardUsbNotMounted) {
                                    deployBlockError = "开发板 USB 尚未连接电脑，请插好数据线后再开始传输"
                                    return@OrionActionButton
                                }
                                if (isWinCmd) {
                                    confirmingWinStart = true
                                } else {
                                    deployBlockError = onStartDeploy()
                                }
                            },
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AllScriptsManualListView(
    options: List<OfflineScriptOption>,
    onBackToWizard: () -> Unit,
    onPickOption: (OfflineScriptOption) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val cautionFg = ExpressiveAccents.cautionText(cs.isLightSurface)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackToWizard, modifier = Modifier.size(36.dp)) {
            Icon(AirkeyIcons.ArrowBack, contentDescription = "返回向导", tint = cs.onSurface, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(4.dp))
        Column {
            Text(
                text = "全部 ${options.size} 份离线脚本",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
            Text(
                text = "优先推荐双向剪贴板助手，翻译钩子仅作兜底",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
    }

    val recommendedClipboardOptions = options.filter { it.id == "win" || it.id == "mac" }
    val fallbackHookOptions = options.filter { it.id == "win_hook" || it.id == "mac_hook" }
    val otherOptions = options.filterNot { it.id == "win" || it.id == "mac" || it.id == "win_hook" || it.id == "mac_hook" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (recommendedClipboardOptions.isNotEmpty()) {
            Text(
                text = "推荐 · 双向剪贴板助手",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = safeFg
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                recommendedClipboardOptions.forEachIndexed { idx, opt ->
                    ScriptListOptionRow(
                        title = opt.title,
                        subtitle = opt.subtitle,
                        shape = segmentedCardShape(idx, recommendedClipboardOptions.lastIndex, outerCorner = 20.dp, innerCorner = 4.dp),
                        onClick = { onPickOption(opt) }
                    )
                }
            }
        }
        if (fallbackHookOptions.isNotEmpty()) {
            Text(
                text = "兜底 · 纯键盘翻译钩子",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cautionFg
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                fallbackHookOptions.forEachIndexed { idx, opt ->
                    ScriptListOptionRow(
                        title = "${opt.title}（兜底）",
                        subtitle = opt.subtitle,
                        shape = segmentedCardShape(idx, fallbackHookOptions.lastIndex, outerCorner = 20.dp, innerCorner = 4.dp),
                        onClick = { onPickOption(opt) }
                    )
                }
            }
        }
        if (otherOptions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                otherOptions.forEachIndexed { idx, opt ->
                    ScriptListOptionRow(
                        title = opt.title,
                        subtitle = opt.subtitle,
                        shape = segmentedCardShape(idx, otherOptions.lastIndex, outerCorner = 20.dp, innerCorner = 4.dp),
                        onClick = { onPickOption(opt) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScriptListOptionRow(
    title: String,
    subtitle: String,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = shape,
        color = cs.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = AirkeyIcons.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
