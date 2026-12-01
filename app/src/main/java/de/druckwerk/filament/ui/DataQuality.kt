package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.normalizeDateInput

/** Art eines Datenqualitäts-Hinweises. Die Reihenfolge bestimmt die Anzeige. */
enum class DataIssueType(val label: String) {
    MISSING_PRICE("Kein Preis"),
    INVALID_PRICE("Preis unlesbar"),
    SUSPICIOUS_PRICE("Preis auffällig"),
    MISSING_DENSITY("Keine Dichte"),
    INVALID_FILL_WEIGHT("Füllgewicht unplausibel"),
    MISSING_NOZZLE_TEMP("Keine Düsentemperatur"),
    MISSING_BED_TEMP("Keine Betttemperatur"),
    MISSING_FIRST_LAYER_TEMP("Keine Temperatur erste Schicht"),
    MISSING_PRINT_SPEED("Keine Normaldruck-Geschwindigkeit"),
    MISSING_MATERIAL("Kein Material"),
    MISSING_MANUFACTURER("Kein Hersteller"),
    MISSING_COLOR("Farbe unvollständig"),
    MISSING_SPOOL_WEIGHT("Kein Leergewicht"),
    MISSING_MEASURED_WEIGHT("Kein Messwert"),
    INVALID_CREATED("Anlagedatum ungültig"),
    INVALID_DRYING("Trocknungsdatum ungültig"),
    IMPLAUSIBLE_WEIGHT("Gewicht unplausibel"),
    OVER_FILL_WEIGHT("Gewicht über Füllmenge"),
}

/** Alle Hinweise zu einer Spule. */
data class SpoolIssues(
    val spool: Spool,
    val issues: List<DataIssueType>,
)

/** Höchster Preis, der noch als plausibel gilt (alles darüber wird nur markiert). */
private const val SUSPICIOUS_PRICE_LIMIT = 500.0

/**
 * Prüft den Bestand auf fehlende, unlesbare oder unplausible Angaben. Die
 * Prüfung ist bewusst nur ein Hinweis: Nichts wird automatisch geändert.
 * Mit [hidden] lassen sich einzelne Meldungsarten ausblenden.
 */
fun dataIssues(
    spools: List<Spool>,
    hidden: Set<String> = emptySet(),
): List<SpoolIssues> = spools.mapNotNull { spool ->
    val issues = buildList {
        if (spool.material.isBlank()) add(DataIssueType.MISSING_MATERIAL)
        if (spool.manufacturer.isBlank()) add(DataIssueType.MISSING_MANUFACTURER)
        if (spool.color.isBlank() || spool.colorHex.isBlank()) {
            add(DataIssueType.MISSING_COLOR)
        }

        val price = spool.price.trim()
        if (price.isEmpty()) {
            add(DataIssueType.MISSING_PRICE)
        } else {
            val value = priceValue(price)
            when {
                value == null -> add(DataIssueType.INVALID_PRICE)
                value <= 0.0 || value > SUSPICIOUS_PRICE_LIMIT ->
                    add(DataIssueType.SUSPICIOUS_PRICE)
            }
        }

        if (spool.density == null || spool.density <= 0.0) add(DataIssueType.MISSING_DENSITY)
        // Ein leeres Füllgewicht ist kein Fehler: Die App rechnet dann mit 1000 g.
        if (spool.fillWeight != null && spool.fillWeight <= 0) {
            add(DataIssueType.INVALID_FILL_WEIGHT)
        }
        if (spool.spoolWeight == null) add(DataIssueType.MISSING_SPOOL_WEIGHT)
        if (spool.measuredWeight == null) add(DataIssueType.MISSING_MEASURED_WEIGHT)

        if (spool.nozzleMin == null || spool.nozzleMax == null) {
            add(DataIssueType.MISSING_NOZZLE_TEMP)
        }
        if (spool.bedMin == null || spool.bedMax == null) {
            add(DataIssueType.MISSING_BED_TEMP)
        }
        if (spool.firstLayerTemp == null) {
            add(DataIssueType.MISSING_FIRST_LAYER_TEMP)
        }
        if (spool.printSpeedMin == null || spool.printSpeedMax == null ||
            spool.firstLayerSpeed == null
        ) {
            add(DataIssueType.MISSING_PRINT_SPEED)
        }

        if (spool.createdAt.isNotBlank() && normalizeDateInput(spool.createdAt) == null) {
            add(DataIssueType.INVALID_CREATED)
        }
        if (spool.lastDried.isNotBlank() && normalizeDateInput(spool.lastDried) == null) {
            add(DataIssueType.INVALID_DRYING)
        }

        val measured = spool.measuredWeight
        val empty = spool.spoolWeight
        val negativeRest = (spool.remaining ?: 0) < 0
        val belowEmpty = measured != null && empty != null && measured < empty
        val tooHigh = measured != null && measured > 10_000
        if (negativeRest || belowEmpty || tooHigh) add(DataIssueType.IMPLAUSIBLE_WEIGHT)

        // Deutlich mehr als die volle Spule: Füllgewicht oder Messwert prüfen.
        // Ohne Leerspule (Refill) zählt nur das Füllgewicht; fehlt auch das,
        // gelten wie überall 1000 g.
        val fill = spool.fillWeight?.takeIf { it > 0 } ?: ASSUMED_FILL_WEIGHT
        val emptyForFill = spool.spoolWeight ?: 0
        if (measured != null &&
            measured > emptyForFill + fill + weightTolerance(fill)
        ) {
            add(DataIssueType.OVER_FILL_WEIGHT)
        }
    }
    val visibleIssues = issues.filterNot { it.name in hidden }
    if (visibleIssues.isEmpty()) null else SpoolIssues(spool, visibleIssues)
}.sortedWith(
    compareByDescending<SpoolIssues> { it.issues.size }
        .thenBy { it.spool.id },
)

/** Anzahl der Spulen je Hinweisart. */
fun dataIssueCounts(rows: List<SpoolIssues>): Map<DataIssueType, Int> =
    rows.flatMap { it.issues }.groupingBy { it }.eachCount()

/** Kurztext für die Einstellungen. */
fun dataQualitySummary(
    spools: List<Spool>,
    hidden: Set<String> = emptySet(),
): String {
    val rows = dataIssues(spools, hidden)
    if (rows.isEmpty()) return "Keine Auffälligkeiten"
    val hints = rows.sumOf { it.issues.size }
    val spoolsLabel = if (rows.size == 1) "Spule" else "Spulen"
    val hintsLabel = if (hints == 1) "Hinweis" else "Hinweise"
    return "${rows.size} $spoolsLabel · $hints $hintsLabel"
}
