package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.LiteConnectionMemory
import com.hidble.phonekeyboard.PatientBlock
import com.hidble.phonekeyboard.PatientRecord
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.TypingEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val blockPaletteAccents = listOf(
    ExpressiveAccents.Ocean,
    ExpressiveAccents.Teal,
    ExpressiveAccents.Indigo,
    ExpressiveAccents.Green,
    ExpressiveAccents.Orange,
    ExpressiveAccents.Purple
)

/**
 * 临床自由分块录入主工作台（极简模式关闭时显示在 Tab 0「输入」）。
 * 围绕当前患者展示一个个可自由增删、改名、单块放大编辑、单块发送与整份带标题发送的信息块。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlockWorkspaceScreen(
    patient: PatientRecord,
    patientCount: Int,
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    remembered: LiteConnectionMemory.Device?,
    silentReconnecting: Boolean,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    unicodeMode: Int,
    speedLevel: Int,
    macHexEnabled: Boolean,
    outputProgress: OutputProgressState,
    statusBanner: StatusBannerState,
    latestClip: ReceivedClipboardItem?,
    totalClipCount: Int,
    clipError: String?,
    bottomPadding: PaddingValues,
    onOpenConnection: () -> Unit,
    onOpenQuickModeSheet: () -> Unit,
    onOpenPatientSwitcher: () -> Unit,
    onOpenAddBlock: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onRenameBlock: (PatientBlock) -> Unit,
    onPasteToBlock: (PatientBlock) -> Unit,
    onSendSingleBlock: (PatientBlock) -> Unit,
    onMoveBlock: (PatientBlock, Int) -> Unit,
    onDeleteBlock: (PatientBlock) -> Unit,
    onSendAllBlocks: () -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onOpenInbox: () -> Unit,
    onCopyLatestClip: () -> Unit,
    onImportLatestClipAsBlock: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    val (bleLabel, bleDotColor, usbLabel, usbDotColor) = resolveBlockDualLink(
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 顶部双药丸栏：左双链路状态，右模式/速率速切
        item(key = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DualLinkStatusPill(
                    bleLabel = bleLabel,
                    bleDotColor = bleDotColor,
                    usbLabel = usbLabel,
                    usbDotColor = usbDotColor,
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
                    shape = CircleShape,
                    color = cs.primaryContainer,
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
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
        }

        // 2. 当前患者切换条 + 快速「+ 添加块」
        item(key = "patient_bar") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenPatientSwitcher()
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeChar = patient.name.trim().lastOrNull()?.toString() ?: "患"
                        val (bg, fg) = expressiveTonalPair(cs.primary)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(bg, MaterialShapes.Cookie6Sided.toShape()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = badgeChar,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = fg
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = patient.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "切换患者",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            val notePart = if (patient.note.isNotBlank()) "${patient.note} · " else ""
                            Text(
                                text = "$notePart${patient.blocks.size} 块 · ${patient.totalChars} 字 · 共 $patientCount 位患者",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAddBlock()
                        },
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "添加信息块",
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "添加块",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 3. 发送中全局波浪进度卡片（正在发单块 / 整份 / 离线脚本时置顶显示）
        if (outputProgress.active) {
            item(key = "active_progress") {
                ActiveSendingProgressCard(
                    outputProgress = outputProgress,
                    onTogglePause = onTogglePause,
                    onEmergencyStop = onEmergencyStop
                )
            }
        }

        // 4. 自由信息块列表（每块独立标题 + 预览 + 放大编辑 + 单块发送）
        if (patient.blocks.isEmpty()) {
            item(key = "empty_blocks") {
                Surface(
                    onClick = onOpenAddBlock,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrionTonalIcon(
                            icon = Icons.Rounded.Add,
                            accent = cs.primary,
                            shape = MaterialShapes.Cookie9Sided.toShape(),
                            size = 56.dp,
                            iconSize = 26.dp
                        )
                        Text("还没有信息块", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "点击添加第一块（如现病史、既往史、体格检查、检验报告等）",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(patient.blocks, key = { _, b -> b.id }) { index, block ->
                val accent = blockPaletteAccents[index % blockPaletteAccents.size]
                PatientBlockCard(
                    block = block,
                    index = index,
                    totalCount = patient.blocks.size,
                    accent = accent,
                    sendingBusy = outputProgress.active,
                    onExpand = { onExpandBlock(block) },
                    onRename = { onRenameBlock(block) },
                    onPaste = { onPasteToBlock(block) },
                    onSendSingle = { onSendSingleBlock(block) },
                    onMoveUp = { onMoveBlock(block, -1) },
                    onMoveDown = { onMoveBlock(block, 1) },
                    onDelete = { onDeleteBlock(block) }
                )
            }
        }

        // 5. 底部整份发送按钮（带块标题顺序发送） + 状态提示
        item(key = "send_all_area") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimatedContent(
                    targetState = outputProgress.active,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "send_all_switch"
                ) { busy ->
                    if (!busy) {
                        val filledBlocks = patient.nonEmptyBlockCount
                        val label = when {
                            filledBlocks <= 1 -> "发送到电脑"
                            else -> "发送全部 $filledBlocks 块到电脑（带标题）"
                        }
                        OrionActionButton(
                            text = label,
                            icon = Icons.AutoMirrored.Rounded.Send,
                            onClick = onSendAllBlocks,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Spacer(Modifier.height(0.dp))
                    }
                }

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
            }
        }

        // 6. 电脑剪贴板速览卡（点「新建块导入」直接自动在当前患者新建一块！）
        item(key = "latest_clip") {
            BlockWorkspaceClipMiniCard(
                boardState = boardState,
                receiveEnabled = receiveEnabled,
                autoCopyEnabled = autoCopyEnabled,
                latest = latestClip,
                totalCount = totalClipCount,
                errorText = clipError,
                onCardClick = onOpenInbox,
                onCopy = onCopyLatestClip,
                onImportAsBlock = onImportLatestClipAsBlock
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PatientBlockCard(
    block: PatientBlock,
    index: Int,
    totalCount: Int,
    accent: Color,
    sendingBusy: Boolean,
    onExpand: () -> Unit,
    onRename: () -> Unit,
    onPaste: () -> Unit,
    onSendSingle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = expressiveTonalPair(accent)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 块标题头：序号标 + 自定义标题 + 字数 + 放大按钮 + 单块发送按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(badgeBg, MaterialShapes.Cookie6Sided.toShape()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onRename() }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${block.content.length} 字",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }

                // 放大沉浸录入按钮
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExpand()
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "放大录入",
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                // 单块直接发送按钮（适合 HIS 分栏输入框）
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSendSingle()
                    },
                    enabled = !sendingBusy && block.content.isNotBlank(),
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                        disabledContainerColor = cs.surfaceContainerHighest,
                        disabledContentColor = cs.onSurfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "发送此块到电脑",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // 内容预览区（点击任意处即刻弹出大屏放大录入界面）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(cs.surfaceContainerLowest)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExpand()
                    }
                    .padding(horizontal = 13.dp, vertical = 11.dp)
            ) {
                if (block.content.isBlank()) {
                    Text(
                        text = "点击放大录入「${block.title}」内容…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                } else {
                    Text(
                        text = block.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 轻量底部操作条：粘贴 / 改标题 / 调序 / 删除
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BlockTinyAction(Icons.Rounded.ContentPaste, "粘贴", enabled = !sendingBusy, onClick = onPaste)
                BlockTinyAction(Icons.Rounded.Edit, "改名", enabled = !sendingBusy, onClick = onRename)
                Spacer(Modifier.weight(1f))
                if (index > 0) {
                    BlockIconTiny(Icons.Rounded.ArrowUpward, "上移", onClick = onMoveUp)
                }
                if (index < totalCount - 1) {
                    BlockIconTiny(Icons.Rounded.ArrowDownward, "下移", onClick = onMoveDown)
                }
                BlockIconTiny(Icons.Rounded.DeleteOutline, "删除块", tint = cs.error.copy(alpha = 0.8f), onClick = onDelete)
            }
        }
    }
}

@Composable
private fun BlockTinyAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = cs.primary, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
    }
}

@Composable
private fun BlockIconTiny(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(15.dp))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActiveSendingProgressCard(
    outputProgress: OutputProgressState,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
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
                val pct = if (outputProgress.total > 0) (outputProgress.sent * 100) / outputProgress.total else 0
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BlockWorkspaceClipMiniCard(
    boardState: BoardLinkSnapshot,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    latest: ReceivedClipboardItem?,
    totalCount: Int,
    errorText: String?,
    onCardClick: () -> Unit,
    onCopy: () -> Unit,
    onImportAsBlock: () -> Unit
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
                .padding(15.dp),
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
                Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.14f)) {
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
                        onClick = onImportAsBlock,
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
                            Text("存为新块", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}

private data class BlockQuadLink(
    val bleLabel: String,
    val bleDot: Color,
    val usbLabel: String?,
    val usbDot: Color?
)

private fun resolveBlockDualLink(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    remembered: LiteConnectionMemory.Device?,
    silentReconnecting: Boolean,
    cs: androidx.compose.material3.ColorScheme
): BlockQuadLink = when {
    boardState.connected -> {
        val name = shortenBoardLabel(boardState.deviceName)
        when (boardState.usbMounted) {
            true -> BlockQuadLink(
                bleLabel = name,
                bleDot = ExpressiveAccents.Safe,
                usbLabel = if (boardState.clipboardSubscribed) "USB·双向" else "USB·单向",
                usbDot = ExpressiveAccents.Safe
            )
            false -> BlockQuadLink(
                bleLabel = name,
                bleDot = ExpressiveAccents.Safe,
                usbLabel = "未插电脑",
                usbDot = ExpressiveAccents.Caution
            )
            null -> BlockQuadLink(
                bleLabel = name,
                bleDot = ExpressiveAccents.Safe,
                usbLabel = if (boardState.clipboardSubscribed) "双向" else "单向",
                usbDot = if (boardState.clipboardSubscribed) ExpressiveAccents.Safe else cs.onSurfaceVariant
            )
        }
    }
    phoneHidState.connected -> BlockQuadLink("${phoneHidState.deviceName ?: "电脑"} · 直连", ExpressiveAccents.Safe, null, null)
    silentReconnecting -> BlockQuadLink("自动重连 ${shortenBoardLabel(remembered?.name)}…", ExpressiveAccents.Caution, null, null)
    remembered != null -> BlockQuadLink("点击重连 ${shortenBoardLabel(remembered.name)}", cs.outline, null, null)
    else -> BlockQuadLink("未连接设备 · 点击配对", cs.outline, null, null)
}
