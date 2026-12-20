package de.druckwerk.filament.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Lokaler Zwischenspeicher des zuletzt erfolgreich geladenen Bestands je
 * Tabelle. Beim nächsten App-Start erscheint der Bestand sofort, während im
 * Hintergrund frisch vom Backend geladen wird. Gespeichert werden nur die
 * Spulendaten, keine Zugangsdaten.
 */
@Serializable
private data class CachedInventory(
    val endpoint: String = "",
    val sheetUrl: String = "",
    val spools: List<Spool> = emptyList(),
)

class InventoryCache(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("druckwerk_cache", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Bestand für die Tabelle, sofern ein Zwischenstand zu genau dieser
     * Verbindung (Endpoint bzw. Sheet-Link) vorliegt. Eine leere Liste ist ein
     * gültiger Zwischenstand; null bedeutet, dass nichts gespeichert ist.
     */
    fun load(profile: TableProfile?): List<Spool>? {
        if (profile == null) return null
        val raw = prefs.getString(key(profile.id), null) ?: return null
        val cached = runCatching { json.decodeFromString<CachedInventory>(raw) }.getOrNull()
            ?: return null
        if (cached.endpoint != profile.endpoint || cached.sheetUrl != profile.sheetUrl) {
            return null
        }
        return cached.spools
    }

    /** Speichert den aktuellen Bestand für die Tabelle. */
    fun save(profile: TableProfile?, spools: List<Spool>) {
        if (profile == null) return
        val cached = CachedInventory(
            endpoint = profile.endpoint,
            sheetUrl = profile.sheetUrl,
            spools = spools,
        )
        prefs.edit().putString(key(profile.id), json.encodeToString(cached)).apply()
    }

    /** Entfernt den Zwischenstand einer Tabelle. */
    fun clear(profileId: String) {
        prefs.edit().remove(key(profileId)).apply()
    }

    /** Entfernt alle Zwischenstände, z. B. nach dem Einlesen einer Sicherung. */
    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun key(profileId: String): String = "inventory_$profileId"
}
