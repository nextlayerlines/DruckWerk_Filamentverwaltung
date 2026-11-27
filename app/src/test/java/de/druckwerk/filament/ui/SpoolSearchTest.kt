package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpoolSearchTest {

    private val refill = Spool(
        id = "ID0010",
        material = "PLA",
        color = "Black",
        spoolWeight = 0,
    )

    private val withSpool = Spool(
        id = "ID0011",
        material = "PLA",
        color = "White",
        spoolWeight = 210,
    )

    @Test
    fun `refill findet nur Spulen ohne Spule`() {
        assertTrue(refill.matchesQuery("refill"))
        assertFalse(withSpool.matchesQuery("refill"))
    }

    @Test
    fun `ohne findet nur Spulen ohne Spule`() {
        assertTrue(refill.matchesQuery("ohne"))
        assertFalse(withSpool.matchesQuery("ohne"))
    }

    @Test
    fun `refill-Suche ignoriert Gross-Kleinschreibung und Leerzeichen`() {
        assertTrue(refill.matchesQuery("REFILL"))
        assertTrue(refill.matchesQuery("  Refill  "))
        assertTrue(isRefillSearch(" Ohne "))
    }

    @Test
    fun `normale Textsuche bleibt erhalten`() {
        assertTrue(withSpool.matchesQuery("white"))
        assertTrue(withSpool.matchesQuery("pla"))
        assertTrue(withSpool.matchesQuery("ID0011"))
        assertFalse(withSpool.matchesQuery("ABS"))
    }

    @Test
    fun `Notizen werden durchsucht`() {
        val noted = withSpool.copy(note = "Trocken lagern, Rest für Testdruck")
        assertTrue(noted.matchesQuery("trocken"))
        assertTrue(noted.matchesQuery("Testdruck"))
        assertFalse(noted.matchesQuery("Geschenk"))
    }

    @Test
    fun `mehrere Begriffe werden UND-verknuepft`() {
        val blackPla = withSpool.copy(id = "ID0020", material = "PLA", color = "Black")
        val whitePla = withSpool.copy(id = "ID0021", material = "PLA", color = "White")
        assertTrue(blackPla.matchesQuery("pla black"))
        assertFalse(whitePla.matchesQuery("pla black"))
        assertTrue(blackPla.matchesQuery("  black   pla "))
        assertFalse(blackPla.matchesQuery("pla petg"))
    }

    @Test
    fun `refill laesst sich mit Material kombinieren`() {
        val refillPla = refill.copy(material = "PLA")
        val refillPetg = refill.copy(id = "ID0030", material = "PETG")
        assertTrue(refillPla.matchesQuery("pla refill"))
        assertFalse(refillPetg.matchesQuery("pla refill"))
    }

    @Test
    fun `leere Suche trifft alles`() {
        assertTrue(refill.matchesQuery(""))
        assertTrue(withSpool.matchesQuery("   "))
    }
}
