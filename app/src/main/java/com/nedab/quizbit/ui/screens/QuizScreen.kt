package com.nedab.quizbit.ui.screens

import com.nedab.quizbit.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.ui.QuizViewModel
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.LevelChips
import com.nedab.quizbit.ui.components.MathText
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.nedab.quizbit.ui.theme.LocalExtendedColors

/**
 * Quiz-Screen: a question with max. 3 options (A/B/C-Badges), fester questions-Karte,
 * spacing between the options (easy to hit), feedback tint (green/red, 300 ms fade).
 * Zustand kommt from dem [QuizViewModel] (StateFlow).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    setId: String,
    onlyDue: Boolean = false,
    selfCheck: Boolean = false,
    setName: String = "", // nur für die Summary (Share-Card)
    wrongOnly: Boolean = false,
    onFinished: (correct: Int, total: Int, avgAnswerMs: Long, fast: Int) -> Unit,
    onQuit: () -> Unit,
    viewModel: QuizViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedRound by viewModel.savedRoundFor(setId, onlyDue, selfCheck).collectAsStateWithLifecycle(initialValue = null)
    var showResume by remember { mutableStateOf(false) }
    var showQuit by remember { mutableStateOf(false) }
    LaunchedEffect(setId, onlyDue, selfCheck) {
        if (savedRound != null) showResume = true
        else viewModel.startRound(setId, onlyDue, selfCheck, setName, wrongOnly = wrongOnly)
    }
    LaunchedEffect(state.finished) {
        if (state.finished && state.total > 0) onFinished(state.correctCount, state.total, state.avgAnswerMs, state.fastCount)
    }

    val extColors = LocalExtendedColors.current
    val question = state.question

    // feedback tint (green/red) with a quick fade – pure extra info (text/icon carry the meaning)
    val gradedCorrect = state.selected != null && question != null && (state.selected == question.correctIndex || state.gradedAlmost)
    val tintTarget = when {
        question == null || state.selected == null -> Color.Transparent
        gradedCorrect -> extColors.success
        else -> extColors.error
    }
    val tint by animateColorAsState(
        targetValue = tintTarget.copy(alpha = 0.12f),
        animationSpec = tween(durationMillis = 300),
        label = "feedback_tint",
    )

    // Dialog: Runde pausieren (keine Wertung) ODER jetzt beenden & teilwerten
    if (showQuit) {
        AlertDialog(
            onDismissRequest = { showQuit = false; onQuit() },
            title = { Text(stringResource(R.string.quiz_quit_title)) },
            text = { Text(stringResource(R.string.quiz_quit_text, state.answeredCount, state.total, state.correctCount)) },
            confirmButton = {
                TextButton(onClick = {
                    showQuit = false
                    viewModel.finishEarly() // Teilwertung
                    onFinished(state.correctCount, state.answeredCount, state.avgAnswerMs, state.fastCount)
                }) { Text(stringResource(R.string.quit_finish)) }
            },
            dismissButton = {
                TextButton(onClick = { showQuit = false; onQuit() }) { Text(stringResource(R.string.quit_pause)) } // Pause: Fortschritt bleibt gespeichert
            },
        )
    }

    // Dialog: gespeicherte Runde fortsetzen oder neu starten (Pause über Tage; Wertung erst bei Abschluss)
    if (showResume && savedRound != null) {
        val r = savedRound!!
        AlertDialog(
            onDismissRequest = { showResume = false; onQuit() },
            title = { Text(stringResource(R.string.resume_title)) },
            text = { Text(stringResource(R.string.resume_text, r.setName, r.index + 1, r.queueIds.size)) },
            confirmButton = {
                TextButton(onClick = {
                    showResume = false
                    viewModel.startRound(setId, onlyDue, selfCheck, setName, resume = true)
                }) { Text(stringResource(R.string.resume_continue)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showResume = false
                    viewModel.startRound(setId, onlyDue, selfCheck, setName, resume = false) // löscht alten Stand beim Neuanfang
                }) { Text(stringResource(R.string.resume_new)) }
            },
        )
    }

    Scaffold(
        topBar = {
            QuizTopAppBar(
                title = when {
                    selfCheck -> stringResource(R.string.quiz_title_selfcheck)
                    onlyDue -> stringResource(R.string.quiz_title_due)
                    else -> stringResource(R.string.quiz_title)
                } + (if (setName.isNotBlank()) " – $setName" else ""), // Set-Name im Titel (User 2026-11-29)
                onBack = { if (state.answeredCount > 0 && !state.finished) showQuit = true else onQuit() }, // X = Pause/Beenden-Dialog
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // scrollbarer Inhalt (Frage/Optionen) – der Weiter-Button bleibt unten gepinnt und ist
                // immer sichtbar, ohne zu scrollen (User-BUG 2026-11-29, „Layout darf nicht wegscrollen“)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.quiz_progress, state.index + 1, state.total), style = MaterialTheme.typography.titleMedium)
                    QuizTimer() // ⏱ elapsed of the current round (display only)
                }
                val progressCd = stringResource(R.string.quiz_progress_cd, state.index + 1, state.total)
                LinearProgressIndicator(
                    progress = { (state.index + if (state.selected != null) 1 else 0).toFloat() / state.total.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = progressCd },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
                LevelChips(state.levelDistribution, compact = true) // kompakt: Weiter-Button bleibt sichtbar (User 2026-11-29)

                // question card: fixed height 150 dp, long text scrolls INSIDE (layout never shifts between questions)
                Card(
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    colors = CardDefaults.cardColors(containerColor = extColors.card),
                    shape = MaterialTheme.shapes.large,
                ) {
                    // scrollable question text; chevron-down signals "more below" only when scrollable
                    val qScroll = rememberScrollState()
                    val showScrollHint by remember { derivedStateOf { qScroll.canScrollForward } }
                    Box(modifier = Modifier.fillMaxSize()) {
                        // MathText: $…$-Formeln werden nativ gerendert (eigener Renderer, no WebView)
                        MathText(
                            text = question.text,
                            modifier = Modifier.padding(16.dp).verticalScroll(qScroll),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showScrollHint,
                            enter = androidx.compose.animation.fadeIn(),
                            exit = androidx.compose.animation.fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_chevron_down),
                                contentDescription = stringResource(R.string.scroll_more_cd),
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // self-check hint before the reveal
                if (state.selfCheck && !state.revealed) {
                    Text(stringResource(R.string.selfcheck_hint), style = MaterialTheme.typography.bodyMedium)
                    AppButton(
                        text = stringResource(R.string.selfcheck_reveal),
                        onClick = { viewModel.reveal() },
                        icon = painterResource(R.drawable.ic_book),
                    )
                }

                // options: fixed height 64 dp (NO inner padding – 56dp+6dp padding clipped 2-line answers,
                // user report 2026-11-28 "Wattenmeer") + 12 dp spacing. Fixed heights = layout never shifts.
                // self-check: options only visible after reveal (then disabled, correct one marked)
                if (!state.selfCheck || state.revealed) question.options.forEachIndexed { i, option ->
                    val colors = when {
                        state.selected != null && i == question.correctIndex ->
                            ButtonDefaults.buttonColors(containerColor = extColors.success)
                        state.selected != null && i == state.selected ->
                            ButtonDefaults.buttonColors(containerColor = extColors.error)
                        else -> ButtonDefaults.buttonColors()
                    }
                    Button(
                        onClick = { if (!state.selfCheck) viewModel.answer(i) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        colors = colors,
                        enabled = !state.selfCheck && state.selected == null,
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
                            MathText(option, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // self-check: three grading buttons (only after reveal, before grading)
                if (state.selfCheck && state.revealed && state.selected == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppOutlinedButton(
                            text = stringResource(R.string.selfcheck_wrong),
                            onClick = { viewModel.gradeSelf(correct = false) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extColors.error),
                        )
                        AppOutlinedButton(
                            text = stringResource(R.string.selfcheck_almost),
                            onClick = { viewModel.gradeSelf(correct = false, almost = true) },
                            modifier = Modifier.weight(1f),
                        )
                        AppButton(
                            text = stringResource(R.string.selfcheck_correct),
                            onClick = { viewModel.gradeSelf(correct = true) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Fester Feedback-range (48 dp): no Springen; TalkBack liest Ergebnis before.
                // MathText: $…$ in the richtigen answer wird als formula gerendert (not roh with $)
                Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    if (state.selected != null) {
                        val correct = state.selected == question.correctIndex || state.gradedAlmost
                        MathText(
                            text = when {
                                state.gradedAlmost -> stringResource(R.string.feedback_almost, question.correctAnswer)
                                correct -> stringResource(R.string.feedback_correct)
                                else -> stringResource(R.string.feedback_wrong, question.correctAnswer)
                            },
                            color = if (correct) extColors.success else extColors.error,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }

                } // Ende scrollbarer Inhalt
                // gepinnter Aktions-Button – immer sichtbar
                if (state.selected != null) {
                    AppButton(
                        text = if (state.index + 1 < state.total) "Weiter ➜" else "Zur Auswertung ➜",
                        onClick = { viewModel.next() },
                    )
                }
            }
        }
    }
}

/** Elapsed time of the current round (updates every second; display only, no scoring impact). */
@Composable
private fun QuizTimer() {
    var elapsedSec by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        while (true) {
            kotlinx.coroutines.delay(1000)
            elapsedSec = ((System.currentTimeMillis() - start) / 1000).toInt()
        }
    }
    val mm = elapsedSec / 60
    val ss = elapsedSec % 60
    Text(
        stringResource(R.string.quiz_elapsed, "%02d:%02d".format(mm, ss)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
