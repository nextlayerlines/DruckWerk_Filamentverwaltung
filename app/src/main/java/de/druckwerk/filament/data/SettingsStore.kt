package de.druckwerk.filament.data

import android.content.Context
import de.druckwerk.filament.BuildConfig
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Eine verbundene Tabelle. Entweder eine eigene Tabelle mit Apps-Script-Web-App
 * (endpoint + secret) oder ein Nur-Lese-Link auf ein freigegebenes Google-Sheet
 * (sheetUrl). Im Nur-Lese-Modus liest die App ausschließlich das Blatt VIEW.
 */
@Serializable
data class TableProfile(
    val id: String,
    val name: String,
    val endpoint: String = "",
    val secret: String = "",
    val sheetUrl: String = "",
) {
    /** Ohne Schreib-Web-App: nur der öffentlich freigegebene Sheet-Link. */
    val readOnly: Boolean get() = sheetUrl.isNotBlank()

    val ready: Boolean
        get() = readOnly || (endpoint.trim().startsWith("http") && secret.isNotBlank())
}

/**
 * Tabelle + Secret. Es können mehrere Tabellen gespeichert werden; genau eine
 * ist aktiv. Reihenfolge beim ersten Start:
 * 1. In der App gespeicherter Wert (Einstellungen)
 * 2. BuildConfig aus local.properties
 *
 * Die Secrets liegen damit nicht im Git, aber natürlich weiterhin auf dem Gerät.
 */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("druckwerk_settings", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    init {
        migrateSingleTable()
    }

    val profiles: List<TableProfile>
        get() = readProfiles()

    var activeProfileId: String
        get() {
            val stored = prefs.getString(KEY_ACTIVE_PROFILE, null)
            val list = readProfiles()
            return list.firstOrNull { it.id == stored }?.id
                ?: list.firstOrNull()?.id
                .orEmpty()
        }
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_PROFILE, value).apply()
        }

    val activeProfile: TableProfile?
        get() {
            val list = readProfiles()
            return list.firstOrNull { it.id == activeProfileId } ?: list.firstOrNull()
        }

    val endpoint: String
        get() = activeProfile?.endpoint.orEmpty()

    val secret: String
        get() = activeProfile?.secret.orEmpty()

    var themeMode: ThemeMode
        get() = ThemeMode.fromStorage(prefs.getString(KEY_THEME, null))
        set(value) {
            prefs.edit().putString(KEY_THEME, value.storageValue).apply()
        }

    var themeDesign: ThemeDesign
        get() = ThemeDesign.fromStorage(prefs.getString(KEY_THEME_DESIGN, null))
        set(value) {
            prefs.edit().putString(KEY_THEME_DESIGN, value.storageValue).apply()
        }

    /** Schriftgröße der App in Prozent (80–150); 100 = Systemschrift. */
    var uiTextScalePercent: Int
        get() = UiTextScale.normalize(
            prefs.getInt(KEY_UI_TEXT_SCALE, UiTextScale.DEFAULT_PERCENT),
        )
        set(value) {
            prefs.edit().putInt(KEY_UI_TEXT_SCALE, UiTextScale.normalize(value)).apply()
        }

    var startView: StartView
        get() = StartView.fromStorage(prefs.getString(KEY_START_VIEW, null))
        set(value) {
            prefs.edit().putString(KEY_START_VIEW, value.storageValue).apply()
        }

    /**
     * Kartengröße (Spalten pro Zeile), auf die ein Doppel-Tipp in den
     * Farbkarten zurücksetzt. Gültig sind 2 bis 8 Karten.
     */
    var cardResetColumns: Int
        get() = prefs.getInt(KEY_CARD_RESET_COLUMNS, DEFAULT_CARD_RESET_COLUMNS)
            .coerceIn(MIN_CARD_RESET_COLUMNS, MAX_CARD_RESET_COLUMNS)
        set(value) {
            prefs.edit()
                .putInt(
                    KEY_CARD_RESET_COLUMNS,
                    value.coerceIn(MIN_CARD_RESET_COLUMNS, MAX_CARD_RESET_COLUMNS),
                )
                .apply()
        }

    /** Ab welchem Restanteil (Prozent) eine Spule als fast leer gilt. */
    var lowStockPercent: Int
        get() = prefs.getInt(KEY_LOW_STOCK_PERCENT, DEFAULT_LOW_STOCK_PERCENT)
            .coerceIn(MIN_LOW_STOCK_PERCENT, MAX_LOW_STOCK_PERCENT)
        set(value) {
            prefs.edit()
                .putInt(
                    KEY_LOW_STOCK_PERCENT,
                    value.coerceIn(MIN_LOW_STOCK_PERCENT, MAX_LOW_STOCK_PERCENT),
                )
                .apply()
        }

    /** Statistik-Karte über der Spulenliste anzeigen. */
    var showStats: Boolean
        get() = prefs.getBoolean(KEY_SHOW_STATS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_STATS, value).apply()
        }

    /** Wischen in den Spulendetails (nächste Spule derselben Materialgruppe). */
    var detailSwipe: Boolean
        get() = prefs.getBoolean(KEY_DETAIL_SWIPE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_DETAIL_SWIPE, value).apply()
        }

    /** Einkaufsliste (Warenkorb-Symbol, Einkaufsliste und Teilen) anzeigen. */
    var showShoppingList: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SHOPPING_LIST, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_SHOPPING_LIST, value).apply()
        }

    /** Merkliste (Lesezeichen in Details und im Wiege-Dialog) anzeigen. */
    var showWatchlist: Boolean
        get() = prefs.getBoolean(KEY_SHOW_WATCHLIST, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_WATCHLIST, value).apply()
        }

    /** Einstieg „Globale Suche“ im Drei-Punkte-Menü anbieten. */
    var showGlobalSearch: Boolean
        get() = prefs.getBoolean(KEY_SHOW_GLOBAL_SEARCH, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_GLOBAL_SEARCH, value).apply()
        }

    /** Schwebende Schnellzugriffsleiste mit fester Scan-Taste anzeigen. */
    var showBottomBar: Boolean
        get() = prefs.getBoolean(KEY_SHOW_BOTTOM_BAR, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_BOTTOM_BAR, value).apply()
        }

    /** Die vier Menüpunkte der unteren Leiste anzeigen; die Scan-Taste bleibt. */
    var showBottomBarItems: Boolean
        get() = prefs.getBoolean(KEY_SHOW_BOTTOM_BAR_ITEMS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_BOTTOM_BAR_ITEMS, value).apply()
        }

    /** In der unteren Leiste belegte Menüpunkte im Drei-Punkte-Menü ausblenden. */
    var bottomBarReplacesOverflow: Boolean
        get() = prefs.getBoolean(KEY_BOTTOM_BAR_REPLACES_OVERFLOW, false)
        set(value) {
            prefs.edit().putBoolean(KEY_BOTTOM_BAR_REPLACES_OVERFLOW, value).apply()
        }

    /** Belegung der vier Plätze der unteren Leiste (leer = nicht belegt). */
    var bottomBarSlots: List<String>
        get() = BottomBarSlots.decode(prefs.getString(KEY_BOTTOM_BAR_SLOTS, null))
        set(value) {
            prefs.edit()
                .putString(KEY_BOTTOM_BAR_SLOTS, BottomBarSlots.encode(value))
                .apply()
        }

    /** Einstieg „Inventur“ im Drei-Punkte-Menü anbieten. */
    var showInventory: Boolean
        get() = prefs.getBoolean(KEY_SHOW_INVENTORY, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_INVENTORY, value).apply()
        }

    /** Einstieg „Was ist eingelegt?“ im Drei-Punkte-Menü anbieten. */
    var showPrinters: Boolean
        get() = prefs.getBoolean(KEY_SHOW_PRINTERS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_PRINTERS, value).apply()
        }

    /** Gleiche Spulen in schreibbaren Tabellen zusammenfassen. */
    var groupSameSpoolsWrite: Boolean
        get() = prefs.getBoolean(KEY_GROUP_SAME_SPOOLS_WRITE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_GROUP_SAME_SPOOLS_WRITE, value).apply()
        }

    /** Gleiche Spulen in Nur-Lese-Tabellen zusammenfassen. */
    var groupSameSpoolsReadOnly: Boolean
        get() = prefs.getBoolean(KEY_GROUP_SAME_SPOOLS_READ_ONLY, true)
        set(value) {
            prefs.edit().putBoolean(KEY_GROUP_SAME_SPOOLS_READ_ONLY, value).apply()
        }

    /** Mehrfachauswahl in der Spulenliste anbieten. */
    var showMultiSelect: Boolean
        get() = prefs.getBoolean(KEY_SHOW_MULTI_SELECT, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_MULTI_SELECT, value).apply()
        }

    /** Einstieg „Daten prüfen“ im Drei-Punkte-Menü anbieten. */
    var showDataQuality: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DATA_QUALITY, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_DATA_QUALITY, value).apply()
        }

    /**
     * Ausgeblendete Meldungsarten der Datenprüfung (Enum-Namen). Neue
     * Meldungsarten sind damit automatisch aktiv.
     */
    var hiddenDataIssues: Set<String>
        get() = prefs.getStringSet(KEY_HIDDEN_DATA_ISSUES, null)?.toSet().orEmpty()
        set(value) {
            prefs.edit().putStringSet(KEY_HIDDEN_DATA_ISSUES, value).apply()
        }

    /** Erfassung der Spool-ID: Kamera, NFC oder beides. */
    var scanMode: ScanMode
        get() = ScanMode.fromStorage(prefs.getString(KEY_SCAN_MODE, null))
        set(value) {
            prefs.edit().putString(KEY_SCAN_MODE, value.storageValue).apply()
        }

    /** Stärke der Vibration beim Erkennen einer ID bzw. nach NFC-Schreiben. */
    var scanVibration: ScanVibration
        get() = ScanVibration.fromStorage(prefs.getString(KEY_SCAN_VIBRATION, null))
        set(value) {
            prefs.edit().putString(KEY_SCAN_VIBRATION, value.storageValue).apply()
        }

    /**
     * Automatische Update-Prüfung aktivieren. Die manuelle Prüfung ist
     * unabhängig davon immer möglich.
     */
    var updateCheckEnabled: Boolean
        get() = prefs.getBoolean(KEY_UPDATE_CHECK_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_UPDATE_CHECK_ENABLED, value).apply()
        }

    /** Zeitpunkt der letzten Update-Prüfung in Epoch-Millis; 0 = noch nie. */
    var lastUpdateCheck: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()
        }

    /** Sortierung der Spulenliste. */
    var spoolSort: SpoolSort
        get() = SpoolSort.fromStorage(prefs.getString(KEY_SPOOL_SORT, null))
        set(value) {
            prefs.edit().putString(KEY_SPOOL_SORT, value.storageValue).apply()
        }

    /** Erinnerung an das Trocknen (Badge, Filter und Liste). */
    var dryingReminder: Boolean
        get() = prefs.getBoolean(KEY_DRYING_REMINDER, true)
        set(value) {
            prefs.edit().putBoolean(KEY_DRYING_REMINDER, value).apply()
        }

    /** Intervalle in Tagen je Materialfamilie. */
    var dryingIntervals: DryingIntervals
        get() {
            val raw = prefs.getString(KEY_DRYING_INTERVALS, null) ?: return DryingIntervals()
            return runCatching { json.decodeFromString<DryingIntervals>(raw) }
                .getOrDefault(DryingIntervals())
                .normalized()
        }
        set(value) {
            prefs.edit()
                .putString(KEY_DRYING_INTERVALS, json.encodeToString(value.normalized()))
                .apply()
        }

    /** Erledigte Einträge der Einkaufsliste, getrennt je Tabelle. */
    fun shoppingDone(profileId: String): Set<String> =
        prefs.getStringSet(KEY_SHOPPING_DONE_PREFIX + profileId, null)?.toSet().orEmpty()

    /** Hakt einen Einkaufslisten-Eintrag ab oder nimmt das Häkchen zurück. */
    fun setShoppingDone(profileId: String, entryKey: String, done: Boolean) {
        val current = shoppingDone(profileId).toMutableSet()
        if (done) current += entryKey else current -= entryKey
        prefs.edit()
            .putStringSet(KEY_SHOPPING_DONE_PREFIX + profileId, current)
            .apply()
    }

    /** Entfernt alle Häkchen der Einkaufsliste für eine Tabelle. */
    fun clearShoppingDone(profileId: String) {
        prefs.edit().remove(KEY_SHOPPING_DONE_PREFIX + profileId).apply()
    }

    /** Merkliste (Spool-IDs) einer Tabelle in der Reihenfolge des Hinzufügens. */
    fun watchlist(profileId: String): List<String> {
        val raw = prefs.getString(KEY_WATCHLIST_PREFIX + profileId, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    /** Fügt eine Spule zur Merkliste hinzu oder entfernt sie wieder. */
    fun toggleWatchlist(profileId: String, spoolId: String): List<String> {
        val updated = toggleWatchlistEntry(watchlist(profileId), spoolId)
        prefs.edit()
            .putString(KEY_WATCHLIST_PREFIX + profileId, json.encodeToString(updated))
            .apply()
        return updated
    }

    /** Leert die Merkliste einer Tabelle. */
    fun clearWatchlist(profileId: String) {
        prefs.edit().remove(KEY_WATCHLIST_PREFIX + profileId).apply()
    }

    val isConfigured: Boolean
        get() = activeProfile?.ready == true

    /** Alle Einstellungen als JSON-Inhalt für eine Sicherungsdatei. */
    fun backupJson(): String = json.encodeToString(
        AppBackup(
            profiles = profiles,
            activeProfileId = activeProfileId,
            themeMode = themeMode.storageValue,
            themeDesign = themeDesign.storageValue,
            uiTextScalePercent = uiTextScalePercent,
            startView = startView.storageValue,
            cardResetColumns = cardResetColumns,
            lowStockPercent = lowStockPercent,
            showStats = showStats,
            detailSwipe = detailSwipe,
            showShoppingList = showShoppingList,
            showWatchlist = showWatchlist,
            showGlobalSearch = showGlobalSearch,
            showBottomBar = showBottomBar,
            showBottomBarItems = showBottomBarItems,
            bottomBarReplacesOverflow = bottomBarReplacesOverflow,
            bottomBarSlots = bottomBarSlots,
            showInventory = showInventory,
            showPrinters = showPrinters,
            groupSameSpoolsWrite = groupSameSpoolsWrite,
            groupSameSpoolsReadOnly = groupSameSpoolsReadOnly,
            showMultiSelect = showMultiSelect,
            showDataQuality = showDataQuality,
            hiddenDataIssues = hiddenDataIssues,
            scanMode = scanMode.storageValue,
            scanVibration = scanVibration.storageValue,
            updateCheckEnabled = updateCheckEnabled,
            spoolSort = spoolSort.storageValue,
            dryingReminder = dryingReminder,
            dryingIntervals = dryingIntervals,
        ),
    )

    /**
     * Liest eine Sicherung ein und ersetzt die aktuellen Einstellungen.
     * Gibt die eingelesene Sicherung zurück oder null, wenn die Datei
     * unbrauchbar ist (kaputtes JSON, keine Tabellen, neuere Version).
     */
    fun restoreFromJson(raw: String): AppBackup? {
        val backup = runCatching { json.decodeFromString<AppBackup>(raw) }.getOrNull()
            ?: return null
        if (backup.schema > AppBackup.SCHEMA_VERSION) return null
        val restored = backup.profiles.filter { it.id.isNotBlank() }
        if (restored.isEmpty()) return null
        writeProfiles(restored)
        activeProfileId = restored.firstOrNull { it.id == backup.activeProfileId }?.id
            ?: restored.first().id
        themeMode = ThemeMode.fromStorage(backup.themeMode)
        themeDesign = ThemeDesign.fromStorage(backup.themeDesign)
        uiTextScalePercent = backup.uiTextScalePercent
        startView = StartView.fromStorage(backup.startView)
        cardResetColumns = backup.cardResetColumns
        lowStockPercent = backup.lowStockPercent
        showStats = backup.showStats
        detailSwipe = backup.detailSwipe
        showShoppingList = backup.showShoppingList
        showWatchlist = backup.showWatchlist
        showGlobalSearch = backup.showGlobalSearch
        showBottomBar = backup.showBottomBar
        showBottomBarItems = backup.showBottomBarItems
        bottomBarReplacesOverflow = backup.bottomBarReplacesOverflow
        bottomBarSlots = backup.bottomBarSlots
        showInventory = backup.showInventory
        showPrinters = backup.showPrinters
        groupSameSpoolsWrite = backup.groupSameSpoolsWrite
        groupSameSpoolsReadOnly = backup.groupSameSpoolsReadOnly
        showMultiSelect = backup.showMultiSelect
        showDataQuality = backup.showDataQuality
        hiddenDataIssues = backup.hiddenDataIssues
        scanMode = ScanMode.fromStorage(backup.scanMode)
        scanVibration = ScanVibration.fromStorage(backup.scanVibration)
        updateCheckEnabled = backup.updateCheckEnabled
        spoolSort = SpoolSort.fromStorage(backup.spoolSort)
        dryingReminder = backup.dryingReminder
        dryingIntervals = backup.dryingIntervals
        return backup
    }

    fun selectProfile(id: String) {
        if (profiles.any { it.id == id }) activeProfileId = id
    }

    /** Fügt eine Tabelle hinzu, ohne die aktive Tabelle zu wechseln. */
    fun addProfile(name: String, endpoint: String, secret: String = ""): TableProfile {
        val profile = TableProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Tabelle" },
            endpoint = endpoint.trim(),
            secret = secret.trim(),
        )
        writeProfiles(profiles + profile)
        if (activeProfileId.isBlank()) activeProfileId = profile.id
        return profile
    }

    /** Fügt einen Nur-Lese-Link hinzu, ohne die aktive Tabelle zu wechseln. */
    fun addSheetProfile(name: String, sheetUrl: String): TableProfile {
        val profile = TableProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Freigegebene Tabelle" },
            sheetUrl = sheetUrl.trim(),
        )
        writeProfiles(profiles + profile)
        if (activeProfileId.isBlank()) activeProfileId = profile.id
        return profile
    }

    /** Aktualisiert eine Tabelle; Defaults behalten bestehende Werte. */
    fun updateProfile(
        id: String,
        name: String? = null,
        endpoint: String? = null,
        secret: String? = null,
        sheetUrl: String? = null,
    ) {
        writeProfiles(
            profiles.map { profile ->
                if (profile.id != id) {
                    profile
                } else {
                    profile.copy(
                        name = name?.trim()?.ifBlank { profile.name } ?: profile.name,
                        endpoint = endpoint?.trim() ?: profile.endpoint,
                        secret = secret?.trim() ?: profile.secret,
                        sheetUrl = sheetUrl?.trim() ?: profile.sheetUrl,
                    )
                }
            },
        )
    }

    fun updateActiveCredentials(endpoint: String, secret: String) {
        val id = activeProfile?.id ?: return
        updateProfile(id, endpoint = endpoint, secret = secret)
    }

    /** Löscht eine Tabelle; die letzte verbleibende kann nicht gelöscht werden. */
    fun deleteProfile(id: String) {
        val current = profiles
        if (current.size <= 1) return
        val remaining = current.filterNot { it.id == id }
        writeProfiles(remaining)
        if (activeProfileId == id) {
            activeProfileId = remaining.firstOrNull()?.id.orEmpty()
        }
    }

    private fun readProfiles(): List<TableProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<TableProfile>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun writeProfiles(list: List<TableProfile>) {
        prefs.edit().putString(KEY_PROFILES, json.encodeToString(list)).apply()
    }

    /** Übernimmt die bisherige Einzel-Tabelle als erstes Profil. */
    private fun migrateSingleTable() {
        if (prefs.contains(KEY_PROFILES)) return
        val oldEndpoint = prefs.getString(KEY_ENDPOINT, null) ?: BuildConfig.ENDPOINT
        val oldSecret = prefs.getString(KEY_SECRET, null) ?: BuildConfig.SECRET
        val profile = TableProfile(
            id = "default",
            name = "Standard",
            endpoint = oldEndpoint.trim(),
            secret = oldSecret.trim(),
        )
        writeProfiles(listOf(profile))
        activeProfileId = profile.id
        prefs.edit().remove(KEY_ENDPOINT).remove(KEY_SECRET).apply()
    }

    private companion object {
        const val KEY_ENDPOINT = "endpoint"
        const val KEY_SECRET = "secret"
        const val KEY_THEME = "theme"
        const val KEY_THEME_DESIGN = "theme_design"
        const val KEY_UI_TEXT_SCALE = "ui_text_scale_percent"
        const val KEY_START_VIEW = "start_view"
        const val KEY_CARD_RESET_COLUMNS = "card_reset_columns"
        const val KEY_LOW_STOCK_PERCENT = "low_stock_percent"
        const val KEY_SHOW_STATS = "show_stats"
        const val KEY_DETAIL_SWIPE = "detail_swipe"
        const val KEY_SHOW_SHOPPING_LIST = "show_shopping_list"
        const val KEY_SHOW_WATCHLIST = "show_watchlist"
        const val KEY_SHOW_GLOBAL_SEARCH = "show_global_search"
        const val KEY_SHOW_BOTTOM_BAR = "show_bottom_bar"
        const val KEY_SHOW_BOTTOM_BAR_ITEMS = "show_bottom_bar_items"
        const val KEY_BOTTOM_BAR_REPLACES_OVERFLOW = "bottom_bar_replaces_overflow"
        const val KEY_BOTTOM_BAR_SLOTS = "bottom_bar_slots"
        const val KEY_SHOW_INVENTORY = "show_inventory"
        const val KEY_SHOW_PRINTERS = "show_printers"
        const val KEY_GROUP_SAME_SPOOLS_WRITE = "group_same_spools_write"
        const val KEY_GROUP_SAME_SPOOLS_READ_ONLY = "group_same_spools_read_only"
        const val KEY_SHOW_MULTI_SELECT = "show_multi_select"
        const val KEY_SHOW_DATA_QUALITY = "show_data_quality"
        const val KEY_HIDDEN_DATA_ISSUES = "hidden_data_issues"
        const val KEY_SCAN_MODE = "scan_mode"
        const val KEY_SCAN_VIBRATION = "scan_vibration"
        const val KEY_UPDATE_CHECK_ENABLED = "update_check_enabled"
        const val KEY_LAST_UPDATE_CHECK = "last_update_check"
        const val KEY_SPOOL_SORT = "spool_sort"
        const val KEY_DRYING_REMINDER = "drying_reminder"
        const val KEY_DRYING_INTERVALS = "drying_intervals"
        const val KEY_SHOPPING_DONE_PREFIX = "shopping_done_"
        const val KEY_WATCHLIST_PREFIX = "watchlist_"
        const val KEY_PROFILES = "table_profiles"
        const val KEY_ACTIVE_PROFILE = "active_table_profile"
        const val MIN_CARD_RESET_COLUMNS = 2
        const val MAX_CARD_RESET_COLUMNS = 8
        const val DEFAULT_CARD_RESET_COLUMNS = 5
        const val MIN_LOW_STOCK_PERCENT = 5
        const val MAX_LOW_STOCK_PERCENT = 50
        const val DEFAULT_LOW_STOCK_PERCENT = 20
    }
}
