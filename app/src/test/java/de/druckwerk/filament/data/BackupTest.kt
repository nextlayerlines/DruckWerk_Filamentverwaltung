package de.druckwerk.filament.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `Sicherung laesst sich schreiben und wieder lesen`() {
        val backup = AppBackup(
            profiles = listOf(
                TableProfile(
                    id = "a",
                    name = "Labor",
                    endpoint = "https://example.test/exec",
                    secret = "geheim",
                ),
            ),
            activeProfileId = "a",
            themeMode = ThemeMode.DARK.storageValue,
            themeDesign = ThemeDesign.NATUR.storageValue,
            startView = StartView.GRID.storageValue,
            cardResetColumns = 3,
            lowStockPercent = 30,
            showStats = false,
            detailSwipe = false,
            showShoppingList = false,
            showWatchlist = false,
            showBottomBar = false,
            showBottomBarItems = false,
            bottomBarReplacesOverflow = true,
            bottomBarSlots = listOf(
                BottomBarAction.WATCHLIST.storageValue,
                "",
                BottomBarAction.REFRESH.storageValue,
                BottomBarAction.HOME.storageValue,
            ),
            groupSameSpoolsWrite = false,
            groupSameSpoolsReadOnly = false,
            hiddenDataIssues = setOf("MISSING_PRICE", "MISSING_DENSITY"),
            scanVibration = ScanVibration.STRONG.storageValue,
            updateCheckEnabled = false,
            spoolSort = SpoolSort.REMAINING.storageValue,
        )
        val raw = json.encodeToString(backup)
        assertEquals(backup, json.decodeFromString<AppBackup>(raw))
    }

    @Test
    fun `unbekannte Felder aus neueren Versionen werden ignoriert`() {
        val raw = """
            {
              "schema": 1,
              "profiles": [{"id": "a", "name": "Werkstatt"}],
              "activeProfileId": "a",
              "neuesFeld": "wird ignoriert"
            }
        """.trimIndent()
        val backup = json.decodeFromString<AppBackup>(raw)
        assertEquals("a", backup.profiles.single().id)
        assertEquals(20, backup.lowStockPercent)
        assertEquals(true, backup.showStats)
        assertEquals(true, backup.detailSwipe)
        assertEquals(true, backup.showShoppingList)
        assertEquals(true, backup.showWatchlist)
        assertEquals(true, backup.showBottomBar)
        assertEquals(true, backup.showBottomBarItems)
        assertEquals(false, backup.bottomBarReplacesOverflow)
        assertEquals(BottomBarSlots.DEFAULT, backup.bottomBarSlots)
        assertEquals(true, backup.groupSameSpoolsWrite)
        assertEquals(true, backup.groupSameSpoolsReadOnly)
        assertEquals(ScanVibration.MEDIUM.storageValue, backup.scanVibration)
        assertEquals(SpoolSort.ID.storageValue, backup.spoolSort)
    }
}
