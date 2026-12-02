package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.KeyboardTab
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.PatientBlock
import com.hidble.phonekeyboard.TypingEngine

/**
 * 临床信息块专属「放大沉浸编辑界面」。
 * 吃满屏幕与软键盘上方空间，内置块标题修改、一键粘贴（轻点/长按直发）、5 枚微键、常用语与单块发送。
 */
@Composable
fun ExpandedBlockEditorScreen(
    patientName: String,
    block: PatientBlock,
    unicodeMode: Int,
    macHexEnabled: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    onUpdateContent: (String) -> Unit,
    onRenameTitle: () -> Unit,
    onReadClipboard: () -> String,
    onCopyBlock: (String) -> Unit,
    onSendThisBlock: (String) -> Unit,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onClose: () -> Unit
) {
    var tfv by remember(block.id) {
        mutableStateOf(TextFieldValue(text = block.content, selection = TextRange(block.content.length)))
    }
    LaunchedEffect(block.content) {
        if (block.content != tfv.text) {
            tfv = TextFieldValue(text = block.content, selection = TextRange(block.content.length))
        }
    }

    ImmersiveTextEditorCore(
        title = block.title,
        subtitlePrefix = patientName,
        placeholder = "正在放大录入「${block.title}」…\n支持系统语音听写、粘贴与常用语一键插入，内容自动本地离线保存。",
        sendButtonLabel = "发送「${block.title}」到电脑",
        textValue = tfv,
        onTextValueChange = { next ->
            tfv = next
            onUpdateContent(next.text)
        },
        unicodeMode = unicodeMode,
        macHexEnabled = macHexEnabled,
        phrases = phrases,
        outputProgress = outputProgress,
        onRenameTitle = onRenameTitle,
        onReadClipboard = onReadClipboard,
        onCopyText = onCopyBlock,
        onSendText = onSendThisBlock,
        onSendQuickKey = onSendQuickKey,
        onSendQuickMod = onSendQuickMod,
        onLongPressPhrase = onLongPressPhrase,
        onAddPhrase = onAddPhrase,
        onTogglePause = onTogglePause,
        onEmergencyStop = onEmergencyStop,
        onClose = onClose
    )
}

/**
 * 极简模式专属「沉浸放大输入界面」。
 * 直接同步单框 TextFieldValue，满屏录入长病历/语音听写，可一键直发电脑或返回极简主界面。
 */
@Composable
fun MinimalImmersiveEditorScreen(
    textValue: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    unicodeMode: Int,
    macHexEnabled: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    onReadClipboard: () -> String,
    onCopyText: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onClose: () -> Unit
) {
    ImmersiveTextEditorCore(
        title = "沉浸输入",
        subtitlePrefix = "极简模式",
        placeholder = "在此全屏输入、语音听写或粘贴要键入电脑的文字…\n提示：长按上方「粘贴」可直接粘贴并发送。",
        sendButtonLabel = "发送到电脑",
        textValue = textValue,
        onTextValueChange = onTextChange,
        unicodeMode = unicodeMode,
        macHexEnabled = macHexEnabled,
        phrases = phrases,
        outputProgress = outputProgress,
        onRenameTitle = null,
        onReadClipboard = onReadClipboard,
        onCopyText = onCopyText,
        onSendText = onSendText,
        onSendQuickKey = onSendQuickKey,
        onSendQuickMod = onSendQuickMod,
        onLongPressPhrase = onLongPressPhrase,
        onAddPhrase = onAddPhrase,
        onTogglePause = onTogglePause,
        onEmergencyStop = onEmergencyStop,
        onClose = onClose
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ImmersiveTextEditorCore(
    title: String,
    subtitlePrefix: String,
    placeholder: String,
    sendButtonLabel: String,
    textValue: TextFieldValue,
    onTextValueChange: (TextFieldValue) -> Unit,
    unicodeMode: Int,
    macHexEnabled: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    onRenameTitle: (() -> Unit)?,
    onReadClipboard: () -> String,
    onCopyText: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val isMacShortcut = unicodeMode == TypingEngine.MODE_HEX && macHexEnabled

    fun insertAtCursor(snippet: String) {
        val src = textValue.text
        val start = textValue.selection.start.coerceIn(0, src.length)
        val end = textValue.selection.end.coerceIn(0, src.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val prefix = if (from > 0 && src[from - 1] != ' ' && src[from - 1] != '\n') " " else ""
        val suffix = if (to < src.length && src[to] != ' ' && src[to] != '\n') " " else ""
        val merged = src.substring(0, from) + prefix + snippet + suffix + src.substring(to)
        val cursor = from + prefix.length + snippet.length
        onTextValueChange(TextFieldValue(text = merged, selection = TextRange(cursor)))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. 顶部栏：返回 + 标题（块模式下点按可改名）+ 字数 + 完成
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClose()
                    },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(if (onRenameTitle != null) Modifier.clickable { onRenameTitle() } else Modifier)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (onRenameTitle != null) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "修改标题",
                                tint = cs.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = "$subtitlePrefix · ${textValue.text.length} 字",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClose()
                    },
                    shape = CircleShape,
                    color = cs.primaryContainer
                ) {
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // 2. 顶部快捷操作栏：粘贴（轻点/长按直发）+ 复制 + 清空
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.secondaryContainer)
                        .combinedClickable(
                            enabled = !outputProgress.active,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val clip = onReadClipboard()
                                if (clip.isNotBlank()) insertAtCursor(clip)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val clip = onReadClipboard()
                                if (clip.isNotBlank()) {
                                    onTextValueChange(TextFieldValue(clip, TextRange(clip.length)))
                                    onSendText(clip)
                                }
                            }
                        )
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ContentPaste, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("粘贴（长按直发）", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSecondaryContainer)
                }

                if (textValue.text.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopyText(textValue.text)
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("复制", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                    }
                }

                Spacer(Modifier.weight(1f))

                if (textValue.text.isNotEmpty() && !outputProgress.active) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTextValueChange(TextFieldValue(""))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = "清空", tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // 3. 大屏沉浸输入区（吃满剩余全部高度）
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(26.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    if (textValue.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    BasicTextField(
                        value = textValue,
                        onValueChange = onTextValueChange,
                        enabled = !outputProgress.active,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                        cursorBrush = SolidColor(cs.primary),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // 4. 快捷编辑微键条
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorMicroKey("回车", Icons.AutoMirrored.Rounded.KeyboardReturn, !outputProgress.active) {
                    onSendQuickKey("ENTER", "回车")
                }
                EditorMicroKey("退格", Icons.AutoMirrored.Rounded.Backspace, !outputProgress.active) {
                    onSendQuickKey("BACKSPACE", "退格")
                }
                EditorMicroKey("Tab", Icons.AutoMirrored.Rounded.KeyboardTab, !outputProgress.active) {
                    onSendQuickKey("TAB", "Tab")
                }
                EditorMicroKey(
                    if (isMacShortcut) "⌘Z 撤销" else "撤销",
                    Icons.AutoMirrored.Rounded.Undo,
                    !outputProgress.active
                ) {
                    onSendQuickMod(if (isMacShortcut) "GUI+z" else "CTRL+z", if (isMacShortcut) "⌘Z 撤销" else "Ctrl+Z 撤销")
                }
                EditorMicroKey(
                    if (isMacShortcut) "⌘A 全选" else "全选",
                    Icons.Rounded.SelectAll,
                    !outputProgress.active
                ) {
                    onSendQuickMod(if (isMacShortcut) "GUI+a" else "CTRL+a", if (isMacShortcut) "⌘A 全选" else "Ctrl+A 全选")
                }
            }

            // 5. 常用语胶囊条
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                phrases.forEachIndexed { idx, phrase ->
                    val label = if (phrase.length > 10) phrase.take(10) + "…" else phrase
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .combinedClickable(
                                enabled = !outputProgress.active,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    insertAtCursor(phrase)
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressPhrase(idx)
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.primaryContainer.copy(alpha = 0.65f))
                        .clickable(enabled = !outputProgress.active) { onAddPhrase() }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("常用语", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onPrimaryContainer)
                }
            }

            // 6. 底部发送按钮（发送中切为波浪进度条 + 暂停/急停）
            if (outputProgress.active) {
                ActiveSendingProgressCard(
                    outputProgress = outputProgress,
                    onTogglePause = onTogglePause,
                    onEmergencyStop = onEmergencyStop
                )
            } else {
                OrionActionButton(
                    text = sendButtonLabel,
                    icon = Icons.AutoMirrored.Rounded.Send,
                    enabled = textValue.text.isNotBlank(),
                    onClick = { onSendText(textValue.text) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EditorMicroKey(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = cs.primary, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
        }
    }
}
