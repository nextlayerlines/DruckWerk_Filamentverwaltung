package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import kotlin.math.roundToInt

/** Ab diesem Anteil des Füllgewichts gilt eine Spule als fast leer. */
const val LOW_STOCK_RATIO = 0.20

/**
 * Restmenge im Verhältnis zum Füllgewicht (0..1) oder null, wenn kein
 * Messwert vorliegt. Fehlt das Füllgewicht, gelten – wie überall in der App –
 * 1000 g.
 */
fun Spool.restRatio(): Double? {
    val rest = remaining ?: return null
    val fill = fillWeight?.takeIf { it > 0 } ?: ASSUMED_FILL_WEIGHT
    if (fill <= 0) return null
    return rest.toDouble() / fill
}

/** Wahr, wenn der Rest höchstens 20 % des Füllgewichts beträgt. */
fun Spool.isLowStock(threshold: Double = LOW_STOCK_RATIO): Boolean {
    val ratio = restRatio() ?: return false
    return ratio <= threshold
}

/**
 * Einkaufsliste als Text: eine Zeile je Spule, die am wenigsten gefüllte
 * zuerst – direkt zum Kopieren oder Weitergeben. Darunter steht eingerückt,
 * was zum Nachbestellen hilft; leere Angaben werden ausgelassen.
 */
fun shoppingListText(spools: List<Spool>): String {
    val sorted = spools.sortedBy { it.remaining ?: Int.MAX_VALUE }
    return buildString {
        append("Filament nachbestellen:")
        sorted.forEach { spool ->
            append("\n• ")
            append(spool.displayName)
            append(" – ")
            append(formatGrams(spool.remaining))
            append(" Rest (")
            append(spool.id)
            append(")")
            val details = shoppingListDetails(spool)
            if (details.isNotEmpty()) {
                append("\n   ")
                append(details)
            }
        }
    }
}

/** Zusatzangaben einer Spule für die Einkaufsliste, nur vorhandene Werte. */
fun shoppingListDetails(spool: Spool): String = buildList {
    if (spool.manufacturer.isNotBlank()) add("Hersteller: ${spool.manufacturer}")
    if (spool.articleNumber.isNotBlank()) add("Art.-Nr.: ${spool.articleNumber}")

    val fill = spool.fillWeight?.takeIf { it > 0 } ?: ASSUMED_FILL_WEIGHT
    val percent = spool.restRatio()?.let { (it * 100).roundToInt() }
    add(
        if (percent != null) {
            "Füllgewicht: ${formatGrams(fill)} (Rest $percent %)"
        } else {
            "Füllgewicht: ${formatGrams(fill)}"
        },
    )

    if (spool.location.isNotBlank() ||
        spool.shelf.isNotBlank() ||
        spool.compartment.isNotBlank()
    ) {
        add("Lagerort: ${spool.locationLine()}")
    }
}.joinToString(" · ")
