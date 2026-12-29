package com.hidble.phonekeyboard.ui.expressive

import android.graphics.Matrix
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.State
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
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
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.TypingEngine
import com.hidble.phonekeyboard.clinical.RecordStage
import androidx.core.graphics.ColorUtils
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Orion 招牌柔和马卡龙粉彩双色对：在浅色和深色主题下都清晰耐看（已按色值与明暗缓存） */
@Composable
fun expressiveTonalPair(accent: Color): Pair<Color, Color> {
    val light = MaterialTheme.colorScheme.isLightSurface
    return remember(accent, light) {
        val hsl = FloatArray(3).also { ColorUtils.colorToHSL(accent.toArgb(), it) }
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
        container to content
    }
}

/** 将 MaterialShapes 归一化多边形缓存为纯单例 Shape（零 @Composable 依赖，复用单位 Path） */
private class CachedPolygonShape(polygon: RoundedPolygon) : Shape {
    private val unitPath: android.graphics.Path = polygon.toPath()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val scaled = android.graphics.Path(unitPath)
        val matrix = Matrix()
        matrix.setScale(size.width, size.height)
        scaled.transform(matrix)
        return Outline.Generic(scaled.asComposePath())
    }
}

/** 全局缓存的 M3 Expressive 有机几何 Shape，避免重组期反复分配对象 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object ExpressiveShapes {
    val Cookie6Sided: Shape by lazy { CachedPolygonShape(MaterialShapes.Cookie6Sided) }
    val Cookie9Sided: Shape by lazy { CachedPolygonShape(MaterialShapes.Cookie9Sided) }
    val Flower: Shape by lazy { CachedPolygonShape(MaterialShapes.Flower) }
    val Clover4Leaf: Shape by lazy { CachedPolygonShape(MaterialShapes.Clover4Leaf) }
    val SoftBurst: Shape by lazy { CachedPolygonShape(MaterialShapes.SoftBurst) }
    val Pill: Shape by lazy { CachedPolygonShape(MaterialShapes.Pill) }
    val Sunny: Shape by lazy { CachedPolygonShape(MaterialShapes.Sunny) }
    val Gem: Shape by lazy { CachedPolygonShape(MaterialShapes.Gem) }
}

/** 实时在两种 MaterialShapes 多边形之间平滑形变（复用 Path 与 Matrix 减少帧内 GC 分配） */
class ExpressiveMorphShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    private val scratchPath = android.graphics.Path()
    private val scratchMatrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        scratchPath.rewind()
        morph.toPath(progress, scratchPath)
        scratchMatrix.reset()
        scratchMatrix.setScale(size.width, size.height)
        scratchPath.transform(scratchMatrix)
        return Outline.Generic(scratchPath.asComposePath())
    }
}

/** Orion 同款状态形变徽章：状态切换时伴随 90° 弹簧形变，缓慢自转仅在 graphicsLayer 绘制阶段读取，零 60fps 重组 */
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

    val spinAngleState: State<Float>? = if (slowSpin) {
        val spinTransition = rememberInfiniteTransition(label = "hero_spin")
        spinTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_spin_angle"
        )
    } else {
        null
    }

    val animatedColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "hero_color"
    )

    val morph = remember(from, to, shapes) {
        Morph(shapes[from.mod(shapes.size)], shapes[to.mod(shapes.size)])
    }
    val shape = remember(morph, progress.value) {
        ExpressiveMorphShape(morph, progress.value)
    }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = ((to + progress.value - 1f) * 90f) + (spinAngleState?.value ?: 0f)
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
    shape: Shape = ExpressiveShapes.Cookie6Sided,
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
    iconShape: Shape = ExpressiveShapes.Cookie6Sided,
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

/** 带 ✓/× 滑块图标的 Orion 开关行（单语义 toggleable 容器，避免无障碍双焦点冲突） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    iconAccent: Color,
    iconShape: Shape = ExpressiveShapes.Cookie6Sided,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(cs.surfaceContainerLow)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OrionTonalIcon(
            icon = icon,
            accent = iconAccent,
            shape = iconShape
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.45f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
            thumbContent = {
                Icon(
                    imageVector = if (checked) AirkeyIcons.Check else AirkeyIcons.Close,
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
    val cardShape = RoundedCornerShape(corner)
    Surface(
        modifier = modifier
            .clip(cardShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        shape = cardShape,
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
                        imageVector = AirkeyIcons.Check,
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
    colors: ButtonColors? = null,
    contentPadding: PaddingValues? = null
) {
    val haptic = LocalHapticFeedback.current
    val h = ButtonDefaults.MediumContainerHeight
    val resolvedPadding = contentPadding ?: ButtonDefaults.contentPaddingFor(h)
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
            softWrap = false,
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
            contentPadding = resolvedPadding,
            content = content
        )
    } else {
        Button(
            onClick = clickWithHaptic,
            modifier = m,
            enabled = enabled,
            shapes = ButtonDefaults.shapesFor(h),
            colors = colors ?: ButtonDefaults.buttonColors(),
            contentPadding = resolvedPadding,
            content = content
        )
    }
}

/** 统一收敛分裂 AI 按钮主文案：接力模式直显目标短名（去冗余「接力·」前缀），API 超长文案收敛为「AI 润色 / AI 生成」防止窄屏截断 */
internal fun resolveSplitAiButtonLabel(
    primaryLabel: String,
    loadingLabel: String,
    aiConfigured: Boolean,
    externalAiRelayTag: String?,
    loading: Boolean,
    unconfiguredLabel: String = "配置 AI"
): String = when {
    loading -> loadingLabel
    !externalAiRelayTag.isNullOrBlank() -> externalAiRelayTag.trim()
    !aiConfigured -> unconfiguredLabel
    primaryLabel.length <= 5 -> primaryLabel
    primaryLabel.contains("润色") -> "AI 润色"
    else -> "AI 生成"
}

/**
 * Material 3 Expressive 风格 AI 分裂按钮（56dp 高度，与 OrionActionButton 严格对齐）：
 * - 左主区：点击直达默认 AI（API 润色用 ✨，手机接力用 📱 + 简短目标名），长按也可打开切换面板；
 * - 右尾翼：2dp 分割缝 + ▾ 下拉箭头，单点打开手机 AI 接力 / 切 API 选择面板，彻底避免双图标撞车与文字截断。
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionAiSplitActionButton(
    primaryLabel: String,
    aiConfigured: Boolean,
    externalAiRelayTag: String?,
    loading: Boolean,
    enabled: Boolean,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    loadingLabel: String = "处理中…",
    pickerEnabled: Boolean = enabled,
    onOpenPicker: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val h = ButtonDefaults.MediumContainerHeight
    val isExternalRelay = !externalAiRelayTag.isNullOrBlank()
    val displayLabel = resolveSplitAiButtonLabel(
        primaryLabel = primaryLabel,
        loadingLabel = loadingLabel,
        aiConfigured = aiConfigured,
        externalAiRelayTag = externalAiRelayTag,
        loading = loading
    )
    val mainBg = if (enabled) cs.secondaryContainer else cs.onSurface.copy(alpha = 0.12f)
    val mainFg = if (enabled) cs.onSecondaryContainer else cs.onSurface.copy(alpha = 0.38f)
    val wingBg = if (pickerEnabled) cs.secondaryContainer else cs.onSurface.copy(alpha = 0.12f)
    val wingFg = if (pickerEnabled) cs.onSecondaryContainer else cs.onSurface.copy(alpha = 0.38f)

    val outerRadius = 28.dp
    val innerRadius = 6.dp
    val leftShape = if (onOpenPicker != null) {
        RoundedCornerShape(topStart = outerRadius, bottomStart = outerRadius, topEnd = innerRadius, bottomEnd = innerRadius)
    } else {
        CircleShape
    }
    val rightShape = RoundedCornerShape(topStart = innerRadius, bottomStart = innerRadius, topEnd = outerRadius, bottomEnd = outerRadius)

    Row(
        modifier = modifier.height(h),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = leftShape,
            color = mainBg,
            contentColor = mainFg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        enabled = enabled,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrimaryClick()
                        },
                        onLongClick = if (onOpenPicker != null && pickerEnabled) {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenPicker()
                            }
                        } else {
                            null
                        }
                    )
                    .padding(start = 12.dp, end = if (onOpenPicker != null) 8.dp else 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = mainFg
                    )
                } else {
                    Icon(
                        imageVector = if (isExternalRelay) AirkeyIcons.PhoneAndroid else AirkeyIcons.AutoAwesome,
                        contentDescription = null,
                        tint = mainFg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = mainFg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onOpenPicker != null) {
            Spacer(Modifier.width(2.dp))
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenPicker()
                },
                enabled = pickerEnabled,
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight(),
                shape = rightShape,
                color = wingBg,
                contentColor = wingFg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AirkeyIcons.KeyboardArrowDown,
                        contentDescription = "切换 AI 或选择手机 AI App",
                        tint = wingFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/** 紧凑型 AI 分裂按钮（34dp 高度，用于入院拆块与病程/评估/沟通生成横幅，避免双手机图标撞车） */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrionCompactAiSplitButton(
    primaryLabel: String,
    aiConfigured: Boolean,
    externalAiRelayTag: String?,
    enabled: Boolean,
    pickerEnabled: Boolean = enabled,
    containerColor: Color,
    contentColor: Color,
    disabledContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    disabledContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    unconfiguredLabel: String = "配置 AI",
    onPrimaryClick: () -> Unit,
    onOpenPicker: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val isExternalRelay = !externalAiRelayTag.isNullOrBlank()
    val displayLabel = resolveSplitAiButtonLabel(
        primaryLabel = primaryLabel,
        loadingLabel = primaryLabel,
        aiConfigured = aiConfigured,
        externalAiRelayTag = externalAiRelayTag,
        loading = false,
        unconfiguredLabel = unconfiguredLabel
    )
    val mainBg = if (enabled) containerColor else disabledContainerColor
    val mainFg = if (enabled) contentColor else disabledContentColor
    val wingBg = if (pickerEnabled) containerColor else disabledContainerColor
    val wingFg = if (pickerEnabled) contentColor else disabledContentColor

    val outerRadius = 18.dp
    val innerRadius = 4.dp
    val leftShape = if (onOpenPicker != null) {
        RoundedCornerShape(topStart = outerRadius, bottomStart = outerRadius, topEnd = innerRadius, bottomEnd = innerRadius)
    } else {
        CircleShape
    }
    val rightShape = RoundedCornerShape(topStart = innerRadius, bottomStart = innerRadius, topEnd = outerRadius, bottomEnd = outerRadius)

    Row(
        modifier = Modifier.height(34.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.fillMaxHeight(),
            shape = leftShape,
            color = mainBg,
            contentColor = mainFg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .combinedClickable(
                        enabled = enabled,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrimaryClick()
                        },
                        onLongClick = if (onOpenPicker != null && pickerEnabled) {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenPicker()
                            }
                        } else {
                            null
                        }
                    )
                    .padding(start = 11.dp, end = if (onOpenPicker != null) 8.dp else 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isExternalRelay) AirkeyIcons.PhoneAndroid else AirkeyIcons.AutoAwesome,
                    contentDescription = null,
                    tint = mainFg,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = mainFg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onOpenPicker != null) {
            Spacer(Modifier.width(2.dp))
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenPicker()
                },
                enabled = pickerEnabled,
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight(),
                shape = rightShape,
                color = wingBg,
                contentColor = wingFg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AirkeyIcons.KeyboardArrowDown,
                        contentDescription = "切换 AI 或选择手机 AI App",
                        tint = wingFg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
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
            shape = ExpressiveShapes.Cookie6Sided,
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
            slowSpin = false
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

/** 顶部链路状态展示模型：全状态统一纤薄单行（点击打开连接页查看双段诊断） */
data class DualLinkDisplay(
    val summaryLabel: String,
    val dotColor: Color,
    val textColor: Color,
    val tintColor: Color? = null,
    val borderColor: Color? = null
)

fun resolveDualLinkDisplay(
    boardState: BoardLinkSnapshot,
    phoneHidState: KeyboardSnapshot,
    remembered: LiteConnectionMemory.Device?,
    silentReconnecting: Boolean,
    cs: androidx.compose.material3.ColorScheme
): DualLinkDisplay {
    val safeFg = ExpressiveAccents.safeText(cs.isLightSurface)
    val cautionFg = ExpressiveAccents.cautionText(cs.isLightSurface)
    return when {
        boardState.connected -> when (boardState.usbMounted) {
            true -> DualLinkDisplay(
                summaryLabel = if (boardState.clipboardSubscribed) "蓝牙 · USB 双向" else "蓝牙 · USB 已连",
                dotColor = ExpressiveAccents.Safe,
                textColor = safeFg,
                borderColor = ExpressiveAccents.Safe.copy(alpha = 0.28f)
            )
            false -> DualLinkDisplay(
                summaryLabel = "蓝牙已连 · USB 未插",
                dotColor = ExpressiveAccents.Caution,
                textColor = cautionFg,
                tintColor = ExpressiveAccents.Caution.copy(alpha = 0.12f),
                borderColor = ExpressiveAccents.Caution.copy(alpha = 0.40f)
            )
            null -> DualLinkDisplay(
                summaryLabel = if (boardState.clipboardSubscribed) "蓝牙 · 双向就绪" else "蓝牙已连",
                dotColor = ExpressiveAccents.Safe,
                textColor = safeFg,
                borderColor = ExpressiveAccents.Safe.copy(alpha = 0.28f)
            )
        }
        phoneHidState.connected -> DualLinkDisplay(
            summaryLabel = "手机蓝牙直连",
            dotColor = ExpressiveAccents.Safe,
            textColor = safeFg,
            borderColor = ExpressiveAccents.Safe.copy(alpha = 0.28f)
        )
        silentReconnecting -> DualLinkDisplay(
            summaryLabel = "硬件重连中…",
            dotColor = ExpressiveAccents.Caution,
            textColor = cautionFg,
            tintColor = ExpressiveAccents.Caution.copy(alpha = 0.10f),
            borderColor = ExpressiveAccents.Caution.copy(alpha = 0.32f)
        )
        else -> DualLinkDisplay(
            summaryLabel = if (remembered != null) "未连 · 点重连" else "未连接 · 点配对",
            dotColor = cs.outline,
            textColor = cs.onSurfaceVariant
        )
    }
}

/** 顶部连接状态纤薄单行条（34dp）：全状态安静低噪，仅半连/重连异常轻亮警示色 */
@Composable
fun DualLinkStatusPill(
    display: DualLinkDisplay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 34.dp),
        shape = CircleShape,
        color = display.tintColor ?: cs.surfaceContainerLow,
        border = display.borderColor?.let { BorderStroke(1.dp, it) }
            ?: BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(display.dotColor)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = display.summaryLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = display.textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = AirkeyIcons.KeyboardArrowRight,
                contentDescription = "查看连接详情",
                tint = cs.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/**
 * 临床文书 M3 下划线标签栏（输入工作台与患者详情页共用）：
 * 彻底移除无意义的「全部」堆积视图，纯文字 + 底部 2.5dp 指示条，清晰区分导航与内容卡片。
 */
@Composable
fun ClinicalStageTabRow(
    selectedStage: RecordStage,
    countForStage: (RecordStage) -> Int,
    onSelectStage: (RecordStage) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = cs.background
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                RecordStage.entries.forEach { st ->
                    val selected = selectedStage == st
                    val count = countForStage(st)
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                            .selectable(
                                selected = selected,
                                role = Role.Tab
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectStage(st)
                            }
                            .padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.padding(top = 8.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) cs.primary else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                            if (count > 0) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) cs.primary.copy(alpha = 0.85f) else cs.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(if (selected) 26.dp else 0.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(if (selected) cs.primary else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = cs.outlineVariant.copy(alpha = 0.38f)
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
    modifier: Modifier = Modifier,
    onPillMetricsChanged: (pillWidthPx: Int, pillTopFromBottomPx: Int) -> Unit = { _, _ -> }
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density)
    val dockVerticalPadPx = with(density) { 12.dp.roundToPx() }
    var measuredPillWidthPx by remember { mutableIntStateOf(0) }
    var measuredPillHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(measuredPillWidthPx, measuredPillHeightPx, navBarBottomPx, dockVerticalPadPx) {
        if (measuredPillWidthPx > 0 && measuredPillHeightPx > 0) {
            onPillMetricsChanged(
                measuredPillWidthPx,
                navBarBottomPx + dockVerticalPadPx + measuredPillHeightPx
            )
        }
    }

    val items = remember(minimalMode) {
        if (minimalMode) {
            listOf(
                Triple(LiteTabs.INPUT, "输入", AirkeyIcons.Keyboard),
                Triple(LiteTabs.INBOX, "收件箱", AirkeyIcons.Inbox),
                Triple(LiteTabs.SETTINGS, "设置", AirkeyIcons.Settings)
            )
        } else {
            listOf(
                Triple(LiteTabs.INPUT, "输入", AirkeyIcons.Keyboard),
                Triple(LiteTabs.PATIENTS, "患者", AirkeyIcons.FolderShared),
                Triple(LiteTabs.INBOX, "收件箱", AirkeyIcons.Inbox),
                Triple(LiteTabs.SETTINGS, "设置", AirkeyIcons.Settings)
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
                .onSizeChanged { size ->
                    measuredPillWidthPx = size.width
                    measuredPillHeightPx = size.height
                }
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
                            .selectable(
                                selected = selected,
                                role = Role.Tab
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(idx)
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

/** 复用顶部纤薄状态栏：左单行连接状态，右模式与速度速切 */
@Composable
fun TopDualLinkBar(
    dualLink: DualLinkDisplay,
    unicodeMode: Int,
    speedLevel: Int,
    pcPasteActive: Boolean = false,
    onOpenConnection: () -> Unit,
    onOpenQuickModeSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val isHookFallback = !pcPasteActive && TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK
    val pillLabel = when {
        pcPasteActive -> "瞬发·${speedLevel}档"
        isHookFallback -> "兜底钩子·${speedLevel}档"
        else -> "GBK·${speedLevel}档"
    }
    val pillBg = when {
        pcPasteActive -> ExpressiveAccents.Safe.copy(alpha = 0.14f)
        isHookFallback -> ExpressiveAccents.Caution.copy(alpha = 0.20f)
        else -> cs.surfaceContainerLow
    }
    val pillFg = when {
        pcPasteActive -> ExpressiveAccents.safeText(cs.isLightSurface)
        isHookFallback -> ExpressiveAccents.cautionText(cs.isLightSurface)
        else -> cs.onSurface
    }
    val pillBorder = when {
        pcPasteActive -> BorderStroke(1.dp, ExpressiveAccents.Safe.copy(alpha = 0.38f))
        isHookFallback -> BorderStroke(1.dp, ExpressiveAccents.Caution.copy(alpha = 0.52f))
        else -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
    }
    val pillIcon = when {
        pcPasteActive -> AirkeyIcons.Bolt
        isHookFallback -> AirkeyIcons.Warning
        else -> AirkeyIcons.Tune
    }

    Row(
        modifier = modifier.fillMaxWidth(),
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
            shape = CircleShape,
            color = pillBg,
            border = pillBorder,
            modifier = Modifier.heightIn(min = 34.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = pillIcon,
                    contentDescription = "快速切换模式与速度",
                    tint = if (pcPasteActive || isHookFallback) pillFg else cs.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = pillFg,
                    maxLines = 1
                )
            }
        }
    }
}

/** 复用电脑剪贴板速览卡片（临床分块与极简模式共用，缓存日期格式化器） */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedClipboardMiniCard(
    boardState: BoardLinkSnapshot,
    receiveEnabled: Boolean,
    autoCopyEnabled: Boolean,
    latest: ReceivedClipboardItem?,
    totalCount: Int,
    errorText: String?,
    secondaryActionLabel: String,
    onCardClick: () -> Unit,
    onCopy: () -> Unit,
    onSecondaryAction: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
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
                    icon = AirkeyIcons.ContentCopy,
                    accent = if (boardState.clipboardSubscribed) ExpressiveAccents.Teal else cs.primary,
                    shape = ExpressiveShapes.Cookie6Sided,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    val timeLabel = latest?.timestampMs?.takeIf { it > 0L }?.let {
                        timeFmt.format(Date(it))
                    }
                    Text(
                        text = if (timeLabel != null) "来自电脑 · $timeLabel" else "来自电脑剪贴板",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = errorText ?: if (latest != null) {
                            if (latest.isImage) {
                                val sz = com.hidble.phonekeyboard.ClipboardImageHelper.formatSizeKb(latest.byteCount)
                                "高清图片 ($sz) · 共 $totalCount 条历史"
                            } else {
                                "${latest.text.length} 字 · 共 $totalCount 条历史"
                            }
                        } else {
                            "电脑按 Ctrl+Alt+C（Mac 按 Control+Option+C）传文字或截图"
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
                if (latest.isImage) {
                    InboxImageThumbnail(
                        item = latest,
                        maxEdgePx = 640,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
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
                }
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
                            Icon(AirkeyIcons.ContentCopy, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (latest.isImage) "复制图片" else "复制",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onPrimaryContainer
                            )
                        }
                    }
                    Surface(
                        onClick = onSecondaryAction,
                        shape = CircleShape,
                        color = cs.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (latest.isImage) AirkeyIcons.AutoAwesome else AirkeyIcons.EditNote,
                                contentDescription = null,
                                tint = cs.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (latest.isImage) "查看 / AI 识图" else secondaryActionLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
