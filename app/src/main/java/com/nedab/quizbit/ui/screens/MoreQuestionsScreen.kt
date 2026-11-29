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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.MoreQuestionsViewModel
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch

/**
 * "Mehr Fragen …" screen (proper screen, not a popup – user request 2026-11-29):
 * sources (our GitHub community repo + custom GitHub raw sources) → categories → sets → download.
 * Everything is read-only browsing + explicit download; index/set fetches are capped + timeouted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreQuestionsScreen(
    onBack: () -> Unit,
    viewModel: MoreQuestionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAddSource by remember { mutableStateOf(false) }

    // snackbar messages from imports
    val loadedFmt = stringResource(R.string.online_loaded)
    LaunchedEffect(Unit) {
        // events would be cleaner; here we poll the one-shot message via import callback below
    }

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.more_questions), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                // level 2: sets of a category
                state.selectedSource != null && state.selectedCategory != null -> {
                    TextButton(onClick = { viewModel.selectCategory(null) }) {
                        Text("‹ " + stringResource(R.string.categories))
                    }
                    Text(
                        categoryLabel(state.selectedCategory!!),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SetList(
                        sets = viewModel.setsOf(state.selectedCategory),
                        loading = state.loading,
                        error = state.error,
                        onDownload = { set ->
                            state.selectedSource?.let { src ->
                                viewModel.importSet(src, set) { result ->
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            when (result) {
                                                "exists" -> stringResource(R.string.online_exists, set.name)
                                                "error" -> stringResource(R.string.online_error)
                                                else -> loadedFmt.format(set.name, result.removePrefix("ok:").toInt())
                                            }
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
                // level 1: categories of the selected source
                state.selectedSource != null -> {
                    TextButton(onClick = {
                        viewModel.selectCategory(null)
                        // back to sources: clear selection
                    }) { Text("‹ " + stringResource(R.string.sources)) }
                    // "back to sources" also clears source:
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(state.selectedSource.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    }
                    if (state.loading) {
                        Text(stringResource(R.string.online_loading))
                    } else if (state.error != null) {
                        Text(stringResource(R.string.error_fmt, state.error!!), color = LocalExtendedColors.current.error)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(viewModel.categories()) { cat ->
                                CategoryCard(
                                    label = categoryLabel(cat),
                                    count = viewModel.setsOf(cat).size,
                                    onClick = { viewModel.selectCategory(cat) },
                                )
                            }
                        }
                    }
                }
                // level 0: sources
                else -> {
                    Text(stringResource(R.string.sources), style = MaterialTheme.typography.titleMedium)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.sources, key = { it.baseUrl }) { source ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
                                onClick = { viewModel.selectSource(source) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(painterResource(R.drawable.ic_language), contentDescription = null)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(source.name, style = MaterialTheme.typography.bodyLarge)
                                        if (source.custom) {
                                            Text(source.baseUrl, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (source.custom) {
                                        IconButton(
                                            onClick = { viewModel.removeSource(source) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.remove_source))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    AppOutlinedButton(
                        text = stringResource(R.string.source_add),
                        onClick = { showAddSource = true },
                        icon = painterResource(R.drawable.ic_plus),
                    )
                }
            }
        }
    }

    // dialog: add custom source (URL validated in the VM)
    if (showAddSource) {
        var url by remember { mutableStateOf("") }
        var invalid by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddSource = false },
            title = { Text(stringResource(R.string.source_add)) },
            text = {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; invalid = false },
                    label = { Text(stringResource(R.string.source_url_hint)) },
                    singleLine = true,
                    isError = invalid,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (viewModel.addCustomSource(url)) {
                        showAddSource = false
                        scope.launch { snackbar.showSnackbar(stringResource(R.string.source_added)) }
                    } else {
                        invalid = true
                    }
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSource = false }) { Text(stringResource(R.string.abbrechen)) }
            },
        )
    }
}

@Composable
private fun CategoryCard(label: String, count: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.online_questions, count), style = MaterialTheme.typography.bodySmall)
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@Composable
private fun SetList(
    sets: List<com.nedab.quizbit.data.RemoteSets.RemoteSet>,
    loading: Boolean,
    error: String?,
    onDownload: (com.nedab.quizbit.data.RemoteSets.RemoteSet) -> Unit,
) {
    if (loading) {
        Text(stringResource(R.string.online_loading))
        return
    }
    if (error != null) {
        Text(stringResource(R.string.error_fmt, error), color = LocalExtendedColors.current.error)
        return
    }
    if (sets.isEmpty()) {
        Text(stringResource(R.string.online_empty))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(sets, key = { it.file }) { set ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(set.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${set.lang} · " + stringResource(R.string.online_questions, set.questions) + " · " + stringResource(R.string.online_qr, set.qr),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppOutlinedButton(
                        text = stringResource(R.string.download),
                        onClick = { onDownload(set) },
                        icon = painterResource(R.drawable.ic_upload),
                    )
                }
            }
        }
    }
}

/** Localized category label (slug → string res, fallback = slug). */
@Composable
private fun categoryLabel(slug: String): String = when (slug) {
    "allgemein" -> stringResource(R.string.cat_allgemein)
    "mathe" -> stringResource(R.string.cat_mathe)
    "geografie" -> stringResource(R.string.cat_geografie)
    "geschichte" -> stringResource(R.string.cat_geschichte)
    "natur" -> stringResource(R.string.cat_natur)
    "sprachen" -> stringResource(R.string.cat_sprachen)
    "alltag" -> stringResource(R.string.cat_alltag)
    "daz" -> stringResource(R.string.cat_daz)
    "chemie" -> stringResource(R.string.cat_chemie)
    else -> stringResource(R.string.cat_sonstiges)
}
