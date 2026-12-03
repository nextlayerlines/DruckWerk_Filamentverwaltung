package de.druckwerk.filament.ui

import de.druckwerk.filament.data.TableProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class TablePickerOrderTest {

    private fun writable(id: String, name: String) = TableProfile(
        id = id,
        name = name,
        endpoint = "https://script.google.com/macros/s/$id/exec",
        secret = "secret",
    )

    private fun readOnly(id: String, name: String) = TableProfile(
        id = id,
        name = name,
        sheetUrl = "https://docs.google.com/spreadsheets/d/$id",
    )

    @Test
    fun `schreibbare Tabellen stehen vor Nur-Lese-Tabellen`() {
        val profiles = listOf(
            readOnly("r1", "Maria"),
            writable("w1", "Mein Lager"),
            readOnly("r2", "Altbestand"),
            writable("w2", "Labor"),
        )

        assertEquals(
            listOf("w1", "w2", "r1", "r2"),
            orderedTableProfiles(profiles).map { it.id },
        )
    }

    @Test
    fun `Reihenfolge innerhalb der Gruppen bleibt erhalten`() {
        val profiles = listOf(
            writable("w1", "Mein Lager"),
            writable("w2", "Labor"),
            readOnly("r1", "Maria"),
            readOnly("r2", "Altbestand"),
        )

        assertEquals(
            listOf("w1", "w2", "r1", "r2"),
            orderedTableProfiles(profiles).map { it.id },
        )
    }
}
