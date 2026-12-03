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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.School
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.hidble.phonekeyboard.clinical.ClinicalTemplateCatalog
import com.hidble.phonekeyboard.clinical.DiseaseProfiles
import com.hidble.phonekeyboard.clinical.SectionKeys

/**
 * 临床信息块专属「放大沉浸编辑界面」。
 * 方案 A 核心交互：可折叠质控红线速查 + 「下一处待填」一键自动全选占位槽 + 按病种动态切换微短语胶囊 + 存为个人模板 + 单块直发 HIS。
 */
@Composable
fun ExpandedBlockEditorScreen(
    patientTitle: String,
    diseaseProfileId: String,
    block: PatientBlock,
    unicodeMode: Int,
    macHexEnabled: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    autoFocusFirstSlot: Boolean = false,
    onUpdateContent: (String) -> Unit,
    onRenameTitle: () -> Unit,
    onSaveAsTemplate: (String) -> Unit,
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
        val initialRange = if (autoFocusFirstSlot) {
            val first = ClinicalQualityGuard.findPlaceholderSlots(block.content).firstOrNull()
            if (first != null) TextRange(first.start, first.end) else TextRange(block.content.length)
        } else {
            TextRange(block.content.length)
        }
        mutableStateOf(TextFieldValue(text = block.content, selection = initialRange))
    }
    LaunchedEffect(block.content) {
        if (block.content != tfv.text) {
            tfv = TextFieldValue(text = block.content, selection = TextRange(block.content.length))
        }
    }

    val diseaseShort = remember(diseaseProfileId) { DiseaseProfiles.byId(diseaseProfileId).shortLabel }

    ImmersiveTextEditorCore(
        title = block.title,
        subtitlePrefix = "$patientTitle · $diseaseShort",
        placeholder = "正在放大录入「${block.title}」…\n支持点「下一处待填」语音覆盖占位槽，内容自动本地离线保存。",
        sendButtonLabel = "发送「${block.title}」到电脑",
        textValue = tfv,
        onTextValueChange = { next ->
            tfv = next
            onUpdateContent(next.text)
        },
        unicodeMode = unicodeMode,
        macHexEnabled = macHexEnabled,
        phrases = phrases,
        diseaseProfileId = diseaseProfileId,
        sectionKey = block.sectionKey,
        docTypeId = block.docTypeId,
        sendableToHis = block.stage.sendableToHis,
        outputProgress = outputProgress,
        onRenameTitle = onRenameTitle,
        onSaveAsTemplate = onSaveAsTemplate,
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
        unicodeMode = unicodeMode,
        macHexEnabled = macHexEnabled,
        phrases = phrases,
        diseaseProfileId = null,
        sectionKey = SectionKeys.FREE,
        docTypeId = "",
        sendableToHis = true,
        outputProgress = outputProgress,
        onRenameTitle = null,
        onSaveAsTemplate = null,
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
    diseaseProfileId: String?,
    sectionKey: String,
    docTypeId: String,
    sendableToHis: Boolean,
    outputProgress: OutputProgressState,
    onRenameTitle: (() -> Unit)?,
    onSaveAsTemplate: ((String) -> Unit)?,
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

    val qcChecklist = remember(sectionKey, docTypeId) {
        ClinicalQualityGuard.checklistFor(sectionKey, docTypeId)
    }
    var qcExpanded by remember(sectionKey, docTypeId) { mutableStateOf(false) }

    val clinicalQuickChips = remember(diseaseProfileId, sectionKey) {
        if (diseaseProfileId != null) ClinicalTemplateCatalog.quickChipsFor(diseaseProfileId, sectionKey)
        else emptyList()
    }
    // 0 = 病种快捷项（如有），1 = 常用语
    var chipSourceTab by remember(diseaseProfileId, sectionKey) {
        mutableIntStateOf(if (clinicalQuickChips.isNotEmpty()) 0 else 1)
    }

    val slots = remember(textValue.text) {
        ClinicalQualityGuard.findPlaceholderSlots(textValue.text)
    }

    fun jumpToNextSlot() {
        if (slots.isEmpty()) return
        val curEnd = maxOf(textValue.selection.start, textValue.selection.end)
        val next = slots.firstOrNull { it.start >= curEnd } ?: slots.first()
        onTextValueChange(
            textValue.copy(selection = TextRange(next.start, next.end))
        )
    }

    fun insertAtCursor(snippet: String) {
        val src = textValue.text
        val start = textValue.selection.start.coerceIn(0, src.length)
        val end = textValue.selection.end.coerceIn(0, src.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val replacingSelection = to > from
        val prefix = if (!replacingSelection && from > 0 && src[from - 1] != ' ' && src[from - 1] != '\n' && src[from - 1] != '，' && src[from - 1] != '；') "，" else ""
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

            // 1.5 可折叠临床质控红线速查条（按分块语义定向呈现）
            if (qcChecklist != null) {
                val isCriticalChecklist = sectionKey == SectionKeys.DX_BASIS || sectionKey == SectionKeys.ROUND_ANALYSIS
                val stripBg = if (isCriticalChecklist) cs.errorContainer.copy(alpha = 0.45f) else cs.secondaryContainer.copy(alpha = 0.55f)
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
                                text = if (qcExpanded) "收起" else "展开避坑点",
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

            // 2. 顶部快捷操作栏：下一处待填(N) + 粘贴(轻点/长按直发) + 复制 + 存模板 + 清空
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (slots.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ExpressiveAccents.Caution.copy(alpha = 0.22f))
                            .clickable(enabled = !outputProgress.active) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                jumpToNextSlot()
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "定位下一处待填",
                            tint = ExpressiveAccents.Caution,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "下一处待填 (${slots.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ExpressiveAccents.Caution
                        )
                    }
                } else if (diseaseProfileId != null && textValue.text.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ExpressiveAccents.Safe.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = ExpressiveAccents.Safe, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("无待填槽", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = ExpressiveAccents.Safe)
                    }
                }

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
                                if (!sendableToHis) return@combinedClickable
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

                if (onSaveAsTemplate != null && textValue.text.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSaveAsTemplate(textValue.text)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, null, tint = ExpressiveAccents.Purple, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("存模板", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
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

            // 4. 快捷编辑微键条（复盘块不需发电脑键盘控制键）
            if (sendableToHis) {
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
            }

            // 5. 动态快捷短语条（病种临床阴阳性/查体胶囊 <-> 个人常用语）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (clinicalQuickChips.isNotEmpty()) {
                    Surface(
                        onClick = { chipSourceTab = if (chipSourceTab == 0) 1 else 0 },
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = if (chipSourceTab == 0) "病种短语 ⇄" else "常用语 ⇄",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                if (chipSourceTab == 0 && clinicalQuickChips.isNotEmpty()) {
                    clinicalQuickChips.forEach { snippet ->
                        val preview = if (snippet.length > 14) snippet.take(14) + "…" else snippet
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.secondaryContainer.copy(alpha = 0.7f))
                                .clickable(enabled = !outputProgress.active) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    insertAtCursor(snippet)
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(preview, style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer)
                        }
                    }
                } else {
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
            }

            // 6. 底部发送按钮（学习复盘块严禁发入电脑 HIS）
            if (!sendableToHis) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ExpressiveAccents.Indigo.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.School, null, tint = ExpressiveAccents.Indigo, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "临床复盘块仅保存于本机并导出 Obsidian .md，不会发送到电脑 HIS",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpressiveAccents.Indigo
                        )
                    }
                }
            } else if (outputProgress.active) {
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
