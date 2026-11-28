package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.DarkMode
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState des Menü/Settings-Screens (Dark Mode + tägliche Erinnerung). */
data class SettingsUiState(
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val reminderEnabled: Boolean = false,
)

/**
 * ViewModel für Menü/Settings: liest den Dark Mode reaktiv aus dem DataStore
 * (genau ein Collector in init – DataStore liefert Änderungen von allein)
 * und schreibt Änderungen zurück.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            kotlinx.coroutines.flow.combine(
                settingsRepository.darkMode,
                settingsRepository.reminderEnabled,
            ) { mode, reminder -> SettingsUiState(darkMode = mode, reminderEnabled = reminder) }
                .collect { state -> _uiState.value = state }
        }
    }

    /** Setzt den Dark Mode (persistiert im DataStore, Theme reagiert sofort). */
    fun setDarkMode(mode: DarkMode) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setDarkMode(mode)
        }
    }

    /** Tägliche Erinnerung an/aus (plant/deaktiviert den Alarm). */
    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setReminderEnabled(enabled)
        }
    }
}
