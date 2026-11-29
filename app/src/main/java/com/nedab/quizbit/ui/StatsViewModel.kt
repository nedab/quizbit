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
/** One chart line: label + per-day counts. */
data class StatsSeries(val label: String, val colorIndex: Int, val counts: List<Int>)

data class StatsUiState(
    val series: List<StatsSeries> = emptyList(), // global + one per guest
    val dayLabels: List<String> = emptyList(),
    val yMax: Int = 1,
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
        // global + per-guest series (round_scores per profile) – one line per guest, own color
        viewModelScope.launch(ioDispatcher) {
            combine(
                quizRepository.observeAnswerTimestamps(),          // global
                quizRepository.observeProfiles(),
                settingsRepository.activeProfileId,
                settingsRepository.streak,
            ) { ts, profiles, activeId, streak -> Quad3(ts, profiles, activeId, streak) }
                .collect { q ->
                    val globalBars = answersPerDay(q.a, days = 14)
                    val series = mutableListOf(
                        StatsSeries(
                            label = "Alle",
                            colorIndex = 0,
                            counts = globalBars.map { it.count },
                        )
                    )
                    q.b.forEachIndexed { i, p ->
                        val pts = quizRepository.observeProfileTimestamps(p.id).first()
                        series.add(
                            StatsSeries(
                                label = p.name + (if (p.id == q.c) " (aktiv)" else ""),
                                colorIndex = i + 1,
                                counts = answersPerDay(pts, days = 14).map { it.count },
                            )
                        )
                    }
                    val stats = if (q.c != null) quizRepository.observeProfileStats(q.c).first() else quizRepository.globalStats()
                    _uiState.value = StatsUiState(
                        series = series,
                        dayLabels = globalBars.map { it.label },
                        yMax = (series.flatMap { it.counts }.maxOrNull() ?: 1).coerceAtLeast(1),
                        totalAnswered = stats.answeredCount,
                        totalCorrect = stats.correctCount,
                        avgAnswerMs = if (stats.answeredCount > 0) stats.totalAnswerTimeMs / stats.answeredCount else 0,
                        streak = q.d,
                        guestName = q.b.firstOrNull { it.id == q.c }?.name,
                    )
                }
        }
    }

    private data class Quad3<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
    private val _guest = MutableStateFlow<Pair<String?, String?>>(null to null)

    private data class Quad2<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
