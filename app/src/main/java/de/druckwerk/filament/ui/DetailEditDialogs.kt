package de.druckwerk.filament.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.data.Spool

/** Bearbeitet nur die Drucktemperaturen einer Spule. */
@Composable
fun TemperatureEditDialog(
    spool: Spool,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    var nozzleMin by remember { mutableStateOf(spool.nozzleMin?.toString().orEmpty()) }
    var nozzleMax by remember { mutableStateOf(spool.nozzleMax?.toString().orEmpty()) }
    var nozzleFastMin by remember { mutableStateOf(spool.nozzleFastMin?.toString().orEmpty()) }
    var nozzleFastMax by remember { mutableStateOf(spool.nozzleFastMax?.toString().orEmpty()) }
    var bedMin by remember { mutableStateOf(spool.bedMin?.toString().orEmpty()) }
    var bedMax by remember { mutableStateOf(spool.bedMax?.toString().orEmpty()) }
    var firstLayerTemp by remember {
        mutableStateOf(spool.firstLayerTemp?.toString().orEmpty())
    }

    EditSectionDialog(
        title = "Drucktemperaturen bearbeiten",
        subtitle = "Düse, Bett und erste Schicht in °C.",
        onDismiss = onDismiss,
        onSave = {
            onSave(
                mapOf(
                    "nozzleMin" to nozzleMin.trim(),
                    "nozzleMax" to nozzleMax.trim(),
                    "nozzleFastMin" to nozzleFastMin.trim(),
                    "nozzleFastMax" to nozzleFastMax.trim(),
                    "bedMin" to bedMin.trim(),
                    "bedMax" to bedMax.trim(),
                    "firstLayerTemp" to firstLayerTemp.trim(),
                ),
            )
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberDialogField(
                label = "Düse MIN",
                value = nozzleMin,
                onValueChange = { nozzleMin = it },
                modifier = Modifier.weight(1f),
            )
            NumberDialogField(
                label = "Düse MAX",
                value = nozzleMax,
                onValueChange = { nozzleMax = it },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberDialogField(
                label = "Düse MIN schnell",
                value = nozzleFastMin,
                onValueChange = { nozzleFastMin = it },
                modifier = Modifier.weight(1f),
            )
            NumberDialogField(
                label = "Düse MAX schnell",
                value = nozzleFastMax,
                onValueChange = { nozzleFastMax = it },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberDialogField(
                label = "Bett MIN",
                value = bedMin,
                onValueChange = { bedMin = it },
                modifier = Modifier.weight(1f),
            )
            NumberDialogField(
                label = "Bett MAX",
                value = bedMax,
                onValueChange = { bedMax = it },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        NumberDialogField(
            label = "Temperatur erste Schicht",
            value = firstLayerTemp,
            onValueChange = { firstLayerTemp = it },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Bearbeitet nur die Druckgeschwindigkeiten einer Spule. */
@Composable
fun SpeedEditDialog(
    spool: Spool,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    var firstLayerSpeed by remember {
        mutableStateOf(spool.firstLayerSpeed?.toString().orEmpty())
    }
    var printSpeedMin by remember { mutableStateOf(spool.printSpeedMin?.toString().orEmpty()) }
    var printSpeedMax by remember { mutableStateOf(spool.printSpeedMax?.toString().orEmpty()) }
    var printSpeedFastMin by remember {
        mutableStateOf(spool.printSpeedFastMin?.toString().orEmpty())
    }
    var printSpeedFastMax by remember {
        mutableStateOf(spool.printSpeedFastMax?.toString().orEmpty())
    }
    var ironingSpeed by remember { mutableStateOf(spool.ironingSpeed?.toString().orEmpty()) }

    EditSectionDialog(
        title = "Druckgeschwindigkeiten bearbeiten",
        subtitle = "Alle Werte in mm/s.",
        onDismiss = onDismiss,
        onSave = {
            onSave(
                mapOf(
                    "firstLayerSpeed" to firstLayerSpeed.trim(),
                    "printSpeedMin" to printSpeedMin.trim(),
                    "printSpeedMax" to printSpeedMax.trim(),
                    "printSpeedFastMin" to printSpeedFastMin.trim(),
                    "printSpeedFastMax" to printSpeedFastMax.trim(),
                    "ironingSpeed" to ironingSpeed.trim(),
                ),
            )
        },
    ) {
        NumberDialogField(
            label = "Erste Schicht",
            value = firstLayerSpeed,
            onValueChange = { firstLayerSpeed = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberDialogField(
                label = "Normal MIN",
                value = printSpeedMin,
                onValueChange = { printSpeedMin = it },
                modifier = Modifier.weight(1f),
            )
            NumberDialogField(
                label = "Normal MAX",
                value = printSpeedMax,
                onValueChange = { printSpeedMax = it },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberDialogField(
                label = "Schnell MIN",
                value = printSpeedFastMin,
                onValueChange = { printSpeedFastMin = it },
                modifier = Modifier.weight(1f),
            )
            NumberDialogField(
                label = "Schnell MAX",
                value = printSpeedFastMax,
                onValueChange = { printSpeedFastMax = it },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        NumberDialogField(
            label = "Ironing",
            value = ironingSpeed,
            onValueChange = { ironingSpeed = it },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Bearbeitet die Artikeldaten einer Spule (Material, Farbe, Bezug). */
@Composable
fun ArticleEditDialog(
    spool: Spool,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    var material by remember { mutableStateOf(spool.material) }
    var manufacturer by remember { mutableStateOf(spool.manufacturer) }
    var articleNumber by remember { mutableStateOf(spool.articleNumber) }
    var color by remember { mutableStateOf(spool.color) }
    var colorHex by remember { mutableStateOf(spool.colorHex) }
    var fillWeight by remember { mutableStateOf(spool.fillWeight?.toString().orEmpty()) }
    var density by remember {
        mutableStateOf(formatDialogDecimal(spool.density))
    }
    var price by remember { mutableStateOf(spool.price) }
    var source by remember { mutableStateOf(spool.source) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showColorCamera by remember { mutableStateOf(false) }

    EditSectionDialog(
        title = "Artikel bearbeiten",
        subtitle = "Material, Hersteller, Farbe und Bezug.",
        onDismiss = onDismiss,
        onSave = {
            onSave(
                mapOf(
                    "material" to material.trim(),
                    "manufacturer" to manufacturer.trim(),
                    "articleNumber" to articleNumber.trim(),
                    "color" to color.trim(),
                    "colorHex" to colorHex.trim().uppercase(),
                    "fillWeight" to fillWeight.trim(),
                    "density" to density.trim(),
                    "price" to price.trim(),
                    "source" to source.trim(),
                ),
            )
        },
    ) {
        DialogTextField(
            label = "Material",
            value = material,
            onValueChange = { material = it },
        )
        Spacer(Modifier.height(10.dp))
        DialogTextField(
            label = "Hersteller",
            value = manufacturer,
            onValueChange = { manufacturer = it },
        )
        Spacer(Modifier.height(10.dp))
        DialogTextField(
            label = "Artikelnummer",
            value = articleNumber,
            onValueChange = { articleNumber = it },
        )
        Spacer(Modifier.height(10.dp))
        DialogTextField(
            label = "Farbe",
            value = color,
            onValueChange = { color = it },
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = colorHex,
            onValueChange = { colorHex = it.uppercase() },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Farbe HEX") },
            singleLine = true,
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
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberDialogField(
                label = "Füllgewicht (g)",
                value = fillWeight,
                onValueChange = { fillWeight = it },
                modifier = Modifier.weight(1f),
            )
            DecimalDialogField(
                label = "Dichte (g/cm³)",
                value = density,
                onValueChange = { density = it },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DecimalDialogField(
                label = "Preis (€)",
                value = price,
                onValueChange = { price = it },
                modifier = Modifier.weight(1f),
            )
            DialogTextField(
                label = "Bezugsquelle",
                value = source,
                onValueChange = { source = it },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            initialHex = colorHex,
            onDismiss = { showColorPicker = false },
            onConfirm = { hex ->
                colorHex = hex
                showColorPicker = false
            },
        )
    }

    if (showColorCamera) {
        ColorCameraDialog(
            initialHex = colorHex,
            onDismiss = { showColorCamera = false },
            onConfirm = { hex ->
                colorHex = hex
                showColorCamera = false
            },
        )
    }
}

@Composable
private fun EditSectionDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassDialogSurface {
            Column(
                modifier = Modifier
                    .heightIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                content()
                Spacer(Modifier.height(18.dp))
                DialogActions(
                    dismissText = "Abbrechen",
                    confirmText = "Speichern",
                    onDismiss = onDismiss,
                    onConfirm = onSave,
                )
            }
        }
    }
}

@Composable
private fun DialogTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
    )
}

@Composable
private fun NumberDialogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter(Char::isDigit)) },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun DecimalDialogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(sanitizeDialogDecimal(raw)) },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

/** Erlaubt nur Ziffern und ein Dezimaltrennzeichen (deutsch: Komma). */
private fun sanitizeDialogDecimal(raw: String): String {
    val normalized = raw.replace('.', ',')
    val firstComma = normalized.indexOf(',')
    return if (firstComma < 0) {
        normalized.filter(Char::isDigit)
    } else {
        normalized.substring(0, firstComma + 1).filter { it.isDigit() || it == ',' } +
            normalized.substring(firstComma + 1).filter(Char::isDigit)
    }
}

/** Dezimalzahl für ein Eingabefeld, z. B. „1,24“ statt „1.24“. */
private fun formatDialogDecimal(value: Double?): String {
    if (value == null) return ""
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString().replace('.', ',')
    }
}
