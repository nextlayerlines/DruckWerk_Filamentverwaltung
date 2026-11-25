package de.druckwerk.filament.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HandwritingIdRecognizerTest {

    private val inventory = setOf("ID0001", "ID0006", "ID0007", "ID0008", "ID0009")

    private fun scores(vararg perDigit: DoubleArray) = arrayOf(*perDigit)

    @Test
    fun `chooses the known id with the smallest distance`() {
        val perGlyph = scores(
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 0.2, 2.0, 2.0),
        )

        assertEquals("ID0007", HandwritingIdRecognizer.chooseKnownId(perGlyph) { it in inventory })
    }

    @Test
    fun `prefers a close known id over an unknown one`() {
        // Beste Kombination wäre 0004 (unbekannt); die 7 ist etwas schlechter,
        // aber vorhanden und muss deshalb gewinnen.
        val perGlyph = scores(
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(2.0, 2.0, 2.0, 2.0, 0.05, 2.0, 2.0, 0.6, 2.0, 2.0),
        )

        assertEquals("ID0007", HandwritingIdRecognizer.chooseKnownId(perGlyph) { it in inventory })
    }

    @Test
    fun `returns nothing when no combination is known`() {
        val perGlyph = scores(
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(0.1, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0),
            doubleArrayOf(2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 0.2, 2.0, 2.0),
        )

        assertNull(HandwritingIdRecognizer.chooseKnownId(perGlyph) { false })
    }

    @Test
    fun `pads short digit strings to a four digit id`() {
        assertEquals("ID0007", HandwritingIdRecognizer.padId("7"))
        assertEquals("ID0007", HandwritingIdRecognizer.padId("07"))
        assertEquals("ID0012", HandwritingIdRecognizer.padId("12"))
        assertEquals("ID1234", HandwritingIdRecognizer.padId("1234"))
    }

    @Test
    fun `rejects empty and all zero bodies`() {
        assertNull(HandwritingIdRecognizer.padId(""))
        assertNull(HandwritingIdRecognizer.padId("0"))
        assertNull(HandwritingIdRecognizer.padId("0000"))
        assertNull(HandwritingIdRecognizer.padId("000000"))
    }
}
