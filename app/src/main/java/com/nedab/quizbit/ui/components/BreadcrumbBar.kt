package com.nedab.quizbit.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.nedab.quizbit.ui.navigation.SetsList
import com.nedab.quizbit.ui.navigation.Settings
import com.nedab.quizbit.ui.navigation.Summary

/**
 * Breadcrumb-Leiste (wie die Adressleiste im Browser): zeigt den aktuellen Pfad durch die App
 * („Meine Sets › Mathe LaTeX › Quiz“) und erlaubt per Klick das Zurückspringen auf eine Ebene.
 * Die letzte (aktuelle) Ebene ist fett hervorgehoben und nicht klickbar.
 * Blendet sich auf dem Start-Screen aus (nur eine Ebene).
 */
@Composable
fun BreadcrumbBar(
    backStack: List<NavKey>,
    onNavigateTo: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (backStack.size <= 1) return // Start-Screen: keine Breadcrumbs nötig
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            backStack.forEachIndexed { index, key ->
                if (index > 0) {
                    // Trenner als Icon (statt Text-„›“)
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
                    )
                } else {
                    val backCd = stringResource(R.string.back_to, label)
                    TextButton(
                        onClick = { onNavigateTo(index) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = backCd },
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** Anzeigename einer NavKey-Ebene für die Breadcrumb (unbekannt → toString). */
fun breadcrumbLabel(key: NavKey): String = when (key) {
    is SetsList -> key.collectionName ?: "Meine Sets"
    is Collections -> "Sammlungen"
    is SetDetail -> key.setName.ifBlank { "Set" }
    is Quiz -> "Quiz"
    is Summary -> "Auswertung"
    is Settings -> "Einstellungen"
    is QrShow -> key.setName.ifBlank { "QR teilen" } // Set-Name statt ID anzeigen
    is QrScan -> "QR scannen"
    else -> "Seite" // Fallback: nie rohe IDs/ToString in der Breadcrumb zeigen
}

// ---- Previews: hell, dunkel, große Systemschrift ----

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
