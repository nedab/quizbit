package com.nedab.quizbit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import kotlinx.coroutines.launch
import com.nedab.quizbit.ui.ProfilesViewModel
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors

/**
 * Guests & arcade leaderboard (user feature 2026-11-29): local profiles, each with its own
 * round scores; ranking with 🥇🥈🥉 like arcade games – parents vs. kids on one device.
 * Everything local, deletable, no accounts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    onBack: () -> Unit,
    viewModel: ProfilesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<com.nedab.quizbit.data.ProfileEntity?>(null) }

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.guests_title), onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.guests_hint), style = MaterialTheme.typography.bodyMedium)

            // active guest
            val activeName = state.profiles.firstOrNull { it.id == state.activeProfileId }?.name
            Text(
                if (activeName != null) stringResource(R.string.active_guest, activeName)
                else stringResource(R.string.no_guest),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            // guest list (radio = active)
            if (state.profiles.isEmpty()) {
                Text(stringResource(R.string.profile_empty))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(state.profiles, key = { it.id }) { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = p.id == state.activeProfileId,
                                onClick = { viewModel.switchProfile(p.id) },
                            )
                            Text(p.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            IconButton(
                                onClick = { renameTarget = p },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(painterResource(R.drawable.ic_pencil), contentDescription = stringResource(R.string.rename_guest))
                            }
                            IconButton(
                                onClick = { deleteTarget = p.id },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_delete),
                                    contentDescription = stringResource(R.string.delete_guest_cd, p.name),
                                    tint = LocalExtendedColors.current.error,
                                )
                            }
                        }
                    }
                }
            }
            AppOutlinedButton(
                text = stringResource(R.string.add_guest),
                onClick = { showAdd = true },
                icon = painterResource(R.drawable.ic_plus),
            )

            // arcade leaderboard
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.leaderboard), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                // Rangliste als Retro-Arcade-Bild teilen (User 2026-11-30)
                val lbShareTitle = stringResource(R.string.leaderboard_share)
                IconButton(
                    onClick = {
                        scope.launch {
                            val file = com.nedab.quizbit.ui.LeaderboardImage.render(context, state.leaderboard)
                            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(android.content.Intent.createChooser(intent, lbShareTitle))
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_share_variant), contentDescription = stringResource(R.string.leaderboard_share))
                }
            }
            Text(stringResource(R.string.scoring_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (state.leaderboard.isEmpty()) {
                Text(stringResource(R.string.profile_empty))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.leaderboard, key = { it.row.profileId }) { entry ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (entry.row.profileId == state.activeProfileId)
                                    MaterialTheme.colorScheme.primaryContainer
                                else LocalExtendedColors.current.card,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(entry.medalOrRank, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                Column(modifier = Modifier.weight(3f)) {
                                    Text(entry.row.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        stringResource(R.string.points, entry.row.points) + " · " + stringResource(R.string.rounds, entry.row.rounds) + " · " + stringResource(R.string.best_pct, entry.row.bestPct),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // add guest dialog
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.add_guest)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.guest_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { viewModel.addProfile(name); showAdd = false },
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text(stringResource(R.string.abbrechen)) }
            },
        )
    }

    // rename dialog
    if (renameTarget != null) {
        var name by remember { mutableStateOf(renameTarget!!.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.rename_guest)) },
            text = {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(stringResource(R.string.guest_name_new)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    viewModel.renameProfile(renameTarget!!.id, name); renameTarget = null
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.abbrechen)) } },
        )
    }

    // delete confirm
    if (deleteTarget != null) {
        val name = state.profiles.firstOrNull { it.id == deleteTarget }?.name ?: ""
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.guest_delete_confirm, name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProfile(deleteTarget!!)
                    deleteTarget = null
                }) { Text(stringResource(R.string.delete), color = LocalExtendedColors.current.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.abbrechen)) }
            },
        )
    }
}
