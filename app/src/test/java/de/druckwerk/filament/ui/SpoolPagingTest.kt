package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpoolPagingTest {

    private val spools = listOf(
        Spool(id = "ID0001"),
        Spool(id = "ID0002"),
        Spool(id = "ID0003"),
    )

    @Test
    fun `mittlere Spule hat beide Nachbarn`() {
        val paging = pagingFor(spools, "ID0002")
        assertEquals("ID0001", paging.previous?.id)
        assertEquals("ID0003", paging.next?.id)
        assertEquals(2, paging.position)
        assertEquals(3, paging.total)
    }

    @Test
    fun `erste und letzte Spule haben nur eine Richtung`() {
        val first = pagingFor(spools, "ID0001")
        assertNull(first.previous)
        assertEquals("ID0002", first.next?.id)
        assertEquals(1, first.position)

        val last = pagingFor(spools, "ID0003")
        assertEquals("ID0002", last.previous?.id)
        assertNull(last.next)
        assertEquals(3, last.position)
    }

    @Test
    fun `unbekannte ID hat keine Nachbarn`() {
        val paging = pagingFor(spools, "ID9999")
        assertNull(paging.previous)
        assertNull(paging.next)
        assertEquals(0, paging.position)
        assertEquals(3, paging.total)
    }

    @Test
    fun `ID-Vergleich ignoriert Gross-Kleinschreibung`() {
        assertEquals(2, pagingFor(spools, "id0002").position)
    }

    @Test
    fun `einzelne Spule hat keine Nachbarn`() {
        val paging = pagingFor(listOf(Spool(id = "ID0001")), "ID0001")
        assertNull(paging.previous)
        assertNull(paging.next)
        assertEquals(1, paging.position)
        assertEquals(1, paging.total)
    }

    @Test
    fun `Materialgruppe begrenzt die Nachbarn`() {
        val list = listOf(
            Spool(id = "ID0001", material = "PLA"),
            Spool(id = "ID0002", material = "PETG"),
            Spool(id = "ID0003", material = "PLA"),
            Spool(id = "ID0004", material = " pla "),
        )
        val group = materialGroupSpools(list, "ID0003")
        assertEquals(listOf("ID0001", "ID0003", "ID0004"), group.map { it.id })

        val paging = pagingFor(group, "ID0003")
        assertEquals("ID0001", paging.previous?.id)
        assertEquals("ID0004", paging.next?.id)
        assertEquals(2, paging.position)
        assertEquals(3, paging.total)
    }

    @Test
    fun `leere Materialien bilden eine gemeinsame Gruppe`() {
        val list = listOf(
            Spool(id = "ID0001"),
            Spool(id = "ID0002", material = "PLA"),
            Spool(id = "ID0003", material = "  "),
        )
        val group = materialGroupSpools(list, "ID0003")
        assertEquals(listOf("ID0001", "ID0003"), group.map { it.id })
        assertEquals(2, pagingFor(group, "ID0003").position)
    }

    @Test
    fun `Materialgruppe folgt der Farbkachel-Reihenfolge`() {
        val list = listOf(
            Spool(id = "ID0001", material = "PLA", color = "Blau", colorHex = "#0000FF"),
            Spool(id = "ID0002", material = "PLA", color = "Rot", colorHex = "#FF0000"),
            Spool(id = "ID0003", material = "PLA", color = "Grün", colorHex = "#00FF00"),
        )
        val group = materialGroupSpools(list, "ID0002")
        assertEquals(listOf("ID0002", "ID0003", "ID0001"), group.map { it.id })
    }

    @Test
    fun `unbekannte ID hat keine Materialgruppe`() {
        val group = materialGroupSpools(spools, "ID9999")
        assertEquals(emptyList<Spool>(), group)
        assertEquals(0, pagingFor(group, "ID9999").total)
    }
}
