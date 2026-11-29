package com.nedab.quizbit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.SetEditorEvent
import com.nedab.quizbit.ui.SetEditorViewModel
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch

/**
 * Set editor: create/edit a set directly on the phone (viral for young users – no PC needed).
 * Name + questions (text, 3 options, richtige per Radio). „save" legt an or ersetzt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetEditorScreen(
    setId: String?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SetEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // format strings hoisted (LaunchedEffect is not @Composable)
    val savedFmt = stringResource(R.string.saved_fmt)
    val okLabel = stringResource(R.string.ok)
    val errorFmt = stringResource(R.string.error_fmt)

    var showDelete by remember { mutableStateOf(false) }
    LaunchedEffect(setId) { viewModel.load(setId) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SetEditorEvent.Saved -> {
                    snackbar.showSnackbar(savedFmt.format(event.setName, event.count))
                    onSaved()
                }
                is SetEditorEvent.Error -> snackbar.showSnackbar(errorFmt.format(event.message), duration = androidx.compose.material3.SnackbarDuration.Long, actionLabel = okLabel)
            }
        }
    }

    Scaffold(
        topBar = {
            QuizTopAppBar(
                title = if (setId == null) stringResource(R.string.new_set_editor) else stringResource(R.string.edit_set_title),
                onBack = onBack,
                actions = {
                    if (setId != null) {
                        // Löschen direkt im Editor möglich (User 2026-11-29: nicht nur ganz unten im Set-Detail)
                        IconButton(onClick = { showDelete = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.delete_set_editor), tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    TextButton(onClick = { viewModel.save() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.save), color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        // "Frage hinzufügen" gepinnt unten (48+ dp) – immer erreichbar, auch mit offener Tastatur
        bottomBar = {
            AppButton(
                text = stringResource(R.string.add_question),
                onClick = { viewModel.addQuestion() },
                icon = painterResource(R.drawable.ic_plus),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        },
    ) { innerPadding ->
        Column(
            // scrollbarer Inhalt; imePadding schiebt das aktive Feld über die Tastatur (User-TODO 2026-11-28)
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = { viewModel.setName(it) },
                label = { Text(stringResource(R.string.set_name_4)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            // set size in QR codes (user todo 2026-11-28): >1 code = too big for a simple QR share
            if (state.qrCodeCount > 0) {
                Text(
                    text = if (state.qrCodeCount == 1) {
                        stringResource(R.string.qr_shareable_one)
                    } else {
                        stringResource(R.string.qr_too_big, state.qrCodeCount)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.qrCodeCount == 1) LocalExtendedColors.current.success
                            else MaterialTheme.colorScheme.secondary,
                )
            }
            state.questions.forEachIndexed { i, q ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.question_n, i + 1), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.removeQuestion(i) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.delete_question),
                                    tint = LocalExtendedColors.current.error)
                            }
                        }
                        OutlinedTextField(
                            value = q.text,
                            onValueChange = { viewModel.updateText(i, it) },
                            label = { Text(stringResource(R.string.fragetext_2)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // hint: FIRST option is the correct answer – options get shuffled in the quiz anyway
                        // (user request 2026-11-28: radio buttons confused, removed)
                        Text(
                            stringResource(R.string.editor_correct_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        q.options.forEachIndexed { j, opt ->
                            OutlinedTextField(
                                value = opt,
                                onValueChange = { viewModel.updateOption(i, j, it) },
                                label = { Text(stringResource(R.string.option_x, 'A' + j) + if (j == 0) " ✓" else "") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    // Sicherheitsabfrage vor dem Löschen (nur beim Bearbeiten eines vorhandenen Sets)
    if (showDelete && setId != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.delete_set_editor)) },
            text = { Text(stringResource(R.string.editor_delete_confirm, state.name.ifBlank { "?" })) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    scope.launch {
                        if (viewModel.deleteWholeSet()) onBack()
                    }
                }) { Text(stringResource(R.string.delete), color = LocalExtendedColors.current.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.abbrechen)) }
            },
        )
    }
}
