package com.hidble.phonekeyboard.ui.expressive

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import com.hidble.phonekeyboard.PcClipboardStore
import com.hidble.phonekeyboard.ui.liquid.foundation.AirkeyTextSize
import com.hidble.phonekeyboard.ui.liquid.foundation.LiquidRenderingPolicy
import com.hidble.phonekeyboard.ui.liquid.theme.AirkeyLiquidTheme

val ColorScheme.isLightSurface: Boolean
    get() = (0.299f * background.red + 0.587f * background.green + 0.114f * background.blue) > 0.5f

@Composable
fun AirkeyExpressiveTheme(
    themeMode: Int = PcClipboardStore.THEME_LIGHT,
    paletteId: String = PcClipboardStore.DEFAULT_PALETTE_ID,
    dynamicColor: Boolean = false,
    liquidGlassEnabled: Boolean = true,
    renderingPolicy: LiquidRenderingPolicy = LiquidRenderingPolicy.Normal,
    chromaticAberration: Boolean = true,
    textSize: AirkeyTextSize = AirkeyTextSize.DEFAULT,
    content: @Composable () -> Unit
) {
    AirkeyLiquidTheme(
        themeMode = themeMode,
        paletteId = paletteId,
        dynamicColor = dynamicColor,
        liquidGlassEnabled = liquidGlassEnabled,
        renderingPolicy = renderingPolicy,
        chromaticAberration = chromaticAberration,
        textSize = textSize,
        content = content
    )
}
