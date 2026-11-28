package com.nedab.quizbit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

    LaunchedEffect(setId) { viewModel.load(setId) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SetEditorEvent.Saved -> {
                    snackbar.showSnackbar("✅ „${event.setName}“ gespeichert – ${event.count} Fragen")
                    onSaved()
                }
                is SetEditorEvent.Error -> snackbar.showSnackbar("❌ ${event.message}")
            }
        }
    }

    Scaffold(
        topBar = {
            QuizTopAppBar(
                title = if (setId == null) "Neues Set" else "Set bearbeiten",
                onBack = onBack,
                actions = {
                    TextButton(onClick = { viewModel.save() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.save), color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp).verticalScroll(rememberScrollState()),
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
                        q.options.forEachIndexed { j, opt ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RadioButton(
                                    selected = q.correctIndex == j,
                                    onClick = { viewModel.setCorrect(i, j) },
                                )
                                OutlinedTextField(
                                    value = opt,
                                    onValueChange = { viewModel.updateOption(i, j, it) },
                                    label = { Text(stringResource(R.string.option_x, 'A' + j)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
            AppButton(
                text = stringResource(R.string.add_question),
                onClick = { viewModel.addQuestion() },
                icon = painterResource(R.drawable.ic_plus),
            )
        }
    }
}
