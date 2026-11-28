package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.CollectionEntity
import com.nedab.quizbit.data.CollectionWithCount
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QuizRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** UiState the Sammlungsliste (UDF: genau a StateFlow, sealed). */
sealed interface CollectionsUiState {
    data object Loading : CollectionsUiState
    data class Success(val collections: List<CollectionItemWithCount>) : CollectionsUiState
    data class Error(val message: String) : CollectionsUiState
}

/** Ein Eintrag in the Sammlungsliste. */
data class CollectionItemWithCount(
    val id: String,
    val name: String,
    val setCount: Int,
)

/** Einmalige events – the UI zeigt Snackbars/Dialoge. */
sealed interface CollectionsEvent {
    data class Created(val name: String) : CollectionsEvent
    data class AlreadyExists(val name: String) : CollectionsEvent
    data class Deleted(val name: String) : CollectionsEvent
    data class Error(val message: String) : CollectionsEvent
}

/**
 * ViewModel for the collections-Screen: observes the Room-DB reactive (genau a collector
 * in init) and creates/deletes collections – all on the injected [IoDispatcher].
 */
@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CollectionsUiState>(CollectionsUiState.Loading)
    val uiState: StateFlow<CollectionsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CollectionsEvent>()
    val events: SharedFlow<CollectionsEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            try {
                repository.observeCollectionsWithCounts().collect { list: List<CollectionWithCount> ->
                    _uiState.value = CollectionsUiState.Success(
                        list.map { CollectionItemWithCount(it.id, it.name, it.setCount) }
                    )
                }
            } catch (e: Exception) {
                _uiState.value = CollectionsUiState.Error(e.message ?: "Unbekannter Fehler")
            }
        }
    }

    /** Legt a neue collection an; leerer or doppelter Name → entsprechendes event. */
    fun createCollection(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            viewModelScope.launch { _events.emit(CollectionsEvent.Error("Der Name darf nicht leer sein.")) }
            return
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                if (repository.findCollectionByName(trimmed) != null) {
                    _events.emit(CollectionsEvent.AlreadyExists(trimmed))
                    return@launch
                }
                repository.insertCollection(
                    CollectionEntity(
                        id = UUID.randomUUID().toString(),
                        name = trimmed,
                        createdAt = System.currentTimeMillis(),
                    )
                )
                _events.emit(CollectionsEvent.Created(trimmed))
            } catch (e: Exception) {
                _events.emit(CollectionsEvent.Error(e.message ?: "Anlegen fehlgeschlagen"))
            }
        }
    }

    /** Deletes a collection; assigned sets remain (their collectionId -> null). */
    fun deleteCollection(id: String, name: String) {
        viewModelScope.launch(ioDispatcher) {
            try {
                repository.deleteCollectionCascade(id)
                _events.emit(CollectionsEvent.Deleted(name))
            } catch (e: Exception) {
                _events.emit(CollectionsEvent.Error(e.message ?: "Löschen fehlgeschlagen"))
            }
        }
    }
}
