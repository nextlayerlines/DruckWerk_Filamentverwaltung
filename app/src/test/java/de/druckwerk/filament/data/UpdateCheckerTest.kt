package de.druckwerk.filament.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `fuehrendes v wird entfernt`() {
        assertEquals("1.4.2", cleanVersion("v1.4.2"))
        assertEquals("1.4.2", cleanVersion("V1.4.2"))
        assertEquals("1.4.2", cleanVersion(" 1.4.2 "))
    }

    @Test
    fun `versionsnummer wird in Zahlen zerlegt`() {
        assertEquals(listOf(1, 4, 2), versionParts("v1.4.2"))
        assertEquals(listOf(1, 4, 2), versionParts("1.4.2-beta"))
        assertEquals(listOf(2), versionParts("2"))
    }

    @Test
    fun `neuere Version wird erkannt`() {
        assertTrue(isNewerVersion("1.4.3", "1.4.2"))
        assertTrue(isNewerVersion("1.5", "1.4.9"))
        assertTrue(isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(isNewerVersion("v1.4.3", "1.4.2"))
    }

    @Test
    fun `gleiche oder aeltere Version ist kein Update`() {
        assertFalse(isNewerVersion("1.4.2", "1.4.2"))
        assertFalse(isNewerVersion("v1.4.2", "1.4.2"))
        assertFalse(isNewerVersion("1.4.1", "1.4.2"))
        assertFalse(isNewerVersion("1.4", "1.4.0"))
    }

    @Test
    fun `automatische Pruefung ist bei deaktiviertem Schalter nie faellig`() {
        assertFalse(shouldAutoCheck(enabled = false, lastCheckMillis = 0, nowMillis = Long.MAX_VALUE))
    }

    @Test
    fun `automatische Pruefung ist nach einem Tag faellig`() {
        val now = 10_000_000_000L
        assertTrue(
            shouldAutoCheck(
                enabled = true,
                lastCheckMillis = now - AUTO_UPDATE_CHECK_INTERVAL_MILLIS,
                nowMillis = now,
            ),
        )
        assertTrue(
            shouldAutoCheck(
                enabled = true,
                lastCheckMillis = 0,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `automatische Pruefung ist vor Ablauf des Tages nicht faellig`() {
        val now = 10_000_000_000L
        assertFalse(
            shouldAutoCheck(
                enabled = true,
                lastCheckMillis = now - 60 * 60 * 1000,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun `release mit apk wird gelesen`() {
        val raw = """
            {
              "tag_name": "v1.4.3",
              "name": "1.4.3",
              "html_url": "https://example.test/release",
              "body": "Fehlerbehebungen",
              "published_at": "2026-01-01T00:00:00Z",
              "assets": [
                {"name": "app-release.apk", "browser_download_url": "https://example.test/app.apk"}
              ]
            }
        """.trimIndent()
        val release = json.decodeFromString<GitHubRelease>(raw)
        assertEquals("v1.4.3", release.tag_name)
        assertEquals(1, release.assets.size)
        assertEquals("https://example.test/app.apk", release.assets.single().browser_download_url)
    }

    @Test
    fun `unbekannte Felder werden ignoriert`() {
        val raw = """{"tag_name":"v2.0.0","neuesFeld":"egal"}"""
        val release = json.decodeFromString<GitHubRelease>(raw)
        assertEquals("v2.0.0", release.tag_name)
        assertTrue(release.assets.isEmpty())
    }
}
