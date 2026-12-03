package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/**
 * Schlüssel für gleiche Spulen: Material, Hersteller, Farbe und HEX-Wert –
 * verglichen ohne Groß-/Kleinschreibung und ohne Leerzeichen am Rand. Leere
 * Angaben zählen mit, damit zwei Spulen ohne Hersteller zusammenpassen; sind
 * alle Textfelder leer, gibt es bewusst keinen Schlüssel.
 */
internal fun Spool.sameSpoolKey(): String? {
    val materialKey = material.trim().lowercase()
    val manufacturerKey = manufacturer.trim().lowercase()
    val colorKey = color.trim().lowercase()
    if (materialKey.isEmpty() && manufacturerKey.isEmpty() && colorKey.isEmpty()) return null
    return "$materialKey|$manufacturerKey|$colorKey|${normalizedColorValue(colorHex)}"
}

private val COLOR_VALUE_SEPARATORS = Regex("[\\s,;/|]+")

/**
 * Normalisiert einen HEX-Wert für den Vergleich: Marmor-Präfix und
 * Akzentstärke bleiben erhalten, die Farben werden ohne Leerzeichen und in
 * Großbuchstaben verglichen. `#F00` und `#FF0000` gelten als gleich.
 */
private fun normalizedColorValue(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val marble = trimmed.startsWith("marmor:", ignoreCase = true)
    val body = if (marble) trimmed.substring("marmor:".length) else trimmed
    val colorText = if (marble) body.substringBefore('@') else body
    val intensity = if (marble) {
        body.substringAfter('@', "").trim().removeSuffix("%").trim()
    } else {
        ""
    }
    val colors = colorText
        .split(COLOR_VALUE_SEPARATORS)
        .filter { it.isNotBlank() }
        .map { token ->
            val clean = token.trim().removePrefix("#").uppercase()
            if (clean.length == 3) clean.map { "$it$it" }.joinToString("") else clean
        }
        .joinToString(",")
    return if (marble) "marmor:$colors@$intensity" else colors
}

/**
 * Alle anderen Spulen mit gleichem Material, Hersteller, gleicher Farbe und
 * gleichem HEX-Wert, die vollste zuerst. Die aktuelle Spule selbst ist nicht
 * enthalten.
 */
internal fun sameSpools(spool: Spool, all: List<Spool>): List<Spool> {
    val key = spool.sameSpoolKey() ?: return emptyList()
    return all
        .filter { !it.id.equals(spool.id, ignoreCase = true) && it.sameSpoolKey() == key }
        .sortedWith(
            compareByDescending<Spool> { it.remaining ?: -1 }.thenBy { it.id },
        )
}
