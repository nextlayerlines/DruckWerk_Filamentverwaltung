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
    min != null && max != null -> "$min–$max °C"
    min != null -> "ab $min °C"
    max != null -> "bis $max °C"
    else -> "–"
}

fun formatDensity(value: Double?): String =
    value?.let { String.format(Locale.GERMAN, "%.2f g/cm³", it) } ?: "–"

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
