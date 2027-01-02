package com.hidble.phonekeyboard.ui.liquid.foundation

import android.content.Context
import androidx.core.content.edit

enum class AirkeyTextSize(
    val scale: Float,
    val label: String
) {
    SMALL(0.9f, "偏小"),
    DEFAULT(1.0f, "标准"),
    LARGE(1.1f, "偏大");

    companion object {
        fun fromName(raw: String?): AirkeyTextSize =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

/**
 * Airkey Liquid 专属外观偏好（独立 SharedPreferences 文件，绝不污染原版 hidble_prefs）。
 */
object LiquidPrefs {
    private const val PREFS_NAME = "airkey_liquid_ui_prefs"
    private const val KEY_LIQUID_GLASS_ENABLED = "liquid_glass_enabled"
    private const val KEY_LIQUID_GLASS_TINT = "liquid_glass_tint"
    private const val KEY_TEXT_SIZE = "text_size"
    private const val KEY_PERFORMANCE_MODE = "performance_mode"
    private const val KEY_CHROMATIC_ABERRATION = "chromatic_aberration"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isLiquidGlassEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LIQUID_GLASS_ENABLED, true)

    fun setLiquidGlassEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_LIQUID_GLASS_ENABLED, enabled) }
    }

    fun getLiquidGlassTint(context: Context): Float =
        prefs(context).getFloat(KEY_LIQUID_GLASS_TINT, LiquidGlassLook.DEFAULT).coerceIn(0f, 1f)

    fun setLiquidGlassTint(context: Context, tint: Float) {
        prefs(context).edit { putFloat(KEY_LIQUID_GLASS_TINT, tint.coerceIn(0f, 1f)) }
    }

    fun getTextSize(context: Context): AirkeyTextSize =
        AirkeyTextSize.fromName(prefs(context).getString(KEY_TEXT_SIZE, AirkeyTextSize.DEFAULT.name))

    fun setTextSize(context: Context, size: AirkeyTextSize) {
        prefs(context).edit { putString(KEY_TEXT_SIZE, size.name) }
    }

    fun isPerformanceMode(context: Context): Boolean {
        val sp = prefs(context)
        if (!sp.contains(KEY_PERFORMANCE_MODE)) {
            return resolveDefaultRenderingPolicy(context) == LiquidRenderingPolicy.Performance
        }
        return sp.getBoolean(KEY_PERFORMANCE_MODE, false)
    }

    fun setPerformanceMode(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_PERFORMANCE_MODE, enabled) }
    }

    fun isChromaticAberrationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CHROMATIC_ABERRATION, true)

    fun setChromaticAberrationEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_CHROMATIC_ABERRATION, enabled) }
    }
}
