package de.druckwerk.filament

import de.druckwerk.filament.data.TableProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchAvailabilityTest {

    private fun profile(id: String) = TableProfile(
        id = id,
        name = "Tabelle $id",
        endpoint = "https://script.google.com/macros/s/$id/exec",
        secret = "secret",
    )

    @Test
    fun `ohne Tabelle ist die globale Suche nicht verfuegbar`() {
        val state = UiState(showGlobalSearch = true)
        assertFalse(state.globalSearchAvailable)
        assertFalse(state.globalSearchEnabled)
    }

    @Test
    fun `mit einer Tabelle bleibt die globale Suche gesperrt`() {
        val state = UiState(
            profiles = listOf(profile("a")),
            showGlobalSearch = true,
        )
        assertFalse(state.globalSearchAvailable)
        assertFalse(state.globalSearchEnabled)
    }

    @Test
    fun `mit zwei Tabellen greift der Schalter`() {
        val profiles = listOf(profile("a"), profile("b"))
        assertTrue(
            UiState(profiles = profiles, showGlobalSearch = true).globalSearchEnabled,
        )
        assertFalse(
            UiState(profiles = profiles, showGlobalSearch = false).globalSearchEnabled,
        )
    }
}
