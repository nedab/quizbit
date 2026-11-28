package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SetWithCount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Sortiermodi the Sets-overview. */
enum class SetsSortMode { NAME, CREATED, LAST_USED }

/** UiState the Sets-overview (alle Sets, sortable). */
data class SetsOverviewUiState(
    val sets: List<SetItem> = emptyList(),
    val sortMode: SetsSortMode = SetsSortMode.LAST_USED,
)

/**
 * ViewModel for the Sets-overview (eigene subpage, because the Start voll wird):
 * alle Sets als reaktivem Flow, sortable after Name / Erstellt / Zuletzt used.
 */
@HiltViewModel
class SetsOverviewViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetsOverviewUiState())
    val uiState: StateFlow<SetsOverviewUiState> = _uiState.asStateFlow()

    private val allSets = MutableStateFlow<List<SetWithCount>>(emptyList())
    private val sortMode = MutableStateFlow(SetsSortMode.LAST_USED)

    init {
        viewModelScope.launch(ioDispatcher) {
            repository.observeSetsWithCounts().collect { allSets.value = it }
        }
        viewModelScope.launch(ioDispatcher) {
            kotlinx.coroutines.flow.combine(allSets, sortMode) { sets, mode ->
                SetsOverviewUiState(sets = sortSets(sets, mode).map {
                    SetItem(it.id, it.name, it.questionCount, it.collectionId, it.createdAt, it.lastUsedAt)
                }, sortMode = mode)
            }.collect { _uiState.value = it }
        }
    }

    fun setSortMode(mode: SetsSortMode) { sortMode.value = mode }

    companion object {
        /** Reine Sortierlogik (testbar): Name A–Z, Erstellt (newest zuerst), Zuletzt used (newest zuerst, never played zuletzt). */
        fun sortSets(sets: List<SetWithCount>, mode: SetsSortMode): List<SetWithCount> = when (mode) {
            SetsSortMode.NAME -> sets.sortedBy { it.name.lowercase() }
            SetsSortMode.CREATED -> sets.sortedByDescending { it.createdAt }
            SetsSortMode.LAST_USED -> sets.sortedByDescending { it.lastUsedAt }
        }
    }
}
