package com.nedab.quizbit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nedab.quizbit.data.IoDispatcher
import com.nedab.quizbit.data.LeaderboardRow
import com.nedab.quizbit.data.ProfileEntity
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** UiState of the guests/leaderboard screen. */
data class ProfilesUiState(
    val profiles: List<ProfileEntity> = emptyList(),
    val activeProfileId: String? = null,
    val leaderboard: List<RankedEntry> = emptyList(),
    val message: String? = null,
)

/** ViewModel for guests + arcade leaderboard (all local, deletable, no accounts). */
@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val quizRepository: QuizRepository,
    private val settingsRepository: SettingsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilesUiState())
    val uiState: StateFlow<ProfilesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            combine(
                quizRepository.observeProfiles(),
                settingsRepository.activeProfileId,
                quizRepository.observeLeaderboard(),
            ) { profiles, activeId, board ->
                ProfilesUiState(
                    profiles = profiles,
                    activeProfileId = activeId,
                    leaderboard = rankLeaderboard(board),
                )
            }.collect { _uiState.value = it }
        }
    }

    /** Adds a guest profile and activates it. */
    fun addProfile(name: String) {
        viewModelScope.launch(ioDispatcher) {
            val p = quizRepository.addProfile(name)
            settingsRepository.setActiveProfile(p.id)
        }
    }

    /** Switches the active guest. */
    fun switchProfile(id: String?) {
        viewModelScope.launch(ioDispatcher) { settingsRepository.setActiveProfile(id) }
    }

    /** Renames a guest profile. */
    fun renameProfile(id: String, name: String) {
        viewModelScope.launch(ioDispatcher) { quizRepository.renameProfile(id, name) }
    }

    /** Deletes a guest (scores cascade). */
    fun deleteProfile(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch(ioDispatcher) {
            quizRepository.deleteProfile(id)
            onDone()
        }
    }
}
