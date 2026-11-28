package com.example.android_app_test_v1.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.LevelCount
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.data.QuestionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState der Level-Ansicht eines Sets (Level-Chips + Fragen des gewählten Levels). */
data class SetLevelsUiState(
    val setName: String = "",
    val levelCounts: Map<Int, Int> = emptyMap(),
    val selectedLevel: Int = 0,
    val questions: List<QuestionEntity> = emptyList(),
)

/** ViewModel für die Level-Ansicht: Level-Verteilung (reaktiv) + Fragen des angeklickten Levels (L0..L4). */
@HiltViewModel
class SetLevelsViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetLevelsUiState())
    val uiState: StateFlow<SetLevelsUiState> = _uiState.asStateFlow()

    private var setId: String? = null
    private val selectedLevel = MutableStateFlow(0)

    fun load(id: String, name: String) {
        setId = id
        // Level-Verteilung reaktiv; Fragen des Levels bei jedem Wechsel neu laden
        viewModelScope.launch(ioDispatcher) {
            combine(
                repository.observeSetsWithCounts(),
                repository.observeLevelDistribution(id),
                selectedLevel,
            ) { sets, counts: List<LevelCount>, level: Int ->
                Triple(
                    sets.firstOrNull { it.id == id }?.name ?: name,
                    counts.associate { it.level to it.count },
                    level,
                )
            }.collect { (n, dist, level) ->
                val questions = repository.getQuestionsInLevel(id, level)
                _uiState.value = SetLevelsUiState(setName = n, levelCounts = dist, selectedLevel = level, questions = questions)
            }
        }
    }

    /** Level-Chip geklickt → Fragen dieses Levels laden. */
    fun selectLevel(level: Int) { selectedLevel.value = level }
}
