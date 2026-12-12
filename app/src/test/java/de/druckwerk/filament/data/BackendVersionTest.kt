package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackendVersionTest {

    @Test
    fun `gleiche Version ist nicht veraltet`() {
        assertFalse(BackendVersionStatus("p", "Tabelle", "1.9.1").outdated)
        assertFalse(BackendVersionStatus("p", "Tabelle", "v1.9.1").outdated)
    }

    @Test
    fun `aeltere Version ist veraltet`() {
        assertTrue(BackendVersionStatus("p", "Tabelle", "1.9.0").outdated)
        assertTrue(BackendVersionStatus("p", "Tabelle", "1.8.9").outdated)
        assertTrue(BackendVersionStatus("p", "Tabelle", "1.9").outdated)
    }

    @Test
    fun `neuere Version ist in Ordnung`() {
        assertFalse(BackendVersionStatus("p", "Tabelle", "1.10.0").outdated)
        assertFalse(BackendVersionStatus("p", "Tabelle", "2.0").outdated)
        assertFalse(BackendVersionStatus("p", "Tabelle", "1.9.1-beta").outdated)
    }

    @Test
    fun `unbekannte Version gilt als veraltet`() {
        assertTrue(BackendVersionStatus("p", "Tabelle", null).outdated)
        assertTrue(BackendVersionStatus("p", "Tabelle", " ").outdated)
        assertEquals("unbekannt", BackendVersionStatus("p", "Tabelle", null).foundLabel)
    }

    @Test
    fun `Versionsvergleich ist numerisch`() {
        assertTrue(compareVersions("1.10.0", "1.9.9") > 0)
        assertTrue(compareVersions("1.9.0", "1.9.1") < 0)
        assertEquals(0, compareVersions("v1.9.1", "1.9.1"))
    }
}
