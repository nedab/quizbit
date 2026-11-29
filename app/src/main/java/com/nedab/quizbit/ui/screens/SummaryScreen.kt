package com.nedab.quizbit.ui.screens

import androidx.compose.ui.res.stringResource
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.ui.ShareCardRenderer
import com.nedab.quizbit.ui.SummaryViewModel
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.QuizTopAppBar

/**
 * Summary after a round: score, "practice again",
 * „Ergebnis share“ (ShareSheet – the Kanal-Icons kommen from system) and back zur Liste.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    setId: String,
    correct: Int,
    total: Int,
    avgAnswerMs: Long = 0,
    fast: Int = 0,
    setName: String = "",
    onAgain: () -> Unit,
    onBackToSets: () -> Unit,
    viewModel: SummaryViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dark = androidx.compose.foundation.isSystemInDarkTheme()

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.summary_title)) },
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
            Text(stringResource(R.string.round_done), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.correct_of, correct, total), style = MaterialTheme.typography.titleLarge)
            if (setName.isNotBlank()) {
                Text(setName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) // Set-Name auf der Pokal-Seite (User-TODO 2026-11-28)
            }
            if (avgAnswerMs > 0) {
                Text(
                    stringResource(R.string.stats_avg, avgAnswerMs / 1000.0),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (fast > 0) {
                Text(
                    stringResource(R.string.fast_of, fast),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(8.dp))
            AppButton(
                text = stringResource(R.string.again),
                onClick = onAgain,
                icon = painterResource(R.drawable.ic_play),
            )
            // result as text share – the share sheet shows WhatsApp/Instagram/etc.
            val shareText = stringResource(R.string.share_result_text, correct, total)
            val shareTitle = stringResource(R.string.share_result)
            AppButton(
                text = shareTitle,
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, shareTitle))
                },
                icon = painterResource(R.drawable.ic_share_variant),
            )
            // share card as PNG image (Canvas-rendered, offline, via FileProvider + share sheet)
            val shareCardTitle = stringResource(R.string.share_card_title)
            // optional selfie on the card (fair-style frame) – user request 2026-11-29
            var photo by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            val pickPhoto = rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.GetContent()
            ) { uri ->
                if (uri != null) {
                    runCatching {
                        val raw = android.graphics.BitmapFactory.decodeStream(context.contentResolver.openInputStream(uri))
                        // downscale to max 900 px (card is 1080) to keep the PNG small
                        val scale = 900f / maxOf(raw.width, raw.height)
                        photo = android.graphics.Bitmap.createScaledBitmap(
                            raw, (raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1), true,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppOutlinedButton(
                    text = stringResource(R.string.share_card),
                    onClick = {
                        scope.launch {
                            val file = ShareCardRenderer.render(context, correct, total, uiState.streak, setName, dark, uiState.earnedBadges.map { it.iconRes }, photo)
                            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, shareCardTitle))
                        }
                    },
                    icon = painterResource(R.drawable.ic_share_variant),
                    modifier = Modifier.weight(1f),
                )
                AppOutlinedButton(
                    text = if (photo == null) stringResource(R.string.share_with_photo) else stringResource(R.string.photo_pick),
                    onClick = { pickPhoto.launch("image/*") },
                    icon = painterResource(R.drawable.ic_upload),
                    modifier = Modifier.weight(1f),
                )
            }
            AppOutlinedButton(
                text = stringResource(R.string.back_to_sets),
                onClick = onBackToSets,
            )
        }
    }
}
