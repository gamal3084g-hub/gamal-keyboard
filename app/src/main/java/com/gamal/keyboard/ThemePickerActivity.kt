package com.gamal.keyboard

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable

class ThemePickerActivity : Activity() {
    private val previewViews = mutableMapOf<String, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 21, 34)
        window.navigationBarColor = Color.rgb(16, 21, 34)
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(20))
            setBackgroundColor(Color.rgb(245, 246, 250))
        }
        outer.addView(TextView(this).apply {
            text = "Choose a theme"
            textSize = 25f
            setTextColor(Color.rgb(23, 32, 54))
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(5))
        })
        outer.addView(TextView(this).apply {
            text = "Preview and apply instantly"
            textSize = 14f
            setTextColor(Color.rgb(102, 112, 133))
            setPadding(0, 0, 0, dp(14))
        })

        val grid = GridLayout(this).apply {
            columnCount = 2
            alignmentMode = GridLayout.ALIGN_BOUNDS
            useDefaultMargins = false
        }
        ThemeManager.themes(this).forEach { theme ->
            grid.addView(themeCard(theme), GridLayout.LayoutParams().apply {
                width = 0
                height = dp(148)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        outer.addView(grid, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val scroll = ScrollView(this).apply {
            addView(outer)
            isFillViewport = true
        }
        setContentView(scroll)
    }

    private fun themeCard(theme: KeyboardTheme): View {
        val selectedId = AppPreferences.store(this).getString(AppPreferences.THEME_ID, null)
        val selected = selectedId == theme.id || (selectedId == null && theme == ThemeManager.themes(this).first())
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(13).toFloat()
                setStroke(dp(if (selected) 2 else 1), if (selected) Color.rgb(89, 109, 255) else Color.rgb(226, 230, 238))
            }
            setPadding(dp(7), dp(7), dp(7), dp(7))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                ThemeManager.select(this@ThemePickerActivity, theme)
                refreshSelection()
            }
        }
        val preview = FrameLayout(this)
        val backgroundView: ThemeBackgroundView = ThemeBackgroundView(this)
        backgroundView.displayPreview(theme)
        preview.addView(backgroundView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
        theme.lottieRaw?.let { rawName ->
            val resourceId = resources.getIdentifier(rawName, "raw", packageName)
            if (resourceId != 0) {
                preview.addView(LottieAnimationView(this).apply {
                    setAnimation(resourceId)
                    repeatCount = LottieDrawable.INFINITE
                    alpha = 0.24f
                    playAnimation()
                }, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ))
            }
        }
        val sampleKeys = TextView(this).apply {
            text = "q  w  e  r  t     ⌫"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(theme.keyText)
            background = GradientDrawable().apply {
                setColor(theme.keyBackground)
                cornerRadius = dp(7).toFloat()
            }
        }
        preview.addView(sampleKeys, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(40),
            Gravity.CENTER
        ).apply {
            setMargins(dp(9), dp(8), dp(9), dp(8))
        })
        card.addView(preview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(90)
        ))
        val label = TextView(this).apply {
            text = theme.name + if (selected) "  ✓" else ""
            textSize = 13f
            setTextColor(Color.rgb(35, 44, 64))
            setPadding(dp(4), dp(7), dp(2), 0)
        }
        previewViews[theme.id] = label
        card.addView(label)
        return card
    }

    private fun refreshSelection() {
        val selectedId = AppPreferences.store(this).getString(AppPreferences.THEME_ID, null)
        ThemeManager.themes(this).forEach { theme ->
            previewViews[theme.id]?.text = theme.name + if (theme.id == selectedId) "  ✓" else ""
        }
        recreate()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
