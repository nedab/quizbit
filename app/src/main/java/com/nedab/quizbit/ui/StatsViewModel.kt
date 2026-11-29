package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState of the statistics screen: per-day bars + totals + streak. */
data class StatsUiState(
    val bars: List<DayBar> = emptyList(),
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0,
    val avgAnswerMs: Long = 0,
    val streak: Int = 0,
    val guestName: String? = null, // null = globale Stats (alle)
)

/** ViewModel for the stats screen (per-day chart from level_states timestamps). */
@HiltViewModel
class StatsViewModel @Inject constructor(
    private val quizRepository: QuizRepository,
    private val settingsRepository: SettingsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        // global stats + active guest (profiles) – guest stats come from round_scores
        viewModelScope.launch(ioDispatcher) {
            combine(
                settingsRepository.activeProfileId,
                quizRepository.observeProfiles(),
            ) { activeId, profiles -> activeId to profiles.firstOrNull { it.id == activeId }?.name }
                .collect { (activeId, guestName) -> _guest.value = Pair(activeId, guestName) }
        }
        viewModelScope.launch(ioDispatcher) {
            combine(
                quizRepository.observeAnswerTimestamps(),
                quizRepository.observeTotalAnswered(),
                settingsRepository.streak,
                _guest,
            ) { ts, answered, streak, guest -> Quad2(ts, answered, streak, guest) }
                .collect { q ->
                    val ts = q.a; val answered = q.b; val streak = q.c; val (activeId, _) = q.d
                    val guestName = _guest.value.second
                    if (activeId != null) {
                        // per-guest: bars + totals from round_scores
                        val gTs = quizRepository.observeProfileTimestamps(activeId).first()
                        val gStats = quizRepository.observeProfileStats(activeId).first()
                        _uiState.value = StatsUiState(
                            bars = answersPerDay(gTs, days = 14),
                            totalAnswered = gStats.answeredCount,
                            totalCorrect = gStats.correctCount,
                            avgAnswerMs = if (gStats.answeredCount > 0) gStats.totalAnswerTimeMs / gStats.answeredCount else 0,
                            streak = streak,
                            guestName = guestName,
                        )
                    } else {
                        val stats = quizRepository.globalStats()
                        _uiState.value = StatsUiState(
                            bars = answersPerDay(ts, days = 14),
                            totalAnswered = answered,
                            totalCorrect = stats.correctCount,
                            avgAnswerMs = if (stats.answeredCount > 0) stats.totalAnswerTimeMs / stats.answeredCount else 0,
                            streak = streak,
                            guestName = null,
                        )
                    }
                }
        }
    }

    private val _guest = MutableStateFlow<Pair<String?, String?>>(null to null)

    private data class Quad2<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
