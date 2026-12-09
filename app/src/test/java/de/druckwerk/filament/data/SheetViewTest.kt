package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetViewTest {

    @Test
    fun `zieht die ID aus einem Bearbeiten-Link`() {
        val url = "https://docs.google.com/spreadsheets/d/" +
            "16OZ8Hh1Hlj8lu8rZilPSL1aw2joeeiVkFqYhYxglH4g/edit?usp=sharing"
        assertEquals(
            "16OZ8Hh1Hlj8lu8rZilPSL1aw2joeeiVkFqYhYxglH4g",
            SheetInventoryRepository.spreadsheetId(url),
        )
    }

    @Test
    fun `akzeptiert reine IDs und lehnt fremde Links ab`() {
        val id = "16OZ8Hh1Hlj8lu8rZilPSL1aw2joeeiVkFqYhYxglH4g"
        assertEquals(id, SheetInventoryRepository.spreadsheetId(id))
        assertNull(SheetInventoryRepository.spreadsheetId("https://example.com/tabelle"))
        assertNull(SheetInventoryRepository.spreadsheetId(""))
    }

    @Test
    fun `baut die CSV-URL fuer das Blatt VIEW`() {
        val url = SheetInventoryRepository.csvExportUrl("ABC123")
        assertTrue(url.contains("/ABC123/"))
        assertTrue(url.contains("sheet=VIEW"))
        assertTrue(url.contains("tqx=out:csv"))
    }

    @Test
    fun `liest VIEW mit ausgeblendeten Spalten`() {
        val text = listOf(
            "Spool ID #,Material,Hersteller,Farbe,Rest (g),Rest (m)",
            "ID0001,PLA,Test,Schwarz,600,196.42",
            ",,,,,",
            "ID0002,PETG,Test,Weiß,300,80.1",
        ).joinToString("\r\n")

        val result = CsvImport.parseSheetView(text)

        assertNull(result.error)
        assertEquals(2, result.spools.size)

        val first = result.spools[0]
        assertEquals("ID0001", first.id)
        assertEquals("PLA", first.material)
        assertEquals(600, first.remaining)
        assertEquals(196.42, first.restMeters ?: 0.0, 0.001)
        assertEquals("#000000", first.colorHex)

        val second = result.spools[1]
        assertEquals("#FFFFFF", second.colorHex)
        assertEquals(300, second.remaining)
    }

    @Test
    fun `ergaenzt fehlende IDs stabil`() {
        val text = listOf(
            "Material,Farbe,Rest (g)",
            "PLA,Rot,500",
            "PETG,Blau,400",
        ).joinToString("\n")

        val result = CsvImport.parseSheetView(text)

        assertNull(result.error)
        assertEquals(2, result.spools.size)
        assertEquals("CSV-2", result.spools[0].id)
        assertEquals("CSV-3", result.spools[1].id)
        assertEquals(500, result.spools[0].remaining)
    }

    @Test
    fun `erkennt die ID auch hinter einem vorangestellten Titel`() {
        val text = listOf(
            "\"DruckWerk Filamentverwaltung Spool ID #\",Material,Hersteller,Rest (g)",
            "ID0001,PLA Wood,GEEETECH,1000",
        ).joinToString("\r\n")

        val result = CsvImport.parseSheetView(text)

        assertNull(result.error)
        assertEquals(1, result.spools.size)
        assertEquals("ID0001", result.spools[0].id)
    }

    @Test
    fun `meldet leere Antwort`() {
        val result = CsvImport.parseSheetView("   ")

        assertEquals(0, result.spools.size)
        assertNotNull(result.error)
        assertTrue(result.error?.contains("keine Daten") == true)
    }

    @Test
    fun `liest den Sperrstatus aus VIEW`() {
        val text = listOf(
            "Spool ID #;Material;Farbe;Gesperrt",
            "ID0001;PLA;Schwarz;TRUE",
            "ID0002;PLA;Weiß;FALSE",
        ).joinToString("\r\n")

        val result = CsvImport.parseSheetView(text)

        assertNull(result.error)
        assertEquals(2, result.spools.size)
        assertTrue(result.spools[0].locked)
        assertFalse(result.spools[1].locked)
    }

    @Test
    fun `liest deutsche Dezimalzahlen`() {
        val text = listOf(
            "Spool ID #;Material;Farbe;Dichte (g/cm³);Rest (m)",
            "ID0001;PLA;Schwarz;1,25;196,42",
        ).joinToString("\r\n")

        val result = CsvImport.parseSheetView(text)

        assertNull(result.error)
        assertEquals(1.25, result.spools[0].density ?: 0.0, 0.001)
        assertEquals(196.42, result.spools[0].restMeters ?: 0.0, 0.001)
    }
}
