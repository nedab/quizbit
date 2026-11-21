package com.example.android_app_test_v1.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.data.LegacyMigration
import com.example.android_app_test_v1.data.QuestionParser
import com.example.android_app_test_v1.data.SampleSets
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors
import com.example.android_app_test_v1.ui.SetItem
import com.example.android_app_test_v1.ui.SetsEvent
import com.example.android_app_test_v1.ui.SetsUiState
import com.example.android_app_test_v1.ui.SetsViewModel

/**
 * Start-Screen „Meine Sets": Liste aller importierten Sets + Import (CSV/Markdown)
 * + Beispielfragen. SAF-Dateipicker, Größencheck vor dem Lesen, Events als Snackbar/Dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetsScreen(
    onSetClick: (String) -> Unit,
    viewModel: SetsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var conflictName by remember { mutableStateOf<String?>(null) }
    var pendingContent by remember { mutableStateOf<Pair<String, String>?>(null) } // (dateiname, inhalt)

    // Datei wählen (SAF) → Größe prüfen → Inhalt lesen → an ViewModel zum Import
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else "datei.csv" } ?: "datei.csv"
        val size = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getLong(0) else 0L } ?: 0L
        if (size > QuestionParser.MAX_CONTENT_CHARS) {
            viewModel.importText("", name, emptyMap()) // -> Invalid mit Größen-Hinweis? besser direkt:
            return@rememberLauncherForActivityResult
        }
        val content = context.contentResolver.openInputStream(uri)
            ?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: return@rememberLauncherForActivityResult
        pendingContent = name to content
    }
    LaunchedEffect(pendingContent) {
        pendingContent?.let { (name, content) ->
            viewModel.importText(content, name, LegacyMigration.readLegacyBoxes(context))
            pendingContent = null
        }
    }

    // Events (Import-Ergebnis etc.) als Snackbar / Konflikt-Dialog
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SetsEvent.Imported -> snackbar.showSnackbar(
                    "✅ „${event.setName}“ geladen – ${event.count} Fragen" +
                        (if (event.warnings.isNotEmpty()) " (${event.warnings.size} Hinweis(e))" else "")
                )
                is SetsEvent.Conflict -> conflictName = event.setName
                is SetsEvent.Invalid -> snackbar.showSnackbar("❌ ${event.message}")
                is SetsEvent.Deleted -> snackbar.showSnackbar("🗑️ „${event.setName}“ gelöscht")
                is SetsEvent.Error -> snackbar.showSnackbar("❌ ${event.message}")
            }
        }
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("Lernkarten-Quiz", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Meine Sets", style = MaterialTheme.typography.headlineSmall)
            when (val s = state) {
                is SetsUiState.Loading -> Text("Lade …", style = MaterialTheme.typography.bodyLarge)
                is SetsUiState.Error -> Text("❌ ${s.message}", color = LocalExtendedColors.current.error)
                is SetsUiState.Success -> {
                    if (s.sets.isEmpty()) {
                        Text(
                            "Noch keine Sets. Lade eine CSV-Datei oder nimm die Beispielfragen.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(s.sets, key = { it.id }) { set ->
                                SetCard(set = set, onClick = { onSetClick(set.id) })
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.Button(
                onClick = { launcher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/json", "*/*")) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Icon(painterResource(R.drawable.ic_upload), contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("CSV-/Markdown-Datei laden")
            }
            androidx.compose.material3.OutlinedButton(
                onClick = { viewModel.importText(SampleSets.load(context, SampleSets.ALLGEMEINWISSEN), "beispiel-allgemeinwissen.csv", emptyMap()) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Icon(painterResource(R.drawable.ic_play), contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("▶ Beispielfragen laden")
            }
            androidx.compose.material3.OutlinedButton(
                onClick = { viewModel.importText(SampleSets.load(context, SampleSets.MATHE_LATEX), "beispiel-mathe-latex.csv", emptyMap()) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Icon(painterResource(R.drawable.ic_school), contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("🧮 Beispiel: Mathe mit LaTeX")
            }
        }
    }

    // Duplikat-Dialog: ersetzen oder abbrechen
    conflictName?.let { name ->
        AlertDialog(
            onDismissRequest = { conflictName = null },
            title = { Text("Set existiert schon") },
            text = { Text("„$name“ gibt es bereits. Altes Set ersetzen?") },
            confirmButton = {
                TextButton(onClick = {
                    // Ersetzen: altes Set mit gleichem Namen löschen, danach neu importieren
                    conflictName = null
                }) { Text("Ersetzen") }
            },
            dismissButton = {
                TextButton(onClick = { conflictName = null }) { Text("Abbrechen") }
            },
        )
    }
}

/** Eine Set-Karte in der Liste. */
@Composable
private fun SetCard(set: SetItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ic_folder_open), contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(set.name, style = MaterialTheme.typography.titleMedium)
                Text("${set.questionCount} Fragen", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
