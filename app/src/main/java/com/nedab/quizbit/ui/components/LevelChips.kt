package com.nedab.quizbit.ui.components

import com.nedab.quizbit.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import com.nedab.quizbit.data.LEVEL_COUNT
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme

/**
 * level chips „L0: n“ … „L4: n“ as filled tonal chips (display only, not clickable).
 * Wird auf the Set-Detailseite and im Quiz-Screen verwendet.
 *
 * @param levelCounts Map level (0..4) → count questions in diesem level
 */
@Composable
fun LevelChips(levelCounts: Map<Int, Int>, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (level in 0 until LEVEL_COUNT) {
            val count = levelCounts[level] ?: 0
            AssistChip(
                onClick = {},
                label = { Text(stringResource(R.string.level_chip, level, count), style = MaterialTheme.typography.labelLarge) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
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
