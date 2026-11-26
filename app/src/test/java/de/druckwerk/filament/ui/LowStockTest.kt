package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LowStockTest {

    private val spool = Spool(
        id = "ID0042",
        material = "PLA",
        color = "Schwarz",
        spoolWeight = 200,
        fillWeight = 1000,
        measuredWeight = 400,
    )

    @Test
    fun `Restanteil wird aus dem Fuellgewicht berechnet`() {
        assertEquals(0.2, spool.restRatio() ?: 0.0, 0.0001)
    }

    @Test
    fun `ohne Fuellgewicht gelten 1000 g`() {
        val withoutFill = spool.copy(fillWeight = null, measuredWeight = 300)
        assertEquals(0.1, withoutFill.restRatio() ?: 0.0, 0.0001)
        assertTrue(withoutFill.isLowStock())
    }

    @Test
    fun `ohne Messwert gibt es keinen Anteil`() {
        val unknown = spool.copy(measuredWeight = null, remainingWeight = null)
        assertNull(unknown.restRatio())
        assertFalse(unknown.isLowStock())
    }

    @Test
    fun `genau 20 Prozent gilt als fast leer`() {
        assertTrue(spool.isLowStock())
    }

    @Test
    fun `darueber gilt nicht als fast leer`() {
        assertFalse(spool.copy(measuredWeight = 401).isLowStock())
    }

    @Test
    fun `Einkaufsliste nennt die leerste Spule zuerst`() {
        val fifty = spool.copy(id = "ID0001", measuredWeight = 250)
        val twenty = spool.copy(id = "ID0002", measuredWeight = 220)
        val text = shoppingListText(listOf(fifty, twenty))
        assertTrue(text.startsWith("Filament nachbestellen:"))
        assertTrue(text.contains("20 g Rest (ID0002)"))
        assertTrue(text.indexOf("ID0002") < text.indexOf("ID0001"))
    }
}
