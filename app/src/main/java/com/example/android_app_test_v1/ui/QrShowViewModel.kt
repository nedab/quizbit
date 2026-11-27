package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.QrTransfer
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.data.SetExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState des QR-Anzeige-Screens: die QR-Chunks eines Sets + Set-Name. */
data class QrShowUiState(
    val setName: String = "",
    val chunks: List<String> = emptyList(),
    val error: String? = null,
)

/**
 * ViewModel für „Set als QR-Code teilen": exportiert das Set als CSV (roundtrip-sicher)
 * und kodiert es via [QrTransfer] in QR-Chunks (1..n – die Anzahl ist die Anzeige „N Codes").
 */
@HiltViewModel
class QrShowViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QrShowUiState())
    val uiState: StateFlow<QrShowUiState> = _uiState.asStateFlow()

    /** Lädt das Set und berechnet die QR-Codes. */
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
