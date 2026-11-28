package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.ParsedQuestion
import com.example.android_app_test_v1.data.QrTransfer
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.data.SetExporter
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

/** Eine Frage im Editor (max. 3 Optionen, eine als richtig markiert). */
data class EditorQuestion(
    val text: String = "",
    val options: List<String> = List(3) { "" },
    val correctIndex: Int = 0,
)

/** UiState des Set-Editors (neu oder bearbeiten). */
data class SetEditorUiState(
    val setId: String? = null,
    val name: String = "",
    val questions: List<EditorQuestion> = emptyList(),
    val error: String? = null,
) {
    /**
     * Wie viele QR-Codes das Set beim Teilen bräuchte (reelle Zahl, live berechnet aus dem Editor-Inhalt).
     * > 1 → Hinweis „zu groß für 1 QR". Nur gültige Fragen zählen (Text + mind. 2 Optionen).
     */
    val qrCodeCount: Int
        get() {
            val gueltig = questions.mapNotNull { q ->
                val opts = q.options.map { it.trim() }.filter { it.isNotBlank() }
                if (q.text.isBlank() || opts.size < 2) null
                else ParsedQuestion(q.text.trim(), opts.take(3), q.correctIndex.coerceIn(0, opts.size - 1))
            }
            if (gueltig.isEmpty()) return 0
            return QrTransfer.encode(SetExporter.exportCsv(name.ifBlank { "Set" }, gueltig)).size
        }
}

/** Einmalige Events. */
sealed interface SetEditorEvent {
    data class Saved(val setId: String, val setName: String, val count: Int) : SetEditorEvent
    data class Error(val message: String) : SetEditorEvent
}

/**
 * ViewModel für den Set-Editor (direkt am Handy erstellen/bearbeiten – ohne PC/CSV).
 * Speichern ersetzt beim Bearbeiten die Fragen; Level-Stände bleiben pro gleichem Fragetext erhalten.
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

    /** Lädt ein bestehendes Set zum Bearbeiten – oder startet leer (neues Set). */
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

    fun setCorrect(index: Int, optionIndex: Int) = update(index) { it.copy(correctIndex = optionIndex) }

    private inline fun update(index: Int, block: (EditorQuestion) -> EditorQuestion) {
        _uiState.value = _uiState.value.copy(
            questions = _uiState.value.questions.toMutableList().apply { set(index, block(get(index))) },
        )
    }

    /** Speichert das Set. Ungültige Fragen (leerer Text / < 2 Optionen) werden mit Hinweis verworfen. */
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
