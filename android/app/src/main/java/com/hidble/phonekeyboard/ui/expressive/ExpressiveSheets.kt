package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

    OrionModalSheet(onDismiss = onDismiss) {
        OrionSheetHeader(
            title = "输入参数与速度",
            subtitle = if (pcPasteReady && instantPasteEnabled) {
                "双向瞬发已就绪 · 发送自动绕过键盘编码"
            } else {
                "即时同步至 ESP32-S3-Zero 并记忆"
            },
            icon = AirkeyIcons.Tune,
            accent = cs.primary
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val effectiveMode = TypingEngine.sanitizeMode(unicodeMode)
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
                    text = "已连接开发板固件偏旧暂不支持钩子翻译，请刷写最新固件或改用双向瞬发粘贴。",
                    containerColor = cs.errorContainer.copy(alpha = 0.72f),
                    contentColor = cs.onErrorContainer
                )
            }

            // 打字速度单层滑块卡片
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("打字速度", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Spacer(Modifier.weight(1f))
                        Surface(shape = CircleShape, color = cs.primaryContainer) {
                            Text(
                                text = formatSpeedBadge(speedLevel),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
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

            // 合并 3 项输入开关 + 电脑适配向导为一组 M3 分段单层列表
            val osLabel = when (pcHelperOs) {
                "MAC" -> "macOS"
                "WIN" -> "Windows"
                else -> "电脑"
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = segmentedCardShape(0, 3, outerCorner = 22.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = autoSwitchEncodingEnabled,
                                role = Role.Switch,
                                onValueChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAutoSwitchEncoding(it)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.LaptopMac,
                            contentDescription = null,
                            tint = if (detectedHostOs != null) ExpressiveAccents.safeText(cs.isLightSurface) else cs.primary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "按系统自动切换编码",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (detectedHostOs) {
                                    "MAC" -> "已识别 macOS · 助手在线走瞬发"
                                    "WIN" -> "已识别 Windows · 自动保底 GBK"
                                    else -> "连 Windows 自动保底 GBK 防乱码"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (detectedHostOs != null) ExpressiveAccents.safeText(cs.isLightSurface) else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = autoSwitchEncodingEnabled, onCheckedChange = null)
                    }
                }

                Surface(
                    shape = segmentedCardShape(1, 3, outerCorner = 22.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = instantPasteEnabled,
                                role = Role.Switch,
                                onValueChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleInstantPaste(it)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Bolt,
                            contentDescription = null,
                            tint = if (pcPasteReady) ExpressiveAccents.safeText(cs.isLightSurface) else cs.primary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "优先瞬发粘贴",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (pcPasteReady) {
                                    "$osLabel 助手在线，整段约 0.2 秒秒出"
                                } else {
                                    "未检测到助手，将自动走极速打字"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pcPasteReady) ExpressiveAccents.safeText(cs.isLightSurface) else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = instantPasteEnabled, onCheckedChange = null)
                    }
                }

                Surface(
                    shape = segmentedCardShape(2, 3, outerCorner = 22.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = singleLineSafeEnabled,
                                role = Role.Switch,
                                onValueChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSingleLineSafe(it)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.EditNote,
                            contentDescription = null,
                            tint = if (singleLineSafeEnabled) ExpressiveAccents.safeText(cs.isLightSurface) else cs.primary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "单行防回车跳转",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (singleLineSafeEnabled) {
                                    "已开启：发送前将换行转为空格"
                                } else {
                                    "搜框/聊天框防换行触发回车提交"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (singleLineSafeEnabled) ExpressiveAccents.safeText(cs.isLightSurface) else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = singleLineSafeEnabled, onCheckedChange = null)
                    }
                }

                Surface(
                    shape = segmentedCardShape(3, 3, outerCorner = 22.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenHookScript()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Settings,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "电脑输入适配向导",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Win 乱码排查、离线剪贴板助手与 Mac 适配",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = AirkeyIcons.KeyboardArrowRight,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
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

    OrionModalSheet(onDismiss = onDismiss) {
        OrionSheetHeader(
            title = "ESP32-S3-Zero 硬件诊断",
            subtitle = "来自固件实时 DEBUG 寄存器回报",
            icon = AirkeyIcons.BugReport,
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
                    icon = AirkeyIcons.ContentCopy,
                    onClick = onCopyReport,
                    modifier = Modifier.fillMaxWidth()
                )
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

    OrionModalSheet(onDismiss = onDismiss, scrollable = false) {
        OrionSheetHeader(
            title = "来自电脑剪贴板",
            subtitle = "${item.text.length} 字 · ${item.byteCount} 字节",
            icon = AirkeyIcons.ContentCopy,
            accent = ExpressiveAccents.Teal
        )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val displayChunks = remember(item.id) {
                    buildList {
                        val lines = item.text.split('\n')
                        val sb = StringBuilder()
                        for ((idx, line) in lines.withIndex()) {
                            if (line.length > 1500) {
                                if (sb.isNotEmpty()) {
                                    add(sb.toString())
                                    sb.setLength(0)
                                }
                                var pos = 0
                                while (pos < line.length) {
                                    val end = minOf(pos + 1500, line.length)
                                    add(line.substring(pos, end))
                                    pos = end
                                }
                            } else {
                                if (sb.isNotEmpty() && sb.length + line.length + 1 > 1500) {
                                    add(sb.toString())
                                    sb.setLength(0)
                                }
                                if (sb.isNotEmpty()) sb.append('\n')
                                sb.append(line)
                            }
                            if (idx == lines.lastIndex && sb.isNotEmpty()) {
                                add(sb.toString())
                                sb.setLength(0)
                            }
                        }
                        if (isEmpty()) add(item.text)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 320.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(displayChunks, key = { idx, _ -> idx }) { _, chunk ->
                            Text(
                                text = chunk,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionActionButton(
                        text = "复制",
                        icon = AirkeyIcons.ContentCopy,
                        onClick = onCopy,
                        modifier = Modifier.weight(1f)
                    )
                    OrionActionButton(
                        text = fillLabel,
                        icon = AirkeyIcons.EditNote,
                        tonal = true,
                        onClick = onFill,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = cs.error)
                    ) {
                        Icon(AirkeyIcons.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("删除这条记录")
                    }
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
    var value by remember(editingIndex, initialText) { mutableStateOf(initialText) }

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true) {
        OrionSheetHeader(
            title = if (editingIndex >= 0) "编辑常用语" else "新增常用语",
            subtitle = "单击胶囊快捷插入输入框，长按随时修改或删除",
            icon = AirkeyIcons.EditNote,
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
                            icon = AirkeyIcons.DeleteOutline,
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
                        icon = AirkeyIcons.Save,
                        enabled = value.trim().isNotEmpty(),
                        onClick = { onSave(value.trim()) },
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
    }
}

@Composable
fun ClearInboxConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = OrionConfirmDialog(
    title = "清空剪贴板收件箱",
    message = "确定清空全部已接收的电脑剪贴板历史记录？此操作不可撤销。",
    confirmLabel = "清空",
    dangerConfirm = true,
    onConfirm = onConfirm,
    onDismiss = onDismiss
)
