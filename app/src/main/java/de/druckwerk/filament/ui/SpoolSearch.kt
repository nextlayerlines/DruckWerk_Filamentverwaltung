package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/** Suchbegriffe, die gezielt Refill-Spulen (ohne Spule) zeigen. */
private val refillSearchTerms = setOf("refill", "ohne")

/** True, wenn die Eingabe als Refill-Suche gilt (Groß-/Kleinschreibung egal). */
internal fun isRefillSearch(query: String): Boolean =
    query.trim().lowercase() in refillSearchTerms

/**
 * Prüft, ob eine Spule zur Sucheingabe passt. Neben den Textfeldern zählt
 * „refill“ bzw. „ohne“ als Filter für Spulen ohne Spule (Leerspule 0 g).
 */
internal fun Spool.matchesQuery(query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true
    if (isRefillSearch(trimmed) && spoolWeight == 0) return true
    return listOf(
        id,
        material,
        manufacturer,
        color,
        colorSearchText(color),
        articleNumber,
        location,
        shelf,
        compartment,
        note,
    ).any { it.contains(trimmed, ignoreCase = true) }
}
