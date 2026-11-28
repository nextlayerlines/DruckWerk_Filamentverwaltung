package de.druckwerk.filament.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun `Duese mit HS-Werten in Klammern`() {
        assertEquals(
            "205 (215) °C – 215 (245) °C",
            formatNozzleTemperature(205, 215, 215, 245),
        )
    }

    @Test
    fun `Duese ohne HS-Werte bleibt einfach`() {
        assertEquals("205 – 215 °C", formatNozzleTemperature(205, 215, null, null))
    }

    @Test
    fun `Duese mit nur einem HS-Wert`() {
        assertEquals(
            "205 (215) °C – 215 °C",
            formatNozzleTemperature(205, 215, 215, null),
        )
        assertEquals(
            "205 °C – 215 (245) °C",
            formatNozzleTemperature(205, 215, null, 245),
        )
    }

    @Test
    fun `Duese ohne Werte`() {
        assertEquals("–", formatNozzleTemperature(null, null, null, null))
    }

    @Test
    fun `Rest kombiniert Gewicht und Laenge`() {
        assertEquals("274 g (87,63 m)", formatRest(274, 87.63))
    }

    @Test
    fun `Rest mit fehlenden Werten`() {
        assertEquals("274 g", formatRest(274, null))
        assertEquals("87,63 m", formatRest(null, 87.63))
        assertEquals("–", formatRest(null, null))
    }

    @Test
    fun `Preis wird deutsch mit Euro formatiert`() {
        assertEquals("12,99 €", formatPrice("12,99"))
        assertEquals("12,99 €", formatPrice("12.99"))
        assertEquals("12,99 €", formatPrice("12,99 €"))
        assertEquals("12,99 €", formatPrice("EUR 12.99"))
        assertEquals("12,00 €", formatPrice("12"))
        assertEquals("1.299,00 €", formatPrice("1.299,00"))
    }

    @Test
    fun `Preis bleibt bei leerem oder unlesbarem Wert`() {
        assertEquals("–", formatPrice(""))
        assertEquals("–", formatPrice("   "))
        assertEquals("k. A.", formatPrice("k. A."))
    }

    @Test
    fun `Geschwindigkeit mit Einheit`() {
        assertEquals("50 mm/s", formatSpeed(50))
        assertEquals("–", formatSpeed(null))
    }

    @Test
    fun `Geschwindigkeit mit HS-Werten in Klammern`() {
        assertEquals(
            "150 (250) mm/s – 180 (300) mm/s",
            formatPrintSpeed(150, 180, 250, 300),
        )
    }

    @Test
    fun `Geschwindigkeit ohne HS-Werte bleibt einfach`() {
        assertEquals("150 – 180 mm/s", formatPrintSpeed(150, 180, null, null))
    }

    @Test
    fun `Geschwindigkeit mit nur einem HS-Wert`() {
        assertEquals(
            "150 (250) mm/s – 180 mm/s",
            formatPrintSpeed(150, 180, 250, null),
        )
        assertEquals(
            "150 mm/s – 180 (300) mm/s",
            formatPrintSpeed(150, 180, null, 300),
        )
    }

    @Test
    fun `Geschwindigkeit ohne Werte`() {
        assertEquals("–", formatPrintSpeed(null, null, null, null))
    }
}
