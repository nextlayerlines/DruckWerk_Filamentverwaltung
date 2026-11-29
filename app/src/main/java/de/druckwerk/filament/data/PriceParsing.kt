package de.druckwerk.filament.data

/**
 * Ein Preis, der in Google Sheets versehentlich als Datum gespeichert wurde.
 *
 * Beispiel: Die Eingabe „7.04“ wird von Sheets als 7. April gelesen. Aus dem
 * Datum lässt sich der Preis wieder herstellen: Tag 7, Monat 4 → „7,04“.
 */
internal data class DateLikePrice(val day: Int, val month: Int) {
    /** Preis in deutscher Schreibweise, z. B. „7,04“. */
    val text: String get() = "$day,${month.toString().padStart(2, '0')}"

    /** Preis als Zahl, z. B. 7.04. */
    val value: Double get() = day + month / 100.0
}

private val monthNames = mapOf(
    "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
    "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
)

private val isoDate = Regex("""^(\d{4})-(\d{2})-(\d{2})(?:[T ].*)?$""")
private val germanDate = Regex("""^(\d{1,2})\.(\d{1,2})\.(\d{4})(?:[T, ].*)?$""")
private val usDate = Regex("""^(\d{1,2})/(\d{1,2})/(\d{4})(?:[T ].*)?$""")
private val javaDate = Regex("""^[A-Za-z]{3} ([A-Za-z]{3}) (\d{1,2}) (\d{4})(?: .*)?$""")

/**
 * Erkennt Datumsangaben, die eigentlich ein Preis ohne Komma waren, und
 * liefert Tag und Monat. Unterstützt ISO- (`2026-04-07`), deutsche
 * (`07.04.2026`) und US-Schreibweise (`4/7/2026`) sowie die Ausgabe von
 * `java.util.Date` („Tue Apr 07 2026 00:00:00 GMT+0200“).
 *
 * Normale Preise wie `12,99`, `12.99` oder `1.299,00` werden nicht erkannt.
 */
internal fun dateLikePrice(raw: String): DateLikePrice? {
    val text = raw.trim()
    if (text.isEmpty()) return null

    isoDate.matchEntire(text)?.let { match ->
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        return validDatePrice(day, month)
    }
    germanDate.matchEntire(text)?.let { match ->
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        return validDatePrice(day, month)
    }
    usDate.matchEntire(text)?.let { match ->
        val month = match.groupValues[1].toIntOrNull() ?: return null
        val day = match.groupValues[2].toIntOrNull() ?: return null
        return validDatePrice(day, month)
    }
    javaDate.matchEntire(text)?.let { match ->
        val month = monthNames[match.groupValues[1].lowercase()] ?: return null
        val day = match.groupValues[2].toIntOrNull() ?: return null
        return validDatePrice(day, month)
    }
    return null
}

private fun validDatePrice(day: Int, month: Int): DateLikePrice? =
    if (day in 1..31 && month in 1..12) DateLikePrice(day, month) else null

/**
 * Kanonische Preisschreibweise: Datumswerte werden zu „7,04“, Dezimalpunkte
 * zu Kommas. Andere Texte bleiben unverändert.
 */
internal fun normalizePriceText(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    dateLikePrice(trimmed)?.let { return it.text }
    val cleaned = trimmed
        .replace("€", "")
        .replace("EUR", "", ignoreCase = true)
        .replace(" ", "")
        .replace("\u00A0", "")
    if (cleaned.isEmpty()) return ""
    return if (cleaned.contains('.') && !cleaned.contains(',')) {
        cleaned.replace('.', ',')
    } else {
        cleaned
    }
}
