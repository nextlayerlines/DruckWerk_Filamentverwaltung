package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedSuggestionTest {

    private val spools = listOf(
        Spool(
            id = "ID0001",
            manufacturer = "JAYO",
            material = "PLA",
            firstLayerSpeed = 20,
            printSpeedMin = 150,
            printSpeedMax = 180,
            printSpeedFastMin = 250,
            printSpeedFastMax = 300,
            ironingSpeed = 30,
        ),
        Spool(
            id = "ID0002",
            manufacturer = "JAYO",
            material = "PLA",
            firstLayerSpeed = 20,
            printSpeedMin = 150,
            printSpeedMax = 180,
            printSpeedFastMin = 250,
            printSpeedFastMax = 300,
            ironingSpeed = 30,
        ),
        Spool(
            id = "ID0003",
            manufacturer = "JAYO",
            material = "PLA",
            firstLayerSpeed = 25,
            printSpeedMin = 150,
            printSpeedMax = 180,
            printSpeedFastMin = 250,
            printSpeedFastMax = 300,
        ),
        Spool(
            id = "ID0004",
            manufacturer = "JAYO",
            material = "PETG",
            firstLayerSpeed = 15,
            printSpeedMin = 100,
            printSpeedMax = 120,
            printSpeedFastMin = 180,
            printSpeedFastMax = 220,
            ironingSpeed = 25,
        ),
        Spool(
            id = "ID0005",
            manufacturer = "SUNLU",
            material = "PLA",
            firstLayerSpeed = 30,
            printSpeedMin = 200,
            printSpeedMax = 220,
            printSpeedFastMin = 300,
            printSpeedFastMax = 350,
            ironingSpeed = 40,
        ),
    )

    @Test
    fun `uebernimmt Geschwindigkeiten bei bekannter Kombination`() {
        val suggested = suggestSpeeds(spools, "JAYO", "PLA")
        assertEquals(20, suggested?.firstLayerSpeed)
        assertEquals(150, suggested?.printSpeedMin)
        assertEquals(180, suggested?.printSpeedMax)
        assertEquals(250, suggested?.printSpeedFastMin)
        assertEquals(300, suggested?.printSpeedFastMax)
        assertEquals(30, suggested?.ironingSpeed)
    }

    @Test
    fun `ignoriert Grossschreibung und Leerzeichen`() {
        val suggested = suggestSpeeds(spools, " jayo ", " pla ")
        assertEquals(20, suggested?.firstLayerSpeed)
        assertEquals(150, suggested?.printSpeedMin)
        assertEquals(300, suggested?.printSpeedFastMax)
    }

    @Test
    fun `nimmt je Feld den haeufigsten Wert`() {
        val several = listOf(
            Spool(
                id = "ID0001",
                manufacturer = "JAYO",
                material = "PLA",
                firstLayerSpeed = 20,
                printSpeedMin = 150,
                printSpeedMax = 180,
                printSpeedFastMin = 250,
                printSpeedFastMax = 300,
                ironingSpeed = 30,
            ),
            Spool(
                id = "ID0002",
                manufacturer = "JAYO",
                material = "PLA",
                firstLayerSpeed = 20,
                printSpeedMin = 160,
                printSpeedMax = 180,
                printSpeedFastMin = 250,
                printSpeedFastMax = 310,
                ironingSpeed = 35,
            ),
            Spool(
                id = "ID0003",
                manufacturer = "JAYO",
                material = "PLA",
                firstLayerSpeed = 25,
                printSpeedMin = 160,
                printSpeedMax = 190,
                printSpeedFastMin = 260,
                printSpeedFastMax = 310,
                ironingSpeed = 35,
            ),
        )
        val suggested = suggestSpeeds(several, "JAYO", "PLA")
        assertEquals(20, suggested?.firstLayerSpeed)
        assertEquals(160, suggested?.printSpeedMin)
        assertEquals(180, suggested?.printSpeedMax)
        assertEquals(250, suggested?.printSpeedFastMin)
        assertEquals(310, suggested?.printSpeedFastMax)
        assertEquals(35, suggested?.ironingSpeed)
    }

    @Test
    fun `ohne bekannte Kombination kein Vorschlag`() {
        assertNull(suggestSpeeds(spools, "Unbekannt", "PLA"))
        assertNull(suggestSpeeds(spools, "JAYO", "ABS"))
        assertNull(suggestSpeeds(spools, "", "PLA"))
        assertNull(suggestSpeeds(spools, "JAYO", ""))
        assertNull(suggestSpeeds(emptyList(), "JAYO", "PLA"))
    }

    @Test
    fun `ignoriert Spulen ohne Geschwindigkeiten`() {
        val without = listOf(
            Spool(id = "ID0001", manufacturer = "JAYO", material = "PLA"),
            Spool(
                id = "ID0002",
                manufacturer = "JAYO",
                material = "PLA",
                firstLayerSpeed = 0,
                printSpeedMin = 0,
                printSpeedMax = 0,
            ),
        )
        assertNull(suggestSpeeds(without, "JAYO", "PLA"))
    }

    @Test
    fun `fuellt nur die vorhandenen Felder`() {
        val partial = listOf(
            Spool(
                id = "ID0001",
                manufacturer = "JAYO",
                material = "PLA",
                printSpeedMin = 150,
            ),
        )
        val suggested = suggestSpeeds(partial, "JAYO", "PLA")
        assertNull(suggested?.firstLayerSpeed)
        assertEquals(150, suggested?.printSpeedMin)
        assertNull(suggested?.printSpeedMax)
        assertNull(suggested?.printSpeedFastMin)
        assertNull(suggested?.printSpeedFastMax)
        assertNull(suggested?.ironingSpeed)
    }
}
