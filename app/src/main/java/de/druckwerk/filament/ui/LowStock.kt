package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import kotlin.math.roundToInt

/** Ab diesem Anteil des Füllgewichts gilt eine Spule als fast leer (Standard). */
const val LOW_STOCK_RATIO = 0.20

/** Erlaubter Bereich für die einstellbare Fast-leer-Schwelle in Prozent. */
const val MIN_LOW_STOCK_PERCENT = 5
const val MAX_LOW_STOCK_PERCENT = 50

/** Prozentwert in einen Anteil (0..1) umrechnen, begrenzt auf den erlaubten Bereich. */
fun lowStockRatio(percent: Int): Double =
    percent.coerceIn(MIN_LOW_STOCK_PERCENT, MAX_LOW_STOCK_PERCENT) / 100.0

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
 * Spulen für die Einkaufsliste: die am wenigsten gefüllte zuerst. Gibt es
 * dieselbe Sorte (Material + Farbe) noch als Spule mit Restbestand über der
 * Fast-leer-Grenze, wird sie nicht nachbestellt. Mehrere fast leere Spulen
 * derselben Sorte erscheinen nur einmal.
 *
 * [allSpools] ist der gesamte Bestand – auch wenn [spools] gefiltert ist.
 */
fun shoppingListSpools(
    spools: List<Spool>,
    allSpools: List<Spool> = spools,
    threshold: Double = LOW_STOCK_RATIO,
): List<Spool> = spools
    .groupBy { it.filamentKey() ?: "id:${it.id}" }
    .values
    .mapNotNull { group ->
        val key = group.first().filamentKey()
        val stillAvailable = key != null && allSpools.any { other ->
            other.filamentKey() == key &&
                (other.restRatio() ?: 0.0) > threshold
        }
        if (stillAvailable) null else group.minByOrNull { it.remaining ?: Int.MAX_VALUE }
    }
    .sortedBy { it.remaining ?: Int.MAX_VALUE }

/** Gleiche Sorte, unabhängig von Spulen-ID; null wenn Material oder Farbe fehlt. */
private fun Spool.filamentKey(): String? {
    if (material.isBlank() || color.isBlank()) return null
    return "${material.trim().lowercase()}|${color.trim().lowercase()}"
}

/**
 * Stabiler Schlüssel einer Einkaufslisten-Zeile. Bleibt gleich, solange
 * Material und Farbe passen – auch wenn die Spule gewogen oder ersetzt wird.
 */
fun Spool.shoppingEntryKey(): String = filamentKey() ?: "id:${id.trim().lowercase()}"

/**
 * Einkaufsliste als Text: eine Zeile je Sorte, die am wenigsten gefüllte
 * zuerst – direkt zum Kopieren oder Weitergeben. Darunter steht eingerückt,
 * was zum Nachbestellen hilft; leere Angaben werden ausgelassen.
 */
fun shoppingListText(
    spools: List<Spool>,
    allSpools: List<Spool> = spools,
    threshold: Double = LOW_STOCK_RATIO,
): String {
    val sorted = shoppingListSpools(spools, allSpools, threshold)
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
