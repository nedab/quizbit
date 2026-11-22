package com.example.android_app_test_v1.ui.screens

import android.content.Context
import android.net.Uri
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.data.LegacyMigration
import com.example.android_app_test_v1.data.QuestionParser
import com.example.android_app_test_v1.data.SampleSets
import com.example.android_app_test_v1.ui.SetItem
import com.example.android_app_test_v1.ui.SetsEvent
import com.example.android_app_test_v1.ui.SetsUiState
import com.example.android_app_test_v1.ui.SetsViewModel
import com.example.android_app_test_v1.ui.components.AppButton
import com.example.android_app_test_v1.ui.components.AppOutlinedButton
import com.example.android_app_test_v1.ui.components.QuizTopAppBar
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Start-Screen „Meine Sets": Liste aller importierten Sets + Import (CSV/Markdown/JSON)
 * + Beispielfragen. SAF-Dateipicker, Größencheck vor dem Lesen, Datei-IO auf Dispatchers.IO.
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
    var pendingUri by remember { mutableStateOf<Uri?>(null) } // nur merken – Lesen läuft auf Dispatchers.IO

    // Datei wählen (SAF) – der Callback merkt sich nur die Uri
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingUri = uri
    }

    // Lesen + Größencheck + Import. Datei-IO nie auf dem Main-Thread (sonst ANR bei großen Dateien).
    LaunchedEffect(pendingUri) {
        val uri = pendingUri ?: return@LaunchedEffect
        pendingUri = null
        val (name, size) = withContext(Dispatchers.IO) { dateiInfo(context, uri) }
        // Grob-Prüfung in Bytes vor dem Lesen (Bytes >= Zeichen, also konservativ);
        // das Zeichen-Limit greift zusätzlich im Parser.
        if (size > QuestionParser.MAX_CONTENT_CHARS) {
            snackbar.showSnackbar("❌ „$name“ ist zu groß (max. 5 MB). Bitte kleinere Datei wählen.")
            return@LaunchedEffect
        }
        val content = withContext(Dispatchers.IO) { dateiLesen(context, uri) }
        if (content == null) {
            snackbar.showSnackbar("❌ „$name“ konnte nicht gelesen werden.")
            return@LaunchedEffect
        }
        val legacyBoxes = withContext(Dispatchers.IO) { LegacyMigration.readLegacyBoxes(context) }
        viewModel.importText(content, name, legacyBoxes)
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
        topBar = { QuizTopAppBar(title = "Lernkarten-Quiz", large = true) },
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
            AppButton(
                text = "CSV-/Markdown-Datei laden",
                onClick = { launcher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/json", "*/*")) },
                icon = painterResource(R.drawable.ic_upload),
            )
            AppOutlinedButton(
                text = "▶ Beispielfragen laden",
                onClick = { viewModel.importText(SampleSets.load(context, SampleSets.ALLGEMEINWISSEN), "beispiel-allgemeinwissen.csv", emptyMap()) },
                icon = painterResource(R.drawable.ic_play),
            )
            AppOutlinedButton(
                text = "🧮 Beispiel: Mathe mit LaTeX",
                onClick = { viewModel.importText(SampleSets.load(context, SampleSets.MATHE_LATEX), "beispiel-mathe-latex.csv", emptyMap()) },
                icon = painterResource(R.drawable.ic_school),
            )
        }
    }

    // Duplikat-Hinweis: Das Set bleibt bestehen (Ersetzen/Ergänzen folgt in Phase 4)
    conflictName?.let { name ->
        AlertDialog(
            onDismissRequest = { conflictName = null },
            title = { Text("Set existiert schon") },
            text = { Text("„$name“ gibt es bereits. Das alte Set bleibt bestehen – bitte anderen Namen wählen oder das alte Set zuerst löschen.") },
            confirmButton = {
                TextButton(onClick = { conflictName = null }) { Text("OK") }
            },
        )
    }
}

/** Liest Dateiname und Größe über SAF – muss auf Dispatchers.IO laufen. */
private fun dateiInfo(context: Context, uri: Uri): Pair<String, Long> {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { c -> if (c.moveToFirst()) c.getString(0) else "datei.csv" } ?: "datei.csv"
    val size = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
        ?.use { c -> if (c.moveToFirst()) c.getLong(0) else 0L } ?: 0L
    return name to size
}

/** Liest den Datei-Inhalt als UTF-8-Text – muss auf Dispatchers.IO laufen. */
private fun dateiLesen(context: Context, uri: Uri): String? =
    context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }

/** Eine Set-Karte in der Liste (Touch-Ziel mind. 48 dp). */
@Composable
private fun SetCard(set: SetItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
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
