package com.example.android_app_test_v1.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors
import com.example.android_app_test_v1.ui.QuizViewModel

/**
 * Quiz-Screen: eine Frage mit max. 3 Optionen (A/B/C-Badges), fester Fragen-Karte,
 * Abstand zwischen den Optionen (gezielt treffbar), Feedback-Tönung (grün/rot, Fade 300 ms).
 * Zustand kommt aus dem [QuizViewModel] (StateFlow).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    setId: String,
    onFinished: (correct: Int, total: Int) -> Unit,
    onQuit: () -> Unit,
    viewModel: QuizViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(setId) { viewModel.startRound(setId) }
    LaunchedEffect(state.finished) {
        if (state.finished && state.total > 0) onFinished(state.correctCount, state.total)
    }

    val extColors = LocalExtendedColors.current
    val question = state.question

    // Feedback-Tönung (grün/rot) mit schnellem Faden – reine Zusatz-Info (Text/Icon tragen die Bedeutung)
    val tintTarget = when {
        question == null || state.selected == null -> Color.Transparent
        state.selected == question.correctIndex -> extColors.success
        else -> extColors.error
    }
    val tint by animateColorAsState(
        targetValue = tintTarget.copy(alpha = 0.12f),
        animationSpec = tween(durationMillis = 300),
        label = "feedback_tint",
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quiz", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onQuit, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Quiz beenden")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tint)
                .padding(innerPadding),
        ) {
            if (question == null) {
                Text(
                    text = state.error ?: "Lade Fragen …",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
                return@Box
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Frage ${state.index + 1} / ${state.total}", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { (state.index + if (state.selected != null) 1 else 0).toFloat() / state.total.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Frage ${state.index + 1} von ${state.total}" },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
                LevelChips(state.levelDistribution)

                // Fragen-Karte: feste Höhe, langer Text scrollt innen (Layout bleibt stabil)
                Card(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    colors = CardDefaults.cardColors(containerColor = extColors.card),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        text = question.text,
                        modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Optionen: feste Höhe 56 dp + 12 dp Abstand (6 dp padding oben/unten)
                question.options.forEachIndexed { i, option ->
                    val colors = when {
                        state.selected != null && i == question.correctIndex ->
                            ButtonDefaults.buttonColors(containerColor = extColors.success)
                        state.selected != null && i == state.selected ->
                            ButtonDefaults.buttonColors(containerColor = extColors.error)
                        else -> ButtonDefaults.buttonColors()
                    }
                    Button(
                        onClick = { viewModel.answer(i) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(vertical = 6.dp),
                        colors = colors,
                        enabled = state.selected == null,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val answered = state.selected != null
                            Surface(
                                shape = CircleShape,
                                color = if (answered) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        ('A' + i).toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (answered) colors.containerColor
                                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Text(option, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Fester Feedback-Bereich (48 dp): kein Springen; TalkBack liest Ergebnis vor
                Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    if (state.selected != null) {
                        val correct = state.selected == question.correctIndex
                        Text(
                            text = if (correct) "✅ Richtig! (Level +1)"
                            else "❌ Falsch – richtig wäre: ${question.correctAnswer} (zurück auf L0)",
                            color = if (correct) extColors.success else extColors.error,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }

                if (state.selected != null) {
                    Button(
                        onClick = { viewModel.next() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                    ) {
                        Text(if (state.index + 1 < state.total) "Weiter ➜" else "Zur Auswertung ➜")
                    }
                }
            }
        }
    }
}
