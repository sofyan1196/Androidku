package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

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

enum class NotificationCategory {
    COUPLE_CHAT,
    MISS_YOU_AND_DATE,
    LOVE_AND_CAPSULE,
    ALSHAMIRA_UPDATES
}

enum class ChatWallpaperStyle(val labelId: String) {
    ROMANTIC_HEARTS("Hati Romantis"),
    WARM_CLASSIC("Klasik Hangat"),
    STARRY_NIGHT("Bintang Malam"),
    MINIMAL_CLEAN("Bersih Minimalis")
}

data class UserAppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.BLUSH,
    val alarmEnabled: Boolean = true,
    val alarmToneMode: AlarmToneMode = AlarmToneMode.MUSICAL_ALARM,
    val dailyRoutineAlarmEnabled: Boolean = false,
    val dailyRoutineHour: Int = 7,
    val dailyRoutineMinute: Int = 30,
    val customHeroPhotoPaths: List<String> = emptyList(),
    val notifCoupleChatEnabled: Boolean = true,
    val notifMissYouAndDateEnabled: Boolean = true,
    val notifLoveAndCapsuleEnabled: Boolean = true,
    val notifAlshamiraUpdatesEnabled: Boolean = true,
    val chatWallpaperStyle: ChatWallpaperStyle = ChatWallpaperStyle.ROMANTIC_HEARTS
)

object ActiveChatScreenState {
    @Volatile
    var isAppInForeground: Boolean = false

    @Volatile
    var currentRoute: String? = null

    fun isViewingCoupleChat(): Boolean =
        isAppInForeground && currentRoute == "couple_chat"

    fun isViewingRoute(route: String): Boolean =
        isAppInForeground && currentRoute == route
}

data class CachedChatNotifLine(
    val senderName: String,
    val text: String,
    val timestampMillis: Long
)

class FamilyNotificationTracker(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "olh_notif_tracker",
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun hasNotified(eventKey: String): Boolean {
        if (eventKey.isBlank()) return false
        val set = prefs.getStringSet(KEY_NOTIFIED_IDS, emptySet()) ?: emptySet()
        return eventKey in set
    }

    @Synchronized
    fun markNotified(eventKey: String) {
        if (eventKey.isBlank()) return
        val current = (prefs.getStringSet(KEY_NOTIFIED_IDS, emptySet()) ?: emptySet()).toMutableList()
        if (eventKey in current) return
        current.add(eventKey)
        val trimmed = if (current.size > 200) current.takeLast(160) else current
        prefs.edit().putStringSet(KEY_NOTIFIED_IDS, trimmed.toSet()).apply()
    }

    @Synchronized
    fun getLastChatSeenMillis(uid: String): Long =
        prefs.getLong("${KEY_LAST_CHAT_MS}_$uid", 0L)

    @Synchronized
    fun updateLastChatSeenMillis(uid: String, millis: Long) {
        val prev = getLastChatSeenMillis(uid)
        if (millis > prev) {
            prefs.edit().putLong("${KEY_LAST_CHAT_MS}_$uid", millis).apply()
        }
    }

    @Synchronized
    fun getLastMissYouMillis(uid: String): Long =
        prefs.getLong("${KEY_LAST_MISS_MS}_$uid", 0L)

    @Synchronized
    fun updateLastMissYouMillis(uid: String, millis: Long) {
        val prev = getLastMissYouMillis(uid)
        if (millis > prev) {
            prefs.edit().putLong("${KEY_LAST_MISS_MS}_$uid", millis).apply()
        }
    }

    @Synchronized
    fun getRecentChatLines(): List<CachedChatNotifLine> {
        val raw = prefs.getString(KEY_CHAT_LINES_JSON, "[]") ?: "[]"
        val list = mutableListOf<CachedChatNotifLine>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("t", "")
                if (text.isBlank()) continue
                list.add(
                    CachedChatNotifLine(
                        senderName = obj.optString("s", "Pasangan"),
                        text = text,
                        timestampMillis = obj.optLong("ts", System.currentTimeMillis())
                    )
                )
            }
        }
        return list
    }

    @Synchronized
    fun appendAndGetRecentChatLines(
        senderName: String,
        text: String,
        timestampMillis: Long
    ): List<CachedChatNotifLine> {
        val list = getRecentChatLines().toMutableList()
        list.add(CachedChatNotifLine(senderName, text, timestampMillis))
        val trimmed = list.takeLast(8)
        val outArr = JSONArray()
        trimmed.forEach { item ->
            outArr.put(
                JSONObject().apply {
                    put("s", item.senderName)
                    put("t", item.text)
                    put("ts", item.timestampMillis)
                }
            )
        }
        prefs.edit().putString(KEY_CHAT_LINES_JSON, outArr.toString()).apply()
        return trimmed
    }

    @Synchronized
    fun clearRecentChatLines() {
        prefs.edit().remove(KEY_CHAT_LINES_JSON).apply()
    }

    companion object {
        private const val KEY_NOTIFIED_IDS = "notified_ids"
        private const val KEY_LAST_CHAT_MS = "last_chat_ms"
        private const val KEY_LAST_MISS_MS = "last_miss_ms"
        private const val KEY_CHAT_LINES_JSON = "chat_lines_json"
    }
}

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
        val NOTIF_COUPLE_CHAT = booleanPreferencesKey("notif_couple_chat")
        val NOTIF_MISS_YOU_DATE = booleanPreferencesKey("notif_miss_you_date")
        val NOTIF_LOVE_CAPSULE = booleanPreferencesKey("notif_love_capsule")
        val NOTIF_ALSHAMIRA_UPDATES = booleanPreferencesKey("notif_alshamira_updates")
        val CHAT_WALLPAPER = stringPreferencesKey("chat_wallpaper")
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
                .orEmpty(),
            notifCoupleChatEnabled = prefs[Keys.NOTIF_COUPLE_CHAT] ?: true,
            notifMissYouAndDateEnabled = prefs[Keys.NOTIF_MISS_YOU_DATE] ?: true,
            notifLoveAndCapsuleEnabled = prefs[Keys.NOTIF_LOVE_CAPSULE] ?: true,
            notifAlshamiraUpdatesEnabled = prefs[Keys.NOTIF_ALSHAMIRA_UPDATES] ?: true,
            chatWallpaperStyle = ChatWallpaperStyle.entries.firstOrNull { it.name == prefs[Keys.CHAT_WALLPAPER] }
                ?: ChatWallpaperStyle.ROMANTIC_HEARTS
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

    suspend fun setNotificationCategory(category: NotificationCategory, enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            when (category) {
                NotificationCategory.COUPLE_CHAT -> prefs[Keys.NOTIF_COUPLE_CHAT] = enabled
                NotificationCategory.MISS_YOU_AND_DATE -> prefs[Keys.NOTIF_MISS_YOU_DATE] = enabled
                NotificationCategory.LOVE_AND_CAPSULE -> prefs[Keys.NOTIF_LOVE_CAPSULE] = enabled
                NotificationCategory.ALSHAMIRA_UPDATES -> prefs[Keys.NOTIF_ALSHAMIRA_UPDATES] = enabled
            }
        }
    }

    suspend fun setChatWallpaperStyle(style: ChatWallpaperStyle) {
        context.appPreferencesDataStore.edit { it[Keys.CHAT_WALLPAPER] = style.name }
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
