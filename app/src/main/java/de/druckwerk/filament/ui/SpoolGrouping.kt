package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.SpoolSort

/**
 * Mehrere gleiche Spulen (Material, Hersteller, Farbe, HEX-Wert) als eine
 * Zeile bzw. Karte. Bei deaktivierter Gruppierung enthält jede Gruppe genau
 * eine Spule.
 */
data class SpoolGroup(val spools: List<Spool>) {
    init {
        require(spools.isNotEmpty()) { "Eine Spulengruppe braucht mindestens eine Spule." }
    }

    /** Erste Spule der Gruppe – liefert Name, Farbe und ID für die Anzeige. */
    val lead: Spool get() = spools.first()

    val count: Int get() = spools.size

    /** Summe der bekannten Restgewichte; null, wenn keines bekannt ist. */
    val remaining: Int?
        get() {
            val values = spools.mapNotNull { it.remaining }
            return if (values.isEmpty()) null else values.sum()
        }

    /** Summe der Füllgewichte als Bezug für den Füllstandsbalken. */
    val fillReference: Int
        get() = spools.sumOf { spool ->
            spool.fillWeight?.takeIf { it > 0 } ?: ASSUMED_FILL_WEIGHT
        }

    /** Zweite Zeile der Listenkarte: Anzahl bzw. ID und Hersteller. */
    val metaLabel: String
        get() = buildList {
            if (count > 1) add("$count Spulen") else if (lead.id.isNotBlank()) add(lead.id)
            if (lead.manufacturer.isNotBlank()) add(lead.manufacturer)
        }.joinToString(" · ")

    /** Gemeinsamer Lagerort oder Hinweis, wenn die Spulen woanders liegen. */
    val locationLabel: String
        get() {
            if (count == 1) return lead.locationLine()
            val lines = spools.map { it.locationLine() }.distinct()
            return if (lines.size == 1) lines.first() else "Mehrere Lagerorte"
        }

    /** Gemeinsame Druckerzuordnung; leer, wenn keine Spule eingelegt ist. */
    val printerLabel: String
        get() {
            val lines = spools.map { it.printerLine() }
                .filter { it.isNotBlank() }
                .distinct()
            return when {
                lines.isEmpty() -> ""
                lines.size == 1 -> lines.first()
                else -> "Mehrere Drucker"
            }
        }

    /** True, wenn mindestens eine Spule der Gruppe einem Drucker zugeordnet ist. */
    val hasPrinter: Boolean
        get() = spools.any { it.printer.isNotBlank() || it.printerSlot.isNotBlank() }

    /** True, wenn mindestens eine Spule der Gruppe gesperrt ist. */
    val hasLocked: Boolean
        get() = spools.any { it.locked }

    /** Sperrstatus der Gruppe: ganz, teilweise oder nicht gesperrt. */
    val lockedLabel: String
        get() = when {
            spools.all { it.locked } -> "Gesperrt"
            hasLocked -> "Teilweise gesperrt"
            else -> ""
        }

    /** Beschreibung für die Sprachausgabe der Farbkarte. */
    val contentDescription: String
        get() = listOfNotNull(
            lead.material.takeIf { it.isNotBlank() },
            lead.color.takeIf { it.isNotBlank() },
            if (count > 1) "$count Spulen" else lead.id.takeIf { it.isNotBlank() },
            remaining?.let { "$it g Rest" },
            printerLabel.takeIf { it.isNotBlank() }?.let { "Drucker $it" },
            lockedLabel.takeIf { it.isNotBlank() },
        ).joinToString(", ")
}

/**
 * Fasst gleiche Spulen zusammen. Spulen ohne Material, Hersteller, Farbe und
 * HEX-Wert haben keinen Schlüssel und bleiben einzeln, damit nicht beliebige
 * leere Einträge zusammengeworfen werden.
 */
internal fun groupIdenticalSpools(spools: List<Spool>): List<SpoolGroup> {
    val groups = LinkedHashMap<String, MutableList<Spool>>()
    spools.forEachIndexed { index, spool ->
        val key = spool.sameSpoolKey() ?: "index:$index"
        groups.getOrPut(key) { mutableListOf() }.add(spool)
    }
    return groups.values.map(::SpoolGroup)
}

/** Sortiert Gruppen nach der gewählten Listen-Sortierung. */
internal fun sortGroupsForList(groups: List<SpoolGroup>, sort: SpoolSort): List<SpoolGroup> =
    when (sort) {
        SpoolSort.ID -> groups
        SpoolSort.REMAINING -> groups.sortedWith(
            compareBy<SpoolGroup> { it.remaining ?: Int.MAX_VALUE }
                .thenBy { it.lead.id.lowercase() },
        )
        SpoolSort.NAME -> groups.sortedWith(
            compareBy<SpoolGroup> { it.lead.displayName.lowercase() }
                .thenBy { it.lead.id.lowercase() },
        )
    }
