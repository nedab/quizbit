package com.nedab.quizbit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.data.DarkMode
import com.nedab.quizbit.data.SettingsRepository
import androidx.lifecycle.lifecycleScope
import com.nedab.quizbit.ui.QuizNavHost
import com.nedab.quizbit.ui.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Einstiegspunkt the App: Theme (Dark Mode kommt reactive from dem DataStore)
 * + Navigation (Navigation 3, type-safe). Alle Screens liegen unter ui/ – siehe QuizNavHost.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onResume() {
        super.onResume()
        // home-screen widget aktualisieren (Streak/fällige Fragen können sich geändert haben)
        lifecycleScope.launch(Dispatchers.IO) { WidgetUpdater.update(applicationContext) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkMode by settingsRepository.darkMode.collectAsStateWithLifecycle(initialValue = DarkMode.SYSTEM)
            val paletteKey by settingsRepository.colorScheme.collectAsStateWithLifecycle(initialValue = "amber")
            Androidapptestv1Theme(darkTheme = darkMode.resolve(isSystemInDarkTheme()), paletteKey = paletteKey) {
                QuizNavHost()
            }
        }
    }
}
