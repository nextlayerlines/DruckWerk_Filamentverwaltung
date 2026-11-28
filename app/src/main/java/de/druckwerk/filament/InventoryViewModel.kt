package de.druckwerk.filament

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.druckwerk.filament.data.AppBackup
import de.druckwerk.filament.data.CsvSpool
import de.druckwerk.filament.data.InventoryRepository
import de.druckwerk.filament.data.RemoteInventoryRepository
import de.druckwerk.filament.data.SettingsStore
import de.druckwerk.filament.data.SheetInventoryRepository
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.SpoolSort
import de.druckwerk.filament.data.StartView
import de.druckwerk.filament.data.TableProfile
import de.druckwerk.filament.data.friendlyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    /** Gleiche Spulen in schreibbaren Tabellen zusammenfassen. */
    val groupSameSpoolsWrite: Boolean = true,
    /** Gleiche Spulen in Nur-Lese-Tabellen zusammenfassen. */
    val groupSameSpoolsReadOnly: Boolean = true,
    val spoolSort: SpoolSort = SpoolSort.ID,
    /** Erledigte Einkaufslisten-Einträge der aktiven Tabelle. */
    val shoppingDone: Set<String> = emptySet(),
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
    val testResult: String? = null,
    /** Tabelle, zu der Test-/Vorbereiten-Ergebnis gehört. */
    val testProfileId: String? = null,
    val error: String? = null,
    val message: String? = null,
) {
    val activeProfile: TableProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    /** Wahr, wenn die aktive Tabelle ein Nur-Lese-Link ist. */
    val readOnly: Boolean
        get() = activeProfile?.readOnly == true
}

class InventoryViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = SettingsStore(app)
    private val remoteRepo: InventoryRepository = RemoteInventoryRepository(settings)
    private var refreshJob: Job? = null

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
        if (profile?.readOnly == true) {
            _state.update {
                it.copy(
                    error = "„${profile.name}“ ist nur lesbar – Änderungen sind nicht möglich.",
                )
            }
            return true
        }
        return false
    }

    private val _state = MutableStateFlow(
        UiState(
            profiles = settings.profiles,
            activeProfileId = settings.activeProfileId,
            startView = settings.startView,
            cardResetColumns = settings.cardResetColumns,
            lowStockPercent = settings.lowStockPercent,
            showStats = settings.showStats,
            detailSwipe = settings.detailSwipe,
            showShoppingList = settings.showShoppingList,
            groupSameSpoolsWrite = settings.groupSameSpoolsWrite,
            groupSameSpoolsReadOnly = settings.groupSameSpoolsReadOnly,
            spoolSort = settings.spoolSort,
            shoppingDone = settings.shoppingDone(settings.activeProfileId),
            configured = settings.isConfigured,
            loading = settings.isConfigured,
            initialLoadComplete = !settings.isConfigured,
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        if (settings.isConfigured) refresh()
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
        groupSameSpoolsWrite = settings.groupSameSpoolsWrite,
        groupSameSpoolsReadOnly = settings.groupSameSpoolsReadOnly,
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
        val configured = settings.isConfigured
        _state.update {
            it.withSettings().copy(
                spools = emptyList(),
                loading = configured,
                initialLoadComplete = it.initialLoadComplete || !configured,
                error = null,
                message = null,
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
                )
            }
            return
        }
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repo.list() }
                .onSuccess { list ->
                    _state.update {
                        it.withSettings().copy(
                            spools = list.sortedForDisplay(),
                            loading = false,
                            initialLoadComplete = true,
                            configured = true,
                        )
                    }
                }
                .onFailure { e ->
                    if (e is CancellationException) return@onFailure
                    _state.update {
                        it.copy(
                            loading = false,
                            initialLoadComplete = true,
                            error = e.friendlyMessage(),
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
                    onSaved?.invoke()
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(saving = false, spools = before, error = e.friendlyMessage())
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
                    _state.update {
                        it.copy(
                            spools = list.sortedForDisplay(),
                            loading = false,
                            creating = false,
                        )
                    }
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
            }
            val failed = rows.size - imported
            _state.update {
                it.copy(
                    spools = if (isActive) list.sortedForDisplay() else it.spools,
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
        }
    }

    fun deleteSpool(id: String, onDeleted: (() -> Unit)? = null) {
        if (blockIfReadOnly(settings.activeProfile)) return
        val before = _state.value.spools
        _state.update { current ->
            current.copy(
                spools = current.spools.filterNot { it.id.equals(id, ignoreCase = true) },
                error = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.delete(id) }
                .onSuccess {
                    _state.update { it.copy(message = "Spule $id gelöscht") }
                    onDeleted?.invoke()
                }
                .onFailure { e ->
                    _state.update { it.copy(spools = before, error = e.friendlyMessage()) }
                }
        }
    }

    /** Speichert die Verbindungsdaten einer Tabelle, ohne sie zu aktivieren. */
    fun updateProfileSettings(id: String, name: String, endpoint: String, secret: String) {
        settings.updateProfile(
            id,
            name = name,
            endpoint = endpoint,
            secret = secret,
        )
        val isActive = id == settings.activeProfileId
        _state.update {
            it.withSettings().copy(
                testResult = null,
                testProfileId = null,
                error = null,
                message = "Tabelle gespeichert",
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
        _state.update {
            it.withSettings().copy(
                spools = emptyList(),
                loading = configured,
                // Der Start-Ladebildschirm gehört nur zum App-Start. Beim
                // Wechsel der Tabelle (auch mitten im Anlegen) reicht der
                // Ladezustand der Übersicht.
                initialLoadComplete = it.initialLoadComplete || !configured,
                error = null,
                message = null,
                testResult = null,
                testProfileId = null,
            )
        }
        if (configured) refresh()
    }

    fun deleteProfile(id: String) {
        val wasActive = id == settings.activeProfileId
        settings.deleteProfile(id)
        val configured = settings.isConfigured
        _state.update {
            it.withSettings().copy(
                spools = if (wasActive) emptyList() else it.spools,
                loading = wasActive && configured,
                initialLoadComplete = !(wasActive && configured),
                error = null,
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
                                } else {
                                    append(" Backend-Version unbekannt (altes Skript?).")
                                }
                            },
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

    fun clearError() = _state.update { it.copy(error = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }
    fun showMessage(text: String) = _state.update { it.copy(message = text) }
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
                        ?.let { " Backend-Version $it." }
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
                                        "fehlende Spalten (Temperatur, Rest (m), " +
                                        "Füllgewicht) sind jetzt vorhanden." +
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
