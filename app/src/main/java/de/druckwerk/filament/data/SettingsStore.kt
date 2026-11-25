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

    val isConfigured: Boolean
        get() = activeProfile?.ready == true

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
        const val KEY_START_VIEW = "start_view"
        const val KEY_CARD_RESET_COLUMNS = "card_reset_columns"
        const val KEY_PROFILES = "table_profiles"
        const val KEY_ACTIVE_PROFILE = "active_table_profile"
        const val MIN_CARD_RESET_COLUMNS = 2
        const val MAX_CARD_RESET_COLUMNS = 8
        const val DEFAULT_CARD_RESET_COLUMNS = 5
    }
}
