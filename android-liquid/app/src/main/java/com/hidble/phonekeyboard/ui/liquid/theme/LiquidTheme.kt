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

@Composable
@ReadOnlyComposable
fun scaledSp(size: Number): TextUnit = (size.toFloat() * LocalTextScale.current).sp

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * SimpMusic 同款中性灰浅色表面层（#FAFAFA 底面 + 纯白卡片浮层，消除浅色主题偏黄/偏冷底脏感，
 * 同时完整保留每套色板鲜明的 primary/secondary/tertiary 语义强调色）。
 */
internal fun ColorScheme.withNeutralLightSurfaces(): ColorScheme = copy(
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFFE4E4E7),
    onSurfaceVariant = Color(0xFF47474D),
    surfaceTint = primary,
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDADADE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F5F7),
    surfaceContainer = Color(0xFFEEEEF1),
    surfaceContainerHigh = Color(0xFFE8E8EC),
    surfaceContainerHighest = Color(0xFFE1E1E6),
    outline = Color(0xFF77777E),
    outlineVariant = Color(0xFFC7C7CE),
    inverseSurface = Color(0xFF2E2E32),
    inverseOnSurface = Color(0xFFF2F2F5)
)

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
        if (resolved.isLightSurface && !dynamicColor) resolved.withNeutralLightSurfaces() else resolved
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

/** 让从沉浸深色页弹出的底部弹框自动恢复应用自身明暗主题，并标记 SheetOverDarkScreen 调整浅色玻璃压暗 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SheetTheme(content: @Composable () -> Unit) {
    val appScheme = LocalAppColorScheme.current
    if (!LocalForceDarkText.current || appScheme == null) {
        content()
        return
    }
    val appIsDark = LocalAppIsDark.current
    val textScale = LocalTextScale.current
    val typography = remember(textScale) { airkeyScaledTypography(textScale) }
    MaterialExpressiveTheme(
        colorScheme = appScheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography
    ) {
        CompositionLocalProvider(
            LocalForceDarkText provides false,
            LocalSheetOverDarkScreen provides true,
            LocalIsDarkTheme provides appIsDark,
            LocalContentColor provides appScheme.onSurfaceVariant,
            content = content
        )
    }
}
