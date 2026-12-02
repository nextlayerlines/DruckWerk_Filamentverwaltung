package de.druckwerk.filament.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun `als Datum gespeicherte Preise werden zurueckgelesen`() {
        // „7.04“ wurde von Sheets als 7. April gespeichert.
        assertEquals("7,04 €", formatPrice("Tue Apr 07 2026 00:00:00 GMT+0200 (CEST)"))
        assertEquals("7,04 €", formatPrice("2026-04-07"))
        assertEquals("7,04 €", formatPrice("07.04.2026"))
        assertEquals("7,04 €", formatPrice("4/7/2026"))
        // „12.11“ wurde zum 12. November.
        assertEquals("12,11 €", formatPrice("2026-11-12"))
        assertEquals("12,11 €", formatPrice("12.11.2026"))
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

    @Test
    fun `Transparenz wird als AARRGGBB gelesen und geschrieben`() {
        val color = parseHexColor("#80FF0000")
        assertEquals(0x80 / 255f, color?.alpha ?: 0f, 0.001f)
        assertEquals("#80FF0000", formatHexColor(color!!))
        assertEquals("#FF0000", formatHexColor(parseHexColor("#FF0000")!!))
    }

    @Test
    fun `Verlauf aus zwei oder drei Farben`() {
        val two = parseHexColors("#FF0000, #0000FF")
        assertEquals(2, two.size)
        assertEquals("#FF0000, #0000FF", formatHexColors(two))

        val three = parseHexColors("#FF0000;#00FF00/#0000FF")
        assertEquals(3, three.size)
        assertEquals("#FF0000, #00FF00, #0000FF", formatHexColors(three))
    }

    @Test
    fun `Verlauf wird nur mit ein bis drei gueltigen Farben akzeptiert`() {
        assertTrue(isValidColorValue("#FF0000"))
        assertTrue(isValidColorValue("#FF0000, #0000FF"))
        assertTrue(isValidColorValue("#FF0000, #00FF00, #0000FF"))
        assertFalse(isValidColorValue(""))
        assertFalse(isValidColorValue("#FF0000, #00FF00, #0000FF, #FFFFFF"))
        assertFalse(isValidColorValue("#FF0000, kaputt"))
        assertFalse(isValidColorValue("#12345"))
    }

    @Test
    fun `Marmor wird als Grund- und Akzentfarbe gelesen und geschrieben`() {
        val hex = "marmor:#F5F5F5, #333333@60"
        assertEquals(ColorValueMode.MARBLE, colorValueMode(hex))
        val colors = parseHexColors(hex)
        assertEquals(2, colors.size)
        assertEquals("#F5F5F5", formatHexColor(colors[0]))
        assertEquals("#333333", formatHexColor(colors[1]))
        assertEquals(hex, formatMarbleColors(colors[0], colors[1], 0.6f))
        assertTrue(isValidColorValue(hex))
        assertEquals(0.6f, parseMarbleIntensity(hex), 0.001f)
    }

    @Test
    fun `Marmor ohne Staerke nutzt den Standardwert`() {
        val old = "marmor:#F5F5F5, #333333"
        assertEquals(0.5f, parseMarbleIntensity(old), 0.001f)
        assertTrue(isValidColorValue(old))
    }

    @Test
    fun `Marmor braucht genau zwei Farben`() {
        assertTrue(isValidColorValue("MARMOR:#FFFFFF, #000000"))
        assertFalse(isValidColorValue("marmor:#FFFFFF"))
        assertFalse(isValidColorValue("marmor:#FFFFFF, #000000, #FF0000"))
        assertFalse(isValidColorValue("marmor:#FFFFFF, kaputt"))
        assertEquals(ColorValueMode.SOLID, colorValueMode(""))
    }

    @Test
    fun `Akzentstaerke muss zwischen null und hundert liegen`() {
        assertTrue(isValidColorValue("marmor:#FFFFFF, #000000@0"))
        assertTrue(isValidColorValue("marmor:#FFFFFF, #000000@100%"))
        assertFalse(isValidColorValue("marmor:#FFFFFF, #000000@101"))
        assertFalse(isValidColorValue("marmor:#FFFFFF, #000000@-1"))
        assertFalse(isValidColorValue("marmor:#FFFFFF, #000000@kaputt"))
        assertFalse(isValidColorValue("#FFFFFF@50"))
    }

    @Test
    fun `Marmor mit Transparenz nutzt die Grundfarbe fuer Sortierung`() {
        val hex = "marmor:#80FFFFFF, #33111111"
        assertTrue(hasTransparency(hex))
        assertEquals(0x80 / 255f, parseHexColor(hex)?.alpha ?: 0f, 0.001f)
        val rgb = hexToRgb(hex)
        assertEquals(255, rgb?.get(0))
        assertEquals(255, rgb?.get(1))
        assertEquals(255, rgb?.get(2))
    }
}
