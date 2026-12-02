package de.druckwerk.filament.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.min

/**
 * Durchmesser der Zielmarke relativ zur kürzeren Bildschirmseite.
 * Muss zum Auswertebereich in [ColorSampleAnalyzer] passen.
 */
private const val RETICLE_FRACTION = 0.14f

/**
 * Bereich der Bildmitte, der für die Farbmessung gemittelt wird.
 * Bezieht sich auf die kürzere Seite des Analysebildes (16:9).
 */
private const val SAMPLE_RADIUS_FRACTION = 0.11f

/**
 * Kamera-Dialog zur Farberkennung. Richtet die Kamera auf das Filament,
 * mittelt die Farbe in der Zielmarke und liefert den HEX-Wert zurück.
 */
@Composable
fun ColorCameraDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val context = LocalContext.current

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> permissionGranted = granted }

    LaunchedEffect(Unit) {
        if (!permissionGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            if (permissionGranted) {
                ColorCameraContent(
                    initialHex = initialHex,
                    onDismiss = onDismiss,
                    onConfirm = onConfirm,
                )
            } else {
                CameraPermissionContent(
                    onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onOpenSettings = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun ColorCameraContent(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val initial = initialHex.trim()
        .takeIf { parseHexColor(it) != null }
        ?.uppercase()
    var detectedHex by remember { mutableStateOf(initial) }
    val systemInsets = LocalDialogSystemInsets.current

    Box(modifier = Modifier.fillMaxSize()) {
        ColorCameraPreview(
            modifier = Modifier.fillMaxSize(),
            onHex = { hex -> detectedHex = hex },
        )

        ReticleOverlay()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.38f))
                .padding(top = systemInsets.top)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Schließen", tint = Color.White)
            }
            Text(
                text = "Farbe erkennen",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = systemInsets.bottom)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CameraColorPanel(
                hex = detectedHex,
                onDismiss = onDismiss,
                onConfirm = { detectedHex?.let(onConfirm) },
            )
        }
    }
}

@Composable
private fun CameraColorPanel(
    hex: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val color = hex?.let { parseHexColor(it) } ?: Color.Transparent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cameraGlassSurface()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Erkannte Farbe",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = hex ?: "Wird erkannt …",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Text(
            text = "Markierung auf die Filamentfarbe richten – der Kreis wird gemittelt.",
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text("Abbrechen")
            }
            Button(
                onClick = onConfirm,
                enabled = hex != null,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text("Übernehmen")
            }
        }
    }
}

@Composable
private fun CameraPermissionContent(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val systemInsets = LocalDialogSystemInsets.current
    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = systemInsets.top)
                .padding(4.dp),
        ) {
            Icon(Icons.Default.Close, contentDescription = "Schließen", tint = Color.White)
        }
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
                text = "Für die Farberkennung braucht die App Zugriff auf die Kamera. " +
                    "Die Bilder werden nur auf dem Gerät ausgewertet und nicht gespeichert.",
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
}

@Composable
private fun ColorCameraPreview(
    modifier: Modifier = Modifier,
    onHex: (String) -> Unit,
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
    val currentOnHex by rememberUpdatedState(onHex)
    val analyzer = remember {
        ColorSampleAnalyzer { hex ->
            previewView.post { currentOnHex(hex) }
        }
    }

    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    // Nach dem Start kurz Zeit zum Scharfstellen geben und auf die Bildmitte
    // fokussieren, damit die Zielmarke eine scharfe Farbfläche sieht.
    LaunchedEffect(camera) {
        val cam = camera ?: return@LaunchedEffect
        delay(250)
        val width = previewView.width
        val height = previewView.height
        if (width > 0 && height > 0) {
            val point = previewView.meteringPointFactory.createPoint(width / 2f, height / 2f)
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
            provider?.unbindAll()
            executor.shutdown()
        }
    }

    LaunchedEffect(Unit) {
        try {
            val cameraProvider = withContext(Dispatchers.IO) {
                ProcessCameraProvider.getInstance(context).get()
            }
            provider = cameraProvider
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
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

            cameraProvider.unbindAll()
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
            )
        } catch (e: Exception) {
            cameraError = "Kamera konnte nicht gestartet werden: ${e.message}"
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        SmallFloatingActionButton(
            onClick = {
                torchOn = !torchOn
                runCatching { camera?.cameraControl?.enableTorch(torchOn) }
                    .onFailure { torchOn = false }
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = LocalDialogSystemInsets.current.top + 68.dp, end = 12.dp),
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
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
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

/** Zielmarke in der Bildmitte; entspricht dem ausgewerteten Bereich. */
@Composable
private fun ReticleOverlay() {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) * RETICLE_FRACTION
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius,
            center = center,
            style = Stroke(width = 3.dp.toPx()),
        )
        drawCircle(
            color = accent,
            radius = radius * 0.32f,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(color = accent, radius = 3.dp.toPx(), center = center)
    }
}

/**
 * Wertet die Bildmitte aus und meldet den HEX-Wert der gemittelten Farbe.
 * Sehr helle und sehr dunkle Stichproben werden abgeschnitten, damit
 * Glanzlichter und Schatten das Ergebnis nicht verfälschen.
 */
internal class ColorSampleAnalyzer(
    private val onHex: (String) -> Unit,
) : ImageAnalysis.Analyzer {
    private var lastUpdate = 0L
    private var lastHex: String? = null

    override fun analyze(image: ImageProxy) {
        try {
            if (image.format != PixelFormat.RGBA_8888) return
            val now = SystemClock.elapsedRealtime()
            if (now - lastUpdate < 150L) return
            lastUpdate = now

            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val width = image.width
            val height = image.height
            if (width < 8 || height < 8) return

            val centerX = width / 2
            val centerY = height / 2
            val radius = (min(width, height) * SAMPLE_RADIUS_FRACTION)
                .toInt()
                .coerceAtLeast(8)
            val step = (radius / 24f).toInt().coerceAtLeast(1)
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val limit = buffer.limit()

            val samples = ArrayList<Int>(64)
            var dy = -radius
            while (dy <= radius) {
                val y = centerY + dy
                if (y in 0 until height) {
                    var dx = -radius
                    while (dx <= radius) {
                        if (dx * dx + dy * dy <= radius * radius) {
                            val x = centerX + dx
                            if (x in 0 until width) {
                                val index = y * rowStride + x * pixelStride
                                if (index + 3 < limit) {
                                    val r = buffer.get(index).toInt() and 0xFF
                                    val g = buffer.get(index + 1).toInt() and 0xFF
                                    val b = buffer.get(index + 2).toInt() and 0xFF
                                    val a = buffer.get(index + 3).toInt() and 0xFF
                                    if (a >= 128) {
                                        samples.add((r shl 16) or (g shl 8) or b)
                                    }
                                }
                            }
                        }
                        dx += step
                    }
                }
                dy += step
            }

            val hex = averageColorHex(samples.toIntArray()) ?: return
            if (hex != lastHex) {
                lastHex = hex
                onHex(hex)
            }
        } finally {
            image.close()
        }
    }
}

/**
 * Mittelt RGB-Stichproben (0xRRGGBB) und liefert einen HEX-Wert.
 * Die hellsten und dunkelsten 15 % werden ignoriert. `null`, wenn keine
 * brauchbare Farbe erkannt wurde (z. B. Kamera noch dunkel).
 */
internal fun averageColorHex(colors: IntArray): String? {
    if (colors.isEmpty()) return null
    val sorted = colors.sortedBy { colorLuminance(it) }
    val trim = (sorted.size * 0.15f).toInt()
        .coerceAtMost((sorted.size - 1) / 2)
    val kept = if (trim > 0) sorted.subList(trim, sorted.size - trim) else sorted
    if (kept.isEmpty()) return null

    var red = 0L
    var green = 0L
    var blue = 0L
    for (color in kept) {
        red += (color shr 16) and 0xFF
        green += (color shr 8) and 0xFF
        blue += color and 0xFF
    }
    val count = kept.size
    val r = (red / count).toInt()
    val g = (green / count).toInt()
    val b = (blue / count).toInt()
    if (maxOf(r, g, b) < 10) return null
    return String.format(Locale.US, "#%06X", (r shl 16) or (g shl 8) or b)
}

private fun colorLuminance(color: Int): Int {
    val r = (color shr 16) and 0xFF
    val g = (color shr 8) and 0xFF
    val b = color and 0xFF
    return (299 * r + 587 * g + 114 * b) / 1000
}
