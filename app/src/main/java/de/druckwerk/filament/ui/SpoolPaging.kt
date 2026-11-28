package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool

/** Nachbarspulen in der Anzeigereihenfolge (die Liste ist bereits sortiert). */
internal data class SpoolPaging(
    val previous: Spool?,
    val next: Spool?,
    val position: Int,
    val total: Int,
)

internal fun pagingFor(spools: List<Spool>, id: String): SpoolPaging {
    val index = spools.indexOfFirst { it.id.equals(id, ignoreCase = true) }
    if (index < 0) {
        return SpoolPaging(previous = null, next = null, position = 0, total = spools.size)
    }
    return SpoolPaging(
        previous = spools.getOrNull(index - 1),
        next = spools.getOrNull(index + 1),
        position = index + 1,
        total = spools.size,
    )
}

/**
 * Spulen derselben Materialgruppe in der Anzeigereihenfolge. Leere Materialien
 * bilden – wie in der Übersicht – die Gruppe „Ohne Material“.
 */
internal fun materialGroupSpools(spools: List<Spool>, id: String): List<Spool> {
    val spool = spools.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: return emptyList()
    val material = spool.material.trim()
    return if (material.isBlank()) {
        spools.filter { it.material.isBlank() }
    } else {
        spools.filter { it.material.trim().equals(material, ignoreCase = true) }
    }
}
