package com.nedab.quizbit.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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

            // Liniendiagramm: Antworten pro Tag, eine Linie pro Gast (eigene Farbe), Achsen beschriftet
            Text(stringResource(R.string.stats_last_14_days), style = MaterialTheme.typography.titleSmall)
            StatsLineChart(
                series = state.series,
                dayLabels = state.dayLabels,
                yMax = state.yMax,
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
            // klare Legende unter dem Diagramm: Farbe + Name pro Linie (User 2026-11-30)
            Text(stringResource(R.string.stats_legend), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                val legendPalette = listOf(
                    MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.error,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                )
                state.series.forEach { sr ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(12.dp).background(legendPalette[sr.colorIndex % legendPalette.size], androidx.compose.foundation.shape.CircleShape))
                        Text(sr.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // totals
            val pct = if (state.totalAnswered > 0) (state.totalCorrect * 100 / state.totalAnswered) else 0
            Text(stringResource(R.string.stats_answers, state.totalAnswered), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.stats_accuracy, pct), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.stats_avg, state.avgAnswerMs / 1000.0), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.streak_days, state.streak), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * Multi-line chart drawn with Canvas (no chart lib): x = days (labeled), y = answers (grid + labels),
 * one colored line per series (guest). Theme colors only.
 */
@Composable
private fun StatsLineChart(
    series: List<com.nedab.quizbit.ui.StatsSeries>,
    dayLabels: List<String>,
    yMax: Int,
    modifier: Modifier = Modifier,
) {
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
    )
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = modifier) {
        if (series.isEmpty() || dayLabels.isEmpty()) return@Canvas
        val padL = 56f; val padB = 34f; val padT = 12f; val padR = 12f
        val w = size.width - padL - padR
        val h = size.height - padT - padB
        val text = Paint().apply { color = onSurface.value.toInt(); textSize = 22f }
        val textRight = Paint().apply { color = onSurface.value.toInt(); textSize = 22f; textAlign = Paint.Align.RIGHT }
        for (g in 0..4) {
            val v = yMax * g / 4f
            val y = padT + h - (v / yMax) * h
            drawLine(onSurface.copy(alpha = 0.25f), Offset(padL, y), Offset(padL + w, y), 1f)
            drawContext.canvas.nativeCanvas.drawText("${v.toInt()}", padL - 6f, y + 7f, textRight)
        }
        val stepX = w / (dayLabels.size - 1).coerceAtLeast(1)
        dayLabels.forEachIndexed { i, label ->
            if (i % 3 == 0 || i == dayLabels.size - 1) {
                drawContext.canvas.nativeCanvas.drawText(label, padL + i * stepX, size.height - 8f, text.apply { textAlign = Paint.Align.CENTER })
            }
        }
        drawLine(onSurface, Offset(padL, padT), Offset(padL, padT + h), 2f)
        drawLine(onSurface, Offset(padL, padT + h), Offset(padL + w, padT + h), 2f)
        series.forEach { sr ->
            val color = palette[sr.colorIndex % palette.size]
            if (sr.counts.isEmpty()) return@forEach
            val path = androidx.compose.ui.graphics.Path()
            sr.counts.forEachIndexed { i, c ->
                val x = padL + i * stepX
                val y = padT + h - (c.toFloat() / yMax) * h
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f))
        }
        var lx = padL + w
        series.forEach { sr ->
            val color = palette[sr.colorIndex % palette.size]
            val tw = text.measureText(sr.label)
            lx -= tw + 34f
            drawCircle(color, 9f, Offset(lx + 8f, padT + 8f))
            drawContext.canvas.nativeCanvas.drawText(sr.label, lx + 24f, padT + 15f, text)
            lx -= 16f
        }
    }
}
