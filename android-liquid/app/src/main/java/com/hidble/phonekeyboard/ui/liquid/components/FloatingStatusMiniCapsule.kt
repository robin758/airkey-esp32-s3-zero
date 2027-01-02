package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.ActiveInboxBatch
import com.hidble.phonekeyboard.ClipboardReceiveProgress
import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import com.hidble.phonekeyboard.ui.expressive.ExpressiveAccents
import com.hidble.phonekeyboard.ui.expressive.LiteTabs
import com.hidble.phonekeyboard.ui.expressive.OutputProgressState
import com.hidble.phonekeyboard.ui.expressive.isLightSurface
import com.hidble.phonekeyboard.ui.liquid.foundation.AirkeyBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidGlassContainer

private val MiniCapsuleShape = RoundedCornerShape(percent = 50)

/**
 * 借鉴 SimpMusic-UI `FloatingGlassMiniPlayer` 的跨 Tab 全局悬浮液态迷你状态胶囊：
 * 严格位于 `appBackdrop` 外部作为根级兄弟节点，并与底栏共享同一份 [sharedLuminance]（0 额外像素回读）。
 * 优先级：
 * 1. 非输入页且正在向电脑输出文字：展示波浪进度 + 一键暂停/继续 + 一键急停，点击跳回输入页；
 * 2. 非收件箱页且正在接收电脑图片/剪贴板：展示实时波浪进度，点击跳回收件箱；
 * 3. 非收件箱页且开启了分包采集：展示当前分包与已收数量 + 快捷「下一位」，点击跳回收件箱。
 */
fun shouldShowFloatingStatusMiniCapsule(
    selectedTab: Int,
    outputProgress: OutputProgressState,
    rxProgress: ClipboardReceiveProgress?,
    activeBatch: ActiveInboxBatch?
): Boolean {
    if (outputProgress.active && selectedTab != LiteTabs.INPUT) return true
    if (rxProgress != null && rxProgress.totalWireBytes > 0 && selectedTab != LiteTabs.INBOX) return true
    if (activeBatch != null && selectedTab != LiteTabs.INBOX) return true
    return false
}

@Composable
fun FloatingStatusMiniCapsule(
    selectedTab: Int,
    outputProgress: OutputProgressState,
    rxProgress: ClipboardReceiveProgress?,
    activeBatch: ActiveInboxBatch?,
    backdrop: AirkeyBackdrop?,
    sharedLuminance: State<Float>?,
    onJumpToInput: () -> Unit,
    onJumpToInbox: () -> Unit,
    onTogglePauseOutput: () -> Unit,
    onEmergencyStopOutput: () -> Unit,
    onAdvanceBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = shouldShowFloatingStatusMiniCapsule(
        selectedTab = selectedTab,
        outputProgress = outputProgress,
        rxProgress = rxProgress,
        activeBatch = activeBatch
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val cs = MaterialTheme.colorScheme
        val haptic = LocalHapticFeedback.current

        when {
            outputProgress.active && selectedTab != LiteTabs.INPUT -> {
                val frac = if (outputProgress.total > 0) {
                    (outputProgress.sent.toFloat() / outputProgress.total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val subtitle = when {
                    outputProgress.countdownSec > 0 -> "${outputProgress.countdownSec} 秒后开始输出 · 点此查看"
                    outputProgress.paused -> "已暂停 · ${outputProgress.sent}/${outputProgress.total} ${outputProgress.unitLabel}"
                    else -> "${outputProgress.sent}/${outputProgress.total} ${outputProgress.unitLabel}"
                }
                LiquidGlassContainer(
                    backdrop = backdrop,
                    shape = MiniCapsuleShape,
                    pressedScale = 1.02f,
                    luminance = sharedLuminance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(58.dp)
                        .clip(MiniCapsuleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onJumpToInput()
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.Keyboard,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = outputProgress.taskTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (outputProgress.paused) {
                                        ExpressiveAccents.cautionText(cs.isLightSurface)
                                    } else {
                                        cs.primary
                                    },
                                    maxLines = 1
                                )
                            }
                            LiquidWavyProgressBar(
                                progress = if (outputProgress.countdownSec > 0) 0.15f else frac,
                                active = !outputProgress.paused && outputProgress.countdownSec == 0,
                                color = if (outputProgress.paused) ExpressiveAccents.Caution else cs.primary,
                                trackColor = cs.onSurface.copy(alpha = 0.14f),
                                modifier = Modifier.height(10.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHighest.copy(alpha = 0.78f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTogglePauseOutput()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (outputProgress.paused) AirkeyIcons.PlayArrow else AirkeyIcons.Pause,
                                contentDescription = if (outputProgress.paused) "继续发送" else "暂停发送",
                                tint = cs.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(cs.errorContainer.copy(alpha = 0.90f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onEmergencyStopOutput()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AirkeyIcons.Stop,
                                contentDescription = "紧急停止",
                                tint = cs.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            rxProgress != null && rxProgress.totalWireBytes > 0 && selectedTab != LiteTabs.INBOX -> {
                val frac = (rxProgress.receivedBytes.toFloat() / rxProgress.totalWireBytes.toFloat()).coerceIn(0f, 1f)
                val pct = (frac * 100f).toInt()
                val title = if (rxProgress.isImage) "正在接收电脑图片" else "正在接收电脑剪贴板"
                LiquidGlassContainer(
                    backdrop = backdrop,
                    shape = MiniCapsuleShape,
                    pressedScale = 1.02f,
                    luminance = sharedLuminance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(56.dp)
                        .clip(MiniCapsuleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onJumpToInbox()
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cs.secondaryContainer.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (rxProgress.isImage) AirkeyIcons.Image else AirkeyIcons.Inbox,
                                contentDescription = null,
                                tint = cs.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary
                                )
                            }
                            LiquidWavyProgressBar(
                                progress = frac,
                                active = true,
                                color = cs.primary,
                                trackColor = cs.onSurface.copy(alpha = 0.14f),
                                modifier = Modifier.height(10.dp)
                            )
                        }
                        Icon(
                            imageVector = AirkeyIcons.KeyboardArrowRight,
                            contentDescription = "打开收件箱",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            activeBatch != null && selectedTab != LiteTabs.INBOX -> {
                val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
                LiquidGlassContainer(
                    backdrop = backdrop,
                    shape = MiniCapsuleShape,
                    pressedScale = 1.02f,
                    luminance = sharedLuminance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(54.dp)
                        .clip(MiniCapsuleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onJumpToInbox()
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ExpressiveAccents.Safe)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "分包采集中 · ${activeBatch.label}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "已收 ${activeBatch.itemCount} 项（${activeBatch.imageCount} 图）· 点此查看收件箱",
                                style = MaterialTheme.typography.labelSmall,
                                color = safeFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAdvanceBatch()
                            },
                            shape = CircleShape,
                            color = cs.primaryContainer.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = "下一位",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
