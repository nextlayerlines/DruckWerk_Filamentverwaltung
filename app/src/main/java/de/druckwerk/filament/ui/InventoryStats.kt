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

/**
 * True, wenn die Spule zu einem der gewählten Materialfilter gehört.
 * Eine leere Auswahl bedeutet: kein Materialfilter, also alle Spulen.
 */
internal fun Spool.matchesMaterialFilters(filters: Collection<String>): Boolean =
    filters.isEmpty() || filters.any { matchesMaterialFilter(it) }

/** Kaufpreis der Spule als Zahl; null bei leerem oder unlesbarem Preis. */
fun Spool.purchaseValue(): Double? = priceValue(price)

/**
 * Anteiliger Restwert der Spule. Bezug ist das Füllgewicht; fehlt es, wird
 * wie beim Füllstandsbalken von 1000 g ausgegangen.
 */
fun Spool.remainingValue(): Double? {
    val purchase = purchaseValue() ?: return null
    val remaining = remaining ?: return null
    val reference = fillWeight?.takeIf { it > 0 } ?: ASSUMED_FILL_WEIGHT
    return purchase * (remaining.toDouble() / reference).coerceIn(0.0, 1.0)
}

/** Kennzahlen einer Materialgruppe für die Statistik-Karte. */
data class MaterialStat(
    val material: String,
    val count: Int,
    val remaining: Int,
    /** Anteiliger Restwert der Materialgruppe. */
    val remainingValue: Double,
)

/** Zusammengefasster Bestand für die Statistik-Karte in der Übersicht. */
data class InventoryStats(
    val totalSpools: Int,
    val totalRemaining: Int,
    val lowStock: Int,
    val refill: Int,
    /** Summe der eingetragenen Kaufpreise. */
    val totalValue: Double,
    /** Summe der anteiligen Restwerte. */
    val remainingValue: Double,
    /** Anzahl der Spulen mit Preisangabe. */
    val pricedSpools: Int,
    /** Durchschnittspreis pro Kilogramm aus Preis und Füllgewicht. */
    val pricePerKg: Double?,
    /** Spulen, die aktuell einem Drucker zugeordnet sind. */
    val inPrinter: Int,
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
                remainingValue = group.sumOf { it.remainingValue() ?: 0.0 },
            )
        }
        .sortedWith(
            compareByDescending<MaterialStat> { it.remaining }
                .thenBy { it.material.lowercase() },
        )

    val priced = spools.mapNotNull { spool ->
        val value = spool.purchaseValue() ?: return@mapNotNull null
        val fill = spool.fillWeight?.takeIf { it > 0 } ?: ASSUMED_FILL_WEIGHT
        value to fill
    }
    val pricePerKg = if (priced.isEmpty()) {
        null
    } else {
        val grams = priced.sumOf { it.second }
        if (grams <= 0) null else priced.sumOf { it.first } / (grams / 1000.0)
    }

    return InventoryStats(
        totalSpools = spools.size,
        totalRemaining = spools.sumOf { it.remaining ?: 0 },
        lowStock = spools.count { it.isLowStock(lowThreshold) },
        refill = spools.count { it.spoolWeight == 0 },
        totalValue = priced.sumOf { it.first },
        remainingValue = spools.sumOf { it.remainingValue() ?: 0.0 },
        pricedSpools = priced.size,
        pricePerKg = pricePerKg,
        inPrinter = spools.count {
            it.printer.isNotBlank() || it.printerSlot.isNotBlank()
        },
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
