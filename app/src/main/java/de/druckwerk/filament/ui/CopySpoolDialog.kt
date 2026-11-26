package de.druckwerk.filament.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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

    Dialog(onDismissRequest = onDismiss) {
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
                Text(
                    text = "Spule kopieren",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Alle Daten dieser Spule werden übernommen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Die Kopie braucht eine neue ID.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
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
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customId,
                        onValueChange = {
                            customId = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ID") },
                        placeholder = { Text("z. B. 0001") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { message ->
                            { Text(message) }
                        },
                    )
                }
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
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Kopieren")
                    }
                }
            }
        }
    }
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
