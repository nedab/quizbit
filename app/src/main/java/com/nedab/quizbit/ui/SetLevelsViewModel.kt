package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.LevelCount
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.QuestionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState of the level view of a set (level chips + questions of the selected level). */
data class SetLevelsUiState(
    val setName: String = "",
    val levelCounts: Map<Int, Int> = emptyMap(),
    val selectedLevel: Int = 0,
    val questions: List<QuestionEntity> = emptyList(),
)

/** ViewModel for the level-Ansicht: level-Verteilung (reactive) + questions the angeklickten Levels (L0..L4). */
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
        // level-Verteilung reactive; questions the Levels bei jedem Wechsel new load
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

    /** level-Chip geklickt → questions dieses Levels load. */
    fun selectLevel(level: Int) { selectedLevel.value = level }
}
