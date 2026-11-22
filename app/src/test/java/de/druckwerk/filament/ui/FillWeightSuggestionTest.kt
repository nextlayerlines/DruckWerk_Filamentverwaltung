package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FillWeightSuggestionTest {

    private val spools = listOf(
        Spool(id = "ID0001", manufacturer = "JAYO", material = "PLA", fillWeight = 1100),
        Spool(id = "ID0002", manufacturer = "JAYO", material = "PETG", fillWeight = 1100),
        Spool(id = "ID0003", manufacturer = "JAYO", material = "PLA", fillWeight = 1100),
        Spool(id = "ID0004", manufacturer = "SUNLU", material = "PLA", fillWeight = 1000),
        Spool(id = "ID0005", manufacturer = "SUNLU", material = "PETG", fillWeight = 1050),
        Spool(id = "ID0006", manufacturer = "SUNLU", material = "PETG", fillWeight = 1050),
        Spool(id = "ID0007", manufacturer = "SUNLU", material = "PLA"),
    )

    @Test
    fun `schlaegt Wert des gleichen Herstellers vor`() {
        assertEquals(1100, suggestFillWeight(spools, "JAYO", ""))
        assertEquals(1100, suggestFillWeight(spools, " jayo ", "PLA"))
    }

    @Test
    fun `bevorzugt gleiches Material vor Hersteller-Mehrheit`() {
        assertEquals(1000, suggestFillWeight(spools, "SUNLU", "PLA"))
        assertEquals(1050, suggestFillWeight(spools, "SUNLU", "PETG"))
    }

    @Test
    fun `ohne Treffer oder Hersteller kein Vorschlag`() {
        assertNull(suggestFillWeight(spools, "", "PLA"))
        assertNull(suggestFillWeight(spools, "Unbekannt", "PLA"))
        assertNull(suggestFillWeight(emptyList(), "JAYO", "PLA"))
    }

    @Test
    fun `ignoriert Spulen ohne Fuellgewicht`() {
        val onlyWithout = listOf(
            Spool(id = "ID0008", manufacturer = "JAYO", material = "PLA"),
            Spool(id = "ID0009", manufacturer = "JAYO", material = "PLA", fillWeight = 0),
        )
        assertNull(suggestFillWeight(onlyWithout, "JAYO", "PLA"))
    }
}
