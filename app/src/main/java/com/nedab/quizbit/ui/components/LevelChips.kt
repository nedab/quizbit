package com.nedab.quizbit.ui.components

import com.nedab.quizbit.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import com.nedab.quizbit.data.LEVEL_COUNT
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme

/**
 * Level-Verteilung als **vertikale Balken** („gefühlt“ je nach Fragenanzahl, wie ein Statusbalken –
 * User-Design 2026-11-29): Höhe ∝ Anzahl, max 64 dp; darunter Label „L0“ + Anzahl. Nicht klickbar.
 * Wird auf der Set-Detailseite und im Quiz-Screen verwendet.
 *
 * @param levelCounts Map level (0..4) → count questions in diesem level
 */
@Composable
fun LevelChips(levelCounts: Map<Int, Int>, modifier: Modifier = Modifier, compact: Boolean = false) {
    val maxCount = (0 until LEVEL_COUNT).maxOf { levelCounts[it] ?: 0 }.coerceAtLeast(1)
    val maxBar = if (compact) 36.dp else 64.dp // kompakt im Quiz, damit der Weiter-Button oben bleibt (User 2026-11-29)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        for (level in 0 until LEVEL_COUNT) {
            val count = levelCounts[level] ?: 0
            val barHeight = if (count == 0) 4.dp else (6 + count.toFloat() / maxCount * (if (compact) 30 else 56)).dp
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Balken: gefüllt in Primary, leer = dezentes track
                Box(
                    modifier = Modifier
                        .width(30.dp)
                        .height(64.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(maxBar)
                            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(barHeight.coerceAtMost(maxBar))
                            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small),
                    )
                }
                Text("L$level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---- Previews: light, dark, large system font ----

@Preview(name = "LevelChips hell")
@Preview(name = "LevelChips dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "LevelChips große Schrift", fontScale = 1.5f)
@Composable
private fun LevelChipsPreview() {
    Androidapptestv1Theme {
        LevelChips(mapOf(0 to 22, 1 to 3, 2 to 1, 4 to 2))
    }
}
