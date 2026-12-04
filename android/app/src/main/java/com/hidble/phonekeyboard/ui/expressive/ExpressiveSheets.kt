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

data class OfflineScriptOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val assetPath: String,
    val targetFileName: String,
    val steps: List<String>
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
    macHexEnabled: Boolean,
    onSelectUnicodeMode: (Int) -> Unit,
    onChangeSpeed: (Int) -> Unit,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionSelectableCard(
                        selected = unicodeMode == TypingEngine.MODE_GBK,
                        title = "Windows GBK",
                        subtitle = "医院 HIS 首选",
                        onClick = { onSelectUnicodeMode(TypingEngine.MODE_GBK) },
                        modifier = Modifier.weight(1f)
                    )
                    OrionSelectableCard(
                        selected = unicodeMode == TypingEngine.MODE_HEX,
                        title = if (macHexEnabled) "macOS 十六进制" else "Win 十六进制",
                        subtitle = if (macHexEnabled) "Option+4位HEX" else "Alt+小键盘+",
                        onClick = { onSelectUnicodeMode(TypingEngine.MODE_HEX) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionSelectableCard(
                        selected = unicodeMode == TypingEngine.MODE_ALTX,
                        title = "Alt + X",
                        subtitle = "Word / 记事本",
                        onClick = { onSelectUnicodeMode(TypingEngine.MODE_ALTX) },
                        modifier = Modifier.weight(1f)
                    )
                    OrionSelectableCard(
                        selected = unicodeMode == TypingEngine.MODE_DECIMAL,
                        title = "Unicode 十进制",
                        subtitle = "RichEdit 备用",
                        onClick = { onSelectUnicodeMode(TypingEngine.MODE_DECIMAL) },
                        modifier = Modifier.weight(1f)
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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OfflineScriptDeploySheet(
    options: List<OfflineScriptOption>,
    speedLevel: Int,
    onStartDeploy: (OfflineScriptOption) -> Unit,
    onCopySource: (OfflineScriptOption) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIdx by remember { mutableIntStateOf(0) }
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
                subtitle = "100% 纯 ASCII 自校验引导脚本，防记事本乱码与丢字",
                icon = Icons.Rounded.Terminal,
                accent = ExpressiveAccents.Pink
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    options.forEachIndexed { index, opt ->
                        OrionSelectableCard(
                            selected = selectedIdx == index,
                            title = opt.title,
                            subtitle = opt.subtitle,
                            onClick = { selectedIdx = index },
                            modifier = Modifier.weight(1f)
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
                                    text = "目标文件：${current.targetFileName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = if (speedLevel < 7) "提示：当前 ${speedLevel} 档，建议调至 7–8 档释放更快" else "当前 ${speedLevel} 档，适合高速稳定释放",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (speedLevel < 7) ExpressiveAccents.Caution else ExpressiveAccents.Safe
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
