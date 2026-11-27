package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManufacturerSuggestionTest {

    @Test
    fun `enthaelt uebliche Hersteller auch ohne Bestand`() {
        val options = manufacturerSuggestions(emptyList())
        assertTrue(options.contains("JAYO"))
        assertTrue(options.contains("Prusament"))
    }

    @Test
    fun `uebernimmt Schreibweise aus dem Bestand ohne Doppelte`() {
        val options = manufacturerSuggestions(
            listOf(
                Spool(id = "ID0001", manufacturer = "Geeetech"),
                Spool(id = "ID0002", manufacturer = "  "),
            ),
        )
        assertEquals(1, options.count { it.equals("geeetech", ignoreCase = true) })
        assertTrue(options.contains("Geeetech"))
        assertFalse(options.contains("GEEETECH"))
    }

    @Test
    fun `sortiert unabhaengig von Gross und Kleinschreibung`() {
        val options = manufacturerSuggestions(emptyList())
        assertEquals(options.sortedBy { it.lowercase() }, options)
    }
}
