package de.druckwerk.filament.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import de.druckwerk.filament.data.ScanVibration
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.scan.SpoolIdParser
import kotlinx.coroutines.delay

/** Wartezeit nach dem Speichern, damit dieselbe ID nicht sofort erneut erkannt wird. */
private const val RESUME_DELAY_MS = 1200L

/**
 * Inventur: Eine Spule nach der anderen scannen, Messwert eintragen, speichern –
 * danach ist die Kamera sofort wieder bereit für die nächste Spule.
 */
@Composable
fun InventorySessionScreen(
    spools: List<Spool>,
    readOnly: Boolean,
    onBack: () -> Unit,
    onSaveWeight: (
        id: String,
        measured: String,
        location: String,
        shelf: String,
        compartment: String,
        spoolWeight: String,
    ) -> Unit,
    onDeleteSpool: (id: String) -> Unit = {},
    scanVibration: ScanVibration = ScanVibration.MEDIUM,
) {
    val context = LocalContext.current
    val vibrate = rememberScanVibration(scanVibration)

    val knownLocations = remember(spools) { knownValues(spools) { it.location } }
    val knownShelves = remember(spools) { knownValues(spools) { it.shelf } }
    val knownCompartments = remember(spools) { knownValues(spools) { it.compartment } }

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
        if (!permissionGranted && !readOnly) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var scannedId by remember { mutableStateOf<String?>(null) }
    var manualEntry by remember { mutableStateOf(false) }
    var cooldown by remember { mutableStateOf(false) }
    var savedIds by remember { mutableStateOf(setOf<String>()) }
    var lastSaved by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<PendingCheck?>(null) }

    // Nach dem Speichern kurz pausieren, damit die eben gewogene Spule nicht
    // sofort wieder erkannt wird, während sie noch im Rahmen liegt.
    LaunchedEffect(cooldown) {
        if (cooldown) {
            delay(RESUME_DELAY_MS)
            cooldown = false
        }
    }

    val scannedSpool = scannedId?.let { id ->
        spools.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
    val paused = scannedId != null || manualEntry || pending != null || cooldown

    fun resumeScanning() {
        scannedId = null
        cooldown = true
    }

    fun save(
        spool: Spool,
        measured: Int,
        location: String,
        shelf: String,
        compartment: String,
        spoolWeight: String,
    ) {
        onSaveWeight(
            spool.id,
            measured.toString(),
            location,
            shelf,
            compartment,
            spoolWeight,
        )
        savedIds = savedIds + spool.id
        val enteredSpool = spoolWeight.trim().toIntOrNull()
        val effectiveSpool = when {
            enteredSpool != null -> enteredSpool
            spool.spoolWeight == 0 -> 0
            else -> spool.spoolWeight
        }
        val rest = effectiveSpool?.let { (measured - it).coerceAtLeast(0) }
        lastSaved = buildString {
            append(spool.id)
            if (rest != null) append(" · $rest g Rest")
            val place = listOf(location, shelf, compartment)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (place.isNotBlank()) append(" · $place")
        }
        resumeScanning()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (readOnly) Color.Transparent else Color.Black),
    ) {
        if (readOnly) {
            ReadOnlyNotice(onBack = onBack)
            return@Box
        }

        if (permissionGranted) {
            CameraPreview(
                paused = paused,
                knownIds = spools.map { it.id }.toSet(),
                onIds = { ids ->
                    if (!paused && ids.isNotEmpty()) {
                        scannedId = ids.first()
                        vibrate()
                    }
                },
            )
            ScanOverlay()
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
                Icon(Icons.Default.Close, contentDescription = "Beenden", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Inventur",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (savedIds.isEmpty()) {
                        "Noch keine Spule erfasst"
                    } else {
                        "${savedIds.size} Spule(n) erfasst"
                    },
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            val spool = scannedSpool
            when {
                spool != null -> {
                    WeightEntryCard(
                        spool = spool,
                        knownLocations = knownLocations,
                        knownShelves = knownShelves,
                        knownCompartments = knownCompartments,
                        onSave = { measured, location, shelf, compartment, spoolWeight ->
                            val checkSpool = if (spool.spoolWeight == 0) {
                                spoolWeight.trim().toIntOrNull()
                                    ?.let { spool.copy(spoolWeight = it) }
                                    ?: spool
                            } else {
                                spool
                            }
                            val check = checkMeasuredWeight(checkSpool, measured)
                            when (check) {
                                WeightCheck.Ok ->
                                    save(
                                        spool,
                                        measured,
                                        location,
                                        shelf,
                                        compartment,
                                        spoolWeight,
                                    )
                                WeightCheck.Empty -> Unit
                                else -> pending = PendingCheck(
                                    measured,
                                    check,
                                    location,
                                    shelf,
                                    compartment,
                                    spoolWeight,
                                )
                            }
                        },
                        onSkip = { resumeScanning() },
                        onManual = { manualEntry = true },
                    )
                }

                scannedId != null -> {
                    UnknownIdCard(
                        id = scannedId.orEmpty(),
                        onContinue = { resumeScanning() },
                        onManual = { manualEntry = true },
                    )
                }

                else -> {
                    ScanHintCard(
                        savedCount = savedIds.size,
                        lastSaved = lastSaved,
                        onManual = { manualEntry = true },
                    )
                }
            }
            Spacer(Modifier.height(LocalBottomBarInset.current))
        }
    }

    if (manualEntry) {
        ManualEntryDialog(
            onDismiss = { manualEntry = false },
            confirmLabel = "Übernehmen",
            onConfirm = { input ->
                manualEntry = false
                scannedId = SpoolIdParser.normalizeManual(input)
            },
        )
    }

    val check = pending
    val spool = scannedSpool
    if (check != null && spool != null) {
        WeightCheckDialog(
            spool = spool,
            measured = check.measured,
            action = check.action,
            onDismiss = { pending = null },
            onConfirm = {
                pending = null
                if (check.action is WeightCheck.Delete) {
                    onDeleteSpool(spool.id)
                    lastSaved = "${spool.id} gelöscht"
                    resumeScanning()
                } else {
                    save(
                        spool,
                        check.measured,
                        check.location,
                        check.shelf,
                        check.compartment,
                        check.spoolWeight,
                    )
                }
            },
        )
    }
}

private data class PendingCheck(
    val measured: Int,
    val action: WeightCheck,
    val location: String,
    val shelf: String,
    val compartment: String,
    val spoolWeight: String,
)

@Composable
private fun ScanHintCard(
    savedCount: Int,
    lastSaved: String?,
    onManual: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cameraGlassSurface()
            .padding(16.dp),
    ) {
        Text(
            text = "Spule scannen",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "ID in den Rahmen halten, Messwert eintragen, speichern – " +
                "danach ist die Kamera direkt für die nächste Spule bereit.",
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodySmall,
        )
        if (lastSaved != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Zuletzt: $lastSaved",
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onManual) {
            Icon(
                Icons.Default.Keyboard,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("ID manuell eingeben", color = Color.White)
        }
    }
}

@Composable
private fun UnknownIdCard(
    id: String,
    onContinue: () -> Unit,
    onManual: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        tintAlpha = 0.9f,
    ) {
        Text(
            text = "ID nicht gefunden",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$id steht nicht in der Tabelle. Bitte die Spule zuerst anlegen " +
                "oder eine andere ID scannen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = onContinue, modifier = Modifier.weight(1f)) {
                Text("Weiter scannen")
            }
            OutlinedButton(onClick = onManual) {
                Text("Andere ID")
            }
        }
    }
}

@Composable
private fun WeightEntryCard(
    spool: Spool,
    knownLocations: List<String>,
    knownShelves: List<String>,
    knownCompartments: List<String>,
    onSave: (
        measured: Int,
        location: String,
        shelf: String,
        compartment: String,
        spoolWeight: String,
    ) -> Unit,
    onSkip: () -> Unit,
    onManual: () -> Unit,
) {
    var measured by remember(spool.id) { mutableStateOf("") }
    // Bei einem Refill (Leerspule 0 g) wird das Gewicht der Leerspule, auf die
    // das Filament beim Anbruch gesetzt wird, zusätzlich erfasst.
    var emptySpool by remember(spool.id) { mutableStateOf("") }
    var location by remember(spool.id) { mutableStateOf(spool.location) }
    var shelf by remember(spool.id) { mutableStateOf(spool.shelf) }
    var compartment by remember(spool.id) { mutableStateOf(spool.compartment) }
    var editLocation by remember(spool.id) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(spool.id) { focusRequester.requestFocus() }

    val isRefill = spool.spoolWeight == 0
    val enteredSpool = emptySpool.trim().toIntOrNull()
    val parsed = measured.trim().toIntOrNull()
    val effectiveSpool = if (isRefill) enteredSpool ?: 0 else spool.spoolWeight
    val newRest = parsed?.let { value ->
        effectiveSpool?.let { spoolWeight -> (value - spoolWeight).coerceAtLeast(0) }
    }

    fun placeLine(): String = listOfNotNull(
        location.takeIf { it.isNotBlank() },
        shelf.takeIf { it.isNotBlank() }?.let { "Regal $it" },
        compartment.takeIf { it.isNotBlank() }?.let { "Fach $it" },
    ).joinToString(" · ").ifBlank { "Kein Lagerort" }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        tintAlpha = 0.9f,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorSwatch(spool.colorHex, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${spool.id} · ${spool.displayName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Bisher ${formatGrams(spool.measuredWeight)} · " +
                        "Rest ${formatGrams(spool.remaining)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = measured,
            onValueChange = { measured = it.filter(Char::isDigit).take(5) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            label = { Text("Messwert (g)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )

        if (isRefill) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = emptySpool,
                onValueChange = { emptySpool = it.filter(Char::isDigit).take(5) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Leerspule (g) hinzufügen") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }

        Spacer(Modifier.height(8.dp))
        if (spool.spoolWeight == null) {
            Text(
                text = "Für diese Spule ist noch keine leere Spule hinterlegt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            val spoolLabel = when {
                isRefill && enteredSpool != null -> "Leerspule $enteredSpool g"
                isRefill -> "Refill (ohne Spule)"
                else -> "Leere Spule ${spool.spoolWeight} g"
            }
            Text(
                text = if (newRest != null) {
                    "$spoolLabel · neuer Rest $newRest g"
                } else {
                    spoolLabel
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lagerort",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = placeLine(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = { editLocation = !editLocation }) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(if (editLocation) "Fertig" else "Ändern")
            }
        }
        if (editLocation) {
            SuggestField(
                value = location,
                onValueChange = { location = it },
                options = knownLocations,
                label = "Ort",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SuggestField(
                    value = shelf,
                    onValueChange = { shelf = it },
                    options = knownShelves,
                    label = "Regal",
                    modifier = Modifier.weight(1f),
                )
                SuggestField(
                    value = compartment,
                    onValueChange = { compartment = it },
                    options = knownCompartments,
                    label = "Fach",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onSkip, modifier = Modifier.weight(1f)) {
                Text("Überspringen")
            }
            Button(
                onClick = {
                    parsed?.let {
                        onSave(
                            it,
                            location.trim(),
                            shelf.trim(),
                            compartment.trim(),
                            if (isRefill) emptySpool.trim() else "",
                        )
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = parsed != null && spool.spoolWeight != null,
            ) {
                Text("Speichern")
            }
        }
        TextButton(onClick = onManual) {
            Icon(
                Icons.Default.Keyboard,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Andere ID")
        }
    }
}

@Composable
private fun ReadOnlyNotice(onBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Nur-Lese-Tabelle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "In dieser Tabelle lassen sich keine Messwerte speichern.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = onBack) { Text("Zurück") }
        }
    }
}
