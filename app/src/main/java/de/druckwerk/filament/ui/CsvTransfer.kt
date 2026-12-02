package de.druckwerk.filament.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.data.CsvImport
import de.druckwerk.filament.data.CsvImportResult
import de.druckwerk.filament.data.CsvSpool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dateiauswahl, Vorschau und Fortschritt für den CSV-Import.
 *
 * Liefert eine Aktion, die die Dateiauswahl öffnet. Die Dialoge werden an der
 * Stelle mitgerendert, an der die Funktion aufgerufen wird.
 */
@Composable
fun rememberCsvImportAction(
    importing: Boolean,
    importDone: Int,
    importTotal: Int,
    onImport: (List<CsvSpool>) -> Unit,
): () -> Unit {
    var pending by remember { mutableStateOf<CsvImportResult?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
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
                problem = result.error
            } else {
                pending = result
            }
        }
    }

    pending?.let { result ->
        val warningLines = result.warnings.take(4)
        Dialog(
            onDismissRequest = { pending = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "CSV importieren",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("${result.rows.size} Spule(n) gefunden.")
                    if (result.skippedRows > 0) {
                        Text(
                            "${result.skippedRows} Zeile(n) übersprungen (leer oder unvollständig).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (warningLines.isNotEmpty()) {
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
                    Text(
                        "IDs aus der Datei werden übernommen, fehlende IDs vergibt die App. " +
                            "Fehlende Farbe HEX wird aus dem Farbnamen geschätzt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { pending = null },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Abbrechen")
                        }
                        Button(
                            onClick = {
                                val rows = result.rows
                                pending = null
                                onImport(rows)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Importieren")
                        }
                    }
                }
            }
        }
    }

    problem?.let { message ->
        Dialog(
            onDismissRequest = { problem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Import nicht möglich",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { problem = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("OK")
                    }
                }
            }
        }
    }

    if (importing) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassDialogSurface {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "CSV wird importiert …",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LinearProgressIndicator(
                        progress = {
                            if (importTotal == 0) 0f else importDone.toFloat() / importTotal
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("$importDone von $importTotal Spulen")
                }
            }
        }
    }

    return remember(picker) {
        {
            picker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel"))
        }
    }
}
