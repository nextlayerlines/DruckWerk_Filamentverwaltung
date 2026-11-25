package de.druckwerk.filament.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * Schnellerfassung des Lagerorts: Ort per Vorschlagsliste aus dem Bestand
 * wählen oder frei eingeben, Regal und Fach direkt daneben.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationDialog(
    location: String,
    shelf: String,
    compartment: String,
    knownLocations: List<String>,
    onDismiss: () -> Unit,
    onSave: (location: String, shelf: String, compartment: String) -> Unit,
) {
    var locationValue by remember { mutableStateOf(location) }
    var shelfValue by remember { mutableStateOf(shelf) }
    var compartmentValue by remember { mutableStateOf(compartment) }
    var expanded by remember { mutableStateOf(false) }

    val matches = remember(locationValue, knownLocations) {
        val query = locationValue.trim()
        if (query.isEmpty()) {
            knownLocations
        } else {
            knownLocations.filter { it.contains(query, ignoreCase = true) }
        }
    }
    val showMenu = expanded && matches.isNotEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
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
                    text = "Lagerort bearbeiten",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Ort auswählen oder neu eingeben.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                ExposedDropdownMenuBox(
                    expanded = showMenu,
                    onExpandedChange = { if (matches.isNotEmpty()) expanded = it },
                ) {
                    OutlinedTextField(
                        value = locationValue,
                        onValueChange = {
                            locationValue = it
                            expanded = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { if (it.isFocused) expanded = true }
                            .menuAnchor(MenuAnchorType.PrimaryEditable),
                        label = { Text("Ort") },
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = showMenu)
                        },
                    )
                    ExposedDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { expanded = false },
                    ) {
                        matches.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    locationValue = option
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = shelfValue,
                        onValueChange = { shelfValue = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Regal") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = compartmentValue,
                        onValueChange = { compartmentValue = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Fach") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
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
                            onSave(
                                locationValue.trim(),
                                shelfValue.trim(),
                                compartmentValue.trim(),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Speichern")
                    }
                }
            }
        }
    }
}
