package com.example.android_app_test_v1.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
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
) {
    companion object {
        private val KEY_DARK_MODE = stringPreferencesKey("dark_mode")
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
}
