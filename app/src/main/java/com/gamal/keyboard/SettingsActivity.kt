package com.gamal.keyboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class SettingsActivity : Activity() {
    private lateinit var themeValue: TextView
    private lateinit var soundValue: TextView
    private lateinit var heightValue: TextView
    private lateinit var heightSlider: SeekBar
    private lateinit var languageValue: TextView
    private lateinit var vibrationValue: TextView
    private lateinit var vibrationSlider: SeekBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::themeValue.isInitialized) themeValue.text = ThemeManager.selected(this).name
    }

    private fun buildScreen() {
        window.statusBarColor = Color.rgb(16, 21, 34)
        window.navigationBarColor = Color.rgb(16, 21, 34)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(28))
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(245, 246, 250))
            addView(body)
        }
        setContentView(scroll)

        body.addView(text("Gamal Keyboard", 28f, Color.rgb(23, 32, 54), bold = true))
        body.addView(text("Make typing yours", 15f, Color.rgb(102, 112, 133)))

        val appearance = section(body, "Appearance")
        themeValue = text(ThemeManager.selected(this).name, 15f, Color.rgb(35, 44, 64))
        appearance.addView(row("Keyboard theme", "Choose from 12 live previews", themeValue) {
            startActivity(Intent(this, ThemePickerActivity::class.java))
        })

        val heightContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(13), dp(16), dp(13))
        }
        val heightHeader = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        heightHeader.addView(text("Keyboard height", 15f, Color.rgb(35, 44, 64)), weightParams())
        heightValue = text("", 14f, Color.rgb(89, 109, 255), bold = true)
        heightHeader.addView(heightValue)
        heightContainer.addView(heightHeader)
        heightSlider = SeekBar(this).apply {
            max = AppPreferences.MAX_HEIGHT_DP - AppPreferences.MIN_HEIGHT_DP
            progress = (AppPreferences.store(this@SettingsActivity)
                .getInt(AppPreferences.KEYBOARD_HEIGHT, AppPreferences.DEFAULT_HEIGHT_DP) -
                AppPreferences.MIN_HEIGHT_DP).coerceIn(0, max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val dpHeight = AppPreferences.MIN_HEIGHT_DP + progress
                    heightValue.text = "$dpHeight dp"
                    if (fromUser) AppPreferences.store(this@SettingsActivity).edit()
                        .putInt(AppPreferences.KEYBOARD_HEIGHT, dpHeight)
                        .apply()
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        heightContainer.addView(heightSlider)
        heightValue.text = "${AppPreferences.MIN_HEIGHT_DP + heightSlider.progress} dp"
        appearance.addView(heightContainer)

        val sound = section(body, "Sound & haptics")
        val preferences = AppPreferences.store(this)
        sound.addView(toggleRow(
            "Key sounds",
            "Uses the device media volume",
            preferences.getBoolean(AppPreferences.SOUND_ENABLED, true),
            AppPreferences.SOUND_ENABLED
        ))
        soundValue = text(soundPackName(
            preferences.getString(AppPreferences.SOUND_PACK, SoundManager.PACK_CLASSIC)
                ?: SoundManager.PACK_CLASSIC
        ), 15f, Color.rgb(35, 44, 64))
        sound.addView(row("Sound pack", "Choose a sound style", soundValue) {
            showSoundPackPicker()
        })
        sound.addView(toggleRow(
            "Vibration",
            "Short haptic feedback on key presses",
            preferences.getBoolean(AppPreferences.VIBRATION_ENABLED, true),
            AppPreferences.VIBRATION_ENABLED
        ))
        val vibrationContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(13), dp(16), dp(13))
        }
        val vibrationHeader = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        vibrationHeader.addView(text("Vibration strength", 15f, Color.rgb(35, 44, 64)), weightParams())
        vibrationValue = text("", 14f, Color.rgb(89, 109, 255), bold = true)
        vibrationHeader.addView(vibrationValue)
        vibrationContainer.addView(vibrationHeader)
        vibrationSlider = SeekBar(this).apply {
            max = 100
            progress = preferences.getInt(AppPreferences.VIBRATION_STRENGTH, 45).coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    vibrationValue.text = "$progress%"
                    if (fromUser) AppPreferences.store(this@SettingsActivity).edit()
                        .putInt(AppPreferences.VIBRATION_STRENGTH, progress)
                        .apply()
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        vibrationContainer.addView(vibrationSlider)
        vibrationValue.text = "${vibrationSlider.progress}%"
        sound.addView(vibrationContainer)

        val language = section(body, "Typing")
        languageValue = text(languageName(AppPreferences.initialLanguage(this)), 15f, Color.rgb(35, 44, 64))
        language.addView(row("Preferred language", "Choose the starting keyboard layout", languageValue) {
            showLanguagePicker()
        })

        val setup = section(body, "Keyboard setup")
        setup.addView(row("Enable or manage keyboards", "Open Android input method settings", null) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })

        val contact = section(body, "Contact")
        contact.addView(actionRow("WhatsApp", "Message Gamal Samy") {
            openExternal("https://wa.me/201032464431")
        })
        contact.addView(actionRow("Telegram", "@FG_4Q") {
            openExternal("https://t.me/FG_4Q")
        })

        val about = section(body, "About")
        about.addView(text("Gamal Keyboard", 16f, Color.rgb(35, 44, 64), bold = true).apply {
            setPadding(dp(16), dp(14), dp(16), dp(3))
        })
        about.addView(text("© 2026 Gamal Samy", 14f, Color.rgb(102, 112, 133)).apply {
            setPadding(dp(16), dp(3), dp(16), dp(3))
        })
        about.addView(text("Version ${appVersion()}", 14f, Color.rgb(102, 112, 133)).apply {
            setPadding(dp(16), dp(3), dp(16), dp(14))
        })
    }

    private fun section(parent: LinearLayout, title: String): LinearLayout {
        parent.addView(text(title, 14f, Color.rgb(89, 109, 255), bold = true).apply {
            setPadding(dp(3), dp(22), dp(3), dp(8))
        })
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(15).toFloat()
            }
            elevation = dp(2).toFloat()
        }
        parent.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        return card
    }

    private fun row(
        title: String,
        subtitle: String,
        value: TextView?,
        action: () -> Unit
    ): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(13), dp(16), dp(13))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        labels.addView(text(title, 15f, Color.rgb(35, 44, 64)))
        labels.addView(text(subtitle, 12f, Color.rgb(112, 120, 139)))
        container.addView(labels, weightParams())
        if (value != null) container.addView(value)
        return container
    }

    private fun toggleRow(
        title: String,
        subtitle: String,
        checked: Boolean,
        preferenceKey: String
    ): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(7), dp(13), dp(7))
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        labels.addView(text(title, 15f, Color.rgb(35, 44, 64)))
        labels.addView(text(subtitle, 12f, Color.rgb(112, 120, 139)))
        container.addView(labels, weightParams())
        container.addView(Switch(this).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, isChecked ->
                AppPreferences.store(this@SettingsActivity).edit()
                    .putBoolean(preferenceKey, isChecked)
                    .apply()
            }
        })
        return container
    }

    private fun actionRow(title: String, subtitle: String, action: () -> Unit): View =
        row(title, subtitle, null, action)

    private fun showSoundPackPicker() {
        val packs = SoundManager.packIds()
        val labels = packs.map(::soundPackName).toTypedArray()
        val selected = packs.indexOf(
            AppPreferences.store(this).getString(AppPreferences.SOUND_PACK, SoundManager.PACK_CLASSIC)
        ).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Sound pack")
            .setSingleChoiceItems(labels, selected) { dialog, index ->
                AppPreferences.store(this).edit()
                    .putString(AppPreferences.SOUND_PACK, packs[index])
                    .apply()
                soundValue.text = labels[index]
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showLanguagePicker() {
        val languages = arrayOf("English", "العربية")
        val values = arrayOf(AppPreferences.ENGLISH, AppPreferences.ARABIC)
        val selected = values.indexOf(AppPreferences.initialLanguage(this)).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Preferred language")
            .setSingleChoiceItems(languages, selected) { dialog, index ->
                AppPreferences.store(this).edit()
                    .putString(AppPreferences.PREFERRED_LANGUAGE, values[index])
                    .putString(AppPreferences.CURRENT_LANGUAGE, values[index])
                    .apply()
                languageValue.text = languages[index]
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun soundPackName(packId: String): String = when (packId) {
        SoundManager.PACK_CLASSIC -> "Classic"
        SoundManager.PACK_SOFT -> "Soft"
        SoundManager.PACK_RETRO -> "Retro"
        SoundManager.PACK_CRYSTAL -> "Crystal"
        else -> packId.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun languageName(language: String): String =
        if (language == AppPreferences.ARABIC) "العربية" else "English"

    private fun openExternal(url: String) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun appVersion(): String {
        val info = if (android.os.Build.VERSION.SDK_INT >= 33) {
            packageManager.getPackageInfo(
                packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        return info.versionName ?: "1.0.0"
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun weightParams() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
