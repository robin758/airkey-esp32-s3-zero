package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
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
 * 仅首次使用出现一次的非阻塞电脑适配轻引导条：
 * 用户点「去配置」「知道了」，或系统检测到电脑剪贴板助手已上线后永久隐藏，后续多次使用绝不反复打扰。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FirstUsePcGuideBanner(
    detectedHostOs: String?,
    onOpenGuide: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val title = when (detectedHostOs) {
        "MAC" -> "首次连 macOS · 1 步配置中文输入"
        "WIN" -> "首次连 Windows · 测 GBK 或装秒贴助手"
        else -> "首次使用 · 电脑适配引导"
    }
    val subtitle = when (detectedHostOs) {
        "MAC" -> "Mac 推荐部署 1 个免权限「双向剪贴板助手」，0.2s 整段秒贴且支持热键回传手机（仅提示这一次）"
        "WIN" -> "默认免脚本 GBK 直打；若出问号或想用 0.2s 秒贴/回传，点此按需部署双向剪贴板助手（仅提示这一次）"
        else -> "按当前电脑系统快速选择免脚本 GBK 直打，或官方推荐的双向剪贴板助手（仅提示这一次）"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cs.secondaryContainer.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                OrionTonalIcon(
                    icon = AirkeyIcons.LaptopMac,
                    accent = cs.primary,
                    shape = ExpressiveShapes.Cookie6Sided,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSecondaryContainer
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = AirkeyIcons.Close,
                        contentDescription = "不再提示",
                        tint = cs.onSecondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "知道了，不再提示",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    onClick = onOpenGuide,
                    shape = CircleShape,
                    color = cs.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "开始配置",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimary
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = AirkeyIcons.KeyboardArrowRight,
                            contentDescription = null,
                            tint = cs.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 交互式 Win / Mac 电脑适配向导与离线部署抽屉：
 * - Windows：先支持 1 秒 GBK 试打测试（正常→免脚本直打或可选升级秒贴助手；出问号→按需选双向剪贴板助手或翻译钩子）；
 * - macOS：直接按需求对比「免权限双向剪贴板助手」与「纯键盘翻译钩子」；
 * - 选定后直达单脚本 0 手敲落盘步骤，同时底部保留「查看全部 4 份脚本」给熟悉的老手。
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(smoothNestedScroll)
        ) {
        BackHandler(enabled = activeDeployOption != null || showAllScriptsMode) {
            if (activeDeployOption != null) {
                activeDeployOptionId = null
            } else if (showAllScriptsMode) {
                showAllScriptsMode = false
            }
        }
        if (activeDeployOption != null) {
            // 单脚本部署页：中间步骤独立滚动 + 底部操作栏固定不滚动（彻底避开全面屏手势区/滚动拖拽吞点击，且内嵌提示不叠双系统弹窗）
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
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (showAllScriptsMode) {
                    AllScriptsManualListView(
                        options = options,
                        onBackToWizard = { showAllScriptsMode = false },
                        onPickOption = { opt -> activeDeployOptionId = opt.id }
                    )
                } else {
                OrionSheetHeader(
                    title = "电脑适配与离线脚本向导",
                    subtitle = "按当前电脑系统与需求，10 秒选出最省心的方案",
                    icon = AirkeyIcons.LaptopMac,
                    accent = ExpressiveAccents.Pink
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 若当前电脑已运行剪贴板助手，先给出明确就绪反馈
                    if (boardState.connected && boardState.pcPasteReady) {
                        val osLabel = when (boardState.pcHelperOs) {
                            "MAC" -> "macOS"
                            "WIN" -> "Windows"
                            else -> "电脑"
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ExpressiveAccents.Safe.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ExpressiveAccents.Safe.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = ExpressiveAccents.Safe,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "已检测到当前 $osLabel 双向剪贴板助手在线（0.2s 秒贴与快捷键回传已就绪）。若要配置另一台新电脑，可在下方选择。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpressiveAccents.safeText(cs.isLightSurface)
                                )
                            }
                        }
                    }

                    // 第 1 步：选择电脑系统
                    Text(
                        text = "第 1 步 · 选择要使用的电脑系统",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("WIN" to "Windows 电脑", "MAC" to "macOS 电脑").forEach { (osKey, label) ->
                            val selected = selectedOs == osKey
                            val autoTag = if (detectedHostOs == osKey) " · 已识别" else ""
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) cs.primaryContainer else Color.Transparent)
                                    .selectable(selected = selected, role = Role.Tab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedOs = osKey
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$label$autoTag",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
                                )
                            }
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
                                text = "查看全部 ${options.size} 份脚本",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            onMarkGuideCompleted()
                            onDismiss()
                        }) {
                            Text(
                                text = "我已了解，关闭",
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
    val haptic = LocalHapticFeedback.current
    var showWinHookFallback by remember(canUseClipboardHelper) { mutableStateOf(!canUseClipboardHelper) }

    Text(
        text = "第 2 步 · 确认当前 Windows 是否支持免脚本 GBK",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = cs.primary
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "先把电脑鼠标点进任意空白输入框（记事本/微信/HIS），点击下方试打，看屏幕上能否正常打出中文：",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            OrionActionButton(
                text = if (gbkTesting) "正在试打「你好Airkey」…（点此取消）" else "一键试打测试（发「你好Airkey」）",
                icon = if (gbkTesting) AirkeyIcons.Close else AirkeyIcons.PlayArrow,
                tonal = true,
                onClick = onRunGbkProbe,
                modifier = Modifier.fillMaxWidth()
            )
            gbkProbeFeedback?.let { (ok, msg) ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ok) ExpressiveAccents.Safe else cs.error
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
                    accent = ExpressiveAccents.Safe,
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
                    accent = ExpressiveAccents.Orange,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectOutcome(WinGbkProbeOutcome.GBK_BROKEN)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (winOutcome == WinGbkProbeOutcome.UNDECIDED) {
                Text(
                    text = "不想试打？点此直接按需求选择 Windows 脚本 →",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectOutcome(WinGbkProbeOutcome.CHOOSE_DIRECTLY) }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }

    when (winOutcome) {
        WinGbkProbeOutcome.GBK_OK -> {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ExpressiveAccents.Safe.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, ExpressiveAccents.Safe.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "太好了！当前 Windows 支持免脚本直接打字",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ExpressiveAccents.Safe
                    )
                    Text(
                        text = "无需安装任何脚本即可即插即用（适合医院内网或临时电脑）。如果你是在个人/常用电脑上，也可选装「双向剪贴板助手」升级为 0.2 秒整段秒贴与 Ctrl+Alt+C 回传手机。",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OrionActionButton(
                        text = "免脚本直接开始使用（推荐医院裸机）",
                        icon = AirkeyIcons.CheckCircle,
                        onClick = onUseGbkDirectly,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ScriptRecommendationCard(
                        title = "推荐升级：Windows 双向剪贴板助手",
                        badge = if (canUseClipboardHelper) "官方默认 · 0.2s 秒贴 + 回传" else "需双向固件",
                        badgeAccent = if (canUseClipboardHelper) ExpressiveAccents.Ocean else cs.onSurfaceVariant,
                        highlights = listOf(
                            "整段文字约 0.2 秒秒贴，比逐字敲更快、完全无视输入法",
                            "电脑任意窗口按 Ctrl+Alt+C 一键把文字传回手机",
                            "有在线心跳：关掉助手或换插裸机自动退回 GBK，绝不乱码"
                        ),
                        icon = AirkeyIcons.Bolt,
                        iconAccent = ExpressiveAccents.Ocean,
                        onClick = { onChooseScript("win") }
                    )
                }
            }
        }

        WinGbkProbeOutcome.GBK_BROKEN, WinGbkProbeOutcome.CHOOSE_DIRECTLY -> {
            if (winOutcome == WinGbkProbeOutcome.GBK_BROKEN) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ExpressiveAccents.Orange.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "原因：该 Windows 开启了 Beta UTF-8 或非简中代码页，无法直接识别 GBK 机内码。推荐直接部署下方「双向剪贴板助手」：",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
            Text(
                text = "第 3 步 · 官方默认推荐（免管理员、空白 cmd 0 手敲落盘）",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.primary
            )
            ScriptRecommendationCard(
                title = "Windows 双向剪贴板助手",
                badge = if (canUseClipboardHelper) "官方默认推荐 · 更快更省心" else "需双向固件 ESP32",
                badgeAccent = if (canUseClipboardHelper) ExpressiveAccents.Safe else cs.onSurfaceVariant,
                highlights = listOf(
                    "彻底绕过 GBK / UTF-8 编码与输入法，整段 0.2 秒秒贴",
                    "支持 Ctrl+Alt+C 一键把电脑剪贴板/选中文字回传到手机",
                    "有在线心跳：关闭脚本或换插医院裸机自动退回 GBK，不怕乱码"
                ),
                icon = AirkeyIcons.Bolt,
                iconAccent = ExpressiveAccents.Safe,
                recommended = canUseClipboardHelper,
                onClick = { onChooseScript("win") }
            )
            HookFallbackDisclosureBar(
                expanded = showWinHookFallback,
                promptText = if (canUseClipboardHelper) {
                    "无法使用剪贴板助手？展开兜底方案（纯键盘翻译钩子）"
                } else {
                    "当前为手机直连或单向固件，可使用兜底方案（纯键盘翻译钩子）"
                },
                onToggle = { showWinHookFallback = !showWinHookFallback }
            )
            if (showWinHookFallback) {
                ScriptRecommendationCard(
                    title = "Windows 纯键盘翻译钩子",
                    badge = if (canUseClipboardHelper) "兜底备用 · 关闭脚本易乱码" else "当前通道可用 · 纯键盘",
                    badgeAccent = if (canUseClipboardHelper) ExpressiveAccents.Caution else ExpressiveAccents.Indigo,
                    highlights = listOf(
                        "仅作双向剪贴板助手不可用时的兜底方案（如手机直连蓝牙或禁用剪贴板场景）",
                        "纯键盘模拟输入，不占剪贴板，但无法检测脚本是否开启（未开会输出乱码）",
                        "部署后仅本次会话切为钩子模式，重连 Windows 会自动保底回 GBK"
                    ),
                    icon = AirkeyIcons.Keyboard,
                    iconAccent = if (canUseClipboardHelper) ExpressiveAccents.Caution else ExpressiveAccents.Indigo,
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
    var showMacHookFallback by remember(canUseClipboardHelper) { mutableStateOf(!canUseClipboardHelper) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.tertiaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "macOS 推荐优先安装「双向剪贴板助手」：免辅助功能权限、0.2 秒整段秒贴、支持热键回传手机（空白终端 0 手敲自动落盘「下载」）：",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }

    Text(
        text = "第 2 步 · 官方默认推荐（macOS 首选）",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = cs.primary
    )

    ScriptRecommendationCard(
        title = "macOS 双向剪贴板助手",
        badge = if (canUseClipboardHelper) "官方默认推荐 · 免权限省心" else "需双向固件 ESP32",
        badgeAccent = if (canUseClipboardHelper) ExpressiveAccents.Safe else cs.onSurfaceVariant,
        highlights = listOf(
            "免「辅助功能」权限，双击即跑、无视中英文输入法",
            "手机发字 0.2 秒整段秒贴进当前光标",
            "自带全局热键 Control+Option+C 一键把 Mac 剪贴板回传手机"
        ),
        icon = AirkeyIcons.Bolt,
        iconAccent = ExpressiveAccents.Safe,
        recommended = canUseClipboardHelper,
        onClick = { onChooseScript("mac") }
    )

    HookFallbackDisclosureBar(
        expanded = showMacHookFallback,
        promptText = if (canUseClipboardHelper) {
            "无法使用剪贴板助手？展开兜底方案（纯键盘翻译钩子）"
        } else {
            "当前为手机直连或单向固件，可使用兜底方案（纯键盘翻译钩子）"
        },
        onToggle = { showMacHookFallback = !showMacHookFallback }
    )

    if (showMacHookFallback) {
        ScriptRecommendationCard(
            title = "macOS 纯键盘翻译钩子",
            badge = if (canUseClipboardHelper) "兜底备用 · 需辅助功能权限" else "当前通道可用 · 纯键盘",
            badgeAccent = if (canUseClipboardHelper) ExpressiveAccents.Caution else ExpressiveAccents.Indigo,
            highlights = listOf(
                "仅作双向剪贴板助手不可用时的兜底方案（兼容手机蓝牙直连与单向固件）",
                "首次运行需手动给终端勾一次「系统设置 → 辅助功能」权限",
                "无法检测脚本是否开启，未开启时发送会输出乱码"
            ),
            icon = AirkeyIcons.Keyboard,
            iconAccent = if (canUseClipboardHelper) ExpressiveAccents.Caution else ExpressiveAccents.Indigo,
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
        color = cs.surfaceContainerHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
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
        color = if (selected) accent.copy(alpha = 0.16f) else cs.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else cs.outlineVariant.copy(alpha = 0.4f)
        ),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScriptRecommendationCard(
    title: String,
    badge: String,
    badgeAccent: Color,
    highlights: List<String>,
    icon: ImageVector,
    iconAccent: Color,
    recommended: Boolean = false,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (recommended) cs.primaryContainer.copy(alpha = 0.28f) else cs.surfaceContainerHigh,
        border = BorderStroke(
            width = if (recommended) 1.5.dp else 1.dp,
            color = if (recommended) cs.primary.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.3f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrionTonalIcon(
                    icon = icon,
                    accent = iconAccent,
                    shape = ExpressiveShapes.Cookie6Sided,
                    size = 38.dp,
                    iconSize = 19.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Spacer(Modifier.height(3.dp))
                    Surface(
                        shape = CircleShape,
                        color = badgeAccent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = AirkeyIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                highlights.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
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
    val haptic = LocalHapticFeedback.current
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
        // 1. 顶部栏（固定不滚）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBackToWizard,
                shape = CircleShape,
                color = cs.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AirkeyIcons.ArrowBack,
                        contentDescription = "返回向导",
                        tint = cs.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "重选方案",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(
                shape = CircleShape,
                color = if (isHookOption) ExpressiveAccents.Caution.copy(alpha = 0.2f) else cs.primaryContainer
            ) {
                Text(
                    text = if (isHookOption) "兜底方案 · 翻译钩子" else "推荐 · 双向剪贴板助手",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isHookOption) ExpressiveAccents.cautionText(cs.isLightSurface) else cs.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onCloseSheet, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = AirkeyIcons.Close,
                    contentDescription = "关闭",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 2. 中间说明与步骤区（独立垂直滚动，绝不把底部按钮挤出屏幕或挤进全面屏手势区）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = option.title,
                subtitle = option.subtitle,
                icon = AirkeyIcons.Terminal,
                accent = ExpressiveAccents.Pink
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 实时连接就绪检查条（点开始前一眼看清是否就绪，杜绝国产机型吞 Toast 导致“点了没反应”）
                when {
                    notConnected -> {
                        Surface(
                            onClick = onOpenConnection,
                            shape = RoundedCornerShape(16.dp),
                            color = cs.errorContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.Warning,
                                    contentDescription = null,
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "尚未连接 ESP32 开发板或电脑蓝牙（点此先去连接）",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    phoneHidIncompatible -> {
                        Surface(
                            onClick = { onSwitchToOptionId(hookFallbackId) },
                            shape = RoundedCornerShape(16.dp),
                            color = ExpressiveAccents.Caution.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ExpressiveAccents.Caution.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.Warning,
                                    contentDescription = null,
                                    tint = ExpressiveAccents.cautionText(cs.isLightSurface),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "当前为手机直连蓝牙，不支持双向剪贴板助手；点此一键改用「翻译钩子」",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ExpressiveAccents.cautionText(cs.isLightSurface),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    boardUsbNotMounted -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.errorContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.Warning,
                                    contentDescription = null,
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "开发板已连蓝牙，但 USB 尚未插入电脑，请插好电脑 USB 口后再开始传输",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    !isHookOption && boardState.connected && boardState.pcPasteReady -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ExpressiveAccents.Safe.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = ExpressiveAccents.safeText(cs.isLightSurface),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "已检测到电脑双向剪贴板助手在线！现在就可以直接发字，或点下方重新部署更新。",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ExpressiveAccents.safeText(cs.isLightSurface)
                                )
                            }
                        }
                    }
                }

                if (isHookOption) {
                    if (canRecommendClipboardInstead) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ExpressiveAccents.Caution.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ExpressiveAccents.Caution.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = AirkeyIcons.Warning,
                                        contentDescription = null,
                                        tint = ExpressiveAccents.cautionText(cs.isLightSurface),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "防误装提示：翻译钩子仅作兜底备用（关闭脚本会乱码，Mac 还需辅助功能权限）。你的设备支持更稳更快的「双向剪贴板助手」。",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ExpressiveAccents.cautionText(cs.isLightSurface),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { onSwitchToOptionId(clipboardHelperId) }) {
                                        Text(
                                            text = "改用推荐的双向剪贴板助手 →",
                                            fontWeight = FontWeight.Bold,
                                            color = cs.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.tertiaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.AutoAwesome,
                                contentDescription = null,
                                tint = cs.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "部署完成后，仅本次会话会自动切为「兜底 · 钩子翻译」；下次重连 Windows 会自动保底回 GBK，防止忘开脚本打出乱码。",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onTertiaryContainer
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OrionTonalIcon(
                                icon = AirkeyIcons.LaptopMac,
                                accent = cs.primary,
                                shape = ExpressiveShapes.Cookie6Sided,
                                size = 34.dp,
                                iconSize = 17.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = when (option.autoDeployMode) {
                                        OfflineAutoDeployMode.WIN_CMD_DOWNLOADS ->
                                            "自动落盘：下载\\${option.restoredFileName ?: option.targetFileName}"
                                        OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS ->
                                            "自动落盘：~/Downloads/${option.restoredFileName ?: option.targetFileName}"
                                        OfflineAutoDeployMode.NONE ->
                                            "目标文件：${option.targetFileName}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = when (option.autoDeployMode) {
                                        OfflineAutoDeployMode.WIN_CMD_DOWNLOADS -> when {
                                            speedLevel >= 7 -> "传输脚本将自动调至 7 档稳健落盘（普通 GBK 仍维持 ${speedLevel} 档；预计约 1.5–2 分钟，若失败请手动调至 5 档重试）"
                                            speedLevel >= 5 -> "当前手动 ${speedLevel} 档稳健落盘（SHA-256 强校验，请耐心等待传输完成）"
                                            else -> "当前手动 ${speedLevel} 档慢速落盘（耗时较长，通常 5–7 档即可稳健完成）"
                                        }
                                        OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS -> when {
                                            speedLevel >= 9 -> "传输脚本将自动调至 9 档零 Shift 落盘（约 10–14 秒，SHA-256 强校验；老机若失败可调至 7–8 档）"
                                            speedLevel >= 5 -> "当前 ${speedLevel} 档零 Shift 落盘（SHA-256 强校验；调至 9–10 档可约 10–14 秒极速落盘）"
                                            else -> "提示：当前 ${speedLevel} 档，调至 9–10 档可约 10–14 秒零 Shift 落盘"
                                        }
                                        OfflineAutoDeployMode.NONE -> "当前 ${speedLevel} 档，已开启极简包防卡顿节拍"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (speedLevel >= 5) ExpressiveAccents.safeText(cs.isLightSurface) else ExpressiveAccents.cautionText(cs.isLightSurface)
                                )
                            }
                        }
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
        }

        // 3. 底部固定安全操作栏（不参与滚动，彻底避开全面屏手势区；内嵌确认卡与错误告警，不叠双系统弹窗）
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
        Surface(
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                deployBlockError?.let { errMsg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AirkeyIcons.Warning,
                                    contentDescription = null,
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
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
                        "默认以 7 档稳健传输 Windows 脚本（普通 GBK 打字仍维持 ${speedLevel} 档不变），预计约 1.5–2 分钟，请切到电脑空白 cmd 窗口并耐心等待传输完成；若传输失败，请手动将打字速度调节至 5 档后重试。"
                    } else {
                        "当前已手动设为 ${effectiveSpeed} 档，将按 ${effectiveSpeed} 档传输 Windows 脚本，请切到电脑空白 cmd 窗口并耐心等待传输完成（传输结束后恢复当前设置）。"
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Windows 脚本传输提示",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer
                            )
                            Text(
                                text = tipBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                confirmingWinStart = false
                            },
                            modifier = Modifier
                                .weight(0.75f)
                                .heightIn(min = 52.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text("取消", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                confirmingWinStart = false
                                deployBlockError = onStartDeploy()
                            },
                            modifier = Modifier
                                .weight(1.45f)
                                .heightIn(min = 52.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "知道了，3秒后开始",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopySource()
                            },
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 52.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "复制源码",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                deployBlockError = null
                                if (notConnected) {
                                    deployBlockError = "请先连接 ESP32-S3-Zero 开发板或手机直连蓝牙"
                                    onOpenConnection()
                                    return@Button
                                }
                                if (phoneHidIncompatible) {
                                    deployBlockError = "双向剪贴板助手需连接 ESP32-S3-Zero 开发板；手机直连蓝牙请改用「翻译钩子」脚本"
                                    return@Button
                                }
                                if (boardUsbNotMounted) {
                                    deployBlockError = "开发板 USB 尚未连接电脑，请插好数据线后再开始传输"
                                    return@Button
                                }
                                if (isWinCmd) {
                                    confirmingWinStart = true
                                } else {
                                    deployBlockError = onStartDeploy()
                                }
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 52.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "3秒后开始输出",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBackToWizard,
            shape = CircleShape,
            color = cs.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AirkeyIcons.ArrowBack,
                    contentDescription = "返回向导",
                    tint = cs.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "返回场景向导",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
            }
        }
    }

    OrionSheetHeader(
        title = "全部 4 份离线部署脚本",
        subtitle = "优先推荐双向剪贴板助手；纯键盘翻译钩子仅作兜底备用",
        icon = AirkeyIcons.Terminal,
        accent = ExpressiveAccents.Pink
    )

    val recommendedClipboardOptions = options.filter { it.id == "win" || it.id == "mac" }
    val fallbackHookOptions = options.filter { it.id == "win_hook" || it.id == "mac_hook" }
    val otherOptions = options.filterNot { it.id == "win" || it.id == "mac" || it.id == "win_hook" || it.id == "mac_hook" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (recommendedClipboardOptions.isNotEmpty()) {
            Text(
                text = "官方默认推荐 · 双向剪贴板助手（0.2s 秒贴 + 回传）",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = ExpressiveAccents.safeText(cs.isLightSurface),
                modifier = Modifier.padding(top = 2.dp)
            )
            recommendedClipboardOptions.forEach { opt ->
                OrionSelectableCard(
                    selected = false,
                    title = opt.title,
                    subtitle = opt.subtitle,
                    onClick = { onPickOption(opt) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (fallbackHookOptions.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "兜底备用 · 纯键盘翻译钩子（仅助手不可用时使用）",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = ExpressiveAccents.cautionText(cs.isLightSurface),
                modifier = Modifier.padding(top = 2.dp)
            )
            fallbackHookOptions.forEach { opt ->
                OrionSelectableCard(
                    selected = false,
                    title = "${opt.title}（兜底）",
                    subtitle = opt.subtitle,
                    onClick = { onPickOption(opt) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        otherOptions.forEach { opt ->
            OrionSelectableCard(
                selected = false,
                title = opt.title,
                subtitle = opt.subtitle,
                onClick = { onPickOption(opt) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
