package com.nedab.quizbit.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nedab.quizbit.R
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import androidx.navigation3.runtime.NavKey
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme
import com.nedab.quizbit.ui.navigation.Collections
import com.nedab.quizbit.ui.navigation.QrScan
import com.nedab.quizbit.ui.navigation.QrShow
import com.nedab.quizbit.ui.navigation.Quiz
import com.nedab.quizbit.ui.navigation.SetDetail
import com.nedab.quizbit.ui.navigation.SetsOverview
import com.nedab.quizbit.ui.navigation.SetEditor
import com.nedab.quizbit.ui.navigation.SetLevels
import com.nedab.quizbit.ui.navigation.SetsList
import com.nedab.quizbit.ui.navigation.Settings
import com.nedab.quizbit.ui.navigation.Summary

/**
 * Breadcrumb-Leiste (how the Adressleiste im Browser): zeigt the aktuellen path durch the App
 * („Meine Sets › Mathe LaTeX › Quiz“) and allow jumping back to a level with one tap.
 * Die last (current) level ist fett hervorgehoben and not klickbar.
 * Blendet sich auf dem Start-Screen from (nur a level).
 */
@Composable
fun BreadcrumbBar(
    backStack: List<NavKey>,
    onNavigateTo: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (backStack.size <= 1) return // start screen: no breadcrumbs needed
    // aktiver Gast immer sichtbar (User 2026-11-30): Name rechts in der Leiste
    val guestVm: com.nedab.quizbit.ui.ProfilesViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    val guestState by guestVm.uiState.collectAsStateWithLifecycle()
    val guestName: String? = guestState.profiles.firstOrNull { it.id == guestState.activeProfileId }?.name
    val scrollState = rememberScrollState()
    // auto-scroll to the end so the CURRENT crumb is always visible (long set names would push it off-screen)
    LaunchedEffect(backStack.lastOrNull()) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }
    // card frame (border + slight inset) so the tappable crumbs read as a control, like everywhere else
    androidx.compose.material3.Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        shape = MaterialTheme.shapes.medium,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            backStack.forEachIndexed { index, key ->
                if (index > 0) {
                    // separator as icon (instead of text "›")
                    Icon(
                        painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val label = breadcrumbLabel(key)
                if (index == backStack.lastIndex) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp), // long names ellipsize instead of overflowing
                    )
                } else {
                    val backCd = stringResource(R.string.back_to, label)
                    TextButton(
                        onClick = { onNavigateTo(index) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = backCd },
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 160.dp),
                        )
                    }
                }
            }
            if (guestName != null) {
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.SuggestionChip(
                    onClick = {}, enabled = false,
                    label = { Text(stringResource(R.string.guest_active, guestName!!)) },
                )
            }
        }
    }
}

/** Breadcrumb text: either a concrete name (set/collection) or a string resource (localized). */
sealed interface BreadcrumbText {
    data class Name(val value: String) : BreadcrumbText
    data class Res(val resId: Int) : BreadcrumbText
}

/**
 * Pure mapping NavKey -> breadcrumb text (unknown -> generic page label) – unit-testable
 * without Compose; raw IDs/toString are never shown.
 */
fun breadcrumbText(key: NavKey): BreadcrumbText = when (key) {
    is SetsList -> key.collectionName?.let { BreadcrumbText.Name(it) } ?: BreadcrumbText.Res(R.string.my_sets)
    is Collections -> BreadcrumbText.Res(R.string.collections_title)
    is SetDetail -> BreadcrumbText.Name(key.setName.ifBlank { "" }).takeIf { it.value.isNotBlank() } ?: BreadcrumbText.Res(R.string.set_fallback)
    is Quiz -> BreadcrumbText.Res(R.string.quiz_title)
    is Summary -> BreadcrumbText.Res(R.string.summary_title)
    is Settings -> BreadcrumbText.Res(R.string.settings)
    is QrShow -> key.setName.takeIf { it.isNotBlank() }?.let { BreadcrumbText.Name(it) } ?: BreadcrumbText.Res(R.string.qr_share_fallback)
    is QrScan -> BreadcrumbText.Res(R.string.qr_scan_title)
    is SetsOverview -> BreadcrumbText.Res(R.string.all_sets)
    is SetEditor -> if (key.setId != null) BreadcrumbText.Res(R.string.edit_set_title) else BreadcrumbText.Res(R.string.new_set)
    is SetLevels -> key.setName.takeIf { it.isNotBlank() }?.let { BreadcrumbText.Name(it) } ?: BreadcrumbText.Res(R.string.levels_questions)
    else -> BreadcrumbText.Res(R.string.page_fallback)
}

/** Display name of a NavKey level for the breadcrumb (resolves [BreadcrumbText.Res] via stringResource). */
@Composable
fun breadcrumbLabel(key: NavKey): String = when (val t = breadcrumbText(key)) {
    is BreadcrumbText.Name -> t.value
    is BreadcrumbText.Res -> stringResource(t.resId)
}

// ---- Previews: light, dark, large system font ----

@Preview(name = "BreadcrumbBar hell")
@Preview(name = "BreadcrumbBar dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "BreadcrumbBar große Schrift", fontScale = 1.5f)
@Composable
private fun BreadcrumbBarPreview() {
    Androidapptestv1Theme {
        BreadcrumbBar(
            backStack = listOf(SetsList(), SetDetail("1", "Mathe LaTeX"), Quiz("1")),
            onNavigateTo = {},
        )
    }
}
