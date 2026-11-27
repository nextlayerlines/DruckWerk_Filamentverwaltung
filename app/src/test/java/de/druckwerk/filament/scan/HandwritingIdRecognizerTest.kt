package de.druckwerk.filament.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class HandwritingIdRecognizerTest {

    private val inventory = setOf("ID0001", "ID0006", "ID0007", "ID0008", "ID0009")

    private val noise = DoubleArray(10) { 2.0 }

    private fun glyph(best: Int, bestScore: Double = 0.1, rest: Double = 2.0) =
        DoubleArray(10) { if (it == best) bestScore else rest }

    // ---- Entscheidung ---------------------------------------------------------

    @Test
    fun `chooses the known id with the smallest distance`() {
        val perGlyph = arrayOf(noise, noise, glyph(0), glyph(0), glyph(0), glyph(7))

        assertEquals("ID0007", HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory))
    }

    @Test
    fun `recognises an id without the printed prefix`() {
        val perGlyph = arrayOf(glyph(0), glyph(0), glyph(0), glyph(7))

        assertEquals("ID0007", HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory))
    }

    @Test
    fun `skips a partially visible prefix`() {
        val perGlyph = arrayOf(noise, glyph(0), glyph(0), glyph(0), glyph(7))

        assertEquals("ID0007", HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory))
    }

    @Test
    fun `prefers a known id over an unknown one`() {
        // Beste Kombination wäre 0004 (unbekannt); die 7 ist etwas schlechter,
        // aber vorhanden und muss deshalb gewinnen.
        val last = glyph(4, 0.05).also { it[7] = 0.6 }
        val perGlyph = arrayOf(noise, noise, glyph(0), glyph(0), glyph(0), last)

        assertEquals("ID0007", HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory))
    }

    @Test
    fun `returns nothing when no id is known`() {
        val perGlyph = arrayOf(glyph(0), glyph(0), glyph(0), glyph(7))

        assertNull(HandwritingIdRecognizer.chooseKnownId(perGlyph, emptySet()))
    }

    @Test
    fun `returns nothing for uniform noise`() {
        val perGlyph = Array(5) { noise }

        assertNull(HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory))
    }

    @Test
    fun `returns nothing when the match is too far away`() {
        val weak = glyph(0, bestScore = 2.4)
        val perGlyph = arrayOf(noise, noise, weak, weak, weak, weak)

        assertNull(HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory))
    }

    @Test
    fun `strict mode rejects a mediocre match`() {
        // Mittelmäßiger Treffer: im lockeren Modus gültig, bei leerer Fläche
        // (strict) aber zu unsicher.
        val perGlyph = arrayOf(
            glyph(0, 1.4, 1.8),
            glyph(0, 1.4, 1.8),
            glyph(0, 1.4, 1.8),
            glyph(7, 1.4, 1.8),
        )

        assertNull(HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory, strict = true))
    }

    @Test
    fun `strict mode accepts a very good match`() {
        val perGlyph = arrayOf(
            glyph(0, 0.8, 1.5),
            glyph(0, 0.8, 1.5),
            glyph(0, 0.8, 1.5),
            glyph(7, 0.8, 1.5),
        )

        assertEquals(
            "ID0007",
            HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory, strict = true),
        )
    }

    @Test
    fun `accepts a mediocre match`() {
        val perGlyph = arrayOf(
            glyph(0, 1.4, 2.5),
            glyph(0, 1.4, 2.5),
            glyph(0, 1.4, 2.5),
            glyph(7, 1.4, 2.5),
        )

        assertEquals("ID0007", HandwritingIdRecognizer.chooseKnownId(perGlyph, inventory))
    }

    @Test
    fun `extracts the digit part of an id`() {
        assertEquals("0007", HandwritingIdRecognizer.idDigits("ID0007"))
        assertEquals("0007", HandwritingIdRecognizer.idDigits("id0007"))
        assertEquals("0007", HandwritingIdRecognizer.idDigits("0007"))
        assertEquals("00057", HandwritingIdRecognizer.idDigits("ID00057"))
    }

    @Test
    fun `rejects invalid id bodies`() {
        assertNull(HandwritingIdRecognizer.idDigits("ID"))
        assertNull(HandwritingIdRecognizer.idDigits("ID0000"))
        assertNull(HandwritingIdRecognizer.idDigits("ID00X7"))
        assertNull(HandwritingIdRecognizer.idDigits("ID0000000"))
    }

    // ---- Segmentierung --------------------------------------------------------

    private class Ink(val width: Int, val height: Int) {
        val pixels = BooleanArray(width * height)

        fun rect(left: Int, top: Int, right: Int, bottom: Int) {
            for (y in top..bottom) {
                for (x in left..right) pixels[y * width + x] = true
            }
        }

        fun stroke(x0: Int, y0: Int, x1: Int, y1: Int, thickness: Int) {
            val steps = max(abs(x1 - x0), abs(y1 - y0)) + 1
            for (i in 0..steps) {
                val x = x0 + (x1 - x0) * i / steps
                val y = y0 + (y1 - y0) * i / steps
                rect(x - thickness / 2, y - thickness / 2, x + thickness / 2, y + thickness / 2)
            }
        }
    }

    private fun zero(ink: Ink, x: Int) {
        ink.rect(x, 25, x + 29, 29)
        ink.rect(x, 91, x + 29, 95)
        ink.rect(x, 25, x + 4, 95)
        ink.rect(x + 25, 25, x + 29, 95)
    }

    private fun letterD(ink: Ink, x: Int) {
        ink.rect(x, 25, x + 4, 95)
        ink.rect(x, 25, x + 31, 29)
        ink.rect(x, 91, x + 31, 95)
        ink.rect(x + 27, 25, x + 31, 95)
    }

    private fun seven(ink: Ink, x: Int) {
        ink.rect(x, 25, x + 40, 31)
        ink.stroke(x + 37, 28, x + 5, 95, 6)
    }

    @Test
    fun `detached crossbar belongs to the seven`() {
        val ink = Ink(420, 120)
        ink.rect(20, 25, 24, 95)
        letterD(ink, 40)
        zero(ink, 95)
        zero(ink, 140)
        zero(ink, 185)
        seven(ink, 235)
        // Querstrich zwischen der letzten 0 und der 7, ohne beide zu berühren.
        ink.rect(218, 58, 248, 63)

        val boxes = HandwritingIdRecognizer.glyphBoxes(ink.pixels, ink.width, ink.height)

        assertNotNull(boxes)
        assertEquals(6, boxes!!.size)
        val last = boxes.last()
        assertEquals(218, last[0])
        assertEquals(275, last[2])
    }

    @Test
    fun `merges strokes that overlap horizontally`() {
        val ink = Ink(200, 120)
        ink.rect(60, 25, 65, 95)
        ink.stroke(58, 72, 95, 25, 6)
        ink.rect(40, 88, 100, 94)

        val boxes = HandwritingIdRecognizer.glyphBoxes(ink.pixels, ink.width, ink.height)

        assertNotNull(boxes)
        assertEquals(1, boxes!!.size)
    }

    @Test
    fun `attaches a detached stroke to the nearest digit`() {
        val ink = Ink(200, 120)
        ink.rect(60, 25, 65, 95)
        ink.rect(30, 55, 55, 60)

        val boxes = HandwritingIdRecognizer.glyphBoxes(ink.pixels, ink.width, ink.height)

        assertNotNull(boxes)
        assertEquals(1, boxes!!.size)
    }
}
