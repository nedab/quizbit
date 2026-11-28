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

/** UiState der Setliste (UDF: genau ein StateFlow, sealed). */
sealed interface SetsUiState {
    data object Loading : SetsUiState
    data class Success(
        val sets: List<SetItem>,
        val collections: List<CollectionItem> = emptyList(), // für die Filter-Chips
        val activeFilter: String? = null,                     // null = alle Sets
        val streak: Int = 0,                                  // Lern-Serie (🔥 Tage in Folge)
        val studiedToday: Boolean = false,                    // heute schon gelernt?
        val missingSamples: List<SampleTile> = emptyList(),   // Beispiel-Sets, die noch nicht geladen sind (als Kacheln)
    ) : SetsUiState
    data class Error(val message: String) : SetsUiState
}

/** Ein Eintrag in der Setliste/Übersicht. */
data class SetItem(
    val id: String,
    val name: String,
    val questionCount: Int,
    val collectionName: String?,
    val createdAt: Long = 0,
    val lastUsedAt: Long = 0,
)

/** Eine Sammlung als Filter-Chip. */
data class CollectionItem(
    val id: String,
    val name: String,
)

/** Eine Beispiel-Set-Kachel auf dem Start-Screen. */
data class SampleTile(
    val path: String,
    val dbName: String,
    val labelRes: Int,      // strings.xml (übersetzbar de/en/uk)
    val icon: Int,          // drawable-Ressource
)

/** Einmalige Events (Import-Ergebnis, Löschen) – die UI zeigt Dialoge/Snackbars. */
sealed interface SetsEvent {
    data class Imported(val setName: String, val count: Int, val warnings: List<String>) : SetsEvent
    data class Conflict(val existingSetId: String, val setName: String) : SetsEvent
    data class Invalid(val message: String) : SetsEvent
    data class Deleted(val setName: String) : SetsEvent
    data class Error(val message: String) : SetsEvent
}

/**
 * ViewModel für die Setliste: beobachtet die Room-DB als Flow (reaktiv, genau ein Collector
 * in init) und führt Import/Löschen/Filter aus – alles auf dem injizierten [IoDispatcher].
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
        // Einmalig sammeln: Room liefert Änderungen (Import/Löschen/Zuordnen) automatisch
        // als neuen Flow-Wert. Sets, Sammlungen, Filter + Streak werden zusammengeführt.
        viewModelScope.launch(ioDispatcher) {
            try {
                combine(
                    repository.observeSetsWithCounts(),
                    repository.observeCollectionsWithCounts(),
                    collectionFilter,
                    settingsRepository.streak,
                    settingsRepository.studiedToday,
                ) { sets: List<SetWithCount>, collections: List<CollectionWithCount>, filter: String?, streak: Int, studiedToday: Boolean ->
                    // Beispiel-Sets, die noch nicht in der DB sind (als Kacheln auf dem Start)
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

    /** Setzt den Sammlungs-Filter der Liste (null = alle Sets anzeigen). */
    fun setCollectionFilter(collectionId: String?) {
        collectionFilter.value = collectionId
    }

    /**
     * Importiert eine Datei (Inhalt wurde bereits vom Screen gelesen – inkl. Größencheck).
     * [legacyBoxes] = alte SharedPreferences-Fortschritte (Migration auf L0..L4).
     */
    fun importText(content: String, fileName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.importText(content, fileName, legacyBoxes) }
    }

    /**
     * Import nach der Vorschau: [setName] wurde vom Nutzer im Vorschau-Dialog editiert
     * und überschreibt den Namen aus der Datei.
     */
    fun importPreview(content: String, fileName: String, setName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.importText(content, fileName, legacyBoxes, setNameOverride = setName) }
    }

    /** „Ersetzen" im Konflikt-Dialog: altes Set löschen, Datei als neues Set importieren. */
    fun replaceExisting(existingSetId: String, content: String, fileName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.replaceSet(existingSetId, content, fileName, legacyBoxes) }
    }

    /** „Ergänzen" im Konflikt-Dialog: neue Fragen an das vorhandene Set anhängen. */
    fun appendToExisting(existingSetId: String, content: String, fileName: String, legacyBoxes: Map<String, Int>) {
        launchImport { repository.appendToSet(existingSetId, content, fileName, legacyBoxes) }
    }

    /** Gemeinsamer Pfad für alle Import-Ergebnisse → ein Event pro Ergebnis (kein Duplikat). */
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
