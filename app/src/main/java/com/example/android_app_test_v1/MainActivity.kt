package com.example.android_app_test_v1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.android_app_test_v1.data.DarkMode
import com.example.android_app_test_v1.data.SettingsRepository
import com.example.android_app_test_v1.ui.QuizNavHost
import com.example.android_app_test_v1.ui.theme.Androidapptestv1Theme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Einstiegspunkt der App: Theme (Dark Mode kommt reaktiv aus dem DataStore)
 * + Navigation (Navigation 3, type-safe). Alle Screens liegen unter ui/ – siehe QuizNavHost.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkMode by settingsRepository.darkMode.collectAsStateWithLifecycle(initialValue = DarkMode.SYSTEM)
            Androidapptestv1Theme(darkTheme = darkMode.resolve(isSystemInDarkTheme())) {
                QuizNavHost()
            }
        }
    }
}
