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
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Sortiermodi der Sets-Übersicht. */
enum class SetsSortMode { NAME, CREATED, LAST_USED }

/** UiState der Sets-Übersicht (alle Sets, sortierbar). */
data class SetsOverviewUiState(
    val sets: List<SetItem> = emptyList(),
    val sortMode: SetsSortMode = SetsSortMode.LAST_USED,
)

/**
 * ViewModel für die Sets-Übersicht (eigene Unterseite, weil der Start voll wird):
 * alle Sets als reaktivem Flow, sortierbar nach Name / Erstellt / Zuletzt genutzt.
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
        /** Reine Sortierlogik (testbar): Name A–Z, Erstellt (neueste zuerst), Zuletzt genutzt (neueste zuerst, nie gespielt zuletzt). */
        fun sortSets(sets: List<SetWithCount>, mode: SetsSortMode): List<SetWithCount> = when (mode) {
            SetsSortMode.NAME -> sets.sortedBy { it.name.lowercase() }
            SetsSortMode.CREATED -> sets.sortedByDescending { it.createdAt }
            SetsSortMode.LAST_USED -> sets.sortedByDescending { it.lastUsedAt }
        }
    }
}
