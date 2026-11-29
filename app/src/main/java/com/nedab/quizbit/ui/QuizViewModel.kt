package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.model.Question
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.MAX_LEVEL
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UiState a Quiz-Runde (UDF: genau a StateFlow).
 * [selected] = null, solange still not geantwortet wurde.
 * [answeredCount]/[answeredTotalMs] sammeln the stats the laufenden Runde
 * (Richtigkeit ist [correctCount]/[answeredCount], Ø Zeit = answeredTotalMs/answeredCount).
 */
data class QuizUiState(
    val question: Question? = null,
    val index: Int = 0,
    val total: Int = 0,
    val selected: Int? = null,
    val correctCount: Int = 0,
    val answeredCount: Int = 0,
    val answeredTotalMs: Long = 0,
    val finished: Boolean = false,
    val levelDistribution: Map<Int, Int> = emptyMap(), // L0..L4 -> Anzahl
    val error: String? = null,
    val selfCheck: Boolean = false,   // self-grading mode: options hidden until [revealed]
    val revealed: Boolean = false,    // self-check: correct answer shown
    val gradedAlmost: Boolean = false, // self-check: last answer was "almost correct"
    val fastCount: Int = 0,            // self-check: count of "almost" answers in this round
) {
    /** Ø answer time the bisherigen Runde in ms (0 when still no answer). */
    val avgAnswerMs: Long get() = if (answeredCount == 0) 0L else answeredTotalMs / answeredCount
}

/**
 * ViewModel for the Quiz-Runde: baut the Runde from dem level-system,
 * zeichnet answers auf (level +1 bis L4 bzw. back auf L0) and misst the
 * answer time (Uhr kommt per DI – in Tests a feste Uhr, siehe [QuizModule.provideClock]).
 */
@HiltViewModel
class QuizViewModel @Inject constructor(
    private val repository: QuizRepository,
    private val settingsRepository: SettingsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val clock: () -> Long,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var queue: List<Question> = emptyList()
    private var currentSetName: String = ""

    /** Zeitstempel (ms, monotonic), wann the current question shown wurde – for the answer time. */
    private var questionShownAtMs = 0L

    /** Active set as StateFlow: exactly one collector for the level distribution runs on it. */
    private val activeSetId = MutableStateFlow<String?>(null)

    init {
        // level-Verteilung (L-Chips) reactive verfolgen. collectLatest beendet the alten
        // collector, sobald a new Set active wird – so gibt es never zwei parallele collector.
        viewModelScope.launch(ioDispatcher) {
            activeSetId.filterNotNull().collectLatest { id ->
                repository.observeLevelDistribution(id).collect { counts ->
                    _uiState.update { state ->
                        state.copy(levelDistribution = counts.associate { it.level to it.count })
                    }
                }
            }
        }
    }

    /** Starts a new round for set [setId]; [onlyDue] = only due questions (L0–L1); [selfCheck] = self-grading mode. */
    fun startRound(setId: String, onlyDue: Boolean = false, selfCheck: Boolean = false, setName: String = "") {
        activeSetId.value = setId
        currentSetName = setName
        viewModelScope.launch(ioDispatcher) {
            try {
                // options shuffeln, damit die richtige Antwort nicht immer an derselben Stelle steht
                val size = settingsRepository.roundSize.first()
                queue = repository.startRound(setId, onlyDue, size).map { it.shuffled() }
                questionShownAtMs = clock()
                // levelDistribution behalten wir from dem laufenden collector (Chips sollen not flackern)
                _uiState.value = QuizUiState(
                    question = queue.firstOrNull(),
                    index = 0,
                    total = queue.size,
                    selected = null,
                    correctCount = 0,
                    answeredCount = 0,
                    answeredTotalMs = 0,
                    finished = queue.isEmpty(),
                    levelDistribution = _uiState.value.levelDistribution,
                    selfCheck = selfCheck,
                )
            } catch (e: Exception) {
                _uiState.value = QuizUiState(error = e.message ?: "Fehler beim Laden der Fragen")
            }
        }
    }

    /** answer [index] auf the current question aufzeichnen – inkl. answer time in ms. */
    fun answer(index: Int) {
        val state = _uiState.value
        if (state.selected != null || state.question == null) return
        val correct = index == state.question.correctIndex
        val durationMs = (clock() - questionShownAtMs).coerceAtLeast(0L)
        viewModelScope.launch(ioDispatcher) {
            repository.recordAnswer(state.question.id, correct, durationMs)
        }
        _uiState.value = state.copy(
            selected = index,
            correctCount = state.correctCount + if (correct) 1 else 0,
            answeredCount = state.answeredCount + 1,
            answeredTotalMs = state.answeredTotalMs + durationMs,
        )
    }

    /** Self-check: reveal the correct answer (options stay hidden, user grades themselves). */
    fun reveal() {
        _uiState.update { it.copy(revealed = true) }
    }

    /**
     * Self-check grading: [almost] = "almost correct" (counts as correct for the level,
     * but is counted separately in [QuizUiState.fastCount]). [correct] = fully correct.
     * Wrong -> back to L0, as usual.
     */
    fun gradeSelf(correct: Boolean, almost: Boolean = false) {
        val state = _uiState.value
        if (state.question == null || !state.revealed || state.selected != null) return
        val effectiveCorrect = correct || almost
        val durationMs = (clock() - questionShownAtMs).coerceAtLeast(0L)
        viewModelScope.launch(ioDispatcher) {
            repository.recordAnswer(state.question.id, effectiveCorrect, durationMs)
        }
        _uiState.value = state.copy(
            selected = state.question.correctIndex, // show which option was correct
            gradedAlmost = almost && !correct,
            correctCount = state.correctCount + if (effectiveCorrect) 1 else 0,
            fastCount = state.fastCount + if (almost && !correct) 1 else 0,
            answeredCount = state.answeredCount + 1,
            answeredTotalMs = state.answeredTotalMs + durationMs,
        )
    }

    /** Round finished → save as leaderboard points for the active guest (local only). */
    private fun onRoundFinished() {
        val state = _uiState.value
        if (!state.finished || state.total == 0) return
        viewModelScope.launch(ioDispatcher) {
            repository.recordRoundScore(currentSetName.ifBlank { "Quiz" }, state.correctCount, state.total, state.avgAnswerMs)
        }
    }

    /** Next question – or round finished. */
    fun next() {
        val state = _uiState.value
        if (state.selected == null || state.finished) return // idempotent: Doppel-Tap nach "Zur Auswertung" schadet nicht
        val nextIndex = state.index + 1
        questionShownAtMs = clock() // the next question is shown now
        _uiState.value = if (nextIndex < queue.size) {
            state.copy(question = queue[nextIndex], index = nextIndex, selected = null, revealed = false, gradedAlmost = false)
        } else {
            onRoundFinished()
            state.copy(finished = true, selected = null)
        }
    }
}
