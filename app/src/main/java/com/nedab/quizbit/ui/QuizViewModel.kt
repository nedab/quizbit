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
import kotlinx.coroutines.flow.map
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
    val onlyDueSaved: Boolean = false, // für saveProgress (Rundenmodus)
    val revealed: Boolean = false,    // self-check: correct answer shown
    val gradedAlmost: Boolean = false, // self-check: last answer was "almost correct"
    val fastCount: Int = 0,            // self-check: count of "almost" answers in this round
) {
    /** Ø answer time the bisherigen Runde in ms (0 when still no answer). */
    val avgAnswerMs: Long get() = if (answeredCount == 0) 0L else answeredTotalMs / answeredCount
}

/** Paused round progress (persisted in DataStore) – resume across days; scoring only on completion. */
data class SavedRound(
    val setId: String,
    val setName: String,
    val onlyDue: Boolean,
    val selfCheck: Boolean,
    val queueIds: List<String>,
    val index: Int,
    val correct: Int,
    val answered: Int,
    val totalMs: Long,
) {
    fun toJson(): String {
        fun esc(v: String) = v.replace("\\", "\\\\").replace("\"", "\\\"")
        val ids = queueIds.joinToString(",") { "\"" + esc(it) + "\"" }
        return """{"setId":"${esc(setId)}","setName":"${esc(setName)}","onlyDue":$onlyDue,"selfCheck":$selfCheck,"queueIds":[$ids],"index":$index,"correct":$correct,"answered":$answered,"totalMs":$totalMs}"""
    }

    companion object {
        fun fromJson(json: String): SavedRound? {
            val m = runCatching { com.nedab.quizbit.data.SimpleJson.parse(json) as? Map<*, *> }.getOrNull() ?: return null
            val ids = (m["queueIds"] as? List<*>)?.mapNotNull { it?.toString() } ?: return null
            return SavedRound(
                setId = m["setId"]?.toString() ?: return null,
                setName = m["setName"]?.toString() ?: "",
                onlyDue = m["onlyDue"] == true,
                selfCheck = m["selfCheck"] == true,
                queueIds = ids,
                index = (m["index"] as? Number)?.toInt() ?: 0,
                correct = (m["correct"] as? Number)?.toInt() ?: 0,
                answered = (m["answered"] as? Number)?.toInt() ?: 0,
                totalMs = (m["totalMs"] as? Number)?.toLong() ?: 0L,
            )
        }
    }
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
    private var currentWrongOnly: Boolean = false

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

    /** Saved (paused) round for [setId] if present – for the resume dialog. */
    fun savedRoundFor(setId: String, onlyDue: Boolean, selfCheck: Boolean) =
        settingsRepository.roundProgress.map { json ->
            json?.let { SavedRound.fromJson(it) }?.takeIf { it.setId == setId && it.onlyDue == onlyDue && it.selfCheck == selfCheck }
        }

    /** Starts a round for [setId]; [resume] restores a paused round (queue+counters) if one was saved for this set. */
    fun startRound(setId: String, onlyDue: Boolean = false, selfCheck: Boolean = false, setName: String = "", resume: Boolean = false, wrongOnly: Boolean = false) {
        currentWrongOnly = wrongOnly
        activeSetId.value = setId
        currentSetName = setName
        viewModelScope.launch(ioDispatcher) {
            val saved = if (resume) settingsRepository.roundProgress.first()?.let { SavedRound.fromJson(it) } else null
            if (saved != null && saved.setId == setId && saved.onlyDue == onlyDue && saved.selfCheck == selfCheck) {
                // resume: queue aus gespeicherten IDs wiederherstellen (Reihenfolge!), Zähler übernehmen
                val byId = repository.getQuestionsByIds(saved.queueIds).associateBy { it.id }
                queue = saved.queueIds.mapNotNull { byId[it] }.map { com.nedab.quizbit.model.Question(id = it.id, text = it.text, options = it.options, correctIndex = it.correctIndex) }
                if (queue.isEmpty()) { startFresh(setId, onlyDue, selfCheck); return@launch }
                questionShownAtMs = clock()
                _uiState.value = QuizUiState(
                    question = queue.getOrNull(saved.index.coerceIn(0, queue.size - 1)),
                    index = saved.index.coerceIn(0, queue.size - 1),
                    total = queue.size,
                    selected = null,
                    correctCount = saved.correct,
                    answeredCount = saved.answered,
                    answeredTotalMs = saved.totalMs,
                    finished = false,
                    levelDistribution = _uiState.value.levelDistribution,
                    selfCheck = selfCheck,
                    onlyDueSaved = onlyDue,
                )
                return@launch
            }
            startFresh(setId, onlyDue, selfCheck)
        }
    }

    private suspend fun startFresh(setId: String, onlyDue: Boolean, selfCheck: Boolean) {
            try {
                // options shuffeln, damit die richtige Antwort nicht immer an derselben Stelle steht
                val size = settingsRepository.roundSize.first()
                queue = repository.startRound(setId, onlyDue, size, wrongOnly = currentWrongOnly).shuffled().map { it.shuffled() } // Fragen-UND Options-Reihenfolge frisch pro Runde (User 2026-11-30)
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
                    onlyDueSaved = onlyDue,
                )
            } catch (e: Exception) {
                _uiState.value = QuizUiState(error = e.message ?: "Fehler beim Laden der Fragen")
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
        saveProgress()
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

    /** Round finished → leaderboard points for the active guest + Fortschritt löschen (Wertung nur bei Abschluss). */
    private fun onRoundFinished() {
        val state = _uiState.value
        if (!state.finished || state.total == 0) return
        viewModelScope.launch(ioDispatcher) {
            repository.recordRoundScore(currentSetName.ifBlank { "Quiz" }, state.correctCount, state.total, state.avgAnswerMs)
            settingsRepository.setRoundProgress(null) // abgeschlossen -> kein gespeicherter Stand mehr
        }
    }

    /** Speichert den Zwischenstand (Pause über Tage möglich; Abbruch beeinflusst keine Wertung). */
    private fun saveProgress() {
        val state = _uiState.value
        if (state.finished || state.total == 0) return
        val saved = SavedRound(
            setId = activeSetId.value ?: return,
            setName = currentSetName,
            onlyDue = state.onlyDueSaved,
            selfCheck = state.selfCheck,
            queueIds = queue.map { it.id },
            index = state.index,
            correct = state.correctCount,
            answered = state.answeredCount,
            totalMs = state.answeredTotalMs,
        )
        viewModelScope.launch(ioDispatcher) { settingsRepository.setRoundProgress(saved.toJson()) }
    }

    /**
     * Abbruch MIT Teilwertung (User 2026-11-29): beantwortetet Fragen werden anteilig gewertet
     * (Richtigkeit + Ø Zeit), Fortschritt wird gelöscht, Runde gilt als beendet.
     */
    fun finishEarly() {
        val state = _uiState.value
        if (state.finished) return
        if (state.answeredCount > 0) {
            viewModelScope.launch(ioDispatcher) {
                repository.recordRoundScore(currentSetName.ifBlank { "Quiz" }, state.correctCount, state.answeredCount, state.avgAnswerMs)
                settingsRepository.setRoundProgress(null)
            }
        } else {
            viewModelScope.launch(ioDispatcher) { settingsRepository.setRoundProgress(null) }
        }
        _uiState.value = state.copy(finished = true, selected = null)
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
        saveProgress()
    }
}
