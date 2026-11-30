package com.nedab.quizbit

import android.app.Application
import com.nedab.quizbit.data.QuizRepository
import com.nedab.quizbit.data.SampleSets
import com.nedab.quizbit.data.SettingsRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * App entry point (Hilt). On first launch the built-in sample sets are preloaded,
 * so the app is never empty (user todo 2026-11-28). Existing sets are skipped (duplicate check by name).
 */
@HiltAndroidApp
class QuizApplication : Application() {

    @Inject lateinit var repository: QuizRepository
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            if (!settingsRepository.samplesLoaded.first()) {
                for (path in SampleSets.ALL) {
                    val fileName = "beispiel-" + path.substringAfterLast('/')
                    val content = runCatching { SampleSets.load(applicationContext, path) }.getOrNull() ?: continue
                    runCatching { repository.importText(content, fileName) } // duplicates are reported as Conflict and ignored
                }
                settingsRepository.markSamplesLoaded()
                repository.ensureDefaultProfile() // Default-Gast „Du“ (User 2026-11-30)
            }
        }
    }
}
