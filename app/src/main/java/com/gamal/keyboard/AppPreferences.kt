package com.gamal.keyboard

import android.content.Context
import android.content.SharedPreferences

object AppPreferences {
    private const val FILE_NAME = "gamal_keyboard_preferences"
    const val THEME_ID = "theme_id"
    const val SOUND_PACK = "sound_pack"
    const val SOUND_ENABLED = "sound_enabled"
    const val VIBRATION_ENABLED = "vibration_enabled"
    const val VIBRATION_STRENGTH = "vibration_strength"
    const val KEYBOARD_HEIGHT = "keyboard_height"
    const val PREFERRED_LANGUAGE = "preferred_language"
    const val CURRENT_LANGUAGE = "current_language"
    const val ONBOARDING_COMPLETE = "onboarding_complete"

    fun store(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun initialLanguage(context: Context): String =
        store(context).getString(PREFERRED_LANGUAGE, ENGLISH) ?: ENGLISH

    const val ENGLISH = "en"
    const val ARABIC = "ar"
    const val DEFAULT_HEIGHT_DP = 250
    const val MIN_HEIGHT_DP = 180
    const val MAX_HEIGHT_DP = 320
}
