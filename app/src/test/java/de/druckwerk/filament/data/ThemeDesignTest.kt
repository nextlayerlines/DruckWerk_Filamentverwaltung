package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeDesignTest {

    @Test
    fun gespeicherterWertFindetWiederDasDesign() {
        ThemeDesign.entries.forEach { design ->
            assertEquals(design, ThemeDesign.fromStorage(design.storageValue))
        }
    }

    @Test
    fun unbekannterWertFaelltAufBisherigesDesignZurueck() {
        assertEquals(ThemeDesign.PETROL_COPPER, ThemeDesign.fromStorage(null))
        assertEquals(ThemeDesign.PETROL_COPPER, ThemeDesign.fromStorage("gibt-es-nicht"))
    }
}
