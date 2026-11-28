package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.DarkMode
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QuizRepository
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
    val reminderHour: Int = 18,
    val colorScheme: String = "amber",
    val badges: List<BadgeItem> = emptyList(),
)

/**
 * ViewModel for menu/Settings: liest the Dark Mode reactive from dem DataStore
 * (exactly one collector in init – DataStore emits changes by itself)
 * and writes changes back.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val quizRepository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            // settings + badge stats (badges are derived from the stats, nothing stored).
            // kotlinx combine supports max 5 flows per call -> nested combine.
            val settings = kotlinx.coroutines.flow.combine(
                settingsRepository.darkMode,
                settingsRepository.reminderEnabled,
                settingsRepository.reminderHour,
                settingsRepository.streak,
                settingsRepository.colorScheme,
            ) { mode, reminder, hour, streak, color -> SettingsUiState(darkMode = mode, reminderEnabled = reminder, reminderHour = hour, colorScheme = color).let { Triple(it, streak, color) } }
            val badgeStats = kotlinx.coroutines.flow.combine(
                quizRepository.observeSetsWithCounts(),
                quizRepository.observeTotalAnswered(),
                quizRepository.observeMasteredSetCount(),
            ) { sets, answered, mastered -> BadgeStats(setCount = sets.size, totalAnswered = answered, masteredSets = mastered) }
            kotlinx.coroutines.flow.combine(settings, badgeStats) { (s, streak, _), stats ->
                s.copy(badges = computeBadges(stats.copy(streak = streak)))
            }.collect { state -> _uiState.value = state }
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

    /** Sets the primary color palette (persisted in the DataStore, theme reacts instantly). */
    fun setColorScheme(key: String) {
        viewModelScope.launch(ioDispatcher) { settingsRepository.setColorScheme(key) }
    }

    /** Changes the reminder hour (6–22) and reschedules the alarm. */
    fun setReminderHour(hour: Int) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setReminderHour(hour)
        }
    }
}
