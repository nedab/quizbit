package com.example.android_app_test_v1.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import com.example.android_app_test_v1.data.SetStats
import com.example.android_app_test_v1.ui.theme.Androidapptestv1Theme
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors

/**
 * Statistik-Card für das Set-Detail: Richtigkeitsquote (als Balken) und Ø Antwortzeit.
 * Reine Theme-Farben, Fortschrittsbalken mit Semantik (TalkBack liest Prozent vor).
 * [stats] = null → noch keine Antworten (Hinweistext statt Balken).
 */
@Composable
fun StatistikCard(stats: SetStats?, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Deine Statistik", style = MaterialTheme.typography.titleMedium)
            if (stats == null || stats.answeredCount == 0) {
                Text(
                    "Noch keine Antworten in diesem Set – starte ein Quiz!",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                val prozent = (stats.correctQuote * 100).toInt()
                Text(
                    "Antworten: ${stats.answeredCount} · Richtig: ${stats.correctCount} ($prozent %)",
                    style = MaterialTheme.typography.bodyLarge,
                )
                LinearProgressIndicator(
                    progress = { stats.correctQuote },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Richtigkeitsquote $prozent Prozent" },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text(
                    "Ø Antwortzeit: ${stats.avgAnswerMs / 1000.0} s",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

// ---- Previews: hell, dunkel, große Systemschrift ----

@Preview(name = "StatistikCard hell (gefüllt)")
@Preview(name = "StatistikCard dunkel (gefüllt)", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StatistikCardGefuelltPreview() {
    Androidapptestv1Theme {
        StatistikCard(stats = SetStats(questionCount = 22, answeredCount = 17, correctCount = 12, totalAnswerTimeMs = 45_000))
    }
}

@Preview(name = "StatistikCard große Schrift (leer)", fontScale = 1.5f)
@Composable
private fun StatistikCardLeerPreview() {
    Androidapptestv1Theme {
        StatistikCard(stats = null)
    }
}
