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
    fun `handwritten seven read as t is a seven`() {
        assertEquals(listOf("ID0007"), SpoolIdParser.fromText("IDOOOT"))
        assertEquals(listOf("ID0007"), SpoolIdParser.fromText("ID000T"))
    }

    @Test
    fun `trailing seven is not dropped to id0000`() {
        // OCR liest nur "ID000" – daraus darf keine ID0000 werden.
        assertTrue(SpoolIdParser.fromText("ID000").isEmpty())
        assertTrue(SpoolIdParser.fromText("IDOOO").isEmpty())
        assertTrue(SpoolIdParser.fromText("ID0000").isEmpty())
        assertTrue(SpoolIdParser.fromText("IDOOOO").isEmpty())
    }

    @Test
    fun `unknown character resolves to a single known id`() {
        val known = setOf("ID0007")
        val isKnown: (String) -> Boolean = { it in known }
        // "V" ist keine bekannte Ziffer – über die vorhandenen IDs wird daraus
        // eindeutig die 7.
        assertEquals(listOf("ID0007"), SpoolIdParser.fromText("IDOOOV", isKnown))
        // Ohne bekannte IDs bleibt der Treffer unsicher und wird verworfen.
        assertTrue(SpoolIdParser.fromText("IDOOOV").isEmpty())
        // Viele mögliche IDs → keine eindeutige Auflösung.
        assertTrue(SpoolIdParser.fromText("IDOOOV", { true }).isEmpty())
    }

    @Test
    fun `short handwritten id is completed`() {
        assertEquals(listOf("ID0001"), SpoolIdParser.fromText("ID 1"))
        assertEquals(listOf("ID0001"), SpoolIdParser.fromText("id:1"))
        assertEquals(listOf("ID0012"), SpoolIdParser.fromText("I.D. 12"))
    }

    @Test
    fun `digits separated by spaces are joined`() {
        assertEquals(listOf("ID0420"), SpoolIdParser.fromText("ID 0 4 2 0"))
        assertEquals(listOf("ID0420"), SpoolIdParser.fromText("ID-042-0"))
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
    fun `label without id prefix is recognized as bare line`() {
        assertEquals("ID0007", SpoolIdParser.fromBareLine("0007"))
        assertEquals("ID0007", SpoolIdParser.fromBareLine(" 0007. "))
        assertEquals("ID0420", SpoolIdParser.fromBareLine("420"))
        assertNull(SpoolIdParser.fromBareLine("7"))
        assertNull(SpoolIdParser.fromBareLine("ID0007"))
        assertNull(SpoolIdParser.fromBareLine("1,75"))
        assertNull(SpoolIdParser.fromBareLine("210 °C"))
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
