package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPreferencesDataStore by preferencesDataStore(name = "our_little_home_prefs")

enum class ThemeMode(val labelId: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Siang Hangat"),
    DARK("Malam Lembut")
}

enum class ThemePalette(val labelId: String) {
    BLUSH("Blush Hangat"),
    SAGE("Sage Tenang"),
    LAVENDER("Lavender Lembut")
}

enum class AlarmToneMode(val labelId: String) {
    MUSICAL_ALARM("Alarm Musik"),
    RINGTONE("Nada Dering"),
    GENTLE_CHIME("Notifikasi Lembut")
}

data class UserAppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.BLUSH,
    val alarmEnabled: Boolean = true,
    val alarmToneMode: AlarmToneMode = AlarmToneMode.MUSICAL_ALARM,
    val dailyRoutineAlarmEnabled: Boolean = false,
    val dailyRoutineHour: Int = 7,
    val dailyRoutineMinute: Int = 30,
    val customHeroPhotoPaths: List<String> = emptyList()
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        val ALARM_TONE_MODE = stringPreferencesKey("alarm_tone_mode")
        val DAILY_ALARM_ENABLED = booleanPreferencesKey("daily_alarm_enabled")
        val DAILY_ALARM_HOUR = intPreferencesKey("daily_alarm_hour")
        val DAILY_ALARM_MINUTE = intPreferencesKey("daily_alarm_minute")
        val CUSTOM_HERO_PHOTOS = stringPreferencesKey("custom_hero_photos")
    }

    val preferencesFlow: Flow<UserAppPreferences> = context.appPreferencesDataStore.data.map { prefs ->
        UserAppPreferences(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            themePalette = ThemePalette.entries.firstOrNull { it.name == prefs[Keys.THEME_PALETTE] } ?: ThemePalette.BLUSH,
            alarmEnabled = prefs[Keys.ALARM_ENABLED] ?: true,
            alarmToneMode = AlarmToneMode.entries.firstOrNull { it.name == prefs[Keys.ALARM_TONE_MODE] } ?: AlarmToneMode.MUSICAL_ALARM,
            dailyRoutineAlarmEnabled = prefs[Keys.DAILY_ALARM_ENABLED] ?: false,
            dailyRoutineHour = prefs[Keys.DAILY_ALARM_HOUR] ?: 7,
            dailyRoutineMinute = prefs[Keys.DAILY_ALARM_MINUTE] ?: 30,
            customHeroPhotoPaths = prefs[Keys.CUSTOM_HERO_PHOTOS]
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() && java.io.File(it).exists() }
                .orEmpty()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun toggleQuickNightMode(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        context.appPreferencesDataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun setAlarmSettings(enabled: Boolean, toneMode: AlarmToneMode) {
        context.appPreferencesDataStore.edit {
            it[Keys.ALARM_ENABLED] = enabled
            it[Keys.ALARM_TONE_MODE] = toneMode.name
        }
    }

    suspend fun setDailyRoutineAlarm(enabled: Boolean, hour: Int, minute: Int) {
        context.appPreferencesDataStore.edit {
            it[Keys.DAILY_ALARM_ENABLED] = enabled
            it[Keys.DAILY_ALARM_HOUR] = hour
            it[Keys.DAILY_ALARM_MINUTE] = minute
        }
    }

    suspend fun addCustomHeroPhoto(path: String) {
        context.appPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_HERO_PHOTOS]
                ?.split("|")
                ?.filter { it.isNotBlank() && java.io.File(it).exists() }
                .orEmpty()
            val updated = (listOf(path) + current).distinct().take(6)
            prefs[Keys.CUSTOM_HERO_PHOTOS] = updated.joinToString("|")
        }
    }

    suspend fun removeCustomHeroPhoto(path: String) {
        context.appPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_HERO_PHOTOS]
                ?.split("|")
                ?.filter { it.isNotBlank() && it != path }
                .orEmpty()
            prefs[Keys.CUSTOM_HERO_PHOTOS] = current.joinToString("|")
        }
    }
}
