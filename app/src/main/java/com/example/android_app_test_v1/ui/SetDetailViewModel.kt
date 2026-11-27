package com.example.android_app_test_v1.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android_app_test_v1.data.CollectionWithCount
import com.example.android_app_test_v1.data.IoDispatcher
import com.example.android_app_test_v1.data.LevelCount
import com.example.android_app_test_v1.data.MAX_LEVEL
import com.example.android_app_test_v1.data.QrTransfer
import com.example.android_app_test_v1.data.QuizRepository
import com.example.android_app_test_v1.data.SetExporter
import com.example.android_app_test_v1.data.SetStats
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/** UiState der Set-Detailseite. */
data class SetDetailUiState(
    val setName: String = "",
    val questionCount: Int = 0,
    val levelCounts: Map<Int, Int> = emptyMap(),  // L0..L4 -> Anzahl (nur vorhandene)
    val collections: List<CollectionItem> = emptyList(), // für den Zuordnen-Dialog
    val currentCollectionId: String? = null,      // aktuell zugeordnete Sammlung
    val stats: SetStats? = null,                  // Statistik-Card (Quote + Ø Antwortzeit)
    val qrCodeCount: Int = 0,                     // „als QR teilbar: N Code(s)“
    val allMastered: Boolean = false,             // alle Fragen auf L4 -> Set zählt nicht mehr zum Streak
    val error: String? = null,
)

/**
 * ViewModel für die Set-Detailseite: Set-Infos + Level-Verteilung + Sammlungen (reaktiv aus Room)
 * und die Aktionen Löschen (ganzes Set oder nur bestimmte L-Bereiche) + Sammlung zuordnen.
 */
@HiltViewModel
class SetDetailViewModel @Inject constructor(
    private val repository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetDetailUiState())
    val uiState: StateFlow<SetDetailUiState> = _uiState.asStateFlow()

    private var currentSetId: String? = null

    /** Beobachtet Set + Level-Verteilung + Sammlungen (ein Collector, combine). */
    fun load(setId: String) {
        currentSetId = setId
        // zusätzlich: QR-Code-Anzahl fürs Teilen berechnen (CSV-Export → QrTransfer.encode)
        viewModelScope.launch(ioDispatcher) {
            val loaded = repository.loadSetWithQuestions(setId)
            val count = loaded?.let { (set, qs) ->
                QrTransfer.encode(SetExporter.exportCsv(set.name, qs)).size
            } ?: 0
            _uiState.value = _uiState.value.copy(qrCodeCount = count)
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                combine(
                    repository.observeSetsWithCounts(),
                    repository.observeLevelDistribution(setId),
                    repository.observeCollectionsWithCounts(),
                    repository.observeSetStats(setId),
                ) { sets, counts: List<LevelCount>, collections: List<CollectionWithCount>, stats: SetStats ->
                    val set = sets.firstOrNull { it.id == setId }
                    val questionCount = set?.questionCount ?: 0
                    val dist = counts.associate { it.level to it.count }
                    SetDetailUiState(
                        setName = set?.name ?: "",
                        questionCount = questionCount,
                        levelCounts = dist,
                        collections = collections.map { CollectionItem(it.id, it.name) },
                        currentCollectionId = set?.collectionId,
                        stats = stats,
                        // alle Fragen auf L4 -> Set ist „fertig" und farmt keinen Streak mehr
                        allMastered = questionCount > 0 && (dist[MAX_LEVEL] ?: 0) >= questionCount,
                    )
                }.collect { state -> _uiState.value = state }
            } catch (e: Exception) {
                _uiState.value = SetDetailUiState(error = e.message ?: "Fehler beim Laden")
            }
        }
    }

    /** Ordnet das Set einer Sammlung zu (null = keine Sammlung). */
    suspend fun assignCollection(collectionId: String?): Boolean {
        val id = currentSetId ?: return false
        return try {
            repository.assignToCollection(id, collectionId)
            true
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message ?: "Zuordnen fehlgeschlagen")
            false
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

    /**
     * Exportiert das aktuelle Set als Datei unter `cacheDir/export/` (für den ShareSheet/FileProvider).
     * Format siehe [SetExporter.Format]. Liefert null, wenn kein Set geladen ist.
     */
    suspend fun exportSet(format: SetExporter.Format): File? {
        val id = currentSetId ?: return null
        val loaded = repository.loadSetWithQuestions(id) ?: return null
        val (set, questions) = loaded
        val text = SetExporter.export(set.name, questions, format)
        val dir = File(appContext.cacheDir, "export").apply { mkdirs() }
        val safeName = set.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "set" }
        val ext = if (format == SetExporter.Format.CSV) "csv" else "md"
        return File(dir, "$safeName.$ext").apply { writeText(text) }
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
