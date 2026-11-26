package de.druckwerk.filament.ui

import de.druckwerk.filament.data.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightValidationTest {

    private val spool = Spool(
        id = "ID0042",
        material = "PLA",
        color = "Schwarz",
        spoolWeight = 215,
        fillWeight = 1000,
        measuredWeight = 800,
    )

    @Test
    fun `plausibler Wert wird akzeptiert`() {
        assertEquals(WeightCheck.Ok, checkMeasuredWeight(spool, 700))
    }

    @Test
    fun `leere Eingabe wird nicht als Fehler gewertet`() {
        assertEquals(WeightCheck.Empty, checkMeasuredWeight(spool, null))
    }

    @Test
    fun `null oder negativ fordert zum Loeschen auf`() {
        assertEquals(WeightCheck.Delete, checkMeasuredWeight(spool, 0))
        assertEquals(WeightCheck.Delete, checkMeasuredWeight(spool, -5))
    }

    @Test
    fun `Wert unter der leeren Spule wird gemeldet`() {
        val result = checkMeasuredWeight(spool, 150)
        assertTrue(result is WeightCheck.Warn)
        assertTrue((result as WeightCheck.Warn).message.contains("leeren Spule"))
    }

    @Test
    fun `Wert ueber der vollen Spule wird gemeldet`() {
        // 215 g Leerspule + 1000 g Füllgewicht + 100 g Toleranz = 1315 g
        val noPrevious = spool.copy(measuredWeight = null)
        assertTrue(checkMeasuredWeight(noPrevious, 1320) is WeightCheck.Warn)
        assertEquals(WeightCheck.Ok, checkMeasuredWeight(noPrevious, 1315))
    }

    @Test
    fun `hoeherer Wert als bisher wird gemeldet`() {
        val result = checkMeasuredWeight(spool, 900)
        assertTrue(result is WeightCheck.Warn)
        assertTrue((result as WeightCheck.Warn).message.contains("bisherige"))
    }

    @Test
    fun `kleine Messabweichung nach oben ist erlaubt`() {
        assertEquals(WeightCheck.Ok, checkMeasuredWeight(spool, 850))
    }

    @Test
    fun `unplausibel hoher Wert ohne Fuellgewicht wird gemeldet`() {
        val withoutFill = spool.copy(fillWeight = null, measuredWeight = null)
        val result = checkMeasuredWeight(withoutFill, 12_000)
        assertTrue(result is WeightCheck.Warn)
        assertTrue((result as WeightCheck.Warn).message.contains("ungewöhnlich hoch"))
    }
}
