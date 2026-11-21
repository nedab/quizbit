package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.data.SetWithCount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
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

/**
 * ViewModel für die Setliste: beobachtet die Room-DB als Flow (reaktiv),
 * alle DB-Zugriffe laufen auf dem injizierten [IoDispatcher].
 */
@HiltViewModel
class SetsViewModel @Inject constructor(
    private val repository: QuizRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SetsUiState>(SetsUiState.Loading)
    val uiState: StateFlow<SetsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Lädt/aktualisiert die Setliste (z. B. nach Import oder Löschen). */
    fun load() {
        viewModelScope.launch(ioDispatcher) {
            _uiState.value = SetsUiState.Loading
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
}
