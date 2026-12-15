package de.druckwerk.filament

import de.druckwerk.filament.data.UiTextScale
import org.junit.Assert.assertEquals
import org.junit.Test

class UiTextScaleTest {

    @Test
    fun `Standard entspricht der Systemschrift`() {
        assertEquals(1f, UiTextScale.scale(UiTextScale.DEFAULT_PERCENT), 0f)
    }

    @Test
    fun `Prozentwerte werden auf den Faktor umgerechnet`() {
        assertEquals(0.8f, UiTextScale.scale(80), 0f)
        assertEquals(0.9f, UiTextScale.scale(90), 0f)
        assertEquals(1.5f, UiTextScale.scale(150), 0f)
    }

    @Test
    fun `Werte ausserhalb des Bereichs werden begrenzt`() {
        assertEquals(80, UiTextScale.normalize(0))
        assertEquals(150, UiTextScale.normalize(400))
    }

    @Test
    fun `Werte runden auf volle fuenf Prozent`() {
        assertEquals(85, UiTextScale.normalize(83))
        assertEquals(80, UiTextScale.normalize(82))
        assertEquals(100, UiTextScale.normalize(101))
    }

    @Test
    fun `Beschriftung zeigt Prozent`() {
        assertEquals("90 %", UiTextScale.label(90))
    }
}
