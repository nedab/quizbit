package com.nedab.quizbit.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.StatsViewModel
import com.nedab.quizbit.ui.components.QuizTopAppBar

/**
 * Statistics screen (AnkiDroid-style, but our own): answers-per-day bar chart (Canvas, no lib),
 * totals (answers, accuracy, avg time), streak – global or per active guest (profiles).
 */
@Composable
fun StatsScreen(
    onBack: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.stats_title), onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // whose stats? (guest vs. global)
            val guest = state.guestName
            Text(
                if (guest != null) stringResource(R.string.stats_for_guest, guest)
                else stringResource(R.string.stats_global),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            // bar chart: answers per day (own Canvas renderer – no chart dependency)
            Text(stringResource(R.string.stats_last_14_days), style = MaterialTheme.typography.titleSmall)
            DayBarChart(bars = state.bars, modifier = Modifier.fillMaxWidth().height(160.dp))

            // totals
            val pct = if (state.totalAnswered > 0) (state.totalCorrect * 100 / state.totalAnswered) else 0
            Text(stringResource(R.string.stats_answers, state.totalAnswered), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.stats_accuracy, pct), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.stats_avg, state.avgAnswerMs / 1000.0), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.streak_days, state.streak), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** Simple bar chart drawn with Canvas (no external chart lib; theme colors only). */
@Composable
private fun DayBarChart(bars: List<com.nedab.quizbit.ui.DayBar>, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas
        val max = bars.maxOf { it.count }.coerceAtLeast(1)
        val barW = size.width / bars.size
        val textPaint = Paint().apply {
            color = onSurface.value.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        bars.forEachIndexed { i, bar ->
            val h = if (bar.count == 0) 2f else (bar.count.toFloat() / max) * (size.height - 40f)
            val x = i * barW + barW * 0.15f
            drawRect(
                color = primary,
                topLeft = Offset(x, size.height - 30f - h),
                size = androidx.compose.ui.geometry.Size(barW * 0.7f, h),
            )
            drawContext.canvas.nativeCanvas.drawText(bar.label, (i + 0.5f) * barW, size.height - 6f, textPaint)
        }
    }
}
