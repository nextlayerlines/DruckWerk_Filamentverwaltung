package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TemperatureSuggestionTest {

    private val spools = listOf(
        Spool(
            id = "ID0001",
            manufacturer = "JAYO",
            material = "PLA",
            nozzleMin = 200,
            nozzleMax = 220,
            nozzleFastMin = 220,
            nozzleFastMax = 240,
            bedMin = 55,
            bedMax = 65,
        ),
        Spool(
            id = "ID0002",
            manufacturer = "JAYO",
            material = "PLA",
            nozzleMin = 200,
            nozzleMax = 220,
            nozzleFastMin = 220,
            nozzleFastMax = 240,
            bedMin = 55,
            bedMax = 65,
        ),
        Spool(
            id = "ID0003",
            manufacturer = "SUNLU",
            material = "PLA",
            nozzleMin = 190,
            nozzleMax = 210,
            nozzleFastMin = 210,
            nozzleFastMax = 230,
            bedMin = 50,
            bedMax = 60,
        ),
        Spool(
            id = "ID0004",
            manufacturer = "JAYO",
            material = "PETG",
            nozzleMin = 230,
            nozzleMax = 250,
            nozzleFastMin = 250,
            nozzleFastMax = 270,
            bedMin = 70,
            bedMax = 80,
        ),
    )

    @Test
    fun `uebernimmt Temperaturen bei bekannter Kombination`() {
        val suggested = suggestTemperatures(spools, "JAYO", "PLA")
        assertEquals(200, suggested?.nozzleMin)
        assertEquals(220, suggested?.nozzleMax)
        assertEquals(220, suggested?.nozzleFastMin)
        assertEquals(240, suggested?.nozzleFastMax)
        assertEquals(55, suggested?.bedMin)
        assertEquals(65, suggested?.bedMax)
    }

    @Test
    fun `ignoriert Grossschreibung und Leerzeichen`() {
        val suggested = suggestTemperatures(spools, " jayo ", " pla ")
        assertEquals(200, suggested?.nozzleMin)
        assertEquals(240, suggested?.nozzleFastMax)
    }

    @Test
    fun `ohne bekannte Kombination kein Vorschlag`() {
        assertNull(suggestTemperatures(spools, "Unbekannt", "PLA"))
        assertNull(suggestTemperatures(spools, "JAYO", "ABS"))
        assertNull(suggestTemperatures(spools, "", "PLA"))
        assertNull(suggestTemperatures(spools, "JAYO", ""))
        assertNull(suggestTemperatures(emptyList(), "JAYO", "PLA"))
    }

    @Test
    fun `ignoriert Spulen ohne Temperaturen`() {
        val without = listOf(
            Spool(id = "ID0001", manufacturer = "JAYO", material = "PLA"),
            Spool(
                id = "ID0002",
                manufacturer = "JAYO",
                material = "PLA",
                nozzleMin = 0,
                nozzleMax = 0,
                bedMin = 0,
            ),
        )
        assertNull(suggestTemperatures(without, "JAYO", "PLA"))
    }

    @Test
    fun `fuellt nur die vorhandenen Felder`() {
        val partial = listOf(
            Spool(
                id = "ID0001",
                manufacturer = "JAYO",
                material = "PLA",
                nozzleMin = 200,
            ),
        )
        val suggested = suggestTemperatures(partial, "JAYO", "PLA")
        assertEquals(200, suggested?.nozzleMin)
        assertNull(suggested?.nozzleMax)
        assertNull(suggested?.nozzleFastMin)
        assertNull(suggested?.nozzleFastMax)
        assertNull(suggested?.bedMin)
        assertNull(suggested?.bedMax)
    }
}
