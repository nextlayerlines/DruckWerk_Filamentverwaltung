package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.SpoolSort

/**
 * Sortiert die Spulen für die Listenansicht. [SpoolSort.ID] behält die
 * Reihenfolge aus dem Bestand (nach Spool-ID) bei.
 */
internal fun sortForList(spools: List<Spool>, sort: SpoolSort): List<Spool> = when (sort) {
    SpoolSort.ID -> spools
    SpoolSort.REMAINING -> spools.sortedWith(
        compareBy<Spool> { it.remaining ?: Int.MAX_VALUE }
            .thenBy { it.id.lowercase() },
    )
    SpoolSort.NAME -> spools.sortedWith(
        compareBy<Spool> { it.displayName.lowercase() }
            .thenBy { it.id.lowercase() },
    )
}
