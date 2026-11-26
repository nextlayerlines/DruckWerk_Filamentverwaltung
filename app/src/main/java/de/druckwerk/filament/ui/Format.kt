package de.druckwerk.filament.ui

import androidx.compose.ui.graphics.Color
import de.druckwerk.filament.data.Spool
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

/**
 * Preis in deutscher Schreibweise, z. B. „12,99 €“. Nimmt auch Werte mit
 * Punkt, Tausenderpunkt oder angehängtem Eurozeichen entgegen.
 */
fun formatPrice(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "–"

    val cleaned = trimmed
        .replace("€", "")
        .replace("EUR", "", ignoreCase = true)
        .replace(" ", "")
        .replace("\u00A0", "")
    if (cleaned.isEmpty()) return "–"

    val normalized = when {
        cleaned.contains(',') && cleaned.contains('.') ->
            cleaned.replace(".", "").replace(',', '.')
        cleaned.contains(',') -> cleaned.replace(',', '.')
        else -> cleaned
    }
    val number = normalized.toDoubleOrNull() ?: return trimmed
    return String.format(Locale.GERMAN, "%,.2f €", number)
}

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
