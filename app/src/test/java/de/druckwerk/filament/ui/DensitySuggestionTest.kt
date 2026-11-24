package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DensitySuggestionTest {

    @Test
    fun `ohne Bestand greifen uebliche Materialwerte`() {
        assertEquals(1.24, suggestDensity(emptyList(), "", "PLA")!!, 0.0001)
        assertEquals(1.27, suggestDensity(emptyList(), "", "PETG")!!, 0.0001)
        assertEquals(1.04, suggestDensity(emptyList(), "", "ABS")!!, 0.0001)
        assertEquals(1.21, suggestDensity(emptyList(), "", "TPU")!!, 0.0001)
        assertEquals(1.24, suggestDensity(emptyList(), "", "PLA Matt")!!, 0.0001)
        assertEquals(1.20, suggestDensity(emptyList(), "", "PLA Wood")!!, 0.0001)
    }

    @Test
    fun `unbekanntes oder leeres Material ergibt keinen Vorschlag`() {
        assertNull(suggestDensity(emptyList(), "JAYO", "Unbekannt"))
        assertNull(suggestDensity(emptyList(), "JAYO", "  "))
    }

    @Test
    fun `vorhandene Dichte hat Vorrang vor Materialwert`() {
        val spools = listOf(
            Spool(id = "ID0001", manufacturer = "JAYO", material = "PLA", density = 1.30),
            Spool(id = "ID0002", manufacturer = "JAYO", material = "PLA", density = 1.30),
        )
        assertEquals(1.30, suggestDensity(spools, "JAYO", "PLA")!!, 0.0001)
    }

    @Test
    fun `bevorzugt gleichen Hersteller`() {
        val spools = listOf(
            Spool(id = "ID0001", manufacturer = "JAYO", material = "PLA", density = 1.25),
            Spool(id = "ID0002", manufacturer = "JAYO", material = "PLA", density = 1.25),
            Spool(id = "ID0003", manufacturer = "SUNLU", material = "PLA", density = 1.30),
        )
        assertEquals(1.25, suggestDensity(spools, " jayo ", "PLA")!!, 0.0001)
    }

    @Test
    fun `nutzt Dichte gleichen Materials auch von anderem Hersteller`() {
        val spools = listOf(
            Spool(id = "ID0001", manufacturer = "SUNLU", material = "PLA", density = 1.28),
        )
        assertEquals(1.28, suggestDensity(spools, "JAYO", "PLA")!!, 0.0001)
    }

    @Test
    fun `ignoriert Spulen ohne oder mit ungueltiger Dichte`() {
        val spools = listOf(
            Spool(id = "ID0001", manufacturer = "JAYO", material = "PLA"),
            Spool(id = "ID0002", manufacturer = "JAYO", material = "PLA", density = 0.0),
        )
        assertEquals(1.24, suggestDensity(spools, "JAYO", "PLA")!!, 0.0001)
    }
}
