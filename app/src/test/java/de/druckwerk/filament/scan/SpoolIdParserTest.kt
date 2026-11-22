package de.druckwerk.filament.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpoolIdParserTest {

    @Test
    fun `printed id is recognized`() {
        assertEquals(listOf("ID0001"), SpoolIdParser.fromText("Spool ID #: ID0001"))
    }

    @Test
    fun `id with space is recognized`() {
        assertEquals(listOf("ID0001"), SpoolIdParser.fromText("ID 0001"))
    }

    @Test
    fun `ocr confusions are corrected`() {
        assertEquals(listOf("ID0001"), SpoolIdParser.fromText("IDOOO1"))
        assertEquals(listOf("ID0001"), SpoolIdParser.fromText("1D0001"))
        assertEquals(listOf("ID0001"), SpoolIdParser.fromText("I D 0 0 0 1"))
    }

    @Test
    fun `numbers without id prefix are ignored in ocr text`() {
        assertTrue(SpoolIdParser.fromText("Düse 210 °C, Rest 360 g").isEmpty())
        assertTrue(SpoolIdParser.fromText("PLA-00001").isEmpty())
    }

    @Test
    fun `barcode with plain digits is accepted`() {
        assertEquals("ID0001", SpoolIdParser.fromBarcode("0001"))
        assertEquals("ID0001", SpoolIdParser.fromBarcode("ID0001"))
        assertEquals("ID0001", SpoolIdParser.fromBarcode("id 0001"))
    }

    @Test
    fun `manual input is normalized`() {
        assertEquals("ID0001", SpoolIdParser.normalizeManual("1"))
        assertEquals("ID0012", SpoolIdParser.normalizeManual("id 12"))
        assertEquals("ID0001", SpoolIdParser.normalizeManual("ID0001"))
        assertNull(SpoolIdParser.normalizeManual("abc"))
        assertNull(SpoolIdParser.normalizeManual(""))
    }
}
