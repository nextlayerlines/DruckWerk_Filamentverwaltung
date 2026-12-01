package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataQualityTest {

    private val complete = Spool(
        id = "ID0001",
        material = "PLA",
        manufacturer = "Test",
        color = "Schwarz",
        colorHex = "#000000",
        price = "19,99",
        density = 1.24,
        nozzleMin = 210,
        nozzleMax = 220,
        bedMin = 55,
        bedMax = 60,
        firstLayerTemp = 220,
        printSpeedMin = 100,
        printSpeedMax = 200,
        firstLayerSpeed = 30,
        fillWeight = 1000,
        spoolWeight = 200,
        measuredWeight = 800,
        createdAt = "2026-01-01",
    )

    @Test
    fun `vollstaendige Spule hat keine Hinweise`() {
        assertTrue(dataIssues(listOf(complete)).isEmpty())
    }

    @Test
    fun `fehlende Angaben werden erkannt`() {
        val issues = dataIssues(listOf(Spool(id = "ID0002"))).single().issues

        assertTrue(issues.contains(DataIssueType.MISSING_PRICE))
        assertTrue(issues.contains(DataIssueType.MISSING_DENSITY))
        assertTrue(issues.contains(DataIssueType.MISSING_MATERIAL))
        assertTrue(issues.contains(DataIssueType.MISSING_MANUFACTURER))
        assertTrue(issues.contains(DataIssueType.MISSING_COLOR))
        assertTrue(issues.contains(DataIssueType.MISSING_SPOOL_WEIGHT))
        assertTrue(issues.contains(DataIssueType.MISSING_MEASURED_WEIGHT))
        assertTrue(issues.contains(DataIssueType.MISSING_NOZZLE_TEMP))
        assertTrue(issues.contains(DataIssueType.MISSING_BED_TEMP))
        assertTrue(issues.contains(DataIssueType.MISSING_PRINT_SPEED))
        // Ein fehlendes Anlagedatum ist bei Altspulen erlaubt.
        assertTrue(!issues.contains(DataIssueType.INVALID_CREATED))
    }

    @Test
    fun `unlesbarer und auffaelliger Preis werden getrennt gemeldet`() {
        val unreadable = dataIssues(listOf(complete.copy(price = "k. A."))).single().issues
        assertTrue(unreadable.contains(DataIssueType.INVALID_PRICE))

        val suspicious = dataIssues(listOf(complete.copy(price = "700"))).single().issues
        assertTrue(suspicious.contains(DataIssueType.SUSPICIOUS_PRICE))
    }

    @Test
    fun `ungueltige Daten und unplausibles Gewicht werden erkannt`() {
        val issues = dataIssues(
            listOf(
                complete.copy(
                    createdAt = "32.13.2026",
                    lastDried = "morgen",
                    spoolWeight = 200,
                    measuredWeight = 100,
                ),
            ),
        ).single().issues

        assertTrue(issues.contains(DataIssueType.INVALID_CREATED))
        assertTrue(issues.contains(DataIssueType.INVALID_DRYING))
        assertTrue(issues.contains(DataIssueType.IMPLAUSIBLE_WEIGHT))
    }

    @Test
    fun `leeres Fuellgewicht ist kein Hinweis`() {
        val issues = dataIssues(listOf(complete.copy(fillWeight = null))).singleOrNull()?.issues
        assertTrue(issues == null || DataIssueType.INVALID_FILL_WEIGHT !in issues)
    }

    @Test
    fun `unplausibles Fuellgewicht wird erkannt`() {
        val issues = dataIssues(listOf(complete.copy(fillWeight = 0))).single().issues
        assertTrue(issues.contains(DataIssueType.INVALID_FILL_WEIGHT))
    }

    @Test
    fun `fehlende Temperaturen und Normaldruck-Geschwindigkeit werden erkannt`() {
        val issues = dataIssues(
            listOf(
                complete.copy(
                    nozzleMin = null,
                    bedMax = null,
                    printSpeedMax = null,
                ),
            ),
        ).single().issues

        assertTrue(issues.contains(DataIssueType.MISSING_NOZZLE_TEMP))
        assertTrue(issues.contains(DataIssueType.MISSING_BED_TEMP))
        assertTrue(issues.contains(DataIssueType.MISSING_PRINT_SPEED))
    }

    @Test
    fun `fehlende Temperatur erste Schicht wird erkannt`() {
        val issues = dataIssues(
            listOf(complete.copy(firstLayerTemp = null)),
        ).single().issues

        assertTrue(issues.contains(DataIssueType.MISSING_FIRST_LAYER_TEMP))
    }

    @Test
    fun `ausgeblendete Meldungen werden nicht angezeigt`() {
        val rows = dataIssues(
            spools = listOf(complete.copy(firstLayerTemp = null)),
            hidden = setOf(DataIssueType.MISSING_FIRST_LAYER_TEMP.name),
        )

        assertTrue(rows.isEmpty())
    }

    @Test
    fun `Gewicht deutlich ueber der vollen Spule wird erkannt`() {
        val issues = dataIssues(listOf(complete.copy(measuredWeight = 1300))).single().issues
        assertTrue(issues.contains(DataIssueType.OVER_FILL_WEIGHT))
    }

    @Test
    fun `Gewicht innerhalb der Toleranz ist kein Hinweis`() {
        val rows = dataIssues(listOf(complete.copy(measuredWeight = 1240)))
        assertTrue(rows.isEmpty())
    }

    @Test
    fun `leeres Fuellgewicht rechnet mit 1000 g`() {
        val issues = dataIssues(
            listOf(complete.copy(fillWeight = null, measuredWeight = 1300)),
        ).single().issues
        assertTrue(issues.contains(DataIssueType.OVER_FILL_WEIGHT))
    }

    @Test
    fun `Refill ohne Leerspule wird ebenfalls geprueft`() {
        val issues = dataIssues(
            listOf(complete.copy(spoolWeight = null, measuredWeight = 1200)),
        ).single().issues
        assertTrue(issues.contains(DataIssueType.OVER_FILL_WEIGHT))
        assertTrue(issues.contains(DataIssueType.MISSING_SPOOL_WEIGHT))
    }

    @Test
    fun `Zusammenfassung nennt Anzahl und Hinweise`() {
        assertEquals("Keine Auffälligkeiten", dataQualitySummary(emptyList()))
        assertEquals(
            "1 Spule · 1 Hinweis",
            dataQualitySummary(listOf(complete.copy(price = ""))),
        )
    }
}
