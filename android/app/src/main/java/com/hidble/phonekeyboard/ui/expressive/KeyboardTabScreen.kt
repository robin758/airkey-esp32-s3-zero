package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.KeyboardTab
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.LiteConnectionMemory
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.TypingEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OutputProgressState(
    val active: Boolean = false,
    val paused: Boolean = false,
    val countdownSec: Int = 0,
    val sent: Int = 0,
    val total: Int = 0,
    val taskTitle: String = "正在输入到电脑",
    val unitLabel: String = "字",
    val deviceLabel: String = ""
)

enum class StatusTone { NORMAL, ACCENT, SUCCESS, WARN, DANGER }

data class StatusBannerState(
    val message: String,
    val tone: StatusTone = StatusTone.NORMAL
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun KeyboardTabScreen(
    textValue: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    remembered: LiteConnectionMemory.Device?,
    silentReconnecting: Boolean,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    unicodeMode: Int,
    speedLevel: Int,
    macHexEnabled: Boolean,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    statusBanner: StatusBannerState,
    aiConfigured: Boolean,
    aiPolishing: Boolean,
    aiError: String?,
    canUndoAiPolish: Boolean,
    latestClip: ReceivedClipboardItem?,
    totalClipCount: Int,
    clipError: String?,
    bottomPadding: PaddingValues,
    onOpenConnection: () -> Unit,
    onOpenQuickModeSheet: () -> Unit,
    onOpenFullscreenEditor: () -> Unit,
    onAiPolish: () -> Unit,
    onCancelAiPolish: () -> Unit,
    onUndoAiPolish: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onDismissAiError: () -> Unit,
    onPasteTap: () -> Unit,
    onPasteLongPress: () -> Unit,
    onClearInput: () -> Unit,
    onSendQuickKey: (String, String) -> Unit,
    onSendQuickMod: (String, String) -> Unit,
    onInsertPhrase: (String) -> Unit,
    onLongPressPhrase: (Int) -> Unit,
    onAddPhrase: () -> Unit,
    onSendPrimary: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onOpenInbox: () -> Unit,
    onCopyLatestClip: () -> Unit,
    onFillLatestClip: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val isMacShortcut = unicodeMode == TypingEngine.MODE_HEX && macHexEnabled

    val dualLink = resolveDualLinkDisplay(
        boardState = boardState,
        phoneHidState = phoneHidState,
        remembered = remembered,
        silentReconnecting = silentReconnecting,
        cs = cs
    )

    val modeShort = when (unicodeMode) {
        TypingEngine.MODE_GBK -> "GBK"
        TypingEngine.MODE_HEX -> if (macHexEnabled) "Mac十六" else "Win十六"
        TypingEngine.MODE_DECIMAL -> "十进制"
        else -> "Alt+X"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPadding.calculateBottomPadding() + 18.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 顶部双药丸栏：左侧双段双链路（手机↔硬件 ｜ 硬件↔电脑），右侧速切模式/速度胶囊
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DualLinkStatusPill(
                display = dualLink,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenConnection()
                },
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenQuickModeSheet()
                },
                shape = RoundedCornerShape(22.dp),
                color = cs.primaryContainer,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "快速切换模式与速度",
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$modeShort·${speedLevel}档",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onPrimaryContainer,
                        maxLines = 1
                    )
                }
            }
        }

        // 2. 核心输入工作卡（28dp 大圆角，Orion 柔和 Surface 层级）
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 卡片头：字数徽章 + 一键粘贴（轻点/长按直发）+ 清空
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "输入内容",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${textValue.text.length} 字",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    // 放大沉浸输入按钮
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenFullscreenEditor()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "沉浸放大输入",
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "放大",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    // 一键粘贴胶囊（单击粘贴，长按粘贴并立即发送）
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.secondaryContainer)
                            .combinedClickable(
                                enabled = !outputProgress.active,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPasteTap()
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPasteLongPress()
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "粘贴",
                            tint = cs.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "粘贴",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSecondaryContainer
                        )
                    }
                    if (textValue.text.isNotEmpty() && !outputProgress.active) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHighest)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClearInput()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "清空",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // AI 润色进度 / 错误 / 一键撤销还原条
                if (aiPolishing) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Indigo.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = ExpressiveAccents.Indigo
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "AI 正在润色输入内容…",
                                style = MaterialTheme.typography.labelMedium,
                                color = ExpressiveAccents.Indigo,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "取消",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.error,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onCancelAiPolish() }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else if (aiError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cs.errorContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(aiError, style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "关闭",
                                tint = cs.onErrorContainer,
                                modifier = Modifier.size(18.dp).clickable { onDismissAiError() }
                            )
                        }
                    }
                } else if (canUndoAiPolish) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ExpressiveAccents.Safe.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = ExpressiveAccents.Safe, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI 已润色，可核对后发送到电脑", style = MaterialTheme.typography.labelSmall, color = ExpressiveAccents.Safe, modifier = Modifier.weight(1f))
                            Text(
                                text = "撤销还原",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                                modifier = Modifier.clip(CircleShape).clickable { onUndoAiPolish() }.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // 大面积清爽文本输入区
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 168.dp, max = 260.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(cs.surfaceContainerLowest)
                        .padding(14.dp)
                ) {
                    if (textValue.text.isEmpty()) {
                        Text(
                            text = "在此输入或粘贴要键入电脑的文字…\n提示：支持点下方「AI 润色」整理，长按「粘贴」可直接发送",
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    BasicTextField(
                        value = textValue,
                        onValueChange = onTextChange,
                        enabled = !outputProgress.active && !aiPolishing,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                        cursorBrush = SolidColor(cs.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp)
                    )
                }

                // 快捷编辑微键条（回车 / 退格 / Tab / 撤销 / 全选）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickKeyChip(
                        label = "回车",
                        icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        enabled = !outputProgress.active
                    ) { onSendQuickKey("ENTER", "回车") }

                    QuickKeyChip(
                        label = "退格",
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        enabled = !outputProgress.active
                    ) { onSendQuickKey("BACKSPACE", "退格") }

                    QuickKeyChip(
                        label = "Tab",
                        icon = Icons.AutoMirrored.Rounded.KeyboardTab,
                        enabled = !outputProgress.active
                    ) { onSendQuickKey("TAB", "Tab") }

                    QuickKeyChip(
                        label = if (isMacShortcut) "⌘Z 撤销" else "撤销",
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        enabled = !outputProgress.active
                    ) {
                        onSendQuickMod(
                            if (isMacShortcut) "GUI+z" else "CTRL+z",
                            if (isMacShortcut) "⌘Z 撤销" else "Ctrl+Z 撤销"
                        )
                    }

                    QuickKeyChip(
                        label = if (isMacShortcut) "⌘A 全选" else "全选",
                        icon = Icons.Rounded.SelectAll,
                        enabled = !outputProgress.active
                    ) {
                        onSendQuickMod(
                            if (isMacShortcut) "GUI+a" else "CTRL+a",
                            if (isMacShortcut) "⌘A 全选" else "Ctrl+A 全选"
                        )
                    }
                }

                // 内联常用语胶囊条
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    phrases.forEachIndexed { idx, phrase ->
                        val preview = if (phrase.length > 10) phrase.take(10) + "…" else phrase
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHigh)
                                .combinedClickable(
                                    enabled = !outputProgress.active,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onInsertPhrase(phrase)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPressPhrase(idx)
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = preview,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurface
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer.copy(alpha = 0.65f))
                            .clickable(enabled = !outputProgress.active) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddPhrase()
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "新增常用语",
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "常用语",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // 3. 动态发送控制区（待机大主按钮 <-> 发送中 M3E 波浪进度条 + 暂停/红色急停）
        AnimatedContent(
            targetState = outputProgress.active,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "action_zone"
        ) { isSending ->
            if (!isSending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionActionButton(
                        text = when {
                            aiPolishing -> "润色中…"
                            !aiConfigured -> "配置 AI"
                            else -> "AI 润色"
                        },
                        icon = Icons.Rounded.AutoAwesome,
                        tonal = true,
                        enabled = !aiPolishing,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!aiConfigured) onOpenAiSettings() else onAiPolish()
                        },
                        modifier = Modifier.weight(0.78f)
                    )
                    OrionActionButton(
                        text = "发送到电脑",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        enabled = !aiPolishing,
                        onClick = onSendPrimary,
                        modifier = Modifier.weight(1.22f)
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val titleText = when {
                                outputProgress.countdownSec > 0 ->
                                    "请将电脑光标点入空白记事本… ${outputProgress.countdownSec}s"
                                outputProgress.paused ->
                                    "已暂停 · ${outputProgress.sent} / ${outputProgress.total} ${outputProgress.unitLabel}"
                                else ->
                                    "${outputProgress.taskTitle} · ${outputProgress.sent} / ${outputProgress.total} ${outputProgress.unitLabel}"
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            val pct = if (outputProgress.total > 0) {
                                (outputProgress.sent * 100) / outputProgress.total
                            } else 0
                            Text(
                                text = if (outputProgress.countdownSec > 0) "准备中" else "$pct%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary
                            )
                        }

                        if (outputProgress.countdownSec > 0) {
                            LinearWavyProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = cs.primary,
                                trackColor = cs.surfaceContainerHighest
                            )
                        } else {
                            val fraction = if (outputProgress.total > 0) {
                                (outputProgress.sent.toFloat() / outputProgress.total.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            LinearWavyProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (outputProgress.paused) ExpressiveAccents.Caution else cs.primary,
                                trackColor = cs.surfaceContainerHighest
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrionActionButton(
                                text = if (outputProgress.paused) "继续" else "暂停",
                                icon = if (outputProgress.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                tonal = true,
                                onClick = onTogglePause,
                                modifier = Modifier.weight(1f)
                            )
                            OrionActionButton(
                                text = "急停",
                                icon = Icons.Rounded.Stop,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onEmergencyStop()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.error,
                                    contentColor = cs.onError
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. 轻量状态提示条
        val statusColor = when (statusBanner.tone) {
            StatusTone.SUCCESS -> ExpressiveAccents.Safe
            StatusTone.WARN -> ExpressiveAccents.Caution
            StatusTone.DANGER -> cs.error
            StatusTone.ACCENT -> cs.primary
            StatusTone.NORMAL -> cs.onSurfaceVariant
        }
        Text(
            text = statusBanner.message,
            style = MaterialTheme.typography.bodySmall,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        // 5. 电脑剪贴板速览卡片（点击跳转收件箱 Tab）
        LatestClipboardMiniCard(
            boardState = boardState,
            receiveEnabled = receiveEnabled,
            autoCopyEnabled = autoCopyEnabled,
            latest = latestClip,
            totalCount = totalClipCount,
            errorText = clipError,
            onCardClick = onOpenInbox,
            onCopy = onCopyLatestClip,
            onFill = onFillLatestClip
        )
    }
}

@Composable
private fun QuickKeyChip(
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
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = cs.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = cs.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LatestClipboardMiniCard(
    boardState: BoardLinkSnapshot,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    latest: ReceivedClipboardItem?,
    totalCount: Int,
    errorText: String?,
    onCardClick: () -> Unit,
    onCopy: () -> Unit,
    onFill: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val (badgeText, badgeColor) = when {
        boardState.clipboardSubscribed -> (if (autoCopyEnabled) "自动复制" else "双向就绪") to ExpressiveAccents.Safe
        boardState.connected && !receiveEnabled -> "已关接收" to ExpressiveAccents.Caution
        boardState.connected -> "单向固件" to cs.onSurfaceVariant
        else -> (if (receiveEnabled) "待连接" else "已关闭") to cs.onSurfaceVariant
    }

    Surface(
        onClick = onCardClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrionTonalIcon(
                    icon = Icons.Rounded.ContentCopy,
                    accent = if (boardState.clipboardSubscribed) ExpressiveAccents.Teal else cs.primary,
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    val timeLabel = latest?.timestampMs?.takeIf { it > 0L }?.let {
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
                    }
                    Text(
                        text = if (timeLabel != null) "来自电脑 · $timeLabel" else "来自电脑剪贴板",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = errorText ?: if (latest != null) {
                            "${latest.text.length} 字 · 共 $totalCount 条历史"
                        } else {
                            "电脑按 Ctrl+Alt+C（Mac 按 Control+Option+C）即传至此"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (errorText != null) cs.error else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (latest != null) {
                Text(
                    text = latest.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceContainerLowest)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onCopy,
                        shape = CircleShape,
                        color = cs.primaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("复制", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onPrimaryContainer)
                        }
                    }
                    Surface(
                        onClick = onFill,
                        shape = CircleShape,
                        color = cs.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EditNote, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("填入输入", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}

fun shortenBoardLabel(raw: String?): String {
    if (raw.isNullOrBlank()) return "ESP32"
    val dash = raw.lastIndexOf('-')
    if (raw.contains("ESP32", ignoreCase = true) && dash in 1 until raw.length - 1) {
        return "ESP32-${raw.substring(dash + 1)}"
    }
    return raw
}
