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
 * menu/Settings-Screen: Dark Mode (system/light/dark, persistiert im DataStore –
 * the Theme reagiert sofort), Einstieg zu the collections and about & license (GPL-3.0).
 * Reachable via the ⋮ overflow menu in the top bar of the set list.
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

            // Daily reminder at 18:00 (local notification; POST_NOTIFICATIONS runtime from Android 13)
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

            // version + build-Nr. direkt visible (User-Wunsch 2026-11-27: menu soll version/build zeigen)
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

/** Anzeigetext eines DarkMode-Werts (UI-text stays here im Screen, not im Datenmodell). */
private fun DarkMode.label(): String = when (this) {
    DarkMode.SYSTEM -> "System folgen"
    DarkMode.LIGHT -> "Hell"
    DarkMode.DARK -> "Dunkel"
}

/** Liest VersionName + build-Nr. (versionCode) from dem PackageManager. */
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

/** dialog „about & license“: app name, version + build, Offline-Hinweis, GPL-3.0. */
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
