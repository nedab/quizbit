package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.model.Question
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.MAX_LEVEL
import com.example.android_app_test_v1.data.QuizRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UiState einer Quiz-Runde (UDF: genau ein StateFlow).
 * [selected] = null, solange noch nicht geantwortet wurde.
 */
data class QuizUiState(
    val question: Question? = null,
    val index: Int = 0,
    val total: Int = 0,
    val selected: Int? = null,
    val correctCount: Int = 0,
    val finished: Boolean = false,
    val levelDistribution: Map<Int, Int> = emptyMap(), // L0..L4 -> Anzahl
    val error: String? = null,
)

/**
 * ViewModel für die Quiz-Runde: baut die Runde aus dem Level-System,
 * zeichnet Antworten auf (Level +1 bis L4 bzw. zurück auf L0).
 */
@HiltViewModel
class QuizViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var queue: List<Question> = emptyList()

    /** Aktives Set als StateFlow: darüber läuft genau ein Collector für die Level-Verteilung. */
    private val activeSetId = MutableStateFlow<String?>(null)

    init {
        // Level-Verteilung (L-Chips) reaktiv verfolgen. collectLatest beendet den alten
        // Collector, sobald ein neues Set aktiv wird – so gibt es nie zwei parallele Collector.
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

    /** Startet eine neue Runde für das Set [setId]. */
    fun startRound(setId: String) {
        activeSetId.value = setId
        viewModelScope.launch(ioDispatcher) {
            try {
                queue = repository.startRound(setId)
                // levelDistribution behalten wir aus dem laufenden Collector (Chips sollen nicht flackern)
                _uiState.value = QuizUiState(
                    question = queue.firstOrNull(),
                    index = 0,
                    total = queue.size,
                    selected = null,
                    correctCount = 0,
                    finished = queue.isEmpty(),
                    levelDistribution = _uiState.value.levelDistribution,
                )
            } catch (e: Exception) {
                _uiState.value = QuizUiState(error = e.message ?: "Fehler beim Laden der Fragen")
            }
        }
    }

    /** Antwort [index] auf die aktuelle Frage aufzeichnen. */
    fun answer(index: Int) {
        val state = _uiState.value
        if (state.selected != null || state.question == null) return
        val correct = index == state.question.correctIndex
        viewModelScope.launch(ioDispatcher) {
            repository.recordAnswer(state.question.id, correct)
        }
        _uiState.value = state.copy(
            selected = index,
            correctCount = state.correctCount + if (correct) 1 else 0,
        )
    }

    /** Nächste Frage – oder Runde beendet. */
    fun next() {
        val state = _uiState.value
        if (state.selected == null) return
        val nextIndex = state.index + 1
        _uiState.value = if (nextIndex < queue.size) {
            state.copy(question = queue[nextIndex], index = nextIndex, selected = null)
        } else {
            state.copy(finished = true, selected = null)
        }
    }
}
