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

/** UiState of the level view of a set (level chips + topic chips + questions of the selection). */
data class SetLevelsUiState(
    val setName: String = "",
    val levelCounts: Map<Int, Int> = emptyMap(),
    val selectedLevel: Int = 0,
    val themas: List<String> = emptyList(),
    val selectedThema: String? = null, // null = all topics
    val questions: List<QuestionEntity> = emptyList(),
)

/** Internal combine result for [SetLevelsViewModel] (typed, so the collector stays readable). */
private data class LevelViewData(
    val setName: String,
    val levelCounts: Map<Int, Int>,
    val level: Int,
    val thema: String?,
    val themas: List<String>,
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
    private val selectedThema = MutableStateFlow<String?>(null)

    fun load(id: String, name: String) {
        setId = id
        // level-Verteilung reactive; questions bei jedem Wechsel (Level/Thema) neu laden
        viewModelScope.launch(ioDispatcher) {
            combine(
                repository.observeSetsWithCounts(),
                repository.observeLevelDistribution(id),
                selectedLevel,
                selectedThema,
                repository.observeThemasOfSet(id),
            ) { sets, counts: List<LevelCount>, level: Int, thema: String?, themas: List<String> ->
                LevelViewData(
                    setName = sets.firstOrNull { it.id == id }?.name ?: name,
                    levelCounts = counts.associate { it.level to it.count },
                    level = level,
                    thema = thema,
                    themas = themas,
                )
            }.collect { data ->
                val questions = repository.getQuestionsInLevel(id, data.level, data.thema)
                _uiState.value = SetLevelsUiState(
                    setName = data.setName, levelCounts = data.levelCounts, selectedLevel = data.level,
                    themas = data.themas, selectedThema = data.thema, questions = questions,
                )
            }
        }
    }

    /** level-Chip geklickt → questions dieses Levels load. */
    fun selectLevel(level: Int) { selectedLevel.value = level }

    /** topic-Chip geklickt → questions gefiltert nach Thema (null = alle). */
    fun selectThema(thema: String?) { selectedThema.value = thema }
}
