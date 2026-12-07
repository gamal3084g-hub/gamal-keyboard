package com.gamal.keyboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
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
    private val backgroundColor = Color.rgb(11, 15, 26)
    private val cardColor = Color.rgb(20, 26, 42)
    private val goldColor = Color.rgb(212, 175, 55)
    private val secondaryTextColor = Color.rgb(154, 164, 178)
    private val primaryTextColor = Color.WHITE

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
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(28))
            setBackgroundColor(backgroundColor)
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(backgroundColor)
            addView(body)
        }
        setContentView(scroll)

        body.addView(text("Gamal Keyboard", 28f, primaryTextColor, bold = true))
        body.addView(text("Make typing yours", 15f, secondaryTextColor))

        val appearance = section(body, "Appearance")
        themeValue = text(ThemeManager.selected(this).name, 15f, goldColor)
        appearance.addView(row("Keyboard theme", "Choose from 12 live previews", themeValue) {
            startActivity(Intent(this, ThemePickerActivity::class.java))
        })

        val heightContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        val heightHeader = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        heightHeader.addView(text("Keyboard height", 16f, primaryTextColor), weightParams())
        heightValue = text("", 14f, goldColor, bold = true)
        heightHeader.addView(heightValue)
        heightContainer.addView(heightHeader)
        heightSlider = SeekBar(this).apply {
            progressTintList = ColorStateList.valueOf(goldColor)
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(57, 64, 78))
            thumbTintList = ColorStateList.valueOf(goldColor)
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
        ), 15f, goldColor)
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
            setPadding(0, dp(8), 0, dp(8))
        }
        val vibrationHeader = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        vibrationHeader.addView(text("Vibration strength", 16f, primaryTextColor), weightParams())
        vibrationValue = text("", 14f, goldColor, bold = true)
        vibrationHeader.addView(vibrationValue)
        vibrationContainer.addView(vibrationHeader)
        vibrationSlider = SeekBar(this).apply {
            progressTintList = ColorStateList.valueOf(goldColor)
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(57, 64, 78))
            thumbTintList = ColorStateList.valueOf(goldColor)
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
        languageValue = text(languageName(AppPreferences.initialLanguage(this)), 15f, goldColor)
        language.addView(row("Preferred language", "Choose the starting keyboard layout", languageValue) {
            showLanguagePicker()
        })

        val setup = section(body, "Keyboard setup")
        setup.addView(row("Enable or manage keyboards", "Open Android input method settings", null, outlined = true) {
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
        about.addView(text("Gamal Keyboard", 16f, primaryTextColor, bold = true).apply {
            setPadding(0, dp(4), 0, dp(3))
        })
        about.addView(text("© 2026 Gamal Samy", 14f, secondaryTextColor).apply {
            setPadding(0, dp(3), 0, dp(3))
        })
        about.addView(text("Version ${appVersion()}", 14f, secondaryTextColor).apply {
            setPadding(0, dp(3), 0, dp(4))
        })
    }

    private fun section(parent: LinearLayout, title: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(20).toFloat()
            }
            setPadding(dp(16), dp(16), dp(16), dp(16))
            addView(text(title, 14f, goldColor, bold = true).apply {
                setPadding(0, 0, 0, dp(8))
            })
        }
        parent.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(12)
        })
        return card
    }

    private fun row(
        title: String,
        subtitle: String,
        value: TextView?,
        outlined: Boolean = false,
        action: () -> Unit
    ): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(if (outlined) dp(12) else 0, dp(12), if (outlined) dp(12) else 0, dp(12))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            if (outlined) {
                background = GradientDrawable().apply {
                    setColor(Color.TRANSPARENT)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), goldColor)
                }
            }
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        labels.addView(text(title, 16f, primaryTextColor))
        labels.addView(text(subtitle, 12f, secondaryTextColor))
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
            setPadding(0, dp(8), 0, dp(8))
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        labels.addView(text(title, 16f, primaryTextColor))
        labels.addView(text(subtitle, 12f, secondaryTextColor))
        container.addView(labels, weightParams())
        container.addView(Switch(this).apply {
            isChecked = checked
            thumbTintList = ColorStateList(
                arrayOf(
                    intArrayOf(android.R.attr.state_checked),
                    intArrayOf()
                ),
                intArrayOf(goldColor, secondaryTextColor)
            )
            trackTintList = ColorStateList(
                arrayOf(
                    intArrayOf(android.R.attr.state_checked),
                    intArrayOf()
                ),
                intArrayOf(Color.rgb(111, 91, 33), Color.rgb(57, 64, 78))
            )
            setOnCheckedChangeListener { _, isChecked ->
                AppPreferences.store(this@SettingsActivity).edit()
                    .putBoolean(preferenceKey, isChecked)
                    .apply()
            }
        })
        return container
    }

    private fun actionRow(title: String, subtitle: String, action: () -> Unit): View =
        row(title, subtitle, null, action = action)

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
            .apply { styleDialog(this) }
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
            .apply { styleDialog(this) }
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

    private fun styleDialog(dialog: AlertDialog) {
        dialog.window?.decorView?.setBackgroundColor(cardColor)
        val titleId = resources.getIdentifier("alertTitle", "id", "android")
        if (titleId != 0) {
            dialog.findViewById<android.widget.TextView>(titleId)?.setTextColor(primaryTextColor)
        }
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(goldColor)
        dialog.listView?.let { list ->
            list.setBackgroundColor(cardColor)
            for (index in 0 until list.childCount) {
                (list.getChildAt(index) as? android.widget.TextView)?.setTextColor(primaryTextColor)
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
