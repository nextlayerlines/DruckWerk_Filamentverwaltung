package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import java.util.Locale

/** Anzeigename für Spulen ohne eingetragenes Material. */
const val NO_MATERIAL_LABEL = "Ohne Material"

/** True, wenn eine Spule zum gewählten Materialfilter gehört. */
internal fun Spool.matchesMaterialFilter(filter: String?): Boolean = when {
    filter == null -> true
    filter == NO_MATERIAL_LABEL -> material.isBlank()
    else -> material.equals(filter, ignoreCase = true)
}

/** Kennzahlen einer Materialgruppe für die Statistik-Karte. */
data class MaterialStat(
    val material: String,
    val count: Int,
    val remaining: Int,
)

/** Zusammengefasster Bestand für die Statistik-Karte in der Übersicht. */
data class InventoryStats(
    val totalSpools: Int,
    val totalRemaining: Int,
    val lowStock: Int,
    val refill: Int,
    val materials: List<MaterialStat>,
)

/**
 * Berechnet die Kennzahlen über den gesamten Bestand. Die Materialgruppen
 * sind nach Restgewicht sortiert (größte zuerst), damit die Balken eine
 * sinnvolle Reihenfolge haben.
 */
fun inventoryStats(spools: List<Spool>, lowThreshold: Double): InventoryStats {
    val materials = spools
        .groupBy { it.material.trim().ifBlank { NO_MATERIAL_LABEL } }
        .map { (material, group) ->
            MaterialStat(
                material = material,
                count = group.size,
                remaining = group.sumOf { it.remaining ?: 0 },
            )
        }
        .sortedWith(
            compareByDescending<MaterialStat> { it.remaining }
                .thenBy { it.material.lowercase() },
        )
    return InventoryStats(
        totalSpools = spools.size,
        totalRemaining = spools.sumOf { it.remaining ?: 0 },
        lowStock = spools.count { it.isLowStock(lowThreshold) },
        refill = spools.count { it.spoolWeight == 0 },
        materials = materials,
    )
}

/** Kompakte Gewichtsangabe für die Statistik, z. B. „13,5 kg“ oder „850 g“. */
fun formatGramsShort(value: Int): String =
    if (value >= 1000) {
        String.format(Locale.GERMAN, "%.1f kg", value / 1000.0)
    } else {
        "$value g"
    }
