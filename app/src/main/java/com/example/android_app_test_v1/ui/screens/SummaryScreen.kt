package com.example.android_app_test_v1.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.ui.components.AppButton
import com.example.android_app_test_v1.ui.components.AppOutlinedButton
import com.example.android_app_test_v1.ui.components.QuizTopAppBar

/**
 * Auswertung nach einer Runde: Score, „Nochmal üben“,
 * „Ergebnis teilen“ (ShareSheet – die Kanal-Icons kommen vom System) und zurück zur Liste.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    setId: String,
    correct: Int,
    total: Int,
    avgAnswerMs: Long = 0,
    onAgain: () -> Unit,
    onBackToSets: () -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        topBar = { QuizTopAppBar(title = "Auswertung") },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(painterResource(R.drawable.ic_trophy), contentDescription = null,
                modifier = Modifier.height(64.dp))
            Text("Runde beendet! 🎉", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Richtig: $correct von $total", style = MaterialTheme.typography.titleLarge)
            if (avgAnswerMs > 0) {
                Text(
                    "Ø Antwortzeit: ${avgAnswerMs / 1000.0} s",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            Spacer(Modifier.height(8.dp))
            AppButton(
                text = "🔁 Nochmal üben",
                onClick = onAgain,
                icon = painterResource(R.drawable.ic_play),
            )
            AppButton(
                text = "📤 Ergebnis teilen",
                onClick = {
                    // Ergebnis als Text teilen – ShareSheet zeigt WhatsApp/Instagram/etc.
                    val text = "Lernkarten-Quiz: $correct von $total richtig! 🎉 (App: Lernkarten-Quiz)"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, "Ergebnis teilen"))
                },
                icon = painterResource(R.drawable.ic_share_variant),
            )
            AppOutlinedButton(
                text = "Zurück zu meinen Sets",
                onClick = onBackToSets,
            )
        }
    }
}
