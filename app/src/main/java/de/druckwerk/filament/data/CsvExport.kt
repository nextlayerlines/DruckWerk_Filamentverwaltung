package de.druckwerk.filament.data

import java.time.LocalDate

/**
 * Schreibt den Bestand als CSV mit denselben 38 Spalten wie das Google-Sheet.
 *
 * Trennzeichen ist das Semikolon, Zahlen bekommen ein Dezimalkomma und die
 * Datei wird als UTF-8 mit BOM geschrieben, damit Excel die Umlaute korrekt
 * anzeigt. Der eigene Import erkennt dieses Format wieder.
 */
object CsvExport {

    private const val DELIMITER = ';'

    private val header = listOf(
        "Spool ID #",
        "Material",
        "Hersteller",
        "Artikelnummer",
        "Farbe",
        "Farbe HEX",
        "Düse MIN (°C)",
        "Düse MAX (°C)",
        "Düse MIN schnell (°C)",
        "Düse MAX schnell (°C)",
        "Bett MIN (°C)",
        "Bett MAX (°C)",
        "Temperatur erste Schicht (°C)",
        "Geschwindigkeit erste Schicht (mm/s)",
        "Geschwindigkeit normal MIN (mm/s)",
        "Geschwindigkeit normal MAX (mm/s)",
        "Geschwindigkeit schnell MIN (mm/s)",
        "Geschwindigkeit schnell MAX (mm/s)",
        "Geschwindigkeit Ironing (mm/s)",
        "Dichte (g/cm³)",
        "Spule (g)",
        "Füllgewicht (g)",
        "Messwert (g)",
        "Rest (g)",
        "Rest (m)",
        "Ort",
        "Regal",
        "Fach",
        "Drucker",
        "Slot",
        "Preis",
        "Bezugsquelle",
        "Notizen",
        "Angelegt am",
        "Getrocknet am",
        "Trocknungstemperatur (°C)",
        "Trocknungsdauer (h)",
        "Gesperrt",
    )

    fun build(spools: List<Spool>): String {
        val lines = mutableListOf(header.joinToString(DELIMITER.toString()) { escape(it) })
        spools.forEach { spool ->
            val values = listOf(
                spool.id,
                spool.material,
                spool.manufacturer,
                spool.articleNumber,
                spool.color,
                spool.colorHex,
                spool.nozzleMin?.toString().orEmpty(),
                spool.nozzleMax?.toString().orEmpty(),
                spool.nozzleFastMin?.toString().orEmpty(),
                spool.nozzleFastMax?.toString().orEmpty(),
                spool.bedMin?.toString().orEmpty(),
                spool.bedMax?.toString().orEmpty(),
                spool.firstLayerTemp?.toString().orEmpty(),
                spool.firstLayerSpeed?.toString().orEmpty(),
                spool.printSpeedMin?.toString().orEmpty(),
                spool.printSpeedMax?.toString().orEmpty(),
                spool.printSpeedFastMin?.toString().orEmpty(),
                spool.printSpeedFastMax?.toString().orEmpty(),
                spool.ironingSpeed?.toString().orEmpty(),
                formatDecimal(spool.density?.toString().orEmpty()),
                spool.spoolWeight?.toString().orEmpty(),
                spool.fillWeight?.toString().orEmpty(),
                spool.measuredWeight?.toString().orEmpty(),
                spool.remaining?.toString().orEmpty(),
                restMeters(spool),
                spool.location,
                spool.shelf,
                spool.compartment,
                spool.printer,
                spool.printerSlot,
                normalizePriceText(spool.price),
                spool.source,
                spool.note,
                spool.createdAt,
                spool.lastDried,
                spool.dryTemp?.toString().orEmpty(),
                formatDecimal(spool.dryDuration?.toString().orEmpty()),
                if (spool.locked) "Ja" else "Nein",
            )
            lines += values.joinToString(DELIMITER.toString()) { escape(it) }
        }
        return lines.joinToString("\r\n", postfix = "\r\n")
    }

    /** UTF-8 mit BOM, damit Excel die Datei direkt richtig öffnet. */
    fun encode(spools: List<Spool>): ByteArray =
        ("\uFEFF" + build(spools)).toByteArray(Charsets.UTF_8)

    fun fileName(): String = "filament-bestand-${LocalDate.now()}.csv"

    private fun restMeters(spool: Spool): String {
        val value = spool.restMeters ?: spool.remaining?.let { grams ->
            spool.density?.takeIf { it > 0 }?.let { density ->
                grams / (density * FILAMENT_CM3_PER_METER)
            }
        }
        return value
            ?.let { String.format(java.util.Locale.GERMAN, "%.2f", it) }
            .orEmpty()
    }

    private fun formatDecimal(raw: String): String {
        val value = raw.trim()
        if (value.isEmpty()) return ""
        val normalized = value.replace(',', '.')
        val number = normalized.toDoubleOrNull() ?: return value
        return java.math.BigDecimal.valueOf(number)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')
    }

    private fun escape(value: String): String {
        val needsQuotes = value.any {
            it == DELIMITER || it == '"' || it == '\n' || it == '\r'
        }
        return if (needsQuotes) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
