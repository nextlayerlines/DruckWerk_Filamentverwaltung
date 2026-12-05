package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanVibrationTest {

    @Test
    fun `unbekannter oder fehlender Wert faellt auf Mittel zurueck`() {
        assertEquals(ScanVibration.MEDIUM, ScanVibration.fromStorage(null))
        assertEquals(ScanVibration.MEDIUM, ScanVibration.fromStorage("unbekannt"))
    }

    @Test
    fun `gespeicherte Werte werden gelesen`() {
        ScanVibration.entries.forEach { strength ->
            assertEquals(strength, ScanVibration.fromStorage(strength.storageValue))
        }
    }

    @Test
    fun `die drei Stufen werden nach oben staerker`() {
        assertTrue(ScanVibration.LIGHT.amplitude < ScanVibration.MEDIUM.amplitude)
        assertTrue(ScanVibration.MEDIUM.amplitude < ScanVibration.STRONG.amplitude)
    }
}
