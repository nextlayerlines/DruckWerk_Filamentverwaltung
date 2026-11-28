package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/**
 * Schlüssel für gleiche Spulen: Material, Hersteller und Farbe – verglichen
 * ohne Groß-/Kleinschreibung und ohne Leerzeichen am Rand. Leere Angaben
 * zählen mit, damit zwei Spulen ohne Hersteller zusammenpassen; sind alle
 * drei Felder leer, gibt es bewusst keinen Schlüssel.
 */
internal fun Spool.sameSpoolKey(): String? {
    val materialKey = material.trim().lowercase()
    val manufacturerKey = manufacturer.trim().lowercase()
    val colorKey = color.trim().lowercase()
    if (materialKey.isEmpty() && manufacturerKey.isEmpty() && colorKey.isEmpty()) return null
    return "$materialKey|$manufacturerKey|$colorKey"
}

/**
 * Alle anderen Spulen mit gleichem Material, Hersteller und gleicher Farbe,
 * die vollste zuerst. Die aktuelle Spule selbst ist nicht enthalten.
 */
internal fun sameSpools(spool: Spool, all: List<Spool>): List<Spool> {
    val key = spool.sameSpoolKey() ?: return emptyList()
    return all
        .filter { !it.id.equals(spool.id, ignoreCase = true) && it.sameSpoolKey() == key }
        .sortedWith(
            compareByDescending<Spool> { it.remaining ?: -1 }.thenBy { it.id },
        )
}
