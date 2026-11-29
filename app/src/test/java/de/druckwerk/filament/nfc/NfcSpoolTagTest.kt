package de.druckwerk.filament.nfc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NfcSpoolTagTest {

    @Test
    fun `Text fuer den Tag enthaelt Praefix, ID und Klammer`() {
        assertEquals("DruckWerk(ID0041)", NfcSpoolTag.payload("ID0041"))
    }

    @Test
    fun `ID wird gross geschrieben`() {
        assertEquals("DruckWerk(ID0041)", NfcSpoolTag.payload(" id0041 "))
    }

    @Test
    fun `eigener Text wird gelesen`() {
        assertEquals("ID0041", NfcSpoolTag.parse("DruckWerk(ID0041)"))
    }

    @Test
    fun `Praefix ist unabhaengig von Gross- und Kleinschreibung`() {
        assertEquals("ID0041", NfcSpoolTag.parse("druckwerk(id0041)"))
    }

    @Test
    fun `kurze Zahl wird ergaenzt`() {
        assertEquals("ID0041", NfcSpoolTag.parse("DruckWerk(41)"))
    }

    @Test
    fun `frueheres Format wird weiterhin gelesen`() {
        assertEquals("ID0041", NfcSpoolTag.parse("DruckWerk - ID0041"))
        assertEquals("ID0041", NfcSpoolTag.parse("druckwerk - 41"))
    }

    @Test
    fun `nackte ID wird akzeptiert`() {
        assertEquals("ID0041", NfcSpoolTag.parse("ID0041"))
    }

    @Test
    fun `nackte Zahl wird akzeptiert`() {
        assertEquals("ID0041", NfcSpoolTag.parse("0041"))
    }

    @Test
    fun `fremder Text ergibt keine ID`() {
        assertNull(NfcSpoolTag.parse("Hallo Welt"))
        assertNull(NfcSpoolTag.parse("https://example.com/ID0041"))
        assertNull(NfcSpoolTag.parse("DruckWerk 2026"))
        assertNull(NfcSpoolTag.parse("DruckWerk(ID0041"))
    }

    @Test
    fun `leerer Text und Null ergeben keine ID`() {
        assertNull(NfcSpoolTag.parse(""))
        assertNull(NfcSpoolTag.parse("   "))
        assertNull(NfcSpoolTag.parse(null))
    }

    @Test
    fun `ungueltige ID null wird verworfen`() {
        assertNull(NfcSpoolTag.parse("DruckWerk(ID0000)"))
    }

    @Test
    fun `Schreiben und Lesen passt zusammen`() {
        val payload = NfcSpoolTag.payload("ID0070")
        assertEquals("DruckWerk(ID0070)", payload)
        assertEquals("ID0070", NfcSpoolTag.parse(payload))
    }
}
