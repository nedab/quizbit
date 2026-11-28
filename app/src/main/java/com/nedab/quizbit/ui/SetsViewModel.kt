package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.CollectionWithCount
import com.nedab.quizbit.data.ImportOutcome
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SetWithCount
import com.nedab.quizbit.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState of the set list (UDF: genau a StateFlow, sealed). */
sealed interface SetsUiState {
    data object Loading : SetsUiState
    data class Success(
        val sets: List<SetItem>,
        val collections: List<CollectionItem> = emptyList(), // for the filter chips
        val activeFilter: String? = null,                     // null = alle Sets
        val streak: Int = 0,                                  // Lern-Serie (🔥 Tage in Folge)
        val studiedToday: Boolean = false,                    // heute schon gelernt?
        val missingSamples: List<SampleTile> = emptyList(),   // Beispiel-Sets, die noch nicht geladen sind (als Kacheln)
    ) : SetsUiState
    data class Error(val message: String) : SetsUiState
}

/** One entry in the set list/overview. */
data class SetItem(
    val id: String,
    val name: String,
    val questionCount: Int,
    val collectionName: String?,
    val createdAt: Long = 0,
    val lastUsedAt: Long = 0,
)

/** Eine collection als Filter-Chip. */
data class CollectionItem(
    val id: String,
    val name: String,
)

/** Eine Beispiel-Set-tile auf dem Start-Screen. */
data class SampleTile(
    val path: String,
    val dbName: String,
    val labelRes: Int,      // strings.xml (translatable de/en/uk)
    val icon: Int,          // drawable-Ressource
)

/** Einmalige events (import-Ergebnis, delete) – the UI zeigt Dialoge/Snackbars. */
sealed interface SetsEvent {
    data class Imported(val setName: String, val count: Int, val warnings: List<String>) : SetsEvent
    data class Conflict(val existingSetId: String, val setName: String) : SetsEvent
    data class Invalid(val message: String) : SetsEvent
    data class Deleted(val setName: String) : SetsEvent
    data class Error(val message: String) : SetsEvent
}

/**
 * ViewModel for the set list: observes the Room-DB als Flow (reactive, genau a collector
 * in init) and runs import/delete/filter – all on the injected [IoDispatcher].
 */
@HiltViewModel
class SetsViewModel @Inject constructor(
    private val repository: QuizRepository,
    private val settingsRepository: SettingsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SetsUiState>(SetsUiState.Loading)
    val uiState: StateFlow<SetsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SetsEvent>()
    val events: SharedFlow<SetsEvent> = _events.asSharedFlow()

    /** Aktiver Sammlungs-Filter (null = alle Sets). */
    private val collectionFilter = MutableStateFlow<String?>(null)

    init {
        // Collect once: Room emits changes (import/delete/assign) automatically
        // as a new Flow value. Sets, collections, filter + streak are combined.
        viewModelScope.launch(ioDispatcher) {
            try {
                combine(
                    repository.observeSetsWithCounts(),
                    repository.observeCollectionsWithCounts(),
                    collectionFilter,
                    settingsRepository.streak,
                    settingsRepository.studiedToday,
                ) { sets: List<SetWithCount>, collections: List<CollectionWithCount>, filter: String?, streak: Int, studiedToday: Boolean ->
                    // Beispiel-Sets, the still not in the DB sind (als tiles auf dem Start)
                    val loadedNames = sets.map { it.name }.toHashSet()
                    val missingSamples = com.nedab.quizbit.data.SampleSets.ALL_DEF
                        .filter { it.dbName !in loadedNames }
                        .map { SampleTile(it.path, it.dbName, it.labelRes, it.iconRes) }
                    val collectionNames = collections.associate { it.id to it.name }
                    SetsUiState.Success(
                        sets = sets
                            .filter { filter == null || it.collectionId == filter }
                            .map {
                                SetItem(
                                    id = it.id,
                                    name = it.name,
                                    questionCount = it.questionCount,
                                    collectionName = it.collectionId?.let { id -> collectionNames[id] },
                                )
                            },
                        collections = collections.map { CollectionItem(it.id, it.name) },
                        activeFilter = filter,
                        streak = streak,
                        studiedToday = studiedToday,
                        missingSamples = missingSamples,
                    )
                }.collect { state -> _uiState.value = state }
            } catch (e: Exception) {
                _uiState.value = SetsUiState.Error(e.message ?: "Unbekannter Fehler")
            }
        }
    }

    /** Setzt the Sammlungs-Filter the Liste (null = alle Sets show). */
    fun setCollectionFilter(collectionId: String?) {
        collectionFilter.value = collectionId
    }

    /**
     * Imports a file (content was already read by the screen – incl. size check).
     * [legacyBoxes] = alte SharedPreferences-Fortschritte (Migration auf L0..L4).
     */
    fun importText(content: String, fileName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.importText(content, fileName, legacyBoxes) }
    }

    /**
     * import after the preview: [setName] wurde from Nutzer im preview-dialog editiert
     * and overrides the name from the file.
     */
    fun importPreview(content: String, fileName: String, setName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.importText(content, fileName, legacyBoxes, setNameOverride = setName) }
    }

    /** „Ersetzen" im Konflikt-dialog: altes Set delete, file als new Set importieren. */
    fun replaceExisting(existingSetId: String, content: String, fileName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.replaceSet(existingSetId, content, fileName, legacyBoxes) }
    }

    /** "Append" in the conflict dialog: appends new questions to the existing set. */
    fun appendToExisting(existingSetId: String, content: String, fileName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.appendToSet(existingSetId, content, fileName, legacyBoxes) }
    }

    /** Gemeinsamer path for alle import-Ergebnisse → a event pro Ergebnis (no duplicate). */
    private fun launchImport(block: suspend () -> ImportOutcome) {
        viewModelScope.launch(ioDispatcher) {
            try {
                when (val result = block()) {
                    is ImportOutcome.Imported ->
                        _events.emit(SetsEvent.Imported(result.setName, result.questionCount, result.warnings))
                    is ImportOutcome.Conflict ->
                        _events.emit(SetsEvent.Conflict(result.existingSetId, result.setName))
                    is ImportOutcome.Invalid ->
                        _events.emit(SetsEvent.Invalid(result.message))
                }
            } catch (e: Exception) {
                _events.emit(SetsEvent.Error(e.message ?: "Import fehlgeschlagen"))
            }
        }
    }

    /** Deletes a whole set (questions + level states cascade). */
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
