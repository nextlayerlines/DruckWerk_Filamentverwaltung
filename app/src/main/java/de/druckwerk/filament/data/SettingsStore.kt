package de.druckwerk.filament.data

import android.content.Context
import de.druckwerk.filament.BuildConfig

/**
 * Endpoint + Secret. Reihenfolge:
 * 1. In der App gespeicherter Wert (Einstellungen)
 * 2. BuildConfig aus local.properties
 *
 * Das Secret liegt damit nicht im Git, aber natürlich weiterhin auf dem Gerät.
 */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("druckwerk_settings", Context.MODE_PRIVATE)

    var endpoint: String
        get() = prefs.getString(KEY_ENDPOINT, null) ?: BuildConfig.ENDPOINT
        set(value) {
            prefs.edit().putString(KEY_ENDPOINT, value.trim()).apply()
        }

    var secret: String
        get() = prefs.getString(KEY_SECRET, null) ?: BuildConfig.SECRET
        set(value) {
            prefs.edit().putString(KEY_SECRET, value.trim()).apply()
        }

    var themeMode: ThemeMode
        get() = ThemeMode.fromStorage(prefs.getString(KEY_THEME, null))
        set(value) {
            prefs.edit().putString(KEY_THEME, value.storageValue).apply()
        }

    val isConfigured: Boolean
        get() = endpoint.trim().startsWith("http") && secret.isNotBlank()

    fun clearOverrides() {
        prefs.edit().remove(KEY_ENDPOINT).remove(KEY_SECRET).apply()
    }

    private companion object {
        const val KEY_ENDPOINT = "endpoint"
        const val KEY_SECRET = "secret"
        const val KEY_THEME = "theme"
    }
}
