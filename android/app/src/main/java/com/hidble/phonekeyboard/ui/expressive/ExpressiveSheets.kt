package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.TypingEngine
import kotlin.math.roundToInt

enum class OfflineAutoDeployMode {
    NONE,
    WIN_CMD_DOWNLOADS,
    MAC_TERMINAL_DOWNLOADS
}

data class OfflineScriptOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val assetPath: String,
    val targetFileName: String,
    val steps: List<String>,
    val autoDeployMode: OfflineAutoDeployMode = OfflineAutoDeployMode.NONE,
    val restoredFileName: String? = null
)

data class DebugReportState(
    val raw: String,
    val formattedText: String,
    val rows: List<Pair<String, String>>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickModeSpeedSheet(
    unicodeMode: Int,
    speedLevel: Int,
    autoSwitchEncodingEnabled: Boolean = true,
    detectedHostOs: String? = null,
    instantPasteEnabled: Boolean = true,
    singleLineSafeEnabled: Boolean = false,
    pcPasteReady: Boolean = false,
    pcHelperOs: String? = null,
    boardHookUnsupported: Boolean = false,
    onSelectUnicodeMode: (Int) -> Unit,
    onChangeSpeed: (Int) -> Unit,
    onToggleAutoSwitchEncoding: (Boolean) -> Unit = {},
    onToggleInstantPaste: (Boolean) -> Unit = {},
    onToggleSingleLineSafe: (Boolean) -> Unit = {},
    onOpenHookScript: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "快速切换输入参数",
                subtitle = "即时同步至 ESP32-S3-Zero 并写入 NVS 记忆",
                icon = Icons.Rounded.Tune,
                accent = cs.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val effectiveMode = TypingEngine.sanitizeMode(unicodeMode)
                if (pcPasteReady && instantPasteEnabled) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Safe.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "双向瞬发粘贴已就绪：发送时自动绕过键盘编码（下方仅用于纯键盘打字）",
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
                            text = "提示：已连接的开发板固件较旧暂不支持钩子翻译，请刷写最新固件或改用双向瞬发粘贴。",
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

                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("打字速度", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Spacer(Modifier.weight(1f))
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
                            steps = 8
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrionTonalIcon(
                            icon = Icons.Rounded.LaptopMac,
                            accent = if (detectedHostOs != null) ExpressiveAccents.Safe else ExpressiveAccents.Sky,
                            shape = MaterialShapes.Pill.toShape(),
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "按系统自动切换编码",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = when (detectedHostOs) {
                                    "MAC" -> "已识别 macOS · 自动切为通用 · 钩子翻译"
                                    "WIN" -> "已识别 Windows · 自动切为 Windows · GBK（十进制）"
                                    else -> "确认宿主机系统时自动切码，未确认时保持当前模式不误切"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (detectedHostOs != null) ExpressiveAccents.Safe else cs.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = autoSwitchEncodingEnabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoSwitchEncoding(it)
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrionTonalIcon(
                            icon = Icons.Rounded.Bolt,
                            accent = if (pcPasteReady) ExpressiveAccents.Safe else ExpressiveAccents.Orange,
                            shape = MaterialShapes.SoftBurst.toShape(),
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "优先瞬发粘贴",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            val osLabel = when (pcHelperOs) {
                                "MAC" -> "macOS"
                                "WIN" -> "Windows"
                                else -> "电脑"
                            }
                            Text(
                                text = if (pcPasteReady) {
                                    "$osLabel 助手在线，整段约 0.2 秒秒出"
                                } else {
                                    "未检测到电脑助手，将自动走极速打字"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pcPasteReady) ExpressiveAccents.Safe else cs.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = instantPasteEnabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleInstantPaste(it)
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrionTonalIcon(
                            icon = Icons.Rounded.EditNote,
                            accent = if (singleLineSafeEnabled) ExpressiveAccents.Safe else ExpressiveAccents.Sky,
                            shape = MaterialShapes.Pill.toShape(),
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "单行防回车跳转",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (singleLineSafeEnabled) {
                                    "已开启：发送前将换行转为空格，防 Edge 搜索框中途跳转"
                                } else {
                                    "往浏览器搜索框/聊天框输入时可开启，防止换行触发回车提交"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (singleLineSafeEnabled) ExpressiveAccents.Safe else cs.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = singleLineSafeEnabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSingleLineSafe(it)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OfflineScriptDeploySheet(
    options: List<OfflineScriptOption>,
    speedLevel: Int,
    initialOptionId: String? = null,
    onStartDeploy: (OfflineScriptOption) -> Unit,
    onCopySource: (OfflineScriptOption) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialIndex = remember(options, initialOptionId) {
        initialOptionId?.let { id -> options.indexOfFirst { it.id == id }.takeIf { it >= 0 } } ?: 0
    }
    var selectedIdx by remember(initialIndex) { mutableIntStateOf(initialIndex) }
    val current = options.getOrNull(selectedIdx) ?: return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "离线部署电脑脚本",
                subtitle = "100% 纯 ASCII 自校验 · 空白终端/cmd 免手敲自动落盘「下载」",
                icon = Icons.Rounded.Terminal,
                accent = ExpressiveAccents.Pink
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEachIndexed { index, opt ->
                        OrionSelectableCard(
                            selected = selectedIdx == index,
                            title = opt.title,
                            subtitle = opt.subtitle,
                            onClick = { selectedIdx = index },
                            modifier = Modifier.fillMaxWidth()
                        )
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
                                icon = Icons.Rounded.LaptopMac,
                                accent = cs.primary,
                                shape = MaterialShapes.Cookie6Sided.toShape(),
                                size = 34.dp,
                                iconSize = 17.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = when (current.autoDeployMode) {
                                        OfflineAutoDeployMode.WIN_CMD_DOWNLOADS ->
                                            "自动落盘：下载\\${current.restoredFileName ?: current.targetFileName}"
                                        OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS ->
                                            "自动落盘：~/Downloads/${current.restoredFileName ?: current.targetFileName}"
                                        OfflineAutoDeployMode.NONE ->
                                            "目标文件：${current.targetFileName}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = when (current.autoDeployMode) {
                                        OfflineAutoDeployMode.WIN_CMD_DOWNLOADS -> when {
                                            speedLevel >= 9 -> "提示：当前 ${speedLevel} 档，空白 cmd 自动写入建议调至 6–8 档防丢键"
                                            speedLevel < 5 -> "提示：当前 ${speedLevel} 档，调至 6–8 档释放更快"
                                            else -> "当前 ${speedLevel} 档，空白 cmd 免手敲，自动落盘「下载」并弹窗定位"
                                        }
                                        OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS -> when {
                                            speedLevel >= 9 -> "提示：当前 ${speedLevel} 档，空白终端自动写入建议调至 6–8 档防丢键"
                                            speedLevel < 5 -> "提示：当前 ${speedLevel} 档，调至 6–8 档释放更快"
                                            else -> "当前 ${speedLevel} 档，空白终端免手敲，自动落盘「下载」并弹出访达定位"
                                        }
                                        OfflineAutoDeployMode.NONE -> when {
                                            speedLevel >= 9 -> "提示：当前 ${speedLevel} 档，老旧电脑建议调至 6–8 档更稳"
                                            speedLevel < 5 -> "提示：当前 ${speedLevel} 档，调至 6–7 档释放更快"
                                            else -> "当前 ${speedLevel} 档，已开启极简包防卡顿节拍"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (speedLevel in 5..8) ExpressiveAccents.Safe else ExpressiveAccents.Caution
                                )
                            }
                        }
                        current.steps.forEachIndexed { idx, step ->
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
                        icon = Icons.Rounded.ContentCopy,
                        tonal = true,
                        onClick = { onCopySource(current) },
                        modifier = Modifier.weight(0.9f)
                    )
                    OrionActionButton(
                        text = "3秒后开始输出",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { onStartDeploy(current) },
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DebugDiagnosticsSheet(
    report: DebugReportState,
    onCopyReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "ESP32-S3-Zero 硬件诊断",
                subtitle = "来自固件实时 DEBUG 寄存器回报",
                icon = Icons.Rounded.BugReport,
                accent = ExpressiveAccents.Orange
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    report.rows.forEach { (k, v) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(cs.surfaceContainerHigh)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = v,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                        }
                    }
                }

                OrionActionButton(
                    text = "复制完整诊断报告",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = onCopyReport,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ClipboardDetailSheet(
    item: ReceivedClipboardItem,
    fillLabel: String = "填入输入",
    onCopy: () -> Unit,
    onFill: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = "来自电脑剪贴板",
                subtitle = "${item.text.length} 字 · ${item.byteCount} 字节",
                icon = Icons.Rounded.ContentCopy,
                accent = ExpressiveAccents.Teal
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 320.dp)
                ) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionActionButton(
                        text = "复制",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = onCopy,
                        modifier = Modifier.weight(1f)
                    )
                    OrionActionButton(
                        text = fillLabel,
                        icon = Icons.Rounded.EditNote,
                        tonal = true,
                        onClick = onFill,
                        modifier = Modifier.weight(1f)
                    )
                }
                OrionActionButton(
                    text = "删除这条记录",
                    icon = Icons.Rounded.DeleteOutline,
                    tonal = true,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = cs.errorContainer.copy(alpha = 0.7f),
                        contentColor = cs.onErrorContainer
                    ),
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhraseEditorSheet(
    editingIndex: Int,
    initialText: String,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var value by remember(editingIndex, initialText) { mutableStateOf(initialText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OrionSheetHeader(
                title = if (editingIndex >= 0) "编辑常用语" else "新增常用语",
                subtitle = "单击胶囊快捷插入输入框，长按随时修改或删除",
                icon = Icons.Rounded.EditNote,
                accent = cs.primary
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    placeholder = { Text("例如：一般情况可，无发热咳嗽，双肺呼吸音清") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onDelete != null) {
                        OrionActionButton(
                            text = "删除",
                            icon = Icons.Rounded.DeleteOutline,
                            tonal = true,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cs.errorContainer,
                                contentColor = cs.onErrorContainer
                            ),
                            onClick = onDelete,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OrionActionButton(
                        text = "保存常用语",
                        icon = Icons.Rounded.Save,
                        enabled = value.trim().isNotEmpty(),
                        onClick = { onSave(value.trim()) },
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@Composable
fun ClearInboxConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("清空剪贴板收件箱") },
        text = { Text("确定清空全部已接收的电脑剪贴板历史记录？此操作不可撤销。") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("清空", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
