package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Test

class InventoryStatsTest {

    private val spools = listOf(
        Spool(
            id = "ID0001",
            material = "PLA",
            color = "Schwarz",
            spoolWeight = 200,
            measuredWeight = 400,
            fillWeight = 1000,
        ),
        Spool(
            id = "ID0002",
            material = "PLA",
            color = "Weiß",
            spoolWeight = 200,
            measuredWeight = 900,
            fillWeight = 1000,
        ),
        Spool(
            id = "ID0003",
            material = "PETG",
            color = "Blau",
            spoolWeight = 0,
            measuredWeight = 500,
            fillWeight = 1000,
        ),
    )

    @Test
    fun `Kennzahlen fassen den Bestand zusammen`() {
        val stats = inventoryStats(spools, lowStockRatio(20))
        assertEquals(3, stats.totalSpools)
        assertEquals(1400, stats.totalRemaining)
        assertEquals(1, stats.lowStock)
        assertEquals(1, stats.refill)
    }

    @Test
    fun `Materialgruppen sind nach Restgewicht sortiert`() {
        val stats = inventoryStats(spools, lowStockRatio(20))
        assertEquals(listOf("PLA", "PETG"), stats.materials.map { it.material })
        assertEquals(2, stats.materials.first().count)
        assertEquals(900, stats.materials.first().remaining)
    }

    @Test
    fun `leeres Material bekommt einen eigenen Namen`() {
        val stats = inventoryStats(
            listOf(Spool(id = "ID0004", material = " ", color = "Grau")),
            lowStockRatio(20),
        )
        assertEquals("Ohne Material", stats.materials.single().material)
    }

    @Test
    fun `Gewicht wird kompakt formatiert`() {
        assertEquals("850 g", formatGramsShort(850))
        assertEquals("13,5 kg", formatGramsShort(13_472))
    }
}
