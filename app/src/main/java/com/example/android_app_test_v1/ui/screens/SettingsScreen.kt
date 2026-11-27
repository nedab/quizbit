package com.example.android_app_test_v1.ui.screens

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.data.DarkMode
import com.example.android_app_test_v1.ui.SettingsViewModel
import com.example.android_app_test_v1.ui.components.AppOutlinedButton
import com.example.android_app_test_v1.ui.components.QuizTopAppBar

/**
 * Menü/Settings-Screen: Dark Mode (System/Hell/Dunkel, persistiert im DataStore –
 * das Theme reagiert sofort), Einstieg zu den Sammlungen und Über & Lizenz (GPL-3.0).
 * Erreichbar über das ⋮-Overflow-Menü in der TopBar der Setliste.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onCollectionsClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAbout by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { QuizTopAppBar(title = "Menü / Einstellungen", onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Darstellung", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DarkMode.entries.forEach { mode ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = state.darkMode == mode,
                            onClick = { viewModel.setDarkMode(mode) },
                        )
                        Text(mode.label())
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            AppOutlinedButton(
                text = "📂 Sammlungen verwalten",
                onClick = onCollectionsClick,
                icon = painterResource(R.drawable.ic_folder_open),
            )
            AppOutlinedButton(
                text = "ℹ️ Über & Lizenz",
                onClick = { showAbout = true },
                icon = painterResource(R.drawable.ic_quiz),
            )
        }
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }
}

/** Anzeigetext eines DarkMode-Werts (UI-Text bleibt hier im Screen, nicht im Datenmodell). */
private fun DarkMode.label(): String = when (this) {
    DarkMode.SYSTEM -> "System folgen"
    DarkMode.LIGHT -> "Hell"
    DarkMode.DARK -> "Dunkel"
}

/** Dialog „Über & Lizenz“: App-Name, Version, Offline-Hinweis, GPL-3.0. */
@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager
                    .getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
                    .versionName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }
        } catch (e: Exception) {
            "1.0"
        } ?: "1.0"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lernkarten-Quiz") },
        text = {
            Text(
                "Version $versionName\n\n" +
                    "Offline-App: kein Konto, keine Werbung, keine Datenübertragung.\n\n" +
                    "Lizenz: GNU GPL-3.0 – Quellcode, LICENSE und CREDITS.md liegen im Repository.",
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK") }
        },
    )
}
