package com.example.android_app_test_v1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.android_app_test_v1.ui.QuizNavHost
import com.example.android_app_test_v1.ui.theme.Androidapptestv1Theme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Einstiegspunkt der App: nur noch Theme + Navigation (Navigation 3, type-safe).
 * Alle Screens liegen unter ui/ – siehe QuizNavHost.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Androidapptestv1Theme {
                QuizNavHost()
            }
        }
    }
}
