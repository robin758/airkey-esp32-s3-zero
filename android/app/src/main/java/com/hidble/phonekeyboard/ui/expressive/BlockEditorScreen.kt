package com.hidble.phonekeyboard.ui.expressive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shield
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
import com.hidble.phonekeyboard.clinical.ClinicalQualityGuard
import com.hidble.phonekeyboard.clinical.SectionKeys

/**
 * 临床信息块「上下分框沉浸编辑界面」：
 *  - 顶部保留可折叠「质控要点」提醒条；
 *  - 上框：可折叠「参考模板提示」（只读提示，不干扰语音输入，需要时支持一键填入正文）；
 *  - 下框：独立空白正文框，医生可对着上方模板直接语音输入，后续也天然适配 AI 润色回填后再一键发给电脑 HIS。
 */
@Composable
fun ExpandedBlockEditorScreen(
    patientTitle: String,
    deptDiseaseLabel: String,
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
        subtitlePrefix = "$patientTitle · $deptDiseaseLabel",
        placeholder = if (block.templateHint.isNotBlank()) {
            "对照上方模板提示，在此语音输入或打字录入「${block.title}」正文…\n（发送时仅发送此框正文，上方提示不会发给电脑）"
        } else {
            "在此语音输入或打字录入「${block.title}」内容…\n支持点上方「粘贴」，内容自动本机离线保存。"
        },
        sendButtonLabel = "发送「${block.title}」到电脑",
        textValue = tfv,
        onTextValueChange = { next ->
            tfv = next
            onUpdateContent(next.text)
        },
        templateHint = block.templateHint,
        sectionKey = block.sectionKey,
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
 * 极简模式专属「沉浸放大输入界面」（保持零干扰轻量体验）。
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
        templateHint = "",
        sectionKey = SectionKeys.FREE,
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
    templateHint: String,
    sectionKey: String,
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

    val qcChecklist = remember(sectionKey) {
        ClinicalQualityGuard.checklistFor(sectionKey)
    }
    var qcExpanded by remember(sectionKey) { mutableStateOf(false) }

    // 有参考模板时：正文为空默认展开参考框方便对照语音录入；已有正文默认收起把空间留给正文编辑
    var hintExpanded by remember(title, templateHint) {
        mutableStateOf(templateHint.isNotBlank() && textValue.text.isBlank())
    }

    fun insertAtCursor(snippet: String) {
        val src = textValue.text
        val start = textValue.selection.start.coerceIn(0, src.length)
        val end = textValue.selection.end.coerceIn(0, src.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val replacingSelection = to > from
        val prefix = if (!replacingSelection && from > 0 && src[from - 1] != ' ' && src[from - 1] != '\n') "\n" else ""
        val merged = src.substring(0, from) + prefix + snippet + src.substring(to)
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
            verticalArrangement = Arrangement.spacedBy(9.dp)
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
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

            // 1.5 可折叠质控要点提醒条（保留作为避坑速查，不做强拦截）
            if (qcChecklist != null) {
                val isCriticalChecklist = sectionKey == SectionKeys.DX_BASIS || sectionKey == SectionKeys.ROUND_ANALYSIS
                val stripBg = if (isCriticalChecklist) cs.errorContainer.copy(alpha = 0.45f) else cs.secondaryContainer.copy(alpha = 0.52f)
                val stripAccent = if (isCriticalChecklist) cs.error else cs.primary
                Surface(
                    onClick = { qcExpanded = !qcExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = stripBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = stripAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = qcChecklist.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = stripAccent,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (qcExpanded) "收起" else "展开",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (qcExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        AnimatedVisibility(visible = qcExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                qcChecklist.items.forEachIndexed { i, tip ->
                                    Text(
                                        text = "${i + 1}. $tip",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. 上框：可折叠「参考模板提示」卡（对照语音录入，支持需要时一键填入正文）
            if (templateHint.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { hintExpanded = !hintExpanded },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "模板参考提示",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer.copy(alpha = 0.85f))
                                    .clickable(enabled = !outputProgress.active) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        insertAtCursor(templateHint)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPasteGo,
                                    contentDescription = "填入正文",
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "填入正文",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (hintExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (hintExpanded) "收起提示" else "展开提示",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = hintExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 155.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.surfaceContainerLow)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = templateHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. 轻量工具行：粘贴(轻点/长按直发) + 复制 + 清空
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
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
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ContentPaste, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "粘贴",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSecondaryContainer
                    )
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
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("复制", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                    }
                }

                if (textValue.text.isNotEmpty() && !outputProgress.active) {
                    Box(
                        modifier = Modifier
                            .size(31.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTextValueChange(TextFieldValue(""))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = "清空", tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    }
                }
            }

            // 4. 下框：独立空白正文录入框（供语音输入 / 打字，未来可直接接入 AI 润色回填）
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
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

            // 5. 快捷编辑微键条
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

            // 6. 个人常用语胶囊条（清爽不杂乱）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                                    val src = textValue.text
                                    val s = textValue.selection.start.coerceIn(0, src.length)
                                    val e = textValue.selection.end.coerceIn(0, src.length)
                                    val from = minOf(s, e)
                                    val to = maxOf(s, e)
                                    val merged = src.substring(0, from) + phrase + src.substring(to)
                                    onTextValueChange(TextFieldValue(merged, TextRange(from + phrase.length)))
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

            // 7. 底部直接发送按钮（仅发下方正文框，无多余拦截弹窗）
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
