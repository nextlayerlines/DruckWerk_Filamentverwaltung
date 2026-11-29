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
}
