package de.druckwerk.filament.data

import kotlinx.serialization.Serializable

/**
 * Inhalt einer Sicherungsdatei. Gesichert werden die Tabellen (inklusive
 * Endpoint und Secret im Klartext) sowie alle Darstellungs- und Listeneinstellungen.
 */
@Serializable
data class AppBackup(
    val schema: Int = SCHEMA_VERSION,
    val profiles: List<TableProfile> = emptyList(),
    val activeProfileId: String = "",
    val themeMode: String = ThemeMode.SYSTEM.storageValue,
    val themeDesign: String = ThemeDesign.PETROL_COPPER.storageValue,
    val uiTextScalePercent: Int = UiTextScale.DEFAULT_PERCENT,
    val startView: String = StartView.LIST.storageValue,
    val cardResetColumns: Int = 5,
    val lowStockPercent: Int = 20,
    val showStats: Boolean = true,
    val detailSwipe: Boolean = true,
    val showShoppingList: Boolean = true,
    val showWatchlist: Boolean = true,
    val showGlobalSearch: Boolean = true,
    /** Schwebende Schnellzugriffsleiste mit fester Scan-Taste anzeigen. */
    val showBottomBar: Boolean = true,
    /** Menüpunkte der unteren Leiste anzeigen; die Scan-Taste bleibt immer sichtbar. */
    val showBottomBarItems: Boolean = true,
    /** Die in der unteren Leiste belegten Menüpunkte im Drei-Punkte-Menü ausblenden. */
    val bottomBarReplacesOverflow: Boolean = false,
    /** Belegung der vier Plätze der unteren Leiste. */
    val bottomBarSlots: List<String> = BottomBarSlots.DEFAULT,
    val showInventory: Boolean = true,
    val showPrinters: Boolean = true,
    val groupSameSpoolsWrite: Boolean = true,
    val groupSameSpoolsReadOnly: Boolean = true,
    val showMultiSelect: Boolean = true,
    val showDataQuality: Boolean = true,
    val hiddenDataIssues: Set<String> = emptySet(),
    val scanMode: String = ScanMode.BOTH.storageValue,
    val scanVibration: String = ScanVibration.MEDIUM.storageValue,
    val updateCheckEnabled: Boolean = true,
    val spoolSort: String = SpoolSort.ID.storageValue,
    val dryingReminder: Boolean = true,
    val dryingIntervals: DryingIntervals = DryingIntervals(),
) {
    companion object {
        const val SCHEMA_VERSION = 1
    }
}
