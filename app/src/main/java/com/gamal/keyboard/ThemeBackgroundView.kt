package com.gamal.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.sin

class ThemeBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs), ThemeManager.ThemeListener {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var theme: KeyboardTheme = ThemeManager.selected(context)
    private var pattern: Drawable? = ContextCompat.getDrawable(context, R.drawable.scrolling_pattern)
    private var startTime = SystemClock.uptimeMillis()
    private var observesThemeChanges = true

    init {
        isClickable = false
    }

    override fun onThemeChanged(theme: KeyboardTheme) {
        this.theme = theme
        startTime = SystemClock.uptimeMillis()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (observesThemeChanges) ThemeManager.addListener(this)
    }

    override fun onDetachedFromWindow() {
        ThemeManager.removeListener(this)
        super.onDetachedFromWindow()
    }

    fun displayPreview(theme: KeyboardTheme) {
        observesThemeChanges = false
        ThemeManager.removeListener(this)
        onThemeChanged(theme)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val width = width.toFloat()
        val height = height.toFloat()
        if (width <= 0f || height <= 0f) return

        val colors = theme.backgroundColors
        val base = colors.first()
        when (theme.animation) {
            "scroll" -> drawScrollingPattern(canvas, width, height, base)
            "particles" -> drawParticles(canvas, width, height, colors)
            "gradient" -> drawGradient(canvas, width, height, colors, animated = true)
            else -> when (theme.backgroundType) {
                "gradient" -> drawGradient(canvas, width, height, colors, animated = false)
                "animated" -> drawGradient(canvas, width, height, colors, animated = true)
                else -> canvas.drawColor(base)
            }
        }
        if (theme.backgroundType == "animated") postInvalidateOnAnimation()
    }

    private fun drawGradient(
        canvas: Canvas,
        width: Float,
        height: Float,
        colors: List<Int>,
        animated: Boolean
    ) {
        val elapsed = (SystemClock.uptimeMillis() - startTime) / 1000f
        val shift = if (animated) sin(elapsed * 0.12f) * width * 0.25f else 0f
        val gradientColors = if (colors.size > 1) colors.toIntArray() else intArrayOf(colors[0], colors[0])
        paint.shader = LinearGradient(
            -shift,
            0f,
            width + shift,
            height,
            gradientColors,
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null
    }

    private fun drawParticles(canvas: Canvas, width: Float, height: Float, colors: List<Int>) {
        drawGradient(canvas, width, height, colors, animated = true)
        val elapsed = (SystemClock.uptimeMillis() - startTime) / 1000f
        val particleColor = theme.pressedKey
        paint.color = particleColor
        paint.alpha = 70
        repeat(18) { index ->
            val fraction = (index + 1) / 19f
            val x = ((fraction * width) + sin(elapsed * 0.25f + index) * width * 0.04f) % width
            val travel = (elapsed * (5f + index % 4) + index * 31f) % (height + 24f)
            val y = height - travel
            val radius = 2f + (index % 4) * 1.2f
            canvas.drawCircle(x, y, radius, paint)
        }
        paint.alpha = 255
    }

    private fun drawScrollingPattern(canvas: Canvas, width: Float, height: Float, base: Int) {
        canvas.drawColor(base)
        val tile = pattern ?: return
        val tileSize = (128f * resources.displayMetrics.density).toInt().coerceAtLeast(1)
        val elapsed = (SystemClock.uptimeMillis() - startTime) / 1000f
        val offset = (elapsed * resources.displayMetrics.density * 4f) % tileSize
        tile.setBounds(0, 0, tileSize, tileSize)
        val save = canvas.save()
        canvas.translate(-offset, -offset)
        var y = -tileSize
        while (y < height + tileSize) {
            var x = -tileSize
            while (x < width + tileSize) {
                canvas.save()
                canvas.translate(x.toFloat(), y.toFloat())
                tile.draw(canvas)
                canvas.restore()
                x += tileSize
            }
            y += tileSize
        }
        canvas.restoreToCount(save)
        paint.color = theme.pressedKey
        paint.alpha = 28
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.alpha = 255
    }
}
