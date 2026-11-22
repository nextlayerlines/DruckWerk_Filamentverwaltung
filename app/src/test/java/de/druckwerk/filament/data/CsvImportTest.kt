package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvImportTest {

    private val header = listOf(
        ",,,,,,,Düsentemperatur,,Betttemperatur,,,Gewichte,,,,,,",
        "Empty,Spool ID #,Link,Material,Hersteller,Farbe,Farbe entspricht," +
            "MIN (°C),MAX (°C),MIN (°C),MAX (°C),Dichte (g/cm³),Spule (g),Messwert (g)," +
            "Rest (g),Rest (m),Lager,Preis,Bezugsquelle",
    ).joinToString("\r\n")

    @Test
    fun `liest Export mit zwei Kopfzeilen und ueberspringt Platzhalter`() {
        val text = listOf(
            header,
            ",ID0001,↗️,PETG Basic,BambuLab,Pine Green,,230,260,65,75,1.25,220,1220,1000,332.60,Lager,13.99 €,BambuLab",
            ",ID0002,↗️,PLA Matt,SUNLU,Black,,205(215),215(245),50,60,1.3,215,489,274,87.63,kleines Regal,7.60 €,aliexpress",
            ",ID0070,↗️,,,,,,,,,,,,0,0,, ,,",
            "",
        ).joinToString("\r\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(2, result.rows.size)
        assertEquals(1, result.skippedRows)

        val first = result.rows[0]
        assertEquals("ID0001", first.id)
        assertEquals("PETG Basic", first.fields["material"])
        assertEquals("#1F5F4B", first.fields["colorHex"])
        assertEquals("230", first.fields["nozzleMin"])
        assertEquals("260", first.fields["nozzleMax"])
        assertEquals("65", first.fields["bedMin"])
        assertEquals("75", first.fields["bedMax"])
        assertEquals("1.25", first.fields["density"])
        assertEquals("13,99", first.fields["price"])
        assertEquals("Rest (m): 332.60", first.fields["note"])

        val second = result.rows[1]
        assertEquals("205", second.fields["nozzleMin"])
        assertEquals("245", second.fields["nozzleMax"])
        assertEquals("#000000", second.fields["colorHex"])
        assertEquals("7,60", second.fields["price"])
        assertEquals("kleines Regal", second.fields["location"])
    }

    @Test
    fun `behandelt Anfuehrungszeichen und Kommas in Feldern`() {
        val text = listOf(
            "Spool ID #,Material,Hersteller,Farbe,Spule (g),Messwert (g)",
            "\"ID0005\",\"PLA, Matt\",\"Test, GmbH\",\"Schwarz\",\"215\",\"500\"",
            "ID0006,PLA,\"O\"\"Neil\",Weiß,130,300",
        ).joinToString("\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(2, result.rows.size)
        assertEquals("PLA, Matt", result.rows[0].fields["material"])
        assertEquals("Test, GmbH", result.rows[0].fields["manufacturer"])
        assertEquals("O\"Neil", result.rows[1].fields["manufacturer"])
        assertEquals("#FFFFFF", result.rows[1].fields["colorHex"])
    }

    @Test
    fun `erkennt Semikolon als Trenner`() {
        val text = listOf(
            "Spool ID #;Material;Hersteller;Farbe;Spule (g);Messwert (g)",
            "ID0009;PLA;Test;Rot;130;400",
        ).joinToString("\r\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(1, result.rows.size)
        assertEquals("ID0009", result.rows[0].id)
        assertEquals("#D32F2F", result.rows[0].fields["colorHex"])
    }

    @Test
    fun `ueberspringt doppelte IDs`() {
        val text = listOf(
            "Spool ID #,Material,Hersteller,Farbe,Spule (g),Messwert (g)",
            "ID0001,PLA,A,Schwarz,130,300",
            "ID0001,PETG,B,Weiß,130,300",
        ).joinToString("\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(1, result.rows.size)
        assertEquals(1, result.skippedRows)
        assertTrue(result.warnings.any { it.contains("doppelt") })
    }

    @Test
    fun `meldet fehlende Kopfzeile`() {
        val result = CsvImport.parse("foo,bar\n1,2")

        assertEquals(0, result.rows.size)
        assertTrue(result.error?.contains("Kopfzeile") == true)
    }

    @Test
    fun `leere Datei liefert Fehler`() {
        val result = CsvImport.parse("   ")

        assertEquals(0, result.rows.size)
        assertTrue(result.error != null)
    }
}
