package com.hidble.phonekeyboard.ui.liquid.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.TypingEngine
import com.hidble.phonekeyboard.ui.expressive.AirkeyIcons
import com.hidble.phonekeyboard.ui.expressive.ExpressiveAccents
import com.hidble.phonekeyboard.ui.expressive.isLightSurface
import com.hidble.phonekeyboard.ui.expressive.shortenBoardLabel
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalRenderingPolicy
import kotlin.math.PI
import kotlin.math.sin

private val BentoTileShape = RoundedCornerShape(20.dp)

/**
 * 借鉴 SimpMusic-UI `BentoTile` 的 1px 细线低噪单层硬件遥测卡片：
 * 严守 90/10 实色克制与无双层嵌套原则，用最直观的 2×2 卡片呈现 ESP32 双链路真实状态。
 */
@Composable
fun AirkeyBentoTile(
    modifier: Modifier = Modifier,
    highlightColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val bg = if (highlightColor != null) {
        highlightColor.copy(alpha = if (cs.isLightSurface) 0.10f else 0.16f)
    } else {
        cs.surfaceContainerLowest
    }
    val borderColor = highlightColor?.copy(alpha = 0.42f) ?: cs.outlineVariant.copy(alpha = 0.35f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(BentoTileShape)
            .background(bg)
            .border(BorderStroke(1.dp, borderColor), BentoTileShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        content = content
    )
}

/**
 * 轻量链路活动波形条（对齐 SimpMusic-UI `LiveWaveformStrip`）：
 * 仅在已连接或扫描中微动，且在 `LiquidRenderingPolicy.Performance` 下自动静帧零耗电。
 */
@Composable
fun LiveLinkWaveformStrip(
    barColor: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 14,
    height: Dp = 22.dp
) {
    val policy = LocalRenderingPolicy.current
    val phase = if (active && policy.expressiveMotion) {
        rememberInfiniteTransition(label = "bento_link_wave").animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "bento_link_phase"
        ).value
    } else {
        0.9f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.42f).coerceAtLeast(2.dp.toPx())
        for (i in 0 until barCount) {
            val norm = if (active) {
                (sin(phase + i * 0.56f) * 0.5f + 0.5f) * 0.68f + 0.22f
            } else {
                0.24f + ((i % 3) * 0.08f)
            }
            val h = size.height * norm
            val x = i * spacing + spacing / 2f
            val top = (size.height - h) / 2f
            drawLine(
                color = barColor.copy(alpha = if (active) 0.42f + norm * 0.58f else 0.28f),
                start = Offset(x, top),
                end = Offset(x, top + h),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

/** 260° 轻量化弧形仪表环（用于速度档位 / 通道完整度可视化） */
@Composable
fun ArcMetricGauge(
    progress: Float,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier.size(44.dp),
    strokeWidth: Dp = 4.5.dp
) {
    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        drawArc(
            color = trackColor,
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = accentColor,
            startAngle = 140f,
            sweepAngle = 260f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

/**
 * Airkey 2×2 硬件与链路状态 Bento 仪表盘：
 * 把原先挤在单行副标题里的 4 类关键硬件信号（蓝牙链路、USB 与宿主机 OS、双向与瞬发通道、速度/日志健康度）
 * 拆为 4 枚低噪 1px 细线卡片，医生扫一眼即可定位“板子连没连、USB 插没插、瞬发在没在线”。
 */
@Composable
fun AirkeyHardwareBentoGrid(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    receiveEnabled: Boolean,
    scanning: Boolean = false,
    speedLevel: Int? = null,
    unicodeMode: Int? = null,
    logCount: Int? = null,
    logErrorCount: Int = 0,
    onClickLinkTile: (() -> Unit)? = null,
    onClickUsbTile: (() -> Unit)? = null,
    onClickBidirectionalTile: (() -> Unit)? = null,
    onClickFourthTile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isLight = cs.isLightSurface
    val safeFg = ExpressiveAccents.safeText(isLight)
    val cautionFg = ExpressiveAccents.cautionText(isLight)
    val isConnected = boardState.connected || phoneHidState.connected

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 第 1 行：无线链路 + USB 宿主机
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tile 1：蓝牙无线链路 + 实时信号波形
            AirkeyBentoTile(
                modifier = Modifier.weight(1f),
                onClick = onClickLinkTile
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "无线链路",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    Icon(
                        imageVector = when {
                            isConnected -> AirkeyIcons.BluetoothConnected
                            scanning -> AirkeyIcons.BluetoothSearching
                            else -> AirkeyIcons.Bluetooth
                        },
                        contentDescription = null,
                        tint = if (isConnected) safeFg else cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        boardState.connected -> shortenBoardLabel(boardState.deviceName)
                        phoneHidState.connected -> "蓝牙直连"
                        scanning -> "扫描中…"
                        else -> "未连接"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isConnected) safeFg else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        boardState.connected -> boardState.firmwareVersion?.let { "BLE · FW v$it" } ?: "ESP32-S3-Zero"
                        phoneHidState.connected -> phoneHidState.deviceName ?: "直连电脑 HID"
                        else -> "点击扫描或重连"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                LiveLinkWaveformStrip(
                    barColor = if (isConnected) ExpressiveAccents.Safe else cs.primary,
                    active = isConnected || scanning,
                    height = 18.dp
                )
            }

            // Tile 2：USB 挂载与宿主机 OS（USB 未插时自动柔和琥珀高亮提醒）
            val usbMissing = boardState.connected && boardState.usbMounted == false
            val hostOs = when {
                boardState.connected -> boardState.pcHelperOs ?: boardState.detectedHostOs
                phoneHidState.connected -> "BT"
                else -> null
            }
            val usbTitle = when {
                usbMissing -> "USB 未插"
                boardState.connected && boardState.usbMounted == true -> when (hostOs) {
                    "MAC" -> "macOS 已连"
                    "WIN" -> "Windows 已连"
                    else -> "USB 已挂载"
                }
                boardState.connected -> "USB 待确认"
                phoneHidState.connected -> "免 USB 直连"
                else -> "待接入电脑"
            }
            val usbSub = when {
                usbMissing -> "请将开发板插入电脑 USB 口"
                boardState.connected && boardState.supportsHookMode == true -> "支持 TEXTN + HOOK"
                boardState.connected && boardState.supportsHookMode == false -> "旧固件 · 仅 GBK"
                phoneHidState.connected -> "手机直接模拟蓝牙键盘"
                else -> "插好 USB 自动识别 Win/Mac"
            }
            AirkeyBentoTile(
                modifier = Modifier.weight(1f),
                highlightColor = if (usbMissing) ExpressiveAccents.Caution else null,
                onClick = onClickUsbTile
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "电脑接口",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (usbMissing) cautionFg else cs.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (usbMissing) AirkeyIcons.Warning else AirkeyIcons.Computer,
                        contentDescription = null,
                        tint = when {
                            usbMissing -> cautionFg
                            boardState.connected && boardState.usbMounted == true -> safeFg
                            else -> cs.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = usbTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        usbMissing -> cautionFg
                        boardState.connected && boardState.usbMounted == true -> safeFg
                        else -> cs.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = usbSub,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (usbMissing) cautionFg.copy(alpha = 0.9f) else cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 第 2 行：双向通道与瞬发 + 速度档位或运行日志
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tile 3：双向剪贴板 & 0.2s 瞬发状态
            val instantOnline = boardState.connected && boardState.pcPasteReady
            val biTitle = when {
                instantOnline -> "0.2s 瞬发"
                boardState.connected && boardState.clipboardSubscribed -> "双向已订阅"
                !receiveEnabled -> "单向键盘"
                boardState.connected -> "纯键盘模式"
                else -> "双向待机"
            }
            val biSub = when {
                instantOnline && boardState.pcHelperClipV2 -> "V2 384KB 压缩 · 3 车道图传"
                instantOnline -> "电脑助手在线 · 整段秒贴"
                boardState.connected && boardState.clipboardSubscribed -> "可收电脑图文 · 电脑助手未开"
                !receiveEnabled -> "已关闭 BLE 0x1237 回传"
                else -> "开电脑助手启用图文互传"
            }
            AirkeyBentoTile(
                modifier = Modifier.weight(1f),
                highlightColor = if (instantOnline) ExpressiveAccents.Safe else null,
                onClick = onClickBidirectionalTile
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "双向通道",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (instantOnline) safeFg else cs.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (instantOnline) AirkeyIcons.Bolt else AirkeyIcons.SyncAlt,
                        contentDescription = null,
                        tint = if (instantOnline || boardState.clipboardSubscribed) safeFg else cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = biTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (instantOnline || boardState.clipboardSubscribed) safeFg else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = biSub,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Tile 4：按场景自适应展示「打字速度弧表」或「运行诊断日志」
            if (logCount != null) {
                val hasErr = logErrorCount > 0
                AirkeyBentoTile(
                    modifier = Modifier.weight(1f),
                    highlightColor = if (hasErr) cs.error else null,
                    onClick = onClickFourthTile
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "运行诊断",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasErr) cs.error else cs.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (hasErr) AirkeyIcons.BugReport else AirkeyIcons.Article,
                            contentDescription = null,
                            tint = if (hasErr) cs.error else cs.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (hasErr) "${logErrorCount} 项异常" else "$logCount 条日志",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = if (hasErr) cs.error else cs.onSurface,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (hasErr) "点此查看并导出排障" else "双链路事件实时记录",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val safeSpeed = (speedLevel ?: TypingEngine.DEFAULT_SPEED_LEVEL).coerceIn(1, 10)
                val modeName = if (unicodeMode != null && TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK) {
                    "钩子翻译"
                } else {
                    "Win GBK"
                }
                AirkeyBentoTile(
                    modifier = Modifier.weight(1f),
                    onClick = onClickFourthTile
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "打字档位",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${safeSpeed} / 10",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = cs.onSurface
                            )
                        }
                        ArcMetricGauge(
                            progress = safeSpeed / 10f,
                            accentColor = cs.primary,
                            trackColor = cs.surfaceContainerHighest,
                            modifier = Modifier.size(40.dp),
                            strokeWidth = 4.dp
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "备用编码 · $modeName",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
