package de.druckwerk.filament.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Unterseite: Funktionen der App ein- und ausschalten (Wischen, Einkaufsliste,
 * Statistik und das Zusammenfassen gleicher Spulen).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureSettingsScreen(
    detailSwipe: Boolean,
    showShoppingList: Boolean,
    showStats: Boolean,
    groupSameSpoolsWrite: Boolean,
    groupSameSpoolsReadOnly: Boolean,
    showMultiSelect: Boolean,
    showDataQuality: Boolean,
    readOnly: Boolean = false,
    onBack: () -> Unit,
    onDetailSwipeChange: (Boolean) -> Unit,
    onShowShoppingListChange: (Boolean) -> Unit,
    onShowStatsChange: (Boolean) -> Unit,
    onGroupSameSpoolsWriteChange: (Boolean) -> Unit,
    onGroupSameSpoolsReadOnlyChange: (Boolean) -> Unit,
    onShowMultiSelectChange: (Boolean) -> Unit,
    onShowDataQualityChange: (Boolean) -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = { Text("Funktionen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                FeatureToggleCard(
                    title = "Wischen in Details",
                    description = "In den Spulendetails mit Wischen zur nächsten " +
                        "Spule derselben Materialgruppe wechseln.",
                    checked = detailSwipe,
                    onCheckedChange = onDetailSwipeChange,
                )
            }

            if (!readOnly) {
                item {
                    FeatureToggleCard(
                        title = "Einkaufsliste",
                        description = "Warenkorb-Symbol, Einkaufsliste und „Einkaufsliste " +
                            "teilen“ anzeigen. Ausgeblendet bleibt der gesamte Bestand " +
                            "unverändert.",
                        checked = showShoppingList,
                        onCheckedChange = onShowShoppingListChange,
                    )
                }
            }

            if (!readOnly) {
                item {
                    FeatureToggleCard(
                        title = "Statistik",
                        description = "Aufklappbare Statistik-Karte über der Spulenliste " +
                            "anzeigen. In den Farbkarten ist sie ohnehin ausgeblendet.",
                        checked = showStats,
                        onCheckedChange = onShowStatsChange,
                    )
                }
            }

            if (!readOnly) {
                item {
                    FeatureToggleCard(
                        title = "Gleiche Spulen in schreibbaren Tabellen",
                        description = "Spulen mit gleichem Material, Hersteller und Farbe " +
                            "als eine Zeile bzw. Karte zeigen; das Restgewicht wird summiert.",
                        checked = groupSameSpoolsWrite,
                        onCheckedChange = onGroupSameSpoolsWriteChange,
                    )
                }
            }

            if (!readOnly) {
                item {
                    FeatureToggleCard(
                        title = "Mehrfachauswahl",
                        description = "Auswahl-Symbol in der Listenansicht anzeigen. Damit " +
                            "lassen sich mehrere Spulen gemeinsam umlagern, trocknen, " +
                            "teilen oder löschen.",
                        checked = showMultiSelect,
                        onCheckedChange = onShowMultiSelectChange,
                    )
                }
            }

            if (!readOnly) {
                item {
                    FeatureToggleCard(
                        title = "Daten prüfen",
                        description = "Einstieg unter Einstellungen anzeigen, der fehlende " +
                            "oder unplausible Angaben der aktiven Tabelle auflistet.",
                        checked = showDataQuality,
                        onCheckedChange = onShowDataQualityChange,
                    )
                }
            }

            item {
                FeatureToggleCard(
                    title = "Gleiche Spulen in Nur-Lese-Tabellen",
                    description = "Gleiches Verhalten für freigegebene Google-Sheets " +
                        "ohne Schreibzugriff – getrennt von den eigenen Tabellen.",
                    checked = groupSameSpoolsReadOnly,
                    onCheckedChange = onGroupSameSpoolsReadOnlyChange,
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun FeatureToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}
