package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.ImportOutcome
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.RemoteSets
import com.nedab.quizbit.data.RemoteSets.RemoteSet
import com.nedab.quizbit.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A source of online sets: our community repo or a custom GitHub raw base URL. */
data class Source(val name: String, val baseUrl: String, val custom: Boolean)

/** UiState of the "More questions …" screen: sources → categories → sets navigation. */
data class MoreQuestionsUiState(
    val sources: List<Source> = emptyList(),
    val selectedSource: Source? = null,
    val sets: List<RemoteSet> = emptyList(),   // sets of the selected source
    val selectedCategory: String? = null,
    val selectedLang: String? = null, // Sprachwahl oben (Oberkategorie Sprache, User 2026-11-29)
    val loading: Boolean = false,
    val indexStand: String? = null, // "lastModified|fetchedAtMs" of the current source
    val downloadProgress: String? = null,   // "3/8" while an ordered category download runs
    val downloadDone: String? = null,
    val error: String? = null,
    val message: String? = null,                // snackbar message (import result)
)

/**
 * ViewModel for the "Mehr Fragen …" screen: lists sources (community repo + custom),
 * loads a source's index, groups sets by category, downloads + imports a set.
 */
@HiltViewModel
class MoreQuestionsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val quizRepository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MoreQuestionsUiState())
    val uiState: StateFlow<MoreQuestionsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.customSources.collect { customs ->
                _uiState.update {
                    it.copy(sources = listOf(
                        Source("QuizBit Community (GitHub)", RemoteSets.RAW_BASE, custom = false),
                    ) + customs.map { url -> Source(url.removePrefix("https://raw.githubusercontent.com/"), url, custom = true) })
                }
            }
        }
    }

    /** Loads the index of [source] and selects it; also restores the known "Stand" (date) from the DataStore. */
    fun selectSource(source: Source) {
        _uiState.update { it.copy(selectedSource = source, selectedCategory = null, loading = true, error = null) }
        viewModelScope.launch(ioDispatcher) {
            val stand = settingsRepository.indexStand.first()[source.baseUrl]
            _uiState.update { it.copy(indexStand = stand) }
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                val fetched = RemoteSets.fetchIndex(RemoteSets.indexUrl(source.baseUrl))
                settingsRepository.setIndexStand(source.baseUrl, fetched.lastModified, System.currentTimeMillis())
                _uiState.update { it.copy(sets = RemoteSets.parseIndex(fetched.body), loading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.message ?: "error") }
            }
        }
    }

    /** Categories of the current source's sets. */
    fun categories(): List<String> = _uiState.value.sets.map { it.category }.distinct().sorted()

    /** Sets of the current source, filtered by category AND language. */
    fun setsOf(category: String?): List<RemoteSet> =
        _uiState.value.sets.filter { (category == null || it.category == category) && (selectedLang.value == null || it.lang == selectedLang.value) }

    /** Languages present – de/en/fr/uk first (User 2026-11-30), rest alphabetical. */
    fun langs(): List<String> {
        val present = _uiState.value.sets.map { it.lang }.distinct()
        val priority = listOf("de", "en", "fr", "uk")
        return present.sortedWith(compareBy({ if (it in priority) priority.indexOf(it) else 99 }, { it }))
    }

    fun selectLang(lang: String?) { selectedLang.value = lang }
    private val selectedLang = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /** Back to the source list. */
    fun backToSources() {
        _uiState.update { it.copy(selectedSource = null, selectedCategory = null, sets = emptyList(), error = null) }
    }

    fun selectCategory(category: String?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    /** Adds a custom source after URL validation. Returns false on invalid URL. */
    fun addCustomSource(url: String): Boolean {
        val u = url.trim()
        if (!RemoteSets.isValidSourceUrl(u)) return false
        viewModelScope.launch(ioDispatcher) { settingsRepository.setCustomSource(u, add = true) }
        return true
    }

    fun removeSource(source: Source) {
        viewModelScope.launch(ioDispatcher) { settingsRepository.setCustomSource(source.baseUrl, add = false) }
    }

    /** Downloads one set's CSV and imports it. [onDone] gets a result tag for the snackbar. */
    fun importSet(source: Source, set: RemoteSet, onDone: (String) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val csv = RemoteSets.fetchText(RemoteSets.setUrl(source.baseUrl, set.file), RemoteSets.MAX_SET_BYTES)
                when (val result = quizRepository.importText(csv, set.file.substringAfterLast('/'))) {
                    is ImportOutcome.Imported -> onDone("ok:${result.questionCount}")
                    is ImportOutcome.Conflict -> onDone("exists")
                    else -> onDone("error")
                }
            } catch (e: Exception) {
                onDone("error")
            }
        }
    }

    /**
     * Ordered download: loads all sets of a category one after another (in index order),
     * reporting progress ("3/8"). Existing sets are skipped (conflict). User request 2026-11-29.
     */
    fun loadCategoryOrdered(source: Source, category: String? = null) {
        val sets = setsOf(category) // null = alle Sets der Quelle
        if (sets.isEmpty()) return
        viewModelScope.launch(ioDispatcher) {
            var ok = 0
            var exists = 0
            sets.forEachIndexed { i, set ->
                _uiState.update { it.copy(downloadProgress = "${i + 1}/${sets.size}") }
                try {
                    val csv = RemoteSets.fetchText(RemoteSets.setUrl(source.baseUrl, set.file), RemoteSets.MAX_SET_BYTES)
                    when (quizRepository.importText(csv, set.file.substringAfterLast('/'))) {
                        is ImportOutcome.Imported -> ok++
                        is ImportOutcome.Conflict -> exists++
                        else -> {}
                    }
                } catch (_: Exception) { /* ein Set fehlschlägt nicht die ganze Kategorie */ }
            }
            _uiState.update { it.copy(downloadProgress = null, downloadDone = "$ok/$exists") }
        }
    }

    fun consumeMessage() { _uiState.update { it.copy(message = null, downloadDone = null) } }
}
