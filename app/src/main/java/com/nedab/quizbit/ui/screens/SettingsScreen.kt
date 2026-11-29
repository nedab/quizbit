package com.nedab.quizbit.ui.screens

import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.heightIn
import android.content.Intent
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboardManager
import com.nedab.quizbit.ui.AppLinks
import com.nedab.quizbit.ui.components.QrCodeView
import kotlinx.coroutines.launch
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import com.nedab.quizbit.data.DarkMode
import com.nedab.quizbit.ui.theme.LocalExtendedColors
import com.nedab.quizbit.ui.SettingsViewModel
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.QuizTopAppBar

/**
 * menu/Settings-Screen: Dark Mode (system/light/dark, persistiert im DataStore –
 * the Theme reagiert sofort), Einstieg zu the collections and about & license (GPL-3.0).
 * Reachable via the ⋮ overflow menu in the top bar of the set list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onCollectionsClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }
    var showLinkQr by remember { mutableStateOf(false) }
    var showCsvHelp by remember { mutableStateOf(false) }
    var showOnlineConsent by remember { mutableStateOf(false) }
    var showOnlineSets by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val linkCopiedMsg = stringResource(R.string.link_copied)

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.settings), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DarkMode.entries.forEach { mode ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = state.darkMode == mode,
                            onClick = { viewModel.setDarkMode(mode) },
                        )
                        Text(mode.label())
                    }
                }
            }

            // round size: segmented buttons, selected = filled (shading) – user can estimate round time
            Text(stringResource(R.string.round_size), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.round_size_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.nedab.quizbit.data.ROUND_SIZE_OPTIONS.forEach { size ->
                    val selected = state.roundSize == size
                    androidx.compose.material3.FilterChip(
                        selected = selected,
                        onClick = { viewModel.setRoundSize(size) },
                        label = { Text(stringResource(R.string.round_size_option, size)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = if (selected) {
                            androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            androidx.compose.material3.FilterChipDefaults.filterChipColors()
                        },
                    )
                }
            }

            // primary color palette: tappable swatches (48 dp touch targets), selected = ring
            Text(stringResource(R.string.color_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val dark = androidx.compose.foundation.isSystemInDarkTheme()
                val selectedCd = stringResource(R.string.selected_cd)
                com.nedab.quizbit.ui.theme.AppPalettes.forEach { palette ->
                    val selected = state.colorScheme == palette.key
                    val name = stringResource(palette.titleRes)
                    val swatchColor = if (dark) palette.darkPrimary else palette.lightPrimary
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                viewModel.setColorScheme(palette.key)
                            }
                            .semantics {
                                contentDescription = name + (if (selected) ", $selectedCd" else "")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(40.dp)) {
                            drawCircle(color = swatchColor)
                        }
                        if (selected) {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }

            // Daily reminder at 18:00 (local notification; POST_NOTIFICATIONS runtime from Android 13)
            val context = LocalContext.current
            val notificationLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { granted -> if (granted) viewModel.setReminderEnabled(true) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Switch(
                    checked = state.reminderEnabled,
                    onCheckedChange = { on ->
                        if (on) {
                            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED
                            if (needsPermission) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else viewModel.setReminderEnabled(true)
                        } else {
                            viewModel.setReminderEnabled(false)
                        }
                    },
                )
                Text(stringResource(R.string.reminder_at, state.reminderHour), style = MaterialTheme.typography.bodyLarge)
                val hourDecCd = stringResource(R.string.reminder_hour_dec)
                val hourIncCd = stringResource(R.string.reminder_hour_inc)
                TextButton(
                    onClick = { viewModel.setReminderHour(state.reminderHour - 1) },
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = hourDecCd },
                ) { Text("−") }
                TextButton(
                    onClick = { viewModel.setReminderHour(state.reminderHour + 1) },
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = hourIncCd },
                ) { Text("+") }
            }

            Spacer(Modifier.height(8.dp))
            AppOutlinedButton(
                text = stringResource(R.string.manage_collections),
                onClick = onCollectionsClick,
                icon = painterResource(R.drawable.ic_folder_open),
            )
            AppOutlinedButton(
                text = stringResource(R.string.about_license),
                onClick = { showAbout = true },
                icon = painterResource(R.drawable.ic_info),
            )

            // CSV template help: what a CSV file looks like when created on a PC + copy template
            AppOutlinedButton(
                text = stringResource(R.string.csv_help),
                onClick = { showCsvHelp = true },
                icon = painterResource(R.drawable.ic_clipboard),
            )

            // community sets online (GitHub) – only after explicit consent, otherwise the app stays offline
            AppOutlinedButton(
                text = stringResource(R.string.online_sets),
                onClick = {
                    if (state.onlineSetsConsent) { showOnlineSets = true; viewModel.loadOnlineSets() }
                    else showOnlineConsent = true
                },
                icon = painterResource(R.drawable.ic_upload),
            )

            // share & links: copy repo/wiki link, recommend the app (share sheet), link as QR code
            Text(stringResource(R.string.share_section), style = MaterialTheme.typography.titleMedium)
            AppOutlinedButton(
                text = stringResource(R.string.copy_repo),
                onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(AppLinks.REPO_URL))
                    scope.launch { snackbar.showSnackbar(linkCopiedMsg) }
                },
                icon = painterResource(R.drawable.ic_clipboard),
            )
            AppOutlinedButton(
                text = stringResource(R.string.copy_wiki),
                onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(AppLinks.WIKI_URL))
                    scope.launch { snackbar.showSnackbar(linkCopiedMsg) }
                },
                icon = painterResource(R.drawable.ic_book),
            )
            val recommendText = stringResource(R.string.share_app_text, AppLinks.RELEASES_URL)
            val recommendTitle = stringResource(R.string.recommend_title)
            AppOutlinedButton(
                text = stringResource(R.string.recommend_app),
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, recommendText)
                    }
                    context.startActivity(Intent.createChooser(intent, recommendTitle))
                },
                icon = painterResource(R.drawable.ic_share_variant),
            )
            AppOutlinedButton(
                text = stringResource(R.string.link_qr),
                onClick = { showLinkQr = true },
                icon = painterResource(R.drawable.ic_qr),
            )

            // badges (derived from global stats; earned = full color, locked = dimmed)
            Text(stringResource(R.string.badges_title), style = MaterialTheme.typography.titleMedium)
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.badges.forEach { badge ->
                    androidx.compose.material3.SuggestionChip(
                        onClick = { },
                        enabled = false,
                        icon = {
                            Icon(
                                painterResource(badge.iconRes),
                                contentDescription = null,
                                modifier = Modifier.alpha(if (badge.earned) 1f else 0.4f),
                            )
                        },
                        label = {
                            Text(
                                stringResource(badge.titleRes),
                                modifier = Modifier.alpha(if (badge.earned) 1f else 0.4f),
                            )
                        },
                    )
                }
            }

            // version + build-Nr. direkt visible (User-Wunsch 2026-11-27: menu soll version/build zeigen)
            val (versionName, buildNr) = remember { packageVersion(context) }
            Text(
                text = stringResource(R.string.version_build, versionName, buildNr),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }

    // dialog: CSV format help with copyable template (assets/vorlage.csv) – for creating sets on a PC
    if (showCsvHelp) {
        val template = remember {
            runCatching { context.assets.open("vorlage.csv").bufferedReader().use { it.readText() } }
                .getOrElse { "" }
        }
        val templateCopiedMsg = stringResource(R.string.template_copied)
        val shareTemplateTitle = stringResource(R.string.share_template_title)
        AlertDialog(
            onDismissRequest = { showCsvHelp = false },
            title = { Text(stringResource(R.string.csv_help_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.csv_help_body), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        template,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                            .padding(8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(template))
                    scope.launch { snackbar.showSnackbar(templateCopiedMsg) }
                    showCsvHelp = false
                }) { Text(stringResource(R.string.copy_template)) }
            },
            dismissButton = {
                Column(horizontalAlignment = Alignment.End) {
                    // share the template as a real .csv file (mail / Drive / …) to fill it in on a PC
                    TextButton(onClick = {
                        val out = java.io.File(context.cacheDir, "export").apply { mkdirs() }
                            .let { java.io.File(it, "vorlage.csv") }
                        out.writeText(template)
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            context, "${context.packageName}.fileprovider", out,
                        )
                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(android.content.Intent.createChooser(
                            shareIntent, shareTemplateTitle))
                        showCsvHelp = false
                    }) { Text(stringResource(R.string.share_template)) }
                    TextButton(onClick = { showCsvHelp = false }) { Text(stringResource(R.string.abbrechen)) }
                }
            },
        )
    }

    // consent dialog: loading the set list from GitHub needs internet – only with explicit consent
    if (showOnlineConsent) {
        AlertDialog(
            onDismissRequest = { showOnlineConsent = false },
            title = { Text(stringResource(R.string.online_consent_title)) },
            text = { Text(stringResource(R.string.online_consent_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setOnlineSetsConsent(true)
                    showOnlineConsent = false
                    showOnlineSets = true
                    viewModel.loadOnlineSets()
                }) { Text(stringResource(R.string.online_consent_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showOnlineConsent = false }) { Text(stringResource(R.string.abbrechen)) }
            },
        )
    }

    // dialog: scrollable list of community sets, grouped by category (loaded from GitHub after consent)
    if (showOnlineSets) {
        val onlineErrorFmt = stringResource(R.string.error_fmt)
        val loadedFmt = stringResource(R.string.online_loaded)
        val existsFmt = stringResource(R.string.online_exists)
        AlertDialog(
            onDismissRequest = { showOnlineSets = false },
            title = { Text(stringResource(R.string.online_sets)) },
            text = {
                when {
                    state.onlineLoading -> Text(stringResource(R.string.online_loading))
                    state.onlineError != null -> Text(onlineErrorFmt.format(state.onlineError!!))
                    state.onlineSets.isEmpty() -> Text(stringResource(R.string.online_empty))
                    else -> {
                        val catLabel: @Composable (String) -> String = { slug ->
                            when (slug) {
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
                        }
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier.heightIn(max = 480.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val grouped = state.onlineSets.groupBy { it.category }
                            grouped.toSortedMap().forEach { (cat, sets) ->
                                item { Text(catLabel(cat), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                                items(sets, key = { it.file }) { set ->
                                    androidx.compose.material3.Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = androidx.compose.material3.CardDefaults.cardColors(
                                            containerColor = LocalExtendedColors.current.card,
                                        ),
                                        onClick = {
                                            viewModel.importOnlineSet(set) { result ->
                                                scope.launch {
                                                    when {
                                                        result.startsWith("ok\n") -> {
                                                            val parts = result.removePrefix("ok\n").split("\n")
                                                            snackbar.showSnackbar(loadedFmt.format(parts[0], parts[1].toInt()))
                                                            viewModel.loadOnlineSets() // Liste aktualisieren (User-BUG 2026-11-28)
                                                        }
                                                        result.startsWith("exists\n") ->
                                                            snackbar.showSnackbar(existsFmt.format(result.removePrefix("exists\n")))
                                                        else -> snackbar.showSnackbar(onlineErrorFmt.format(result.removePrefix("error\n")))
                                                    }
                                                }
                                            }
                                        },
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
                                            Icon(painterResource(R.drawable.ic_upload), contentDescription = null)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOnlineSets = false }) { Text(stringResource(R.string.ok)) }
            },
        )
    }

    // dialog: repo link as QR code (shareable by scanning – works offline, no account)
    if (showLinkQr) {
        AlertDialog(
            onDismissRequest = { showLinkQr = false },
            title = { Text(stringResource(R.string.link_qr_title)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    QrCodeView(content = AppLinks.RELEASES_URL, modifier = Modifier.size(220.dp))
                    Text(AppLinks.RELEASES_URL, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLinkQr = false }) { Text(stringResource(R.string.ok)) }
            },
        )
    }
}

/** Anzeigetext eines DarkMode-Werts (UI-text stays here im Screen, not im Datenmodell). */
@Composable
private fun DarkMode.label(): String = when (this) {
    DarkMode.SYSTEM -> stringResource(R.string.system)
    DarkMode.LIGHT -> stringResource(R.string.light)
    DarkMode.DARK -> stringResource(R.string.dark)
}

/** Liest VersionName + build-Nr. (versionCode) from dem PackageManager. */
private fun packageVersion(context: Context): Pair<String, Long> {
    return try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        val build = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()
        (info.versionName ?: "1.0") to build
    } catch (e: Exception) {
        "1.0" to 1L
    }
}

/** dialog „about & license“: app name, version + build, Offline-Hinweis, GPL-3.0. */
@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val (versionName, buildNr) = remember { packageVersion(context) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.quizbit_2)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.about_text, versionName, buildNr))
                Text(
                    stringResource(R.string.about_early),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                // QR of the repo link – scannable share, offline, no account (user request 2026-11-28)
                QrCodeView(content = AppLinks.RELEASES_URL, modifier = Modifier.size(150.dp))
                Text(AppLinks.RELEASES_URL, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok_2)) }
        },
    )
}
