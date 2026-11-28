package com.nedab.quizbit.ui.screens

import com.nedab.quizbit.R
import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nedab.quizbit.data.ParseResult
import com.nedab.quizbit.data.QrTransfer
import com.nedab.quizbit.data.QuestionParser
import com.nedab.quizbit.ui.SetsEvent
import com.nedab.quizbit.ui.SetsViewModel
import com.nedab.quizbit.ui.components.AppButton
import com.nedab.quizbit.ui.components.QuizTopAppBar
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.launch

/**
 * QR-Scan-Screen: scannt QR-Codes mit der Kamera (CameraX + zxing, CAMERA-Runtime-Permission),
 * setzt sie über [QrTransfer.Assembler] zusammen (Multi-QR: „3/12 gescannt“) und zeigt dann die
 * normale Import-Vorschau. Import läuft über den lokalen [SetsViewModel] (gleiche Room-DB).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScanScreen(
    onBack: () -> Unit,
    viewModel: SetsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var progress by remember { mutableStateOf("") }
    var scannedText by remember { mutableStateOf<String?>(null) }
    var qrPreview by remember { mutableStateOf<ParseResult.Success?>(null) }
    var qrPreviewName by remember { mutableStateOf("") }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Import-Events als Snackbar
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SetsEvent.Imported -> snackbar.showSnackbar("✅ „${event.setName}“ geladen – ${event.count} Fragen")
                is SetsEvent.Conflict -> snackbar.showSnackbar("⚠ „${event.setName}“ gibt es schon – bitte Datei/QR mit anderem Namen oder Set löschen")
                is SetsEvent.Invalid -> snackbar.showSnackbar("❌ ${event.message}")
                is SetsEvent.Deleted -> Unit
                is SetsEvent.Error -> snackbar.showSnackbar("❌ ${event.message}")
            }
        }
    }

    Scaffold(
        topBar = { QuizTopAppBar(title = "QR-Code scannen", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!hasPermission) {
                Text("Kamera-Berechtigung nötig, um QR-Codes zu scannen.", style = MaterialTheme.typography.bodyLarge)
                AppButton(text = "Berechtigung erteilen", onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) })
            } else {
                val assembler = remember { QrTransfer.Assembler() }
                var lastScan by remember { mutableStateOf(0L) }
                val previewView = remember { PreviewView(context) }
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(Unit) {
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    val listener = Runnable {
                        val provider = providerFuture.get()
                        val camPreview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(ContextCompat.getMainExecutor(context)) { image ->
                            try {
                                if (SystemClock.elapsedRealtime() - lastScan > 400) {
                                    lastScan = SystemClock.elapsedRealtime()
                                    val text = decodeQr(image)
                                    if (text != null) {
                                        val assembled = assembler.add(text)
                                        scope.launch { progress = assembler.progress }
                                        if (assembled != null) {
                                            scope.launch {
                                                scannedText = assembled.text
                                                when (val parsed = QuestionParser.parse(assembled.text, "qr-import.csv")) {
                                                    is ParseResult.Success -> {
                                                        qrPreview = parsed
                                                        qrPreviewName = parsed.setName
                                                    }
                                                    is ParseResult.Error -> snackbar.showSnackbar("❌ ${parsed.message}")
                                                }
                                            }
                                        }
                                    }
                                }
                            } finally {
                                image.close()
                            }
                        }
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, camPreview, analysis)
                    }
                    providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
                    onDispose { providerFuture.get().unbindAll() }
                }

                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxWidth().weight(1f))
                Text(
                    if (progress.isNotEmpty()) "QR gescannt: $progress" else "Kamera aktiv – QR-Code vor die Kamera halten",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }

    // Import-Vorschau nach erfolgreichem Scan (wie „Text einfügen“)
    qrPreview?.let { p ->
        AlertDialog(
            onDismissRequest = { qrPreview = null },
            title = { Text(stringResource(R.string.qr_import_vorschau_2)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qrPreviewName,
                        onValueChange = { qrPreviewName = it },
                        label = { Text(stringResource(R.string.set_name_2)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.questions_recognized, p.questions.size), style = MaterialTheme.typography.bodyLarge)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = qrPreviewName.isNotBlank(),
                    onClick = {
                        val text = scannedText ?: return@TextButton
                        qrPreview = null
                        viewModel.importPreview(text, "qr-import.csv", qrPreviewName, emptyMap())
                    },
                ) { Text(stringResource(R.string.importieren_2)) }
            },
            dismissButton = { TextButton(onClick = { qrPreview = null }) { Text(stringResource(R.string.abbrechen_14)) } },
        )
    }
}

/** Dekodiert einen QR-Code aus einem CameraX-Image (nur Y-Ebene nötig). */
private fun decodeQr(image: androidx.camera.core.ImageProxy): String? {
    return try {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining()).also { buffer.get(it) }
        val source = PlanarYUVLuminanceSource(
            bytes, image.width, image.height, 0, 0, image.width, image.height, false,
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        MultiFormatReader().apply {
            setHints(mapOf(com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(com.google.zxing.BarcodeFormat.QR_CODE)))
        }.decode(bitmap).text
    } catch (e: NotFoundException) {
        null
    } catch (e: Exception) {
        null
    }
}
