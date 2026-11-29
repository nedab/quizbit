package com.nedab.quizbit.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.CollectionWithCount
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.LevelCount
import com.nedab.quizbit.data.MAX_LEVEL
import com.nedab.quizbit.data.QrTransfer
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SetExporter
import com.nedab.quizbit.data.SetStats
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

/** UiState the Set-Detailseite. */
data class SetDetailUiState(
    val setName: String = "",
    val questionCount: Int = 0,
    val levelCounts: Map<Int, Int> = emptyMap(),  // L0..L4 -> Anzahl (nur vorhandene)
    val collections: List<CollectionItem> = emptyList(), // for the assign-collection dialog
    val currentCollectionId: String? = null,      // aktuell zugeordnete Sammlung
    val stats: SetStats? = null,                  // Statistik-Card (Quote + Ø Antwortzeit)
    val qrCodeCount: Int = 0,                     // „als QR teilbar: N Code(s)“
    val allMastered: Boolean = false,
    val wrongCount: Int = 0,             // falsch beantwortete Fragen (für „Fehler wiederholen“)             // all questions at L4 -> set no longer counts toward the streak
    val error: String? = null,
)

/**
 * ViewModel for the Set-Detailseite: Set-Infos + level-Verteilung + collections (reactive from Room)
 * and the Aktionen delete (whole Set or nur bestimmte L-Bereiche) + collection assign.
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

    /** Beobachtet Set + level-Verteilung + collections (a collector, combine). */
    fun load(setId: String) {
        currentSetId = setId
        // additionally: compute the QR-code count for sharing (CSV export -> QrTransfer.encode)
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
                    repository.observeWrongCount(setId),
                ) { sets, counts: List<LevelCount>, collections: List<CollectionWithCount>, stats: SetStats, wrong: Int ->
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
                        // alle questions auf L4 -> Set ist „fertig" and farmt keinen streak mehr
                        allMastered = questionCount > 0 && (dist[MAX_LEVEL] ?: 0) >= questionCount,
                        wrongCount = wrong,
                    )
                }.collect { state -> _uiState.value = state }
            } catch (e: Exception) {
                _uiState.value = SetDetailUiState(error = e.message ?: "Fehler beim Laden")
            }
        }
    }

    /** Ordnet the Set a collection zu (null = no collection). */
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

    /** Deletes the whole set (cascades). Result as Boolean (true = ok). */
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
     * Exportiert the current Set als file unter `cacheDir/export/` (for the ShareSheet/FileProvider).
     * format siehe [SetExporter.format]. Liefert null, when no Set loaded ist.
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

    /** Deletes only questions in the chosen levels (L0..L4). @return number of deleted questions. */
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
