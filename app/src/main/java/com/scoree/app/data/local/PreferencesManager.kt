package com.scoree.app.data.local

import android.content.Context
import com.scoree.app.domain.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight SharedPreferences store for UI preferences (theme mode).
 */
class PreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences("scoree_prefs", Context.MODE_PRIVATE)

    private val _themePreference = MutableStateFlow(loadTheme())
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private fun loadTheme(): ThemePreference {
        val raw = prefs.getString(KEY_THEME, ThemePreference.LIGHT.name)
        return runCatching { ThemePreference.valueOf(raw ?: ThemePreference.LIGHT.name) }
            .getOrDefault(ThemePreference.LIGHT)
    }

    fun setTheme(preference: ThemePreference) {
        prefs.edit().putString(KEY_THEME, preference.name).apply()
        _themePreference.value = preference
    }

    companion object {
        private const val KEY_THEME = "theme_preference"
    }
}
