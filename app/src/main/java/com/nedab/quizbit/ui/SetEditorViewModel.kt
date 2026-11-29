package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QuestionParser
import com.nedab.quizbit.data.ParsedQuestion
import com.nedab.quizbit.data.QrTransfer
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SetExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Eine question im Editor (max. 3 options, a als correct markiert). */
data class EditorQuestion(
    val text: String = "",
    val options: List<String> = List(3) { "" },
    val correctIndex: Int = 0,
)

/** UiState the Set-Editors (new or edit). */
data class SetEditorUiState(
    val setId: String? = null,
    val name: String = "",
    val questions: List<EditorQuestion> = emptyList(),
    val error: String? = null,
) {
    /**
     * How many QR codes the set would need when shared (real number, computed live from the editor content).
     * > 1 -> hint "too big for 1 QR". Only valid questions count (text + min 2 options).
     */
    val qrCodeCount: Int
        get() {
            val gueltig = questions.mapNotNull { q ->
                val opts = q.options.map { it.trim() }.filter { it.isNotBlank() }
                if (q.text.isBlank() || opts.size < 2) null
                else ParsedQuestion(q.text.trim().take(QuestionParser.MAX_FIELD_CHARS), opts.map { it.trim().take(QuestionParser.MAX_FIELD_CHARS) }.take(3), 0) // erste Option = richtig (User 2026-11-28)
            }
            if (gueltig.isEmpty()) return 0
            return QrTransfer.encode(SetExporter.exportCsvParsed(name.ifBlank { "Set" }, gueltig)).size
        }
}

/** Einmalige events. */
sealed interface SetEditorEvent {
    data class Saved(val setId: String, val setName: String, val count: Int) : SetEditorEvent
    data class Error(val message: String) : SetEditorEvent
}

/**
 * ViewModel for the Set-Editor (direkt am phone erstellen/edit – without PC/CSV).
 * save replaces the questions when editing; level states are kept per identical question text.
 */
@HiltViewModel
class SetEditorViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetEditorUiState())
    val uiState: StateFlow<SetEditorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SetEditorEvent>()
    val events: SharedFlow<SetEditorEvent> = _events.asSharedFlow()

    /** Loads an existing set for editing – or starts empty (new set). */
    fun load(setId: String?) {
        if (setId == null) {
            _uiState.value = SetEditorUiState(setId = null, questions = listOf(EditorQuestion()))
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val loaded = repository.loadSetWithQuestions(setId) ?: return@launch
            val (set, questions) = loaded
            _uiState.value = SetEditorUiState(
                setId = set.id,
                name = set.name,
                questions = questions.map {
                    EditorQuestion(it.text, it.options.toMutableList().let { o -> while (o.size < 3) o.add(""); o.take(3) }, it.correctIndex)
                }.ifEmpty { listOf(EditorQuestion()) },
            )
        }
    }

    fun setName(name: String) { _uiState.value = _uiState.value.copy(name = name) }

    fun addQuestion() {
        _uiState.value = _uiState.value.copy(questions = _uiState.value.questions + EditorQuestion())
    }

    fun removeQuestion(index: Int) {
        _uiState.value = _uiState.value.copy(
            questions = _uiState.value.questions.toMutableList().apply { removeAt(index) },
        )
    }

    fun updateText(index: Int, text: String) = update(index) { it.copy(text = text) }

    fun updateOption(index: Int, optionIndex: Int, value: String) = update(index) {
        it.copy(options = it.options.toMutableList().apply { set(optionIndex, value) })
    }


    private inline fun update(index: Int, block: (EditorQuestion) -> EditorQuestion) {
        _uiState.value = _uiState.value.copy(
            questions = _uiState.value.questions.toMutableList().apply { set(index, block(get(index))) },
        )
    }

    /** Saves the set. Invalid questions (empty text / < 2 options) are discarded with a note. */
    /** Löscht das Set komplett (nur beim Bearbeiten); true = gelöscht. */
    suspend fun deleteWholeSet(): Boolean {
        val id = _uiState.value.setId ?: return false
        repository.deleteSet(id)
        return true
    }

    fun save() {
        val state = _uiState.value
        viewModelScope.launch(ioDispatcher) {
            val parsed = state.questions.mapIndexed { i, q -> i to q }.mapNotNull { (i, q) ->
                val opts = q.options.map { it.trim() }.filter { it.isNotBlank() }
                when {
                    q.text.isBlank() -> null.also { _events.emit(SetEditorEvent.Error("Frage ${i + 1} hat keinen Text – wird übersprungen.")) }
                    opts.size < 2 -> null.also { _events.emit(SetEditorEvent.Error("Frage ${i + 1} braucht mind. 2 Optionen – wird übersprungen.")) }
                    else -> ParsedQuestion(q.text.trim(), opts.take(3), q.correctIndex.coerceIn(0, opts.size - 1))
                }
            }
            if (state.name.isBlank()) {
                _events.emit(SetEditorEvent.Error("Bitte einen Set-Namen eingeben."))
                return@launch
            }
            if (parsed.isEmpty()) {
                _events.emit(SetEditorEvent.Error("Mindestens eine gültige Frage nötig."))
                return@launch
            }
            try {
                val id = repository.saveEditedSet(state.setId, state.name, parsed)
                _events.emit(SetEditorEvent.Saved(id, state.name.trim(), parsed.size))
            } catch (e: Exception) {
                _events.emit(SetEditorEvent.Error(e.message ?: "Speichern fehlgeschlagen"))
            }
        }
    }
}
