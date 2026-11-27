package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/** Suchbegriffe, die gezielt Refill-Spulen (ohne Spule) zeigen. */
private val refillSearchTerms = setOf("refill", "ohne")

/** True, wenn die Eingabe als Refill-Suche gilt (Groß-/Kleinschreibung egal). */
internal fun isRefillSearch(query: String): Boolean =
    query.trim().lowercase() in refillSearchTerms

/**
 * Prüft, ob eine Spule zur Sucheingabe passt. Mehrere Begriffe werden mit
 * UND verknüpft: „pla schwarz“ findet nur PLA-Spulen in Schwarz. „refill“
 * bzw. „ohne“ zählt als Begriff für Spulen ohne Spule (Leerspule 0 g) und
 * lässt sich mit Material oder Farbe kombinieren.
 */
internal fun Spool.matchesQuery(query: String): Boolean {
    val terms = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (terms.isEmpty()) return true
    val fields = listOf(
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
    )
    return terms.all { term ->
        if (isRefillSearch(term)) {
            spoolWeight == 0
        } else {
            fields.any { it.contains(term, ignoreCase = true) }
        }
    }
}
