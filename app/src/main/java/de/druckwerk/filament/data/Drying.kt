package de.druckwerk.filament.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import kotlinx.serialization.Serializable

/**
 * Erinnerungsintervalle für das Trocknen, getrennt nach Materialfamilie.
 * Die Werte sind in Tagen angegeben und lassen sich in den Einstellungen
 * anpassen.
 */
@Serializable
data class DryingIntervals(
    val pla: Int = 120,
    val petg: Int = 60,
    val tpu: Int = 30,
    val abs: Int = 60,
    val asa: Int = 60,
    val pc: Int = 30,
    val pva: Int = 14,
    val pa: Int = 14,
    val other: Int = 90,
) {
    /** Ordnet ein Material der passenden Familie zu und liefert das Intervall. */
    fun daysFor(material: String): Int {
        val key = material.trim().uppercase()
        return when {
            key.startsWith("PLA") -> pla
            key.startsWith("PETG") -> petg
            key.startsWith("TPU") || key.startsWith("TPE") -> tpu
            key.startsWith("ABS") -> abs
            key.startsWith("ASA") -> asa
            key.startsWith("PC") -> pc
            key.startsWith("PVA") -> pva
            key.startsWith("PA") || key.startsWith("NYLON") -> pa
            else -> other
        }
    }

    /** Begrenzt alle Werte auf einen sinnvollen Bereich (1 bis 3650 Tage). */
    fun normalized(): DryingIntervals = copy(
        pla = pla.coerceIn(MIN_DAYS, MAX_DAYS),
        petg = petg.coerceIn(MIN_DAYS, MAX_DAYS),
        tpu = tpu.coerceIn(MIN_DAYS, MAX_DAYS),
        abs = abs.coerceIn(MIN_DAYS, MAX_DAYS),
        asa = asa.coerceIn(MIN_DAYS, MAX_DAYS),
        pc = pc.coerceIn(MIN_DAYS, MAX_DAYS),
        pva = pva.coerceIn(MIN_DAYS, MAX_DAYS),
        pa = pa.coerceIn(MIN_DAYS, MAX_DAYS),
        other = other.coerceIn(MIN_DAYS, MAX_DAYS),
    )

    companion object {
        const val MIN_DAYS = 1
        const val MAX_DAYS = 3650
    }
}

/**
 * Übliche Trocknungswerte je Materialfamilie. Sie dienen nur als Vorschlag;
 * gespeichert werden die Werte der einzelnen Spule.
 */
data class DryingRecommendation(
    val temperature: Int,
    val hours: Double,
)

fun dryingRecommendation(material: String): DryingRecommendation {
    val key = material.trim().uppercase()
    return when {
        key.startsWith("PLA") -> DryingRecommendation(45, 4.0)
        key.startsWith("PETG") -> DryingRecommendation(65, 4.0)
        key.startsWith("TPU") || key.startsWith("TPE") -> DryingRecommendation(50, 4.0)
        key.startsWith("ABS") -> DryingRecommendation(70, 4.0)
        key.startsWith("ASA") -> DryingRecommendation(70, 4.0)
        key.startsWith("PC") -> DryingRecommendation(80, 6.0)
        key.startsWith("PVA") -> DryingRecommendation(45, 4.0)
        key.startsWith("PA") || key.startsWith("NYLON") -> DryingRecommendation(80, 8.0)
        else -> DryingRecommendation(50, 4.0)
    }
}

/** Dauer ohne überflüssige Nachkommastellen, z. B. „4 h“ oder „6,5 h“. */
fun formatDryingDuration(hours: Double?): String {
    if (hours == null) return "–"
    val text = if (hours % 1.0 == 0.0) {
        hours.toInt().toString()
    } else {
        String.format(java.util.Locale.GERMAN, "%.1f", hours)
    }
    return "$text h"
}

/** ISO-Datum der letzten Trocknung; null bei leerem oder ungültigem Wert. */
fun parseIsoDate(raw: String): LocalDate? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    return try {
        LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (_: DateTimeParseException) {
        null
    }
}

/** ISO-Datum als deutsche Anzeige, z. B. „28.11.2026“. */
fun formatIsoDate(raw: String): String =
    parseIsoDate(raw)?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) ?: "–"

/**
 * Nimmt ein Datum in ISO- oder deutscher Schreibweise entgegen und liefert
 * das ISO-Datum für die Tabelle. null, wenn der Wert kein gültiges Datum ist.
 */
fun normalizeDateInput(raw: String): String? {
    val value = raw.trim()
    if (value.isEmpty()) return ""
    parseIsoDate(value)?.let { return it.toString() }
    return try {
        LocalDate.parse(value, DateTimeFormatter.ofPattern("dd.MM.yyyy")).toString()
    } catch (_: DateTimeParseException) {
        null
    }
}

/** Tage seit der letzten Trocknung; null, wenn kein Datum erfasst ist. */
fun Spool.daysSinceDried(today: LocalDate = LocalDate.now()): Long? {
    val date = parseIsoDate(lastDried) ?: return null
    return ChronoUnit.DAYS.between(date, today)
}

/** True, wenn die Spule nach dem Materialintervall wieder getrocknet werden sollte. */
fun Spool.dryingDue(
    today: LocalDate,
    intervals: DryingIntervals,
): Boolean {
    val days = daysSinceDried(today) ?: return false
    return days >= intervals.daysFor(material)
}

/** Kurzer Statustext für Detailansicht und Listen. */
fun Spool.dryingStatusLabel(
    today: LocalDate,
    intervals: DryingIntervals,
): String {
    val days = daysSinceDried(today) ?: return "Nicht erfasst"
    val interval = intervals.daysFor(material)
    return if (days >= interval) {
        "Trocknen fällig"
    } else {
        "Noch ${interval - days} Tage"
    }
}
