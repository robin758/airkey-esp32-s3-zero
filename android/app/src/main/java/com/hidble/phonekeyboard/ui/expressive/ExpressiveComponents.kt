package com.hidble.phonekeyboard.ui.expressive

import android.graphics.Matrix
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.LiteConnectionMemory
import androidx.core.graphics.ColorUtils
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath

/** Orion 招牌柔和马卡龙粉彩双色对：在浅色和深色主题下都清晰耐看 */
@Composable
fun expressiveTonalPair(accent: Color): Pair<Color, Color> {
    val hsl = FloatArray(3).also { ColorUtils.colorToHSL(accent.toArgb(), it) }
    val light = MaterialTheme.colorScheme.isLightSurface
    val container = Color.hsl(
        hue = hsl[0],
        saturation = (hsl[1] * 0.72f).coerceAtMost(0.75f),
        lightness = if (light) 0.90f else 0.24f
    )
    val content = Color.hsl(
        hue = hsl[0],
        saturation = hsl[1].coerceAtMost(0.82f),
        lightness = if (light) 0.30f else 0.84f
    )
    return container to content
}

/** 带弹簧按压反馈的点击修饰符（对齐 Orion Store springClick） */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.springClickable(
    shape: Shape = RoundedCornerShape(20.dp),
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "spring_scale"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .combinedClickable(
            interactionSource = source,
            indication = androidx.compose.foundation.LocalIndication.current,
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongClick
        )
}

/** 实时在两种 MaterialShapes 多边形之间平滑形变 */
class ExpressiveMorphShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = morph.toPath(progress)
        path.transform(Matrix().apply { setScale(size.width, size.height) })
        return Outline.Generic(path.asComposePath())
    }
}

/** Orion 同款状态形变徽章：状态切换时伴随 90° 弹簧形变，可选缓慢呼吸自转 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionMorphHero(
    shapes: List<RoundedPolygon>,
    stateIndex: Int,
    size: Dp,
    containerColor: Color,
    slowSpin: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var from by remember { mutableIntStateOf(stateIndex) }
    var to by remember { mutableIntStateOf(stateIndex) }
    val progress = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()

    LaunchedEffect(stateIndex) {
        if (stateIndex != to) {
            from = to
            to = stateIndex
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        }
    }

    val spinTransition = rememberInfiniteTransition(label = "hero_spin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_spin_angle"
    )

    val animatedColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "hero_color"
    )

    val morph = remember(from, to, shapes) {
        Morph(shapes[from.mod(shapes.size)], shapes[to.mod(shapes.size)])
    }
    val shape = ExpressiveMorphShape(morph, progress.value)

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = ((to + progress.value - 1f) * 90f) + if (slowSpin) spinAngle else 0f
                }
                .background(animatedColor, shape)
        )
        content()
    }
}

/** Orion 有机几何彩色图标底托（如 Cookie6Sided / Flower / Clover4Leaf / SoftBurst） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionTonalIcon(
    icon: ImageVector,
    accent: Color,
    shape: Shape = MaterialShapes.Cookie6Sided.toShape(),
    size: Dp = 42.dp,
    iconSize: Dp = 21.dp
) {
    val (bg, fg) = expressiveTonalPair(accent)
    Box(
        modifier = Modifier
            .size(size)
            .background(bg, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = fg
        )
    }
}

/**
 * Orion Store 标志性 28dp / 4dp 分段分组卡片容器。
 * 外层统一 28dp 大圆角裁剪，子项之间留 2dp 细缝，每条子项 4dp 微圆角。
 */
@Composable
fun OrionSection(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            trailing?.invoke()
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content
        )
    }
}

/** 分段卡片内的单行条目（4dp 微圆角，配合外层 28dp 自动形成首尾大圆角分段质感） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconAccent: Color = MaterialTheme.colorScheme.primary,
    iconShape: Shape = MaterialShapes.Cookie6Sided.toShape(),
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(cs.surfaceContainerLow)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            OrionTonalIcon(
                icon = icon,
                accent = iconAccent,
                shape = iconShape
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.45f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** 带 ✓/× 滑块图标的 Orion 开关行 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    iconAccent: Color,
    iconShape: Shape = MaterialShapes.Cookie6Sided.toShape(),
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    OrionRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconAccent = iconAccent,
        iconShape = iconShape,
        enabled = enabled,
        onClick = { onCheckedChange(!checked) }
    ) {
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(next)
            },
            thumbContent = {
                Icon(
                    imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        )
    }
}

/** Orion 可选中形变卡片：选中态圆角与容器色平滑弹簧过渡 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionSelectableCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 22.dp else 14.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "selectable_corner"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "selectable_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.onPrimaryContainer else cs.onSurface,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "selectable_fg"
    )
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier,
        shape = RoundedCornerShape(corner),
        color = bg,
        border = if (selected) BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.55f)) else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) fg.copy(alpha = 0.82f) else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

/** Orion Expressive 大主按钮（按压形变 + 内置 M3E LoadingIndicator） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tonal: Boolean = false,
    loading: Boolean = false,
    colors: ButtonColors? = null
) {
    val haptic = LocalHapticFeedback.current
    val h = ButtonDefaults.MediumContainerHeight
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            LoadingIndicator(
                modifier = Modifier.size(ButtonDefaults.iconSizeFor(h) + 6.dp),
                color = LocalContentColor.current
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.iconSizeFor(h))
            )
        }
        if (loading || icon != null) {
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(h)))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    val clickWithHaptic = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
    val m = modifier.heightIn(min = h)
    if (tonal) {
        FilledTonalButton(
            onClick = clickWithHaptic,
            modifier = m,
            enabled = enabled,
            shapes = ButtonDefaults.shapesFor(h),
            colors = colors ?: ButtonDefaults.filledTonalButtonColors(),
            contentPadding = ButtonDefaults.contentPaddingFor(h),
            content = content
        )
    } else {
        Button(
            onClick = clickWithHaptic,
            modifier = m,
            enabled = enabled,
            shapes = ButtonDefaults.shapesFor(h),
            colors = colors ?: ButtonDefaults.buttonColors(),
            contentPadding = ButtonDefaults.contentPaddingFor(h),
            content = content
        )
    }
}

/** 弹窗顶部曲奇图标 + 标题栏（对齐 Orion SheetTitle） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionSheetHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OrionTonalIcon(
            icon = icon,
            accent = accent,
            shape = MaterialShapes.Cookie6Sided.toShape(),
            size = 46.dp,
            iconSize = 23.dp
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/** Orion 9 瓣曲奇空状态占位 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OrionMorphHero(
            shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Flower),
            stateIndex = 0,
            size = 96.dp,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            slowSpin = true
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 顶部双链路展示模型：始终明确区分「手机↔硬件」与「硬件↔电脑」两段状态 */
data class DualLinkDisplay(
    val leftTitle: String,
    val leftStatus: String,
    val leftDotColor: Color,
    val leftTextColor: Color,
    val rightTitle: String,
    val rightStatus: String,
    val rightDotColor: Color,
    val rightTextColor: Color
)

fun resolveDualLinkDisplay(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    remembered: LiteConnectionMemory.Device?,
    silentReconnecting: Boolean,
    cs: androidx.compose.material3.ColorScheme
): DualLinkDisplay = when {
    boardState.connected -> {
        val (rightStatus, rightDot, rightText) = when (boardState.usbMounted) {
            true -> Triple(
                if (boardState.clipboardSubscribed) "USB 双向" else "USB 已连",
                ExpressiveAccents.Safe,
                ExpressiveAccents.Safe
            )
            false -> Triple(
                "USB 未插",
                ExpressiveAccents.Caution,
                ExpressiveAccents.Caution
            )
            null -> Triple(
                if (boardState.clipboardSubscribed) "双向就绪" else "状态未知",
                if (boardState.clipboardSubscribed) ExpressiveAccents.Safe else cs.outline,
                if (boardState.clipboardSubscribed) ExpressiveAccents.Safe else cs.onSurfaceVariant
            )
        }
        DualLinkDisplay(
            leftTitle = "手机↔硬件",
            leftStatus = "蓝牙已连",
            leftDotColor = ExpressiveAccents.Safe,
            leftTextColor = ExpressiveAccents.Safe,
            rightTitle = "硬件↔电脑",
            rightStatus = rightStatus,
            rightDotColor = rightDot,
            rightTextColor = rightText
        )
    }
    phoneHidState.connected -> DualLinkDisplay(
        leftTitle = "手机↔电脑",
        leftStatus = "直连已连",
        leftDotColor = ExpressiveAccents.Safe,
        leftTextColor = ExpressiveAccents.Safe,
        rightTitle = "硬件桥接",
        rightStatus = "未使用",
        rightDotColor = cs.outline,
        rightTextColor = cs.onSurfaceVariant
    )
    silentReconnecting -> DualLinkDisplay(
        leftTitle = "手机↔硬件",
        leftStatus = "重连中…",
        leftDotColor = ExpressiveAccents.Caution,
        leftTextColor = ExpressiveAccents.Caution,
        rightTitle = "硬件↔电脑",
        rightStatus = "待连硬件",
        rightDotColor = cs.outline,
        rightTextColor = cs.onSurfaceVariant
    )
    else -> DualLinkDisplay(
        leftTitle = "手机↔硬件",
        leftStatus = if (remembered != null) "未连·点重连" else "未连接",
        leftDotColor = cs.outline,
        leftTextColor = cs.onSurface,
        rightTitle = "硬件↔电脑",
        rightStatus = "待连硬件",
        rightDotColor = cs.outline,
        rightTextColor = cs.onSurfaceVariant
    )
}

/** 顶部双链路状态药丸（布局 A）：单行双层双段，左格手机↔硬件，右格硬件↔电脑 */
@Composable
fun DualLinkStatusPill(
    display: DualLinkDisplay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinkSegmentColumn(
                title = display.leftTitle,
                status = display.leftStatus,
                dotColor = display.leftDotColor,
                textColor = display.leftTextColor,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .padding(horizontal = 8.dp)
                    .width(1.dp)
                    .height(24.dp)
                    .background(cs.outlineVariant.copy(alpha = 0.65f))
            )
            LinkSegmentColumn(
                title = display.rightTitle,
                status = display.rightStatus,
                dotColor = display.rightDotColor,
                textColor = display.rightTextColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LinkSegmentColumn(
    title: String,
    status: String,
    dotColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp
            ),
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

object LiteTabs {
    const val INPUT = 0
    const val PATIENTS = 1
    const val INBOX = 2
    const val SETTINGS = 3
}

/** Orion 底部悬浮药丸导航栏（自动适配 4 Tab 临床分块模式 / 3 Tab 极简模式） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionFloatingPillDock(
    selectedTab: Int,
    minimalMode: Boolean,
    hasUnreadInbox: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val items = remember(minimalMode) {
        if (minimalMode) {
            listOf(
                Triple(LiteTabs.INPUT, "输入", Icons.Rounded.Keyboard),
                Triple(LiteTabs.INBOX, "收件箱", Icons.Rounded.Inbox),
                Triple(LiteTabs.SETTINGS, "设置", Icons.Rounded.Settings)
            )
        } else {
            listOf(
                Triple(LiteTabs.INPUT, "输入", Icons.Rounded.Keyboard),
                Triple(LiteTabs.PATIENTS, "患者", Icons.Rounded.FolderShared),
                Triple(LiteTabs.INBOX, "收件箱", Icons.Rounded.Inbox),
                Triple(LiteTabs.SETTINGS, "设置", Icons.Rounded.Settings)
            )
        }
    }

    val compact = !minimalMode

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = if (compact) 12.dp else 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = cs.primary.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.22f)
                ),
            shape = CircleShape,
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (idx, label, icon) ->
                    val selected = selectedTab == idx
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) cs.primaryContainer else Color.Transparent,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "dock_bg_$idx"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "dock_fg_$idx"
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(idx)
                                }
                            }
                            .padding(
                                horizontal = when {
                                    compact && selected -> 14.dp
                                    compact -> 11.dp
                                    selected -> 20.dp
                                    else -> 16.dp
                                },
                                vertical = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                            )
                            if (idx == LiteTabs.INBOX && hasUnreadInbox && !selected) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(ExpressiveAccents.Danger)
                                        .border(1.5.dp, cs.surfaceContainerHigh, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.width(if (compact) 5.dp else 7.dp))
                        Text(
                            text = label,
                            style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
