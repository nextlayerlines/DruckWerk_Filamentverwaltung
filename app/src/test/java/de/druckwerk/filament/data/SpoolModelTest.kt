package de.druckwerk.filament.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpoolModelTest {

    @Test
    fun `Sperre laesst sich optimistisch setzen und wieder aufheben`() {
        val spool = Spool(id = "ID0001")

        assertTrue(spool.withFields(mapOf("locked" to "true")).locked)
        assertTrue(spool.withFields(mapOf("locked" to "TRUE")).locked)
        assertTrue(spool.withFields(mapOf("locked" to "Ja")).locked)
        assertFalse(spool.withFields(mapOf("locked" to "false")).locked)
        assertFalse(spool.withFields(mapOf("locked" to "Nein")).locked)
    }

    @Test
    fun `toFields enthaelt den Sperrstatus`() {
        assertTrue(Spool(id = "ID0001", locked = true).toFields()["locked"] == "true")
        assertTrue(Spool(id = "ID0002").toFields()["locked"] == "false")
    }
}
