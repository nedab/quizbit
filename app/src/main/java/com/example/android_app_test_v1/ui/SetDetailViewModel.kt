package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.LevelCount
import com.example.android_app_test_v1.data.QuizRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState der Set-Detailseite. */
data class SetDetailUiState(
    val setName: String = "",
    val questionCount: Int = 0,
    val levelCounts: Map<Int, Int> = emptyMap(), // L0..L4 -> Anzahl (nur vorhandene)
    val error: String? = null,
)

/**
 * ViewModel für die Set-Detailseite: Set-Infos + Level-Verteilung (reaktiv aus Room)
 * und die Lösch-Aktionen (ganzes Set oder nur bestimmte L-Bereiche).
 */
@HiltViewModel
class SetDetailViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetDetailUiState())
    val uiState: StateFlow<SetDetailUiState> = _uiState.asStateFlow()

    private var currentSetId: String? = null

    /** Beobachtet Set + Level-Verteilung. */
    fun load(setId: String) {
        currentSetId = setId
        viewModelScope.launch(ioDispatcher) {
            try {
                combine(
                    repository.observeSetsWithCounts(),
                    repository.observeLevelDistribution(setId),
                ) { sets, counts: List<LevelCount> ->
                    val set = sets.firstOrNull { it.id == setId }
                    set to counts.associate { it.level to it.count }
                }.collect { (set, dist) ->
                    _uiState.value = SetDetailUiState(
                        setName = set?.name ?: "",
                        questionCount = set?.questionCount ?: 0,
                        levelCounts = dist,
                    )
                }
            } catch (e: Exception) {
                _uiState.value = SetDetailUiState(error = e.message ?: "Fehler beim Laden")
            }
        }
    }

    /** Löscht das komplette Set (kaskadiert). Ergebnis als Boolean (true = ok). */
    suspend fun deleteWholeSet(): Boolean {
        val id = currentSetId ?: return false
        return try {
            repository.deleteSet(id)
            true
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message ?: "Löschen fehlgeschlagen")
            false
        }
    }

    /** Löscht nur Fragen in den gewählten Leveln (L0..L4). @return Anzahl gelöschter Fragen. */
    suspend fun deleteLevels(levels: List<Int>): Int {
        val id = currentSetId ?: return 0
        return try {
            repository.deleteQuestionsInLevels(id, levels)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message ?: "Löschen fehlgeschlagen")
            0
        }
    }
}
