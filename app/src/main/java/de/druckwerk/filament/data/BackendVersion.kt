package de.druckwerk.filament.data

/** Mindestversion des Apps-Script-Backends, die diese App erwartet. */
const val MIN_BACKEND_VERSION = "1.9.1"

/**
 * Ergebnis der Backend-Versionsprüfung für eine schreibbare Tabelle.
 * Eine unbekannte Version gilt als veraltet, weil sehr alte Skripte noch
 * keine Version zurückliefern.
 */
data class BackendVersionStatus(
    val profileId: String,
    val profileName: String,
    val found: String?,
    val required: String = MIN_BACKEND_VERSION,
) {
    val outdated: Boolean
        get() = found.isNullOrBlank() || compareVersions(found, required) < 0

    /** Anzeigetext für die gefundene Version. */
    val foundLabel: String
        get() = found?.takeIf { it.isNotBlank() } ?: "unbekannt"
}

/**
 * Vergleicht zwei Versionsnummern wie "1.9.1" numerisch. Fehlende Teile
 * zählen als 0, ein führendes "v" und Zusätze wie "-beta" werden ignoriert.
 * Rückgabe: negativ, wenn [a] älter als [b] ist; 0 bei Gleichstand; positiv,
 * wenn [a] neuer ist.
 */
fun compareVersions(a: String, b: String): Int {
    val left = versionParts(a)
    val right = versionParts(b)
    val size = maxOf(left.size, right.size)
    for (index in 0 until size) {
        val diff = (left.getOrNull(index) ?: 0) - (right.getOrNull(index) ?: 0)
        if (diff != 0) return diff
    }
    return 0
}
