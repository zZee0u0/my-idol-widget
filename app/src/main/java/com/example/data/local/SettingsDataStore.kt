package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.WeekStartDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "idol_studio_settings")

data class AppSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val default24HourClock: Boolean = false,
    val defaultWeekStart: WeekStartDay = WeekStartDay.SUNDAY,
    val showAlignmentGuides: Boolean = true
)

class SettingsDataStore(private val context: Context) {
    val settingsFlow: Flow<AppSettingsState> = context.settingsDataStore.data.map { prefs ->
        AppSettingsState(
            themeMode = AppThemeMode.entries.firstOrNull {
                it.name == prefs[KEY_THEME_MODE]
            } ?: AppThemeMode.SYSTEM,
            useDynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
            default24HourClock = prefs[KEY_CLOCK_24H] ?: false,
            defaultWeekStart = WeekStartDay.entries.firstOrNull {
                it.name == prefs[KEY_WEEK_START]
            } ?: WeekStartDay.SUNDAY,
            showAlignmentGuides = prefs[KEY_ALIGNMENT_GUIDES] ?: true
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDefault24HourClock(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_CLOCK_24H] = enabled }
    }

    suspend fun setDefaultWeekStart(day: WeekStartDay) {
        context.settingsDataStore.edit { it[KEY_WEEK_START] = day.name }
    }

    suspend fun setShowAlignmentGuides(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_ALIGNMENT_GUIDES] = enabled }
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val KEY_CLOCK_24H = booleanPreferencesKey("clock_24h")
        private val KEY_WEEK_START = stringPreferencesKey("week_start")
        private val KEY_ALIGNMENT_GUIDES = booleanPreferencesKey("alignment_guides")
    }
}
