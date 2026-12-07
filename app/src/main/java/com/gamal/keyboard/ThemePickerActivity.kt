package com.gamal.keyboard

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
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
    private val backgroundColor = Color.rgb(11, 15, 26)
    private val cardColor = Color.rgb(20, 26, 42)
    private val goldColor = Color.rgb(212, 175, 55)
    private val secondaryTextColor = Color.rgb(154, 164, 178)
    private val primaryTextColor = Color.WHITE
    private val previewViews = mutableMapOf<String, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(20))
            setBackgroundColor(backgroundColor)
        }
        outer.addView(TextView(this).apply {
            text = "Choose a theme"
            textSize = 25f
            setTextColor(primaryTextColor)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(5))
        })
        outer.addView(TextView(this).apply {
            text = "Preview and apply instantly"
            textSize = 14f
            setTextColor(secondaryTextColor)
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
                height = dp(168)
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
                setColor(cardColor)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(if (selected) 2 else 1), if (selected) goldColor else Color.rgb(39, 49, 68))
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
            dp(110)
        ))
        val label = TextView(this).apply {
            text = themeLabel(theme.name, selected)
            textSize = 13f
            setTextColor(primaryTextColor)
            setPadding(dp(4), dp(7), dp(2), 0)
        }
        previewViews[theme.id] = label
        card.addView(label)
        return card
    }

    private fun refreshSelection() {
        val selectedId = AppPreferences.store(this).getString(AppPreferences.THEME_ID, null)
        ThemeManager.themes(this).forEach { theme ->
            previewViews[theme.id]?.text = themeLabel(theme.name, theme.id == selectedId)
        }
        recreate()
    }

    private fun themeLabel(name: String, selected: Boolean): CharSequence {
        if (!selected) return name
        val label = SpannableString("$name  ✓")
        label.setSpan(
            ForegroundColorSpan(goldColor),
            name.length + 2,
            label.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        return label
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
