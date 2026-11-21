package com.example.android_app_test_v1.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.android_app_test_v1.R

/**
 * Auswertung nach einer Runde: Score, Level-Verteilung, „Nochmal üben“,
 * „Ergebnis teilen“ (ShareSheet – die Kanal-Icons kommen vom System) und zurück zur Liste.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    setId: String,
    correct: Int,
    total: Int,
    onAgain: () -> Unit,
    onBackToSets: () -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Auswertung", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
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

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onAgain,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Icon(painterResource(R.drawable.ic_play), contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("🔁 Nochmal üben")
            }
            Button(
                onClick = {
                    // Ergebnis als Text teilen – ShareSheet zeigt WhatsApp/Instagram/etc.
                    val text = "Lernkarten-Quiz: $correct von $total richtig! 🎉 (App: Lernkarten-Quiz)"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, "Ergebnis teilen"))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Icon(painterResource(R.drawable.ic_share_variant), contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("📤 Ergebnis teilen")
            }
            OutlinedButton(
                onClick = onBackToSets,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Text("Zurück zu meinen Sets")
            }
        }
    }
}
