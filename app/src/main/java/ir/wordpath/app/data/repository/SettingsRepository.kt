package ir.wordpath.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("wordpath_settings")

data class AppSettings(
    val themeMode: String = "system",
    val dailyGoal: Int = 10,
    val accent: String = "US",
    val speechRate: Float = 1.0f,
    val autoPlay: Boolean = true,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val showIpa: Boolean = true,
    val fontScale: Float = 1.0f,
)

class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { preferences ->
            val next = transform(preferences.toSettings())
            preferences[Keys.THEME] = next.themeMode
            preferences[Keys.DAILY_GOAL] = next.dailyGoal.coerceIn(3, 200)
            preferences[Keys.ACCENT] = next.accent
            preferences[Keys.SPEECH_RATE] = next.speechRate.coerceIn(0.5f, 1.6f)
            preferences[Keys.AUTO_PLAY] = next.autoPlay
            preferences[Keys.REMINDERS] = next.remindersEnabled
            preferences[Keys.REMINDER_HOUR] = next.reminderHour.coerceIn(0, 23)
            preferences[Keys.REMINDER_MINUTE] = next.reminderMinute.coerceIn(0, 59)
            preferences[Keys.SHOW_IPA] = next.showIpa
            preferences[Keys.FONT_SCALE] = next.fontScale.coerceIn(0.85f, 1.35f)
        }
    }

    private fun Preferences.toSettings() = AppSettings(
        themeMode = this[Keys.THEME] ?: "system",
        dailyGoal = this[Keys.DAILY_GOAL] ?: 10,
        accent = this[Keys.ACCENT] ?: "US",
        speechRate = this[Keys.SPEECH_RATE] ?: 1.0f,
        autoPlay = this[Keys.AUTO_PLAY] ?: true,
        remindersEnabled = this[Keys.REMINDERS] ?: false,
        reminderHour = this[Keys.REMINDER_HOUR] ?: 20,
        reminderMinute = this[Keys.REMINDER_MINUTE] ?: 0,
        showIpa = this[Keys.SHOW_IPA] ?: true,
        fontScale = this[Keys.FONT_SCALE] ?: 1.0f,
    )

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val ACCENT = stringPreferencesKey("accent")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val AUTO_PLAY = booleanPreferencesKey("auto_play")
        val REMINDERS = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val SHOW_IPA = booleanPreferencesKey("show_ipa")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }
}
