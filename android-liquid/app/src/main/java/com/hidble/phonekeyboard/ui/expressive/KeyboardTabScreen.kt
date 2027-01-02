package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.LiteConnectionMemory
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.ui.liquid.components.RegisterSharedTopBar
import com.hidble.phonekeyboard.ui.liquid.components.sharedTopBarInsetDp
import com.hidble.phonekeyboard.ui.liquid.foundation.AmbientThemeGlow
import com.hidble.phonekeyboard.ui.liquid.foundation.BindScrollInProgress
import com.hidble.phonekeyboard.ui.liquid.foundation.DeliveryEstimator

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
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
    instantPasteEnabled: Boolean = true,
    isMacHost: Boolean,
    showFirstUsePcGuide: Boolean = false,
    detectedHostOs: String? = null,
    phrases: List<String>,
    outputProgress: OutputProgressState,
    statusBanner: StatusBannerState,
    aiConfigured: Boolean,
    externalAiRelayTag: String? = null,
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
    onAiExternalRelay: () -> Unit = {},
    onCancelAiPolish: () -> Unit,
    onUndoAiPolish: () -> Unit,
    onOpenAiSettings: (sceneId: String?) -> Unit,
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
    onFillLatestClip: () -> Unit,
    onOpenPcGuide: () -> Unit = {},
    onDismissPcGuide: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val isMacShortcut = isMacHost
    val imeVisible = WindowInsets.isImeVisible
    val inputLocked = outputProgress.active || aiPolishing
    var toolsExpanded by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val atTop by remember { derivedStateOf { scrollState.value <= 8 } }
    BindScrollInProgress(scrollState.isScrollInProgress)
    val topInsetDp = sharedTopBarInsetDp(key = "tab_input_min", fallback = 72.dp)

    val pcPasteActive = boardState.connected && boardState.pcPasteReady && instantPasteEnabled
    val deliveryEstimate = remember(textValue.text.length, pcPasteActive, unicodeMode, speedLevel) {
        DeliveryEstimator.estimate(
            charCount = textValue.text.length,
            pcPasteActive = pcPasteActive,
            unicodeMode = unicodeMode,
            speedLevel = speedLevel
        )
    }
    val dualLink = resolveDualLinkDisplay(
        boardState = boardState,
        phoneHidState = phoneHidState,
        remembered = remembered,
        silentReconnecting = silentReconnecting,
        cs = cs
    )
    val ambientTint = when {
        statusBanner.tone == StatusTone.DANGER -> cs.error
        boardState.connected && boardState.usbMounted == false -> ExpressiveAccents.Caution
        boardState.connected && boardState.pcPasteReady && instantPasteEnabled -> ExpressiveAccents.Safe
        else -> cs.primary
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 顶部 360dp 氛围光晕（随滚动在绘制阶段平滑上移，零重组）
        AmbientThemeGlow(
            tint = ambientTint,
            modifier = Modifier.graphicsLayer {
                translationY = -scrollState.value.toFloat().coerceAtMost(size.height)
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(
                    bottom = if (imeVisible) 8.dp else bottomPadding.calculateBottomPadding() + 8.dp
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 中间自适应滚动区（0 内部 FBO，顶栏由根级共享兄弟层单次捕获绘制）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = topInsetDp,
                            bottom = 4.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showFirstUsePcGuide && !imeVisible) {
                        FirstUsePcGuideBanner(
                            detectedHostOs = detectedHostOs,
                            onOpenGuide = onOpenPcGuide,
                            onDismiss = onDismissPcGuide
                        )
                    }
            // 单层极简输入卡（去外卡套白框嵌套、去多色杂乱胶囊头）
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = if (imeVisible) {
                    BorderStroke(1.2.dp, cs.primary.copy(alpha = 0.42f))
                } else {
                    BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = if (cs.isLightSurface) 0.55f else 0.26f))
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 卡片头：字数 + 发送通道耗时预估（点按直达模式/调速） + 轻量规则链接 + 粘贴 + 放大/清空
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${textValue.text.length} 字",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        if (deliveryEstimate.badgeText.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            val estFg = if (deliveryEstimate.isInstantPaste) {
                                ExpressiveAccents.safeText(cs.isLightSurface)
                            } else {
                                cs.onSurfaceVariant
                            }
                            val estBg = if (deliveryEstimate.isInstantPaste) {
                                ExpressiveAccents.Safe.copy(alpha = 0.14f)
                            } else {
                                cs.surfaceContainerHigh
                            }
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(estBg)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenQuickModeSheet()
                                    }
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (deliveryEstimate.isInstantPaste) {
                                    Icon(
                                        imageVector = AirkeyIcons.Bolt,
                                        contentDescription = null,
                                        tint = estFg,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                }
                                Text(
                                    text = deliveryEstimate.badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = estFg,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "规则① ›",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenAiSettings("quick")
                                }
                                .padding(horizontal = 5.dp, vertical = 3.dp)
                        )
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHigh)
                                .combinedClickable(
                                    enabled = !inputLocked,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPasteTap()
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onPasteLongPress()
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.ContentPaste,
                                contentDescription = "粘贴",
                                tint = cs.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "粘贴",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = cs.onSurface
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !aiPolishing) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenFullscreenEditor()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.OpenInFull,
                                contentDescription = "沉浸放大输入",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (textValue.text.isNotEmpty() && !inputLocked) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onClearInput()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AirkeyIcons.Clear,
                                    contentDescription = "清空",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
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
                        AiInlineErrorBanner(
                            errorMessage = aiError,
                            onOpenSettings = { onOpenAiSettings("quick") },
                            onDismiss = onDismissAiError,
                            verticalPadding = 7.dp
                        )
                    } else if (canUndoAiPolish) {
                        val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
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
                                Icon(AirkeyIcons.AutoAwesome, null, tint = safeFg, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI 已润色，可核对后发送到电脑", style = MaterialTheme.typography.labelSmall, color = safeFg, modifier = Modifier.weight(1f))
                                Text(
                                    text = "撤销还原",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                    modifier = Modifier.clip(CircleShape).clickable { onUndoAiPolish() }.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // 宽敞文本输入区（直接平铺于单层卡片，消除卡套卡缩进）
                    val minInputHeight = if (imeVisible) 140.dp else 204.dp
                    val maxInputHeight = if (imeVisible) 248.dp else 330.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = minInputHeight, max = maxInputHeight)
                            .padding(vertical = 4.dp)
                    ) {
                        if (textValue.text.isEmpty()) {
                            Text(
                                text = "输入、语音听写或粘贴文字（长按粘贴直发）…",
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
                                .heightIn(min = minInputHeight - 8.dp)
                        )
                    }

                    // 高频 3 枚电脑微键（回车 / 退格 / 撤销）单行直达 + 展开更多微键与常用语
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickKeyChip("回车", AirkeyIcons.KeyboardReturn, !inputLocked) {
                            onSendQuickKey("ENTER", "回车")
                        }
                        QuickKeyChip("退格", AirkeyIcons.Backspace, !inputLocked) {
                            onSendQuickKey("BACKSPACE", "退格")
                        }
                        QuickKeyChip(if (isMacShortcut) "⌘Z" else "撤销", AirkeyIcons.Undo, !inputLocked) {
                            onSendQuickMod(
                                if (isMacShortcut) "GUI+z" else "CTRL+z",
                                if (isMacShortcut) "⌘Z 撤销" else "Ctrl+Z 撤销"
                            )
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                toolsExpanded = !toolsExpanded
                            },
                            shape = CircleShape,
                            color = if (toolsExpanded) cs.primaryContainer.copy(alpha = 0.78f) else cs.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (toolsExpanded) "收起" else "常用语${if (phrases.isNotEmpty()) "(${phrases.size})" else ""}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (toolsExpanded) cs.onPrimaryContainer else cs.onSurface
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = if (toolsExpanded) AirkeyIcons.ExpandLess else AirkeyIcons.ExpandMore,
                                    contentDescription = null,
                                    tint = if (toolsExpanded) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (statusBanner.tone != StatusTone.NORMAL && statusBanner.message.isNotBlank()) {
                        val toneColor = when (statusBanner.tone) {
                            StatusTone.SUCCESS -> ExpressiveAccents.safeText(cs.isLightSurface)
                            StatusTone.WARN -> ExpressiveAccents.cautionText(cs.isLightSurface)
                            StatusTone.DANGER -> cs.error
                            StatusTone.ACCENT -> cs.primary
                            StatusTone.NORMAL -> cs.onSurfaceVariant
                        }
                        Text(
                            text = statusBanner.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = toneColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AnimatedVisibility(visible = toolsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // 进阶微键 + 内联常用语胶囊条
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QuickKeyChip("Tab", AirkeyIcons.KeyboardTab, !inputLocked) {
                                    onSendQuickKey("TAB", "Tab")
                                }
                                QuickKeyChip(if (isMacShortcut) "⌘A 全选" else "全选", AirkeyIcons.SelectAll, !inputLocked) {
                                    onSendQuickMod(
                                        if (isMacShortcut) "GUI+a" else "CTRL+a",
                                        if (isMacShortcut) "⌘A 全选" else "Ctrl+A 全选"
                                    )
                                }
                                phrases.forEachIndexed { idx, phrase ->
                                    val preview = if (phrase.length > 10) phrase.take(10) + "…" else phrase
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(cs.surfaceContainerHigh)
                                            .combinedClickable(
                                                enabled = !inputLocked,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onInsertPhrase(phrase)
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onLongPressPhrase(idx)
                                                }
                                            )
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = preview,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurface
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.primaryContainer.copy(alpha = 0.65f))
                                        .clickable(enabled = !inputLocked) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onAddPhrase()
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AirkeyIcons.Add,
                                        contentDescription = "新增常用语",
                                        tint = cs.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "常用语",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

                    // 电脑剪贴板速览卡片（键盘收起时展示，弹起键盘自动隐藏给打字让路）
                    if (!imeVisible) {
                        SharedClipboardMiniCard(
                            boardState = boardState,
                            receiveEnabled = receiveEnabled,
                            autoCopyEnabled = autoCopyEnabled,
                            latest = latestClip,
                            totalCount = totalClipCount,
                            errorText = clipError,
                            secondaryActionLabel = "填入输入",
                            onCardClick = onOpenInbox,
                            onCopy = onCopyLatestClip,
                            onSecondaryAction = onFillLatestClip
                        )
                    }
                }

                // 1. 注册到根级单次捕获共享顶栏（复用 appBackdrop，0 额外 FBO）
                RegisterSharedTopBar(key = "tab_input_min", atTop = atTop) {
                    TopDualLinkBar(
                        dualLink = dualLink,
                        unicodeMode = unicodeMode,
                        speedLevel = speedLevel,
                        pcPasteActive = boardState.connected && boardState.pcPasteReady && instantPasteEnabled,
                        onOpenConnection = onOpenConnection,
                        onOpenQuickModeSheet = onOpenQuickModeSheet,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // 3. 底部固定发送控制栏（始终可见：弹键盘贴输入法上方，收键盘贴液态悬浮胶囊上方）
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AnimatedContent(
                    targetState = outputProgress.active,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "action_zone"
                ) { isSending ->
                    if (!isSending) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrionAiSplitActionButton(
                                primaryLabel = "AI 润色",
                                loadingLabel = "润色中…",
                                aiConfigured = aiConfigured,
                                externalAiRelayTag = externalAiRelayTag,
                                loading = aiPolishing,
                                enabled = !aiPolishing,
                                onPrimaryClick = {
                                    if (!aiConfigured) onOpenAiSettings("quick") else onAiPolish()
                                },
                                onOpenPicker = onAiExternalRelay,
                                modifier = Modifier.weight(0.96f)
                            )
                            OrionActionButton(
                                text = deliveryEstimate.primaryButtonLabel,
                                icon = if (deliveryEstimate.isInstantPaste) AirkeyIcons.Bolt else AirkeyIcons.Send,
                                enabled = !aiPolishing,
                                onClick = onSendPrimary,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                modifier = Modifier.weight(1.04f)
                            )
                        }
                    } else {
                        ActiveSendingProgressCard(
                            outputProgress = outputProgress,
                            onTogglePause = onTogglePause,
                            onEmergencyStop = onEmergencyStop
                        )
                    }
                }
            }
        }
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
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = cs.primary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = cs.onSurface
            )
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
