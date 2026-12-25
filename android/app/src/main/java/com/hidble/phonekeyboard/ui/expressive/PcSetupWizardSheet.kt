package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
        "MAC" -> "Mac 需装 1 个零依赖脚本：可选免权限双向秒贴助手，或纯键盘翻译钩子（仅提示这一次）"
        "WIN" -> "可先 1 秒试打测试是否支持 GBK，若出问号或想用 0.2s 秒贴/回传，点此按需配置（仅提示这一次）"
        else -> "按当前电脑系统快速选择免脚本直打、双向秒贴助手或翻译钩子（仅提示这一次）"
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
    detectedHostOs: String?,
    initialOptionId: String? = null,
    gbkTesting: Boolean = false,
    onTestGbkSample: ((Boolean, String) -> Unit) -> Unit,
    onCancelGbkProbe: () -> Unit = {},
    onUseGbkDirectly: () -> Unit,
    onStartDeploy: (OfflineScriptOption) -> Unit,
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
    var pendingWinDeployConfirm by remember(activeDeployOptionId) { mutableStateOf<OfflineScriptOption?>(null) }
    var showAllScriptsMode by rememberSaveable(initialOptionId) { mutableStateOf(false) }
    var winOutcome by remember { mutableStateOf(WinGbkProbeOutcome.UNDECIDED) }
    var gbkProbeFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val hasBidirectionalFirmware = !boardState.connected || boardState.hasClipboardChar
    val activeDeployOption = activeDeployOptionId?.let { optionById[it] }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        BackHandler(enabled = activeDeployOption != null || showAllScriptsMode) {
            if (activeDeployOption != null) {
                activeDeployOptionId = null
            } else if (showAllScriptsMode) {
                showAllScriptsMode = false
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (activeDeployOption != null) {
                SingleScriptDeployView(
                    option = activeDeployOption,
                    speedLevel = speedLevel,
                    boardState = boardState,
                    onBackToWizard = {
                        activeDeployOptionId = null
                        showAllScriptsMode = false
                    },
                    onCopySource = { onCopySource(activeDeployOption) },
                    onStartDeploy = {
                        if (activeDeployOption.autoDeployMode == OfflineAutoDeployMode.WIN_CMD_DOWNLOADS) {
                            pendingWinDeployConfirm = activeDeployOption
                        } else {
                            onStartDeploy(activeDeployOption)
                        }
                    }
                )
            } else if (showAllScriptsMode) {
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
                            hasBidirectionalFirmware = hasBidirectionalFirmware,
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
                            hasBidirectionalFirmware = hasBidirectionalFirmware,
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

    pendingWinDeployConfirm?.let { targetOpt ->
        val effectiveSpeed = speedLevel.coerceIn(1, 7)
        val message = if (speedLevel >= 7) {
            "默认以 7 档稳健传输 Windows 脚本（普通 GBK 打字仍维持 ${speedLevel} 档不变），预计约 1.5–2 分钟，请切到电脑空白 cmd 窗口并耐心等待传输完成。\n\n若传输失败，请手动将打字速度调节至 5 档后重试。"
        } else {
            "当前已手动设为 ${effectiveSpeed} 档，将按 ${effectiveSpeed} 档传输 Windows 脚本，请切到电脑空白 cmd 窗口并耐心等待传输完成（传输结束后恢复当前设置）。"
        }
        OrionConfirmDialog(
            title = "Windows 脚本传输提示",
            message = message,
            confirmLabel = "知道了，3秒后开始",
            dismissLabel = "取消",
            onConfirm = {
                pendingWinDeployConfirm = null
                onStartDeploy(targetOpt)
            },
            onDismiss = { pendingWinDeployConfirm = null }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WindowsDecisionSection(
    winOutcome: WinGbkProbeOutcome,
    gbkTesting: Boolean,
    gbkProbeFeedback: Pair<Boolean, String>?,
    hasBidirectionalFirmware: Boolean,
    onRunGbkProbe: () -> Unit,
    onSelectOutcome: (WinGbkProbeOutcome) -> Unit,
    onUseGbkDirectly: () -> Unit,
    onChooseScript: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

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
                        title = "可选升级：Windows 双向剪贴板助手",
                        badge = if (hasBidirectionalFirmware) "0.2s 秒贴 + 回传" else "需双向固件",
                        badgeAccent = if (hasBidirectionalFirmware) ExpressiveAccents.Ocean else cs.onSurfaceVariant,
                        highlights = listOf(
                            "整段文字约 0.2 秒秒贴，比逐字敲更快、完全无视输入法",
                            "电脑任意窗口按 Ctrl+Alt+C 一键把文字传回手机",
                            "空白 cmd 免手敲自动落盘「下载」，免管理员权限"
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
                        text = "原因：该 Windows 开启了 Beta UTF-8 或非简中代码页，无法直接识别 GBK 机内码。按下方需求选装 1 个免安装脚本即可彻底解决：",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
            Text(
                text = "第 3 步 · 按需求二选一（均免管理员、空白 cmd 0 手敲落盘）",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.primary
            )
            ScriptRecommendationCard(
                title = "Windows 双向剪贴板助手",
                badge = if (hasBidirectionalFirmware) "推荐 · 最快最省事" else "需双向固件",
                badgeAccent = if (hasBidirectionalFirmware) ExpressiveAccents.Safe else cs.onSurfaceVariant,
                highlights = listOf(
                    "彻底绕过 GBK / UTF-8 编码与输入法，整段 0.2 秒秒贴",
                    "支持 Ctrl+Alt+C 一键把电脑剪贴板/选中文字回传到手机",
                    "适合双向固件（个人或经授权电脑），安装即双向互通"
                ),
                icon = AirkeyIcons.Bolt,
                iconAccent = ExpressiveAccents.Safe,
                recommended = hasBidirectionalFirmware,
                onClick = { onChooseScript("win") }
            )
            ScriptRecommendationCard(
                title = "Windows 纯键盘翻译钩子",
                badge = if (hasBidirectionalFirmware) "备选 · 不占剪贴板" else "推荐 · 纯键盘",
                badgeAccent = if (hasBidirectionalFirmware) ExpressiveAccents.Indigo else ExpressiveAccents.Safe,
                highlights = listOf(
                    "纯键盘模拟输入，不读写也不覆盖 Windows 剪贴板历史",
                    "无视 GBK / UTF-8 与中英文输入法，零快捷键误触",
                    "适合只需单向打字（或纯单向固件/蓝牙直连），部署后自动切钩子模式"
                ),
                icon = AirkeyIcons.Keyboard,
                iconAccent = ExpressiveAccents.Indigo,
                recommended = !hasBidirectionalFirmware,
                onClick = { onChooseScript("win_hook") }
            )
        }

        WinGbkProbeOutcome.UNDECIDED -> Unit
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MacDecisionSection(
    hasBidirectionalFirmware: Boolean,
    onChooseScript: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.tertiaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "macOS 无法免脚本直接输入中文，根据你的需求选装下方任意 1 个零依赖脚本即可（空白终端 0 手敲自动落盘「下载」）：",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }

    Text(
        text = "第 2 步 · 按需求选择最适合的 macOS 脚本",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = cs.primary
    )

    ScriptRecommendationCard(
        title = "macOS 双向剪贴板助手",
        badge = if (hasBidirectionalFirmware) "首选 · 免权限更省心" else "需双向固件",
        badgeAccent = if (hasBidirectionalFirmware) ExpressiveAccents.Safe else cs.onSurfaceVariant,
        highlights = listOf(
            "免「辅助功能」权限，双击即跑、无视中英文输入法",
            "手机发字 0.2 秒整段秒贴进当前光标",
            "自带全局热键 Control+Option+C 一键把 Mac 剪贴板回传手机"
        ),
        icon = AirkeyIcons.Bolt,
        iconAccent = ExpressiveAccents.Safe,
        recommended = hasBidirectionalFirmware,
        onClick = { onChooseScript("mac") }
    )

    ScriptRecommendationCard(
        title = "macOS 纯键盘翻译钩子",
        badge = if (hasBidirectionalFirmware) "备选 · 不占剪贴板" else "推荐 · 纯键盘",
        badgeAccent = if (hasBidirectionalFirmware) ExpressiveAccents.Indigo else ExpressiveAccents.Safe,
        highlights = listOf(
            "纯键盘打字，不覆盖 Mac 剪贴板历史，保持日常简体拼音直接输入",
            "兼容纯单向固件与手机蓝牙直连，无需切换「Unicode 十六进制输入法」",
            "注意：首次运行需给终端勾一次「系统设置 → 辅助功能」权限（部署后自动切钩子模式）"
        ),
        icon = AirkeyIcons.Keyboard,
        iconAccent = ExpressiveAccents.Indigo,
        recommended = !hasBidirectionalFirmware,
        onClick = { onChooseScript("mac_hook") }
    )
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
    onBackToWizard: () -> Unit,
    onCopySource: () -> Unit,
    onStartDeploy: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isHookOption = option.id == "win_hook" || option.id == "mac_hook"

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
        Surface(shape = CircleShape, color = cs.primaryContainer) {
            Text(
                text = if (isHookOption) "纯键盘翻译钩子" else "双向剪贴板助手",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = cs.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }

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
        if (!isHookOption && boardState.connected && boardState.pcPasteReady) {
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
                        tint = ExpressiveAccents.Safe,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "已检测到电脑双向剪贴板助手上线！现在就可以发字试试。",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ExpressiveAccents.Safe
                    )
                }
            }
        }

        if (isHookOption) {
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
                        text = "传输完成后，App 会自动帮你将中文输入模式切为「通用 · 钩子翻译」，无需再手动切换。",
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
                onClick = onStartDeploy,
                modifier = Modifier.weight(1.3f)
            )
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
        subtitle = "100% 纯 ASCII 自校验 · 点击任意项查看步骤并自动落盘",
        icon = AirkeyIcons.Terminal,
        accent = ExpressiveAccents.Pink
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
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
