package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

/** UiState of the summary screen: streak + earned badges (for the share card). */
data class SummaryUiState(val streak: Int = 0, val earnedBadges: List<BadgeItem> = emptyList())

/** ViewModel for the summary: exposes the learning streak (reactive, from the DataStore). */
@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val quizRepository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    /** Aktueller Zeitstempel (Datum + Uhrzeit) als String – für den Authentizitäts-Beweis beim Teilen. */
    fun nowStamp(): String =
        java.text.SimpleDateFormat("dd.MM.yyyy, HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(System.currentTimeMillis())) + " Uhr"

    init {
        // streak + badge stats combined (badges derived, nothing stored – same as settings screen)
        viewModelScope.launch(ioDispatcher) {
            kotlinx.coroutines.flow.combine(
                settingsRepository.streak,
                quizRepository.observeSetsWithCounts(),
                quizRepository.observeTotalAnswered(),
                quizRepository.observeMasteredSetCount(),
            ) { streak, sets, answered, mastered ->
                SummaryUiState(
                    streak = streak,
                    earnedBadges = computeBadges(
                        BadgeStats(setCount = sets.size, totalAnswered = answered, streak = streak, masteredSets = mastered)
                    ).filter { it.earned },
                )
            }.collect { _uiState.value = it }
        }
    }
}
