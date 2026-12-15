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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.data.ScanMode
import de.druckwerk.filament.data.ScanVibration

/**
 * Unterseite: Funktionen der App ein- und ausschalten (Wischen, Einkaufsliste,
 * Merkliste, Globale Suche, Statistik und das Zusammenfassen gleicher Spulen).
 */@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureSettingsScreen(
    detailSwipe: Boolean,
    showShoppingList: Boolean,
    showWatchlist: Boolean,
    showGlobalSearch: Boolean,
    globalSearchAvailable: Boolean = true,
    showInventory: Boolean,
    showPrinters: Boolean,
    showStats: Boolean,
    groupSameSpoolsWrite: Boolean,
    groupSameSpoolsReadOnly: Boolean,
    showMultiSelect: Boolean,
    showDataQuality: Boolean,
    scanMode: ScanMode = ScanMode.BOTH,
    scanVibration: ScanVibration = ScanVibration.MEDIUM,
    updateCheckEnabled: Boolean = true,
    readOnly: Boolean = false,
    onBack: () -> Unit,
    onDetailSwipeChange: (Boolean) -> Unit,
    onShowShoppingListChange: (Boolean) -> Unit,
    onShowWatchlistChange: (Boolean) -> Unit,
    onShowGlobalSearchChange: (Boolean) -> Unit,
    onShowInventoryChange: (Boolean) -> Unit,
    onShowPrintersChange: (Boolean) -> Unit,
    onShowStatsChange: (Boolean) -> Unit,
    onGroupSameSpoolsWriteChange: (Boolean) -> Unit,
    onGroupSameSpoolsReadOnlyChange: (Boolean) -> Unit,
    onShowMultiSelectChange: (Boolean) -> Unit,
    onShowDataQualityChange: (Boolean) -> Unit,
    onScanModeChange: (ScanMode) -> Unit = {},
    onScanVibrationChange: (ScanVibration) -> Unit = {},
    onUpdateCheckEnabledChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val nfcReady = remember(context) { nfcSupported(context) }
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
                        description = "Eintrag „Einkaufsliste“ im Drei-Punkte-Menü " +
                            "sowie die Einkaufsliste und „Einkaufsliste teilen“ " +
                            "anzeigen. Ausgeblendet bleibt der gesamte Bestand " +
                            "unverändert.",
                        checked = showShoppingList,
                        onCheckedChange = onShowShoppingListChange,
                    )
                }
            }

            item {
                FeatureToggleCard(
                    title = "Merkliste",
                    description = "Eintrag „Merkzettel“ im Drei-Punkte-Menü sowie " +
                        "Lesezeichen in den Spulendetails und im Dialog " +
                        "„Schnelländerung“ anzeigen. Die Merkliste hilft beim " +
                        "Vorbereiten von Projekten und bleibt lokal auf dem Gerät.",
                    checked = showWatchlist,
                    onCheckedChange = onShowWatchlistChange,
                )
            }

            item {
                FeatureToggleCard(
                    title = "Globale Suche",
                    description = if (globalSearchAvailable) {
                        "Eintrag „Globale Suche“ im Drei-Punkte-Menü anzeigen. " +
                            "Damit lässt sich der Bestand mehrerer Tabellen gleichzeitig " +
                            "nach Material, Farbe, ID, Hersteller und mehr durchsuchen."
                    } else {
                        "Erfordert mindestens zwei Tabellen. Richte unter " +
                            "Einstellungen → Tabellen eine weitere Tabelle ein, um die " +
                            "Globale Suche zu nutzen."
                    },
                    checked = globalSearchAvailable && showGlobalSearch,
                    enabled = globalSearchAvailable,
                    onCheckedChange = onShowGlobalSearchChange,
                )
            }

            if (!readOnly) {
                item {
                    FeatureToggleCard(
                        title = "Inventur",
                        description = "Eintrag „Inventur“ im Drei-Punkte-Menü anzeigen. " +
                            "Dahinter liegt das geführte Erfassen einer Spule nach der anderen.",
                        checked = showInventory,
                        onCheckedChange = onShowInventoryChange,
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

            item {
                FeatureToggleGroup(
                    title = "Gleiche Spulen",
                    description = "Spulen mit gleichem Material, Hersteller, Farbe und " +
                        "HEX-Wert als eine Zeile bzw. Karte zeigen; das Restgewicht wird summiert.",
                ) {
                    if (!readOnly) {
                        FeatureToggleRow(
                            title = "Schreibbare Tabellen",
                            description = "Eigene Tabellen mit Schreibzugriff.",
                            checked = groupSameSpoolsWrite,
                            onCheckedChange = onGroupSameSpoolsWriteChange,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                    }
                    FeatureToggleRow(
                        title = "Nur-Lese-Tabellen",
                        description = "Freigegebene Google-Sheets ohne Schreibzugriff.",
                        checked = groupSameSpoolsReadOnly,
                        onCheckedChange = onGroupSameSpoolsReadOnlyChange,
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
                        description = "Eintrag „Daten prüfen“ im Drei-Punkte-Menü anzeigen, " +
                            "der fehlende oder unplausible Angaben der aktiven Tabelle auflistet.",
                        checked = showDataQuality,
                        onCheckedChange = onShowDataQualityChange,
                    )
                }
            }

            if (!readOnly) {
                item {
                    FeatureToggleCard(
                        title = "Was ist eingelegt?",
                        description = "Eintrag „Was ist eingelegt?“ im Drei-Punkte-Menü " +
                            "anzeigen. Die Übersicht gruppiert eingelegte Spulen nach Drucker " +
                            "und Slot.",
                        checked = showPrinters,
                        onCheckedChange = onShowPrintersChange,
                    )
                }
            }

            if (!readOnly) {
                item {
                    FeatureChoiceCard(
                        title = "Spool-ID erfassen",
                        description = "Kamera-Scanner, NFC-Tag oder beides. NFC-Tags werden " +
                            "im Scan-Bildschirm gelesen und in den Spulendetails beschrieben.",
                        note = if (nfcReady) null else {
                            "Dieses Gerät hat kein NFC. Die Auswahl bleibt gespeichert, " +
                                "wirkt sich hier aber nicht aus."
                        },
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ScanMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = scanMode == mode,
                                    onClick = { onScanModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ScanMode.entries.size,
                                    ),
                                    label = { Text(mode.label()) },
                                )
                            }
                        }
                    }
                }
            }

            if (!readOnly) {
                item {
                    FeatureChoiceCard(
                        title = "Vibration beim Scannen",
                        description = "Stärke der kurzen Vibration, wenn eine Spule per " +
                            "Kamera oder NFC erkannt wird. Gilt auch beim NFC-Schreiben; " +
                            "Erfolg und Fehler nutzen unterschiedliche Muster.",
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ScanVibration.entries.forEachIndexed { index, strength ->
                                SegmentedButton(
                                    selected = scanVibration == strength,
                                    onClick = { onScanVibrationChange(strength) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ScanVibration.entries.size,
                                    ),
                                    label = { Text(strength.label()) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                FeatureToggleCard(
                    title = "Automatische Update-Prüfung",
                    description = "Beim Start höchstens einmal pro Tag nach einer neuen " +
                        "Version suchen. Die manuelle Prüfung unter Einstellungen → " +
                        "Updates bleibt unabhängig davon jederzeit möglich.",
                    checked = updateCheckEnabled,
                    onCheckedChange = onUpdateCheckEnabledChange,
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun FeatureChoiceCard(
    title: String,
    description: String,
    note: String? = null,
    content: @Composable () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
            Spacer(Modifier.height(12.dp))
            content()
            if (note != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun ScanMode.label(): String = when (this) {
    ScanMode.CAMERA -> "Kamera"
    ScanMode.NFC -> "NFC"
    ScanMode.BOTH -> "Beides"
}

private fun ScanVibration.label(): String = when (this) {
    ScanVibration.LIGHT -> "Leicht"
    ScanVibration.MEDIUM -> "Mittel"
    ScanVibration.STRONG -> "Stark"
}

@Composable
private fun FeatureToggleGroup(
    title: String,
    description: String,
    content: @Composable () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun FeatureToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun FeatureToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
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
                enabled = enabled,
            )
        }
    }
}
