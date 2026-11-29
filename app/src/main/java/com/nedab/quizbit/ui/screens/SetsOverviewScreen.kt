package com.nedab.quizbit.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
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
import androidx.compose.material3.OutlinedTextField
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
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.SetItem
import com.nedab.quizbit.ui.SetsOverviewUiState
import com.nedab.quizbit.ui.SetsOverviewViewModel
import com.nedab.quizbit.ui.SetsSortMode
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sets-overview (eigene subpage – the Start wird with the Zeit voll):
 * all sets, sortable by name / created / last used; "➕ new set" opens the editor.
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
    var query by remember { mutableStateOf("") } // Suche in den eigenen Sets (User 2026-11-29)

    Scaffold(
        topBar = {
            QuizTopAppBar(
                title = stringResource(R.string.all_sets),
                onBack = onBack,
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.sort))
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
                text = stringResource(R.string.new_set),
                onClick = onNewSet,
                icon = painterResource(R.drawable.ic_plus),
            )
            // Suchfeld über alle eigenen Sets (Name + Sammlung)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search_sets)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            val visible = if (query.isBlank()) state.sets else state.sets.filter {
                it.name.contains(query, ignoreCase = true) || (it.collectionName ?: "").contains(query, ignoreCase = true)
            }
            if (state.sets.isEmpty()) {
                Text(stringResource(R.string.empty_sets_overview), style = MaterialTheme.typography.bodyLarge)
            } else if (visible.isEmpty()) {
                Text(stringResource(R.string.search_none), style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(stringResource(R.string.sorted_by, state.sortMode.label()), style = MaterialTheme.typography.bodySmall)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(visible, key = { it.id }) { set ->
                        OverviewSetCard(set = set, onClick = { onSetClick(set) }, onEdit = { onEditSet(set.id) })
                    }
                }
            }
        }
    }
}

/** Eine Set-Karte in the overview with Bearbeiten-Button. */
@Composable
private fun OverviewSetCard(set: SetItem, onClick: () -> Unit, onEdit: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick, role = Role.Button),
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
                Icon(painterResource(R.drawable.ic_pencil), contentDescription = stringResource(R.string.edit_set))
            }
        }
    }
}

@Composable
private fun SetsSortMode.label(): String = when (this) {
    SetsSortMode.NAME -> stringResource(R.string.sort_name)
    SetsSortMode.CREATED -> stringResource(R.string.sort_created)
    SetsSortMode.LAST_USED -> stringResource(R.string.sort_last_used)
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))
