package de.druckwerk.filament.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import de.druckwerk.filament.UiState
import de.druckwerk.filament.data.CsvImport
import de.druckwerk.filament.data.CsvImportResult
import de.druckwerk.filament.data.CsvSpool
import de.druckwerk.filament.data.Spool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onScan: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
    onImport: (List<CsvSpool>) -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var materialFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<CsvImportResult?>(null) }
    var importProblem by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    }
                    if (text == null) {
                        CsvImportResult(
                            emptyList(), 0, emptyList(),
                            "Die Datei konnte nicht gelesen werden.",
                        )
                    } else {
                        CsvImport.parse(text)
                    }
                }.getOrElse { error ->
                    CsvImportResult(
                        emptyList(), 0, emptyList(),
                        "Die Datei konnte nicht gelesen werden: ${error.message ?: "unbekannter Fehler"}",
                    )
                }
            }
            if (result.error != null) {
                importProblem = result.error
            } else {
                pendingImport = result
            }
        }
    }

    val materials = remember(state.spools) {
        state.spools.map { it.material }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(state.spools, query, materialFilter) {
        state.spools.filter { spool ->
            val matchesMaterial = materialFilter == null ||
                spool.material.equals(materialFilter, ignoreCase = true)
            val matchesQuery = query.isBlank() || listOf(
                spool.id,
                spool.material,
                spool.manufacturer,
                spool.color,
                spool.articleNumber,
                spool.location,
                spool.shelf,
                spool.compartment,
                spool.note,
            ).any { it.contains(query, ignoreCase = true) }
            matchesMaterial && matchesQuery
        }
    }
    val totalRemaining = filtered.sumOf { it.remaining ?: 0 }
    val allRemaining = state.spools.sumOf { it.remaining ?: 0 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Filament-Bestand", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (state.spools.isEmpty()) {
                                "Noch keine Spulen"
                            } else {
                                "${state.spools.size} Spulen · ${formatGrams(allRemaining)} Rest"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            filePicker.launch(
                                arrayOf("text/*", "application/csv", "application/vnd.ms-excel"),
                            )
                        },
                        enabled = state.configured && !state.loading && !state.importing,
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = "CSV importieren")
                    }
                    IconButton(onClick = onRefresh, enabled = !state.loading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Einstellungen")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onScan,
                icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                text = { Text("Scannen") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (!state.configured) {
                SetupCard(onSettings = onSettings, modifier = Modifier.padding(16.dp))
                return@Column
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true,
                placeholder = { Text("ID, Material, Farbe, Ort …") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Suche löschen")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )

            if (materials.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = materialFilter == null,
                            onClick = { materialFilter = null },
                            label = { Text("Alle") },
                        )
                    }
                    items(materials) { material ->
                        FilterChip(
                            selected = materialFilter.equals(material, ignoreCase = true),
                            onClick = {
                                materialFilter = if (materialFilter.equals(material, ignoreCase = true)) {
                                    null
                                } else {
                                    material
                                }
                            },
                            label = { Text(material) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${filtered.size} Spule(n) · ${formatGrams(totalRemaining)} Rest",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onAdd) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Neu")
                }
            }

            when {
                filtered.isEmpty() && state.spools.isEmpty() -> {
                    EmptyState(
                        title = "Noch keine Spulen",
                        text = "Scanne die ID einer Spule oder lege sie manuell an.",
                        onScan = onScan,
                        onAdd = onAdd,
                        onRefresh = onRefresh,
                        modifier = Modifier.weight(1f),
                    )
                }

                filtered.isEmpty() -> {
                    EmptyState(
                        title = "Nichts gefunden",
                        text = "Für „$query“ gibt es keinen Treffer.",
                        onScan = onScan,
                        onAdd = onAdd,
                        onRefresh = onRefresh,
                        modifier = Modifier.weight(1f),
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(filtered, key = { it.id }) { spool ->
                            SpoolCard(spool = spool, onClick = { onOpen(spool.id) })
                        }
                    }
                }
            }
        }
    }

    pendingImport?.let { result ->
        val warningLines = result.warnings.take(4)
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("CSV importieren") },
            text = {
                Column {
                    Text("${result.rows.size} Spule(n) gefunden.")
                    if (result.skippedRows > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${result.skippedRows} Zeile(n) übersprungen (leer oder unvollständig).",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (warningLines.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        warningLines.forEach { line ->
                            Text(
                                "• $line",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (result.warnings.size > warningLines.size) {
                            Text(
                                "… und ${result.warnings.size - warningLines.size} weitere Hinweise",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "IDs aus der Datei werden übernommen, fehlende IDs vergibt die App. " +
                            "Fehlende Farbe HEX wird aus dem Farbnamen geschätzt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val rows = result.rows
                        pendingImport = null
                        onImport(rows)
                    },
                ) {
                    Text("Importieren")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Abbrechen") }
            },
        )
    }

    importProblem?.let { problem ->
        AlertDialog(
            onDismissRequest = { importProblem = null },
            title = { Text("Import nicht möglich") },
            text = { Text(problem) },
            confirmButton = {
                TextButton(onClick = { importProblem = null }) { Text("OK") }
            },
        )
    }

    if (state.importing) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("CSV wird importiert …") },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = {
                            if (state.importTotal == 0) 0f
                            else state.importDone.toFloat() / state.importTotal
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("${state.importDone} von ${state.importTotal} Spulen")
                }
            },
            confirmButton = {},
        )
    }
}

@Composable
fun ColorSwatch(
    hex: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val color = parseHexColor(hex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color ?: MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = CircleShape,
            ),
    )
}

@Composable
private fun SpoolCard(spool: Spool, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ColorSwatch(spool.colorHex)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spool.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = listOf(spool.id, spool.manufacturer)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = spool.locationLine(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatGrams(spool.remaining),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Rest",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SetupCard(onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Noch nicht mit der Tabelle verbunden",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Trage die /exec-URL deiner Apps-Script-Web-App und das Secret ein. " +
                    "Danach liest und schreibt die App direkt in dein Google-Sheet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onSettings) {
                Text("Jetzt einrichten")
            }
        }
    }
}

@Composable
private fun EmptyState(
    title: String,
    text: String,
    onScan: () -> Unit,
    onAdd: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onScan) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scannen")
            }
            TextButton(onClick = onAdd) { Text("Manuell anlegen") }
            TextButton(onClick = onRefresh) { Text("Neu laden") }
        }
    }
}
