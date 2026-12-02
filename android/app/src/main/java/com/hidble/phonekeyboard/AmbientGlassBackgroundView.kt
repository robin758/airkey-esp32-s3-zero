package com.hidble.phonekeyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

/**
 * 柔和多色弥散光晕底幕（Morning Mist / Obsidian Night）：
 * 为上层半透明磨玻璃卡片提供通透的折射色彩层次。
 * Android 12+ 自动叠加硬件加速 RenderEffect 柔焦模糊，低版本原生径向渐变平滑退化，零掉帧。
 */
class AmbientGlassBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val baseColor = ContextCompat.getColor(context, R.color.glass_canvas_base)
    private val orbTeal = ContextCompat.getColor(context, R.color.glass_orb_teal)
    private val orbSky = ContextCompat.getColor(context, R.color.glass_orb_sky)
    private val orbLavender = ContextCompat.getColor(context, R.color.glass_orb_lavender)

    private val paint1 = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paint2 = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paint3 = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRenderEffect(RenderEffect.createBlurEffect(90f, 90f, Shader.TileMode.CLAMP))
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val r1 = w * 0.72f
        paint1.shader = RadialGradient(
            w * 0.14f, h * 0.10f, r1,
            intArrayOf(orbTeal, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        val r2 = w * 0.68f
        paint2.shader = RadialGradient(
            w * 0.90f, h * 0.24f, r2,
            intArrayOf(orbSky, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        val r3 = w * 0.78f
        paint3.shader = RadialGradient(
            w * 0.42f, h * 0.88f, r3,
            intArrayOf(orbLavender, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(baseColor)
        if (width <= 0 || height <= 0) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint1)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint2)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint3)
    }
}
