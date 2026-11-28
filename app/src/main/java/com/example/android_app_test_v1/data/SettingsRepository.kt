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

/** DataStore für die App-Einstellungen (Preferences) – eine Datei „settings". */
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Dark-Mode-Einstellung der App. */
enum class DarkMode {
    SYSTEM, LIGHT, DARK;

    /** Auflösen auf konkret hell/dunkel ([systemDark] = Systemeinstellung des Geräts). */
    fun resolve(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

/**
 * App-Einstellungen (Jetpack DataStore Preferences) – reaktiv als [Flow], damit Theme
 * (MainActivity liest [darkMode]) und Settings-Screen sofort reagieren.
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

        /** Öffentlich, damit der ReminderReceiver den Status synchron lesen kann. */
        val KEY_REMINDER_ENABLED = androidx.datastore.preferences.core.booleanPreferencesKey("reminder_enabled")
        val KEY_REMINDER_HOUR = androidx.datastore.preferences.core.intPreferencesKey("reminder_hour")
        private val KEY_SAMPLES_LOADED = androidx.datastore.preferences.core.booleanPreferencesKey("samples_loaded")

        /** Schlüssel „heute“/„gestern“ (Jahr+Tag) – java.time geht auf minSdk 24 nicht, daher Calendar. */
        fun todayKey(offsetDays: Int = 0): String {
            val c = java.util.Calendar.getInstance()
            c.add(java.util.Calendar.DAY_OF_YEAR, offsetDays)
            return "${c.get(java.util.Calendar.YEAR)}-${c.get(java.util.Calendar.DAY_OF_YEAR)}"
        }

        /** Reine Streak-Logik (testbar): gleicher Tag -> Streak bleibt; gestern -> +1; älter -> 1. */
        fun nextStreak(lastDay: String?, today: String, yesterday: String, current: Int): Int =
            when (lastDay) {
                null -> 1
                today -> current.coerceAtLeast(1)
                yesterday -> current + 1
                else -> 1
            }
    }

    /** Aktueller Dark Mode (Default: [DarkMode.SYSTEM]). */
    val darkMode: Flow<DarkMode> = dataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE]?.let { raw -> DarkMode.entries.firstOrNull { it.name == raw } }
            ?: DarkMode.SYSTEM
    }

    /** Setzt den Dark Mode (persistiert im DataStore). */
    suspend fun setDarkMode(mode: DarkMode) {
        dataStore.edit { prefs -> prefs[KEY_DARK_MODE] = mode.name }
    }

    /** Wurden die Beispiel-Sets beim ersten Start schon vorgeladen? */
    val samplesLoaded: Flow<Boolean> = dataStore.data.map { prefs -> prefs[KEY_SAMPLES_LOADED] == true }

    suspend fun markSamplesLoaded() {
        dataStore.edit { prefs -> prefs[KEY_SAMPLES_LOADED] = true }
    }

    /** Tägliche Erinnerung aktiv (Default: aus). */
    val reminderEnabled: Flow<Boolean> = dataStore.data.map { prefs -> prefs[KEY_REMINDER_ENABLED] == true }

    /** Schaltet die Erinnerung an/aus und (de)aktiviert den Alarm sofort. */
    suspend fun setReminderEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_REMINDER_ENABLED] = enabled }
        if (enabled) ReminderScheduler.schedule(appContext, currentHour()) else ReminderScheduler.cancel(appContext)
    }

    /** Uhrzeit der täglichen Erinnerung (Default 18), 6–22 Uhr. */
    val reminderHour: Flow<Int> = dataStore.data.map { prefs -> (prefs[KEY_REMINDER_HOUR] ?: 18).coerceIn(6, 22) }

    private suspend fun currentHour(): Int =
        dataStore.data.first()[KEY_REMINDER_HOUR] ?: 18

    /** Ändert die Erinnerungs-Uhrzeit und plant den Alarm neu (User-Todo 2026-11-28). */
    suspend fun setReminderHour(hour: Int) {
        val h = hour.coerceIn(6, 22)
        dataStore.edit { prefs -> prefs[KEY_REMINDER_HOUR] = h }
        // nur neu planen, wenn Erinnerung an
        if (dataStore.data.first()[KEY_REMINDER_ENABLED] == true) {
            ReminderScheduler.schedule(appContext, h)
        }
    }

    /** Aktuelle Lern-Serie (Tage in Folge). */
    val streak: Flow<Int> = dataStore.data.map { prefs -> prefs[KEY_STREAK] ?: 0 }

    /** Ob heute schon gelernt wurde (mindestens eine Antwort). */
    val studiedToday: Flow<Boolean> = dataStore.data.map { prefs -> prefs[KEY_LAST_STUDY_DAY] == todayKey() }

    /**
     * Wird nach jeder beantworteten Quiz-Frage aufgerufen (aktualisiert Streak).
     * [learnedSomething] = false (Frage war schon auf L4/„sitzt“) → zählt NICHT für den Streak,
     * damit ein fertiges Set nicht täglich „gefarmt" werden kann (User-Entscheidung 2026-11-27).
     */
    suspend fun markStudied(learnedSomething: Boolean = true) {
        if (!learnedSomething) return
        val today = todayKey()
        val yesterday = todayKey(-1)
        dataStore.edit { prefs ->
            val last = prefs[KEY_LAST_STUDY_DAY] // vor dem Überschreiben lesen
            val current = prefs[KEY_STREAK] ?: 0
            prefs[KEY_LAST_STUDY_DAY] = today
            prefs[KEY_STREAK] = nextStreak(last, today, yesterday, current)
        }
    }
}
