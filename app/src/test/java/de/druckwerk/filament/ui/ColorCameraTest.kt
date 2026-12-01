package de.druckwerk.filament.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorCameraTest {

    @Test
    fun `leere Stichprobe liefert null`() {
        assertNull(averageColorHex(intArrayOf()))
    }

    @Test
    fun `einheitliche Farbe bleibt erhalten`() {
        val red = IntArray(40) { 0xFF0000 }
        assertEquals("#FF0000", averageColorHex(red))
    }

    @Test
    fun `Glanzlichter und Schatten werden abgeschnitten`() {
        val colors = IntArray(100) { index ->
            when {
                index < 10 -> 0x000000 // Schatten
                index < 90 -> 0xFF0000 // eigentliche Farbe
                else -> 0xFFFFFF // Glanzlicht
            }
        }
        assertEquals("#FF0000", averageColorHex(colors))
    }

    @Test
    fun `zwei Farben werden gemittelt`() {
        assertEquals("#7F007F", averageColorHex(intArrayOf(0xFF0000, 0x0000FF)))
    }

    @Test
    fun `fuehrende Nullen bleiben im HEX-Wert`() {
        assertEquals("#0000FF", averageColorHex(intArrayOf(0x0000FF)))
    }

    @Test
    fun `zu dunkle Aufnahme liefert null`() {
        assertNull(averageColorHex(IntArray(50) { 0x050505 }))
    }
}
