package com.nedab.quizbit.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import com.nedab.quizbit.data.DarkMode
import com.nedab.quizbit.ui.SettingsViewModel
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.QuizTopAppBar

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
    val context = LocalContext.current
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

            // Tägliche Erinnerung um 18 Uhr (lokale Notification; POST_NOTIFICATIONS ab Android 13 runtime)
            val context = LocalContext.current
            val notificationLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { granted -> if (granted) viewModel.setReminderEnabled(true) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Switch(
                    checked = state.reminderEnabled,
                    onCheckedChange = { on ->
                        if (on) {
                            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED
                            if (needsPermission) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else viewModel.setReminderEnabled(true)
                        } else {
                            viewModel.setReminderEnabled(false)
                        }
                    },
                )
                Text("Tägliche Erinnerung um 18 Uhr 🕕", style = MaterialTheme.typography.bodyLarge)
            }

            Spacer(Modifier.height(8.dp))
            AppOutlinedButton(
                text = "Sammlungen verwalten",
                onClick = onCollectionsClick,
                icon = painterResource(R.drawable.ic_folder_open),
            )
            AppOutlinedButton(
                text = "Über & Lizenz",
                onClick = { showAbout = true },
                icon = painterResource(R.drawable.ic_info),
            )

            // Version + Build-Nr. direkt sichtbar (User-Wunsch 2026-11-27: Menü soll Version/Build zeigen)
            val (versionName, buildNr) = remember { packageVersion(context) }
            Text(
                text = "Version $versionName · Build $buildNr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

/** Liest VersionName + Build-Nr. (versionCode) aus dem PackageManager. */
private fun packageVersion(context: Context): Pair<String, Long> {
    return try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        val build = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()
        (info.versionName ?: "1.0") to build
    } catch (e: Exception) {
        "1.0" to 1L
    }
}

/** Dialog „Über & Lizenz“: App-Name, Version + Build, Offline-Hinweis, GPL-3.0. */
@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val (versionName, buildNr) = remember { packageVersion(context) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.quizbit_2)) },
        text = {
            Text(
                "Version $versionName · Build $buildNr\n\n" +
                    "Offline-App: kein Konto, keine Werbung, keine Datenübertragung.\n\n" +
                    "Lizenz: GNU GPL-3.0 – Quellcode, LICENSE und CREDITS.md liegen im Repository.",
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok_2)) }
        },
    )
}
