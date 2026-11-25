package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/** Eindeutige, alphabetisch sortierte Werte eines Feldes aus dem Bestand. */
internal fun knownValues(spools: List<Spool>, selector: (Spool) -> String): List<String> =
    spools.map { selector(it).trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sorted()
