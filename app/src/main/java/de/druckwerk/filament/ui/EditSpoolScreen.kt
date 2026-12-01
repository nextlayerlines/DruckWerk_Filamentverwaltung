package de.druckwerk.filament.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.data.FILAMENT_CM3_PER_METER
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.TableProfile
import de.druckwerk.filament.data.dryingRecommendation
import de.druckwerk.filament.data.formatDryingDuration
import de.druckwerk.filament.data.normalizeDateInput
import de.druckwerk.filament.data.normalizePriceText
import de.druckwerk.filament.data.parseIsoDate
import de.druckwerk.filament.scan.SpoolIdParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSpoolScreen(
    existing: Spool?,
    initialId: String,
    isNew: Boolean,
    copyFrom: Spool? = null,
    busy: Boolean = false,
    spools: List<Spool> = emptyList(),
    tableName: String? = null,
    profiles: List<TableProfile> = emptyList(),
    activeProfileId: String? = null,
    onSelectTable: (String) -> Unit = {},
    onBack: () -> Unit,
    onCopy: (String) -> Unit = {},
    onSave: (id: String, fields: Map<String, String>) -> Unit,
) {
    val form = remember(existing?.id, copyFrom?.id, initialId) {
        // Beim Kopieren werden alle Daten der Vorlage übernommen, die ID aber
        // neu gewählt.
        SpoolForm(existing ?: copyFrom, initialId).also { form ->
            if (copyFrom != null) {
                form.id = initialId
            }
            if (existing == null) {
                // Neue Spule und Kopie: Das Anlagedatum ist immer heute und
                // wird nie aus der Vorlage übernommen.
                form.createdAt = LocalDate.now().toString()
            }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showColorCamera by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showTablePicker by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var lastSuggestion by remember { mutableStateOf<String?>(null) }
    var lastDensitySuggestion by remember { mutableStateOf<String?>(null) }
    var lastSpeedSuggestions by remember { mutableStateOf(SpeedSuggestions()) }
    var lastTemperatureSuggestions by remember { mutableStateOf(TemperatureSuggestions()) }
    val densityProvided = isNew && copyFrom?.density != null
    val knownMaterials = remember(spools) { knownValues(spools) { it.material } }
    val knownManufacturers = remember(spools) { manufacturerSuggestions(spools) }
    val knownLocations = remember(spools) { knownValues(spools) { it.location } }
    val knownShelves = remember(spools) { knownValues(spools) { it.shelf } }
    val knownCompartments = remember(spools) { knownValues(spools) { it.compartment } }
    val knownPrinters = remember(spools) { knownValues(spools) { it.printer } }
    val knownSlots = remember(spools) { knownValues(spools) { it.printerSlot } }
    // Beim Anlegen lässt sich die Zieltabelle direkt in der Kopfzeile wechseln.
    // Nur schreibbare, eingerichtete Tabellen sind als Ziel sinnvoll; Nur-Lese-
    // Tabellen würden das Speichern nur blockieren.
    val writableProfiles = remember(profiles) {
        profiles.filter { !it.readOnly && it.ready }
    }
    val canSwitchTable = isNew && writableProfiles.size > 1

    // Beim Anlegen: Füllgewicht aus vorhandenen Spulen des gleichen Herstellers
    // vorschlagen (z. B. JAYO → 1100 g), solange der Nutzer nichts eingetragen hat.
    if (isNew) {
        LaunchedEffect(form.manufacturer, form.material, spools) {
            val current = form.fillWeight
            if (current.isBlank() || current == lastSuggestion) {
                val suggested = suggestFillWeight(
                    spools = spools,
                    manufacturer = form.manufacturer,
                    material = form.material,
                )?.toString()
                if (suggested != null) {
                    form.fillWeight = suggested
                    lastSuggestion = suggested
                }
            }
        }
    }

    // Beim Anlegen: Dichte aus dem Bestand bzw. üblichen Materialwerten
    // übernehmen, solange der Nutzer nichts eingetragen hat.
    if (isNew) {
        LaunchedEffect(form.manufacturer, form.material, spools) {
            val current = form.density
            if (current.isBlank() || current == lastDensitySuggestion) {
                val suggested = suggestDensity(
                    spools = spools,
                    manufacturer = form.manufacturer,
                    material = form.material,
                )?.toString()?.replace('.', ',')
                if (suggested != null) {
                    form.density = suggested
                    lastDensitySuggestion = suggested
                } else if (current == lastDensitySuggestion) {
                    form.density = ""
                    lastDensitySuggestion = null
                }
            }
        }
    }
    // Das Dichtefeld erscheint nur, wenn weder Bestand noch Materialtabelle
    // einen Wert liefern und auch keine Kopiervorlage eine Dichte mitbringt.
    val showDensityField = !isNew || (lastDensitySuggestion == null && !densityProvided)

    // Beim Anlegen: Geschwindigkeiten von vorhandenen Spulen mit gleichem
    // Hersteller und gleichem Material übernehmen. Felder werden nur gefüllt,
    // solange sie leer sind oder noch den letzten Vorschlag enthalten.
    if (isNew) {
        LaunchedEffect(form.manufacturer, form.material, spools) {
            val previous = lastSpeedSuggestions
            val suggested = suggestSpeeds(
                spools = spools,
                manufacturer = form.manufacturer,
                material = form.material,
            )

            fun apply(
                current: String,
                old: Int?,
                new: Int?,
                set: (String) -> Unit,
            ) {
                if (current.isBlank() || current == old?.toString()) {
                    set(new?.toString().orEmpty())
                }
            }

            apply(form.firstLayerSpeed, previous.firstLayerSpeed, suggested?.firstLayerSpeed) {
                form.firstLayerSpeed = it
            }
            apply(form.printSpeedMin, previous.printSpeedMin, suggested?.printSpeedMin) {
                form.printSpeedMin = it
            }
            apply(form.printSpeedMax, previous.printSpeedMax, suggested?.printSpeedMax) {
                form.printSpeedMax = it
            }
            apply(
                form.printSpeedFastMin,
                previous.printSpeedFastMin,
                suggested?.printSpeedFastMin,
            ) {
                form.printSpeedFastMin = it
            }
            apply(
                form.printSpeedFastMax,
                previous.printSpeedFastMax,
                suggested?.printSpeedFastMax,
            ) {
                form.printSpeedFastMax = it
            }
            apply(form.ironingSpeed, previous.ironingSpeed, suggested?.ironingSpeed) {
                form.ironingSpeed = it
            }
            lastSpeedSuggestions = suggested ?: SpeedSuggestions()
        }
    }

    // Beim Anlegen: Temperaturen von vorhandenen Spulen mit gleichem Hersteller
    // und gleichem Material übernehmen. Felder werden nur gefüllt, solange sie
    // leer sind oder noch den letzten Vorschlag enthalten.
    if (isNew) {
        LaunchedEffect(form.manufacturer, form.material, spools) {
            val previous = lastTemperatureSuggestions
            val suggested = suggestTemperatures(
                spools = spools,
                manufacturer = form.manufacturer,
                material = form.material,
            )

            fun apply(
                current: String,
                old: Int?,
                new: Int?,
                set: (String) -> Unit,
            ) {
                if (current.isBlank() || current == old?.toString()) {
                    set(new?.toString().orEmpty())
                }
            }

            apply(form.nozzleMin, previous.nozzleMin, suggested?.nozzleMin) {
                form.nozzleMin = it
            }
            apply(form.nozzleMax, previous.nozzleMax, suggested?.nozzleMax) {
                form.nozzleMax = it
            }
            apply(form.nozzleFastMin, previous.nozzleFastMin, suggested?.nozzleFastMin) {
                form.nozzleFastMin = it
            }
            apply(form.nozzleFastMax, previous.nozzleFastMax, suggested?.nozzleFastMax) {
                form.nozzleFastMax = it
            }
            apply(form.bedMin, previous.bedMin, suggested?.bedMin) {
                form.bedMin = it
            }
            apply(form.bedMax, previous.bedMax, suggested?.bedMax) {
                form.bedMax = it
            }
            apply(form.firstLayerTemp, previous.firstLayerTemp, suggested?.firstLayerTemp) {
                form.firstLayerTemp = it
            }
            lastTemperatureSuggestions = suggested ?: TemperatureSuggestions()
        }
    }

    fun save() {
        if (busy) return
        error = null
        form.material = matchKnownMaterial(form.material, knownMaterials)
        form.manufacturer = matchKnownValue(form.manufacturer, knownManufacturers)
        val id: String = if (isNew) {
            val raw = form.id.trim()
            if (raw.isEmpty()) {
                "" // Backend vergibt die nächste freie ID.
            } else {
                SpoolIdParser.normalizeManual(raw) ?: run {
                    error = if (copyFrom != null) {
                        "Die gewählte Spool-ID ist ungültig."
                    } else {
                        "Die übernommene Spool-ID ist ungültig."
                    }
                    return
                }
            }
        } else {
            existing?.id.orEmpty()
        }
        if (form.material.isBlank()) {
            error = "Bitte ein Material angeben (z. B. PLA, PETG)."
            return
        }
        if (form.manufacturer.isBlank()) {
            error = "Bitte einen Hersteller angeben."
            return
        }
        if (form.color.isBlank()) {
            error = "Bitte eine Farbe angeben."
            return
        }
        if (form.colorHex.isBlank()) {
            error = "Bitte einen Farbwert angeben, z. B. #F8DE00."
            return
        }
        if (parseHexColor(form.colorHex) == null) {
            error = "Der Farbwert muss ein Hex-Wert sein, z. B. #F8DE00."
            return
        }
        if (form.spoolWeight.isBlank()) {
            error = "Bitte das Gewicht der leeren Spule angeben."
            return
        }
        if (form.measuredWeight.isBlank()) {
            error = "Bitte den Messwert angeben."
            return
        }
        val intFields = listOf(
            "Düse MIN" to form.nozzleMin,
            "Düse MAX" to form.nozzleMax,
            "Düse MIN schnell" to form.nozzleFastMin,
            "Düse MAX schnell" to form.nozzleFastMax,
            "Bett MIN" to form.bedMin,
            "Bett MAX" to form.bedMax,
            "Temperatur erste Schicht" to form.firstLayerTemp,
            "Erste Schicht" to form.firstLayerSpeed,
            "Normal MIN" to form.printSpeedMin,
            "Normal MAX" to form.printSpeedMax,
            "Schnell MIN" to form.printSpeedFastMin,
            "Schnell MAX" to form.printSpeedFastMax,
            "Ironing" to form.ironingSpeed,
            "Leere Spule" to form.spoolWeight,
            "Füllgewicht" to form.fillWeight,
            "Messwert" to form.measuredWeight,
            "Trocknungstemperatur" to form.dryTemp,
        )
        val badInt = intFields.firstOrNull { (_, value) ->
            value.isNotBlank() && value.trim().toIntOrNull() == null
        }
        if (badInt != null) {
            error = "${badInt.first}: bitte eine ganze Zahl eingeben."
            return
        }
        if (form.density.isNotBlank() &&
            form.density.trim().replace(',', '.').toDoubleOrNull() == null
        ) {
            error = "Dichte: bitte eine Zahl eingeben, z. B. 1,24."
            return
        }
        if (form.dryDuration.isNotBlank() &&
            form.dryDuration.trim().replace(',', '.').toDoubleOrNull() == null
        ) {
            error = "Trocknungsdauer: bitte eine Zahl in Stunden eingeben, z. B. 4 oder 6,5."
            return
        }
        if (form.lastDried.isNotBlank() && normalizeDateInput(form.lastDried) == null) {
            error = "Getrocknet am: bitte ein Datum wie 28.11.2026 eingeben."
            return
        }
        if (form.createdAt.isNotBlank() && normalizeDateInput(form.createdAt) == null) {
            error = "Angelegt am: bitte ein Datum wie 28.11.2026 eingeben."
            return
        }
        onSave(id, form.toFields())
    }

    fun requestBack() {
        if (isNew) showCancelDialog = true else onBack()
    }

    BackHandler(enabled = isNew && !showCancelDialog) {
        showCancelDialog = true
    }

    if (showCancelDialog) {
        Dialog(onDismissRequest = { showCancelDialog = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (copyFrom != null) "Kopie verwerfen?" else "Anlegen abbrechen?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Die eingegebenen Daten werden nicht gespeichert.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showCancelDialog = false },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            Text("Weiter bearbeiten", textAlign = TextAlign.Center)
                        }
                        Button(
                            onClick = {
                                showCancelDialog = false
                                onBack()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                        ) {
                            Text("Verwerfen")
                        }
                    }
                }
            }
        }
    }

    // Kopie der aktuellen Spule: neue ID wählen (nächste freie oder eigene).
    if (showCopyDialog) {
        CopySpoolDialog(
            spools = spools,
            onDismiss = { showCopyDialog = false },
            onCopy = { id ->
                showCopyDialog = false
                onCopy(id)
            },
        )
    }

    // Gleicher Tabellenwechsel wie in der Übersicht: Auswahl per Dialog,
    // aber nur schreibbare Tabellen als Ziel.
    if (showTablePicker) {
        TablePickerDialog(
            profiles = writableProfiles,
            activeProfileId = activeProfileId.orEmpty(),
            onDismiss = { showTablePicker = false },
            onSelect = onSelectTable,
            enabled = !busy,
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = {
                    val titleText = if (isNew) {
                        // Zeigt, in welche Tabelle die neue Spule geschrieben wird.
                        val base = if (copyFrom != null) "Spule kopieren" else "Neue Spule"
                        tableName?.takeIf { it.isNotBlank() }
                            ?.let { "$base ($it)" }
                            ?: base
                    } else {
                        "Spule bearbeiten"
                    }
                    if (canSwitchTable) {
                        Row(
                            modifier = Modifier
                                .clickable(enabled = !busy) { showTablePicker = true }
                                .padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = titleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = "Tabelle wechseln",
                            )
                        }
                    } else {
                        Text(
                            text = titleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { requestBack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    if (!isNew) {
                        IconButton(
                            onClick = { showCopyDialog = true },
                            enabled = !busy,
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Spule kopieren",
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.ime),
                    )
                    .padding(16.dp),
            ) {
                    error?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Button(
                        onClick = { save() },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text(if (isNew) "Spule anlegen" else "Speichern")
                    }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Section("Identifikation") {
                    OutlinedTextField(
                        value = form.id.ifBlank { "Automatisch" },
                        onValueChange = {},
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        singleLine = true,
                        label = { Text("Spool-ID") },
                        supportingText = {
                            Text(
                                when {
                                    !isNew -> "Die Spool-ID kann nicht geändert werden."
                                    form.id.isBlank() ->
                                        "Wird beim Anlegen automatisch als nächste freie ID vergeben."
                                    copyFrom != null -> "Eigene ID für die Kopie."
                                    else -> "Aus dem Scan übernommen."
                                },
                            )
                        },
                    )
                    SuggestField(
                        value = form.material,
                        onValueChange = { form.material = it },
                        options = knownMaterials,
                        label = "Material",
                        modifier = Modifier.fillMaxWidth(),
                        helper = "PLA, PETG, ABS, TPU …",
                        required = true,
                    )
                    SuggestField(
                        value = form.manufacturer,
                        onValueChange = { form.manufacturer = it },
                        options = knownManufacturers,
                        label = "Hersteller",
                        modifier = Modifier.fillMaxWidth(),
                        helper = "z. B. JAYO, Sunlu, Prusament …",
                        required = true,
                    )
                    FormField(
                        label = "Artikelnummer",
                        value = form.articleNumber,
                        onValueChange = { form.articleNumber = it },
                    )
                }
            }

            item {
                Section("Farbe") {
                    FormField(
                        label = "Farbe",
                        value = form.color,
                        onValueChange = { form.color = it },
                        helper = "z. B. gelb, schwarz, transparent",
                        required = true,
                    )
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FormField(
                            label = "Farbe HEX",
                            value = form.colorHex,
                            onValueChange = { form.colorHex = it.uppercase() },
                            helper = "#F8DE00",
                            required = true,
                            trailingIcon = {
                                Row {
                                    IconButton(onClick = { showColorPicker = true }) {
                                        Icon(
                                            Icons.Default.Palette,
                                            contentDescription = "Farbpicker öffnen",
                                        )
                                    }
                                    IconButton(onClick = { showColorCamera = true }) {
                                        Icon(
                                            Icons.Default.PhotoCamera,
                                            contentDescription = "Farbe mit Kamera erkennen",
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        // Gewählte Farbe direkt hinter dem HEX-Wert.
                        // Der Textfeldrahmen beginnt innerhalb von FormField etwas
                        // unterhalb der Zeilenoberkante; der Kreis bekommt denselben
                        // Versatz, damit beide Rahmen exakt auf einer Höhe liegen.
                        ColorSwatch(
                            hex = form.colorHex,
                            size = 56.dp,
                            modifier = Modifier.padding(top = 6.5.dp),
                            onClick = { showColorPicker = true },
                        )
                    }
                }
            }

            item {
                Section("Temperaturen (°C)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            label = "Düse MIN",
                            value = form.nozzleMin,
                            onValueChange = { form.nozzleMin = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormField(
                            label = "Düse MAX",
                            value = form.nozzleMax,
                            onValueChange = { form.nozzleMax = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            label = "Düse MIN schnell",
                            value = form.nozzleFastMin,
                            onValueChange = { form.nozzleFastMin = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormField(
                            label = "Düse MAX schnell",
                            value = form.nozzleFastMax,
                            onValueChange = { form.nozzleFastMax = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            label = "Bett MIN",
                            value = form.bedMin,
                            onValueChange = { form.bedMin = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormField(
                            label = "Bett MAX",
                            value = form.bedMax,
                            onValueChange = { form.bedMax = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FormField(
                        label = "Temperatur erste Schicht",
                        value = form.firstLayerTemp,
                        onValueChange = { form.firstLayerTemp = it.filter(Char::isDigit) },
                        keyboardType = KeyboardType.Number,
                        helper = "Düsentemperatur für die erste Schicht, z. B. 215",
                    )
                }
            }

            item {
                Section("Geschwindigkeiten (mm/s)") {
                    FormField(
                        label = "Erste Schicht",
                        value = form.firstLayerSpeed,
                        onValueChange = { form.firstLayerSpeed = it.filter(Char::isDigit) },
                        keyboardType = KeyboardType.Number,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            label = "Normal MIN",
                            value = form.printSpeedMin,
                            onValueChange = { form.printSpeedMin = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormField(
                            label = "Normal MAX",
                            value = form.printSpeedMax,
                            onValueChange = { form.printSpeedMax = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            label = "Schnell MIN",
                            value = form.printSpeedFastMin,
                            onValueChange = {
                                form.printSpeedFastMin = it.filter(Char::isDigit)
                            },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormField(
                            label = "Schnell MAX",
                            value = form.printSpeedFastMax,
                            onValueChange = {
                                form.printSpeedFastMax = it.filter(Char::isDigit)
                            },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FormField(
                        label = "Ironing",
                        value = form.ironingSpeed,
                        onValueChange = { form.ironingSpeed = it.filter(Char::isDigit) },
                        keyboardType = KeyboardType.Number,
                    )
                }
            }

            item {
                Section("Gewichte") {
                    if (showDensityField) {
                        FormField(
                            label = "Dichte (g/cm³)",
                            value = form.density,
                            onValueChange = { form.density = it },
                            keyboardType = KeyboardType.Decimal,
                            helper = "z. B. 1,24",
                        )
                    } else {
                        Text(
                            text = "Dichte: ${form.density} g/cm³ (automatisch übernommen)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val refill = form.spoolWeight.trim() == "0"
                    var lastSpoolWeight by remember {
                        mutableStateOf(
                            if (form.spoolWeight.trim() == "0") "" else form.spoolWeight,
                        )
                    }
                    GlassSegmentedControl(
                        options = listOf("Mit Spule", "Refill"),
                        selectedIndex = if (refill) 1 else 0,
                        onSelect = { index ->
                            if (index == 1) {
                                if (!refill) lastSpoolWeight = form.spoolWeight
                                form.spoolWeight = "0"
                            } else if (refill) {
                                form.spoolWeight = lastSpoolWeight
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!refill) {
                            FormField(
                                label = "Leere Spule (g)",
                                value = form.spoolWeight,
                                onValueChange = { form.spoolWeight = it.filter(Char::isDigit) },
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                                required = true,
                            )
                        }
                        FormField(
                            label = "Messwert (g)",
                            value = form.measuredWeight,
                            onValueChange = { form.measuredWeight = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                            required = true,
                        )
                    }
                    if (refill) {
                        Text(
                            text = "Refill: ohne Spule gewogen, kein Spulengewicht.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FormField(
                        label = "Füllgewicht (g)",
                        value = form.fillWeight,
                        onValueChange = { form.fillWeight = it.filter(Char::isDigit) },
                        keyboardType = KeyboardType.Number,
                        helper = "Netto-Gewicht der vollen Spule, z. B. 1100 g bei JAYO. " +
                            "Ohne Angabe: 1000 g.",
                    )
                    val rest = form.measuredWeight.trim().toIntOrNull()?.let { m ->
                        form.spoolWeight.trim().toIntOrNull()?.let { s -> (m - s).coerceAtLeast(0) }
                    }
                    val meters = rest?.let { grams ->
                        form.density.trim().replace(',', '.').toDoubleOrNull()
                            ?.takeIf { it > 0 }
                            ?.let { density -> grams / (density * FILAMENT_CM3_PER_METER) }
                    }
                    Text(
                        text = "Rest: ${rest?.let { "$it g" } ?: "–"} · " +
                            "${formatMeters(meters)} (wird im Sheet berechnet)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Section("Lagerort") {
                    SuggestField(
                        value = form.location,
                        onValueChange = { form.location = it },
                        options = knownLocations,
                        label = "Ort",
                        modifier = Modifier.fillMaxWidth(),
                        helper = "Vorhandenen Ort wählen oder neu eingeben",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SuggestField(
                            value = form.shelf,
                            onValueChange = { form.shelf = it },
                            options = knownShelves,
                            label = "Regal",
                            modifier = Modifier.weight(1f),
                        )
                        SuggestField(
                            value = form.compartment,
                            onValueChange = { form.compartment = it },
                            options = knownCompartments,
                            label = "Fach",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                Section("Drucker") {
                    SuggestField(
                        value = form.printer,
                        onValueChange = { form.printer = it },
                        options = knownPrinters,
                        label = "Drucker",
                        modifier = Modifier.fillMaxWidth(),
                        helper = "Leer lassen, wenn die Spule im Lager liegt",
                        clearOnFocus = true,
                    )
                    SuggestField(
                        value = form.printerSlot,
                        onValueChange = { form.printerSlot = it },
                        options = knownSlots,
                        label = "Slot / AMS",
                        modifier = Modifier.fillMaxWidth(),
                        helper = "z. B. AMS 1 oder Fach 2",
                        clearOnFocus = true,
                    )
                }
            }

            item {
                Section("Trocknung") {
                    DateField(
                        label = "Getrocknet am",
                        value = form.lastDried,
                        onValueChange = { form.lastDried = it },
                        helper = "Datum der letzten Trocknung",
                    )
                    val recommendation = dryingRecommendation(form.material)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            label = "Temperatur (°C)",
                            value = form.dryTemp,
                            onValueChange = { form.dryTemp = it.filter(Char::isDigit) },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FormField(
                            label = "Dauer (h)",
                            value = form.dryDuration,
                            onValueChange = { form.dryDuration = sanitizeDecimal(it) },
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = "Empfehlung für ${form.material.ifBlank { "dieses Material" }}: " +
                            "${recommendation.temperature} °C · " +
                            formatDryingDuration(recommendation.hours),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Section("Bezug") {
                    FormField(
                        label = "Preis (€)",
                        value = form.price,
                        onValueChange = { form.price = sanitizeDecimal(it) },
                        keyboardType = KeyboardType.Decimal,
                        helper = "z. B. 14,99",
                    )
                    FormField(
                        label = "Bezugsquelle",
                        value = form.source,
                        onValueChange = { form.source = it },
                    )
                }
            }

            item {
                Section("Notizen") {
                    OutlinedTextField(
                        value = form.note,
                        onValueChange = { form.note = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notizen") },
                        minLines = 3,
                    )
                }
            }

            // Beim Anlegen (auch beim Kopieren) wird das Datum automatisch
            // gesetzt; eine Abfrage im Dialog ist daher nicht nötig.
            if (!isNew) {
                item {
                    Section("Erfassung") {
                        val editable = form.createdAt.isBlank()
                        DateField(
                            label = "Angelegt am",
                            value = form.createdAt,
                            onValueChange = { form.createdAt = it },
                            helper = if (editable) {
                                "Datum, an dem die Spule angelegt wurde"
                            } else {
                                "Vorhandenes Anlagedatum – nicht mehr änderbar"
                            },
                            enabled = editable,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            initialHex = form.colorHex,
            onDismiss = { showColorPicker = false },
            onConfirm = { hex ->
                form.colorHex = hex
                showColorPicker = false
            },
        )
    }

    if (showColorCamera) {
        ColorCameraDialog(
            initialHex = form.colorHex,
            onDismiss = { showColorCamera = false },
            onConfirm = { hex ->
                form.colorHex = hex
                showColorCamera = false
            },
        )
    }

    if (busy) {
        Dialog(onDismissRequest = {}) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (isNew) "Spule wird angelegt …" else "Änderungen werden gespeichert …",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Die Daten werden in die Tabelle geschrieben.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Bitte kurz warten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    helper: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    required: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(if (required) "$label *" else label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        supportingText = helper?.let { { Text(it) } },
        trailingIcon = trailingIcon,
    )
}

/**
 * Datumsfeld mit Kalender-Auswahl. Die Tastatur bleibt geschlossen; der Wert
 * wird als ISO-Datum gespeichert und in deutscher Schreibweise angezeigt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    helper: String? = null,
    enabled: Boolean = true,
) {
    var showPicker by remember { mutableStateOf(false) }
    val parsed = parseIsoDate(value)
    val display = parsed?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) ?: value

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = display,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            supportingText = helper?.let { { Text(it) } },
            trailingIcon = {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = "Datum auswählen",
                )
            },
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .semantics { contentDescription = "$label: $display" }
                .clickable(enabled = enabled) { showPicker = true },
        )
    }

    if (showPicker) {
        val initial = parsed ?: LocalDate.now()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )
        Dialog(
            onDismissRequest = { showPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            // Der Kalender braucht seine volle Breite (360 dp). Mit der
            // Standard-Dialogbreite würden Samstag und Sonntag abgeschnitten.
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Datum wählen",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    DatePicker(
                        state = state,
                        showModeToggle = false,
                        title = null,
                        colors = DatePickerDefaults.colors(
                            containerColor = Color.Transparent,
                            headlineContentColor = MaterialTheme.colorScheme.onSurface,
                            weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            subheadContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            navigationContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            yearContentColor = MaterialTheme.colorScheme.onSurface,
                            currentYearContentColor = MaterialTheme.colorScheme.primary,
                            selectedYearContentColor = MaterialTheme.colorScheme.onPrimary,
                            selectedYearContainerColor = MaterialTheme.colorScheme.primary,
                            dayContentColor = MaterialTheme.colorScheme.onSurface,
                            selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                            selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                            todayContentColor = MaterialTheme.colorScheme.primary,
                            todayDateBorderColor = MaterialTheme.colorScheme.primary,
                            dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        ),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showPicker = false },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                state.selectedDateMillis?.let { millis ->
                                    val date = Instant.ofEpochMilli(millis)
                                        .atZone(ZoneOffset.UTC)
                                        .toLocalDate()
                                    onValueChange(date.toString())
                                }
                                showPicker = false
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Übernehmen")
                        }
                    }
                    if (value.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onValueChange("")
                                showPicker = false
                            },
                        ) {
                            Text("Datum löschen")
                        }
                    }
                }
            }
        }
    }
}

/** Erlaubt nur Ziffern und ein Dezimaltrennzeichen (deutsch: Komma). */
private fun sanitizeDecimal(raw: String): String {
    val normalized = raw.replace('.', ',')
    val firstComma = normalized.indexOf(',')
    return if (firstComma < 0) {
        normalized.filter(Char::isDigit)
    } else {
        normalized.substring(0, firstComma + 1).filter { it.isDigit() || it == ',' } +
            normalized.substring(firstComma + 1).filter(Char::isDigit)
    }
}

/** Dezimalzahl ohne überflüssige Nachkommastellen, z. B. „4“ statt „4.0“. */
private fun formatPlainDecimal(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString().replace('.', ',')
    }

/** Übernimmt die vorhandene Schreibweise, wenn der Wert schon existiert. */
internal fun matchKnownValue(value: String, known: List<String>): String {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return trimmed
    return known.firstOrNull { it.equals(trimmed, ignoreCase = true) }?.trim() ?: trimmed
}

/** Übernimmt die vorhandene Schreibweise, wenn das Material schon existiert. */
internal fun matchKnownMaterial(value: String, known: List<String>): String =
    matchKnownValue(value, known)

/**
 * Schlägt das Füllgewicht anhand vorhandener Spulen vor: bevorzugt gleicher
 * Hersteller und gleiches Material, sonst nur gleicher Hersteller. Bei
 * mehreren Werten gewinnt der häufigste (und bei Gleichstand der größere).
 */internal fun suggestFillWeight(
    spools: List<Spool>,
    manufacturer: String,
    material: String,
): Int? {
    val maker = manufacturer.trim().lowercase()
    if (maker.isBlank()) return null

    val byManufacturer = spools.filter { spool ->
        spool.fillWeight != null &&
            spool.fillWeight > 0 &&
            spool.manufacturer.trim().lowercase() == maker
    }
    if (byManufacturer.isEmpty()) return null

    val filament = material.trim().lowercase()
    val byMaterial = if (filament.isBlank()) {
        emptyList()
    } else {
        byManufacturer.filter { it.material.trim().lowercase() == filament }
    }
    val candidates = byMaterial.ifEmpty { byManufacturer }

    return candidates
        .groupingBy { it.fillWeight!! }
        .eachCount()
        .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
        ?.key
}

/** Übliche Dichten in g/cm³, wenn im Bestand noch kein Wert vorliegt. */
private val defaultDensities = mapOf(
    "pla" to 1.24,
    "pla+" to 1.24,
    "pla matt" to 1.24,
    "pla wood" to 1.20,
    "pla silk" to 1.24,
    "petg" to 1.27,
    "abs" to 1.04,
    "abs+" to 1.04,
    "asa" to 1.07,
    "tpu" to 1.21,
    "tpe" to 1.20,
    "pa" to 1.14,
    "nylon" to 1.14,
    "pa-cf" to 1.15,
    "pc" to 1.20,
    "hips" to 1.04,
    "pva" to 1.23,
    "pvb" to 1.11,
    "pp" to 0.90,
)

/**
 * Schlägt die Dichte anhand vorhandener Spulen vor: bevorzugt gleicher
 * Hersteller und gleiches Material, sonst nur gleiches Material. Gibt es
 * keinen passenden Bestand, greift ein üblicher Materialwert (z. B. PLA 1,24).
 */
internal fun suggestDensity(
    spools: List<Spool>,
    manufacturer: String,
    material: String,
): Double? {
    val filament = material.trim().lowercase()
    if (filament.isBlank()) return null

    val withDensity = spools.filter { spool ->
        val value = spool.density
        value != null && value > 0
    }
    val byMaterial = withDensity.filter { it.material.trim().lowercase() == filament }
    val maker = manufacturer.trim().lowercase()
    val byManufacturer = if (maker.isBlank()) {
        emptyList()
    } else {
        byMaterial.filter { it.manufacturer.trim().lowercase() == maker }
    }
    val candidates = byManufacturer.ifEmpty { byMaterial }
    val fromSpools = candidates
        .groupingBy { it.density!! }
        .eachCount()
        .maxWithOrNull(compareBy<Map.Entry<Double, Int>> { it.value }.thenBy { it.key })
        ?.key
    if (fromSpools != null) return fromSpools

    return defaultDensities[filament]
        ?: defaultDensities[filament.substringBefore(' ')]
        ?: defaultDensities[filament.removeSuffix("+").trim()]
}

/** Geschwindigkeitsvorschläge in mm/s, abgeleitet aus vorhandenen Spulen. */
internal data class SpeedSuggestions(
    val firstLayerSpeed: Int? = null,
    val printSpeedMin: Int? = null,
    val printSpeedMax: Int? = null,
    val printSpeedFastMin: Int? = null,
    val printSpeedFastMax: Int? = null,
    val ironingSpeed: Int? = null,
) {
    val isEmpty: Boolean
        get() = firstLayerSpeed == null &&
            printSpeedMin == null &&
            printSpeedMax == null &&
            printSpeedFastMin == null &&
            printSpeedFastMax == null &&
            ironingSpeed == null
}

/**
 * Schlägt die Geschwindigkeiten anhand vorhandener Spulen mit gleichem
 * Hersteller und gleichem Material vor. Je Feld gewinnt der häufigste Wert
 * (bei Gleichstand der größere). Gibt es keine passende Spule, ist das
 * Ergebnis `null`.
 */
internal fun suggestSpeeds(
    spools: List<Spool>,
    manufacturer: String,
    material: String,
): SpeedSuggestions? {
    val maker = manufacturer.trim().lowercase()
    val filament = material.trim().lowercase()
    if (maker.isBlank() || filament.isBlank()) return null

    val matching = spools.filter { spool ->
        spool.manufacturer.trim().lowercase() == maker &&
            spool.material.trim().lowercase() == filament
    }
    if (matching.isEmpty()) return null

    fun mode(selector: (Spool) -> Int?): Int? =
        matching
            .mapNotNull(selector)
            .filter { it > 0 }
            .groupingBy { it }
            .eachCount()
            .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            ?.key

    val suggested = SpeedSuggestions(
        firstLayerSpeed = mode { it.firstLayerSpeed },
        printSpeedMin = mode { it.printSpeedMin },
        printSpeedMax = mode { it.printSpeedMax },
        printSpeedFastMin = mode { it.printSpeedFastMin },
        printSpeedFastMax = mode { it.printSpeedFastMax },
        ironingSpeed = mode { it.ironingSpeed },
    )
    return suggested.takeUnless { it.isEmpty }
}

/** Temperaturvorschläge in °C, abgeleitet aus vorhandenen Spulen. */
internal data class TemperatureSuggestions(
    val nozzleMin: Int? = null,
    val nozzleMax: Int? = null,
    val nozzleFastMin: Int? = null,
    val nozzleFastMax: Int? = null,
    val bedMin: Int? = null,
    val bedMax: Int? = null,
    val firstLayerTemp: Int? = null,
) {
    val isEmpty: Boolean
        get() = nozzleMin == null &&
            nozzleMax == null &&
            nozzleFastMin == null &&
            nozzleFastMax == null &&
            bedMin == null &&
            bedMax == null &&
            firstLayerTemp == null
}

/**
 * Schlägt die Temperaturen anhand vorhandener Spulen mit gleichem Hersteller
 * und gleichem Material vor. Je Feld gewinnt der häufigste Wert (bei
 * Gleichstand der größere). Gibt es keine passende Spule, ist das Ergebnis
 * `null`.
 */
internal fun suggestTemperatures(
    spools: List<Spool>,
    manufacturer: String,
    material: String,
): TemperatureSuggestions? {
    val maker = manufacturer.trim().lowercase()
    val filament = material.trim().lowercase()
    if (maker.isBlank() || filament.isBlank()) return null

    val matching = spools.filter { spool ->
        spool.manufacturer.trim().lowercase() == maker &&
            spool.material.trim().lowercase() == filament
    }
    if (matching.isEmpty()) return null

    fun mode(selector: (Spool) -> Int?): Int? =
        matching
            .mapNotNull(selector)
            .filter { it > 0 }
            .groupingBy { it }
            .eachCount()
            .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            ?.key

    val suggested = TemperatureSuggestions(
        nozzleMin = mode { it.nozzleMin },
        nozzleMax = mode { it.nozzleMax },
        nozzleFastMin = mode { it.nozzleFastMin },
        nozzleFastMax = mode { it.nozzleFastMax },
        bedMin = mode { it.bedMin },
        bedMax = mode { it.bedMax },
        firstLayerTemp = mode { it.firstLayerTemp },
    )
    return suggested.takeUnless { it.isEmpty }
}

private class SpoolForm(existing: Spool?, initialId: String) {
    var id by mutableStateOf(existing?.id ?: initialId)
    var material by mutableStateOf(existing?.material.orEmpty())
    var manufacturer by mutableStateOf(existing?.manufacturer.orEmpty())
    var articleNumber by mutableStateOf(existing?.articleNumber.orEmpty())
    var color by mutableStateOf(existing?.color.orEmpty())
    var colorHex by mutableStateOf(existing?.colorHex.orEmpty())
    var nozzleMin by mutableStateOf(existing?.nozzleMin?.toString().orEmpty())
    var nozzleMax by mutableStateOf(existing?.nozzleMax?.toString().orEmpty())
    var nozzleFastMin by mutableStateOf(existing?.nozzleFastMin?.toString().orEmpty())
    var nozzleFastMax by mutableStateOf(existing?.nozzleFastMax?.toString().orEmpty())
    var bedMin by mutableStateOf(existing?.bedMin?.toString().orEmpty())
    var bedMax by mutableStateOf(existing?.bedMax?.toString().orEmpty())
    var firstLayerTemp by mutableStateOf(existing?.firstLayerTemp?.toString().orEmpty())
    var firstLayerSpeed by mutableStateOf(existing?.firstLayerSpeed?.toString().orEmpty())
    var printSpeedMin by mutableStateOf(existing?.printSpeedMin?.toString().orEmpty())
    var printSpeedMax by mutableStateOf(existing?.printSpeedMax?.toString().orEmpty())
    var printSpeedFastMin by mutableStateOf(existing?.printSpeedFastMin?.toString().orEmpty())
    var printSpeedFastMax by mutableStateOf(existing?.printSpeedFastMax?.toString().orEmpty())
    var ironingSpeed by mutableStateOf(existing?.ironingSpeed?.toString().orEmpty())
    var density by mutableStateOf(existing?.density?.toString().orEmpty())
    var spoolWeight by mutableStateOf(existing?.spoolWeight?.toString().orEmpty())
    var fillWeight by mutableStateOf(existing?.fillWeight?.toString().orEmpty())
    var measuredWeight by mutableStateOf(existing?.measuredWeight?.toString().orEmpty())
    var location by mutableStateOf(existing?.location.orEmpty())
    var shelf by mutableStateOf(existing?.shelf.orEmpty())
    var compartment by mutableStateOf(existing?.compartment.orEmpty())
    var price by mutableStateOf(normalizePriceText(existing?.price.orEmpty()))
    var source by mutableStateOf(existing?.source.orEmpty())
    var note by mutableStateOf(existing?.note.orEmpty())
    var printer by mutableStateOf(existing?.printer.orEmpty())
    var printerSlot by mutableStateOf(existing?.printerSlot.orEmpty())
    var createdAt by mutableStateOf(
        existing?.createdAt?.takeIf { it.isNotBlank() }
            ?: if (existing == null) LocalDate.now().toString() else ""
    )
    var lastDried by mutableStateOf(existing?.lastDried.orEmpty())
    var dryTemp by mutableStateOf(existing?.dryTemp?.toString().orEmpty())
    var dryDuration by mutableStateOf(
        existing?.dryDuration?.let { formatPlainDecimal(it) }.orEmpty(),
    )

    fun toFields(): Map<String, String> = mapOf(
        "material" to material.trim(),
        "manufacturer" to manufacturer.trim(),
        "articleNumber" to articleNumber.trim(),
        "color" to color.trim(),
        "colorHex" to colorHex.trim(),
        "nozzleMin" to nozzleMin.trim(),
        "nozzleMax" to nozzleMax.trim(),
        "nozzleFastMin" to nozzleFastMin.trim(),
        "nozzleFastMax" to nozzleFastMax.trim(),
        "bedMin" to bedMin.trim(),
        "bedMax" to bedMax.trim(),
        "firstLayerTemp" to firstLayerTemp.trim(),
        "firstLayerSpeed" to firstLayerSpeed.trim(),
        "printSpeedMin" to printSpeedMin.trim(),
        "printSpeedMax" to printSpeedMax.trim(),
        "printSpeedFastMin" to printSpeedFastMin.trim(),
        "printSpeedFastMax" to printSpeedFastMax.trim(),
        "ironingSpeed" to ironingSpeed.trim(),
        "density" to density.trim().replace(',', '.'),
        "spoolWeight" to spoolWeight.trim(),
        "fillWeight" to fillWeight.trim(),
        "measuredWeight" to measuredWeight.trim(),
        "location" to location.trim(),
        "shelf" to shelf.trim(),
        "compartment" to compartment.trim(),
        "price" to price.trim(),
        "source" to source.trim(),
        "note" to note,
        "printer" to printer.trim(),
        "printerSlot" to printerSlot.trim(),
        "createdAt" to (normalizeDateInput(createdAt) ?: createdAt.trim()),
        "lastDried" to (normalizeDateInput(lastDried) ?: lastDried.trim()),
        "dryTemp" to dryTemp.trim(),
        "dryDuration" to dryDuration.trim().replace(',', '.'),
    )
}
