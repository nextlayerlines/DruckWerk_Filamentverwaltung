package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/** Eindeutige, alphabetisch sortierte Werte eines Feldes aus dem Bestand. */
internal fun knownValues(spools: List<Spool>, selector: (Spool) -> String): List<String> =
    spools.map { selector(it).trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sorted()

/** Übliche Filament-Hersteller als Startvorschläge, auch bei leerem Bestand. */
internal val commonManufacturers = listOf(
    "3DJake",
    "Anycubic",
    "Bambu Lab",
    "Creality",
    "Das Filament",
    "Elegoo",
    "Eryone",
    "eSun",
    "Extrudr",
    "GEEETECH",
    "JAYO",
    "Overture",
    "Polymaker",
    "Prusament",
    "Sunlu",
)

/**
 * Herstellervorschläge: zuerst die Schreibweisen aus dem Bestand, ergänzt um
 * übliche Marken. Doppelte (unabhängig von Groß-/Kleinschreibung) entfallen,
 * der Bestand gewinnt dabei.
 */
internal fun manufacturerSuggestions(spools: List<Spool>): List<String> =
    (knownValues(spools) { it.manufacturer } + commonManufacturers)
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }
