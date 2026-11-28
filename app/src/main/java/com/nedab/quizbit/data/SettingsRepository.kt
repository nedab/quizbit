package com.nedab.quizbit.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** DataStore for app settings (Preferences) – one file "settings". */
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Dark-mode setting of the app. */
enum class DarkMode {
    SYSTEM, LIGHT, DARK;

    /** Resolve to concrete light/dark ([systemDark] = the device's system setting). */
    fun resolve(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

/**
 * App settings (Jetpack DataStore Preferences) – reactive as [Flow] so the theme
 * (MainActivity reads [darkMode]) and the settings screen react instantly.
 */
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
) {
    companion object {
        private val KEY_DARK_MODE = stringPreferencesKey("dark_mode")
        private val KEY_LAST_STUDY_DAY = stringPreferencesKey("last_study_day")
        private val KEY_STREAK = intPreferencesKey("streak")

        /** Public so the ReminderReceiver can read the flag synchronously. */
        val KEY_REMINDER_ENABLED = androidx.datastore.preferences.core.booleanPreferencesKey("reminder_enabled")
        val KEY_REMINDER_HOUR = androidx.datastore.preferences.core.intPreferencesKey("reminder_hour")
    private val KEY_COLOR_SCHEME = androidx.datastore.preferences.core.stringPreferencesKey("color_scheme")
        private val KEY_SAMPLES_LOADED = androidx.datastore.preferences.core.booleanPreferencesKey("samples_loaded")

        /** Key for "today"/"yesterday" (year+day) – java.time needs API 26+, so Calendar. */
        fun todayKey(offsetDays: Int = 0): String {
            val c = java.util.Calendar.getInstance()
            c.add(java.util.Calendar.DAY_OF_YEAR, offsetDays)
            return "${c.get(java.util.Calendar.YEAR)}-${c.get(java.util.Calendar.DAY_OF_YEAR)}"
        }

        /** Pure streak logic (testable): same day -> streak stays; yesterday -> +1; older -> 1. */
        fun nextStreak(lastDay: String?, today: String, yesterday: String, current: Int): Int =
            when (lastDay) {
                null -> 1
                today -> current.coerceAtLeast(1)
                yesterday -> current + 1
                else -> 1
            }
    }

    /** Current dark mode (default: [DarkMode.SYSTEM]). */
    val darkMode: Flow<DarkMode> = dataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE]?.let { raw -> DarkMode.entries.firstOrNull { it.name == raw } }
            ?: DarkMode.SYSTEM
    }

    /** Sets the dark mode (persisted in the DataStore). */
    suspend fun setDarkMode(mode: DarkMode) {
        dataStore.edit { prefs -> prefs[KEY_DARK_MODE] = mode.name }
    }

    /** Were the sample sets already preloaded on first launch? */
    val samplesLoaded: Flow<Boolean> = dataStore.data.map { prefs -> prefs[KEY_SAMPLES_LOADED] == true }

    suspend fun markSamplesLoaded() {
        dataStore.edit { prefs -> prefs[KEY_SAMPLES_LOADED] = true }
    }

    /** Daily reminder enabled (default: off). */
    val reminderEnabled: Flow<Boolean> = dataStore.data.map { prefs -> prefs[KEY_REMINDER_ENABLED] == true }

    /** Enables/disables the reminder and (de)activates the alarm immediately. */
    suspend fun setReminderEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_REMINDER_ENABLED] = enabled }
        if (enabled) ReminderScheduler.schedule(appContext, currentHour()) else ReminderScheduler.cancel(appContext)
    }

    /** Selected primary color palette key (default "amber") – see [com.nedab.quizbit.ui.theme.AppPalettes]. */
    val colorScheme: Flow<String> = dataStore.data.map { prefs -> prefs[KEY_COLOR_SCHEME] ?: "amber" }

    /** Sets the primary color palette (persisted; theme reacts instantly). */
    suspend fun setColorScheme(key: String) {
        dataStore.edit { it[KEY_COLOR_SCHEME] = key }
    }

    /** Hour of the daily reminder (default 18), 6–22. */
    val reminderHour: Flow<Int> = dataStore.data.map { prefs -> (prefs[KEY_REMINDER_HOUR] ?: 18).coerceIn(6, 22) }

    private suspend fun currentHour(): Int =
        dataStore.data.first()[KEY_REMINDER_HOUR] ?: 18

    /** Changes the reminder hour and reschedules the alarm (user todo 2026-11-28). */
    suspend fun setReminderHour(hour: Int) {
        val h = hour.coerceIn(6, 22)
        dataStore.edit { prefs -> prefs[KEY_REMINDER_HOUR] = h }
        // nur neu planen, wenn Erinnerung an
        if (dataStore.data.first()[KEY_REMINDER_ENABLED] == true) {
            ReminderScheduler.schedule(appContext, h)
        }
    }

    /** Current learning streak (days in a row). */
    val streak: Flow<Int> = dataStore.data.map { prefs -> prefs[KEY_STREAK] ?: 0 }

    /** Whether the user already learned today (at least one answer). */
    val studiedToday: Flow<Boolean> = dataStore.data.map { prefs -> prefs[KEY_LAST_STUDY_DAY] == todayKey() }

    /**
     * Called after every answered quiz question (updates the streak).
     * [learnedSomething] = false (question was already at L4/"mastered") -> does NOT count toward
     * the streak, so a finished set can't be "farmed" daily (user decision 2026-11-27).
     */
    suspend fun markStudied(learnedSomething: Boolean = true) {
        if (!learnedSomething) return
        val today = todayKey()
        val yesterday = todayKey(-1)
        dataStore.edit { prefs ->
            val last = prefs[KEY_LAST_STUDY_DAY] // read before overwriting
            val current = prefs[KEY_STREAK] ?: 0
            prefs[KEY_LAST_STUDY_DAY] = today
            prefs[KEY_STREAK] = nextStreak(last, today, yesterday, current)
        }
    }
}
