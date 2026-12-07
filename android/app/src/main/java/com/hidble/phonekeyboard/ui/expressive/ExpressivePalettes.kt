package com.hidble.phonekeyboard.ui.expressive

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.hidble.phonekeyboard.PcClipboardStore

data class ExpressivePalette(
    val id: String,
    val name: String,
    val previewSeed: Color,
    val previewAccent: Color,
    val light: ColorScheme,
    val dark: ColorScheme,
    val dusk: ColorScheme,
    val oled: ColorScheme
) {
    fun schemeFor(effectiveMode: Int): ColorScheme = when (effectiveMode) {
        PcClipboardStore.THEME_DUSK -> dusk
        PcClipboardStore.THEME_DARK -> dark
        PcClipboardStore.THEME_OLED -> oled
        else -> light
    }
}

/** 语义状态色（连接成功 / 警告 / 急停红 / 分类点缀色） */
object ExpressiveAccents {
    val Safe = Color(0xFF10B981)
    val Caution = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val Ocean = Color(0xFF0284C7)
    val Indigo = Color(0xFF6366F1)
    val Teal = Color(0xFF14B8A6)
    val Purple = Color(0xFFA855F7)
    val Orange = Color(0xFFF97316)
    val Pink = Color(0xFFEC4899)
    val Green = Color(0xFF22C55E)
    val Sky = Color(0xFF38BDF8)

    /** 浅色背景下 WCAG AA ≥ 4.5:1 对比度的语义文字色（深色背景保留高饱和亮色） */
    fun safeText(isLightSurface: Boolean): Color = if (isLightSurface) Color(0xFF047857) else Safe
    fun cautionText(isLightSurface: Boolean): Color = if (isLightSurface) Color(0xFFB45309) else Caution
}

private fun ColorScheme.toDusk(
    bg: Color = lerp(surface, onSurface, 0.07f)
): ColorScheme {
    fun lift(c: Color, k: Float) = lerp(c, onSurface, k)
    return copy(
        background = bg,
        surface = bg,
        surfaceDim = bg,
        surfaceContainerLowest = lift(surfaceContainerLowest, 0.05f),
        surfaceContainerLow = lift(surfaceContainerLow, 0.08f),
        surfaceContainer = lift(surfaceContainer, 0.09f),
        surfaceContainerHigh = lift(surfaceContainerHigh, 0.10f),
        surfaceContainerHighest = lift(surfaceContainerHighest, 0.12f),
        surfaceVariant = lift(surfaceVariant, 0.11f),
        surfaceBright = lift(surfaceBright, 0.12f)
    )
}

private fun ColorScheme.toOled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0D10),
    surfaceContainer = Color(0xFF12161A),
    surfaceContainerHigh = Color(0xFF191E24),
    surfaceContainerHighest = Color(0xFF21272E),
    surfaceVariant = Color(0xFF21272E),
    surfaceBright = Color(0xFF2B3138)
)

/* ==================== 1. Ocean 海洋青（默认首屏调色板） ==================== */
private val OceanLight = lightColorScheme(
    primary = Color(0xFF006591),
    onPrimary = Color(0xFFF5FAFF),
    primaryContainer = Color(0xFFC9E6FF),
    onPrimaryContainer = Color(0xFF00324B),
    inversePrimary = Color(0xFF89CEFF),
    secondary = Color(0xFF476074),
    onSecondary = Color(0xFFF5FAFF),
    secondaryContainer = Color(0xFFD6E7F6),
    onSecondaryContainer = Color(0xFF273E50),
    tertiary = Color(0xFF0B7285),
    onTertiary = Color(0xFFF2FDFF),
    tertiaryContainer = Color(0xFFC5F2FA),
    onTertiaryContainer = Color(0xFF003640),
    background = Color(0xFFF6F9FC),
    onBackground = Color(0xFF18222B),
    surface = Color(0xFFF6F9FC),
    onSurface = Color(0xFF18222B),
    surfaceVariant = Color(0xFFDCE6F0),
    onSurfaceVariant = Color(0xFF4B5B69),
    surfaceTint = Color(0xFF006591),
    inverseSurface = Color(0xFF1B242C),
    inverseOnSurface = Color(0xFFEAF1F8),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF728392),
    outlineVariant = Color(0xFFC1D0DD),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF6F9FC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF4F9),
    surfaceContainer = Color(0xFFE7EFF6),
    surfaceContainerHigh = Color(0xFFDFEAf2),
    surfaceContainerHighest = Color(0xFFD6E2EC),
    surfaceDim = Color(0xFFD2DDE7)
)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF89CEFF),
    onPrimary = Color(0xFF00344E),
    primaryContainer = Color(0xFF004C6F),
    onPrimaryContainer = Color(0xFFC9E6FF),
    inversePrimary = Color(0xFF006591),
    secondary = Color(0xFFB1CADE),
    onSecondary = Color(0xFF1D3344),
    secondaryContainer = Color(0xFF263E4F),
    onSecondaryContainer = Color(0xFFD0E5F7),
    tertiary = Color(0xFF7ADCEF),
    onTertiary = Color(0xFF003640),
    tertiaryContainer = Color(0xFF004F5C),
    onTertiaryContainer = Color(0xFFC5F2FA),
    background = Color(0xFF0B1014),
    onBackground = Color(0xFFDFE7EF),
    surface = Color(0xFF0B1014),
    onSurface = Color(0xFFDFE7EF),
    surfaceVariant = Color(0xFF202830),
    onSurfaceVariant = Color(0xFFA2B1BE),
    surfaceTint = Color(0xFF89CEFF),
    inverseSurface = Color(0xFFF6F9FC),
    inverseOnSurface = Color(0xFF24303A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF6F7D8A),
    outlineVariant = Color(0xFF394652),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF28323B),
    surfaceContainerLowest = Color(0xFF060A0D),
    surfaceContainerLow = Color(0xFF10171D),
    surfaceContainer = Color(0xFF151D24),
    surfaceContainerHigh = Color(0xFF1C252E),
    surfaceContainerHighest = Color(0xFF242F39),
    surfaceDim = Color(0xFF0B1014)
)

private val OceanPalette = ExpressivePalette(
    id = "ocean",
    name = "海洋青",
    previewSeed = Color(0xFF006591),
    previewAccent = Color(0xFF7ADCEF),
    light = OceanLight,
    dark = OceanDark,
    dusk = OceanDark.copy(
        background = Color(0xFF13212B),
        surface = Color(0xFF13212B),
        surfaceDim = Color(0xFF13212B),
        surfaceBright = Color(0xFF3E4E5A),
        surfaceContainerLowest = Color(0xFF0B1923),
        surfaceContainerLow = Color(0xFF192833),
        surfaceContainer = Color(0xFF20303B),
        surfaceContainerHigh = Color(0xFF293946),
        surfaceContainerHighest = Color(0xFF314250),
        surfaceVariant = Color(0xFF314250),
        onSurfaceVariant = Color(0xFFAEC3D5),
        outlineVariant = Color(0xFF3E5364)
    ),
    oled = OceanDark.toOled()
)

/* ==================== 2. Orion 靛紫 ==================== */
private val OrionLight = lightColorScheme(
    primary = Color(0xFF4B50D6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1E0FF),
    onPrimaryContainer = Color(0xFF16166A),
    inversePrimary = Color(0xFFBFC2FF),
    secondary = Color(0xFF5A5D7A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E0F9),
    onSecondaryContainer = Color(0xFF242742),
    tertiary = Color(0xFF7A4B77),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD6F8),
    onTertiaryContainer = Color(0xFF3A1239),
    background = Color(0xFFF9F8FF),
    onBackground = Color(0xFF1B1B24),
    surface = Color(0xFFF9F8FF),
    onSurface = Color(0xFF1B1B24),
    surfaceVariant = Color(0xFFE3E1F0),
    onSurfaceVariant = Color(0xFF4C4C5E),
    surfaceTint = Color(0xFF4B50D6),
    inverseSurface = Color(0xFF2D2D38),
    inverseOnSurface = Color(0xFFF2F0FA),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF77778A),
    outlineVariant = Color(0xFFC7C6D9),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF9F8FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F1FC),
    surfaceContainer = Color(0xFFECEAF7),
    surfaceContainerHigh = Color(0xFFE5E3F2),
    surfaceContainerHighest = Color(0xFFDFDDEC),
    surfaceDim = Color(0xFFD9D8E6)
)

private val OrionDark = darkColorScheme(
    primary = Color(0xFFBFC2FF),
    onPrimary = Color(0xFF1A1E8A),
    primaryContainer = Color(0xFF3438B4),
    onPrimaryContainer = Color(0xFFE1E0FF),
    inversePrimary = Color(0xFF4B50D6),
    secondary = Color(0xFFC3C4E0),
    onSecondary = Color(0xFF2C2F49),
    secondaryContainer = Color(0xFF3E415D),
    onSecondaryContainer = Color(0xFFE0E0F9),
    tertiary = Color(0xFFEBB4E4),
    onTertiary = Color(0xFF481E47),
    tertiaryContainer = Color(0xFF61345F),
    onTertiaryContainer = Color(0xFFFFD6F8),
    background = Color(0xFF0E0E15),
    onBackground = Color(0xFFE4E2EE),
    surface = Color(0xFF0E0E15),
    onSurface = Color(0xFFE4E2EE),
    surfaceVariant = Color(0xFF242433),
    onSurfaceVariant = Color(0xFFA7A6BA),
    surfaceTint = Color(0xFFBFC2FF),
    inverseSurface = Color(0xFFF9F8FF),
    inverseOnSurface = Color(0xFF2B2B36),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF727285),
    outlineVariant = Color(0xFF3F3F52),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2C2C3A),
    surfaceContainerLowest = Color(0xFF09090F),
    surfaceContainerLow = Color(0xFF14141E),
    surfaceContainer = Color(0xFF1A1A26),
    surfaceContainerHigh = Color(0xFF222230),
    surfaceContainerHighest = Color(0xFF2A2A3B),
    surfaceDim = Color(0xFF0E0E15)
)

private val OrionPalette = ExpressivePalette(
    id = "orion",
    name = "星辰靛",
    previewSeed = Color(0xFF5B5FE8),
    previewAccent = Color(0xFFBFC2FF),
    light = OrionLight,
    dark = OrionDark,
    dusk = OrionDark.toDusk(Color(0xFF191928)),
    oled = OrionDark.toOled()
)

/* ==================== 3. Mint 薄荷青 ==================== */
private val MintLight = lightColorScheme(
    primary = Color(0xFF006B60),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB6F3E8),
    onPrimaryContainer = Color(0xFF003730),
    inversePrimary = Color(0xFF76DACB),
    secondary = Color(0xFF47635E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE9E3),
    onSecondaryContainer = Color(0xFF1F3B36),
    tertiary = Color(0xFF3A6282),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCBE6FF),
    onTertiaryContainer = Color(0xFF0A324E),
    background = Color(0xFFF4FBF9),
    onBackground = Color(0xFF172220),
    surface = Color(0xFFF4FBF9),
    onSurface = Color(0xFF172220),
    surfaceVariant = Color(0xFFD9EAE6),
    onSurfaceVariant = Color(0xFF485C58),
    surfaceTint = Color(0xFF006B60),
    inverseSurface = Color(0xFF1F2B29),
    inverseOnSurface = Color(0xFFEAF6F3),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF6F8480),
    outlineVariant = Color(0xFFBDD2CD),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF4FBF9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECF6F3),
    surfaceContainer = Color(0xFFE4F1ED),
    surfaceContainerHigh = Color(0xFFDCEBE7),
    surfaceContainerHighest = Color(0xFFD4E5E0),
    surfaceDim = Color(0xFFCEDFD9)
)

private val MintDark = darkColorScheme(
    primary = Color(0xFF76DACB),
    onPrimary = Color(0xFF003730),
    primaryContainer = Color(0xFF005047),
    onPrimaryContainer = Color(0xFFB6F3E8),
    inversePrimary = Color(0xFF006B60),
    secondary = Color(0xFFB0CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF2D4A45),
    onSecondaryContainer = Color(0xFFCDE9E3),
    tertiary = Color(0xFFA5CBEF),
    onTertiary = Color(0xFF0C3450),
    tertiaryContainer = Color(0xFF224B68),
    onTertiaryContainer = Color(0xFFCBE6FF),
    background = Color(0xFF0B1211),
    onBackground = Color(0xFFDEEAE7),
    surface = Color(0xFF0B1211),
    onSurface = Color(0xFFDEEAE7),
    surfaceVariant = Color(0xFF1F2C2A),
    onSurfaceVariant = Color(0xFFA0B4B0),
    surfaceTint = Color(0xFF76DACB),
    inverseSurface = Color(0xFFF4FBF9),
    inverseOnSurface = Color(0xFF222E2C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF6D807C),
    outlineVariant = Color(0xFF394B48),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF273532),
    surfaceContainerLowest = Color(0xFF060C0B),
    surfaceContainerLow = Color(0xFF101918),
    surfaceContainer = Color(0xFF15201E),
    surfaceContainerHigh = Color(0xFF1C2927),
    surfaceContainerHighest = Color(0xFF23322F),
    surfaceDim = Color(0xFF0B1211)
)

private val MintPalette = ExpressivePalette(
    id = "mint",
    name = "薄荷青",
    previewSeed = Color(0xFF0D9488),
    previewAccent = Color(0xFF76DACB),
    light = MintLight,
    dark = MintDark,
    dusk = MintDark.toDusk(Color(0xFF142422)),
    oled = MintDark.toOled()
)

/* ==================== 4. Forest 森林绿 ==================== */
private val ForestLight = lightColorScheme(
    primary = Color(0xFF196D33),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA8F3B0),
    onPrimaryContainer = Color(0xFF003913),
    inversePrimary = Color(0xFF87D991),
    secondary = Color(0xFF4D654E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0EAD0),
    onSecondaryContainer = Color(0xFF1C351E),
    tertiary = Color(0xFF2F6575),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC2EAF9),
    onTertiaryContainer = Color(0xFF003542),
    background = Color(0xFFF7FAF3),
    onBackground = Color(0xFF1D241C),
    surface = Color(0xFFF7FAF3),
    onSurface = Color(0xFF1D241C),
    surfaceVariant = Color(0xFFDDE6D9),
    onSurfaceVariant = Color(0xFF4D5A4C),
    surfaceTint = Color(0xFF196D33),
    inverseSurface = Color(0xFF252D24),
    inverseOnSurface = Color(0xFFEDF5EA),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF748172),
    outlineVariant = Color(0xFFC0CCB9),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7FAF3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5EC),
    surfaceContainer = Color(0xFFE9F0E5),
    surfaceContainerHigh = Color(0xFFE2EADD),
    surfaceContainerHighest = Color(0xFFDBE4D6),
    surfaceDim = Color(0xFFD4DDD0)
)

private val ForestDark = darkColorScheme(
    primary = Color(0xFF87D991),
    onPrimary = Color(0xFF003913),
    primaryContainer = Color(0xFF005320),
    onPrimaryContainer = Color(0xFFA8F3B0),
    inversePrimary = Color(0xFF196D33),
    secondary = Color(0xFFB3CEB1),
    onSecondary = Color(0xFF203622),
    secondaryContainer = Color(0xFF344C36),
    onSecondaryContainer = Color(0xFFD0EAD0),
    tertiary = Color(0xFFA0CEE0),
    onTertiary = Color(0xFF003644),
    tertiaryContainer = Color(0xFF144D5D),
    onTertiaryContainer = Color(0xFFC2EAF9),
    background = Color(0xFF0C120D),
    onBackground = Color(0xFFE1EAE0),
    surface = Color(0xFF0C120D),
    onSurface = Color(0xFFE1EAE0),
    surfaceVariant = Color(0xFF222D23),
    onSurfaceVariant = Color(0xFFA4B3A4),
    surfaceTint = Color(0xFF87D991),
    inverseSurface = Color(0xFFF7FAF3),
    inverseOnSurface = Color(0xFF263026),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF707F70),
    outlineVariant = Color(0xFF3D4B3E),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A362B),
    surfaceContainerLowest = Color(0xFF070C08),
    surfaceContainerLow = Color(0xFF111912),
    surfaceContainer = Color(0xFF172018),
    surfaceContainerHigh = Color(0xFF1E291F),
    surfaceContainerHighest = Color(0xFF263227),
    surfaceDim = Color(0xFF0C120D)
)

private val ForestPalette = ExpressivePalette(
    id = "forest",
    name = "森林绿",
    previewSeed = Color(0xFF196D33),
    previewAccent = Color(0xFF87D991),
    light = ForestLight,
    dark = ForestDark,
    dusk = ForestDark.toDusk(Color(0xFF162418)),
    oled = ForestDark.toOled()
)

/* ==================== 5. Rose 晨玫瑰 ==================== */
private val RoseLight = lightColorScheme(
    primary = Color(0xFFAD2E56),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9E2),
    onPrimaryContainer = Color(0xFF3E001A),
    inversePrimary = Color(0xFFFFB1C7),
    secondary = Color(0xFF74565F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9E2),
    onSecondaryContainer = Color(0xFF2B151C),
    tertiary = Color(0xFF7C5635),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCC0),
    onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFFFF8F8),
    onBackground = Color(0xFF22191C),
    surface = Color(0xFFFFF8F8),
    onSurface = Color(0xFF22191C),
    surfaceVariant = Color(0xFFF3DDE2),
    onSurfaceVariant = Color(0xFF564247),
    surfaceTint = Color(0xFFAD2E56),
    inverseSurface = Color(0xFF35292C),
    inverseOnSurface = Color(0xFFFBEEF1),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF857177),
    outlineVariant = Color(0xFFD8C1C6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8F8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF0F3),
    surfaceContainer = Color(0xFFF7E9EC),
    surfaceContainerHigh = Color(0xFFF1E2E6),
    surfaceContainerHighest = Color(0xFFEBDCE0),
    surfaceDim = Color(0xFFE5D6DA)
)

private val RoseDark = darkColorScheme(
    primary = Color(0xFFFFB1C7),
    onPrimary = Color(0xFF650028),
    primaryContainer = Color(0xFF8B133D),
    onPrimaryContainer = Color(0xFFFFD9E2),
    inversePrimary = Color(0xFFAD2E56),
    secondary = Color(0xFFE2BDC6),
    onSecondary = Color(0xFF422931),
    secondaryContainer = Color(0xFF5A3F47),
    onSecondaryContainer = Color(0xFFFFD9E2),
    tertiary = Color(0xFFEFBD94),
    onTertiary = Color(0xFF48290C),
    tertiaryContainer = Color(0xFF623F20),
    onTertiaryContainer = Color(0xFFFFDCC0),
    background = Color(0xFF150E10),
    onBackground = Color(0xFFEDE0E3),
    surface = Color(0xFF150E10),
    onSurface = Color(0xFFEDE0E3),
    surfaceVariant = Color(0xFF312428),
    onSurfaceVariant = Color(0xFFC2ABB1),
    surfaceTint = Color(0xFFFFB1C7),
    inverseSurface = Color(0xFFFFF8F8),
    inverseOnSurface = Color(0xFF322629),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF89747A),
    outlineVariant = Color(0xFF503E43),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF392B2F),
    surfaceContainerLowest = Color(0xFF0F090B),
    surfaceContainerLow = Color(0xFF1C1417),
    surfaceContainer = Color(0xFF231A1D),
    surfaceContainerHigh = Color(0xFF2B2125),
    surfaceContainerHighest = Color(0xFF34292D),
    surfaceDim = Color(0xFF150E10)
)

private val RosePalette = ExpressivePalette(
    id = "rose",
    name = "晨玫瑰",
    previewSeed = Color(0xFFCA3C66),
    previewAccent = Color(0xFFFFB1C7),
    light = RoseLight,
    dark = RoseDark,
    dusk = RoseDark.toDusk(Color(0xFF26181D)),
    oled = RoseDark.toOled()
)

/* ==================== 6. Sunset 暖日落 ==================== */
private val SunsetLight = lightColorScheme(
    primary = Color(0xFFA04700),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBC5),
    onPrimaryContainer = Color(0xFF361300),
    inversePrimary = Color(0xFFFFB68B),
    secondary = Color(0xFF765847),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBC5),
    onSecondaryContainer = Color(0xFF2B1609),
    tertiary = Color(0xFF626033),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9E5AC),
    onTertiaryContainer = Color(0xFF1E1C00),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF231A14),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF231A14),
    surfaceVariant = Color(0xFFF4DFD4),
    onSurfaceVariant = Color(0xFF544339),
    surfaceTint = Color(0xFFA04700),
    inverseSurface = Color(0xFF362B24),
    inverseOnSurface = Color(0xFFFBEEE7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF867268),
    outlineVariant = Color(0xFFD8C2B7),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8F5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF1EA),
    surfaceContainer = Color(0xFFF7EAE2),
    surfaceContainerHigh = Color(0xFFF1E3DA),
    surfaceContainerHighest = Color(0xFFEBDCD3),
    surfaceDim = Color(0xFFE5D6CD)
)

private val SunsetDark = darkColorScheme(
    primary = Color(0xFFFFB68B),
    onPrimary = Color(0xFF562200),
    primaryContainer = Color(0xFF7A3400),
    onPrimaryContainer = Color(0xFFFFDBC5),
    inversePrimary = Color(0xFFA04700),
    secondary = Color(0xFFE5BFA9),
    onSecondary = Color(0xFF432B1D),
    secondaryContainer = Color(0xFF5C4131),
    onSecondaryContainer = Color(0xFFFFDBC5),
    tertiary = Color(0xFFCDC992),
    onTertiary = Color(0xFF333109),
    tertiaryContainer = Color(0xFF4A481E),
    onTertiaryContainer = Color(0xFFE9E5AC),
    background = Color(0xFF15100D),
    onBackground = Color(0xFFEEE0D8),
    surface = Color(0xFF15100D),
    onSurface = Color(0xFFEEE0D8),
    surfaceVariant = Color(0xFF322620),
    onSurfaceVariant = Color(0xFFC3AEA4),
    surfaceTint = Color(0xFFFFB68B),
    inverseSurface = Color(0xFFFFF8F5),
    inverseOnSurface = Color(0xFF332821),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8A776D),
    outlineVariant = Color(0xFF504037),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A2E27),
    surfaceContainerLowest = Color(0xFF0F0A08),
    surfaceContainerLow = Color(0xFF1D1612),
    surfaceContainer = Color(0xFF241C17),
    surfaceContainerHigh = Color(0xFF2D241E),
    surfaceContainerHighest = Color(0xFF362C26),
    surfaceDim = Color(0xFF15100D)
)

private val SunsetPalette = ExpressivePalette(
    id = "sunset",
    name = "暖日落",
    previewSeed = Color(0xFFD96514),
    previewAccent = Color(0xFFFFB68B),
    light = SunsetLight,
    dark = SunsetDark,
    dusk = SunsetDark.toDusk(Color(0xFF261C16)),
    oled = SunsetDark.toOled()
)

object ExpressivePalettes {
    val all: List<ExpressivePalette> = listOf(
        OceanPalette,
        OrionPalette,
        MintPalette,
        ForestPalette,
        RosePalette,
        SunsetPalette
    )

    fun byId(id: String): ExpressivePalette =
        all.firstOrNull { it.id == id } ?: OceanPalette

    fun resolveColorScheme(
        context: Context,
        themeMode: Int,
        systemDark: Boolean,
        paletteId: String,
        dynamicColor: Boolean
    ): ColorScheme {
        val effectiveMode = when (themeMode) {
            PcClipboardStore.THEME_SYSTEM ->
                if (systemDark) PcClipboardStore.THEME_DARK else PcClipboardStore.THEME_LIGHT
            else -> themeMode
        }
        val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (useDynamic) {
            return when (effectiveMode) {
                PcClipboardStore.THEME_LIGHT -> dynamicLightColorScheme(context)
                PcClipboardStore.THEME_DUSK -> dynamicDarkColorScheme(context).toDusk()
                PcClipboardStore.THEME_OLED -> dynamicDarkColorScheme(context).toOled()
                else -> dynamicDarkColorScheme(context)
            }
        }
        return byId(paletteId).schemeFor(effectiveMode)
    }
}
