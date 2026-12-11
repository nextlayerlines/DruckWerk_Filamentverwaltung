package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchlistTest {

    @Test
    fun `Hinzufuegen haengt hinten an und bleibt in Reihenfolge`() {
        val start = listOf("ID0001", "ID0002")
        assertEquals(
            listOf("ID0001", "ID0002", "ID0003"),
            toggleWatchlistEntry(start, "ID0003"),
        )
    }

    @Test
    fun `Umschalten eines vorhandenen Eintrags entfernt ihn`() {
        val start = listOf("ID0001", "ID0002", "ID0003")
        assertEquals(
            listOf("ID0001", "ID0003"),
            toggleWatchlistEntry(start, "ID0002"),
        )
    }

    @Test
    fun `Vergleich ignoriert Gross-Kleinschreibung und Leerzeichen`() {
        val start = listOf("id0001", "ID0002")
        assertEquals(listOf("id0001"), toggleWatchlistEntry(start, " ID0002 "))
    }

    @Test
    fun `Leere ID aendert nichts`() {
        val start = listOf("ID0001")
        assertEquals(start, toggleWatchlistEntry(start, "   "))
    }

    @Test
    fun `Doppeltes Umschalten stellt den Ausgangszustand her`() {
        val start = listOf("ID0001", "ID0002")
        val once = toggleWatchlistEntry(start, "ID0003")
        assertEquals(start, toggleWatchlistEntry(once, "ID0003"))
    }
}
