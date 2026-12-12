package de.druckwerk.filament.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.druckwerk.filament.R
import de.druckwerk.filament.data.ScanMode
import de.druckwerk.filament.data.ScanVibration
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.scan.SpoolIdParser
import de.druckwerk.filament.scan.SpoolScanAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/** Lage und Größe des Scan-Rahmens, relativ zur Bildfläche. */
private const val SCAN_FRAME_CENTER_Y = 0.46f
private const val SCAN_FRAME_HEIGHT = 0.16f
private const val SCAN_FRAME_WIDTH = 0.82f

@Composable
fun ScanScreen(
    onBack: () -> Unit,
    findSpool: (String) -> Spool?,
    knownIds: Set<String>,
    onScanned: (String) -> Unit,
    onWeigh: (String) -> Unit,
    onCreateWithId: (String) -> Unit,
    scanMode: ScanMode = ScanMode.BOTH,
    scanVibration: ScanVibration = ScanVibration.MEDIUM,
    knownLocations: List<String> = emptyList(),
    knownShelves: List<String> = emptyList(),
    knownCompartments: List<String> = emptyList(),
    onSaveLocation: (String, String, String, String) -> Unit = { _, _, _, _ -> },
) {
    val context = LocalContext.current
    val vibrate = rememberScanVibration(scanVibration)

    val cameraEnabled = scanMode.usesCamera
    val nfcEnabled = scanMode.usesNfc
    val nfcReady = remember(context) { nfcSupported(context) }
    val nfcOff = remember(context) { nfcTurnedOff(context) }

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> permissionGranted = granted }

    LaunchedEffect(cameraEnabled, permissionGranted) {
        if (cameraEnabled && !permissionGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var paused by remember { mutableStateOf(false) }
    var detected by remember { mutableStateOf<String?>(null) }
    var showManual by remember { mutableStateOf(false) }
    var createId by remember { mutableStateOf<String?>(null) }
    var locationId by remember { mutableStateOf<String?>(null) }
    var lockedNotice by remember { mutableStateOf<Spool?>(null) }

    // Hinweis auf gesperrte Spulen direkt nach der Erkennung. Der Effekt hängt
    // an [detected], damit der Hinweis pro Scan genau einmal erscheint und bei
    // „Weiter scannen“ für die nächste Erkennung wieder möglich ist.
    LaunchedEffect(detected) {
        val spool = detected?.let(findSpool)
        if (spool?.locked == true) lockedNotice = spool
    }

    fun openOrCreate(id: String) {
        if (findSpool(id) != null) {
            onScanned(id)
        } else {
            createId = id
        }
    }

    // NFC-Tags lesen, solange der Scan-Bildschirm sichtbar ist. Der Reader
    // bleibt auch bei angezeigtem Treffer aktiv, damit das System den Tag
    // nicht zusätzlich meldet („NFC-Tag gefunden“); neue Tags werden über
    // [paused] ignoriert.
    NfcTagReader(enabled = nfcEnabled) { id ->
        if (!paused) {
            detected = id
            paused = true
            vibrate()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (cameraEnabled && permissionGranted) {
            CameraPreview(
                paused = paused,
                knownIds = knownIds,
                onIds = { ids ->
                    if (!paused && ids.isNotEmpty()) {
                        detected = ids.first()
                        paused = true
                        vibrate()
                    }
                },
            )
            ScanOverlay()
        } else if (!cameraEnabled) {
            NfcBackdrop(
                nfcReady = nfcReady,
                nfcOff = nfcOff,
            )
        } else {
            PermissionRequest(
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}"),
                        ),
                    )
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.38f))
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.Close, contentDescription = "Schließen", tint = Color.White)
            }
            Text(
                text = if (cameraEnabled) "Spool-ID scannen" else "NFC-Tag scannen",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            val detectedId = detected
            if (detectedId != null) {
                val spool = findSpool(detectedId)
                DetectedCard(
                    id = detectedId,
                    spool = spool,
                    onOpen = { openOrCreate(detectedId) },
                    onWeigh = { onWeigh(detectedId) },
                    onLocation = { locationId = detectedId },
                    onContinue = {
                        detected = null
                        paused = false
                    },
                    onManual = { showManual = true },
                )
            } else {
                HintCard(
                    onManual = { showManual = true },
                    cameraVisible = cameraEnabled && permissionGranted,
                    nfcEnabled = nfcEnabled,
                    nfcReady = nfcReady,
                    nfcOff = nfcOff,
                )
            }
        }
    }

    if (showManual) {
        ManualEntryDialog(
            onDismiss = { showManual = false },
            onConfirm = { id ->
                showManual = false
                openOrCreate(id)
            },
        )
    }

    createId?.let { id ->
        Dialog(
            onDismissRequest = { createId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Neue Spule anlegen",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "Die ID $id ist noch nicht in der Tabelle. Soll die neue " +
                            "Spule diese ID bekommen oder die nächste freie?",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            createId = null
                            onCreateWithId(id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("$id verwenden")
                    }
                    OutlinedButton(
                        onClick = {
                            createId = null
                            onCreateWithId("")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Nächste freie ID")
                    }
                    OutlinedButton(
                        onClick = { createId = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Abbrechen")
                    }
                }
            }
        }
    }

    // Schneller Lagerort-Wechsel direkt nach dem Scan – ohne Umweg über die
    // Spulendetails.
    locationId?.let { id ->
        val spool = findSpool(id)
        if (spool != null) {
            LocationDialog(
                location = spool.location,
                shelf = spool.shelf,
                compartment = spool.compartment,
                knownLocations = knownLocations,
                knownShelves = knownShelves,
                knownCompartments = knownCompartments,
                onDismiss = { locationId = null },
                onSave = { location, shelf, compartment ->
                    locationId = null
                    onSaveLocation(id, location, shelf, compartment)
                },
            )
        }
    }

    lockedNotice?.let { spool ->
        LockedNoticeDialog(
            spool = spool,
            reason = LockedNoticeReason.Scanned,
            onDismiss = { lockedNotice = null },
        )
    }
}

@Composable
internal fun CameraPreview(
    paused: Boolean,
    knownIds: Set<String>,
    onIds: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val currentOnIds by rememberUpdatedState(onIds)
    val currentKnownIds by rememberUpdatedState(knownIds)
    val analyzer = remember {
        SpoolScanAnalyzer(
            executor = executor,
            onIds = { ids -> currentOnIds(ids) },
            regionCenterY = SCAN_FRAME_CENTER_Y,
            regionHeight = SCAN_FRAME_HEIGHT,
            regionWidth = SCAN_FRAME_WIDTH,
        )
    }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    SideEffect {
        analyzer.enabled = !paused
        analyzer.knownIds = currentKnownIds
    }

    // Nach dem Fortsetzen kurz Zeit zum Scharfstellen geben und auf die Mitte
    // des Scan-Rahmens fokussieren.
    LaunchedEffect(paused, camera) {
        if (paused) return@LaunchedEffect
        delay(250)
        val cam = camera ?: return@LaunchedEffect
        val width = previewView.width
        val height = previewView.height
        if (width > 0 && height > 0) {
            val point = previewView.meteringPointFactory.createPoint(
                width / 2f,
                height * SCAN_FRAME_CENTER_Y,
            )
            runCatching {
                cam.cameraControl.startFocusAndMetering(
                    FocusMeteringAction.Builder(
                        point,
                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                    ).build(),
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
            analyzer.close()
        }
    }

    LaunchedEffect(Unit) {
        try {
            val provider = withContext(Dispatchers.IO) {
                ProcessCameraProvider.getInstance(context).get()
            }
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                android.util.Size(1920, 1080),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            ),
                        )
                        .build(),
                )
                .build()
            analysis.setAnalyzer(executor, analyzer)

            provider.unbindAll()
            camera = provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
            )
        } catch (e: Exception) {
            cameraError = "Kamera konnte nicht gestartet werden: ${e.message}"
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { analyzer.updateViewSize(it.width, it.height) },
        )

        SmallFloatingActionButton(
            onClick = {
                torchOn = !torchOn
                camera?.cameraControl?.enableTorch(torchOn)
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 68.dp, end = 12.dp),
            containerColor = Color.Black.copy(alpha = 0.45f),
            contentColor = Color.White,
        ) {
            Icon(
                imageVector = if (torchOn) Icons.Default.FlashOff else Icons.Default.FlashOn,
                contentDescription = if (torchOn) "Licht aus" else "Licht an",
            )
        }

        cameraError?.let { message ->
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
internal fun ScanOverlay() {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.fillMaxSize()) {
        val scrim = Color.Black.copy(alpha = 0.55f)
        val holeWidth = size.width * SCAN_FRAME_WIDTH
        val holeHeight = size.height * SCAN_FRAME_HEIGHT
        val left = (size.width - holeWidth) / 2f
        val top = size.height * SCAN_FRAME_CENTER_Y - holeHeight / 2f

        drawRect(scrim, Offset.Zero, Size(size.width, top))
        drawRect(
            scrim,
            Offset(0f, top + holeHeight),
            Size(size.width, size.height - top - holeHeight),
        )
        drawRect(scrim, Offset(0f, top), Size(left, holeHeight))
        drawRect(
            scrim,
            Offset(left + holeWidth, top),
            Size(size.width - left - holeWidth, holeHeight),
        )

        val corner = 30.dp.toPx()
        val stroke = 4.dp.toPx()

        fun bracket(x: Float, y: Float, dx: Float, dy: Float) {
            drawLine(accent, Offset(x, y), Offset(x + dx, y), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(accent, Offset(x, y), Offset(x, y + dy), strokeWidth = stroke, cap = StrokeCap.Round)
        }

        bracket(left, top, corner, corner)
        bracket(left + holeWidth, top, -corner, corner)
        bracket(left, top + holeHeight, corner, -corner)
        bracket(left + holeWidth, top + holeHeight, -corner, -corner)
    }
}

@Composable
private fun HintCard(
    onManual: () -> Unit,
    cameraVisible: Boolean,
    nfcEnabled: Boolean,
    nfcReady: Boolean,
    nfcOff: Boolean,
) {
    val nfcStatus = when {
        !nfcEnabled -> null
        !nfcReady -> "Dieses Gerät hat kein NFC."
        nfcOff -> "NFC ist ausgeschaltet – bitte in den Android-Einstellungen aktivieren."
        else -> null
    }
    val nfcText = when {
        !nfcEnabled -> null
        nfcStatus != null -> nfcStatus
        cameraVisible -> "Oder einen beschriebenen NFC-Tag auflegen."
        else -> "Halte einen beschriebenen NFC-Tag an die NFC-Stelle des Geräts."
    }
    val title = when {
        cameraVisible && nfcText != null -> "ID scannen oder NFC-Tag auflegen"
        cameraVisible -> "ID in den Rahmen halten"
        !nfcReady -> "Kein NFC verfügbar"
        nfcOff -> "NFC ist ausgeschaltet"
        nfcText != null -> "NFC-Tag auflegen"
        else -> "Keine Erfassung aktiv"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cameraGlassSurface()
            .padding(16.dp),
    ) {
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        if (cameraVisible) {
            Text(
                text = "ID deutlich in den Rahmen schreiben, z. B. ID0001 – gedruckt " +
                    "oder mit kräftigem Stift. Barcodes werden auch erkannt.",
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (cameraVisible && nfcText != null) Spacer(Modifier.height(6.dp))
        if (nfcText != null) {
            Text(
                text = nfcText,
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (!cameraVisible && nfcText == null) {
            Text(
                text = "Du kannst die ID auch manuell eingeben.",
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onManual) {
            Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Manuell eingeben", color = Color.White)
        }
    }
}

/** Hintergrund, wenn nur NFC gelesen wird (keine Kamera). */
@Composable
private fun NfcBackdrop(nfcReady: Boolean, nfcOff: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_nfc),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(72.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = when {
                !nfcReady -> "Kein NFC verfügbar"
                nfcOff -> "NFC ist ausgeschaltet"
                else -> "NFC-Tag auflegen"
            },
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                !nfcReady -> "Dieses Gerät hat keine NFC-Hardware. Du kannst die ID " +
                    "manuell eingeben oder in den Einstellungen die Kamera wählen."
                nfcOff -> "Bitte NFC in den Android-Einstellungen einschalten. " +
                    "Danach den Tag an die Rückseite des Geräts halten."
                else -> "Halte den Tag an die NFC-Stelle des Geräts. Die Spule " +
                    "öffnet sich wie bei einem Scan."
            },
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DetectedCard(
    id: String,
    spool: Spool?,
    onOpen: () -> Unit,
    onWeigh: () -> Unit,
    onLocation: () -> Unit,
    onContinue: () -> Unit,
    onManual: () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .cameraGlassSurface()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ID erkannt",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Text(
                        text = id,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (spool != null) {
                    ColorSwatch(spool.colorHex, size = 38.dp)
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = spool?.let { "${it.displayName} · ${formatGrams(it.remaining)} Rest · ${it.locationLine()}" }
                    ?: "Diese ID ist noch nicht in der Tabelle. Du kannst sie jetzt anlegen.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.75f),
            )

            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onOpen, modifier = Modifier.weight(1f)) {
                    Text(if (spool != null) "Öffnen" else "Neu anlegen")
                }
                OutlinedIconButton(
                    onClick = onContinue,
                    colors = IconButtonDefaults.outlinedIconButtonColors(
                        contentColor = Color.White,
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                ) {
                    Icon(
                        Icons.Default.FilterCenterFocus,
                        contentDescription = "Weiter scannen",
                    )
                }
            }
            if (spool != null) {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = onWeigh, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        Icons.Default.Scale,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Schnelländerung")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onLocation,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Icon(
                        Icons.Default.Place,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Lagerort ändern")
                }
            }
            TextButton(onClick = onManual) {
                Text("Andere ID eingeben", color = Color.White)
            }
        }
    }
}

@Composable
internal fun PermissionRequest(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Kamera-Zugriff nötig",
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Zum Scannen der Spool-ID braucht die App Zugriff auf die Kamera. " +
                "Bilder werden nur auf dem Gerät ausgewertet.",
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRequest) { Text("Berechtigung erteilen") }
        TextButton(onClick = onOpenSettings) {
            Text("App-Einstellungen öffnen", color = Color.White)
        }
    }
}

@Composable
internal fun ManualEntryDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    confirmLabel: String = "Öffnen",
) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Spool-ID eingeben",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Zum Beispiel ID0001. Auch „0001“ wird zu ID0001 ergänzt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.uppercase()
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = {
                            val id = SpoolIdParser.normalizeManual(input)
                            if (id == null) {
                                error = "Bitte eine ID wie ID0001 eingeben."
                            } else {
                                onConfirm(id)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}
