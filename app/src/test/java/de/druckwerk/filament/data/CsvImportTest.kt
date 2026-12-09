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
        assertEquals("332.60", first.fields["restMeters"])

        val second = result.rows[1]
        assertEquals("205", second.fields["nozzleMin"])
        assertEquals("215", second.fields["nozzleMax"])
        assertEquals("215", second.fields["nozzleFastMin"])
        assertEquals("245", second.fields["nozzleFastMax"])
        assertEquals("#000000", second.fields["colorHex"])
        assertEquals("7,60", second.fields["price"])
        assertEquals("kleines Regal", second.fields["location"])
    }

    @Test
    fun `repariert als Datum gespeicherte Preise`() {
        val text = listOf(
            "Spool ID #;Material;Hersteller;Farbe;Spule (g);Messwert (g);Preis",
            "ID0010;PLA;Test;Schwarz;200;1000;07.04.2026",
            "ID0011;PLA;Test;Weiß;200;1000;2026-11-12",
            "ID0012;PLA;Test;Blau;200;1000;Tue Apr 07 2026 00:00:00 GMT+0200 (CEST)",
        ).joinToString("\r\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(3, result.rows.size)
        assertEquals("7,04", result.rows[0].fields["price"])
        assertEquals("12,11", result.rows[1].fields["price"])
        assertEquals("7,04", result.rows[2].fields["price"])
    }

    @Test
    fun `liest neue eindeutige Temperaturspalten`() {
        val text = listOf(
            "Spool ID #;Material;Hersteller;Farbe;Farbe HEX;Düse MIN (°C);Düse MAX (°C);" +
                "Düse MIN schnell (°C);Düse MAX schnell (°C);Bett MIN (°C);Bett MAX (°C);" +
                "Spule (g);Messwert (g)",
            "ID0010;PLA;Test;Schwarz;#000000;205;215;215;245;50;60;130;400",
        ).joinToString("\r\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(1, result.rows.size)
        val fields = result.rows[0].fields
        assertEquals("205", fields["nozzleMin"])
        assertEquals("215", fields["nozzleMax"])
        assertEquals("215", fields["nozzleFastMin"])
        assertEquals("245", fields["nozzleFastMax"])
        assertEquals("50", fields["bedMin"])
        assertEquals("60", fields["bedMax"])
    }

    @Test
    fun `liest Druckgeschwindigkeiten`() {
        val text = listOf(
            "Spool ID #;Material;Hersteller;Farbe;Spule (g);Messwert (g);" +
                "Geschwindigkeit erste Schicht (mm/s);" +
                "Geschwindigkeit normal MIN (mm/s);" +
                "Geschwindigkeit normal MAX (mm/s);" +
                "Geschwindigkeit schnell MIN (mm/s);" +
                "Geschwindigkeit schnell MAX (mm/s);" +
                "Geschwindigkeit Ironing (mm/s)",
            "ID0011;PLA;Test;Schwarz;215;800;25;150;180;250;300;40",
        ).joinToString("\r\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(1, result.rows.size)
        val fields = result.rows[0].fields
        assertEquals("25", fields["firstLayerSpeed"])
        assertEquals("150", fields["printSpeedMin"])
        assertEquals("180", fields["printSpeedMax"])
        assertEquals("250", fields["printSpeedFastMin"])
        assertEquals("300", fields["printSpeedFastMax"])
        assertEquals("40", fields["ironingSpeed"])
    }

    @Test
    fun `liest alte Einzelgeschwindigkeit als MIN und MAX`() {
        val text = listOf(
            "Spool ID #;Material;Hersteller;Farbe;Spule (g);Messwert (g);" +
                "Geschwindigkeit normal (mm/s)",
            "ID0012;PLA;Test;Schwarz;215;800;150",
        ).joinToString("\r\n")

        val result = CsvImport.parse(text)

        assertNull(result.error)
        assertEquals(1, result.rows.size)
        val fields = result.rows[0].fields
        assertEquals("150", fields["printSpeedMin"])
        assertEquals("150", fields["printSpeedMax"])
    }

    @Test
    fun `Export laesst sich wieder importieren`() {
        val csv = CsvExport.build(
            listOf(
                Spool(
                    id = "ID0042",
                    material = "PETG",
                    manufacturer = "Test",
                    color = "Schwarz",
                    colorHex = "#000000",
                    nozzleMin = 230,
                    nozzleMax = 250,
                    nozzleFastMin = 240,
                    nozzleFastMax = 260,
                    bedMin = 70,
                    bedMax = 80,
                    firstLayerTemp = 240,
                    firstLayerSpeed = 25,
                    printSpeedMin = 150,
                    printSpeedMax = 180,
                    printSpeedFastMin = 250,
                    printSpeedFastMax = 300,
                    ironingSpeed = 40,
                    density = 1.27,
                    spoolWeight = 200,
                    fillWeight = 1100,
                    measuredWeight = 800,
                    remainingWeight = 600,
                    location = "Regal A",
                    price = "19,99",
                    printer = "P1S",
                    printerSlot = "AMS 2",
                    createdAt = "2026-11-01",
                    lastDried = "2026-11-20",
                    dryTemp = 65,
                    dryDuration = 4.0,
                    locked = true,
                ),
            ),
        )

        val result = CsvImport.parse(csv)

        assertTrue(
            csv.substringAfter("\uFEFF").substringBefore("\r\n")
                .contains("Spule (g);Füllgewicht (g);Messwert (g)"),
        )
        assertTrue(
            csv.substringAfter("\uFEFF").substringBefore("\r\n")
                .contains(
                    "Geschwindigkeit erste Schicht (mm/s);" +
                        "Geschwindigkeit normal MIN (mm/s);" +
                        "Geschwindigkeit normal MAX (mm/s);" +
                        "Geschwindigkeit schnell MIN (mm/s);" +
                        "Geschwindigkeit schnell MAX (mm/s);" +
                        "Geschwindigkeit Ironing (mm/s)",
                ),
        )
        assertTrue(
            csv.substringAfter("\uFEFF").substringBefore("\r\n")
                .contains("Notizen;Angelegt am;Getrocknet am;" +
                    "Trocknungstemperatur (°C);Trocknungsdauer (h)"),
        )
        assertNull(result.error)
        assertEquals(1, result.rows.size)
        val fields = result.rows[0].fields
        assertEquals("ID0042", result.rows[0].id)
        assertEquals("230", fields["nozzleMin"])
        assertEquals("250", fields["nozzleMax"])
        assertEquals("240", fields["nozzleFastMin"])
        assertEquals("260", fields["nozzleFastMax"])
        assertEquals("70", fields["bedMin"])
        assertEquals("80", fields["bedMax"])
        assertEquals("240", fields["firstLayerTemp"])
        assertEquals("25", fields["firstLayerSpeed"])
        assertEquals("150", fields["printSpeedMin"])
        assertEquals("180", fields["printSpeedMax"])
        assertEquals("250", fields["printSpeedFastMin"])
        assertEquals("300", fields["printSpeedFastMax"])
        assertEquals("40", fields["ironingSpeed"])
        assertEquals("1,27", fields["density"]?.replace('.', ','))
        assertEquals("1100", fields["fillWeight"])
        assertEquals("19,99", fields["price"])
        assertEquals("true", fields["locked"])
        assertEquals("196,42", fields["restMeters"])
        assertEquals("P1S", fields["printer"])
        assertEquals("AMS 2", fields["printerSlot"])
        assertEquals("2026-11-01", fields["createdAt"])
        assertEquals("2026-11-20", fields["lastDried"])
        assertEquals("65", fields["dryTemp"])
        assertEquals(4.0, fields["dryDuration"]?.replace(',', '.')?.toDouble())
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
