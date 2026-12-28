package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * - 四款常用手机 App（ChatGPT / Gemini / DeepSeek / 豆包）2×2 大卡片 + 本机已安装检测徽标；
 * - 支持系统分享面板（任意其他 AI）、仅复制完整提示词、以及改用已配置的 API 直连。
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(smoothNestedScroll)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = when {
                    request.attachedImages.isNotEmpty() -> if (request.expectJsonBlocks) "带图发往手机 AI 一步拆填" else "带图发往手机 AI 一步生成"
                    request.apiFallbackAction != null && !apiModelName.isNullOrBlank() -> "切换 AI / 手机接力"
                    else -> "选择手机 AI App 接力"
                },
                subtitle = "${request.sceneLabel} · 已拼好上下文（${request.promptText.length} 字）",
                icon = AirkeyIcons.PhoneAndroid,
                accent = ExpressiveAccents.Indigo
            )

            if (request.attachedImages.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ExpressiveAccents.Teal.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ExpressiveAccents.Teal.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = if (request.expectJsonBlocks) {
                            "已挂载 ${request.attachedImages.size} 张照片：将随口述病史与拆块规则一次打包发给下方手机 AI App（纯文本 API 不支持看图），生成后复制回复切回即自动拆填各分块。"
                        } else {
                            "已挂载 ${request.attachedImages.size} 张照片：将随当前分块病历上下文与规则一次打包发给下方手机 AI App（纯文本 API 不支持看图），生成后复制回复切回即自动回填本块。"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ExpressiveAccents.Teal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // 2×2 四大常用 AI App 卡片
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                val rows = ExternalAiApp.DIRECT_APPS.chunked(2)
                rows.forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        rowApps.forEach { app ->
                            val installed = installedMap[app] == true
                            val isDefault = defaultRelayApp == app
                            val accent = externalAiAccentColor(app)
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectChoice(ExternalAiDispatchChoice.UseExternalApp(app))
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(20.dp),
                                color = if (installed) cs.surfaceContainerHigh else cs.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isDefault) 1.4.dp else 1.dp,
                                    color = when {
                                        isDefault -> accent.copy(alpha = 0.72f)
                                        installed -> accent.copy(alpha = 0.28f)
                                        else -> cs.outlineVariant.copy(alpha = 0.25f)
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 13.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                        Surface(
                                            shape = CircleShape,
                                            color = if (installed) {
                                                ExpressiveAccents.Safe.copy(alpha = 0.16f)
                                            } else {
                                                cs.surfaceContainerHighest
                                            }
                                        ) {
                                            Text(
                                                text = if (installed) "已装" else "未装",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (installed) safeFg else cs.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isDefault) "默认接力 · 点击即发" else app.desc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDefault) accent else cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 系统分享 + 仅复制提示词
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectChoice(ExternalAiDispatchChoice.UseExternalApp(ExternalAiApp.SYSTEM_SHARE))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.Share, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "系统分享其他 AI",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSecondaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectChoice(ExternalAiDispatchChoice.CopyPromptOnly)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.ContentCopy, null, tint = cs.onSurface, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "仅复制提示词",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 若用户已配 DeepSeek 等 API，也可在面板里一键改用直连
                if (request.apiFallbackAction != null && !apiModelName.isNullOrBlank()) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectChoice(ExternalAiDispatchChoice.UseConfiguredApi)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.AutoAwesome, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "改用已配置 API 直连（$apiModelName）",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "不切出 App，应用内直接生成并回填",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }

                // 流程与隐私小贴士
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.Shield,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (request.expectJsonBlocks) {
                                "提示词已同步写入剪贴板并附带 JSON 分块协议；生成后点「复制」切回，或点「分享 → 回填到 Airkey 病历」即可自动拆进各分块。请务必先脱敏。"
                            } else {
                                "提示词已同步写入剪贴板；在外部 AI 生成后点「复制」切回，或点「分享 → 回填到 Airkey 病历」即可一键回填。请务必先脱敏。"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        onDismiss()
                        onOpenAiSettings()
                    }) {
                        Icon(AirkeyIcons.Settings, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("去 AI 配置设默认模式")
                    }
                }
            }
        }
    }
}

/**
 * 顶部悬浮挂起接力横幅（支持分屏/小窗或切回后随时一键从剪贴板回填、重发或关闭）。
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
            // 下移避开顶部标题/返回/连接药丸栏，防止分屏或切回后遮挡顶部操作按钮
            .padding(top = 56.dp, start = 12.dp, end = 12.dp, bottom = 4.dp)
    ) {
        if (relay != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.primaryContainer,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.SyncAlt,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "等待 ${relay.targetAppLabel} 接力 · ${relay.sceneLabel}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "复制 AI 回复切回自动识别，或点下方按钮立即读取",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = AirkeyIcons.Close,
                            contentDescription = "关闭接力",
                            tint = cs.onPrimaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCancel()
                                }
                                .padding(4.dp)
                                .size(18.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onReadClipboard()
                            },
                            shape = CircleShape,
                            color = cs.primary,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AirkeyIcons.ContentPasteGo, null, tint = cs.onPrimary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "从剪贴板回填",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimary
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRelaunch()
                            },
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AirkeyIcons.Refresh, null, tint = cs.onSurface, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "重发",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 外部 AI 回复确认与一键回填抽屉：
 * - 单块/极简场景：展示自动去 Markdown/思考标签后的可编辑预览；
 * - 入院拆块/首次病程场景：自动运行 JSON 解析并列出每个识别到的分块卡片，支持覆盖策略切换与重读剪贴板。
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
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    ModalBottomSheet(
        onDismissRequest = onDismissKeepWaiting,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(smoothNestedScroll)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = "检测到 ${preview.relay.targetAppLabel} 回复",
                subtitle = "${preview.relay.sceneLabel} · 来自${preview.sourceLabel}",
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = ExpressiveAccents.Safe.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AirkeyIcons.CheckCircle, null, tint = safeFg, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "已自动解析出 ${preview.parsedBlockMap.size} 个病历分块（支持整批撤销）",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = safeFg
                                )
                            }
                        }

                        // 分块解析预览列表（点击任意分块卡片可展开/收起全文核对）
                        var expandedBlockKeys by remember(preview.replyFingerprint) { mutableStateOf(emptySet<String>()) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            preview.parsedBlockMap.forEach { (key, value) ->
                                val blockTitle = preview.blockKeyToTitle[key] ?: key
                                val isExpanded = key in expandedBlockKeys
                                Surface(
                                    onClick = {
                                        expandedBlockKeys = if (isExpanded) {
                                            expandedBlockKeys - key
                                        } else {
                                            expandedBlockKeys + key
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.surfaceContainerHigh
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = blockTitle,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = cs.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${value.length} 字 · ${if (isExpanded) "收起" else "展开"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurface,
                                            maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // 写入策略快速切换
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(false to "仅填空白块", true to "覆盖重填").forEach { (isOverwrite, label) ->
                                val selected = overwriteExisting == isOverwrite
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        overwriteExisting = isOverwrite
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                    color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (selected) BorderStroke(1.2.dp, cs.primary) else null
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cs.errorContainer.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(AirkeyIcons.Warning, null, tint = cs.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "未能从当前文本中识别出 JSON 分块格式。请确认外部 AI 完整输出了 JSON 代码块并点击「复制」，然后点下方「重读剪贴板」。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onErrorContainer
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = preview.rawReply.take(400),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(11.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "已自动清理 Markdown 符号与思考标签（${editedPlain.length} 字），可直接微调后回填，回填后仍支持一键撤销：",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = editedPlain,
                        onValueChange = { editedPlain = it },
                        minLines = 5,
                        maxLines = 11,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 底部主操作区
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
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRefreshClipboard()
                        },
                        shape = CircleShape,
                        color = cs.secondaryContainer,
                        modifier = Modifier.weight(0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 13.dp, horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AirkeyIcons.Refresh, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "重读剪贴板",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSecondaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                    OrionActionButton(
                        text = when (val t = preview.relay.target) {
                            is ExternalAiRelayTarget.VisionExtract -> when {
                                !minimalMode && t.preferredTargetLabel.isNotBlank() -> "追加到「${t.preferredTargetLabel.take(7)}」"
                                !minimalMode && !activePatientTitle.isNullOrBlank() -> "追加到入院采集框"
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
                        modifier = Modifier.weight(1.15f)
                    )
                }

                if (preview.relay.target is ExternalAiRelayTarget.VisionExtract && canApply) {
                    val vTarget = preview.relay.target
                    if (!minimalMode && onApplyVisionClinical != null && !activePatientTitle.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (vTarget.preferredTargetKind != "admission_capture") {
                                OrionActionButton(
                                    text = "追加到采集框",
                                    icon = AirkeyIcons.AutoAwesome,
                                    tonal = true,
                                    onClick = { onApplyVisionClinical("admission_capture", editedPlain) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OrionActionButton(
                                text = "追加到辅助检查",
                                icon = AirkeyIcons.Description,
                                tonal = true,
                                onClick = { onApplyVisionClinical("admission_labs", editedPlain) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onSendVisionTextToPc != null) {
                            OrionActionButton(
                                text = "直接发送到电脑",
                                icon = AirkeyIcons.Send,
                                onClick = { onSendVisionTextToPc(editedPlain) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (onSaveVisionTextAsBlock != null) {
                            OrionActionButton(
                                text = "存为患者新块",
                                icon = AirkeyIcons.EditNote,
                                tonal = true,
                                onClick = { onSaveVisionTextAsBlock(editedPlain) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onCancelRelay) {
                        Text("结束本次接力", color = cs.error)
                    }
                    TextButton(onClick = onDismissKeepWaiting) {
                        Text("暂不回填（稍后再读）")
                    }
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var cleaned by remember(rawSharedText) {
        mutableStateOf(ExternalAiRelayHelper.cleanExternalPlainReply(rawSharedText))
    }

    val smoothNestedScroll = rememberSheetSmoothNestedScroll()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(smoothNestedScroll)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrionSheetHeader(
                title = "收到外部 AI 分享内容",
                subtitle = "已自动清理 Markdown 符号（${cleaned.length} 字），请选择回填去向",
                icon = AirkeyIcons.Share,
                accent = ExpressiveAccents.Teal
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
                            text = "追加到当前块",
                            tonal = true,
                            enabled = valid,
                            onClick = { onApplyToEditingBlock(cleaned.trim(), true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!minimalMode && !activePatientTitle.isNullOrBlank()) {
                    OrionActionButton(
                        text = "存为「${activePatientTitle.take(8)}」新信息块",
                        icon = AirkeyIcons.ContentPasteGo,
                        tonal = !editingBlockTitle.isNullOrBlank(),
                        enabled = valid,
                        onClick = { onSaveAsNewPatientBlock(cleaned.trim()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OrionActionButton(
                    text = if (minimalMode) "填入快速输入框" else "切到极简模式并填入",
                    icon = AirkeyIcons.AutoAwesome,
                    tonal = !editingBlockTitle.isNullOrBlank() || (!minimalMode && !activePatientTitle.isNullOrBlank()),
                    enabled = valid,
                    onClick = { onFillToQuickInput(cleaned.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                }
            }
        }
    }
}

private fun externalAiAccentColor(app: ExternalAiApp): Color = when (app) {
    ExternalAiApp.CHATGPT -> ExpressiveAccents.Teal
    ExternalAiApp.GEMINI -> ExpressiveAccents.Indigo
    ExternalAiApp.DEEPSEEK -> ExpressiveAccents.Ocean
    ExternalAiApp.DOUBAO -> ExpressiveAccents.Pink
    ExternalAiApp.ASK_EVERY_TIME -> ExpressiveAccents.Purple
    ExternalAiApp.SYSTEM_SHARE -> ExpressiveAccents.Safe
}
