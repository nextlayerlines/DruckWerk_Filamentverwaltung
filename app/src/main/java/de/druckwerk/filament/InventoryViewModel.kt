package de.druckwerk.filament

import android.app.Application
import android.net.ConnectivityManager
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.druckwerk.filament.data.AppBackup
import de.druckwerk.filament.data.BackendVersionStatus
import de.druckwerk.filament.data.BottomBarAction
import de.druckwerk.filament.data.BottomBarSlots
import de.druckwerk.filament.data.CsvSpool
import de.druckwerk.filament.data.DryingIntervals
import de.druckwerk.filament.data.InventoryCache
import de.druckwerk.filament.data.InventoryRepository
import de.druckwerk.filament.data.MIN_BACKEND_VERSION
import de.druckwerk.filament.data.NetworkMonitor
import de.druckwerk.filament.data.RemoteInventoryRepository
import de.druckwerk.filament.data.ScanMode
import de.druckwerk.filament.data.ScanVibration
import de.druckwerk.filament.data.SettingsStore
import de.druckwerk.filament.data.SheetInventoryRepository
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.SpoolSort
import de.druckwerk.filament.data.StartView
import de.druckwerk.filament.data.TableProfile
import de.druckwerk.filament.data.UpdateCheckResult
import de.druckwerk.filament.data.UpdateChecker
import de.druckwerk.filament.data.ViewColumn
import de.druckwerk.filament.data.friendlyMessage
import de.druckwerk.filament.data.shouldAutoCheck
import de.druckwerk.filament.data.toFields
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.UnknownHostException

/**
 * Zuletzt gelöschte Spule samt Tabelle, damit das Löschen kurzzeitig
 * rückgängig gemacht werden kann.
 */
data class PendingUndo(
    val spool: Spool,
    val profileId: String,
)

data class UiState(
    val spools: List<Spool> = emptyList(),
    val profiles: List<TableProfile> = emptyList(),
    val activeProfileId: String? = null,
    val startView: StartView = StartView.LIST,
    val cardResetColumns: Int = 5,
    val lowStockPercent: Int = 20,
    /** Statistik-Karte über der Spulenliste anzeigen. */
    val showStats: Boolean = true,
    /** Wischen in den Spulendetails aktiviert. */
    val detailSwipe: Boolean = true,
    /** Einkaufsliste (Warenkorb, Einkaufsliste und Teilen) anzeigen. */
    val showShoppingList: Boolean = true,
    /** Merkliste (Lesezeichen in Details und im Wiege-Dialog) anzeigen. */
    val showWatchlist: Boolean = true,
    /** Einstieg „Globale Suche“ im Drei-Punkte-Menü anbieten. */
    val showGlobalSearch: Boolean = true,
    /** Untere Schnellzugriffsleiste mit fester Scan-Taste anzeigen. */
    val showBottomBar: Boolean = true,
    /** Die vier Menüpunkte der unteren Leiste anzeigen (Scan-Taste bleibt). */
    val showBottomBarItems: Boolean = true,
    /** In der unteren Leiste belegte Menüpunkte im Drei-Punkte-Menü ausblenden. */
    val bottomBarReplacesOverflow: Boolean = false,
    /** Belegung der vier Plätze der unteren Leiste. */
    val bottomBarSlots: List<String> = BottomBarSlots.DEFAULT,
    /** Einstieg „Inventur“ im Drei-Punkte-Menü anbieten. */
    val showInventory: Boolean = true,
    /** Einstieg „Was ist eingelegt?“ im Drei-Punkte-Menü anbieten. */
    val showPrinters: Boolean = true,
    /** Gleiche Spulen in schreibbaren Tabellen zusammenfassen. */
    val groupSameSpoolsWrite: Boolean = true,
    /** Gleiche Spulen in Nur-Lese-Tabellen zusammenfassen. */
    val groupSameSpoolsReadOnly: Boolean = true,
    /** Mehrfachauswahl in der Spulenliste anbieten. */
    val showMultiSelect: Boolean = true,
    /** Einstieg „Daten prüfen“ anbieten. */
    val showDataQuality: Boolean = true,
    /** Ausgeblendete Meldungsarten der Datenprüfung. */
    val hiddenDataIssues: Set<String> = emptySet(),
    /** Erfassung der Spool-ID: Kamera, NFC oder beides. */
    val scanMode: ScanMode = ScanMode.BOTH,
    /** Stärke der Vibration beim Erkennen einer ID bzw. nach NFC-Schreiben. */
    val scanVibration: ScanVibration = ScanVibration.MEDIUM,
    /** Automatische Update-Prüfung aktiviert; manuell ist immer möglich. */
    val updateCheckEnabled: Boolean = true,
    /** Laufende Update-Prüfung. */
    val checkingUpdate: Boolean = false,
    /** Ergebnis der letzten Update-Prüfung. */
    val updateResult: UpdateCheckResult? = null,
    /** Hinweis auf ein automatisch gefundenes Update (einmalige Snackbar). */
    val updateNotice: String? = null,
    /** Trocknungs-Erinnerung (Badge, Filter und Liste). */
    val dryingReminder: Boolean = true,
    /** Intervalle in Tagen je Materialfamilie. */
    val dryingIntervals: DryingIntervals = DryingIntervals(),
    val spoolSort: SpoolSort = SpoolSort.ID,
    /** Erledigte Einkaufslisten-Einträge der aktiven Tabelle. */
    val shoppingDone: Set<String> = emptySet(),
    /** Spool-IDs auf der Merkliste der aktiven Tabelle. */
    val watchlist: List<String> = emptyList(),
    /** Zuletzt gelöschte Spule für „Rückgängig“ (nur aktive Tabelle). */
    val pendingUndo: PendingUndo? = null,
    val loading: Boolean = false,
    val initialLoadComplete: Boolean = false,
    val creating: Boolean = false,
    val saving: Boolean = false,
    val importing: Boolean = false,
    val importTotal: Int = 0,
    val importDone: Int = 0,
    val configured: Boolean = false,
    val testing: Boolean = false,
    val preparing: Boolean = false,
    /** Tabelle, deren VIEW-Spalten gerade im Dialog bearbeitet werden. */
    val viewConfigProfileId: String? = null,
    val viewConfigColumns: List<ViewColumn> = emptyList(),
    val viewConfigReady: Boolean = false,
    val viewConfigLoading: Boolean = false,
    val viewConfigSaving: Boolean = false,
    val viewConfigSaved: Boolean = false,
    val viewConfigError: String? = null,
    /** Hinweis auf ein zu altes Apps-Script-Backend (einmal je Tabelle). */
    val backendIssue: BackendVersionStatus? = null,
    val testResult: String? = null,
    /** Tabelle, zu der Test-/Vorbereiten-Ergebnis gehört. */
    val testProfileId: String? = null,
    /** Keine Internetverbindung; zwischengespeicherte Tabelle ist nur lesbar. */
    val offline: Boolean = false,
    /** Hinweis auf fehlende Internetverbindung anzeigen. */
    val offlineNotice: Boolean = false,
    val error: String? = null,
    val message: String? = null,
) {
    val activeProfile: TableProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    /** Wahr, wenn die aktive Tabelle ein Nur-Lese-Link ist oder offline geöffnet wurde. */
    val readOnly: Boolean
        get() = activeProfile?.readOnly == true || offline

    /** Globale Suche benötigt mindestens zwei eingerichtete Tabellen. */
    val globalSearchAvailable: Boolean
        get() = profiles.size > 1

    /** Wahr, wenn die Globale Suche angeboten werden soll. */
    val globalSearchEnabled: Boolean
        get() = showGlobalSearch && globalSearchAvailable
}

class InventoryViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = SettingsStore(app)
    private val cache = InventoryCache(app)
    private val network = NetworkMonitor(app)
    private val onlineAtStart = network.isOnline()
    private val remoteRepo: InventoryRepository = RemoteInventoryRepository(settings)
    private val updateChecker = UpdateChecker()
    private var refreshJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    /** Zuletzt geladener Bestand der aktiven Tabelle, sofern vorhanden. */
    private val cachedSpools: List<Spool>? =
        cache.load(settings.activeProfile)?.sortedForDisplay()

    /** Bereits geprüfte Backend-Verbindungen (Tabelle + Endpoint + Secret). */
    private val checkedBackends = mutableSetOf<String>()

    /** Repository der aktiven Tabelle (schreibend oder nur lesend). */
    private val repo: InventoryRepository
        get() = settings.activeProfile?.let(::repoFor) ?: remoteRepo

    /** Repository für eine bestimmte Tabelle, auch wenn sie nicht aktiv ist. */
    private fun repoFor(profile: TableProfile): InventoryRepository = when {
        profile.readOnly -> SheetInventoryRepository(profile.sheetUrl)
        profile.id == settings.activeProfileId -> remoteRepo
        else -> RemoteInventoryRepository(settings) { profile.endpoint to profile.secret }
    }

    private fun blockIfReadOnly(profile: TableProfile?): Boolean {
        val offline = _state.value.offline
        if (profile?.readOnly == true || offline) {
            _state.update {
                it.copy(
                    error = if (profile?.readOnly == true) {
                        "„${profile.name}“ ist nur lesbar – Änderungen sind nicht möglich."
                    } else {
                        "Keine Internetverbindung – Änderungen sind nicht möglich."
                    },
                )
            }
            return true
        }
        return false
    }

    private val _state = MutableStateFlow(
        UiState(
            spools = cachedSpools.orEmpty(),
            profiles = settings.profiles,
            activeProfileId = settings.activeProfileId,
            startView = settings.startView,
            cardResetColumns = settings.cardResetColumns,
            lowStockPercent = settings.lowStockPercent,
            showStats = settings.showStats,
            detailSwipe = settings.detailSwipe,
            showShoppingList = settings.showShoppingList,
            showWatchlist = settings.showWatchlist,
            showGlobalSearch = settings.showGlobalSearch,
            showBottomBar = settings.showBottomBar,
            showBottomBarItems = settings.showBottomBarItems,
            bottomBarReplacesOverflow = settings.bottomBarReplacesOverflow,
            bottomBarSlots = settings.bottomBarSlots,
            showInventory = settings.showInventory,
            showPrinters = settings.showPrinters,
            groupSameSpoolsWrite = settings.groupSameSpoolsWrite,
            groupSameSpoolsReadOnly = settings.groupSameSpoolsReadOnly,
            showMultiSelect = settings.showMultiSelect,
            showDataQuality = settings.showDataQuality,
            hiddenDataIssues = settings.hiddenDataIssues,
            scanMode = settings.scanMode,
            scanVibration = settings.scanVibration,
            updateCheckEnabled = settings.updateCheckEnabled,
            dryingReminder = settings.dryingReminder,
            dryingIntervals = settings.dryingIntervals,
            spoolSort = settings.spoolSort,
            shoppingDone = settings.shoppingDone(settings.activeProfileId),
            watchlist = settings.watchlist(settings.activeProfileId),
            configured = settings.isConfigured,
            loading = settings.isConfigured && onlineAtStart,
            // Mit lokalem Zwischenstand (oder offline) erscheint der Bestand
            // sofort; der Ladebildschirm bleibt nur beim ersten Start ohne
            // Zwischenstand und mit Internetverbindung.
            initialLoadComplete = !settings.isConfigured ||
                cachedSpools != null ||
                !onlineAtStart,
            offline = settings.isConfigured && !onlineAtStart,
            offlineNotice = settings.isConfigured && !onlineAtStart,
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        networkCallback = network.watch(
            onOnline = {
                Handler(Looper.getMainLooper()).post {
                    if (_state.value.offline) refresh()
                }
            },
            onOffline = {
                Handler(Looper.getMainLooper()).post {
                    val current = _state.value
                    if (current.configured && !current.offline && !network.isOnline()) {
                        _state.update {
                            it.copy(
                                loading = false,
                                offline = true,
                                offlineNotice = true,
                                error = null,
                            )
                        }
                    }
                }
            },
        )
        if (settings.isConfigured) refresh()
        maybeAutoCheckForUpdates()
    }

    override fun onCleared() {
        network.unwatch(networkCallback)
        networkCallback = null
        super.onCleared()
    }

    fun find(id: String): Spool? =
        _state.value.spools.firstOrNull { it.id.equals(id, ignoreCase = true) }

    private fun UiState.withSettings(): UiState = copy(
        profiles = settings.profiles,
        activeProfileId = settings.activeProfileId,
        startView = settings.startView,
        cardResetColumns = settings.cardResetColumns,
        lowStockPercent = settings.lowStockPercent,
        showStats = settings.showStats,
        detailSwipe = settings.detailSwipe,
        showShoppingList = settings.showShoppingList,
        showWatchlist = settings.showWatchlist,
        showGlobalSearch = settings.showGlobalSearch,
        showBottomBar = settings.showBottomBar,
        showBottomBarItems = settings.showBottomBarItems,
        bottomBarReplacesOverflow = settings.bottomBarReplacesOverflow,
        bottomBarSlots = settings.bottomBarSlots,
        showInventory = settings.showInventory,
        showPrinters = settings.showPrinters,
        groupSameSpoolsWrite = settings.groupSameSpoolsWrite,
        groupSameSpoolsReadOnly = settings.groupSameSpoolsReadOnly,
        showMultiSelect = settings.showMultiSelect,
        showDataQuality = settings.showDataQuality,
        hiddenDataIssues = settings.hiddenDataIssues,
        scanMode = settings.scanMode,
        scanVibration = settings.scanVibration,
        updateCheckEnabled = settings.updateCheckEnabled,
        dryingReminder = settings.dryingReminder,
        dryingIntervals = settings.dryingIntervals,
        spoolSort = settings.spoolSort,
        shoppingDone = settings.shoppingDone(settings.activeProfileId),
        configured = settings.isConfigured,
    )

    fun setStartView(view: StartView) {
        settings.startView = view
        _state.update { it.copy(startView = view) }
    }

    fun setCardResetColumns(columns: Int) {
        settings.cardResetColumns = columns
        _state.update { it.copy(cardResetColumns = settings.cardResetColumns) }
    }

    fun setLowStockPercent(percent: Int) {
        settings.lowStockPercent = percent
        _state.update { it.copy(lowStockPercent = settings.lowStockPercent) }
    }

    /** Statistik-Karte ein- oder ausblenden. */
    fun setShowStats(show: Boolean) {
        settings.showStats = show
        _state.update { it.copy(showStats = show) }
    }

    /** Wischen in den Spulendetails ein- oder ausschalten. */
    fun setDetailSwipe(enabled: Boolean) {
        settings.detailSwipe = enabled
        _state.update { it.copy(detailSwipe = enabled) }
    }

    /** Einkaufsliste ein- oder ausblenden. */
    fun setShowShoppingList(show: Boolean) {
        settings.showShoppingList = show
        _state.update { it.copy(showShoppingList = show) }
    }

    /** Merkliste ein- oder ausblenden. */
    fun setShowWatchlist(show: Boolean) {
        settings.showWatchlist = show
        _state.update { it.copy(showWatchlist = show) }
    }

    /** Einstieg „Globale Suche“ ein- oder ausblenden. */
    fun setShowGlobalSearch(show: Boolean) {
        // Mit nur einer Tabelle ergibt die globale Suche keinen Sinn.
        if (show && settings.profiles.size <= 1) return
        settings.showGlobalSearch = show
        _state.update { it.copy(showGlobalSearch = show) }
    }

    /** Untere Schnellzugriffsleiste ein- oder ausblenden. */
    fun setShowBottomBar(show: Boolean) {
        settings.showBottomBar = show
        _state.update { it.copy(showBottomBar = show) }
    }

    /** Menüpunkte der unteren Leiste ein- oder ausblenden (Scan bleibt sichtbar). */
    fun setShowBottomBarItems(show: Boolean) {
        settings.showBottomBarItems = show
        _state.update { it.copy(showBottomBarItems = show) }
    }

    /** Belegte Menüpunkte im Drei-Punkte-Menü ausblenden oder wieder zeigen. */
    fun setBottomBarReplacesOverflow(replace: Boolean) {
        settings.bottomBarReplacesOverflow = replace
        _state.update { it.copy(bottomBarReplacesOverflow = replace) }
    }

    /** Einen Platz der unteren Leiste belegen (null = leer). */
    fun setBottomBarSlot(index: Int, action: BottomBarAction?) {
        val updated = BottomBarSlots.assign(_state.value.bottomBarSlots, index, action)
        settings.bottomBarSlots = updated
        _state.update { it.copy(bottomBarSlots = updated) }
    }

    /** Einstieg „Inventur“ ein- oder ausblenden. */
    fun setShowInventory(show: Boolean) {
        settings.showInventory = show
        _state.update { it.copy(showInventory = show) }
    }

    /** Einstieg „Was ist eingelegt?“ ein- oder ausblenden. */
    fun setShowPrinters(show: Boolean) {
        settings.showPrinters = show
        _state.update { it.copy(showPrinters = show) }
    }

    /** Spule zur Merkliste hinzufügen oder daraus entfernen. */
    fun toggleWatchlist(spoolId: String) {
        val updated = settings.toggleWatchlist(settings.activeProfileId, spoolId)
        _state.update { it.copy(watchlist = updated) }
    }

    /** Merkliste der aktiven Tabelle leeren. */
    fun clearWatchlist() {
        settings.clearWatchlist(settings.activeProfileId)
        _state.update { it.copy(watchlist = emptyList()) }
    }

    /** Gleiche Spulen in schreibbaren Tabellen zusammenfassen oder einzeln zeigen. */
    fun setGroupSameSpoolsWrite(enabled: Boolean) {
        settings.groupSameSpoolsWrite = enabled
        _state.update { it.copy(groupSameSpoolsWrite = enabled) }
    }

    /** Gleiche Spulen in Nur-Lese-Tabellen zusammenfassen oder einzeln zeigen. */
    fun setGroupSameSpoolsReadOnly(enabled: Boolean) {
        settings.groupSameSpoolsReadOnly = enabled
        _state.update { it.copy(groupSameSpoolsReadOnly = enabled) }
    }

    /** Mehrfachauswahl in der Spulenliste ein- oder ausblenden. */
    fun setShowMultiSelect(show: Boolean) {
        settings.showMultiSelect = show
        _state.update { it.copy(showMultiSelect = show) }
    }

    /** Einsteig „Daten prüfen“ ein- oder ausblenden. */
    fun setShowDataQuality(show: Boolean) {
        settings.showDataQuality = show
        _state.update { it.copy(showDataQuality = show) }
    }

    /** Eine Meldungsart der Datenprüfung ein- oder ausblenden. */
    fun setDataIssueEnabled(type: String, enabled: Boolean) {
        val current = settings.hiddenDataIssues.toMutableSet()
        if (enabled) current -= type else current += type
        settings.hiddenDataIssues = current
        _state.update { it.copy(hiddenDataIssues = current) }
    }

    /** Erfassungsart der Spool-ID ändern (Kamera, NFC oder beides). */
    fun setScanMode(mode: ScanMode) {
        settings.scanMode = mode
        _state.update { it.copy(scanMode = mode) }
    }

    /** Stärke der Scan-Vibration ändern (leicht, mittel, stark). */
    fun setScanVibration(strength: ScanVibration) {
        settings.scanVibration = strength
        _state.update { it.copy(scanVibration = strength) }
    }

    /** Automatische Update-Prüfung ein- oder ausschalten; manuell geht immer. */
    fun setUpdateCheckEnabled(enabled: Boolean) {
        settings.updateCheckEnabled = enabled
        _state.update { it.copy(updateCheckEnabled = enabled) }
    }

    /**
     * Prüft auf eine neuere Version. Die manuelle Prüfung ist immer möglich;
     * nur die automatische Prüfung respektiert den Schalter. Bei der
     * automatischen Prüfung wird nur bei einem gefundenen Update gemeldet.
     */
    fun checkForUpdates(manual: Boolean = true) {
        if (!manual && !settings.updateCheckEnabled) return
        if (_state.value.checkingUpdate) return
        viewModelScope.launch {
            _state.update { it.copy(checkingUpdate = true) }
            val result = updateChecker.check(BuildConfig.VERSION_NAME)
            settings.lastUpdateCheck = System.currentTimeMillis()
            _state.update {
                it.copy(
                    checkingUpdate = false,
                    updateResult = result,
                    updateNotice = if (!manual && result is UpdateCheckResult.UpdateAvailable) {
                        "Update verfügbar: Version ${result.latestVersion}"
                    } else {
                        it.updateNotice
                    },
                )
            }
        }
    }

    /** Automatische Prüfung höchstens einmal pro Tag, sofern aktiviert. */
    private fun maybeAutoCheckForUpdates() {
        val due = shouldAutoCheck(
            enabled = settings.updateCheckEnabled,
            lastCheckMillis = settings.lastUpdateCheck,
            nowMillis = System.currentTimeMillis(),
        )
        if (due) checkForUpdates(manual = false)
    }

    /**
     * Prüft einmal je Sitzung, ob das verbundene Backend mindestens
     * [MIN_BACKEND_VERSION] meldet, und zeigt bei Bedarf einen Hinweis mit
     * Anleitung. Nach einer neuen Bereitstellung genügt ein Neustart oder ein
     * erneuter Verbindungstest.
     */
    fun checkBackendVersion(profile: TableProfile? = settings.activeProfile) {
        if (profile == null || profile.readOnly || !profile.ready) return
        val key = backendKey(profile)
        if (!checkedBackends.add(key)) return
        viewModelScope.launch {
            val result = runCatching { repoFor(profile).version() }
            if (result.isFailure) {
                // Netzfehler: beim nächsten Laden erneut versuchen.
                checkedBackends.remove(key)
                return@launch
            }
            if (settings.activeProfileId != profile.id) return@launch
            evaluateBackendVersion(profile, result.getOrNull())
        }
    }

    private fun backendKey(profile: TableProfile): String =
        "${profile.id}|${profile.endpoint.trim()}|${profile.secret}"

    /** Merkt eine zu alte Backend-Version vor bzw. entfernt den Hinweis. */
    private fun evaluateBackendVersion(profile: TableProfile, version: String?) {
        val status = BackendVersionStatus(profile.id, profile.name, version)
        _state.update { current ->
            when {
                status.outdated -> current.copy(backendIssue = status)
                current.backendIssue?.profileId == profile.id ->
                    current.copy(backendIssue = null)
                else -> current
            }
        }
    }

    /** Blendet den Hinweis auf ein veraltetes Backend aus. */
    fun dismissBackendIssue() = _state.update { it.copy(backendIssue = null) }

    /** Blendet den Hinweis auf die fehlende Internetverbindung aus. */
    fun dismissOfflineNotice() = _state.update { it.copy(offlineNotice = false) }

    /** Zeigt den Hinweis auf die fehlende Internetverbindung wieder an. */
    fun showOfflineNotice() = _state.update { it.copy(offlineNotice = it.offline) }

    /** Trocknungs-Erinnerung ein- oder ausschalten. */
    fun setDryingReminder(enabled: Boolean) {
        settings.dryingReminder = enabled
        _state.update { it.copy(dryingReminder = enabled) }
    }

    /**
     * Ändert ein Trocknungsintervall. [key] ist PLA, PETG, TPU, ABS, ASA,
     * PC, PVA, PA oder OTHER.
     */
    fun setDryingDays(key: String, days: Int) {
        val current = settings.dryingIntervals
        val updated = when (key.uppercase()) {
            "PLA" -> current.copy(pla = days)
            "PETG" -> current.copy(petg = days)
            "TPU" -> current.copy(tpu = days)
            "ABS" -> current.copy(abs = days)
            "ASA" -> current.copy(asa = days)
            "PC" -> current.copy(pc = days)
            "PVA" -> current.copy(pva = days)
            "PA" -> current.copy(pa = days)
            else -> current.copy(other = days)
        }.normalized()
        settings.dryingIntervals = updated
        _state.update { it.copy(dryingIntervals = updated) }
    }

    fun setSpoolSort(sort: SpoolSort) {
        settings.spoolSort = sort
        _state.update { it.copy(spoolSort = sort) }
    }

    /** Häkchen eines Einkaufslisten-Eintrags setzen oder entfernen. */
    fun setShoppingDone(entryKey: String, done: Boolean) {
        val profileId = settings.activeProfileId
        settings.setShoppingDone(profileId, entryKey, done)
        _state.update { it.copy(shoppingDone = settings.shoppingDone(profileId)) }
    }

    /** Alle Häkchen der Einkaufsliste für die aktive Tabelle löschen. */
    fun clearShoppingDone() {
        val profileId = settings.activeProfileId
        settings.clearShoppingDone(profileId)
        _state.update { it.copy(shoppingDone = emptySet()) }
    }

    /** Inhalt einer Sicherungsdatei erzeugen. */
    fun backupJson(): String = settings.backupJson()

    /** Sicherung einlesen; null, wenn die Datei nicht passt. */
    fun restoreBackup(raw: String): AppBackup? {
        val backup = settings.restoreFromJson(raw) ?: return null
        cache.clearAll()
        val configured = settings.isConfigured
        checkedBackends.clear()
        _state.update {
            it.withSettings().copy(
                spools = emptyList(),
                loading = configured,
                initialLoadComplete = it.initialLoadComplete || !configured,
                backendIssue = null,
                error = null,
                message = null,
                pendingUndo = null,
                testResult = null,
                testProfileId = null,
            )
        }
        if (configured) refresh()
        return backup
    }

    fun refresh() {
        refreshJob?.cancel()
        if (!settings.isConfigured) {
            _state.update {
                it.withSettings().copy(
                    configured = false,
                    loading = false,
                    initialLoadComplete = true,
                    offline = false,
                    offlineNotice = false,
                )
            }
            return
        }
        val profile = settings.activeProfile
        refreshJob = viewModelScope.launch {
            if (!network.isOnline()) {
                // Offline: zwischengespeicherten Bestand nur lesend anzeigen.
                _state.update {
                    it.copy(
                        loading = false,
                        initialLoadComplete = true,
                        configured = true,
                        offline = true,
                        offlineNotice = true,
                    )
                }
                return@launch
            }
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repo.list() }
                .onSuccess { list ->
                    val sorted = list.sortedForDisplay()
                    _state.update {
                        it.withSettings().copy(
                            spools = sorted,
                            loading = false,
                            initialLoadComplete = true,
                            configured = true,
                            offline = false,
                            offlineNotice = false,
                        )
                    }
                    cache.save(profile, sorted)
                    // Nach erfolgreichem Laden einmalig prüfen, ob die
                    // bereitgestellte Backend-Version zur App passt.
                    checkBackendVersion(settings.activeProfile)
                }
                .onFailure { e ->
                    if (e is CancellationException) return@onFailure
                    val offline = e is UnknownHostException || !network.isOnline()
                    _state.update {
                        it.copy(
                            loading = false,
                            initialLoadComplete = true,
                            offline = offline,
                            offlineNotice = offline,
                            error = if (offline) null else e.friendlyMessage(),
                        )
                    }
                }
        }
    }

    /** Optimistisch: sofort lokal ändern, bei Serverfehler zurückrollen. */
    fun updateSpool(id: String, fields: Map<String, String>, onSaved: (() -> Unit)? = null) {
        if (blockIfReadOnly(settings.activeProfile)) return
        val before = _state.value.spools
        _state.update { current ->
            current.copy(
                spools = current.spools.map { spool ->
                    if (spool.id.equals(id, ignoreCase = true)) spool.withFields(fields) else spool
                },
                saving = true,
                error = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.update(id, fields) }
                .onSuccess {
                    _state.update { it.copy(saving = false) }
                    cache.save(settings.activeProfile, _state.value.spools)
                    onSaved?.invoke()
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(saving = false, spools = before, error = e.friendlyMessage())
                    }
                }
        }
    }

    /**
     * Ändert mehrere Spulen gleichzeitig (z. B. Lagerort oder Trocknungsdatum).
     * Die Änderung erscheint sofort lokal; bei einem Serverfehler wird der
     * Bestand neu geladen, damit keine halb aktualisierten Zeilen bleiben.
     */
    fun updateSpools(ids: Collection<String>, fields: Map<String, String>) {
        if (blockIfReadOnly(settings.activeProfile)) return
        val wanted = ids.map { it.uppercase() }.toSet()
        if (wanted.isEmpty()) return
        val before = _state.value.spools
        _state.update { current ->
            current.copy(
                spools = current.spools.map { spool ->
                    if (spool.id.uppercase() in wanted) spool.withFields(fields) else spool
                },
                saving = true,
                error = null,
            )
        }
        viewModelScope.launch {
            var failure: Throwable? = null
            wanted.forEach { id ->
                runCatching { repo.update(id, fields) }
                    .onFailure { if (failure == null) failure = it }
            }
            val error = failure
            if (error == null) {
                val label = if (wanted.size == 1) "Spule" else "Spulen"
                _state.update {
                    it.copy(saving = false, message = "${wanted.size} $label aktualisiert")
                }
                cache.save(settings.activeProfile, _state.value.spools)
            } else {
                val reloaded = runCatching { repo.list() }.getOrNull()
                _state.update {
                    it.copy(
                        saving = false,
                        spools = reloaded?.sortedForDisplay() ?: before,
                        error = error.friendlyMessage(),
                    )
                }
                reloaded?.let {
                    cache.save(settings.activeProfile, it.sortedForDisplay())
                }
            }
        }
    }

    fun createSpool(id: String, fields: Map<String, String>, onCreated: (String) -> Unit) {
        if (blockIfReadOnly(settings.activeProfile)) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, creating = true, error = null) }
            runCatching { repo.create(id, fields) }
                .onSuccess { newId ->
                    val list = runCatching { repo.list() }.getOrDefault(_state.value.spools)
                        .sortedForDisplay()
                    _state.update {
                        it.copy(
                            spools = list,
                            loading = false,
                            creating = false,
                        )
                    }
                    cache.save(settings.activeProfile, list)
                    onCreated(newId)
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            loading = false,
                            creating = false,
                            error = e.friendlyMessage(),
                        )
                    }
                }
        }
    }

    fun importSpools(profileId: String, rows: List<CsvSpool>) {
        if (rows.isEmpty()) return
        val profile = settings.profiles.firstOrNull { it.id == profileId } ?: return
        if (profile.readOnly) {
            _state.update {
                it.copy(error = "„${profile.name}“ ist nur lesbar – Import nicht möglich.")
            }
            return
        }
        if (_state.value.offline) {
            _state.update {
                it.copy(error = "Keine Internetverbindung – Import nicht möglich.")
            }
            return
        }
        val isActive = profile.id == settings.activeProfileId
        val targetRepo = repoFor(profile)
        viewModelScope.launch {
            _state.update {
                it.copy(
                    importing = true,
                    importTotal = rows.size,
                    importDone = 0,
                    loading = false,
                    error = null,
                    message = null,
                )
            }
            var imported = 0
            val failures = mutableListOf<String>()
            rows.forEachIndexed { index, row ->
                runCatching { targetRepo.create(row.id, row.fields) }
                    .onSuccess { imported++ }
                    .onFailure { e ->
                        val label = listOf(
                            row.fields["material"].orEmpty(),
                            row.fields["color"].orEmpty(),
                        ).filter { it.isNotBlank() }.joinToString(" ")
                        failures += "${label.ifBlank { row.id.ifBlank { "Zeile ${index + 1}" } }}: ${e.friendlyMessage()}"
                    }
                _state.update { it.copy(importDone = index + 1) }
            }
            val list = if (isActive) {
                runCatching { repo.list() }.getOrDefault(_state.value.spools)
            } else {
                _state.value.spools
            }.sortedForDisplay()
            val failed = rows.size - imported
            _state.update {
                it.copy(
                    spools = if (isActive) list else it.spools,
                    importing = false,
                    loading = false,
                    initialLoadComplete = true,
                    message = if (failed == 0) {
                        "$imported Spule(n) in „${profile.name}“ importiert"
                    } else {
                        "$imported von ${rows.size} Spulen in „${profile.name}“ importiert, " +
                            "$failed fehlgeschlagen"
                    },
                    error = failures.firstOrNull()?.let { first ->
                        if (failed > 1) "$first (und ${failed - 1} weitere)" else first
                    },
                )
            }
            if (isActive) cache.save(profile, list)
        }
    }

    fun deleteSpool(id: String, onDeleted: (() -> Unit)? = null) {
        if (blockIfReadOnly(settings.activeProfile)) return
        val before = _state.value.spools
        val deleted = before.firstOrNull { it.id.equals(id, ignoreCase = true) }
        val profileId = settings.activeProfileId
        _state.update { current ->
            current.copy(
                spools = current.spools.filterNot { it.id.equals(id, ignoreCase = true) },
                pendingUndo = null,
                error = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.delete(id) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            message = "Spule $id gelöscht",
                            pendingUndo = deleted?.let { spool ->
                                PendingUndo(spool = spool, profileId = profileId)
                            },
                        )
                    }
                    cache.save(settings.activeProfile, _state.value.spools)
                    onDeleted?.invoke()
                }
                .onFailure { e ->
                    _state.update { it.copy(spools = before, error = e.friendlyMessage()) }
                }
        }
    }

    /** Löscht mehrere Spulen nach einer Bestätigung im Mehrfachauswahl-Modus. */
    fun deleteSpools(ids: Collection<String>) {
        if (blockIfReadOnly(settings.activeProfile)) return
        val wanted = ids.map { it.uppercase() }.toSet()
        if (wanted.isEmpty()) return
        val before = _state.value.spools
        _state.update { current ->
            current.copy(
                spools = current.spools.filterNot { it.id.uppercase() in wanted },
                pendingUndo = null,
                error = null,
            )
        }
        viewModelScope.launch {
            var failure: Throwable? = null
            wanted.forEach { id ->
                runCatching { repo.delete(id) }
                    .onFailure { if (failure == null) failure = it }
            }
            val error = failure
            if (error == null) {
                val label = if (wanted.size == 1) "Spule" else "Spulen"
                _state.update { it.copy(message = "${wanted.size} $label gelöscht") }
                cache.save(settings.activeProfile, _state.value.spools)
            } else {
                val reloaded = runCatching { repo.list() }.getOrNull()
                _state.update {
                    it.copy(
                        spools = reloaded?.sortedForDisplay() ?: before,
                        error = error.friendlyMessage(),
                    )
                }
                reloaded?.let {
                    cache.save(settings.activeProfile, it.sortedForDisplay())
                }
            }
        }
    }

    /**
     * Legt die zuletzt gelöschte Spule mit derselben ID wieder an. Die Aktion
     * ist nur kurz über die Snackbar erreichbar und gilt für die aktive Tabelle.
     */
    fun undoDelete() {
        val pending = _state.value.pendingUndo ?: return
        if (blockIfReadOnly(settings.activeProfile)) return
        if (pending.profileId != settings.activeProfileId) {
            _state.update {
                it.copy(
                    pendingUndo = null,
                    error = "Die Tabelle wurde gewechselt – Wiederherstellen nicht möglich.",
                )
            }
            return
        }
        _state.update {
            it.copy(
                spools = (it.spools + pending.spool).sortedForDisplay(),
                pendingUndo = null,
                error = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.create(pending.spool.id, pending.spool.toFields()) }
                .onSuccess {
                    _state.update {
                        it.copy(message = "Spule ${pending.spool.id} wiederhergestellt")
                    }
                    cache.save(settings.activeProfile, _state.value.spools)
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            spools = it.spools.filterNot { spool ->
                                spool.id.equals(pending.spool.id, ignoreCase = true)
                            },
                            error = e.friendlyMessage(),
                        )
                    }
                }
        }
    }

    /** Verwirft die Rückgängig-Möglichkeit (z. B. nach Ablauf der Snackbar). */
    fun clearUndo() {
        _state.update { it.copy(pendingUndo = null) }
    }

    /** Speichert die Verbindungsdaten einer Tabelle, ohne sie zu aktivieren. */
    fun updateProfileSettings(id: String, name: String, endpoint: String, secret: String) {
        settings.updateProfile(
            id,
            name = name,
            endpoint = endpoint,
            secret = secret,
        )
        // Neue Verbindungsdaten erneut prüfen lassen.
        checkedBackends.removeAll { it.startsWith("$id|") }
        val isActive = id == settings.activeProfileId
        _state.update {
            it.withSettings().copy(
                testResult = null,
                testProfileId = null,
                backendIssue = it.backendIssue?.takeIf { issue -> issue.profileId != id },
                error = null,
                message = null,
            )
        }
        if (isActive) {
            if (settings.isConfigured) {
                refresh()
            } else {
                _state.update { it.copy(loading = false, initialLoadComplete = true) }
            }
        }
    }

    /** Legt eine neue Tabelle an, ohne die aktive Tabelle zu wechseln. */
    fun addProfile() {
        val existing = settings.profiles
        var number = existing.size + 1
        while (existing.any { it.name.equals("Tabelle $number", ignoreCase = true) }) {
            number++
        }
        settings.addProfile("Tabelle $number", "")
        _state.update {
            it.withSettings().copy(
                error = null,
                testResult = null,
                testProfileId = null,
                message = "Tabelle angelegt – oben die Verbindungsdaten eintragen",
            )
        }
    }

    /** Legt einen Nur-Lese-Link an, ohne die aktive Tabelle zu wechseln. */
    fun addSheetProfile(name: String, sheetUrl: String) {
        if (SheetInventoryRepository.spreadsheetId(sheetUrl) == null) {
            _state.update {
                it.copy(error = "Der Link enthält keine gültige Google-Sheet-ID.")
            }
            return
        }
        settings.addSheetProfile(name, sheetUrl)
        _state.update {
            it.withSettings().copy(
                error = null,
                testResult = null,
                testProfileId = null,
                message = "Nur-Lese-Link hinzugefügt – im Tabellenwechsel auswählbar",
            )
        }
    }

    /** Speichert Name und Link eines Nur-Lese-Eintrags. */
    fun updateSheetProfile(id: String, name: String, sheetUrl: String) {
        if (SheetInventoryRepository.spreadsheetId(sheetUrl) == null) {
            _state.update {
                it.copy(error = "Der Link enthält keine gültige Google-Sheet-ID.")
            }
            return
        }
        settings.updateProfile(id, name = name, sheetUrl = sheetUrl)
        val isActive = id == settings.activeProfileId
        _state.update {
            it.withSettings().copy(
                testResult = null,
                testProfileId = null,
                error = null,
                message = "Nur-Lese-Link gespeichert",
            )
        }
        if (isActive) refresh()
    }

    /** Prüft, ob ein Nur-Lese-Link das Blatt VIEW lesen kann. */
    fun testSheetProfile(profile: TableProfile, sheetUrl: String) {
        viewModelScope.launch {
            _state.update {
                it.withSettings().copy(
                    testing = true,
                    testResult = null,
                    testProfileId = profile.id,
                )
            }
            if (SheetInventoryRepository.spreadsheetId(sheetUrl) == null) {
                _state.update {
                    it.copy(
                        testing = false,
                        testResult = "Fehler bei „${profile.name}“: " +
                            "Der Link enthält keine gültige Google-Sheet-ID.",
                    )
                }
                return@launch
            }
            runCatching { SheetInventoryRepository(sheetUrl).list() }
                .onSuccess { list ->
                    _state.update {
                        it.withSettings().copy(
                            testing = false,
                            testResult = "Tabelle „${profile.name}“: Link OK – " +
                                "${list.size} Spule(n) gefunden.",
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            testing = false,
                            testResult = "Fehler bei „${profile.name}“: ${e.friendlyMessage()}",
                        )
                    }
                }
        }
    }

    fun selectProfile(id: String) {
        if (id == settings.activeProfileId) return
        settings.selectProfile(id)
        val configured = settings.isConfigured
        val cached = cache.load(settings.activeProfile)?.sortedForDisplay()
        _state.update {
            it.withSettings().copy(
                spools = cached.orEmpty(),
                loading = configured,
                // Der Start-Ladebildschirm gehört nur zum App-Start. Beim
                // Wechsel der Tabelle (auch mitten im Anlegen) reicht der
                // Ladezustand der Übersicht.
                initialLoadComplete = it.initialLoadComplete || !configured,
                backendIssue = null,
                error = null,
                message = null,
                pendingUndo = null,
                testResult = null,
                testProfileId = null,
            )
        }
        if (configured) refresh()
    }

    fun deleteProfile(id: String) {
        val wasActive = id == settings.activeProfileId
        settings.deleteProfile(id)
        cache.clear(id)
        checkedBackends.removeAll { it.startsWith("$id|") }
        val configured = settings.isConfigured
        val cached = if (wasActive) {
            cache.load(settings.activeProfile)?.sortedForDisplay()
        } else {
            null
        }
        _state.update {
            it.withSettings().copy(
                spools = if (wasActive) cached.orEmpty() else it.spools,
                loading = wasActive && configured,
                initialLoadComplete = it.initialLoadComplete ||
                    !(wasActive && configured) || cached != null,
                backendIssue = it.backendIssue?.takeIf { issue -> issue.profileId != id },
                error = null,
                pendingUndo = null,
                testResult = null,
                testProfileId = null,
                message = null,
            )
        }
        if (wasActive && configured) refresh()
    }

    /**
     * Testet die Verbindung einer Tabelle mit den eingegebenen Werten.
     * Die Werte werden dabei nicht gespeichert und die aktive Tabelle
     * bleibt unverändert.
     */
    fun testProfile(profile: TableProfile, endpoint: String, secret: String) {
        viewModelScope.launch {
            _state.update {
                it.withSettings().copy(
                    testing = true,
                    testResult = null,
                    testProfileId = profile.id,
                )
            }
            val sameAsActive = profile.id == settings.activeProfileId &&
                endpoint.trim() == settings.endpoint.trim() &&
                secret.trim() == settings.secret.trim()
            val testRepo = if (sameAsActive) {
                repo
            } else {
                RemoteInventoryRepository(settings) { endpoint to secret }
            }
            runCatching { testRepo.list() to testRepo.version() }
                .onSuccess { (list, version) ->
                    val backend = BackendVersionStatus(profile.id, profile.name, version)
                    _state.update {
                        it.withSettings().copy(
                            testing = false,
                            testResult = buildString {
                                append(
                                    "Tabelle „${profile.name}“: Verbindung OK – " +
                                        "${list.size} Spule(n) gefunden.",
                                )
                                if (!version.isNullOrBlank()) {
                                    append(" Backend-Version $version.")
                                    if (backend.outdated) {
                                        append(
                                            " Das Backend ist veraltet – benötigt wird " +
                                                "mindestens ${backend.required}. Bitte " +
                                                "Apps-Script neu bereitstellen.",
                                        )
                                    }
                                } else {
                                    append(
                                        " Backend-Version unbekannt (altes Skript?). " +
                                            "Bitte Apps-Script neu bereitstellen.",
                                    )
                                }
                            },
                        )
                    }
                    // Ein bereits sichtbarer Hinweis verschwindet, sobald die
                    // getestete Tabelle wieder aktuell ist.
                    if (!backend.outdated) {
                        _state.update { current ->
                            if (current.backendIssue?.profileId == profile.id) {
                                current.copy(backendIssue = null)
                            } else {
                                current
                            }
                        }
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            testing = false,
                            testResult = "Fehler bei „${profile.name}“: ${e.friendlyMessage()}",
                        )
                    }
                }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearUpdateNotice() = _state.update { it.copy(updateNotice = null) }
    fun showMessage(text: String) = _state.update {
        it.copy(message = text, pendingUndo = null)
    }
    fun clearTestResult() = _state.update {
        it.copy(testResult = null, testProfileId = null)
    }

    /** Legt in einer leeren Tabelle Titel und Kopfzeile an. */
    fun prepareProfile(profile: TableProfile) {
        if (profile.readOnly) {
            _state.update {
                it.copy(error = "„${profile.name}“ ist nur lesbar – nichts vorzubereiten.")
            }
            return
        }
        if (_state.value.offline) {
            _state.update {
                it.copy(error = "Keine Internetverbindung – Vorbereiten nicht möglich.")
            }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.withSettings().copy(
                    preparing = true,
                    testResult = null,
                    testProfileId = profile.id,
                    error = null,
                )
            }
            runCatching { repoFor(profile).prepare() }
                .onSuccess { result ->
                    val adoptedInfo = if (result.viewAdopted) {
                        " Daten aus der bisherigen Ansicht wurden ins Datenblatt " +
                            "übernommen."
                    } else {
                        ""
                    }
                    val versionInfo = result.version
                        ?.takeIf { it.isNotBlank() }
                        ?.let { version ->
                            val backend = BackendVersionStatus(profile.id, profile.name, version)
                            if (backend.outdated) {
                                " Backend-Version $version – veraltet, benötigt wird " +
                                    "mindestens ${backend.required}. Bitte Apps-Script " +
                                    "neu bereitstellen."
                            } else {
                                " Backend-Version $version."
                            }
                        }
                        .orEmpty()
                    _state.update {
                        it.copy(
                            preparing = false,
                            testResult = when {
                                result.prepared ->
                                    "Tabelle „${result.sheet}“ wurde vorbereitet. " +
                                        "Kopfzeile in Zeile 2, Leseansicht eingerichtet." +
                                        adoptedInfo + versionInfo
                                result.migrated && result.viewCreated ->
                                    "Tabelle „${result.sheet}“ wurde aktualisiert: " +
                                        "fehlende Spalten ergänzt und Leseansicht " +
                                        "eingerichtet." + adoptedInfo + versionInfo
                                result.migrated ->
                                    "Tabelle „${result.sheet}“ wurde aktualisiert: " +
                                        "fehlende Spalten (z. B. Drucker, Slot, " +
                                        "Angelegt am) sind jetzt vorhanden." +
                                        adoptedInfo + versionInfo
                                result.viewCreated ->
                                    "Tabelle „${result.sheet}“ wurde aktualisiert: " +
                                        "Leseansicht eingerichtet." + adoptedInfo +
                                        versionInfo
                                else ->
                                    "Die Tabelle „${result.sheet}“ ist bereits vorbereitet." +
                                        adoptedInfo + versionInfo
                            },
                        )
                    }
                    if (profile.id == settings.activeProfileId && settings.isConfigured) {
                        refresh()
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            preparing = false,
                            testResult = "Fehler: ${e.friendlyMessage()}",
                        )
                    }
                }
        }
    }

    /**
     * Liest die sichtbaren/ausgeblendeten VIEW-Spalten immer frisch aus der
     * Tabelle. Bewusst keine lokale Persistenz: Der Dialog arbeitet bei jedem
     * Öffnen mit dem aktuellen Stand im Backend.
     */
    fun loadViewConfig(profile: TableProfile) {
        if (profile.readOnly || _state.value.offline) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    viewConfigProfileId = profile.id,
                    viewConfigColumns = emptyList(),
                    viewConfigReady = false,
                    viewConfigLoading = true,
                    viewConfigSaving = false,
                    viewConfigSaved = false,
                    viewConfigError = null,
                )
            }
            runCatching { repoFor(profile).viewConfig() }
                .onSuccess { config ->
                    _state.update { current ->
                        if (current.viewConfigProfileId != profile.id) {
                            current
                        } else {
                            current.copy(
                                viewConfigColumns = config.columns,
                                viewConfigReady = config.viewReady,
                                viewConfigLoading = false,
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { current ->
                        if (current.viewConfigProfileId != profile.id) {
                            current
                        } else {
                            current.copy(
                                viewConfigLoading = false,
                                viewConfigError = "Leseansicht konnte nicht " +
                                    "geladen werden: ${e.friendlyMessage()}",
                            )
                        }
                    }
                }
        }
    }

    /** Speichert die versteckten VIEW-Spalten ausschließlich im Backend. */
    fun saveViewConfig(profile: TableProfile, hidden: List<String>) {
        if (profile.readOnly || _state.value.offline) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    viewConfigProfileId = profile.id,
                    viewConfigSaving = true,
                    viewConfigSaved = false,
                    viewConfigError = null,
                )
            }
            runCatching { repoFor(profile).setViewConfig(hidden) }
                .onSuccess { config ->
                    _state.update { current ->
                        if (current.viewConfigProfileId != profile.id) {
                            current
                        } else {
                            current.copy(
                                viewConfigColumns = config.columns,
                                viewConfigReady = config.viewReady,
                                viewConfigSaving = false,
                                viewConfigSaved = true,
                                message = "Leseansicht für „${profile.name}“ gespeichert.",
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { current ->
                        if (current.viewConfigProfileId != profile.id) {
                            current
                        } else {
                            current.copy(
                                viewConfigSaving = false,
                                viewConfigError = "Leseansicht konnte nicht " +
                                    "gespeichert werden: ${e.friendlyMessage()}",
                            )
                        }
                    }
                }
        }
    }

    /** Schließt den VIEW-Dialog und verwirft den geladenen Zwischenstand. */
    fun closeViewConfig() = _state.update {
        it.copy(
            viewConfigProfileId = null,
            viewConfigColumns = emptyList(),
            viewConfigReady = false,
            viewConfigLoading = false,
            viewConfigSaving = false,
            viewConfigSaved = false,
            viewConfigError = null,
        )
    }

    /** Lädt die Spulen einer Tabelle für den CSV-Export. */
    suspend fun loadSpools(profileId: String): List<Spool> {
        val profile = settings.profiles.firstOrNull { it.id == profileId }
            ?: error("Tabelle nicht gefunden.")
        val list = if (profile.id == settings.activeProfileId && _state.value.spools.isNotEmpty()) {
            _state.value.spools
        } else {
            repoFor(profile).list()
        }
        return list.sortedForDisplay()
    }
}

private val idNumber = Regex("""\d+""")

private fun List<Spool>.sortedForDisplay(): List<Spool> =
    sortedWith(
        compareBy<Spool> {
            idNumber.find(it.id)?.value?.toLongOrNull() ?: Long.MAX_VALUE
        }.thenBy { it.id.lowercase() },
    )
