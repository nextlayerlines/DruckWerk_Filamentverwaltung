package de.druckwerk.filament.data

/**
 * Merkliste als geordnete Liste von Spool-IDs. Ein Eintrag wird hinten
 * angehängt, damit die Reihenfolge des Hinzufügens erhalten bleibt. Ein
 * erneutes Umschalten entfernt ihn wieder. Leere IDs werden ignoriert.
 */
fun toggleWatchlistEntry(current: List<String>, spoolId: String): List<String> {
    val id = spoolId.trim()
    if (id.isEmpty()) return current
    val index = current.indexOfFirst { it.trim().equals(id, ignoreCase = true) }
    return if (index >= 0) {
        current.filterIndexed { i, _ -> i != index }
    } else {
        current + id
    }
}
