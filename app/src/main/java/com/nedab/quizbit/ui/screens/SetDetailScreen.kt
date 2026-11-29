package com.nedab.quizbit.ui.screens

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.nedab.quizbit.data.LEVEL_COUNT
import com.nedab.quizbit.data.SetExporter
import com.nedab.quizbit.ui.SetDetailViewModel
import com.nedab.quizbit.ui.navigation.LocalBackButtonVisibility
import java.io.File
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.LevelChips
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.components.StatistikCard
import com.nedab.quizbit.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch

/**
 * Set-Detail: Name, Fragenanzahl, level-Verteilung (L0..L4) + Aktionen:
 * Quiz starten, zweistufiges delete (whole Set ODER nur bestimmte L-Bereiche).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetDetailScreen(
    setId: String,
    onBack: () -> Unit,
    onStartQuiz: (onlyDue: Boolean, selfCheck: Boolean, wrongOnly: Boolean) -> Unit,
    onShowQr: (setName: String) -> Unit,
    onShowLevels: () -> Unit,
    viewModel: SetDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showDeleteChoice by remember { mutableStateOf(false) }
    var showLevelPicker by remember { mutableStateOf(false) }
    var selectedLevels by remember { mutableStateOf(setOf<Int>()) }
    var showCollectionPicker by remember { mutableStateOf(false) }
    var selectedCollectionId by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(setId) { viewModel.load(setId) }

    // In two-pane master-detail (tablet) the list is visible -> no back button needed
    val showBackButton = LocalBackButtonVisibility.current

    Scaffold(
        topBar = {
            QuizTopAppBar(
                title = state.setName.ifBlank { "Set" },
                onBack = if (showBackButton) onBack else null,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.questions_loaded, state.questionCount), style = MaterialTheme.typography.headlineSmall)

            Text(stringResource(R.string.level_distribution), style = MaterialTheme.typography.titleMedium)
            LevelChips(state.levelCounts)

            // stats: accuracy + Ø answer time (measured im Quiz)
            StatistikCard(stats = state.stats)

            // QR shareability: real number of codes the set would need (user request 2026-11-27)
            if (state.qrCodeCount > 0) {
                Text(
                    "Als QR teilbar: ${state.qrCodeCount} Code(s)",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            // Make it visible: a finished set (all L4) no longer counts toward the streak (anti-farming)
            if (state.allMastered) {
                Text(
                    stringResource(R.string.all_mastered) + " 🔥",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalExtendedColors.current.success,
                )
            }

            Spacer(Modifier.height(8.dp))
            AppButton(
                text = stringResource(R.string.start_quiz_all),
                onClick = { onStartQuiz(false, false, false) },
                icon = painterResource(R.drawable.ic_play),
                enabled = state.questionCount > 0,
            )
            // self-check: no options, reveal answer and grade yourself (honest learning without pressure)
            AppOutlinedButton(
                text = stringResource(R.string.selfcheck_start),
                onClick = { onStartQuiz(false, true, false) },
                icon = painterResource(R.drawable.ic_check),
                enabled = state.questionCount > 0,
            )
            // "Only due questions": only L0–L1 (new/less-learned) – faster flow in daily use
            val dueCount = (0..1).sumOf { state.levelCounts[it] ?: 0 }
            AppOutlinedButton(
                text = stringResource(R.string.start_quiz_due, dueCount),
                onClick = { onStartQuiz(true, false, false) },
                icon = painterResource(R.drawable.ic_flame),
                enabled = dueCount > 0,
            )
            // Fehler wiederholen: nur Fragen, die zuletzt falsch beantwortet wurden
            if (state.wrongCount > 0) {
                AppOutlinedButton(
                    text = stringResource(R.string.wrong_repeat, state.wrongCount),
                    onClick = { onStartQuiz(false, false, true) },
                    icon = painterResource(R.drawable.ic_delete),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalExtendedColors.current.error),
                )
            }
            AppOutlinedButton(
                text = stringResource(R.string.levels_questions),
                onClick = onShowLevels,
                icon = painterResource(R.drawable.ic_book),
            )
            AppOutlinedButton(
                text = stringResource(R.string.assign_collection),
                onClick = {
                    selectedCollectionId = state.currentCollectionId
                    showCollectionPicker = true
                },
                icon = painterResource(R.drawable.ic_folder_open),
            )
            AppOutlinedButton(
                text = stringResource(R.string.export_share),
                onClick = { showExportDialog = true },
                icon = painterResource(R.drawable.ic_share_variant),
            )
            AppOutlinedButton(
                text = stringResource(R.string.delete_set),
                onClick = { showDeleteChoice = true },
                icon = painterResource(R.drawable.ic_delete),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = LocalExtendedColors.current.error,
                ),
            )
        }
    }

    // dialog: choose export format (CSV = main format, Markdown = checkboxes) -> share sheet
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(stringResource(R.string.set_exportieren_2)) },
            text = { Text(stringResource(R.string.export_dialog_text, state.setName)) },
            confirmButton = {
                Column {
                    // Icons statt nur text (User-Wunsch 2026-11-28)
                    TextButton(onClick = {
                        showExportDialog = false
                        scope.launch {
                            viewModel.exportSet(SetExporter.Format.CSV)?.let { context.shareExportFile(it) }
                        }
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(R.drawable.ic_clipboard), contentDescription = null)
                            Text(stringResource(R.string.als_csv_datei_2))
                        }
                    }
                    TextButton(onClick = {
                        showExportDialog = false
                        scope.launch {
                            viewModel.exportSet(SetExporter.Format.MARKDOWN)?.let { context.shareExportFile(it) }
                        }
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(R.drawable.ic_book), contentDescription = null)
                            Text(stringResource(R.string.als_markdown_2))
                        }
                    }
                    TextButton(onClick = {
                        showExportDialog = false
                        onShowQr(state.setName) // show QR codes (local transfer); name for breadcrumb
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(R.drawable.ic_qr), contentDescription = null)
                            Text(stringResource(R.string.qr_codes_count, state.qrCodeCount))
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text(stringResource(R.string.abbrechen_2)) }
            },
        )
    }

    // dialog: collection assign (Radio-Auswahl, „Keine collection“ = null)
    if (showCollectionPicker) {
        AlertDialog(
            onDismissRequest = { showCollectionPicker = false },
            title = { Text(stringResource(R.string.sammlung_w_hlen_2)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedCollectionId == null,
                            onClick = { selectedCollectionId = null },
                        )
                        Text(stringResource(R.string.keine_sammlung_2))
                    }
                    state.collections.forEach { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedCollectionId == c.id,
                                onClick = { selectedCollectionId = c.id },
                            )
                            Text(c.name)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCollectionPicker = false
                        val id = selectedCollectionId
                        scope.launch { viewModel.assignCollection(id) }
                    },
                ) { Text(stringResource(R.string.zuordnen_2)) }
            },
            dismissButton = {
                TextButton(onClick = { showCollectionPicker = false }) { Text(stringResource(R.string.abbrechen_4)) }
            },
        )
    }

    // Schritt 1: whole Set or nur bestimmte L-Bereiche?
    if (showDeleteChoice) {
        AlertDialog(
            onDismissRequest = { showDeleteChoice = false },
            title = { Text(stringResource(R.string.set_l_schen_2)) },
            text = { Text(stringResource(R.string.delete_set_confirm, state.setName)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteChoice = false
                    scope.launch {
                        if (viewModel.deleteWholeSet()) onBack()
                    }
                }) { Text(stringResource(R.string.delete_whole_set), color = LocalExtendedColors.current.error) }
            },
            dismissButton = {
                Column {
                    TextButton(onClick = { showDeleteChoice = false; showLevelPicker = true }) {
                        Text(stringResource(R.string.nur_bestimmte_level_2))
                    }
                    TextButton(onClick = { showDeleteChoice = false }) { Text(stringResource(R.string.abbrechen_6)) }
                }
            },
        )
    }

    // Step 2: choose levels (checkboxes with count)
    if (showLevelPicker) {
        AlertDialog(
            onDismissRequest = { showLevelPicker = false },
            title = { Text(stringResource(R.string.welche_level_l_schen_2)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (level in 0 until LEVEL_COUNT) {
                        val count = state.levelCounts[level] ?: 0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = selectedLevels.contains(level),
                                onCheckedChange = { checked ->
                                    selectedLevels = if (checked) selectedLevels + level else selectedLevels - level
                                },
                            )
                            Text(stringResource(R.string.level_row, level, if (level == 0) stringResource(R.string.level_new_suffix) else "", count))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedLevels.isNotEmpty(),
                    onClick = {
                        showLevelPicker = false
                        scope.launch {
                            val n = viewModel.deleteLevels(selectedLevels.toList())
                            selectedLevels = emptySet()
                            if (n >= state.questionCount) onBack() // set is empty -> back
                        }
                    },
                ) { Text(stringResource(R.string.level_picker_delete), color = LocalExtendedColors.current.error) }
            },
            dismissButton = { TextButton(onClick = { showLevelPicker = false }) { Text(stringResource(R.string.abbrechen_8)) } },
        )
    }
}

/** Shares an exported file via the system share sheet (FileProvider URI, read-only). */
private fun Context.shareExportFile(file: File) {
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = if (file.extension == "csv") "text/csv" else "text/markdown"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(intent, "Set teilen"))
}
