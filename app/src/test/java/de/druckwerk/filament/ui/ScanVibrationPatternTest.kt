package de.druckwerk.filament.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ScanVibrationPatternTest {

    @Test
    fun `Fehlermuster unterscheidet sich vom Erfolgsmuster`() {
        val success = scanSuccessPattern()
        val failure = scanFailurePattern()

        assertFalse(success.contentEquals(failure))
        // Erfolg: ein Impuls, Fehler: zwei Impulse mit Pause dazwischen.
        assertEquals(2, success.size)
        assertEquals(4, failure.size)
    }
}
