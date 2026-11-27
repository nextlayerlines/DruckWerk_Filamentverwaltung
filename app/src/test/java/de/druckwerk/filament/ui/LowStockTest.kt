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
    fun `Schwelle laesst sich anpassen`() {
        val thirty = spool.copy(measuredWeight = 500) // 300 g Rest = 30 %
        assertFalse(thirty.isLowStock())
        assertTrue(thirty.isLowStock(lowStockRatio(30)))
        assertTrue(thirty.isLowStock(lowStockRatio(35)))
    }

    @Test
    fun `Einkaufsliste respektiert die Schwelle`() {
        val low = spool.copy(id = "ID0002", color = "Schwarz", measuredWeight = 400)
        val quarter = spool.copy(id = "ID0005", color = "Schwarz", measuredWeight = 450)
        val strict = shoppingListText(
            listOf(low),
            allSpools = listOf(low, quarter),
            threshold = lowStockRatio(20),
        )
        assertEquals("Filament nachbestellen:", strict)
        val relaxed = shoppingListText(
            listOf(low),
            allSpools = listOf(low, quarter),
            threshold = lowStockRatio(30),
        )
        assertTrue(relaxed.contains("ID0002"))
    }

    @Test
    fun `Einkaufsliste nennt die leerste Spule zuerst`() {
        val fifty = spool.copy(id = "ID0001", color = "Weiß", measuredWeight = 250)
        val twenty = spool.copy(id = "ID0002", color = "Schwarz", measuredWeight = 220)
        val text = shoppingListText(listOf(fifty, twenty))
        assertTrue(text.startsWith("Filament nachbestellen:"))
        assertTrue(text.contains("20 g Rest (ID0002)"))
        assertTrue(text.indexOf("ID0002") < text.indexOf("ID0001"))
    }

    @Test
    fun `Einkaufsliste ueberspringt Sorten mit Restbestand`() {
        val low = spool.copy(id = "ID0002", color = "Schwarz", measuredWeight = 220)
        val full = spool.copy(id = "ID0005", color = "Schwarz", measuredWeight = 900)
        val text = shoppingListText(listOf(low), allSpools = listOf(low, full))
        assertEquals("Filament nachbestellen:", text)
    }

    @Test
    fun `Einkaufsliste nennt identische Sorten nur einmal`() {
        val emptier = spool.copy(id = "ID0002", color = "Schwarz", measuredWeight = 220)
        val other = spool.copy(id = "ID0008", color = "Schwarz", measuredWeight = 300)
        val text = shoppingListText(listOf(emptier, other))
        assertTrue(text.contains("20 g Rest (ID0002)"))
        assertFalse(text.contains("ID0008"))
    }

    @Test
    fun `Einkaufsliste ignoriert Sorten mit unbekanntem Rest nicht`() {
        val low = spool.copy(id = "ID0002", color = "Schwarz", measuredWeight = 220)
        val unknown = spool.copy(
            id = "ID0009",
            color = "Schwarz",
            measuredWeight = null,
            remainingWeight = null,
        )
        val text = shoppingListText(listOf(low), allSpools = listOf(low, unknown))
        assertTrue(text.contains("20 g Rest (ID0002)"))
    }

    @Test
    fun `Einkaufsliste vergleicht Sorten ohne Ruecksicht auf Grossschreibung`() {
        val low = spool.copy(id = "ID0002", color = "Schwarz", measuredWeight = 220)
        val full = spool.copy(id = "ID0005", color = " schwarz ", measuredWeight = 900)
        val text = shoppingListText(listOf(low), allSpools = listOf(low, full))
        assertEquals("Filament nachbestellen:", text)
    }

    @Test
    fun `Einkaufsliste nennt Hersteller und weitere Angaben`() {
        val detailed = spool.copy(
            id = "ID0007",
            manufacturer = "Prusament",
            articleNumber = "PLA-SW-1K",
            location = "Werkstatt",
            shelf = "2",
            compartment = "B",
        )
        val text = shoppingListText(listOf(detailed))
        assertTrue(text.contains("Hersteller: Prusament"))
        assertTrue(text.contains("Art.-Nr.: PLA-SW-1K"))
        assertTrue(text.contains("Füllgewicht: 1000 g (Rest 20 %)"))
        assertTrue(text.contains("Lagerort: Werkstatt · Regal 2 · Fach B"))
    }

    @Test
    fun `Einkaufsliste laesst leere Angaben weg`() {
        val details = shoppingListDetails(spool)
        assertEquals("Füllgewicht: 1000 g (Rest 20 %)", details)
    }

    @Test
    fun `Einkaufsliste nutzt 1000 g ohne Fuellgewicht`() {
        val withoutFill = spool.copy(fillWeight = null, measuredWeight = 300)
        assertTrue(shoppingListDetails(withoutFill).contains("Füllgewicht: 1000 g (Rest 10 %)"))
    }

    @Test
    fun `Einkaufslisten-Schluessel bleibt bei gleicher Sorte gleich`() {
        val a = spool.copy(id = "ID0002", color = "Schwarz")
        val b = spool.copy(id = "ID0009", color = " schwarz ")
        assertEquals(a.shoppingEntryKey(), b.shoppingEntryKey())
    }

    @Test
    fun `Einkaufslisten-Schluessel nutzt sonst die Spool-ID`() {
        val withoutMaterial = spool.copy(id = "ID0005", material = "", color = "")
        assertEquals("id:id0005", withoutMaterial.shoppingEntryKey())
    }

    @Test
    fun `erledigte Eintraege fehlen im geteilten Text`() {
        val black = spool.copy(id = "ID0002", color = "Schwarz", measuredWeight = 220)
        val white = spool.copy(id = "ID0003", color = "Weiß", measuredWeight = 240)
        val entries = shoppingListSpools(listOf(black, white))
        val open = entries.filterNot { it.shoppingEntryKey() == black.shoppingEntryKey() }
        val text = shoppingListText(open)
        assertFalse(text.contains("ID0002"))
        assertTrue(text.contains("ID0003"))
    }
}
