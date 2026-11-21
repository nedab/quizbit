package com.example.android_app_test_v1

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.example.android_app_test_v1.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.android_app_test_v1.data.ParseResult
import com.example.android_app_test_v1.data.QuestionParser
import com.example.android_app_test_v1.data.sampleQuestions
import com.example.android_app_test_v1.ui.theme.Androidapptestv1Theme
import com.example.android_app_test_v1.ui.theme.LocalExtendedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Androidapptestv1Theme {
                QuizApp()
            }
        }
    }
}

// Hinweis: Farben kommen NICHT mehr hartkodiert vor – siehe ui/theme (Color.kt,
// ExtendedColors.kt) und Zugriff über LocalExtendedColors.current.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizApp() {
    val context = LocalContext.current
    val store = remember { QuizStore(context) }
    val scope = rememberCoroutineScope()

    var questions by remember { mutableStateOf<List<Question>?>(null) }
    var parseError by remember { mutableStateOf<String?>(null) }
    var queue by remember { mutableStateOf<List<Question>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var roundActive by remember { mutableStateOf(false) }
    // Wird bei jeder Antwort erhöht, damit die Level-Anzeige (L0..L4) neu berechnet wird.
    var boxesVersion by remember { mutableIntStateOf(0) }

    fun startRound() {
        val qs = questions ?: return
        queue = buildQueue(qs, store)
        index = 0
        selected = null
        correctCount = 0
        roundActive = true
    }

    fun loadQuestions(parsed: List<Question>) {
        questions = parsed
        parseError = null
        roundActive = false
        startRound()
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val u = uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(u)?.use { it.readBytes() }
                        ?.toString(Charsets.UTF_8)
                } ?: throw IllegalArgumentException("Datei konnte nicht gelesen werden.")
                val name = withContext(Dispatchers.IO) {
                    context.contentResolver.query(
                        u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
                    )?.use { c -> if (c.moveToFirst()) c.getString(0) else "" } ?: ""
                }
                // Gehärteter Parser: liefert ParseResult (nie eine Exception an die UI)
                val result = QuestionParser.parse(content, name)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is ParseResult.Error -> parseError = result.message
                        is ParseResult.Success -> loadQuestions(
                            result.questions.mapIndexed { i, q ->
                                Question(
                                    id = "tmp_${name.hashCode()}_$i", // echte UUIDs ab Phase 3 beim DB-Import
                                    text = q.text,
                                    options = q.options,
                                    correctIndex = q.correctIndex,
                                )
                            }
                        )
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    parseError = "Fehler beim Laden: ${e.message}"
                }
            }
        }
    }

    val distribution = remember(questions, boxesVersion) {
        store.distribution(questions ?: emptyList())
    }

    // Menü-Zustand: Overflow-Menü (⋮) in der App-Bar + Info-Dialog
    var menuOpen by remember { mutableStateOf(false) }
    var infoOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            // Große Header-Leiste im V3-Look (Primary-Hintergrund, weißer Titel, Menü rechts)
            LargeTopAppBar(
                title = { Text("Lernkarten-Quiz", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                actions = {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.heightIn(min = 48.dp), // Touch-Ziel ≥ 48 dp (a11y)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menü öffnen")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("▶ Beispielfragen laden") },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_play), contentDescription = null) },
                            onClick = { menuOpen = false; loadQuestions(sampleQuestions()) },
                        )
                        DropdownMenuItem(
                            text = { Text("ℹ️ Über diese App & Lizenz") },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = { menuOpen = false; infoOpen = true },
                        )
                    }
                },
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                questions == null -> UploadScreen(
                    onPickFile = { launcher.launch(arrayOf("application/json", "text/json", "text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                    onLoadSample = { loadQuestions(sampleQuestions()) },
                    error = parseError,
                )
                roundActive && index < queue.size -> QuizScreen(
                    question = queue[index],
                    index = index,
                    total = queue.size,
                    selected = selected,
                    distribution = distribution,
                    onAnswer = { i ->
                        selected = i
                        val q = queue[index]
                        val correct = i == q.correctIndex
                        if (correct) correctCount++
                        store.recordAnswer(q.id, correct)
                        boxesVersion++
                    },
                    onNext = {
                        selected = null
                        index++
                    },
                )
                roundActive -> SummaryScreen(
                    correct = correctCount,
                    total = queue.size,
                    distribution = distribution,
                    onAgain = { startRound() },
                    onNewFile = { questions = null; roundActive = false; parseError = null },
                )
                else -> StartScreen(
                    count = questions?.size ?: 0,
                    distribution = distribution,
                    onStart = { startRound() },
                )
            }
        }
    }

    // Info-Dialog (Menü → „Über diese App & Lizenz“)
    if (infoOpen) {
        AlertDialog(
            onDismissRequest = { infoOpen = false },
            confirmButton = {
                TextButton(onClick = { infoOpen = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("OK")
                }
            },
            icon = { Icon(painterResource(R.drawable.ic_quiz), contentDescription = null) },
            title = { Text("Lernkarten-Quiz") },
            text = {
                Text(
                    "Freie Software (GNU GPL-3.0). Offline, ohne Werbung, ohne Konto – " +
                        "deine Fragen bleiben auf deinem Gerät. Quellcode, Lizenz und " +
                        "Bibliotheks-Nachweise: LICENSE & CREDITS.md im Projekt."
                )
            },
        )
    }
}

@Composable
private fun UploadScreen(
    onPickFile: () -> Unit,
    onLoadSample: () -> Unit,
    error: String?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Hero-Card im V2-Look (Primary-Container, großes Emoji + Titel)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🗂️", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Fragen laden",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Lade eine CSV-Datei mit Fragen (z. B. aus Excel oder Google Sheets) – " +
                "oder tippe Fragen als Markdown-Checkliste ein. Danach bekommst du die Fragen " +
                "eine nach der anderen gestellt. Richtig beantwortete steigen im Level-System " +
                "auf, falsch beantwortete landen wieder auf L0.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("CSV-Format (Trennzeichen ; oder ,):", fontWeight = FontWeight.Bold)
                Text(
                    text = "Set;Thema;Frage;Opt1|Opt2|Opt3;Antwort",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Antwort = Text der richtigen Option oder 1-basierte Nummer. Kopfzeile wird erkannt.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                Text("Markdown-Format (zum Eintippen):", fontWeight = FontWeight.Bold)
                Text(
                    text = "## Hauptstad von Frankreich?\n- [ ] Berlin\n- [x] Paris\n- [ ] Madrid",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onPickFile,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge, // Pill-Button (56 dp hoch via padding)
        ) {
            Text("📄 CSV-Datei laden")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onLoadSample,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Text("▶ Beispielfragen laden")
        }
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun StartScreen(
    count: Int,
    distribution: Map<Int, Int>,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$count Fragen geladen", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        BoxChips(distribution)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
        ) { Text("▶ Quiz starten") }
    }
}

@Composable
private fun QuizScreen(
    question: Question,
    index: Int,
    total: Int,
    selected: Int?,
    distribution: Map<Int, Int>,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
) {
    // Feedback-Tönung: nach Antwort färbt sich der Hintergrund kurz grün/rot (Fade 300 ms).
    // Nur Zusatz-Info – Text/Icon (✅/❌) tragen die Bedeutung für Screenreader (a11y).
    val extColors = LocalExtendedColors.current
    val tintTarget = when {
        selected == null -> Color.Transparent
        selected == question.correctIndex -> extColors.success
        else -> extColors.error
    }
    val tint by animateColorAsState(
        targetValue = tintTarget.copy(alpha = 0.12f),
        animationSpec = tween(durationMillis = 300),
        label = "feedback_tint",
    )
    Box(modifier = Modifier.fillMaxSize().background(tint)) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = "Frage ${index + 1} / $total",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (index + if (selected != null) 1 else 0).toFloat() / total.coerceAtLeast(1) },
            // Feste Breite + Semantik für TalkBack: "Frage x von y"
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Frage ${index + 1} von $total" },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )
        Spacer(Modifier.height(8.dp))
        BoxChips(distribution)
        Spacer(Modifier.height(16.dp))

        // Fragen-Karte mit FESTER Höhe (120 dp): lange Fragen scrollen in der Karte,
        // das Layout drumherum ändert sich dadurch nicht (stabiles Layout, s. AGENTS.md)
        Card(
            modifier = Modifier.fillMaxWidth().height(120.dp),
            colors = CardDefaults.cardColors(containerColor = LocalExtendedColors.current.card),
            shape = MaterialTheme.shapes.large,
        ) {
            Text(
                text = question.text,
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(16.dp))

        // Optionen: feste Höhe 56 dp + 6 dp Padding oben/unten = 12 dp Lücke (gezielt treffbar)
        question.options.forEachIndexed { i, option ->
            val colors = when {
                selected != null && i == question.correctIndex ->
                    ButtonDefaults.buttonColors(containerColor = extColors.success)
                selected != null && i == selected ->
                    ButtonDefaults.buttonColors(containerColor = extColors.error)
                else -> ButtonDefaults.buttonColors()
            }
            Button(
                onClick = { if (selected == null) onAnswer(i) },
                // Feste Höhe 56 dp: lange Antworten werden gekürzt (maxLines=2 + Ellipsis),
                // das Layout springt nicht (stabiles Layout, s. AGENTS.md)
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(vertical = 6.dp),
                colors = colors,
                enabled = selected == null,
                shape = MaterialTheme.shapes.large,
            ) {
                // V2-Look: Antwort mit Buchstaben-Badge (A, B, C …)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val answered = selected != null
                    val badgeBg = if (answered) MaterialTheme.colorScheme.onPrimary
                                  else MaterialTheme.colorScheme.primaryContainer
                    val badgeFg = if (answered) colors.containerColor
                                  else MaterialTheme.colorScheme.onPrimaryContainer
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(('A' + i).toString(), style = MaterialTheme.typography.labelLarge, color = badgeFg)
                        }
                    }
                    Text(option, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Fester Feedback-Bereich (48 dp reserviert): kein Springen bei jeder Frage.
        // liveRegion = Polite → TalkBack liest das Ergebnis vor (barrierefrei).
        Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
            if (selected != null) {
                val correct = selected == question.correctIndex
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
        if (selected != null) {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Text(if (index + 1 < total) "Weiter ➜" else "Zur Auswertung ➜")
            }
        }
    }
    }
}

@Composable
private fun SummaryScreen(
    correct: Int,
    total: Int,
    distribution: Map<Int, Int>,
    onAgain: () -> Unit,
    onNewFile: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Runde beendet! 🎉",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Richtig beantwortet: $correct von $total",
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(24.dp))
        Text("Level-Verteilung:", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        BoxChips(distribution)
        Spacer(Modifier.height(8.dp))
        distribution.forEach { (box, count) ->
            Text("L${box - 1}: $count Frage(n) – erscheinen seltener")
        }
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onAgain,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Text("🔁 Nochmal üben")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onNewFile,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Text("📄 Neue Datei laden")
        }
    }
}

@Composable
private fun BoxChips(distribution: Map<Int, Int>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        distribution.forEach { (box, count) ->
            // V2-Look: gefüllte Tonal-Chips (Primary-Container) statt Outline
            AssistChip(
                onClick = {},
                label = { Text("L${box - 1}: $count", style = MaterialTheme.typography.labelLarge) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}
