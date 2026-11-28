package com.nedab.quizbit.ui.components

import com.nedab.quizbit.R
import androidx.compose.ui.res.stringResource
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
import com.nedab.quizbit.data.SetStats
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme
import com.nedab.quizbit.ui.theme.LocalExtendedColors

/**
 * stats-card for the Set-Detail: accuracy (als bar) and Ø answer time.
 * Reine Theme-Farben, Fortschrittsbalken with semantics (TalkBack liest Prozent before).
 * [stats] = null → still no answers (Hinweistext statt bar).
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
            Text(stringResource(R.string.stats_card_title), style = MaterialTheme.typography.titleMedium)
            if (stats == null || stats.answeredCount == 0) {
                Text(
                    "Noch keine Antworten in diesem Set – starte ein Quiz!",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                val prozent = (stats.correctQuote * 100).toInt()
                Text(
                    stringResource(R.string.stats_line, stats.answeredCount, stats.correctCount, prozent),
                    style = MaterialTheme.typography.bodyLarge,
                )
                val accuracyCd = stringResource(R.string.stats_progress_cd, prozent)
                LinearProgressIndicator(
                    progress = { stats.correctQuote },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = accuracyCd },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text(
                    stringResource(R.string.stats_avg, stats.avgAnswerMs / 1000.0),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

// ---- Previews: light, dark, large system font ----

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
