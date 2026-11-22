package de.druckwerk.filament.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class ColorSearchTest {

    private fun matches(query: String, color: String): Boolean =
        listOf(color, colorSearchText(color)).any { it.contains(query, ignoreCase = true) }

    @Test
    fun `englische Farben finden deutsche Suchbegriffe`() {
        assertTrue(matches("schwarz", "PLA Matt Black"))
        assertTrue(matches("weiß", "PLA Matt White"))
        assertTrue(matches("weiss", "Bone White"))
        assertTrue(matches("rot", "Cherry Red"))
        assertTrue(matches("blau", "PLA Blue"))
        assertTrue(matches("grün", "Mint Green"))
        assertTrue(matches("grau", "PETG Grey"))
        assertTrue(matches("braun", "PETG Dark Brown"))
        assertTrue(matches("silber", "Silber"))
        assertTrue(matches("klar", "Transparent"))
    }

    @Test
    fun `zusammengesetzte Farben`() {
        assertTrue(matches("hellblau", "PLA Matt Light Blue"))
        assertTrue(matches("dunkelbraun", "PETG Dark Brown"))
        assertTrue(matches("himmelblau", "PETG Sky Blue"))
        assertTrue(matches("marineblau", "PETG Navy Blue"))
        assertTrue(matches("olivgrün", "PLA Olive Green"))
        assertTrue(matches("kirschrot", "Cherry Red"))
        assertTrue(matches("zitronengelb", "Lemon Yellow"))
        assertTrue(matches("knochenweiß", "Bone White"))
        assertTrue(matches("apfelgrün", "Apple Green"))
    }

    @Test
    fun `englische Suche bleibt moeglich`() {
        assertTrue(matches("black", "PLA Matt Black"))
        assertTrue(matches("light blue", "PLA Matt Light Blue"))
    }
}
