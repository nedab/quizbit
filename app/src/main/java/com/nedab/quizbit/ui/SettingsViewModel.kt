package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.DarkMode
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState the menu/Settings-Screens (Dark Mode + daily reminder). */
data class SettingsUiState(
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val reminderEnabled: Boolean = false,
)

/**
 * ViewModel for menu/Settings: liest the Dark Mode reactive from dem DataStore
 * (exactly one collector in init – DataStore emits changes by itself)
 * and writes changes back.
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

    /** Setzt the Dark Mode (persistiert im DataStore, Theme reagiert sofort). */
    fun setDarkMode(mode: DarkMode) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setDarkMode(mode)
        }
    }

    /** Daily reminder on/off (schedules/cancels the alarm). */
    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setReminderEnabled(enabled)
        }
    }
}
