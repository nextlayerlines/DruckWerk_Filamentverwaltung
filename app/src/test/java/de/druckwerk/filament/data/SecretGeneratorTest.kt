package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretGeneratorTest {

    @Test
    fun `Secret hat Standardlaenge und nur URL-sichere Zeichen`() {
        val secret = SecretGenerator.generate()

        assertEquals(SecretGenerator.DEFAULT_LENGTH, secret.length)
        assertTrue(secret.all { it in SecretGenerator.ALLOWED_CHARACTERS })
    }

    @Test
    fun `Secret ist zufaellig`() {
        val first = SecretGenerator.generate()
        val second = SecretGenerator.generate()

        assertTrue(first != second)
    }

    @Test
    fun `Laenge laesst sich waehlen und wird nach unten begrenzt`() {
        assertEquals(12, SecretGenerator.generate(12).length)
        assertEquals(8, SecretGenerator.generate(1).length)
    }
}
