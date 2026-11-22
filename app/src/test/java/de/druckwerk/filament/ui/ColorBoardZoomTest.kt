package de.druckwerk.filament.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorBoardZoomTest {

    @Test
    fun `weiter aufzoomen macht die Karten groesser`() {
        assertEquals(5, zoomedColumnCount(5, 1f))
        assertEquals(3, zoomedColumnCount(5, 1.8f))
        assertEquals(2, zoomedColumnCount(5, 3f))
    }

    @Test
    fun `herauszoomen macht die Karten kleiner`() {
        assertEquals(7, zoomedColumnCount(5, 0.7f))
        assertEquals(8, zoomedColumnCount(5, 0.3f))
    }

    @Test
    fun `bleibt innerhalb der Grenzen`() {
        assertEquals(MIN_CARD_COLUMNS, zoomedColumnCount(2, 10f))
        assertEquals(MAX_CARD_COLUMNS, zoomedColumnCount(8, 0.01f))
        assertEquals(MIN_CARD_COLUMNS, zoomedColumnCount(3, 100f))
        assertEquals(MAX_CARD_COLUMNS, zoomedColumnCount(6, 0.1f))
    }

    @Test
    fun `ungueltiger Zoom aendert nichts`() {
        assertEquals(4, zoomedColumnCount(4, 0f))
        assertEquals(4, zoomedColumnCount(4, -1f))
        assertEquals(4, zoomedColumnCount(4, Float.NaN))
    }
}
