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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.data.TableProfile

/**
 * Reihenfolge der Tabellenauswahl: schreibbare Tabellen zuerst, Nur-Lese-
 * Tabellen darunter. Innerhalb der Gruppen bleibt die gespeicherte
 * Reihenfolge erhalten.
 */
internal fun orderedTableProfiles(profiles: List<TableProfile>): List<TableProfile> =
    profiles.sortedBy { if (it.readOnly) 1 else 0 }

/**
 * Dialog zur Auswahl der aktiven Tabelle – im gleichen Stil wie die übrigen
 * Dialoge: Rahmen, zentrierter Text und gleich breite Schaltflächen.
 */
@Composable
fun TablePickerDialog(
    profiles: List<TableProfile>,
    activeProfileId: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    enabled: Boolean = true,
    isProfileEnabled: (TableProfile) -> Boolean = { it.endpoint.isNotBlank() },
    showUnconfiguredHint: Boolean = false,
    subtitle: String? = null,
    onManageTables: (() -> Unit)? = null,
) {
    GlassDialogWindow(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 480.dp)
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
                    text = "Tabelle wählen",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(12.dp))
                val orderedProfiles = orderedTableProfiles(profiles)
                orderedProfiles.forEach { profile ->
                    val selectable = enabled && isProfileEnabled(profile)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = selectable) {
                                onDismiss()
                                if (profile.id != activeProfileId) onSelect(profile.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        RadioButton(
                            selected = profile.id == activeProfileId,
                            onClick = null,
                            enabled = selectable,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                text = profile.name,
                                textAlign = TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (profile.readOnly) {
                                Text(
                                    text = "Nur Lesen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Start,
                                )
                            } else {
                                Text(
                                    text = if (showUnconfiguredHint && !isProfileEnabled(profile)) {
                                        "Schreibbar · nicht eingerichtet"
                                    } else {
                                        "Schreibbar"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Start,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (onManageTables != null) {
                        Button(
                            onClick = {
                                onDismiss()
                                onManageTables()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Tabellen verwalten", textAlign = TextAlign.Center)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Schließen")
                    }
                }
            }
        }
    }
}
