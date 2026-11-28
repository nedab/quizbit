package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QrTransfer
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SetExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState the QR-Anzeige-Screens: the QR-chunks eines Sets + set name. */
data class QrShowUiState(
    val setName: String = "",
    val chunks: List<String> = emptyList(),
    val error: String? = null,
)

/**
 * ViewModel for „Set als QR-code share": exportiert the Set als CSV (roundtrip-safe)
 * and kodiert es via [QrTransfer] in QR-chunks (1..n – the count ist the Anzeige „N codes").
 */
@HiltViewModel
class QrShowViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QrShowUiState())
    val uiState: StateFlow<QrShowUiState> = _uiState.asStateFlow()

    /** Loads the set and computes the QR codes. */
    fun load(setId: String) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val loaded = repository.loadSetWithQuestions(setId)
                if (loaded == null) {
                    _uiState.value = QrShowUiState(error = "Set nicht gefunden")
                    return@launch
                }
                val (set, questions) = loaded
                val text = SetExporter.exportCsv(set.name, questions)
                _uiState.value = QrShowUiState(
                    setName = set.name,
                    chunks = QrTransfer.encode(text),
                )
            } catch (e: Exception) {
                _uiState.value = QrShowUiState(error = e.message ?: "Fehler beim Laden")
            }
        }
    }
}
