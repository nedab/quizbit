package com.example.android_app_test_v1.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.ui.SetItem
import com.example.android_app_test_v1.ui.SetsOverviewUiState
import com.example.android_app_test_v1.ui.SetsOverviewViewModel
import com.example.android_app_test_v1.ui.SetsSortMode
import com.example.android_app_test_v1.ui.components.AppButton
import com.example.android_app_test_v1.ui.components.QuizTopAppBar
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sets-Übersicht (eigene Unterseite – der Start wird mit der Zeit voll):
 * alle Sets, sortierbar nach Name / Erstellt / Zuletzt genutzt; „➕ Neues Set" öffnet den Editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetsOverviewScreen(
    onBack: () -> Unit,
    onSetClick: (SetItem) -> Unit,
    onEditSet: (setId: String) -> Unit,
    onNewSet: () -> Unit,
    viewModel: SetsOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var sortMenuOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            QuizTopAppBar(
                title = "Alle Sets",
                onBack = onBack,
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = "Sortieren")
                        }
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            SetsSortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label()) },
                                    onClick = { sortMenuOpen = false; viewModel.setSortMode(mode) },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppButton(
                text = "Neues Set erstellen",
                onClick = onNewSet,
                icon = painterResource(R.drawable.ic_plus),
            )
            if (state.sets.isEmpty()) {
                Text("Noch keine Sets. Erstelle eines oder lade eine Datei.", style = MaterialTheme.typography.bodyLarge)
            } else {
                Text("Sortiert: ${state.sortMode.label()}", style = MaterialTheme.typography.bodySmall)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.sets, key = { it.id }) { set ->
                        OverviewSetCard(set = set, onClick = { onSetClick(set) }, onEdit = { onEditSet(set.id) })
                    }
                }
            }
        }
    }
}

/** Eine Set-Karte in der Übersicht mit Bearbeiten-Button. */
@Composable
private fun OverviewSetCard(set: SetItem, onClick: () -> Unit, onEdit: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ic_folder_open), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(set.name, style = MaterialTheme.typography.titleMedium)
                val meta = buildString {
                    append("${set.questionCount} Fragen")
                    if (set.lastUsedAt > 0) append(" · zuletzt ${formatDate(set.lastUsedAt)}")
                    else append(" · nie gespielt")
                }
                Text(meta, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(painterResource(R.drawable.ic_clipboard), contentDescription = "Set bearbeiten")
            }
        }
    }
}

private fun SetsSortMode.label(): String = when (this) {
    SetsSortMode.NAME -> "Name A–Z"
    SetsSortMode.CREATED -> "Erstellt (neueste zuerst)"
    SetsSortMode.LAST_USED -> "Zuletzt genutzt"
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Date(millis))
