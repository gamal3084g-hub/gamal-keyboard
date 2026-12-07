package com.gamal.keyboard

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import java.util.Locale

class GamalKeyboardService : InputMethodService(), ThemeManager.ThemeListener,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var keyboardRoot: FrameLayout? = null
    private var keyboardContent: LinearLayout? = null
    private var backgroundView: ThemeBackgroundView? = null
    private var lottieView: LottieAnimationView? = null
    private var shiftEnabled = false
    private var capsLock = false
    private var lastShiftTap = 0L
    private var currentLanguage = AppPreferences.ENGLISH
    private var emojiPanelVisible = false
    private var emojiCategory = 0
    private val keyViews = mutableListOf<Pair<TextView, Boolean>>()

    override fun onCreate() {
        super.onCreate()
        ThemeManager.addListener(this)
        AppPreferences.store(this).registerOnSharedPreferenceChangeListener(this)
    }

    override fun onCreateInputView(): View {
        currentLanguage = AppPreferences.store(this)
            .getString(AppPreferences.CURRENT_LANGUAGE, AppPreferences.initialLanguage(this))
            ?: AppPreferences.ENGLISH
        val height = AppPreferences.store(this)
            .getInt(AppPreferences.KEYBOARD_HEIGHT, AppPreferences.DEFAULT_HEIGHT_DP)
            .coerceIn(AppPreferences.MIN_HEIGHT_DP, AppPreferences.MAX_HEIGHT_DP)
        val root = FrameLayout(this)
        keyboardRoot = root
        root.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(height)
        )

        val theme = ThemeManager.selected(this)
        val background = ThemeBackgroundView(this)
        backgroundView = background
        root.addView(
            background,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        addLottieBackground(root, theme)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        keyboardContent = content
        root.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        renderKeyboard()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val preferences = AppPreferences.store(this)
        currentLanguage = preferences.getString(
            AppPreferences.CURRENT_LANGUAGE,
            AppPreferences.initialLanguage(this)
        ) ?: AppPreferences.ENGLISH
        emojiPanelVisible = false
        renderKeyboard()
    }

    override fun onDestroy() {
        ThemeManager.removeListener(this)
        AppPreferences.store(this).unregisterOnSharedPreferenceChangeListener(this)
        SoundManager.release()
        super.onDestroy()
    }

    override fun onSharedPreferenceChanged(
        sharedPreferences: SharedPreferences?,
        key: String?
    ) {
        when (key) {
            AppPreferences.KEYBOARD_HEIGHT -> {
                val heightDp = AppPreferences.store(this)
                    .getInt(AppPreferences.KEYBOARD_HEIGHT, AppPreferences.DEFAULT_HEIGHT_DP)
                    .coerceIn(AppPreferences.MIN_HEIGHT_DP, AppPreferences.MAX_HEIGHT_DP)
                keyboardRoot?.let { root ->
                    root.layoutParams = root.layoutParams.apply {
                        this.height = this@GamalKeyboardService.dp(heightDp)
                    }
                }
            }
            AppPreferences.CURRENT_LANGUAGE,
            AppPreferences.PREFERRED_LANGUAGE -> {
                currentLanguage = AppPreferences.store(this).getString(
                    AppPreferences.CURRENT_LANGUAGE,
                    AppPreferences.initialLanguage(this)
                ) ?: AppPreferences.ENGLISH
                if (!emojiPanelVisible) renderKeyboard()
            }
        }
    }

    override fun onThemeChanged(theme: KeyboardTheme) {
        backgroundView?.onThemeChanged(theme)
        keyboardRoot?.let { addLottieBackground(it, theme) }
        applyKeyTheme(theme)
    }

    private fun renderKeyboard() {
        val content = keyboardContent ?: return
        content.removeAllViews()
        keyViews.clear()
        if (emojiPanelVisible) {
            renderEmojiPanel(content)
        } else {
            addKeyRow(content, listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"))
            if (currentLanguage == AppPreferences.ARABIC) {
                addKeyRow(content, listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "د"))
                addKeyRow(content, listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"))
                addModifierRow(content, listOf("ذ", "ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ"))
            } else {
                addKeyRow(content, listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"))
                addKeyRow(content, listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"))
                addModifierRow(content, listOf("z", "x", "c", "v", "b", "n", "m"))
            }
        }
        applyKeyTheme(ThemeManager.selected(this))
    }

    private fun addKeyRow(parent: LinearLayout, labels: List<String>) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        labels.forEach { label -> row.addView(createKey(label), keyLayoutParams(1f)) }
        parent.addView(row, rowLayoutParams())
    }

    private fun addModifierRow(parent: LinearLayout, letters: List<String>) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        row.addView(createKey("⇧", special = true), keyLayoutParams(1.35f))
        row.addView(createKey("🌐", special = true), keyLayoutParams(1.15f))
        letters.forEach { label -> row.addView(createKey(label), keyLayoutParams(1f)) }
        row.addView(createKey("⌫", special = true), keyLayoutParams(1.35f))
        parent.addView(row, rowLayoutParams())

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        bottom.addView(createKey("☺", special = true), keyLayoutParams(1f))
        bottom.addView(createKey(",", special = true), keyLayoutParams(0.9f))
        bottom.addView(createKey("space", special = true), keyLayoutParams(4.4f))
        bottom.addView(createKey(".", special = true), keyLayoutParams(0.9f))
        bottom.addView(createKey(enterLabel(), special = true), keyLayoutParams(1.25f))
        parent.addView(bottom, rowLayoutParams())
    }

    private fun createKey(label: String, special: Boolean = false): TextView {
        val view = TextView(this).apply {
            gravity = Gravity.CENTER
            text = displayLabel(label)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label.length > 1 && label != "لا") 13f else 19f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            isFocusable = false
            isClickable = true
            isHapticFeedbackEnabled = false
            setSoundEffectsEnabled(false)
            contentDescription = accessibilityLabel(label)
            setPadding(dp(1), 0, dp(1), 0)
            background = keyDrawable(ThemeManager.selected(this@GamalKeyboardService), false, special)
        }
        keyViews.add(view to special)

        var longPressed = false
        val holdAction = Runnable {
            val alternatives = alternativesFor(label)
            if (alternatives.isNotEmpty()) {
                longPressed = true
                showAlternatives(view, alternatives)
            } else if (label == "⌫") {
                longPressed = true
                deletePreviousWord()
            }
        }
        view.setOnTouchListener { touched, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    longPressed = false
                    touched.isPressed = true
                    touched.background = keyDrawable(ThemeManager.selected(this), true, special)
                    mainHandler.postDelayed(holdAction, android.view.ViewConfiguration.getLongPressTimeout().toLong())
                    true
                }
                android.view.MotionEvent.ACTION_UP -> {
                    mainHandler.removeCallbacks(holdAction)
                    touched.isPressed = false
                    touched.background = keyDrawable(ThemeManager.selected(this), false, special)
                    val wasLongPressed = longPressed
                    if (!wasLongPressed) touched.performClick()
                    longPressed = false
                    true
                }
                android.view.MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(holdAction)
                    touched.isPressed = false
                    touched.background = keyDrawable(ThemeManager.selected(this), false, special)
                    longPressed = false
                    true
                }
                else -> true
            }
        }
        view.setOnClickListener {
            if (!longPressed) handleKey(label)
        }
        return view
    }

    private fun renderEmojiPanel(parent: LinearLayout) {
        val categories = listOf("😊", "🐻", "🍎", "⚽", "🚗", "❤️")
        val categoryRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        categories.forEachIndexed { index, category ->
            val button = TextView(this).apply {
                text = category
                textSize = 23f
                gravity = Gravity.CENTER
                isClickable = true
                isHapticFeedbackEnabled = false
                contentDescription = "Emoji category ${index + 1}"
                setOnClickListener {
                    emojiCategory = index
                    renderKeyboard()
                }
            }
            categoryRow.addView(button, LinearLayout.LayoutParams(0, dp(40), 1f))
        }
        parent.addView(categoryRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(42)
        ))

        val grid = GridLayout(this).apply {
            columnCount = 8
            rowCount = 4
        }
        emojiForCategory(emojiCategory).forEach { emoji ->
            val button = TextView(this).apply {
                text = emoji
                textSize = 25f
                gravity = Gravity.CENTER
                isClickable = true
                isHapticFeedbackEnabled = false
                contentDescription = "Emoji $emoji"
                setOnClickListener {
                    currentInputConnection?.commitText(emoji, 1)
                    playFeedback(SoundManager.Event.KEY)
                }
            }
            grid.addView(button, GridLayout.LayoutParams().apply {
                width = 0
                height = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(1), dp(1), dp(1), dp(1))
            })
        }
        parent.addView(grid, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
        val close = createKey("ABC", special = true)
        close.setOnTouchListener(null)
        close.setOnClickListener {
            emojiPanelVisible = false
            renderKeyboard()
        }
        parent.addView(close, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(38)
        ))
    }

    private fun handleKey(label: String) {
        when (label) {
            "🌐" -> {
                currentLanguage = if (currentLanguage == AppPreferences.ENGLISH) {
                    AppPreferences.ARABIC
                } else {
                    AppPreferences.ENGLISH
                }
                AppPreferences.store(this).edit()
                    .putString(AppPreferences.CURRENT_LANGUAGE, currentLanguage)
                    .apply()
                emojiPanelVisible = false
                playFeedback(SoundManager.Event.KEY)
                renderKeyboard()
            }
            "⇧" -> handleShift()
            "⌫" -> {
                currentInputConnection?.deleteSurroundingText(1, 0)
                playFeedback(SoundManager.Event.BACKSPACE)
            }
            "space" -> {
                currentInputConnection?.commitText(" ", 1)
                playFeedback(SoundManager.Event.SPACE)
            }
            "☺" -> {
                emojiPanelVisible = true
                emojiCategory = 0
                playFeedback(SoundManager.Event.KEY)
                renderKeyboard()
            }
            "↵", "Go", "Next", "Done", "Search", "Send" -> performEnter()
            "," -> {
                currentInputConnection?.commitText(",", 1)
                playFeedback(SoundManager.Event.KEY)
            }
            "." -> {
                currentInputConnection?.commitText(".", 1)
                playFeedback(SoundManager.Event.KEY)
            }
            else -> {
                val value = if (label.length == 1 && currentLanguage == AppPreferences.ENGLISH) {
                    if (shiftEnabled || capsLock) label.uppercase(Locale.ROOT) else label
                } else {
                    label
                }
                currentInputConnection?.commitText(value, 1)
                playFeedback(SoundManager.Event.KEY)
                if (shiftEnabled && !capsLock) {
                    shiftEnabled = false
                    renderKeyboard()
                }
            }
        }
    }

    private fun handleShift() {
        val now = SystemClock.uptimeMillis()
        if (capsLock) {
            capsLock = false
            shiftEnabled = false
        } else if (shiftEnabled && now - lastShiftTap < 400L) {
            capsLock = true
            shiftEnabled = true
        } else {
            shiftEnabled = !shiftEnabled
        }
        lastShiftTap = now
        playFeedback(SoundManager.Event.KEY)
        renderKeyboard()
    }

    private fun performEnter() {
        val connection = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE
        val performed = when (action) {
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_NEXT,
            EditorInfo.IME_ACTION_PREVIOUS,
            EditorInfo.IME_ACTION_SEARCH,
            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_DONE -> connection.performEditorAction(action)
            else -> false
        }
        if (!performed) {
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        playFeedback(SoundManager.Event.ENTER)
    }

    private fun deletePreviousWord() {
        val connection = currentInputConnection ?: return
        val beforeCursor = connection.getTextBeforeCursor(100, 0)?.toString() ?: return
        val length = beforeCursor.takeLastWhile { it.isWhitespace() }.length
        val wordLength = beforeCursor.dropLast(length).takeLastWhile { !it.isWhitespace() }.length
        val deleteCount = length + wordLength
        if (deleteCount > 0) connection.deleteSurroundingText(deleteCount, 0)
        else connection.deleteSurroundingText(1, 0)
        playFeedback(SoundManager.Event.BACKSPACE)
    }

    private fun showAlternatives(anchor: View, alternatives: List<String>) {
        val popupContent = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(5), dp(4), dp(5), dp(4))
            background = roundedDrawable(
                ThemeManager.selected(this@GamalKeyboardService).keyBackground,
                dp(12)
            )
        }
        val popup = PopupWindow(
            popupContent,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(48),
            true
        ).apply {
            elevation = dp(8).toFloat()
        }
        alternatives.forEach { alternative ->
            val item = TextView(this).apply {
                text = alternative
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding(dp(10), 0, dp(10), 0)
                isHapticFeedbackEnabled = false
                setTextColor(ThemeManager.selected(this@GamalKeyboardService).keyText)
                setOnClickListener {
                    currentInputConnection?.commitText(alternative, 1)
                    playFeedback(SoundManager.Event.KEY)
                    popup.dismiss()
                }
            }
            popupContent.addView(item, LinearLayout.LayoutParams(dp(42), dp(40)))
        }
        popup.showAsDropDown(anchor, 0, -anchor.height - dp(48))
    }

    private fun alternativesFor(label: String): List<String> {
        if (currentLanguage == AppPreferences.ARABIC) {
            return when (label) {
                "ا" -> listOf("أ", "إ", "آ", "ٱ")
                "ي" -> listOf("ى", "ئ")
                "ه" -> listOf("ة", "ه")
                "و" -> listOf("ؤ", "و")
                else -> emptyList()
            }
        }
        return when (label.lowercase(Locale.ROOT)) {
            "a" -> listOf("á", "à", "â", "ä", "æ")
            "e" -> listOf("é", "è", "ê", "ë")
            "i" -> listOf("í", "ì", "î", "ï")
            "o" -> listOf("ó", "ò", "ô", "ö", "ø")
            "u" -> listOf("ú", "ù", "û", "ü")
            "n" -> listOf("ñ")
            else -> emptyList()
        }
    }

    private fun playFeedback(event: SoundManager.Event) {
        val preferences = AppPreferences.store(this)
        if (preferences.getBoolean(AppPreferences.SOUND_ENABLED, true)) {
            val pack = preferences.getString(AppPreferences.SOUND_PACK, SoundManager.PACK_CLASSIC)
                ?: SoundManager.PACK_CLASSIC
            SoundManager.play(this, pack, event)
        }
        if (preferences.getBoolean(AppPreferences.VIBRATION_ENABLED, true)) {
            vibrate(preferences.getInt(AppPreferences.VIBRATION_STRENGTH, 45))
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(strength: Int) {
        val level = strength.coerceIn(0, 100)
        if (level == 0) return
        val duration = (5 + level * 0.35f).toLong()
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!vibrator.hasVibrator()) return
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration, level))
        } else {
            vibrator.vibrate(duration)
        }
    }

    private fun applyKeyTheme(theme: KeyboardTheme) {
        keyViews.forEach { (view, special) ->
            val selected = when (view.text.toString()) {
                "⇧" -> shiftEnabled
                else -> false
            }
            view.setTextColor(theme.keyText)
            view.background = keyDrawable(theme, selected, special)
        }
    }

    private fun keyDrawable(theme: KeyboardTheme, pressed: Boolean, special: Boolean): GradientDrawable {
        val base = if (pressed) theme.pressedKey else theme.keyBackground
        val color = if (special && !pressed) blend(base, theme.pressedKey, 0.12f) else base
        return roundedDrawable(color, dp(7)).apply {
            setStroke(dp(1), blend(color, theme.keyText, 0.12f))
        }
    }

    private fun roundedDrawable(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }

    private fun blend(first: Int, second: Int, amount: Float): Int {
        val inverse = 1f - amount
        return Color.rgb(
            (Color.red(first) * inverse + Color.red(second) * amount).toInt(),
            (Color.green(first) * inverse + Color.green(second) * amount).toInt(),
            (Color.blue(first) * inverse + Color.blue(second) * amount).toInt()
        )
    }

    private fun addLottieBackground(root: FrameLayout, theme: KeyboardTheme) {
        lottieView?.let {
            it.cancelAnimation()
            root.removeView(it)
        }
        lottieView = null
        val rawName = theme.lottieRaw ?: return
        val rawId = resources.getIdentifier(rawName, "raw", packageName)
        if (rawId == 0) return
        val animation = LottieAnimationView(this).apply {
            setAnimation(rawId)
            repeatCount = LottieDrawable.INFINITE
            repeatMode = LottieDrawable.RESTART
            alpha = 0.3f
            scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            playAnimation()
        }
        lottieView = animation
        root.addView(
            animation,
            1,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun keyLayoutParams(weight: Float): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
            setMargins(dp(2), dp(2), dp(2), dp(2))
        }

    private fun rowLayoutParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        )

    private fun displayLabel(label: String): String = when (label) {
        "space" -> "English (US)".takeIf { currentLanguage == AppPreferences.ENGLISH } ?: "العربية"
        "🌐" -> if (currentLanguage == AppPreferences.ENGLISH) "ع" else "EN"
        "↵" -> enterLabel()
        else -> if (label.length == 1 && currentLanguage == AppPreferences.ENGLISH &&
            (shiftEnabled || capsLock)
        ) label.uppercase(Locale.ROOT) else label
    }

    private fun accessibilityLabel(label: String): String = when (label) {
        "space" -> "Space"
        "🌐" -> if (currentLanguage == AppPreferences.ENGLISH) "Switch to Arabic" else "Switch to English"
        "⇧" -> if (capsLock) "Caps lock on" else "Shift"
        "⌫" -> "Backspace"
        "☺" -> "Emoji"
        "↵" -> enterLabel()
        else -> label
    }

    private fun enterLabel(): String {
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE
        return when (action) {
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_DONE -> "Done"
            EditorInfo.IME_ACTION_SEARCH -> "Search"
            EditorInfo.IME_ACTION_SEND -> "Send"
            else -> "↵"
        }
    }

    private fun emojiForCategory(index: Int): List<String> = when (index) {
        0 -> listOf("😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇", "🙂", "🙃", "😉", "😍", "🥰", "😘", "😋", "😎", "🤔", "😭", "😡", "🥳", "🤗", "😴", "🙏", "👏", "👍", "👎", "❤️", "💔", "✨", "🔥")
        1 -> listOf("🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🦋", "🐢", "🐬", "🐳", "🌸", "🌹", "🌻", "🌲", "🍀", "🌙", "☀️", "⭐", "🌈", "🌍")
        2 -> listOf("🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐", "🍒", "🍑", "🥭", "🍍", "🥥", "🥝", "🍅", "🥑", "🥕", "🌽", "🥦", "🍞", "🧀", "🥚", "🍕", "🍔", "🍟", "🌮", "🍰", "🍪", "☕", "🧃")
        3 -> listOf("⚽", "🏀", "🏈", "⚾", "🎾", "🏐", "🏉", "🥏", "🎱", "🏓", "🏸", "🥊", "🥋", "🎯", "⛳", "🏹", "🎣", "🥇", "🏆", "🎮", "🎲", "🎸", "🎹", "🎤", "🎧", "🎨", "🎭", "🎬", "🎉", "🎈", "🎁", "🪁")
        4 -> listOf("🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑", "🚒", "🚐", "🚚", "🚜", "🛵", "🚲", "✈️", "🚀", "🚁", "🚂", "🚆", "🚢", "⛵", "🚤", "🏠", "🏡", "🏢", "🏰", "🏖️", "🏕️", "🌋", "🗻", "🗽", "🌃")
        else -> listOf("❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💖", "💘", "💕", "💞", "❣️", "💟", "✅", "❌", "⚠️", "❓", "❗", "💯", "♻️", "🔔", "🔒", "🔑", "💡", "📌", "🎵", "©️", "®️", "™️", "➕")
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
