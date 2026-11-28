package com.example.android_app_test_v1.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.OutlinedTextField
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.data.LegacyMigration
import com.example.android_app_test_v1.data.ParseResult
import com.example.android_app_test_v1.data.QuestionParser
import com.example.android_app_test_v1.data.SampleSets
import com.example.android_app_test_v1.ui.CollectionItem
import com.example.android_app_test_v1.ui.SetItem
import com.example.android_app_test_v1.ui.SetsEvent
import com.example.android_app_test_v1.ui.SetsUiState
import com.example.android_app_test_v1.ui.SetsViewModel
import com.example.android_app_test_v1.ui.components.AppButton
import com.example.android_app_test_v1.ui.components.AppOutlinedButton
import com.example.android_app_test_v1.ui.components.QuizTopAppBar
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Start-Screen „Meine Sets": Liste aller importierten Sets + Import (CSV/Markdown/JSON)
 * + Beispielfragen. SAF-Dateipicker, Größencheck vor dem Lesen, Datei-IO auf Dispatchers.IO.
 */
/** Was der Konflikt-Dialog braucht, um „Ersetzen"/„Ergänzen" auszuführen. */
private data class ImportRequest(val content: String, val fileName: String, val legacyBoxes: Map<String, Int>)

/** Import-Vorschau: geparster Inhalt + (editierbarer) Set-Name – Speichern erst nach „Importieren“. */
private data class PreviewData(
    val content: String,
    val fileName: String,
    val parsed: ParseResult.Success,
    val legacyBoxes: Map<String, Int>,
)

/** Konflikt-Dialog: alter Set-Name + ID. */
private data class ConflictPending(val existingSetId: String, val setName: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetsScreen(
    collectionId: String? = null,
    onSetClick: (SetItem) -> Unit,
    onCollectionsClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanQr: () -> Unit,
    onQuickStart: (setId: String) -> Unit,
    onSetsOverview: () -> Unit,
    viewModel: SetsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var conflict by remember { mutableStateOf<ConflictPending?>(null) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) } // nur merken – Lesen läuft auf Dispatchers.IO
    var lastImport by remember { mutableStateOf<ImportRequest?>(null) }
    var preview by remember { mutableStateOf<PreviewData?>(null) } // Import-Vorschau vor dem Speichern
    var showPasteDialog by remember { mutableStateOf(false) }    // „Text einfügen" (Markdown/CSV)
    var showSamplesDialog by remember { mutableStateOf(false) }  // Beispielfragen-Auswahl

    // Sammlungs-Filter aus dem NavKey übernehmen
    LaunchedEffect(collectionId) { viewModel.setCollectionFilter(collectionId) }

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
        lastImport = ImportRequest(content, name, legacyBoxes)
        // erst Vorschau zeigen – speichern passiert nach „Importieren" im Dialog
        when (val parsed = QuestionParser.parse(content, name)) {
            is ParseResult.Success -> preview = PreviewData(content, name, parsed, legacyBoxes)
            is ParseResult.Error -> snackbar.showSnackbar("❌ ${parsed.message}")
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
                is SetsEvent.Conflict -> conflict = ConflictPending(event.existingSetId, event.setName)
                is SetsEvent.Invalid -> snackbar.showSnackbar("❌ ${event.message}")
                is SetsEvent.Deleted -> snackbar.showSnackbar("🗑️ „${event.setName}“ gelöscht")
                is SetsEvent.Error -> snackbar.showSnackbar("❌ ${event.message}")
            }
        }
    }

    Scaffold(
        topBar = {
            QuizTopAppBar(
                title = "Lernkarten-Quiz",
                large = true,
                actions = {
                    IconButton(
                        onClick = onCollectionsClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_folder_open),
                            contentDescription = "Sammlungen öffnen",
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    // ⋮-Overflow-Menü: Einstieg ins Menü/Settings
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Menü öffnen",
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("⚙️ Menü / Einstellungen") },
                                onClick = {
                                    menuOpen = false
                                    onOpenSettings()
                                },
                            )
                        }
                    }
                },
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
                    // Flow: Direkteinstieg „Heute lernen" (1 Klick ins Quiz) + Streak-Anzeige
                    if (s.sets.isNotEmpty()) {
                        val first = s.sets.first()
                        AppButton(
                            text = "▶ Heute lernen: ${first.name} (${first.questionCount} Fragen)",
                            onClick = { onQuickStart(first.id) },
                            icon = painterResource(R.drawable.ic_play),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (s.streak > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { Icon(painterResource(R.drawable.ic_flame), contentDescription = null, tint = MaterialTheme.colorScheme.primary); Text("${s.streak} Tage in Folge", style = MaterialTheme.typography.bodyMedium) }
                            Text(
                                if (s.studiedToday) "Heute schon gelernt ✅" else "Heute noch nicht gelernt",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    // Filter-Chips: „Alle“ + jede Sammlung
                    if (s.collections.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = s.activeFilter == null,
                                onClick = { viewModel.setCollectionFilter(null) },
                                label = { Text("Alle") },
                            )
                            s.collections.forEach { c: CollectionItem ->
                                FilterChip(
                                    selected = s.activeFilter == c.id,
                                    onClick = { viewModel.setCollectionFilter(c.id) },
                                    label = { Text(c.name) },
                                )
                            }
                        }
                    }
                    if (s.sets.isEmpty()) {
                        Text(
                            if (s.activeFilter != null) "In dieser Sammlung sind noch keine Sets."
                            else "Noch keine Sets. Lade eine CSV-Datei oder nimm die Beispielfragen.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(s.sets, key = { it.id }) { set ->
                                SetCard(set = set, onClick = { onSetClick(set) })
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
                text = "▶ Beispielfragen laden …",
                onClick = { showSamplesDialog = true },
                icon = painterResource(R.drawable.ic_play),
            )
            AppOutlinedButton(
                text = "Text einfügen (Markdown/CSV)",
                onClick = { showPasteDialog = true },
                icon = painterResource(R.drawable.ic_clipboard),
            )
            AppOutlinedButton(
                text = "Alle Sets ansehen (sortieren, bearbeiten)",
                onClick = onSetsOverview,
                icon = painterResource(R.drawable.ic_book),
            )
            AppOutlinedButton(
                text = "QR-Code scannen (von anderem Gerät)",
                onClick = onScanQr,
                icon = painterResource(R.drawable.ic_qr),
            )
        }
    }

    // Dialog: Beispielfragen wählen (jedes Set geht durch die Import-Vorschau)
    if (showSamplesDialog) {
        val samples = listOf(
            "Allgemeinwissen" to SampleSets.ALLGEMEINWISSEN,
            "Mathe mit LaTeX ($…$)" to SampleSets.MATHE_LATEX,
            "Erdkunde: Nordsee" to SampleSets.ERDKUNDE_NORDSEE,
            "Chemie: Erdöl" to SampleSets.CHEMIE_ERDOEL,
            "Französisch Kl. 7: Weg fragen" to SampleSets.FRANZOESISCH_WEG,
        )
        AlertDialog(
            onDismissRequest = { showSamplesDialog = false },
            title = { Text("Beispielfragen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    samples.forEach { (label, path) ->
                        TextButton(onClick = {
                            showSamplesDialog = false
                            val fileName = "beispiel-" + path.substringAfterLast('/')
                            val content = SampleSets.load(context, path)
                            lastImport = ImportRequest(content, fileName, emptyMap())
                            when (val parsed = QuestionParser.parse(content, fileName)) {
                                is ParseResult.Success -> preview = PreviewData(content, fileName, parsed, emptyMap())
                                is ParseResult.Error -> scope.launch { snackbar.showSnackbar("❌ ${parsed.message}") }
                            }
                        }) { Text(label) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSamplesDialog = false }) { Text("Abbrechen") }
            },
        )
    }

    // Dialog: Text einfügen (Markdown-Tasklist oder CSV) – danach kommt die Vorschau
    if (showPasteDialog) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Text einfügen") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Markdown (`## Frage`, `- [x]`) oder CSV") },
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        showPasteDialog = false
                        when (val parsed = QuestionParser.parse(text, "eingefuegter-text.md")) {
                            is ParseResult.Success ->
                                preview = PreviewData(text, "eingefuegter-text.md", parsed, emptyMap())
                            is ParseResult.Error ->
                                scope.launch { snackbar.showSnackbar("❌ ${parsed.message}") }
                        }
                    },
                ) { Text("Vorschau") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Abbrechen") }
            },
        )
    }

    // Import-Vorschau vor dem Speichern: Set-Name editierbar, Fragen + Warnungen sichtbar
    preview?.let { p ->
        var name by remember(p) { mutableStateOf(p.parsed.setName) }
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Import-Vorschau") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Set-Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("${p.parsed.questions.size} Fragen erkannt", style = MaterialTheme.typography.bodyLarge)
                    p.parsed.questions.take(3).forEach { q ->
                        Text("• ${q.text} (${q.options.size} Optionen)", style = MaterialTheme.typography.bodySmall)
                    }
                    if (p.parsed.questions.size > 3) {
                        Text("… und ${p.parsed.questions.size - 3} weitere", style = MaterialTheme.typography.bodySmall)
                    }
                    p.parsed.warnings.take(5).forEach { w ->
                        Text("⚠ $w", style = MaterialTheme.typography.bodySmall, color = LocalExtendedColors.current.error)
                    }
                    if (p.parsed.warnings.size > 5) {
                        Text("… und ${p.parsed.warnings.size - 5} weitere Hinweise", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        preview = null
                        viewModel.importPreview(p.content, p.fileName, name, p.legacyBoxes)
                    },
                ) { Text("Importieren") }
            },
            dismissButton = {
                TextButton(onClick = { preview = null }) { Text("Abbrechen") }
            },
        )
    }

    // Konflikt-Dialog beim Re-Import: Ersetzen / Ergänzen / Abbrechen
    conflict?.let { pending ->
        val import = lastImport
        AlertDialog(
            onDismissRequest = { conflict = null },
            title = { Text("Set existiert schon") },
            text = { Text("„${pending.setName}“ gibt es bereits. Was soll mit der neuen Datei passieren?") },
            confirmButton = {
                TextButton(
                    enabled = import != null,
                    onClick = {
                        conflict = null
                        import?.let { viewModel.replaceExisting(pending.existingSetId, it.content, it.fileName, it.legacyBoxes) }
                    },
                ) { Text("Ersetzen") }
            },
            dismissButton = {
                Column {
                    TextButton(
                        enabled = import != null,
                        onClick = {
                            conflict = null
                            import?.let { viewModel.appendToExisting(pending.existingSetId, it.content, it.fileName, it.legacyBoxes) }
                        },
                    ) { Text("Ergänzen (nur neue Fragen)") }
                    TextButton(onClick = { conflict = null }) { Text("Abbrechen") }
                }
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
                set.collectionName?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
