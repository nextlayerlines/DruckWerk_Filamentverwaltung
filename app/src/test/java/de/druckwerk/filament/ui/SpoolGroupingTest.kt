package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.SpoolSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpoolGroupingTest {

    @Test
    fun `gleiche Spulen werden zusammengefasst und Restgewichte summiert`() {
        val list = listOf(
            Spool(
                id = "ID0001",
                material = "PETG",
                manufacturer = "JAYO",
                color = "Black",
                remainingWeight = 500,
            ),
            Spool(
                id = "ID0002",
                material = " petg ",
                manufacturer = "jayo",
                color = "black",
                remainingWeight = 300,
            ),
            Spool(
                id = "ID0003",
                material = "PLA",
                manufacturer = "JAYO",
                color = "Black",
                remainingWeight = 200,
            ),
        )
        val groups = groupIdenticalSpools(list)
        assertEquals(2, groups.size)
        val petg = groups.first { it.lead.material.trim().equals("PETG", ignoreCase = true) }
        assertEquals(2, petg.count)
        assertEquals(800, petg.remaining)
        assertEquals("ID0001", petg.lead.id)
    }

    @Test
    fun `unterschiedliche Farbe oder Hersteller trennt die Gruppen`() {
        val list = listOf(
            Spool(id = "ID0001", material = "PLA", manufacturer = "JAYO", color = "Black"),
            Spool(id = "ID0002", material = "PLA", manufacturer = "JAYO", color = "White"),
            Spool(id = "ID0003", material = "PLA", manufacturer = "Sunlu", color = "Black"),
        )
        val groups = groupIdenticalSpools(list)
        assertEquals(3, groups.size)
        assertEquals(list.map { it.id }, groups.map { it.lead.id })
    }

    @Test
    fun `Spulen ohne Material Hersteller und Farbe bleiben einzeln`() {
        val list = listOf(Spool(id = "ID0001"), Spool(id = "ID0002"))
        val groups = groupIdenticalSpools(list)
        assertEquals(2, groups.size)
        assertEquals(list.map { it.id }, groups.map { it.lead.id })
    }

    @Test
    fun `unterschiedlicher HEX-Wert trennt die Gruppen`() {
        val list = listOf(
            Spool(
                id = "ID0001",
                material = "PLA",
                manufacturer = "JAYO",
                color = "Black",
                colorHex = "#000000",
            ),
            Spool(
                id = "ID0002",
                material = "PLA",
                manufacturer = "JAYO",
                color = "Black",
                colorHex = "#111111",
            ),
            Spool(
                id = "ID0003",
                material = "PLA",
                manufacturer = "JAYO",
                color = "Black",
                colorHex = "#000000",
            ),
        )
        val groups = groupIdenticalSpools(list)
        assertEquals(2, groups.size)
        assertEquals(
            listOf(listOf("ID0001", "ID0003"), listOf("ID0002")),
            groups.map { group -> group.spools.map { it.id } },
        )
    }

    @Test
    fun `Restgewicht ohne Messwert bleibt null`() {
        val group = groupIdenticalSpools(
            listOf(Spool(id = "ID0001", material = "PLA", color = "Red")),
        ).single()
        assertNull(group.remaining)
    }

    @Test
    fun `Fuellgewicht wird mit 1000 g Rueckfall summiert`() {
        val list = listOf(
            Spool(id = "ID0001", material = "PLA", color = "Red", fillWeight = 1000),
            Spool(id = "ID0002", material = "PLA", color = "Red", fillWeight = 500),
        )
        assertEquals(1500, groupIdenticalSpools(list).single().fillReference)
    }

    @Test
    fun `Sperrstatus einer Gruppe wird zusammengefasst`() {
        val open = Spool(id = "ID0001", material = "PLA", color = "Red")
        val locked = Spool(id = "ID0002", material = "PLA", color = "Red", locked = true)

        assertEquals("", groupIdenticalSpools(listOf(open)).single().lockedLabel)
        assertEquals(
            "Teilweise gesperrt",
            groupIdenticalSpools(listOf(open, locked)).single().lockedLabel,
        )
        assertEquals(
            "Gesperrt",
            groupIdenticalSpools(
                listOf(locked, locked.copy(id = "ID0003")),
            ).single().lockedLabel,
        )
    }

    @Test
    fun `Gruppen lassen sich nach Restgewicht und Name sortieren`() {
        val list = listOf(
            Spool(id = "ID0001", material = "PLA", color = "White", remainingWeight = 800),
            Spool(id = "ID0002", material = "PLA", color = "Black", remainingWeight = 100),
            Spool(id = "ID0003", material = "PETG", color = "Black", remainingWeight = 400),
        )
        val groups = groupIdenticalSpools(list)

        val byRest = sortGroupsForList(groups, SpoolSort.REMAINING)
        assertEquals(listOf("ID0002", "ID0003", "ID0001"), byRest.map { it.lead.id })

        val byName = sortGroupsForList(groups, SpoolSort.NAME)
        assertEquals(listOf("ID0003", "ID0002", "ID0001"), byName.map { it.lead.id })

        val byId = sortGroupsForList(groups, SpoolSort.ID)
        assertEquals(listOf("ID0001", "ID0002", "ID0003"), byId.map { it.lead.id })
    }
}
