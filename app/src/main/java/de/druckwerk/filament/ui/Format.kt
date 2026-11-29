package de.druckwerk.filament.ui

import androidx.compose.ui.graphics.Color
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.dateLikePrice
import java.util.Locale

fun parseHexColor(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    return try {
        val value = clean.toLong(16)
        Color(if (clean.length == 6) value or 0xFF000000L else value)
    } catch (_: NumberFormatException) {
        null
    }
}

fun formatGrams(value: Int?): String = value?.let { "$it g" } ?: "–"

fun formatMeters(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%.2f m", it) } ?: "–"

fun formatTemperature(min: Int?, max: Int?): String = when {
    min != null && max != null -> "$min – $max °C"
    min != null -> "ab $min °C"
    max != null -> "bis $max °C"
    else -> "–"
}

/**
 * Düsentemperatur inklusive High-Speed-Werten in Klammern,
 * z. B. „205 (215) °C – 215 (245) °C“.
 */
fun formatNozzleTemperature(
    min: Int?,
    max: Int?,
    fastMin: Int?,
    fastMax: Int?,
): String {
    if (fastMin == null && fastMax == null) return formatTemperature(min, max)

    fun endpoint(base: Int?, fast: Int?): String? {
        val main = base ?: fast ?: return null
        val extra = if (base != null && fast != null) " ($fast)" else ""
        return "$main$extra"
    }

    val low = endpoint(min, fastMin)
    val high = endpoint(max, fastMax)
    return when {
        low != null && high != null -> "$low °C – $high °C"
        low != null -> "ab $low °C"
        high != null -> "bis $high °C"
        else -> "–"
    }
}

/** Restgewicht mit Restlänge, z. B. „274 g (87,63 m)“. */
fun formatRest(grams: Int?, meters: Double?): String {
    val weight = grams?.let { "$it g" }
    val length = meters?.let { String.format(Locale.GERMAN, "%.2f m", it) }
    return when {
        weight != null && length != null -> "$weight ($length)"
        weight != null -> weight
        length != null -> length
        else -> "–"
    }
}

fun formatDensity(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%.2f g/cm³", it) } ?: "–"

/** Druckgeschwindigkeit, z. B. „50 mm/s“. */
fun formatSpeed(value: Int?): String = value?.let { "$it mm/s" } ?: "–"

/** Geschwindigkeitsbereich, z. B. „150 – 200 mm/s“. */
fun formatSpeedRange(min: Int?, max: Int?): String = when {
    min != null && max != null -> "$min – $max mm/s"
    min != null -> "ab $min mm/s"
    max != null -> "bis $max mm/s"
    else -> "–"
}

/**
 * Druckgeschwindigkeit inklusive Schnell-Werten in Klammern,
 * z. B. „150 (250) mm/s – 180 (300) mm/s“.
 */
fun formatPrintSpeed(
    min: Int?,
    max: Int?,
    fastMin: Int?,
    fastMax: Int?,
): String {
    if (fastMin == null && fastMax == null) return formatSpeedRange(min, max)

    fun endpoint(base: Int?, fast: Int?): String? {
        val main = base ?: fast ?: return null
        val extra = if (base != null && fast != null) " ($fast)" else ""
        return "$main$extra"
    }

    val low = endpoint(min, fastMin)
    val high = endpoint(max, fastMax)
    return when {
        low != null && high != null -> "$low mm/s – $high mm/s"
        low != null -> "ab $low mm/s"
        high != null -> "bis $high mm/s"
        else -> "–"
    }
}

/**
 * Preis in deutscher Schreibweise, z. B. „12,99 €“. Nimmt auch Werte mit
 * Punkt, Tausenderpunkt oder angehängtem Eurozeichen entgegen.
 */
fun formatPrice(raw: String): String {
    val number = priceValue(raw) ?: return raw.trim().ifBlank { "–" }
    return String.format(Locale.GERMAN, "%,.2f €", number)
}

/**
 * Liest einen Preis als Zahl. Nimmt deutsche und englische Schreibweise,
 * Tausenderpunkte sowie ein angehängtes Eurozeichen entgegen. Wurde ein Preis
 * ohne Komma (z. B. „7.04“) von Google Sheets als Datum gespeichert, wird der
 * Tag als Vorkomma- und der Monat als Nachkommateil gelesen (7. April → 7,04).
 */
fun priceValue(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    dateLikePrice(trimmed)?.let { return it.value }

    val cleaned = trimmed
        .replace("€", "")
        .replace("EUR", "", ignoreCase = true)
        .replace(" ", "")
        .replace("\u00A0", "")
    if (cleaned.isEmpty()) return null

    val normalized = when {
        cleaned.contains(',') && cleaned.contains('.') ->
            cleaned.replace(".", "").replace(',', '.')
        cleaned.contains(',') -> cleaned.replace(',', '.')
        else -> cleaned
    }
    return normalized.toDoubleOrNull()?.takeIf { it >= 0 }
}

/** Geldbetrag für die Statistik, z. B. „1.234,56 €“. */
fun formatEuro(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%,.2f €", it) } ?: "–"

/** Kompakte Geldangabe ohne Nachkommastellen, z. B. „1.235 €“. */
fun formatEuroShort(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%,.0f €", it) } ?: "–"

/** Drucker und Slot als eine Zeile, z. B. „P1 · AMS 2“. */
fun Spool.printerLine(): String = listOfNotNull(
    printer.takeIf { it.isNotBlank() },
    printerSlot.takeIf { it.isNotBlank() },
).joinToString(" · ")

fun Spool.locationLine(): String {
    val parts = buildList {
        if (location.isNotBlank()) add(location)
        if (shelf.isNotBlank()) add("Regal $shelf")
        if (compartment.isNotBlank()) add("Fach $compartment")
    }
    return parts.joinToString(" · ").ifBlank { "Kein Lagerort" }
}

fun Spool.shortMeta(): String = buildList {
    if (manufacturer.isNotBlank()) add(manufacturer)
    if (articleNumber.isNotBlank()) add(articleNumber)
}.joinToString(" · ")
