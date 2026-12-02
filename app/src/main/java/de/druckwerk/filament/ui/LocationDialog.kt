package de.druckwerk.filament.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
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

/**
 * Schnellerfassung des Lagerorts: Ort, Regal und Fach jeweils per
 * Vorschlagsliste aus dem Bestand wählen oder frei eingeben.
 */
@Composable
fun LocationDialog(
    location: String,
    shelf: String,
    compartment: String,
    knownLocations: List<String>,
    knownShelves: List<String> = emptyList(),
    knownCompartments: List<String> = emptyList(),
    title: String = "Lagerort bearbeiten",
    onDismiss: () -> Unit,
    onSave: (location: String, shelf: String, compartment: String) -> Unit,
) {
    var locationValue by remember { mutableStateOf(location) }
    var shelfValue by remember { mutableStateOf(shelf) }
    var compartmentValue by remember { mutableStateOf(compartment) }

    GlassDialogWindow(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Ort, Regal und Fach auswählen oder neu eingeben.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                SuggestField(
                    value = locationValue,
                    onValueChange = { locationValue = it },
                    options = knownLocations,
                    label = "Ort",
                    modifier = Modifier.fillMaxWidth(),
                    clearOnFocus = true,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SuggestField(
                        value = shelfValue,
                        onValueChange = { shelfValue = it },
                        options = knownShelves,
                        label = "Regal",
                        modifier = Modifier.weight(1f),
                        clearOnFocus = true,
                    )
                    SuggestField(
                        value = compartmentValue,
                        onValueChange = { compartmentValue = it },
                        options = knownCompartments,
                        label = "Fach",
                        modifier = Modifier.weight(1f),
                        clearOnFocus = true,
                    )
                }
                Spacer(Modifier.height(20.dp))
                DialogActions(
                    dismissText = "Abbrechen",
                    confirmText = "Speichern",
                    onDismiss = onDismiss,
                    onConfirm = {
                        onSave(
                            locationValue.trim(),
                            shelfValue.trim(),
                            compartmentValue.trim(),
                        )
                    },
                )
            }
        }
    }
}
