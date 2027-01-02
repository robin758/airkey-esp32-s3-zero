package com.hidble.phonekeyboard.ui.expressive

import android.graphics.Matrix
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.hidble.phonekeyboard.BoardLinkSnapshot
import com.hidble.phonekeyboard.KeyboardSnapshot
import com.hidble.phonekeyboard.LiteConnectionMemory
import com.hidble.phonekeyboard.ReceivedClipboardItem
import com.hidble.phonekeyboard.TypingEngine
import com.hidble.phonekeyboard.clinical.RecordStage
import com.hidble.phonekeyboard.ui.liquid.components.GlassSettingGroup
import com.hidble.phonekeyboard.ui.liquid.components.LiquidGlassCapsuleDock
import com.hidble.phonekeyboard.ui.liquid.components.glassGroupBackground
import com.hidble.phonekeyboard.ui.liquid.components.glassGroupRowDivider
import com.hidble.phonekeyboard.ui.liquid.components.settingMatchesSearch
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalRenderingPolicy
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalScreenBackdrop
import com.hidble.phonekeyboard.ui.liquid.foundation.liquidGlass
import com.hidble.phonekeyboard.ui.liquid.theme.LocalLiquidGlassEnabled
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun expressiveTonalPair(accent: Color): Pair<Color, Color> {
    val light = MaterialTheme.colorScheme.isLightSurface
    return remember(accent, light) {
        val hsl = FloatArray(3).also { ColorUtils.colorToHSL(accent.toArgb(), it) }
        val container = Color.hsl(
            hue = hsl[0],
            saturation = (hsl[1] * 0.72f).coerceAtMost(0.75f),
            lightness = if (light) 0.91f else 0.24f
        )
        val content = Color.hsl(
            hue = hsl[0],
            saturation = hsl[1].coerceAtMost(0.82f),
            lightness = if (light) 0.30f else 0.84f
        )
        container to content
    }
}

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

    val expressiveMotion = LocalRenderingPolicy.current.expressiveMotion
    val spinAngleState: State<Float>? = if (slowSpin && expressiveMotion) {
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionTonalIcon(
    icon: ImageVector,
    accent: Color,
    shape: Shape = ExpressiveShapes.Cookie6Sided,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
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
 * 升级为 SimpMusic / Apple 风格通透分组卡片容器（20dp 圆角 + 0.5dp 缩进顶细线 + 自动搜索折叠）。
 */
@Composable
fun OrionSection(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSettingGroup(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        trailing = trailing,
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconAccent: Color = MaterialTheme.colorScheme.primary,
    iconShape: Shape = CircleShape,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    if (!settingMatchesSearch(title, subtitle.orEmpty())) return
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassGroupRowDivider(insetDp = if (icon != null) 68.dp else 16.dp)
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
            .padding(horizontal = 16.dp, vertical = 13.dp),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    iconAccent: Color,
    iconShape: Shape = CircleShape,
    enabled: Boolean = true
) {
    if (!settingMatchesSearch(title, subtitle)) return
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassGroupRowDivider(insetDp = 68.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                }
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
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
        targetValue = if (selected) 20.dp else 14.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "selectable_corner"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) {
            cs.primaryContainer.copy(alpha = if (cs.isLightSurface) 0.82f else 0.72f)
        } else {
            cs.surfaceContainerLowest
        },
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
        border = if (selected) {
            BorderStroke(1.4.dp, cs.primary.copy(alpha = 0.62f))
        } else {
            BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.36f))
        }
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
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
            shape = CircleShape,
            size = 44.dp,
            iconSize = 22.dp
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
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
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
                borderColor = ExpressiveAccents.Safe.copy(alpha = 0.30f)
            )
            false -> DualLinkDisplay(
                summaryLabel = "蓝牙已连 · USB 未插",
                dotColor = ExpressiveAccents.Caution,
                textColor = cautionFg,
                tintColor = ExpressiveAccents.Caution.copy(alpha = 0.14f),
                borderColor = ExpressiveAccents.Caution.copy(alpha = 0.42f)
            )
            null -> DualLinkDisplay(
                summaryLabel = if (boardState.clipboardSubscribed) "蓝牙 · 双向就绪" else "蓝牙已连",
                dotColor = ExpressiveAccents.Safe,
                textColor = safeFg,
                borderColor = ExpressiveAccents.Safe.copy(alpha = 0.30f)
            )
        }
        phoneHidState.connected -> DualLinkDisplay(
            summaryLabel = "手机蓝牙直连",
            dotColor = ExpressiveAccents.Safe,
            textColor = safeFg,
            borderColor = ExpressiveAccents.Safe.copy(alpha = 0.30f)
        )
        silentReconnecting -> DualLinkDisplay(
            summaryLabel = "硬件重连中…",
            dotColor = ExpressiveAccents.Caution,
            textColor = cautionFg,
            tintColor = ExpressiveAccents.Caution.copy(alpha = 0.12f),
            borderColor = ExpressiveAccents.Caution.copy(alpha = 0.34f)
        )
        else -> DualLinkDisplay(
            summaryLabel = if (remembered != null) "未连 · 点重连" else "未连接 · 点配对",
            dotColor = cs.outline,
            textColor = cs.onSurfaceVariant
        )
    }
}

/** 顶部连接状态胶囊：当提供同级 LocalScreenBackdrop 时呈现液态玻璃微折射质感 */
@Composable
fun DualLinkStatusPill(
    display: DualLinkDisplay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val screenBackdrop = LocalScreenBackdrop.current

    if (LocalLiquidGlassEnabled.current && screenBackdrop != null && display.tintColor == null) {
        Row(
            modifier = modifier
                .heightIn(min = 38.dp)
                .liquidGlass(backdrop = screenBackdrop, shape = CircleShape, pressedScale = 1.03f)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(display.dotColor)
            )
            Spacer(Modifier.width(8.dp))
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
                tint = cs.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp)
            )
        }
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier.heightIn(min = 38.dp),
            shape = CircleShape,
            color = display.tintColor ?: glassGroupBackground(),
            border = display.borderColor?.let { BorderStroke(1.dp, it) }
                ?: BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(display.dotColor)
                )
                Spacer(Modifier.width(8.dp))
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
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ClinicalStageTabRow(
    selectedStage: RecordStage,
    countForStage: (RecordStage) -> Int,
    onSelectStage: (RecordStage) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(cs.background.copy(alpha = 0.94f))
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RecordStage.entries.forEach { st ->
                val selected = selectedStage == st
                val count = countForStage(st)
                val pillBg by animateColorAsState(
                    targetValue = if (selected) cs.primary else cs.surfaceContainerLowest,
                    label = "stage_pill_bg_${st.id}"
                )
                val pillFg by animateColorAsState(
                    targetValue = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                    label = "stage_pill_fg_${st.id}"
                )
                Surface(
                    shape = CircleShape,
                    color = pillBg,
                    border = if (selected) null else BorderStroke(
                        0.75.dp,
                        cs.outlineVariant.copy(alpha = if (cs.isLightSurface) 0.55f else 0.28f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(CircleShape)
                        .selectable(
                            selected = selected,
                            role = Role.Tab
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectStage(st)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = st.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = pillFg,
                            maxLines = 1
                        )
                        if (count > 0) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) {
                                    cs.onPrimary.copy(alpha = 0.86f)
                                } else {
                                    cs.onSurfaceVariant.copy(alpha = 0.68f)
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

object LiteTabs {
    const val INPUT = 0
    const val PATIENTS = 1
    const val INBOX = 2
    const val SETTINGS = 3
}

/** 底部常驻悬浮液态滑动胶囊导航栏（委托至 LiquidGlassCapsuleDock） */
@Composable
fun OrionFloatingPillDock(
    selectedTab: Int,
    minimalMode: Boolean,
    hasUnreadInbox: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onPillMetricsChanged: (pillWidthPx: Int, pillTopFromBottomPx: Int) -> Unit = { _, _ -> }
) {
    LiquidGlassCapsuleDock(
        selectedTab = selectedTab,
        minimalMode = minimalMode,
        hasUnreadInbox = hasUnreadInbox,
        onSelectTab = onSelectTab,
        modifier = modifier,
        onPillMetricsChanged = onPillMetricsChanged
    )
}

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
    val screenBackdrop = LocalScreenBackdrop.current
    val isHookFallback = !pcPasteActive && TypingEngine.sanitizeMode(unicodeMode) == TypingEngine.MODE_HOOK
    val pillLabel = when {
        pcPasteActive -> "瞬发·${speedLevel}档"
        isHookFallback -> "兜底钩子·${speedLevel}档"
        else -> "GBK·${speedLevel}档"
    }
    val pillBg = when {
        pcPasteActive -> ExpressiveAccents.Safe.copy(alpha = 0.16f)
        isHookFallback -> ExpressiveAccents.Caution.copy(alpha = 0.22f)
        else -> glassGroupBackground()
    }
    val pillFg = when {
        pcPasteActive -> ExpressiveAccents.safeText(cs.isLightSurface)
        isHookFallback -> ExpressiveAccents.cautionText(cs.isLightSurface)
        else -> cs.onSurface
    }
    val pillBorder = when {
        pcPasteActive -> BorderStroke(1.dp, ExpressiveAccents.Safe.copy(alpha = 0.40f))
        isHookFallback -> BorderStroke(1.dp, ExpressiveAccents.Caution.copy(alpha = 0.54f))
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
        if (LocalLiquidGlassEnabled.current && screenBackdrop != null && !pcPasteActive && !isHookFallback) {
            Row(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .liquidGlass(backdrop = screenBackdrop, shape = CircleShape, pressedScale = 1.05f)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenQuickModeSheet()
                    }
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = pillIcon,
                    contentDescription = "快速切换模式与速度",
                    tint = cs.onSurfaceVariant,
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
        } else {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenQuickModeSheet()
                },
                shape = CircleShape,
                color = pillBg,
                border = pillBorder,
                modifier = Modifier.heightIn(min = 38.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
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
}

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
    val haptic = LocalHapticFeedback.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val (badgeText, badgeColor) = when {
        boardState.clipboardSubscribed -> (if (autoCopyEnabled) "自动复制" else "双向就绪") to ExpressiveAccents.safeText(cs.isLightSurface)
        boardState.connected && !receiveEnabled -> "已关接收" to ExpressiveAccents.cautionText(cs.isLightSurface)
        boardState.connected -> "单向固件" to cs.onSurfaceVariant
        else -> (if (receiveEnabled) "待连接" else "已关闭") to cs.onSurfaceVariant
    }

    Surface(
        onClick = onCardClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = glassGroupBackground()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val timeLabel = latest?.timestampMs?.takeIf { it > 0L }?.let {
                        timeFmt.format(Date(it))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (timeLabel != null) "来自电脑 · $timeLabel" else "来自电脑剪贴板",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = badgeColor,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = errorText ?: if (latest != null) {
                            if (latest.isImage) {
                                val sz = com.hidble.phonekeyboard.ClipboardImageHelper.formatSizeKb(latest.byteCount)
                                "高清图片 ($sz) · 共 $totalCount 条"
                            } else {
                                "${latest.text.length} 字 · 共 $totalCount 条"
                            }
                        } else {
                            "电脑按 Ctrl+Alt+C 或截屏回传文字与图片"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (errorText != null) cs.error else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (latest != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopy()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AirkeyIcons.ContentCopy,
                            contentDescription = if (latest.isImage) "复制图片" else "复制",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSecondaryAction()
                        },
                        shape = CircleShape,
                        color = cs.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (latest.isImage) AirkeyIcons.AutoAwesome else AirkeyIcons.EditNote,
                                contentDescription = if (latest.isImage) "AI 识图" else secondaryActionLabel,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (latest.isImage) "识图" else "填入",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (latest != null) {
                if (latest.isImage) {
                    InboxImageThumbnail(
                        item = latest,
                        maxEdgePx = 640,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text(
                        text = latest.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
