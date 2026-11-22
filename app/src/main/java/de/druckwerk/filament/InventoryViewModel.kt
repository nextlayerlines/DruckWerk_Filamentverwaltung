package de.druckwerk.filament

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.druckwerk.filament.data.CsvSpool
import de.druckwerk.filament.data.InventoryRepository
import de.druckwerk.filament.data.RemoteInventoryRepository
import de.druckwerk.filament.data.SettingsStore
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.friendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val spools: List<Spool> = emptyList(),
    val loading: Boolean = false,
    val initialLoadComplete: Boolean = false,
    val creating: Boolean = false,
    val importing: Boolean = false,
    val importTotal: Int = 0,
    val importDone: Int = 0,
    val configured: Boolean = false,
    val testing: Boolean = false,
    val preparing: Boolean = false,
    val testResult: String? = null,
    val error: String? = null,
    val message: String? = null,
)

class InventoryViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = SettingsStore(app)
    private val repo: InventoryRepository = RemoteInventoryRepository(settings)

    private val _state = MutableStateFlow(
        UiState(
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

    fun currentEndpoint(): String = settings.endpoint

    fun currentSecret(): String = settings.secret

    fun refresh() {
        if (!settings.isConfigured) {
            _state.update {
                it.copy(configured = false, loading = false, initialLoadComplete = true)
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repo.list() }
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            spools = list.sortedForDisplay(),
                            loading = false,
                            initialLoadComplete = true,
                            configured = true,
                        )
                    }
                }
                .onFailure { e ->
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
        val before = _state.value.spools
        _state.update { current ->
            current.copy(
                spools = current.spools.map { spool ->
                    if (spool.id.equals(id, ignoreCase = true)) spool.withFields(fields) else spool
                },
                error = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.update(id, fields) }
                .onSuccess {
                    _state.update { it.copy(message = "Änderungen gespeichert") }
                    onSaved?.invoke()
                }
                .onFailure { e ->
                    _state.update { it.copy(spools = before, error = e.friendlyMessage()) }
                }
        }
    }

    fun createSpool(id: String, fields: Map<String, String>, onCreated: (String) -> Unit) {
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
                            message = "Spule $newId angelegt",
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

    fun importSpools(rows: List<CsvSpool>) {
        if (rows.isEmpty()) return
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
                runCatching { repo.create(row.id, row.fields) }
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
            val list = runCatching { repo.list() }.getOrDefault(_state.value.spools)
            val failed = rows.size - imported
            _state.update {
                it.copy(
                    spools = list.sortedForDisplay(),
                    importing = false,
                    loading = false,
                    initialLoadComplete = true,
                    message = if (failed == 0) {
                        "$imported Spule(n) importiert"
                    } else {
                        "$imported von ${rows.size} Spulen importiert, $failed fehlgeschlagen"
                    },
                    error = failures.firstOrNull()?.let { first ->
                        if (failed > 1) "$first (und ${failed - 1} weitere)" else first
                    },
                )
            }
        }
    }

    fun deleteSpool(id: String, onDeleted: () -> Unit) {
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
                    onDeleted()
                }
                .onFailure { e ->
                    _state.update { it.copy(spools = before, error = e.friendlyMessage()) }
                }
        }
    }

    fun saveSettings(endpoint: String, secret: String) {
        settings.endpoint = endpoint
        settings.secret = secret
        _state.update {
            it.copy(
                configured = settings.isConfigured,
                testResult = null,
                error = null,
            )
        }
        if (settings.isConfigured) refresh()
    }

    fun testConnection(endpoint: String, secret: String) {
        settings.endpoint = endpoint
        settings.secret = secret
        viewModelScope.launch {
            _state.update {
                it.copy(
                    testing = true,
                    testResult = null,
                    configured = settings.isConfigured,
                )
            }
            runCatching { repo.list() to repo.version() }
                .onSuccess { (list, version) ->
                    _state.update {
                        it.copy(
                            testing = false,
                            spools = list.sortedForDisplay(),
                            initialLoadComplete = true,
                            configured = true,
                            testResult = buildString {
                                append(
                                    "Verbindung OK – ${list.size} Spule(n) in der " +
                                        "Tabelle gefunden.",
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
                            testResult = "Fehler: ${e.friendlyMessage()}",
                        )
                    }
                }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }
    fun showMessage(text: String) = _state.update { it.copy(message = text) }
    fun clearTestResult() = _state.update { it.copy(testResult = null) }

    /** Legt in einer leeren Tabelle Titel und Kopfzeile an. */
    fun prepareTable(endpoint: String, secret: String) {
        settings.endpoint = endpoint
        settings.secret = secret
        viewModelScope.launch {
            _state.update {
                it.copy(
                    preparing = true,
                    testResult = null,
                    error = null,
                    configured = settings.isConfigured,
                )
            }
            runCatching { repo.prepare() }
                .onSuccess { result ->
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
                                        "Die Kopfzeile steht in Zeile 2." + versionInfo
                                result.migrated ->
                                    "Tabelle „${result.sheet}“ wurde aktualisiert: " +
                                        "eindeutige Temperaturspalten und Spalten für " +
                                        "hohe Geschwindigkeit sind jetzt vorhanden." +
                                        versionInfo
                                else ->
                                    "Die Tabelle „${result.sheet}“ ist bereits vorbereitet." +
                                        versionInfo
                            },
                        )
                    }
                    if (settings.isConfigured) refresh()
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
}

private val idNumber = Regex("""\d+""")

private fun List<Spool>.sortedForDisplay(): List<Spool> =
    sortedWith(
        compareBy<Spool> {
            idNumber.find(it.id)?.value?.toLongOrNull() ?: Long.MAX_VALUE
        }.thenBy { it.id.lowercase() },
    )
