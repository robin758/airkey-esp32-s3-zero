package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.PendingExternalAiPickerRequest
import com.hidble.phonekeyboard.clinical.ExternalAiApp
import com.hidble.phonekeyboard.clinical.ExternalAiDispatchChoice
import com.hidble.phonekeyboard.clinical.ExternalAiRelayHelper
import com.hidble.phonekeyboard.clinical.ExternalAiRelayTarget
import com.hidble.phonekeyboard.clinical.ExternalAiReturnPreview
import com.hidble.phonekeyboard.clinical.PendingExternalAiRelay

/**
 * 手机 AI App 接力快捷选择抽屉：
 * - 四款常用手机 App（ChatGPT / Gemini / DeepSeek / 豆包）2×2 单层轻卡 + 内联安装状态；
 * - 辅助方式（系统分享 / 仅复制 / 改用 API 直连）收纳为单组 M3 分段列表。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExternalAiAppPickerSheet(
    request: PendingExternalAiPickerRequest,
    installedMap: Map<ExternalAiApp, Boolean>,
    defaultRelayApp: ExternalAiApp,
    apiModelName: String?,
    onSelectChoice: (ExternalAiDispatchChoice) -> Unit,
    onOpenAiSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val haptic = LocalHapticFeedback.current

    OrionModalSheet(onDismiss = onDismiss, spacedBy = 12.dp, bottomPadding = 22.dp) {
        OrionSheetHeader(
            title = when {
                request.attachedImages.isNotEmpty() -> if (request.expectJsonBlocks) "带图发往手机 AI 拆填" else "带图发往手机 AI 生成"
                request.apiFallbackAction != null && !apiModelName.isNullOrBlank() -> "切换 AI / 手机接力"
                else -> "选择手机 AI App"
            },
            subtitle = "${request.sceneLabel} · 已拼好上下文（${request.promptText.length} 字）",
            icon = AirkeyIcons.PhoneAndroid,
            accent = cs.primary
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (request.attachedImages.isNotEmpty()) {
                OrionInlineNoteBox(
                    text = "已挂载 ${request.attachedImages.size} 张图，将随病历上下文与规则打包发送；复制 AI 回复切回自动回填。",
                    containerColor = cs.secondaryContainer.copy(alpha = 0.55f),
                    contentColor = cs.onSecondaryContainer
                )
            }

            // 2×2 四大常用 AI App 单层轻卡（仅默认项高亮微描边，未装项降透明，去彩色边框与状态胶囊）
            val rows = ExternalAiApp.DIRECT_APPS.chunked(2)
            rows.forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { app ->
                        val installed = installedMap[app] == true
                        val isDefault = defaultRelayApp == app
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectChoice(ExternalAiDispatchChoice.UseExternalApp(app))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (installed || isDefault) 1f else 0.62f),
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceContainerLowest,
                            border = if (isDefault) BorderStroke(1.3.dp, cs.primary.copy(alpha = 0.72f)) else null
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (installed) ExpressiveAccents.Safe else cs.outlineVariant)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (installed) "已装" else "未装",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (installed) safeFg else cs.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (isDefault) "默认接力 · 点击即发" else app.desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDefault) cs.primary else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 辅助方式分组为单个 M3 分段列表（系统分享 / 仅复制 / 改用已配 API）
            val hasApiFallback = request.apiFallbackAction != null && !apiModelName.isNullOrBlank()
            val lastActionIdx = if (hasApiFallback) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectChoice(ExternalAiDispatchChoice.UseExternalApp(ExternalAiApp.SYSTEM_SHARE))
                    },
                    shape = segmentedCardShape(0, lastActionIdx, outerCorner = 18.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AirkeyIcons.Share, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "系统分享到其他 AI",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(AirkeyIcons.KeyboardArrowRight, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectChoice(ExternalAiDispatchChoice.CopyPromptOnly)
                    },
                    shape = segmentedCardShape(1, lastActionIdx, outerCorner = 18.dp, innerCorner = 4.dp),
                    color = cs.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AirkeyIcons.ContentCopy, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "仅复制完整提示词",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(AirkeyIcons.KeyboardArrowRight, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                if (hasApiFallback) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectChoice(ExternalAiDispatchChoice.UseConfiguredApi)
                        },
                        shape = segmentedCardShape(2, lastActionIdx, outerCorner = 18.dp, innerCorner = 4.dp),
                        color = cs.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.AutoAwesome, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "改用 API 直连（$apiModelName）",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "不切出 App，应用内直接出字",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                            Icon(AirkeyIcons.KeyboardArrowRight, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 1 行轻量隐私脚注 + 设置直达链接
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(AirkeyIcons.Shield, null, tint = cs.onSurfaceVariant.copy(alpha = 0.72f), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "请先脱敏；复制 AI 回复切回自动回填",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "默认模式 ›",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onDismiss()
                            onOpenAiSettings()
                        }
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * 顶部单行轻量挂起接力条（点击整条即可读取剪贴板回填，右侧紧凑重发与关闭图标，节省约一半遮挡高度）。
 */
@Composable
fun PendingExternalAiRelayBanner(
    relay: PendingExternalAiRelay?,
    onReadClipboard: () -> Unit,
    onRelaunch: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = relay != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 56.dp, start = 12.dp, end = 12.dp, bottom = 4.dp)
    ) {
        if (relay != null) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onReadClipboard()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = cs.primaryContainer,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AirkeyIcons.ContentPasteGo,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "点此读取 ${relay.targetAppLabel} 回复",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = relay.sceneLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRelaunch()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Refresh,
                            contentDescription = "重新发往 AI",
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCancel()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Close,
                            contentDescription = "关闭接力",
                            tint = cs.onPrimaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 外部 AI 回复确认与一键回填抽屉：
 * - 单块/极简场景：自动去 Markdown/思考标签的可编辑预览；
 * - 入院拆块/首次病程场景：单层 M3 分段预览列表 + M3 分段覆盖策略切换。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExternalAiRelayReturnSheet(
    preview: ExternalAiReturnPreview,
    minimalMode: Boolean = true,
    activePatientTitle: String? = null,
    onRefreshClipboard: () -> Unit,
    onConfirmApply: (editedPlainText: String, overwriteExistingOverride: Boolean?) -> Unit,
    onApplyVisionClinical: ((destinationKind: String, text: String) -> Unit)? = null,
    onSendVisionTextToPc: ((editedPlainText: String) -> Unit)? = null,
    onSaveVisionTextAsBlock: ((editedPlainText: String) -> Unit)? = null,
    onDismissKeepWaiting: () -> Unit,
    onCancelRelay: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    var editedPlain by remember(preview.replyFingerprint, preview.relay.id) {
        mutableStateOf(preview.cleanedPlainText)
    }
    val initialOverwrite = when (val t = preview.relay.target) {
        is ExternalAiRelayTarget.AdmissionSplit -> t.overwriteExisting
        is ExternalAiRelayTarget.FirstCourseGenerate -> t.overwriteExisting
        is ExternalAiRelayTarget.DailyCourseSplit -> t.overwriteExisting
        else -> true
    }
    var overwriteExisting by remember(preview.relay.id, preview.replyFingerprint) {
        mutableStateOf(initialOverwrite)
    }
    var visionMoreMenuExpanded by remember { mutableStateOf(false) }

    val headerSubtitle = when {
        preview.relay.expectJsonBlocks && preview.parsedBlockMap.isNotEmpty() ->
            "${preview.relay.sceneLabel} · 已解析 ${preview.parsedBlockMap.size} 块（支持撤销）"
        else ->
            "${preview.relay.sceneLabel} · 来自${preview.sourceLabel}"
    }

    OrionModalSheet(
        onDismiss = onDismissKeepWaiting,
        useImePadding = !preview.relay.expectJsonBlocks,
        spacedBy = 12.dp,
        bottomPadding = 22.dp
    ) {
        OrionSheetHeader(
            title = "检测到 ${preview.relay.targetAppLabel} 回复",
            subtitle = headerSubtitle,
            icon = AirkeyIcons.AutoAwesome,
            accent = if (preview.relay.expectJsonBlocks && preview.parsedBlockMap.isEmpty()) {
                ExpressiveAccents.Caution
            } else {
                ExpressiveAccents.Safe
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (preview.relay.expectJsonBlocks) {
                if (preview.parsedBlockMap.isNotEmpty()) {
                    var expandedBlockKeys by remember(preview.replyFingerprint) { mutableStateOf(emptySet<String>()) }
                    val entries = remember(preview.parsedBlockMap) { preview.parsedBlockMap.entries.toList() }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        entries.forEachIndexed { idx, (key, value) ->
                            val blockTitle = preview.blockKeyToTitle[key] ?: key
                            val isExpanded = key in expandedBlockKeys
                            Surface(
                                onClick = {
                                    expandedBlockKeys = if (isExpanded) expandedBlockKeys - key else expandedBlockKeys + key
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = segmentedCardShape(idx, entries.lastIndex, outerCorner = 20.dp, innerCorner = 4.dp),
                                color = cs.surfaceContainerLowest
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = blockTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.primary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${value.length}字 · ${if (isExpanded) "收起" else "展开"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface,
                                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 写入策略：M3 一体分段按钮
                    val strategies = listOf(false to "仅填空白块", true to "覆盖重填")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        strategies.forEachIndexed { idx, (isOverwrite, label) ->
                            SegmentedButton(
                                selected = overwriteExisting == isOverwrite,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    overwriteExisting = isOverwrite
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = strategies.size),
                                icon = {},
                                label = {
                                    Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            )
                        }
                    }
                } else {
                    OrionInlineNoteBox(
                        text = "未识别出 JSON 分块格式，请确认外部 AI 完整输出并复制后点下方「重读剪贴板」。",
                        containerColor = cs.errorContainer.copy(alpha = 0.65f),
                        contentColor = cs.onErrorContainer
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerLowest
                    ) {
                        Text(
                            text = preview.rawReply.take(400),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "已自动清理 Markdown 符号（${editedPlain.length} 字），可直接微调后回填：",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                OutlinedTextField(
                    value = editedPlain,
                    onValueChange = { editedPlain = it },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 底部主操作区（统一 OrionActionButton 规格）
            val canApply = if (preview.relay.expectJsonBlocks) {
                preview.parsedBlockMap.isNotEmpty()
            } else {
                editedPlain.trim().isNotEmpty()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrionActionButton(
                    text = "重读剪贴板",
                    icon = AirkeyIcons.Refresh,
                    tonal = true,
                    onClick = onRefreshClipboard,
                    modifier = Modifier.weight(0.92f)
                )
                OrionActionButton(
                    text = when (val t = preview.relay.target) {
                        is ExternalAiRelayTarget.VisionExtract -> when {
                            !minimalMode && t.preferredTargetLabel.isNotBlank() -> "追加「${t.preferredTargetLabel.take(6)}」"
                            !minimalMode && !activePatientTitle.isNullOrBlank() -> "追加采集框"
                            else -> "填入输入框"
                        }
                        else -> if (preview.relay.expectJsonBlocks) "填入 ${preview.parsedBlockMap.size} 块" else "一键回填"
                    },
                    icon = AirkeyIcons.ContentPasteGo,
                    enabled = canApply,
                    onClick = {
                        onConfirmApply(
                            editedPlain,
                            if (preview.relay.expectJsonBlocks) overwriteExisting else null
                        )
                    },
                    modifier = Modifier.weight(1.12f)
                )
            }

            // 识图场景辅助动作：精简为 1 行轻量 TextButton + 更多去向菜单（告别 4 排 8 按钮堆叠）
            if (preview.relay.target is ExternalAiRelayTarget.VisionExtract && canApply) {
                val vTarget = preview.relay.target
                val hasClinicalExtras = !minimalMode && onApplyVisionClinical != null && !activePatientTitle.isNullOrBlank()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSendVisionTextToPc != null) {
                        TextButton(onClick = { onSendVisionTextToPc(editedPlain) }) {
                            Icon(AirkeyIcons.Send, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("直发电脑")
                        }
                    }
                    if (onSaveVisionTextAsBlock != null) {
                        TextButton(onClick = { onSaveVisionTextAsBlock(editedPlain) }) {
                            Icon(AirkeyIcons.EditNote, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("存为新块")
                        }
                    }
                    if (hasClinicalExtras) {
                        Box {
                            TextButton(onClick = { visionMoreMenuExpanded = true }) {
                                Text("更多去向 ▾")
                            }
                            DropdownMenu(
                                expanded = visionMoreMenuExpanded,
                                onDismissRequest = { visionMoreMenuExpanded = false }
                            ) {
                                if (vTarget.preferredTargetKind != "admission_capture") {
                                    DropdownMenuItem(
                                        text = { Text("追加到入院采集框") },
                                        leadingIcon = { Icon(AirkeyIcons.AutoAwesome, null, modifier = Modifier.size(17.dp)) },
                                        onClick = {
                                            visionMoreMenuExpanded = false
                                            onApplyVisionClinical?.invoke("admission_capture", editedPlain)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("追加到辅助检查") },
                                    leadingIcon = { Icon(AirkeyIcons.Description, null, modifier = Modifier.size(17.dp)) },
                                    onClick = {
                                        visionMoreMenuExpanded = false
                                        onApplyVisionClinical?.invoke("admission_labs", editedPlain)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onCancelRelay) {
                    Text("结束接力", color = cs.error)
                }
                TextButton(onClick = onDismissKeepWaiting) {
                    Text("稍后再读")
                }
            }
        }
    }
}

/**
 * 未处于挂起接力状态时，收到来自外部 AI App 通过 Android 系统「分享 → 回填到 Airkey 病历」发来的文本。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IncomingSharedTextSheet(
    rawSharedText: String,
    editingBlockTitle: String?,
    activePatientTitle: String?,
    minimalMode: Boolean,
    onApplyToEditingBlock: (cleanedText: String, append: Boolean) -> Unit,
    onFillToQuickInput: (cleanedText: String) -> Unit,
    onSaveAsNewPatientBlock: (cleanedText: String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var cleaned by remember(rawSharedText) {
        mutableStateOf(ExternalAiRelayHelper.cleanExternalPlainReply(rawSharedText))
    }

    OrionModalSheet(onDismiss = onDismiss, useImePadding = true, spacedBy = 12.dp, bottomPadding = 22.dp) {
        OrionSheetHeader(
            title = "收到外部 AI 分享内容",
            subtitle = "已自动清理 Markdown 符号（${cleaned.length} 字），请选择去向",
            icon = AirkeyIcons.Share,
            accent = cs.primary
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            OutlinedTextField(
                value = cleaned,
                onValueChange = { cleaned = it },
                minLines = 4,
                maxLines = 9,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val valid = cleaned.trim().isNotEmpty()
            if (!editingBlockTitle.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrionActionButton(
                        text = "替换「${editingBlockTitle.take(6)}」",
                        icon = AirkeyIcons.ContentPasteGo,
                        enabled = valid,
                        onClick = { onApplyToEditingBlock(cleaned.trim(), false) },
                        modifier = Modifier.weight(1f)
                    )
                    OrionActionButton(
                        text = "追加当前块",
                        tonal = true,
                        enabled = valid,
                        onClick = { onApplyToEditingBlock(cleaned.trim(), true) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!minimalMode && !activePatientTitle.isNullOrBlank()) {
                OrionActionButton(
                    text = "存为「${activePatientTitle.take(8)}」新块",
                    icon = AirkeyIcons.ContentPasteGo,
                    tonal = !editingBlockTitle.isNullOrBlank(),
                    enabled = valid,
                    onClick = { onSaveAsNewPatientBlock(cleaned.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OrionActionButton(
                text = if (minimalMode) "填入快速输入框" else "切到极简模式填入",
                icon = AirkeyIcons.AutoAwesome,
                tonal = !editingBlockTitle.isNullOrBlank() || (!minimalMode && !activePatientTitle.isNullOrBlank()),
                enabled = valid,
                onClick = { onFillToQuickInput(cleaned.trim()) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
