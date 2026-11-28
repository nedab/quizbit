package com.nedab.quizbit.ui.screens

import com.nedab.quizbit.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.data.LEVEL_COUNT
import com.nedab.quizbit.ui.SetLevelsViewModel
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors

/**
 * Level view of a set: tappable level chips (L0..L4) + the questions of the selected level
 * (text + options, correct one marked) – for looking up / checking on the phone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetLevelsScreen(
    setId: String,
    setName: String,
    onBack: () -> Unit,
    viewModel: SetLevelsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(setId) { viewModel.load(setId, setName) }

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.level_title, state.setName.ifBlank { setName }), onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (level in 0 until LEVEL_COUNT) {
                    val count = state.levelCounts[level] ?: 0
                    AssistChip(
                        onClick = { viewModel.selectLevel(level) },
                        label = { Text(stringResource(R.string.level_chip, level, count)) },
                        colors = if (state.selectedLevel == level) {
                            androidx.compose.material3.AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            androidx.compose.material3.AssistChipDefaults.assistChipColors()
                        },
                    )
                }
            }
            // topic filter chips (thema field of the questions); null = all topics
            if (state.themas.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = { viewModel.selectThema(null) },
                        label = { Text(stringResource(R.string.thema_all)) },
                        colors = if (state.selectedThema == null) {
                            androidx.compose.material3.AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            androidx.compose.material3.AssistChipDefaults.assistChipColors()
                        },
                    )
                    state.themas.forEach { thema ->
                        AssistChip(
                            onClick = { viewModel.selectThema(thema) },
                            label = { Text(thema) },
                            colors = if (state.selectedThema == thema) {
                                androidx.compose.material3.AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    labelColor = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                androidx.compose.material3.AssistChipDefaults.assistChipColors()
                            },
                        )
                    }
                }
            }
            if (state.questions.isEmpty()) {
                Text(stringResource(R.string.no_questions_in_level, state.selectedLevel), style = MaterialTheme.typography.bodyLarge)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.questions, key = { it.id }) { q ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(q.text, style = MaterialTheme.typography.titleMedium)
                                q.options.forEachIndexed { i, opt ->
                                    Text(
                                        text = stringResource(R.string.option_line, 'A' + i, opt, if (i == q.correctIndex) "  ✓" else ""),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (i == q.correctIndex) LocalExtendedColors.current.success else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
