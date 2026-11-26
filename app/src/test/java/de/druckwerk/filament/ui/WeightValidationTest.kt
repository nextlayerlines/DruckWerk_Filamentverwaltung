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
        // 215 g Leerspule + 1000 g Füllgewicht + 50 g Toleranz = 1265 g
        val noPrevious = spool.copy(measuredWeight = null)
        val result = checkMeasuredWeight(noPrevious, 1266)
        assertTrue(result is WeightCheck.Warn)
        assertTrue((result as WeightCheck.Warn).message.contains("vollen Spule"))
        assertEquals(WeightCheck.Ok, checkMeasuredWeight(noPrevious, 1265))
    }

    @Test
    fun `Toleranz ist bei grossen Spulen auf 50 g begrenzt`() {
        assertEquals(50, weightTolerance(1100))
        assertEquals(50, weightTolerance(5000))
        assertEquals(20, weightTolerance(200))
    }

    @Test
    fun `ohne Fuellgewicht werden 1000 g angesetzt`() {
        val withoutFill = spool.copy(fillWeight = null, measuredWeight = null)
        val full = expectedFullWeight(withoutFill)
        assertEquals(1215, full?.total)
        assertEquals(1000, full?.fill)
        assertTrue(checkMeasuredWeight(withoutFill, 1266) is WeightCheck.Warn)
        assertEquals(WeightCheck.Ok, checkMeasuredWeight(withoutFill, 1265))
    }

    @Test
    fun `die 1000 g gelten auch bei grossem bisherigem Messwert`() {
        val big = spool.copy(fillWeight = null, measuredWeight = 2200)
        assertEquals(1215, expectedFullWeight(big)?.total)
        assertTrue(checkMeasuredWeight(big, 2300) is WeightCheck.Warn)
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
