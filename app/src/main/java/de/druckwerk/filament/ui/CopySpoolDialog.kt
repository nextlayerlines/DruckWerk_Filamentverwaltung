package de.druckwerk.filament.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.scan.SpoolIdParser

/**
 * Dialog zum Kopieren einer Spule: Alle Daten werden übernommen, die Kopie
 * bekommt aber eine neue Spool-ID – entweder die nächste freie oder eine
 * selbst eingegebene.
 */
@Composable
fun CopySpoolDialog(
    spools: List<Spool>,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
) {
    var useNextFree by remember { mutableStateOf(true) }
    var customId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Spule kopieren") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Alle Daten dieser Spule werden übernommen. " +
                        "Die Kopie braucht eine neue ID.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CopyIdOption(
                        selected = useNextFree,
                        label = "Freie ID",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            useNextFree = true
                            error = null
                        },
                    )
                    CopyIdOption(
                        selected = !useNextFree,
                        label = "Eigene ID",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            useNextFree = false
                            error = null
                        },
                    )
                }
                if (!useNextFree) {
                    OutlinedTextField(
                        value = customId,
                        onValueChange = {
                            customId = it
                            error = null
                        },
                        label = { Text("ID") },
                        placeholder = { Text("z. B. 0001") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { message ->
                            { Text(message) }
                        },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    error = null
                    if (useNextFree) {
                        onCopy("")
                    } else {
                        val normalized = SpoolIdParser.normalizeManual(customId)
                        if (normalized == null) {
                            error = "Bitte eine gültige ID eingeben, z. B. 0001."
                        } else if (spools.any { it.id.equals(normalized, true) }) {
                            error = "Die $normalized ist bereits vergeben."
                        } else {
                            onCopy(normalized)
                        }
                    }
                },
            ) {
                Text("Kopieren")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        },
    )
}

/** Kompakte Auswahlzeile für die ID-Wahl im Kopier-Dialog. */
@Composable
private fun CopyIdOption(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(4.dp))
        Text(label)
    }
}
