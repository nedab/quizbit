package com.nedab.quizbit.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import com.nedab.quizbit.data.RemoteSets.RemoteSet
import com.nedab.quizbit.ui.MoreQuestionsViewModel
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch

/**
 * "Mehr Fragen …" screen (proper screen, not a popup – user request 2026-11-29):
 * sources (our GitHub community repo + custom GitHub raw sources) → categories → sets → download.
 * Supports ordered bulk download of a whole source/category with progress ("3/8").
 * Index/set fetches are capped + timeouted; path safety in the parser.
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
    var query by remember { mutableStateOf("") } // Suche im Repo-Browser (User 2026-11-29)
    var detailSet by remember { mutableStateOf<RemoteSet?>(null) } // Detailansicht pro Set (Info-Icon)

    // strings hoisted (callbacks are not @Composable)
    val loadedFmt = stringResource(R.string.online_loaded)
    val existsFmt = stringResource(R.string.online_exists)
    val onlineError = stringResource(R.string.online_error)
    val sourceAdded = stringResource(R.string.source_added)
    val sourcesLabel = stringResource(R.string.sources)
    val loadingText = stringResource(R.string.online_loading)
    val errorFmt = stringResource(R.string.error_fmt)
    // Download eines Sets (wird von SetList UND Detail-Dialog genutzt)
    val download: (RemoteSet) -> Unit = { set ->
        state.selectedSource?.let { src ->
            viewModel.importSet(src, set) { result ->
                scope.launch {
                    snackbar.showSnackbar(
                        when (result) {
                            "exists" -> existsFmt.format(set.name)
                            "error" -> onlineError
                            else -> loadedFmt.format(set.name, result.removePrefix("ok:").toInt())
                        }
                    )
                }
            }
        }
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
                // level 2: sets of one category
                state.selectedSource != null && state.selectedCategory != null -> {
                    val cat = state.selectedCategory!!
                    TextButton(onClick = { viewModel.selectCategory(null) }) {
                        Text("‹ " + stringResource(R.string.categories))
                    }
                    Text(categoryLabel(cat), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    SetList(
                        sets = viewModel.setsOf(cat),
                        loading = state.loading,
                        error = state.error,
                        errorFmt = errorFmt,
                        loadingText = loadingText,
                        onDownload = download,
                                onShowDetail = { detailSet = it },
                    )
                }
                // level 1: categories of the selected source
                state.selectedSource != null -> {
                    val src = state.selectedSource!!
                    TextButton(onClick = { viewModel.backToSources() }) { Text("‹ $sourcesLabel") }
                    Text(src.name, style = MaterialTheme.typography.titleMedium)
                    // Stand des Index (Datum) – lohnt sich eine erneute Suche?
                    val stand = state.indexStand
                    Text(
                        stringResource(R.string.index_stand, formatStand(stand)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // Sprachwahl als Oberkategorie (User 2026-11-29): oben über den Kategorien
                    if (viewModel.langs().size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            androidx.compose.material3.FilterChip(
                                selected = state.selectedLang == null,
                                onClick = { viewModel.selectLang(null) },
                                label = { Text(stringResource(R.string.lang_all)) },
                            )
                            viewModel.langs().forEach { lang ->
                                androidx.compose.material3.FilterChip(
                                    selected = state.selectedLang == lang,
                                    onClick = { viewModel.selectLang(lang) },
                                    label = { Text(lang.uppercase()) },
                                )
                            }
                        }
                    }
                    // Suchfeld: filtert alle Sets der Quelle (Name/Sprache), dann flache Liste
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.search_sets)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_settings), contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val filtered = if (query.isBlank()) null else viewModel.setsOf(null).filter {
                        it.name.contains(query, ignoreCase = true) || it.lang.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
                    }
                    when {
                        state.loading -> Text(loadingText)
                        state.error != null -> Text(errorFmt.format(state.error!!), color = LocalExtendedColors.current.error)
                        filtered != null -> {
                            if (filtered.isEmpty()) Text(stringResource(R.string.search_none))
                            else SetList(
                                sets = filtered,
                                loading = false, error = null, errorFmt = errorFmt, loadingText = loadingText,
                                onDownload = { set ->
                                    state.selectedSource?.let { src0 ->
                                        viewModel.importSet(src0, set) { result ->
                                            scope.launch {
                                                snackbar.showSnackbar(
                                                    when (result) {
                                                        "exists" -> existsFmt.format(set.name)
                                                        "error" -> onlineError
                                                        else -> loadedFmt.format(set.name, result.removePrefix("ok:").toInt())
                                                    }
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        }
                        else -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(viewModel.categories()) { c ->
                                    CategoryCard(
                                        label = categoryLabel(c),
                                        count = viewModel.setsOf(c).size,
                                        onClick = { viewModel.selectCategory(c) },
                                    )
                                }
                            }
                            // ordered bulk download of the whole source (index order), with progress
                            when {
                                state.downloadProgress != null -> {
                                    val p = state.downloadProgress!!.split("/")
                                    Text(stringResource(R.string.loading_progress, p[0].toInt(), p[1].toInt()))
                                }
                                state.downloadDone != null -> {
                                    val p = state.downloadDone!!.split("/")
                                    Text(
                                        stringResource(R.string.load_category_done, p[0].toInt(), p[1].toInt()),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                else -> AppOutlinedButton(
                                    text = stringResource(R.string.load_category) + " (${viewModel.setsOf(null).size})",
                                    onClick = { viewModel.loadCategoryOrdered(src, null) },
                                    icon = painterResource(R.drawable.ic_download),
                                )
                            }
                        }
                    }
                }
                // level 0: sources
                else -> {
                    Text(sourcesLabel, style = MaterialTheme.typography.titleMedium)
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
                                        if (source.custom) Text(source.baseUrl, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (source.custom) {
                                        IconButton(
                                            onClick = { viewModel.removeSource(source) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Icon(
                                                painterResource(R.drawable.ic_delete),
                                                contentDescription = stringResource(R.string.remove_source),
                                            )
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

    // Detailansicht eines Sets (Namensschema lesbar: Version/Niveau/QR/Fragen/Datei)
    if (detailSet != null) {
        val set = detailSet!!
        AlertDialog(
            onDismissRequest = { detailSet = null },
            title = { Text(stringResource(R.string.set_detail_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(set.name, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.set_lang, set.lang))
                    Text(stringResource(R.string.set_category, set.category))
                    Text(stringResource(R.string.set_questions, set.questions))
                    Text(stringResource(R.string.set_qr, set.qr))
                    Text(stringResource(R.string.set_version, set.version))
                    if (set.level != null) Text(stringResource(R.string.set_level, set.level))
                    Text(stringResource(R.string.set_file, set.file), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    detailSet = null
                    download(set)
                }) { Text(stringResource(R.string.download)) }
            },
            dismissButton = { TextButton(onClick = { detailSet = null }) { Text(stringResource(R.string.abbrechen)) } },
        )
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
                        scope.launch { snackbar.showSnackbar(sourceAdded) }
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
            Text(stringResource(R.string.cat_sets, count), style = MaterialTheme.typography.bodySmall)
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@Composable
private fun SetList(
    sets: List<RemoteSet>,
    loading: Boolean,
    error: String?,
    errorFmt: String,
    loadingText: String,
    onDownload: (RemoteSet) -> Unit,
    onShowDetail: (RemoteSet) -> Unit = {},
) {
    when {
        loading -> Text(loadingText)
        error != null -> Text(errorFmt.format(error), color = LocalExtendedColors.current.error)
        sets.isEmpty() -> Text(stringResource(R.string.online_empty))
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        // IconButton statt breitem Button – sonst frisst er die Zeilenbreite des Set-Namens (User-Bug 2026-11-29)
                        // Info-Icon: Detailansicht (Name, Version, Niveau, QR, Fragen, Datei – aus dem Namensschema lesbar)
                        IconButton(
                            onClick = { onShowDetail(set) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_info), contentDescription = stringResource(R.string.set_detail_title))
                        }
                        // Download-Icon mit abgehobenem Hintergrund (primaryContainer-Kreis)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, androidx.compose.foundation.shape.CircleShape)
                                .clickable(role = androidx.compose.ui.semantics.Role.Button) { onDownload(set) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_download),
                                contentDescription = stringResource(R.string.download) + ": " + set.name,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Localized category label (slug → string res, fallback = other). */
@Composable
private fun categoryLabel(slug: String): String {
    val last = slug.substringAfterLast('/') // Unterkategorien: "sprachen/englisch" -> "englisch"
    return when (last) {
    "allgemein" -> stringResource(R.string.cat_allgemein)
    "mathe" -> stringResource(R.string.cat_mathe)
    "geografie" -> stringResource(R.string.cat_geografie)
    "geschichte" -> stringResource(R.string.cat_geschichte)
    "natur" -> stringResource(R.string.cat_natur)
    "sprachen" -> stringResource(R.string.cat_sprachen)
    "alltag" -> stringResource(R.string.cat_alltag)
    "daz" -> stringResource(R.string.cat_daz)
    "chemie" -> stringResource(R.string.cat_chemie)
    "amateurfunk" -> stringResource(R.string.cat_amateurfunk)
    "physik" -> stringResource(R.string.cat_physik)
    "biologie" -> stringResource(R.string.cat_biologie)
    "hobbys" -> stringResource(R.string.cat_hobbys)
    "berufsschule" -> stringResource(R.string.cat_berufsschule)
    "informatik" -> stringResource(R.string.cat_informatik)
    "recht" -> stringResource(R.string.cat_recht)
    "feuerwehr" -> stringResource(R.string.cat_feuerwehr)
    "englisch" -> stringResource(R.string.cat_englisch)
    "franzoesisch" -> stringResource(R.string.cat_franzoesisch)
    else -> stringResource(R.string.cat_sonstiges)
    }
}

/** "lastModified|fetchedAtMs" -> menschenlesbares Datum (oder "unbekannt"). */
private fun formatStand(stand: String?): String {
    if (stand.isNullOrBlank()) return "unbekannt"
    val fetchedAt = stand.substringAfter('|').toLongOrNull() ?: return stand.substringBefore('|')
    val d = java.util.Date(fetchedAt)
    return java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()).format(d)
}
