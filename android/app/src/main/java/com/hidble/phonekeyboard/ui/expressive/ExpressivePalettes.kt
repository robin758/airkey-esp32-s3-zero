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

private fun ColorScheme.toDusk(bg: Color = lerp(surface, onSurface, 0.07f)): ColorScheme {
    fun lift(c: Color, k: Float) = lerp(c, onSurface, k)
    return copy(
        background = bg, surface = bg, surfaceDim = bg,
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
    background = Color.Black, surface = Color.Black, surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF0A0D10),
    surfaceContainer = Color(0xFF12161A), surfaceContainerHigh = Color(0xFF191E24),
    surfaceContainerHighest = Color(0xFF21272E), surfaceVariant = Color(0xFF21272E),
    surfaceBright = Color(0xFF2B3138)
)

/**
 * 紧凑表驱动调色板构造器（100% 比特级还原原 6 套 Light/Dark ColorScheme 色值）：
 * c[0..28] = primary, onPrimary, primaryContainer, onPrimaryContainer, inversePrimary,
 * secondary, onSecondary, secondaryContainer, onSecondaryContainer,
 * tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
 * bgSurface, onBgSurface, surfaceVariant, onSurfaceVariant, inverseSurface, inverseOnSurface,
 * outline, outlineVariant, surfaceBright, scLowest, scLow, sc, scHigh, scHighest, surfaceDim
 */
private fun buildScheme(dark: Boolean, c: LongArray): ColorScheme {
    fun k(i: Int) = Color(c[i])
    val err = Color(if (dark) 0xFFFFB4AB else 0xFFBA1A1A)
    val onErr = Color(if (dark) 0xFF690005 else 0xFFFFFFFF)
    val errC = Color(if (dark) 0xFF93000A else 0xFFFFDAD6)
    val onErrC = Color(if (dark) 0xFFFFDAD6 else 0xFF410002)
    return if (dark) {
        darkColorScheme(
            primary = k(0), onPrimary = k(1), primaryContainer = k(2), onPrimaryContainer = k(3), inversePrimary = k(4),
            secondary = k(5), onSecondary = k(6), secondaryContainer = k(7), onSecondaryContainer = k(8),
            tertiary = k(9), onTertiary = k(10), tertiaryContainer = k(11), onTertiaryContainer = k(12),
            background = k(13), onBackground = k(14), surface = k(13), onSurface = k(14),
            surfaceVariant = k(15), onSurfaceVariant = k(16), surfaceTint = k(0),
            inverseSurface = k(17), inverseOnSurface = k(18),
            error = err, onError = onErr, errorContainer = errC, onErrorContainer = onErrC,
            outline = k(19), outlineVariant = k(20), scrim = Color.Black,
            surfaceBright = k(21), surfaceContainerLowest = k(22), surfaceContainerLow = k(23),
            surfaceContainer = k(24), surfaceContainerHigh = k(25), surfaceContainerHighest = k(26), surfaceDim = k(27)
        )
    } else {
        lightColorScheme(
            primary = k(0), onPrimary = k(1), primaryContainer = k(2), onPrimaryContainer = k(3), inversePrimary = k(4),
            secondary = k(5), onSecondary = k(6), secondaryContainer = k(7), onSecondaryContainer = k(8),
            tertiary = k(9), onTertiary = k(10), tertiaryContainer = k(11), onTertiaryContainer = k(12),
            background = k(13), onBackground = k(14), surface = k(13), onSurface = k(14),
            surfaceVariant = k(15), onSurfaceVariant = k(16), surfaceTint = k(0),
            inverseSurface = k(17), inverseOnSurface = k(18),
            error = err, onError = onErr, errorContainer = errC, onErrorContainer = onErrC,
            outline = k(19), outlineVariant = k(20), scrim = Color.Black,
            surfaceBright = k(21), surfaceContainerLowest = k(22), surfaceContainerLow = k(23),
            surfaceContainer = k(24), surfaceContainerHigh = k(25), surfaceContainerHighest = k(26), surfaceDim = k(27)
        )
    }
}

private fun makePalette(
    id: String, name: String, seed: Long, accent: Long,
    lightHex: LongArray, darkHex: LongArray, duskBg: Long,
    duskOverride: (ColorScheme.() -> ColorScheme)? = null
): ExpressivePalette {
    val light = buildScheme(false, lightHex)
    val dark = buildScheme(true, darkHex)
    return ExpressivePalette(
        id = id, name = name, previewSeed = Color(seed), previewAccent = Color(accent),
        light = light, dark = dark,
        dusk = duskOverride?.invoke(dark) ?: dark.toDusk(Color(duskBg)),
        oled = dark.toOled()
    )
}

private val OceanPalette = makePalette(
    "ocean", "海洋青", 0xFF006591, 0xFF7ADCEF,
    longArrayOf(0xFF006591,0xFFF5FAFF,0xFFC9E6FF,0xFF00324B,0xFF89CEFF,0xFF476074,0xFFF5FAFF,0xFFD6E7F6,0xFF273E50,0xFF0B7285,0xFFF2FDFF,0xFFC5F2FA,0xFF003640,0xFFF6F9FC,0xFF18222B,0xFFDCE6F0,0xFF4B5B69,0xFF1B242C,0xFFEAF1F8,0xFF728392,0xFFC1D0DD,0xFFF6F9FC,0xFFFFFFFF,0xFFEEF4F9,0xFFE7EFF6,0xFFDFEAf2,0xFFD6E2EC,0xFFD2DDE7),
    longArrayOf(0xFF89CEFF,0xFF00344E,0xFF004C6F,0xFFC9E6FF,0xFF006591,0xFFB1CADE,0xFF1D3344,0xFF263E4F,0xFFD0E5F7,0xFF7ADCEF,0xFF003640,0xFF004F5C,0xFFC5F2FA,0xFF0B1014,0xFFDFE7EF,0xFF202830,0xFFA2B1BE,0xFFF6F9FC,0xFF24303A,0xFF6F7D8A,0xFF394652,0xFF28323B,0xFF060A0D,0xFF10171D,0xFF151D24,0xFF1C252E,0xFF242F39,0xFF0B1014),
    0xFF13212B
) {
    copy(
        background = Color(0xFF13212B), surface = Color(0xFF13212B), surfaceDim = Color(0xFF13212B),
        surfaceBright = Color(0xFF3E4E5A), surfaceContainerLowest = Color(0xFF0B1923),
        surfaceContainerLow = Color(0xFF192833), surfaceContainer = Color(0xFF20303B),
        surfaceContainerHigh = Color(0xFF293946), surfaceContainerHighest = Color(0xFF314250),
        surfaceVariant = Color(0xFF314250), onSurfaceVariant = Color(0xFFAEC3D5), outlineVariant = Color(0xFF3E5364)
    )
}

private val OrionPalette = makePalette(
    "orion", "星辰靛", 0xFF5B5FE8, 0xFFBFC2FF,
    longArrayOf(0xFF4B50D6,0xFFFFFFFF,0xFFE1E0FF,0xFF16166A,0xFFBFC2FF,0xFF5A5D7A,0xFFFFFFFF,0xFFE0E0F9,0xFF242742,0xFF7A4B77,0xFFFFFFFF,0xFFFFD6F8,0xFF3A1239,0xFFF9F8FF,0xFF1B1B24,0xFFE3E1F0,0xFF4C4C5E,0xFF2D2D38,0xFFF2F0FA,0xFF77778A,0xFFC7C6D9,0xFFF9F8FF,0xFFFFFFFF,0xFFF2F1FC,0xFFECEAF7,0xFFE5E3F2,0xFFDFDDEC,0xFFD9D8E6),
    longArrayOf(0xFFBFC2FF,0xFF1A1E8A,0xFF3438B4,0xFFE1E0FF,0xFF4B50D6,0xFFC3C4E0,0xFF2C2F49,0xFF3E415D,0xFFE0E0F9,0xFFEBB4E4,0xFF481E47,0xFF61345F,0xFFFFD6F8,0xFF0E0E15,0xFFE4E2EE,0xFF242433,0xFFA7A6BA,0xFFF9F8FF,0xFF2B2B36,0xFF727285,0xFF3F3F52,0xFF2C2C3A,0xFF09090F,0xFF14141E,0xFF1A1A26,0xFF222230,0xFF2A2A3B,0xFF0E0E15),
    0xFF191928
)

private val MintPalette = makePalette(
    "mint", "薄荷青", 0xFF0D9488, 0xFF76DACB,
    longArrayOf(0xFF006B60,0xFFFFFFFF,0xFFB6F3E8,0xFF003730,0xFF76DACB,0xFF47635E,0xFFFFFFFF,0xFFCDE9E3,0xFF1F3B36,0xFF3A6282,0xFFFFFFFF,0xFFCBE6FF,0xFF0A324E,0xFFF4FBF9,0xFF172220,0xFFD9EAE6,0xFF485C58,0xFF1F2B29,0xFFEAF6F3,0xFF6F8480,0xFFBDD2CD,0xFFF4FBF9,0xFFFFFFFF,0xFFECF6F3,0xFFE4F1ED,0xFFDCEBE7,0xFFD4E5E0,0xFFCEDFD9),
    longArrayOf(0xFF76DACB,0xFF003730,0xFF005047,0xFFB6F3E8,0xFF006B60,0xFFB0CCC6,0xFF1C3531,0xFF2D4A45,0xFFCDE9E3,0xFFA5CBEF,0xFF0C3450,0xFF224B68,0xFFCBE6FF,0xFF0B1211,0xFFDEEAE7,0xFF1F2C2A,0xFFA0B4B0,0xFFF4FBF9,0xFF222E2C,0xFF6D807C,0xFF394B48,0xFF273532,0xFF060C0B,0xFF101918,0xFF15201E,0xFF1C2927,0xFF23322F,0xFF0B1211),
    0xFF142422
)

private val ForestPalette = makePalette(
    "forest", "森林绿", 0xFF196D33, 0xFF87D991,
    longArrayOf(0xFF196D33,0xFFFFFFFF,0xFFA8F3B0,0xFF003913,0xFF87D991,0xFF4D654E,0xFFFFFFFF,0xFFD0EAD0,0xFF1C351E,0xFF2F6575,0xFFFFFFFF,0xFFC2EAF9,0xFF003542,0xFFF7FAF3,0xFF1D241C,0xFFDDE6D9,0xFF4D5A4C,0xFF252D24,0xFFEDF5EA,0xFF748172,0xFFC0CCB9,0xFFF7FAF3,0xFFFFFFFF,0xFFF0F5EC,0xFFE9F0E5,0xFFE2EADD,0xFFDBE4D6,0xFFD4DDD0),
    longArrayOf(0xFF87D991,0xFF003913,0xFF005320,0xFFA8F3B0,0xFF196D33,0xFFB3CEB1,0xFF203622,0xFF344C36,0xFFD0EAD0,0xFFA0CEE0,0xFF003644,0xFF144D5D,0xFFC2EAF9,0xFF0C120D,0xFFE1EAE0,0xFF222D23,0xFFA4B3A4,0xFFF7FAF3,0xFF263026,0xFF707F70,0xFF3D4B3E,0xFF2A362B,0xFF070C08,0xFF111912,0xFF172018,0xFF1E291F,0xFF263227,0xFF0C120D),
    0xFF162418
)

private val RosePalette = makePalette(
    "rose", "晨玫瑰", 0xFFCA3C66, 0xFFFFB1C7,
    longArrayOf(0xFFAD2E56,0xFFFFFFFF,0xFFFFD9E2,0xFF3E001A,0xFFFFB1C7,0xFF74565F,0xFFFFFFFF,0xFFFFD9E2,0xFF2B151C,0xFF7C5635,0xFFFFFFFF,0xFFFFDCC0,0xFF2E1500,0xFFFFF8F8,0xFF22191C,0xFFF3DDE2,0xFF564247,0xFF35292C,0xFFFBEEF1,0xFF857177,0xFFD8C1C6,0xFFFFF8F8,0xFFFFFFFF,0xFFFDF0F3,0xFFF7E9EC,0xFFF1E2E6,0xFFEBDCE0,0xFFE5D6DA),
    longArrayOf(0xFFFFB1C7,0xFF650028,0xFF8B133D,0xFFFFD9E2,0xFFAD2E56,0xFFE2BDC6,0xFF422931,0xFF5A3F47,0xFFFFD9E2,0xFFEFBD94,0xFF48290C,0xFF623F20,0xFFFFDCC0,0xFF150E10,0xFFEDE0E3,0xFF312428,0xFFC2ABB1,0xFFFFF8F8,0xFF322629,0xFF89747A,0xFF503E43,0xFF392B2F,0xFF0F090B,0xFF1C1417,0xFF231A1D,0xFF2B2125,0xFF34292D,0xFF150E10),
    0xFF26181D
)

private val SunsetPalette = makePalette(
    "sunset", "暖日落", 0xFFD96514, 0xFFFFB68B,
    longArrayOf(0xFFA04700,0xFFFFFFFF,0xFFFFDBC5,0xFF361300,0xFFFFB68B,0xFF765847,0xFFFFFFFF,0xFFFFDBC5,0xFF2B1609,0xFF626033,0xFFFFFFFF,0xFFE9E5AC,0xFF1E1C00,0xFFFFF8F5,0xFF231A14,0xFFF4DFD4,0xFF544339,0xFF362B24,0xFFFBEEE7,0xFF867268,0xFFD8C2B7,0xFFFFF8F5,0xFFFFFFFF,0xFFFDF1EA,0xFFF7EAE2,0xFFF1E3DA,0xFFEBDCD3,0xFFE5D6CD),
    longArrayOf(0xFFFFB68B,0xFF562200,0xFF7A3400,0xFFFFDBC5,0xFFA04700,0xFFE5BFA9,0xFF432B1D,0xFF5C4131,0xFFFFDBC5,0xFFCDC992,0xFF333109,0xFF4A481E,0xFFE9E5AC,0xFF15100D,0xFFEEE0D8,0xFF322620,0xFFC3AEA4,0xFFFFF8F5,0xFF332821,0xFF8A776D,0xFF504037,0xFF3A2E27,0xFF0F0A08,0xFF1D1612,0xFF241C17,0xFF2D241E,0xFF362C26,0xFF15100D),
    0xFF261C16
)

object ExpressivePalettes {
    val all: List<ExpressivePalette> = listOf(OceanPalette, OrionPalette, MintPalette, ForestPalette, RosePalette, SunsetPalette)
    fun byId(id: String): ExpressivePalette = all.firstOrNull { it.id == id } ?: OceanPalette

    fun resolveColorScheme(
        context: Context, themeMode: Int, systemDark: Boolean, paletteId: String, dynamicColor: Boolean
    ): ColorScheme {
        val effectiveMode = when (themeMode) {
            PcClipboardStore.THEME_SYSTEM -> if (systemDark) PcClipboardStore.THEME_DARK else PcClipboardStore.THEME_LIGHT
            else -> themeMode
        }
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
