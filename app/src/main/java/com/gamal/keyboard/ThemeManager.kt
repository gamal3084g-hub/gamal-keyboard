package com.gamal.keyboard

import android.content.Context
import org.json.JSONArray
import java.util.concurrent.CopyOnWriteArraySet

data class KeyboardTheme(
    val id: String,
    val name: String,
    val backgroundType: String,
    val backgroundColors: List<Int>,
    val animation: String?,
    val lottieRaw: String?,
    val keyBackground: Int,
    val keyText: Int,
    val pressedKey: Int
)

object ThemeManager {
    fun interface ThemeListener {
        fun onThemeChanged(theme: KeyboardTheme)
    }

    private val listeners = CopyOnWriteArraySet<ThemeListener>()
    @Volatile
    private var cachedThemes: List<KeyboardTheme>? = null

    fun themes(context: Context): List<KeyboardTheme> {
        cachedThemes?.let { return it }
        return synchronized(this) {
            cachedThemes ?: loadThemes(context.applicationContext).also { cachedThemes = it }
        }
    }

    fun selected(context: Context): KeyboardTheme {
        val available = themes(context)
        val selectedId = AppPreferences.store(context).getString(AppPreferences.THEME_ID, null)
        return available.firstOrNull { it.id == selectedId } ?: available.first()
    }

    fun select(context: Context, theme: KeyboardTheme) {
        require(themes(context).any { it.id == theme.id }) { "Unknown keyboard theme: ${theme.id}" }
        AppPreferences.store(context).edit().putString(AppPreferences.THEME_ID, theme.id).apply()
        notifyThemeChanged(context)
    }

    fun addListener(listener: ThemeListener) {
        listeners.add(listener)
    }

    fun removeListener(listener: ThemeListener) {
        listeners.remove(listener)
    }

    fun notifyThemeChanged(context: Context) {
        val theme = selected(context)
        listeners.forEach { it.onThemeChanged(theme) }
    }

    private fun loadThemes(context: Context): List<KeyboardTheme> {
        val json = context.assets.open("themes.json").bufferedReader().use { it.readText() }
        val entries = JSONArray(json)
        require(entries.length() >= 12) { "themes.json must contain at least 12 themes." }
        return List(entries.length()) { index ->
            val entry = entries.getJSONObject(index)
            val background = entry.getJSONObject("background")
            val colors = background.getJSONArray("colors")
            KeyboardTheme(
                id = entry.getString("id"),
                name = entry.getString("name"),
                backgroundType = background.getString("type"),
                backgroundColors = List(colors.length()) { colorIndex ->
                    android.graphics.Color.parseColor(colors.getString(colorIndex))
                },
                animation = background.optString("animation").takeIf { it.isNotBlank() },
                lottieRaw = background.optString("lottieRaw").takeIf { it.isNotBlank() },
                keyBackground = android.graphics.Color.parseColor(entry.getString("keyBackground")),
                keyText = android.graphics.Color.parseColor(entry.getString("keyText")),
                pressedKey = android.graphics.Color.parseColor(entry.getString("pressedKey"))
            )
        }
    }
}
