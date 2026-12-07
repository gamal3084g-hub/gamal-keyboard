package com.gamal.keyboard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.WindowManager
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class FirstRunActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (AppPreferences.store(this).getBoolean(AppPreferences.ONBOARDING_COMPLETE, false)) {
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
            return
        }
        window.statusBarColor = android.graphics.Color.rgb(16, 21, 34)
        window.navigationBarColor = android.graphics.Color.rgb(16, 21, 34)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(34), dp(24), dp(34))
            setBackgroundColor(android.graphics.Color.rgb(247, 248, 252))
        }
        body.addView(TextView(this).apply {
            text = "Gamal Keyboard"
            textSize = 30f
            setTextColor(android.graphics.Color.rgb(23, 32, 54))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        body.addView(TextView(this).apply {
            text = "Arabic and English, made personal."
            textSize = 16f
            setTextColor(android.graphics.Color.rgb(102, 112, 133))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(28))
        })

        addStep(body, "1", "Enable the keyboard", "Tap below, then turn on Gamal Keyboard in Android's On-screen keyboard settings.")
        addStep(body, "2", "Select the keyboard", "Open any app with a text field, tap the keyboard selector, and choose Gamal Keyboard.")
        addStep(body, "3", "Make it yours", "Use the language key to switch between Arabic and English. Choose themes, sounds, vibration, and height in Settings.")

        body.addView(button("Open keyboard settings") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        body.addView(button("Select keyboard") {
            val inputMethodManager = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            inputMethodManager.showInputMethodPicker()
        })
        body.addView(button("Continue to settings") {
            AppPreferences.store(this).edit()
                .putBoolean(AppPreferences.ONBOARDING_COMPLETE, true)
                .apply()
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
        })
        setContentView(ScrollView(this).apply {
            addView(body, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        })
    }

    private fun addStep(parent: LinearLayout, number: String, heading: String, detail: String) {
        val step = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(0, 0, 0, dp(19))
        }
        step.addView(TextView(this).apply {
            text = number
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.rgb(89, 109, 255))
                shape = android.graphics.drawable.GradientDrawable.OVAL
            }
        }, LinearLayout.LayoutParams(dp(38), dp(38)))
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }
        labels.addView(TextView(this).apply {
            text = heading
            textSize = 17f
            setTextColor(android.graphics.Color.rgb(35, 44, 64))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        labels.addView(TextView(this).apply {
            text = detail
            textSize = 14f
            setTextColor(android.graphics.Color.rgb(102, 112, 133))
            setPadding(0, dp(4), 0, 0)
        })
        step.addView(labels)
        parent.addView(step)
    }

    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
