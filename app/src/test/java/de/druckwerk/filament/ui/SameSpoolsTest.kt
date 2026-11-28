package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Test

class SameSpoolsTest {

    private fun spool(
        id: String,
        material: String = "PLA",
        manufacturer: String = "Prusament",
        color: String = "Schwarz",
        remaining: Int? = null,
    ) = Spool(
        id = id,
        material = material,
        manufacturer = manufacturer,
        color = color,
        measuredWeight = remaining?.plus(200),
        spoolWeight = 200,
    )

    @Test
    fun `findet gleiche Spulen unabhaengig von Schreibweise`() {
        val current = spool("1")
        val others = listOf(
            current,
            spool("2", material = " pla ", manufacturer = "PRUSAMENT", color = "schwarz"),
            spool("3", manufacturer = "Anderer"),
        )
        assertEquals(listOf("2"), sameSpools(current, others).map { it.id })
    }

    @Test
    fun `unterscheidet Material Hersteller und Farbe`() {
        val current = spool("1")
        val others = listOf(
            spool("2", material = "PETG"),
            spool("3", color = "Weiß"),
            spool("4", manufacturer = "Sunlu"),
            spool("5"),
        )
        assertEquals(listOf("5"), sameSpools(current, others).map { it.id })
    }

    @Test
    fun `ohne Angaben gibt es keine gleichen Spulen`() {
        val empty = Spool(id = "1")
        assertEquals(
            emptyList<Spool>(),
            sameSpools(empty, listOf(empty, Spool(id = "2"))),
        )
    }

    @Test
    fun `sortiert die vollste Spule zuerst`() {
        val current = spool("1")
        val others = listOf(
            spool("2", remaining = 100),
            spool("3", remaining = 700),
            spool("4", remaining = null),
        )
        assertEquals(listOf("3", "2", "4"), sameSpools(current, others).map { it.id })
    }
}
