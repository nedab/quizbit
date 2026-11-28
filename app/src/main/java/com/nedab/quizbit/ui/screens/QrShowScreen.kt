package com.nedab.quizbit.ui.screens

import com.nedab.quizbit.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.ui.QrShowViewModel
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.AppOutlinedButton
import com.nedab.quizbit.ui.components.QrCodeView
import com.nedab.quizbit.ui.components.QuizTopAppBar
import kotlinx.coroutines.delay

/**
 * QR-Anzeige-Screen: zeigt the QR-codes eines Sets einzeln (auto-weiterschalten alle ~2 s,
 * manuell per back/Weiter) – „code i von n“. Der andere Nutzer scannt with „QR scan“.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrShowScreen(
    setId: String,
    setName: String = "",
    onBack: () -> Unit,
    viewModel: QrShowViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var index by remember { mutableStateOf(0) }

    LaunchedEffect(setId) { viewModel.load(setId) }

    // automatisch weiterschalten (zum bequemen Scannen mehrerer codes)
    LaunchedEffect(index, state.chunks.size) {
        if (state.chunks.size > 1) {
            delay(2000)
            if (index < state.chunks.lastIndex) index++
        }
    }

    Scaffold(
        topBar = { QuizTopAppBar(title = stringResource(R.string.qr_show_title), onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.qr_title, state.setName.ifBlank { setName }), style = MaterialTheme.typography.titleMedium)
            when {
                state.error != null -> Text(stringResource(R.string.error_fmt, state.error!!))
                state.chunks.isEmpty() -> Text(stringResource(R.string.lade_2))
                else -> {
                    QrCodeView(
                        content = state.chunks[index.coerceIn(0, state.chunks.lastIndex)],
                        modifier = Modifier.size(280.dp),
                    )
                    Text(
                        "Code ${index + 1} von ${state.chunks.size}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (state.chunks.size > 1) {
                        Text(stringResource(R.string.next_code_auto), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppOutlinedButton(
                            text = stringResource(R.string.qr_prev),
                            onClick = { index = (index - 1).coerceAtLeast(0) },
                            modifier = Modifier.weight(1f),
                        )
                        AppButton(
                            text = stringResource(R.string.qr_next),
                            onClick = { index = (index + 1).coerceAtMost(state.chunks.lastIndex) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
