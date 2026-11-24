package de.druckwerk.filament.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorSortTest {

    @Test
    fun `bunte Farben folgen dem Farbverlauf`() {
        val order = listOf(
            "#FF0000", // Rot
            "#FF8000", // Orange
            "#FFFF00", // Gelb
            "#00FF00", // Grün
            "#00FFFF", // Cyan
            "#0000FF", // Blau
            "#FF00FF", // Magenta
        ).map { colorHueOrder(it) }

        assertEquals(order.sorted(), order)
        assertEquals(0f, order.first(), 0.5f)
    }

    @Test
    fun `grautoene stehen hinter bunten Farben und sind dunkel bis hell`() {
        val magenta = colorHueOrder("#FF00FF")
        val black = colorHueOrder("#000000")
        val gray = colorHueOrder("#808080")
        val white = colorHueOrder("#FFFFFF")

        assertTrue(black > magenta)
        assertTrue(black < gray)
        assertTrue(gray < white)
    }

    @Test
    fun `kurzschreibweise und alpha werden gelesen`() {
        assertEquals(colorHueOrder("#FF0000"), colorHueOrder("#F00"), 0.01f)
        assertEquals(colorHueOrder("#00FF00"), colorHueOrder("#FF00FF00"), 0.01f)
    }

    @Test
    fun `unbekannte farben stehen am ende`() {
        val invalid = colorHueOrder("kein-wert")
        assertTrue(invalid > colorHueOrder("#FFFFFF"))
        assertEquals(Float.MAX_VALUE, invalid, 0f)
    }
}
