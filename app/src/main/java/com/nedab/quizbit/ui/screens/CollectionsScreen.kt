package com.nedab.quizbit.ui.screens

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.CollectionItemWithCount
import com.nedab.quizbit.ui.CollectionsEvent
import com.nedab.quizbit.ui.CollectionsUiState
import com.nedab.quizbit.ui.CollectionsViewModel
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors

/**
 * collections-Screen: alle collections with Set-count. Anlegen (➕), delete (with
 * confirmation – sets remain) and tapping a collection opens
 * the entsprechend gefilterte Setliste.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsScreen(
    onBack: () -> Unit,
    onOpenCollection: (CollectionItemWithCount) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CollectionItemWithCount?>(null) }

    // events as snackbars – format strings hoisted via stringResource (LaunchedEffect isn't @Composable)
    val createdFmt = stringResource(R.string.created_fmt)
    val okLabel = stringResource(R.string.ok)
    val existsFmt = stringResource(R.string.already_exists_fmt)
    val deletedFmt = stringResource(R.string.collection_deleted)
    val errorFmt = stringResource(R.string.error_fmt)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CollectionsEvent.Created -> snackbar.showSnackbar(createdFmt.format(event.name))
                is CollectionsEvent.AlreadyExists -> snackbar.showSnackbar(existsFmt.format(event.name))
                is CollectionsEvent.Deleted -> snackbar.showSnackbar(deletedFmt.format(event.name))
                is CollectionsEvent.Error -> snackbar.showSnackbar(errorFmt.format(event.message), duration = androidx.compose.material3.SnackbarDuration.Long, actionLabel = okLabel)
            }
        }
    }

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.collections_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.collections_hint),
                style = MaterialTheme.typography.bodyLarge,
            )
            when (val s = state) {
                is CollectionsUiState.Loading -> Text(stringResource(R.string.lade_2), style = MaterialTheme.typography.bodyLarge)
                is CollectionsUiState.Error -> Text(stringResource(R.string.error_fmt, s.message), color = LocalExtendedColors.current.error)
                is CollectionsUiState.Success -> {
                    if (s.collections.isEmpty()) {
                        Text(stringResource(R.string.empty_collections), style = MaterialTheme.typography.bodyLarge)
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(s.collections, key = { it.id }) { collection ->
                                CollectionCard(
                                    collection = collection,
                                    onClick = { onOpenCollection(collection) },
                                    onDelete = { deleteTarget = collection },
                                )
                            }
                        }
                    }
                }
            }
            AppButton(
                text = stringResource(R.string.new_collection_btn),
                onClick = { showCreateDialog = true },
                icon = painterResource(R.drawable.ic_plus),
            )
        }
    }

    // dialog: neue collection anlegen (Name eingeben)
    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(R.string.neue_sammlung_2)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.name_z_b_schule_2)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        showCreateDialog = false
                        viewModel.createCollection(name)
                    },
                ) { Text(stringResource(R.string.anlegen_2)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.abbrechen_10)) }
            },
        )
    }

    // confirmation before deleting a collection
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.sammlung_l_schen_2)) },
            text = { Text(stringResource(R.string.delete_collection_text, target.name, target.setCount)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        viewModel.deleteCollection(target.id, target.name)
                    },
                ) { Text(stringResource(R.string.delete), color = LocalExtendedColors.current.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.abbrechen_12)) }
            },
        )
    }
}

/** Eine collection als Karte (touch target mind. 48 dp). */
@Composable
private fun CollectionCard(
    collection: CollectionItemWithCount,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick, role = Role.Button),
        colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_folder_open),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(collection.name, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.set_count_fmt, collection.setCount), style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.delete_collection_cd, collection.name),
                    tint = LocalExtendedColors.current.error,
                )
            }
        }
    }
}
