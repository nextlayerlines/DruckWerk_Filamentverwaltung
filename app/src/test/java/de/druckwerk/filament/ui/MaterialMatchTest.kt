package de.druckwerk.filament.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MaterialMatchTest {

    private val known = listOf("PLA", "PETG", "PLA Matt")

    @Test
    fun `uebernimmt vorhandene Schreibweise`() {
        assertEquals("PLA", matchKnownMaterial("pla", known))
        assertEquals("PETG", matchKnownMaterial(" Petg ", known))
        assertEquals("PLA Matt", matchKnownMaterial("pla matt", known))
    }

    @Test
    fun `laesst unbekanntes Material unveraendert`() {
        assertEquals("TPU", matchKnownMaterial("TPU", known))
        assertEquals("asa", matchKnownMaterial(" asa ", known))
    }

    @Test
    fun `leere Eingabe bleibt leer`() {
        assertEquals("", matchKnownMaterial("  ", known))
        assertEquals("", matchKnownMaterial("", emptyList()))
    }
}
