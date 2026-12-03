package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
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
import androidx.compose.runtime.remember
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
import com.hidble.phonekeyboard.clinical.ClinicalQualityGuard
import com.hidble.phonekeyboard.clinical.DiseaseProfiles
import com.hidble.phonekeyboard.clinical.RecordStage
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
 * 临床自由分块 + 阶段模板工作台（极简模式关闭时显示在 Tab 0「输入」）。
 * 顶部集成：双链路状态药丸 → 患者切换与疾病谱徽章 → 紧凑入院初始态快照卡 → 方式 1 阶段筛选胶囊。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlockWorkspaceScreen(
    patient: PatientRecord,
    patientCount: Int,
    selectedStage: RecordStage?,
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
    onSelectStage: (RecordStage?) -> Unit,
    onOpenConnection: () -> Unit,
    onOpenQuickModeSheet: () -> Unit,
    onOpenPatientSwitcher: () -> Unit,
    onOpenBaselineSheet: () -> Unit,
    onOpenRetroSheet: () -> Unit,
    onOpenTemplatePicker: () -> Unit,
    onExpandBlock: (PatientBlock) -> Unit,
    onRenameBlock: (PatientBlock) -> Unit,
    onPasteToBlock: (PatientBlock) -> Unit,
    onSaveBlockAsTemplate: (PatientBlock) -> Unit,
    onSendSingleBlock: (PatientBlock) -> Unit,
    onMoveBlock: (PatientBlock, Int) -> Unit,
    onDeleteBlock: (PatientBlock) -> Unit,
    onSendBatchBlocks: (RecordStage?) -> Unit,
    onTogglePause: () -> Unit,
    onEmergencyStop: () -> Unit,
    onOpenInbox: () -> Unit,
    onCopyLatestClip: () -> Unit,
    onImportLatestClipAsBlock: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val diseaseProfile = remember(patient.diseaseProfileId) {
        DiseaseProfiles.byId(patient.diseaseProfileId)
    }

    val visibleBlocks = remember(patient.blocks, selectedStage) {
        if (selectedStage == null) patient.blocks
        else patient.blocks.filter { it.stage == selectedStage }
    }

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
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // 1. 顶部双药丸栏：左双段双链路（手机↔硬件 ｜ 硬件↔电脑），右模式/速率速切
        item(key = "top_bar") {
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
        }

        // 2. 当前患者切换条 + 疾病谱徽章 + 「套模板 / +块」主动作胶囊
        item(key = "patient_bar") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val badgeChar = patient.bedNumber.filter { it.isDigit() }.take(2)
                                .ifEmpty { patient.code.trim().lastOrNull()?.toString() ?: "患" }
                            val (bg, fg) = expressiveTonalPair(cs.primary)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(bg, MaterialShapes.Cookie6Sided.toShape()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = badgeChar,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = fg
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = patient.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "切换患者",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(shape = CircleShape, color = cs.secondaryContainer) {
                                        Text(
                                            text = diseaseProfile.shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = "${patient.blocks.size}块 · ${patient.totalChars}字 · 共${patientCount}位",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(6.dp))
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenTemplatePicker()
                            },
                            shape = CircleShape,
                            color = cs.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "套用临床模板或添加信息块",
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "模板/加块",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // 紧凑「入院初始状态快照」条 + 「复盘」入口
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceContainerHigh)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenBaselineSheet()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonitorHeart,
                                contentDescription = "入院初始态",
                                tint = if (patient.baseline.hasAnyClinicalData()) ExpressiveAccents.Teal else cs.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = patient.baseline.formatCompactSummary(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (patient.baseline.hasAnyClinicalData()) cs.onSurface else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (patient.retrospective.finalDiagnosis.isNotBlank() || patient.retrospective.diagnosisChanged) {
                                        ExpressiveAccents.Indigo.copy(alpha = 0.16f)
                                    } else {
                                        cs.surfaceContainerHigh
                                    }
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenRetroSheet()
                                }
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = "复盘摘要",
                                tint = ExpressiveAccents.Indigo,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (patient.retrospective.diagnosisChanged) "修正" else "复盘",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ExpressiveAccents.Indigo
                            )
                        }
                    }
                }
            }
        }

        // 3. 方式 1：文书阶段分组筛选胶囊条（全部 / 初始与入院 / 病程查房 / 沟通与出院 / 学习复盘）
        item(key = "stage_filter_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                StageFilterPill(
                    label = "全部 (${patient.blocks.size})",
                    selected = selectedStage == null,
                    isRetro = false,
                    onClick = { onSelectStage(null) }
                )
                RecordStage.entries.forEach { st ->
                    val count = patient.blocks.count { it.stage == st }
                    StageFilterPill(
                        label = if (count > 0) "${st.label} ($count)" else st.label,
                        selected = selectedStage == st,
                        isRetro = !st.sendableToHis,
                        onClick = { onSelectStage(st) }
                    )
                }
            }
        }

        // 4. 发送中全局波浪进度卡片
        if (outputProgress.active) {
            item(key = "active_progress") {
                ActiveSendingProgressCard(
                    outputProgress = outputProgress,
                    onTogglePause = onTogglePause,
                    onEmergencyStop = onEmergencyStop
                )
            }
        }

        // 5. 阶段筛选后的信息块列表
        if (visibleBlocks.isEmpty()) {
            item(key = "empty_blocks") {
                Surface(
                    onClick = onOpenTemplatePicker,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrionTonalIcon(
                            icon = Icons.Rounded.AutoAwesome,
                            accent = cs.primary,
                            shape = MaterialShapes.Cookie9Sided.toShape(),
                            size = 54.dp,
                            iconSize = 25.dp
                        )
                        val stageTitle = selectedStage?.label ?: "当前患者"
                        Text(
                            text = "「$stageTitle」暂无信息块",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        Text(
                            text = "点击一键套用「${diseaseProfile.shortLabel}」规范文书模板（入院记录/首程/查房/沟通/出院宣教），或新建自由块",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(visibleBlocks, key = { _, b -> b.id }) { index, block ->
                val accent = blockPaletteAccents[index % blockPaletteAccents.size]
                val fullIdx = patient.blocks.indexOfFirst { it.id == block.id }
                PatientBlockCard(
                    block = block,
                    index = index,
                    showStageTag = selectedStage == null,
                    canMoveUp = fullIdx > 0,
                    canMoveDown = fullIdx in 0 until patient.blocks.lastIndex,
                    accent = accent,
                    sendingBusy = outputProgress.active,
                    onExpand = { onExpandBlock(block) },
                    onRename = { onRenameBlock(block) },
                    onPaste = { onPasteToBlock(block) },
                    onSaveAsTemplate = { onSaveBlockAsTemplate(block) },
                    onSendSingle = { onSendSingleBlock(block) },
                    onMoveUp = { onMoveBlock(block, -1) },
                    onMoveDown = { onMoveBlock(block, 1) },
                    onDelete = { onDeleteBlock(block) }
                )
            }
        }

        // 6. 底部整段发送按钮（学习复盘阶段自动屏蔽发电脑，防止误发进 HIS） + 状态提示
        item(key = "send_all_area") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimatedContent(
                    targetState = outputProgress.active,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "send_all_switch"
                ) { busy ->
                    if (!busy) {
                        if (selectedStage == RecordStage.RETROSPECTIVE) {
                            OrionActionButton(
                                text = "编辑最终诊断与复盘收获（不发 HIS）",
                                icon = Icons.Rounded.School,
                                tonal = true,
                                onClick = onOpenRetroSheet,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            val sendableCount = visibleBlocks.count { it.stage.sendableToHis && it.content.isNotBlank() }
                            val label = when {
                                selectedStage != null && sendableCount > 0 ->
                                    "发送「${selectedStage.label}」全部 $sendableCount 块到电脑"
                                selectedStage != null ->
                                    "发送「${selectedStage.label}」到电脑"
                                sendableCount <= 1 ->
                                    "发送到电脑"
                                else ->
                                    "发送全部 $sendableCount 块医疗文书到电脑（带标题）"
                            }
                            OrionActionButton(
                                text = label,
                                icon = Icons.AutoMirrored.Rounded.Send,
                                onClick = { onSendBatchBlocks(selectedStage) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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

        // 7. 电脑剪贴板速览卡（点「存为新块」直接导入到当前患者）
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

@Composable
private fun StageFilterPill(
    label: String,
    selected: Boolean,
    isRetro: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val bg = when {
        selected && isRetro -> ExpressiveAccents.Indigo.copy(alpha = 0.22f)
        selected -> cs.primaryContainer
        else -> cs.surfaceContainerHigh
    }
    val fg = when {
        selected && isRetro -> ExpressiveAccents.Indigo
        selected -> cs.onPrimaryContainer
        else -> cs.onSurfaceVariant
    }
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = Modifier
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PatientBlockCard(
    block: PatientBlock,
    index: Int,
    showStageTag: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    accent: Color,
    sendingBusy: Boolean,
    onExpand: () -> Unit,
    onRename: () -> Unit,
    onPaste: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    onSendSingle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val (badgeBg, badgeFg) = expressiveTonalPair(if (!block.stage.sendableToHis) ExpressiveAccents.Indigo else accent)
    val unfilledSlots = remember(block.content) {
        ClinicalQualityGuard.findPlaceholderSlots(block.content).size
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (!block.stage.sendableToHis) ExpressiveAccents.Indigo.copy(alpha = 0.35f)
            else cs.outlineVariant.copy(alpha = 0.28f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 块标题头：序号标 + 自定义标题 + 阶段/待填槽徽章 + 放大 + 单块直发 HIS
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${block.content.length} 字",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        if (showStageTag) {
                            Surface(
                                shape = CircleShape,
                                color = if (!block.stage.sendableToHis) {
                                    ExpressiveAccents.Indigo.copy(alpha = 0.16f)
                                } else {
                                    cs.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = block.stage.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!block.stage.sendableToHis) ExpressiveAccents.Indigo else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (unfilledSlots > 0 && block.stage.sendableToHis) {
                            Surface(
                                shape = CircleShape,
                                color = ExpressiveAccents.Caution.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "待填 $unfilledSlots 处",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ExpressiveAccents.Caution,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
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

                // 单块直接发送按钮（仅医疗块显示；复盘块标“仅复盘”防止误发 HIS）
                if (block.stage.sendableToHis) {
                    Spacer(Modifier.width(6.dp))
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
            }

            // 内容预览区（点击任意处即刻弹出大屏放大录入界面）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 74.dp)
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

            // 轻量底部操作条：粘贴 / 改名 / 存模板 / 调序 / 删除
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BlockTinyAction(Icons.Rounded.ContentPaste, "粘贴", enabled = !sendingBusy, onClick = onPaste)
                BlockTinyAction(Icons.Rounded.Edit, "改名", enabled = !sendingBusy, onClick = onRename)
                if (block.content.isNotBlank()) {
                    BlockTinyAction(Icons.Rounded.BookmarkAdd, "存模板", enabled = !sendingBusy, onClick = onSaveAsTemplate)
                }
                Spacer(Modifier.weight(1f))
                if (canMoveUp) {
                    BlockIconTiny(Icons.Rounded.ArrowUpward, "上移", onClick = onMoveUp)
                }
                if (canMoveDown) {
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
            .padding(horizontal = 9.dp, vertical = 5.dp),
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
