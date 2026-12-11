package com.parlee.app.data

import android.content.Context
import androidx.core.content.edit

/** Preferências do app. O tema padrão é o claro; o escuro só vale se o usuário escolher. */
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("parlee_settings", Context.MODE_PRIVATE)

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, false)
        set(value) = prefs.edit { putBoolean(KEY_DARK_THEME, value) }

    private companion object {
        const val KEY_DARK_THEME = "dark_theme"
    }
}
