package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.ImportOutcome
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.data.SetWithCount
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

/** UiState der Setliste (UDF: genau ein StateFlow, sealed). */
sealed interface SetsUiState {
    data object Loading : SetsUiState
    data class Success(val sets: List<SetItem>) : SetsUiState
    data class Error(val message: String) : SetsUiState
}

/** Ein Eintrag in der Setliste. */
data class SetItem(
    val id: String,
    val name: String,
    val questionCount: Int,
    val collectionName: String?,
)

/** Einmalige Events (Import-Ergebnis, Löschen) – die UI zeigt Dialoge/Snackbars. */
sealed interface SetsEvent {
    data class Imported(val setName: String, val count: Int, val warnings: List<String>) : SetsEvent
    data class Conflict(val setName: String) : SetsEvent
    data class Invalid(val message: String) : SetsEvent
    data class Deleted(val setName: String) : SetsEvent
    data class Error(val message: String) : SetsEvent
}

/**
 * ViewModel für die Setliste: beobachtet die Room-DB als Flow (reaktiv) und
 * führt Import/Löschen aus – alles auf dem injizierten [IoDispatcher].
 */
@HiltViewModel
class SetsViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SetsUiState>(SetsUiState.Loading)
    val uiState: StateFlow<SetsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SetsEvent>()
    val events: SharedFlow<SetsEvent> = _events.asSharedFlow()

    init {
        // Einmalig sammeln: Room liefert Änderungen (Import/Löschen) automatisch als
        // neuen Flow-Wert. Ein erneutes load() würde einen zweiten Collector starten.
        viewModelScope.launch(ioDispatcher) {
            try {
                repository.observeSetsWithCounts().collect { sets: List<SetWithCount> ->
                    _uiState.value = SetsUiState.Success(
                        sets.map { SetItem(it.id, it.name, it.questionCount, it.collectionId) }
                    )
                }
            } catch (e: Exception) {
                _uiState.value = SetsUiState.Error(e.message ?: "Unbekannter Fehler")
            }
        }
    }

    /**
     * Importiert eine Datei (Inhalt wurde bereits vom Screen gelesen – inkl. Größencheck).
     * [legacyBoxes] = alte SharedPreferences-Fortschritte (Migration auf L0..L4).
     */
    fun importText(content: String, fileName: String, legacyBoxes: Map<String, Int>) {
        viewModelScope.launch(ioDispatcher) {
            try {
                when (val result = repository.importText(content, fileName, legacyBoxes)) {
                    is ImportOutcome.Imported ->
                        _events.emit(SetsEvent.Imported(result.setName, result.questionCount, result.warnings))
                    is ImportOutcome.Conflict ->
                        _events.emit(SetsEvent.Conflict(result.setName))
                    is ImportOutcome.Invalid ->
                        _events.emit(SetsEvent.Invalid(result.message))
                }
            } catch (e: Exception) {
                _events.emit(SetsEvent.Error(e.message ?: "Import fehlgeschlagen"))
            }
        }
    }

    /** Löscht ein komplettes Set (kaskadiert Fragen + Level-Stände). */
    fun deleteSet(setId: String, setName: String) {
        viewModelScope.launch(ioDispatcher) {
            try {
                repository.deleteSet(setId)
                _events.emit(SetsEvent.Deleted(setName))
            } catch (e: Exception) {
                _events.emit(SetsEvent.Error(e.message ?: "Löschen fehlgeschlagen"))
            }
        }
    }
}
