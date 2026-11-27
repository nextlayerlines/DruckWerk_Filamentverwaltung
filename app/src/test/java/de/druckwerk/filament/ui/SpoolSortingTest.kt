package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.SpoolSort
import org.junit.Assert.assertEquals
import org.junit.Test

class SpoolSortingTest {

    private val spools = listOf(
        Spool(id = "ID0003", material = "PLA", color = "White", remainingWeight = 800),
        Spool(id = "ID0001", material = "ABS", color = "Black", remainingWeight = 100),
        Spool(id = "ID0002", material = "PLA", color = "Black", remainingWeight = 500),
    )

    @Test
    fun `ID behaelt die Bestandsreihenfolge`() {
        assertEquals(
            listOf("ID0003", "ID0001", "ID0002"),
            sortForList(spools, SpoolSort.ID).map { it.id },
        )
    }

    @Test
    fun `Restgewicht sortiert die leerste Spule nach oben`() {
        assertEquals(
            listOf("ID0001", "ID0002", "ID0003"),
            sortForList(spools, SpoolSort.REMAINING).map { it.id },
        )
    }

    @Test
    fun `Name sortiert nach Material und Farbe`() {
        assertEquals(
            listOf("ID0001", "ID0002", "ID0003"),
            sortForList(spools, SpoolSort.NAME).map { it.id },
        )
    }

    @Test
    fun `unbekanntes Restgewicht landet am Ende`() {
        val withUnknown = spools + Spool(id = "ID0004", material = "TPU", color = "Red")
        assertEquals(
            "ID0004",
            sortForList(withUnknown, SpoolSort.REMAINING).last().id,
        )
    }
}
