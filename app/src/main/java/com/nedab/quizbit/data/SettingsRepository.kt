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
    private val KEY_ONLINE_SETS_CONSENT = androidx.datastore.preferences.core.booleanPreferencesKey("online_sets_consent")
    private val KEY_ROUND_SIZE = androidx.datastore.preferences.core.intPreferencesKey("round_size")
    private val KEY_CUSTOM_SOURCES = androidx.datastore.preferences.core.stringSetPreferencesKey("custom_sources")
    private val KEY_ACTIVE_PROFILE = androidx.datastore.preferences.core.stringPreferencesKey("active_profile")
    private val KEY_ROUND_PROGRESS = androidx.datastore.preferences.core.stringPreferencesKey("round_progress")
    private val KEY_INDEX_STAND = androidx.datastore.preferences.core.stringPreferencesKey("index_stand") // JSON: {baseUrl: "lastModified|fetchedAt"}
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

    /** Round size in questions (one of [ROUND_SIZE_OPTIONS], default [ROUND_SIZE]). */
    val roundSize: Flow<Int> = dataStore.data.map { prefs -> (prefs[KEY_ROUND_SIZE] ?: ROUND_SIZE).coerceIn(ROUND_SIZE_OPTIONS.min(), ROUND_SIZE_OPTIONS.max()) }

    /** Sets the round size (persisted). */
    suspend fun setRoundSize(size: Int) {
        dataStore.edit { it[KEY_ROUND_SIZE] = size.coerceIn(ROUND_SIZE_OPTIONS.min(), ROUND_SIZE_OPTIONS.max()) }
    }

    /** Index stand per source baseUrl: JSON map baseUrl -> "lastModified|fetchedAtMs". */
    val indexStand: Flow<Map<String, String>> = dataStore.data.map { prefs ->
        (prefs[KEY_INDEX_STAND] ?: "{}").let { json ->
            runCatching {
                val m = com.nedab.quizbit.data.SimpleJson.parse(json) as? Map<*, *> ?: emptyMap<String, Any>()
                m.entries.associate { (k, v) -> k.toString() to v.toString() }
            }.getOrElse { emptyMap() }
        }
    }

    /** Stores the index stand for a source (lastModified header + fetch time). */
    suspend fun setIndexStand(baseUrl: String, lastModified: String?, fetchedAtMs: Long) {
        dataStore.edit { prefs ->
            val cur = prefs[KEY_INDEX_STAND] ?: "{}"
            val m = runCatching { com.nedab.quizbit.data.SimpleJson.parse(cur) as? MutableMap<String, Any> }.getOrNull() ?: mutableMapOf()
            m[baseUrl] = "${lastModified ?: "?"}|$fetchedAtMs"
            prefs[KEY_INDEX_STAND] = com.nedab.quizbit.data.SimpleJson.writeMap(m)
        }
    }

    /** Saved (paused) round progress as JSON, or null. Resume across days; scoring only on finish (User 2026-11-29). */
    val roundProgress: Flow<String?> = dataStore.data.map { prefs -> prefs[KEY_ROUND_PROGRESS] }

    /** Saves/overwrites the paused round progress (null = clear). */
    suspend fun setRoundProgress(json: String?) {
        dataStore.edit { prefs ->
            if (json == null) prefs.remove(KEY_ROUND_PROGRESS) else prefs[KEY_ROUND_PROGRESS] = json
        }
    }

    /** Active guest profile id (null = none selected yet). */
    val activeProfileId: Flow<String?> = dataStore.data.map { prefs -> prefs[KEY_ACTIVE_PROFILE] }

    /** Löscht ALLE Einstellungen (DataStore) – Factory-Reset. */
    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    /** Sets the active guest profile. */
    suspend fun setActiveProfile(id: String?) {
        dataStore.edit { prefs ->
            if (id == null) prefs.remove(KEY_ACTIVE_PROFILE) else prefs[KEY_ACTIVE_PROFILE] = id
        }
    }

    /** Custom "more questions" sources (raw base URLs of quizbit-sets-like repos). */
    val customSources: Flow<List<String>> = dataStore.data.map { prefs -> (prefs[KEY_CUSTOM_SOURCES] ?: emptySet()).toList().sorted() }

    /** Adds/removes a custom source. */
    suspend fun setCustomSource(url: String, add: Boolean) {
        dataStore.edit { prefs ->
            val cur = (prefs[KEY_CUSTOM_SOURCES] ?: emptySet()).toMutableSet()
            if (add) cur.add(url) else cur.remove(url)
            prefs[KEY_CUSTOM_SOURCES] = cur
        }
    }

    /** Consent for loading the community set list from GitHub (default: false – app stays offline). */
    val onlineSetsConsent: Flow<Boolean> = dataStore.data.map { prefs -> prefs[KEY_ONLINE_SETS_CONSENT] ?: false }

    /** Stores the consent for the online set list (only ever set to true via the consent dialog). */
    suspend fun setOnlineSetsConsent(consent: Boolean) {
        dataStore.edit { it[KEY_ONLINE_SETS_CONSENT] = consent }
    }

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
