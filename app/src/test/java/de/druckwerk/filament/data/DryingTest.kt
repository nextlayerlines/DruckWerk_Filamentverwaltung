package de.druckwerk.filament.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DryingTest {

    private val today = LocalDate.of(2026, 11, 28)

    @Test
    fun `Intervall richtet sich nach der Materialfamilie`() {
        val intervals = DryingIntervals()
        assertEquals(120, intervals.daysFor("PLA"))
        assertEquals(60, intervals.daysFor("PETG"))
        assertEquals(30, intervals.daysFor("TPU"))
        assertEquals(30, intervals.daysFor("TPE"))
        assertEquals(60, intervals.daysFor("ABS"))
        assertEquals(60, intervals.daysFor("ABS+"))
        assertEquals(60, intervals.daysFor("ASA"))
        assertEquals(30, intervals.daysFor("PC"))
        assertEquals(14, intervals.daysFor("PVA"))
        assertEquals(14, intervals.daysFor("PA-CF"))
        assertEquals(14, intervals.daysFor("Nylon"))
        assertEquals(90, intervals.daysFor("HIPS"))
    }

    @Test
    fun `Intervalle werden auf sinnvolle Werte begrenzt`() {
        val normalized = DryingIntervals(pla = 0, petg = 99999).normalized()
        assertEquals(DryingIntervals.MIN_DAYS, normalized.pla)
        assertEquals(DryingIntervals.MAX_DAYS, normalized.petg)
    }

    @Test
    fun `neue Materialien haben eigene Intervalle`() {
        val intervals = DryingIntervals(abs = 11, asa = 12, pc = 13, pva = 14)
        assertEquals(11, intervals.daysFor("ABS"))
        assertEquals(12, intervals.daysFor("ASA"))
        assertEquals(13, intervals.daysFor("PC"))
        assertEquals(14, intervals.daysFor("PVA"))
    }

    @Test
    fun `Datum wird aus ISO und deutscher Schreibweise gelesen`() {
        assertEquals(LocalDate.of(2026, 11, 28), parseIsoDate("2026-11-28"))
        assertNull(parseIsoDate("28.11.2026"))
        assertNull(parseIsoDate(""))
        assertEquals("2026-11-28", normalizeDateInput("28.11.2026"))
        assertEquals("2026-11-28", normalizeDateInput("2026-11-28"))
        assertEquals("", normalizeDateInput("  "))
        assertNull(normalizeDateInput("kein Datum"))
        assertEquals("28.11.2026", formatIsoDate("2026-11-28"))
    }

    @Test
    fun `ohne Datum ist nichts faellig`() {
        val spool = Spool(id = "ID0001", material = "PLA")
        assertNull(spool.daysSinceDried(today))
        assertFalse(spool.dryingDue(today, DryingIntervals()))
        assertEquals("Nicht erfasst", spool.dryingStatusLabel(today, DryingIntervals()))
    }

    @Test
    fun `Spule wird nach Ablauf des Intervalls faellig`() {
        val intervals = DryingIntervals()
        val due = Spool(id = "ID0001", material = "PLA", lastDried = "2026-05-01")
        val fresh = Spool(id = "ID0002", material = "PLA", lastDried = "2026-11-20")

        assertTrue(due.dryingDue(today, intervals))
        assertFalse(fresh.dryingDue(today, intervals))
        assertEquals("Trocknen fällig", due.dryingStatusLabel(today, intervals))
        assertEquals("Noch 112 Tage", fresh.dryingStatusLabel(today, intervals))
    }

    @Test
    fun `eigenes Intervall wird beruecksichtigt`() {
        val spool = Spool(id = "ID0001", material = "PETG", lastDried = "2026-10-01")
        assertFalse(spool.dryingDue(today, DryingIntervals(petg = 90)))
        assertTrue(spool.dryingDue(today, DryingIntervals(petg = 30)))
    }

    @Test
    fun `Trocknungsempfehlung richtet sich nach dem Material`() {
        assertEquals(DryingRecommendation(45, 4.0), dryingRecommendation("PLA"))
        assertEquals(DryingRecommendation(65, 4.0), dryingRecommendation("PETG"))
        assertEquals(DryingRecommendation(50, 4.0), dryingRecommendation("TPU"))
        assertEquals(DryingRecommendation(80, 6.0), dryingRecommendation("PC"))
        assertEquals(DryingRecommendation(80, 8.0), dryingRecommendation("PA-CF"))
        assertEquals(DryingRecommendation(50, 4.0), dryingRecommendation("Unbekannt"))
        assertEquals(DryingRecommendation(45, 4.0), dryingRecommendation(" pla matt "))
    }

    @Test
    fun `Dauer wird ohne unnoetige Nachkommastellen angezeigt`() {
        assertEquals("4 h", formatDryingDuration(4.0))
        assertEquals("6,5 h", formatDryingDuration(6.5))
        assertEquals("–", formatDryingDuration(null))
    }
}
