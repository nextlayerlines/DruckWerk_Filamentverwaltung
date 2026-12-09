package de.druckwerk.filament.data

import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExportTest {

    @Test
    fun `export schreibt als Datum gespeicherte Preise als Preis`() {
        val spool = Spool(
            id = "ID0041",
            material = "PETG",
            manufacturer = "Eryone",
            color = "Red",
            price = "Tue Apr 07 2026 00:00:00 GMT+0200 (Mitteleuropäische Sommerzeit)",
        )

        val csv = CsvExport.build(listOf(spool))

        assertTrue(csv, csv.contains(";7,04;"))
        assertTrue(csv, !csv.contains("Tue Apr 07"))
    }

    @Test
    fun `export laesst normale Preise unveraendert`() {
        val spool = Spool(id = "ID0001", price = "12,99")
        assertTrue(CsvExport.build(listOf(spool)).contains(";12,99;"))
    }

    @Test
    fun `export enthaelt Temperatur erste Schicht und Trocknungswerte`() {
        val spool = Spool(
            id = "ID0042",
            material = "PLA",
            firstLayerTemp = 215,
            dryTemp = 45,
            dryDuration = 6.5,
        )

        val csv = CsvExport.build(listOf(spool))

        assertTrue(csv, csv.contains("Temperatur erste Schicht (°C)"))
        assertTrue(csv, csv.contains("Trocknungstemperatur (°C)"))
        assertTrue(csv, csv.contains("Trocknungsdauer (h)"))
        assertTrue(csv, csv.contains(";215;"))
        assertTrue(csv, csv.contains(";45;"))
        assertTrue(csv, csv.contains(";6,5"))
    }

    @Test
    fun `export schreibt den Sperrstatus als Ja oder Nein`() {
        val locked = CsvExport.build(listOf(Spool(id = "ID0001", locked = true)))
        val open = CsvExport.build(listOf(Spool(id = "ID0002", locked = false)))

        assertTrue(locked, locked.contains("Trocknungsdauer (h);Gesperrt"))
        assertTrue(locked, locked.contains(";Ja\r\n"))
        assertTrue(open, open.contains(";Nein\r\n"))
    }
}
