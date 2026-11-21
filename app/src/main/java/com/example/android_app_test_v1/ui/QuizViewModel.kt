package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.Question
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.LevelCount
import com.example.android_app_test_v1.data.MAX_LEVEL
import com.example.android_app_test_v1.data.QuizRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var queue: List<Question> = emptyList()
    private var setId: String? = null

    /** Startet eine neue Runde für das Set [setId]. */
    fun startRound(setId: String) {
        this.setId = setId
        viewModelScope.launch(ioDispatcher) {
            try {
                queue = repository.startRound(setId)
                val dist = repository.observeLevelDistribution(setId)
                // erste Verteilung einmalig laden:
                val first = mutableMapOf<Int, Int>()
                dist.collect { counts ->
                    first.clear()
                    counts.forEach { first[it.level] = it.count }
                    _uiState.value = _uiState.value.copy(levelDistribution = first.toMap())
                }
                _uiState.value = QuizUiState(
                    question = queue.firstOrNull(),
                    index = 0,
                    total = queue.size,
                    selected = null,
                    correctCount = 0,
                    finished = queue.isEmpty(),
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
