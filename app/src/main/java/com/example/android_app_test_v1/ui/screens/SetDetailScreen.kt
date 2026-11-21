package com.example.android_app_test_v1.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.data.LEVEL_COUNT
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors
import com.example.android_app_test_v1.ui.SetDetailViewModel
import kotlinx.coroutines.launch

/**
 * Set-Detail: Name, Fragenanzahl, Level-Verteilung (L0..L4) + Aktionen:
 * Quiz starten, zweistufiges Löschen (ganzes Set ODER nur bestimmte L-Bereiche).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetDetailScreen(
    setId: String,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit,
    viewModel: SetDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showDeleteChoice by remember { mutableStateOf(false) }
    var showLevelPicker by remember { mutableStateOf(false) }
    var selectedLevels by remember { mutableStateOf(setOf<Int>()) }

    LaunchedEffect(setId) { viewModel.load(setId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.setName.ifBlank { "Set" }) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Zurück")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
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
            Text("${state.questionCount} Fragen geladen", style = MaterialTheme.typography.headlineSmall)

            Text("Level-Verteilung:", style = MaterialTheme.typography.titleMedium)
            LevelChips(state.levelCounts)

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onStartQuiz,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
                enabled = state.questionCount > 0,
            ) {
                Icon(painterResource(R.drawable.ic_play), contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("▶ Quiz starten")
            }
            OutlinedButton(
                onClick = { showDeleteChoice = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = LocalExtendedColors.current.error,
                ),
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("🗑️ Set löschen …")
            }
        }
    }

    // Schritt 1: ganzes Set oder nur bestimmte L-Bereiche?
    if (showDeleteChoice) {
        AlertDialog(
            onDismissRequest = { showDeleteChoice = false },
            title = { Text("Set löschen?") },
            text = { Text("„${state.setName}“ wirklich entfernen? Das kann nicht rückgängig gemacht werden.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteChoice = false
                    scope.launch {
                        if (viewModel.deleteWholeSet()) onBack()
                    }
                }) { Text("Ganzes Set löschen", color = LocalExtendedColors.current.error) }
            },
            dismissButton = {
                Column {
                    TextButton(onClick = { showDeleteChoice = false; showLevelPicker = true }) {
                        Text("Nur bestimmte Level …")
                    }
                    TextButton(onClick = { showDeleteChoice = false }) { Text("Abbrechen") }
                }
            },
        )
    }

    // Schritt 2: L-Bereiche auswählen (Checkboxen mit Anzahl)
    if (showLevelPicker) {
        AlertDialog(
            onDismissRequest = { showLevelPicker = false },
            title = { Text("Welche Level löschen?") },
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
                            Text("L$level${if (level == 0) " (neu)" else ""}: $count Frage(n)")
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
                            if (n >= (state.questionCount)) onBack() // Set ist leer -> zurück
                        }
                    },
                ) { Text("Ausgewählte löschen", color = LocalExtendedColors.current.error) }
            },
            dismissButton = { TextButton(onClick = { showLevelPicker = false }) { Text("Abbrechen") } },
        )
    }
}

/** Level-Chips (L0..L4) als gefüllte Tonal-Chips. */
@Composable
fun LevelChips(levelCounts: Map<Int, Int>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (level in 0 until LEVEL_COUNT) {
            val count = levelCounts[level] ?: 0
            androidx.compose.material3.AssistChip(
                onClick = {},
                label = { Text("L$level: $count", style = MaterialTheme.typography.labelLarge) },
                colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}
