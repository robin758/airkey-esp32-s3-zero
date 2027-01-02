package com.hidble.phonekeyboard.ui.liquid.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.ui.expressive.ExpressivePalettes
import com.hidble.phonekeyboard.ui.expressive.isLightSurface
import com.hidble.phonekeyboard.ui.liquid.foundation.AirkeyTextSize
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidRenderingPolicy
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalGlassChromaticAberration
import com.hidble.phonekeyboard.ui.liquid.foundation.LocalRenderingPolicy

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }
val LocalIsAmoled = staticCompositionLocalOf { false }
val LocalTextScale = staticCompositionLocalOf { 1f }
val LocalForceDarkText = staticCompositionLocalOf { false }
val LocalForcedDarkColorScheme = staticCompositionLocalOf<ColorScheme?> { null }
val LocalAppColorScheme = staticCompositionLocalOf<ColorScheme?> { null }
val LocalAppIsDark = staticCompositionLocalOf { false }
val LocalSheetOverDarkScreen = staticCompositionLocalOf { false }
val LocalInsideGlassSheet = staticCompositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun scaledSp(size: Number): TextUnit = (size.toFloat() * LocalTextScale.current).sp

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * 对标 Apple HIG / Tailwind v4 / Linear / Radix 的 6 套现代明亮浅色主色（告别旧 M3 Tone-40 偏暗发闷色）：
 * 返回 (浅色主色, 调色板选择器浅光渐变高光色)。
 */
internal fun modernLiquidPaletteVisual(paletteId: String): Pair<Color, Color>? = when (paletteId) {
    "ocean" -> Color(0xFF0A84FF) to Color(0xFF64D2FF)   // 晴空海洋青（Apple HIG Blue）
    "orion" -> Color(0xFF5E6AD2) to Color(0xFFA5B4FC)   // 星辰柔靛蓝（Linear Indigo）
    "mint" -> Color(0xFF0D9488) to Color(0xFF5EEAD4)    // 清透薄荷青（Tailwind Teal）
    "forest" -> Color(0xFF22A06B) to Color(0xFF6EE7B7)  // 轻盈翡翠绿（Atlassian Emerald）
    "rose" -> Color(0xFFE5486D) to Color(0xFFFDA4AF)    // 明快晨玫瑰（Radix Coral Rose）
    "sunset" -> Color(0xFFF06A28) to Color(0xFFFDBA74)  // 阳光暖日落（Tailwind Warm Orange）
    else -> null
}

/**
 * GitHub Primer / Notion / Linear 风格反向柔白大底 + 轻雾卡浅色体系：
 * - 洁净柔白大底 #FAFBFC 搭配极淡轻雾卡片 #F2F4F8（彻底告别“灰墙贴死白砖”割裂感）；
 * - 纯白 #FFFFFF（surfaceBright）仅留给悬浮液态玻璃顶/底栏、大圆角弹出菜单与滑动胶囊，使玻璃成为全屏唯一浮起发光层；
 * - 采用现代明亮通透主色与轻盈浅色容器，告别旧 M3 Tone-40 深暗沉重色块。
 */
internal fun ColorScheme.withNeutralLightSurfaces(paletteId: String = ""): ColorScheme {
    val ink = Color(0xFF1F2328)
    val modernPrimary = modernLiquidPaletteVisual(paletteId)?.first ?: primary
    val softPrimaryContainer = lerp(modernPrimary, Color(0xFFF6F8FA), 0.87f)
    val deepOnPrimaryContainer = lerp(modernPrimary, ink, 0.36f)
    val softSecondaryContainer = lerp(modernPrimary, Color(0xFFF4F6F9), 0.90f)
    val deepOnSecondaryContainer = lerp(modernPrimary, ink, 0.42f)
    return copy(
        primary = modernPrimary,
        onPrimary = Color.White,
        primaryContainer = softPrimaryContainer,
        onPrimaryContainer = deepOnPrimaryContainer,
        secondaryContainer = softSecondaryContainer,
        onSecondaryContainer = deepOnSecondaryContainer,
        background = Color(0xFFFAFBFC),
        onBackground = ink,
        surface = Color(0xFFFAFBFC),
        onSurface = ink,
        surfaceVariant = Color(0xFFEAEFF5),
        onSurfaceVariant = Color(0xFF59636E),
        surfaceTint = modernPrimary,
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE1E6EE),
        surfaceContainerLowest = Color(0xFFF2F4F8),
        surfaceContainerLow = Color(0xFFF7F8FB),
        surfaceContainer = Color(0xFFEBEEF4),
        surfaceContainerHigh = Color(0xFFE3E7F0),
        surfaceContainerHighest = Color(0xFFD9DFE9),
        outline = Color(0xFF7D8794),
        outlineVariant = Color(0xFFD8DEE8),
        inverseSurface = Color(0xFF24292F),
        inverseOnSurface = Color(0xFFF6F8FA)
    )
}

/** 玻璃抽屉内表面色协调映射：浅色乳白玉壳体内嵌轻雾瓷面卡片，深色曜石壳体内嵌半透暗雾卡片 */
internal fun ColorScheme.harmonizedForGlassSheet(isDark: Boolean): ColorScheme = if (isDark) {
    copy(
        surfaceContainerLowest = Color(0xFF1F222B).copy(alpha = 0.72f),
        surfaceContainerLow = Color(0xFF262A35).copy(alpha = 0.68f),
        surfaceContainer = Color(0xFF2C313E).copy(alpha = 0.68f),
        surfaceContainerHigh = Color(0xFF333948).copy(alpha = 0.72f),
        outlineVariant = Color.White.copy(alpha = 0.14f)
    )
} else {
    copy(
        surfaceContainerLowest = Color(0xFFF1F4F8).copy(alpha = 0.88f),
        surfaceContainerLow = Color(0xFFF6F8FB).copy(alpha = 0.86f),
        surfaceContainer = Color(0xFFEBEEF4).copy(alpha = 0.86f),
        surfaceContainerHigh = Color(0xFFE4E8F0).copy(alpha = 0.86f),
        outlineVariant = Color(0xFFD5DCE6)
    )
}

/** 降低 40% 水波纹透明度，避免深色/OLED 界面点击出现突兀灰闪 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
private val SoftRippleConfiguration = RippleConfiguration(
    rippleAlpha = RippleAlpha(
        draggedAlpha = 0.06f,
        focusedAlpha = 0.04f,
        hoveredAlpha = 0.03f,
        pressedAlpha = 0.04f
    )
)

private val BaseAirkeyTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = fontSize * scale,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight
)

internal fun airkeyScaledTypography(scale: Float): Typography =
    if (scale == 1f) BaseAirkeyTypography
    else Typography(
        displayLarge = BaseAirkeyTypography.displayLarge.scaled(scale),
        displayMedium = BaseAirkeyTypography.displayMedium.scaled(scale),
        displaySmall = BaseAirkeyTypography.displaySmall.scaled(scale),
        headlineLarge = BaseAirkeyTypography.headlineLarge.scaled(scale),
        headlineMedium = BaseAirkeyTypography.headlineMedium.scaled(scale),
        headlineSmall = BaseAirkeyTypography.headlineSmall.scaled(scale),
        titleLarge = BaseAirkeyTypography.titleLarge.scaled(scale),
        titleMedium = BaseAirkeyTypography.titleMedium.scaled(scale),
        titleSmall = BaseAirkeyTypography.titleSmall.scaled(scale),
        bodyLarge = BaseAirkeyTypography.bodyLarge.scaled(scale),
        bodyMedium = BaseAirkeyTypography.bodyMedium.scaled(scale),
        bodySmall = BaseAirkeyTypography.bodySmall.scaled(scale),
        labelLarge = BaseAirkeyTypography.labelLarge.scaled(scale),
        labelMedium = BaseAirkeyTypography.labelMedium.scaled(scale),
        labelSmall = BaseAirkeyTypography.labelSmall.scaled(scale)
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AirkeyLiquidTheme(
    themeMode: Int = PcClipboardStore.THEME_LIGHT,
    paletteId: String = PcClipboardStore.DEFAULT_PALETTE_ID,
    dynamicColor: Boolean = false,
    liquidGlassEnabled: Boolean = true,
    renderingPolicy: LiquidRenderingPolicy = LiquidRenderingPolicy.Normal,
    chromaticAberration: Boolean = true,
    textSize: AirkeyTextSize = AirkeyTextSize.DEFAULT,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val colors = remember(themeMode, systemDark, paletteId, dynamicColor) {
        val resolved = ExpressivePalettes.resolveColorScheme(
            context = context,
            themeMode = themeMode,
            systemDark = systemDark,
            paletteId = paletteId,
            dynamicColor = dynamicColor
        )
        if (resolved.isLightSurface && !dynamicColor) resolved.withNeutralLightSurfaces(paletteId) else resolved
    }
    val forcedDarkScheme = remember(paletteId, dynamicColor, colors) {
        if (!colors.isLightSurface) {
            colors
        } else {
            ExpressivePalettes.resolveColorScheme(
                context = context,
                themeMode = PcClipboardStore.THEME_DARK,
                systemDark = true,
                paletteId = paletteId,
                dynamicColor = dynamicColor
            )
        }
    }
    val isLight = colors.isLightSurface
    val isDark = !isLight
    val isAmoled = themeMode == PcClipboardStore.THEME_OLED
    val typography = remember(textSize.scale) { airkeyScaledTypography(textSize.scale) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, isLight) {
            val activity = view.context.findActivity()
            if (activity is ComponentActivity) {
                val style = if (isLight) {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                }
                activity.enableEdgeToEdge(
                    statusBarStyle = style,
                    navigationBarStyle = style
                )
            } else if (activity != null) {
                val window = activity.window
                if (window != null) {
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = isLight
                    controller.isAppearanceLightNavigationBars = isLight
                }
            }
            onDispose { }
        }
    }

    val effectiveGlass = liquidGlassEnabled && renderingPolicy.liveGlass

    CompositionLocalProvider(
        LocalOverscrollFactory provides null,
        LocalTextScale provides textSize.scale
    ) {
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            typography = typography
        ) {
            CompositionLocalProvider(
                LocalRippleConfiguration provides SoftRippleConfiguration,
                LocalIsDarkTheme provides isDark,
                LocalIsAmoled provides isAmoled,
                LocalLiquidGlassEnabled provides effectiveGlass,
                LocalRenderingPolicy provides renderingPolicy,
                LocalGlassChromaticAberration provides chromaticAberration,
                LocalForcedDarkColorScheme provides forcedDarkScheme,
                LocalAppColorScheme provides colors,
                LocalAppIsDark provides isDark,
                content = content
            )
        }
    }
}

/** 浅色模式下为大图查看等沉浸式页面强制提供深色配色 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ForceDarkContent(content: @Composable () -> Unit) {
    val darkScheme = LocalForcedDarkColorScheme.current ?: MaterialTheme.colorScheme
    val textScale = LocalTextScale.current
    val typography = remember(textScale) { airkeyScaledTypography(textScale) }
    MaterialExpressiveTheme(
        colorScheme = darkScheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography
    ) {
        CompositionLocalProvider(
            LocalForceDarkText provides true,
            LocalIsDarkTheme provides true,
            LocalContentColor provides darkScheme.onSurfaceVariant,
            content = content
        )
    }
}

/**
 * 底部抽屉主题协调器：
 * 1. 从沉浸深色页弹出时自动恢复应用明暗主题，并标记 SheetOverDarkScreen；
 * 2. 开启实时玻璃时，为抽屉内部统一注入协调的半透明瓷面/曜石卡片色阶，消除“灰玻璃套死白块”割裂感。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SheetTheme(
    glassActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val forcedFromDark = LocalForceDarkText.current
    val baseScheme = if (forcedFromDark) {
        LocalAppColorScheme.current ?: MaterialTheme.colorScheme
    } else {
        MaterialTheme.colorScheme
    }
    val resolvedIsDark = if (forcedFromDark) LocalAppIsDark.current else LocalIsDarkTheme.current
    val effectiveScheme = remember(baseScheme, glassActive, resolvedIsDark) {
        if (glassActive) baseScheme.harmonizedForGlassSheet(resolvedIsDark) else baseScheme
    }
    val textScale = LocalTextScale.current
    val typography = remember(textScale) { airkeyScaledTypography(textScale) }
    MaterialExpressiveTheme(
        colorScheme = effectiveScheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography
    ) {
        CompositionLocalProvider(
            LocalForceDarkText provides false,
            LocalSheetOverDarkScreen provides forcedFromDark,
            LocalInsideGlassSheet provides true,
            LocalIsDarkTheme provides resolvedIsDark,
            LocalContentColor provides effectiveScheme.onSurface,
            content = content
        )
    }
}
