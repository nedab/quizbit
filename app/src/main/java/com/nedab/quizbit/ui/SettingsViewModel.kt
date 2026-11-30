package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.DarkMode
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.RemoteSets
import com.nedab.quizbit.data.RemoteSets.RemoteSet
import com.nedab.quizbit.data.SettingsRepository
import com.nedab.quizbit.data.SimpleJson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/** UiState the menu/Settings-Screens (Dark Mode + daily reminder). */
data class SettingsUiState(
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 18,
    val colorScheme: String = "amber",
    val badges: List<BadgeItem> = emptyList(),
    val onlineSetsConsent: Boolean = false,
    val roundSize: Int = 10,
    val onlineSets: List<RemoteSet> = emptyList(), // null = nicht geladen
    val onlineLoading: Boolean = false,
    val onlineError: String? = null,
    val updateState: String? = null, // null | checking | latest:vX | new:vX | error
)

/**
 * ViewModel for menu/Settings: liest the Dark Mode reactive from dem DataStore
 * (exactly one collector in init – DataStore emits changes by itself)
 * and writes changes back.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val quizRepository: QuizRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            // settings + badge stats (badges are derived from the stats, nothing stored).
            // kotlinx combine supports max 5 flows per call -> nested combine.
            val settings = kotlinx.coroutines.flow.combine(
                kotlinx.coroutines.flow.combine(
                    settingsRepository.darkMode,
                    settingsRepository.reminderEnabled,
                    settingsRepository.reminderHour,
                ) { mode, reminder, hour -> Triple(mode, reminder, hour) },
                kotlinx.coroutines.flow.combine(
                    settingsRepository.streak,
                    settingsRepository.colorScheme,
                    settingsRepository.onlineSetsConsent,
                    settingsRepository.roundSize,
                ) { streak, color, consent, roundSize -> Quad(streak, color, consent, roundSize) },
            ) { a, b ->
                val (mode, reminder, hour) = a
                val streak = b.a; val color = b.b; val consent = b.c; val roundSize = b.d
                SettingsUiState(darkMode = mode, reminderEnabled = reminder, reminderHour = hour, colorScheme = color, onlineSetsConsent = consent, roundSize = roundSize).let { Triple(it, streak, color) }
            }
            val badgeStats = kotlinx.coroutines.flow.combine(
                quizRepository.observeSetsWithCounts(),
                quizRepository.observeTotalAnswered(),
                quizRepository.observeMasteredSetCount(),
            ) { sets, answered, mastered -> BadgeStats(setCount = sets.size, totalAnswered = answered, masteredSets = mastered) }
            kotlinx.coroutines.flow.combine(settings, badgeStats) { (s, streak, _), stats ->
                s.copy(badges = computeBadges(stats.copy(streak = streak)))
            }.collect { state -> _uiState.value = state }
        }
    }

    /** Setzt the Dark Mode (persistiert im DataStore, Theme reagiert sofort). */
    fun setDarkMode(mode: DarkMode) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setDarkMode(mode)
        }
    }

    /** Daily reminder on/off (schedules/cancels the alarm). */
    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setReminderEnabled(enabled)
        }
    }

    /**
     * Manuelle Update-Prüfung (nur auf Knopfdruck, nie automatisch!): vergleicht die lokale
     * versionName mit dem neuesten GitHub-Release-Tag. Ergebnis in [updateState].
     */
    fun checkForUpdates(currentVersion: String) {
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(updateState = "checking") }
            try {
                val json = RemoteSets.fetchText(
                    "https://api.github.com/repos/nedab/quizbit/releases/latest", 64 * 1024,
                )
                val root = SimpleJson.parse(json) as? Map<*, *> ?: error("bad json")
                val tag = root["tag_name"]?.toString()?.removePrefix("v") ?: error("no tag")
                _uiState.update { it.copy(updateState = if (tag == currentVersion) "latest:$tag" else if (tag > currentVersion) "new:$tag" else "latest:$tag") }
            } catch (e: Exception) {
                _uiState.update { it.copy(updateState = "error") }
            }
        }
    }

    fun consumeUpdateState() { _uiState.update { it.copy(updateState = null) } }

    /** Löscht ALLE Daten (DB + Einstellungen + Cache) – Factory-Reset (User 2026-11-30). */
    suspend fun wipeAllData(context: android.content.Context) {
        quizRepository.wipeAllData()
        settingsRepository.clearAll()
        context.cacheDir.deleteRecursively()
    }

    /** Exportiert ALLE Sets als ZIP in den Cache (Backup/Weitergabe). */
    suspend fun exportAllBackup(context: android.content.Context): java.io.File =
        quizRepository.exportAllBackup(context)

    /** Sets the round size in questions (persisted). */
    fun setRoundSize(size: Int) {
        viewModelScope.launch(ioDispatcher) { settingsRepository.setRoundSize(size) }
    }

    /** Stores the consent for the online set list. */
    fun setOnlineSetsConsent(consent: Boolean) {
        viewModelScope.launch(ioDispatcher) { settingsRepository.setOnlineSetsConsent(consent) }
    }

    /** Loads the community set index from GitHub (only after consent). Caps + timeouts in [RemoteSets]. */
    fun loadOnlineSets() {
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(onlineLoading = true, onlineError = null) }
            try {
                val json = RemoteSets.fetchText(RemoteSets.INDEX_URL, RemoteSets.MAX_INDEX_BYTES)
                _uiState.update { it.copy(onlineSets = RemoteSets.parseIndex(json), onlineLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(onlineLoading = false, onlineError = e.message ?: "error") }
            }
        }
    }

    /** Downloads one community set's CSV and imports it (conflict -> reported, existing flow in SetsScreen). */
    fun importOnlineSet(set: RemoteSet, onResult: (String) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val csv = RemoteSets.fetchText(RemoteSets.setUrl(RemoteSets.RAW_BASE, set.file), RemoteSets.MAX_SET_BYTES)
                when (val result = quizRepository.importText(csv, set.file.substringAfterLast('/'))) {
                    is com.nedab.quizbit.data.ImportOutcome.Imported -> onResult("ok\n${result.setName}\n${result.questionCount}")
                    is com.nedab.quizbit.data.ImportOutcome.Conflict -> onResult("exists\n${set.name}")
                    is com.nedab.quizbit.data.ImportOutcome.Invalid -> onResult("error\n${result.message}")
                }
            } catch (e: Exception) {
                onResult("error:${e.message ?: "?"}")
            }
        }
    }

    /** Sets the primary color palette (persisted in the DataStore, theme reacts instantly). */
    fun setColorScheme(key: String) {
        viewModelScope.launch(ioDispatcher) { settingsRepository.setColorScheme(key) }
    }

    /** Changes the reminder hour (6–22) and reschedules the alarm. */
    fun setReminderHour(hour: Int) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.setReminderHour(hour)
        }
    }
}
