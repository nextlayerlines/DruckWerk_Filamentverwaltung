package de.druckwerk.filament.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomBarTest {

    @Test
    fun `Standardbelegung hat vier gueltige Plaetze`() {
        assertEquals(
            listOf("home", "shopping_list", "global_search", "settings"),
            BottomBarSlots.DEFAULT,
        )
        assertEquals(BottomBarSlots.DEFAULT, BottomBarSlots.normalize(null))
        assertEquals(4, BottomBarSlots.DEFAULT.size)
    }

    @Test
    fun `normalize entfernt Unbekanntes und Doppeltes`() {
        val normalized = BottomBarSlots.normalize(
            listOf("settings", "unbekannt", "settings", "refresh"),
        )
        assertEquals(listOf("settings", "", "", "refresh"), normalized)
    }

    @Test
    fun `encode und decode erhalten leere Plaetze`() {
        val slots = listOf("watchlist", "", "settings", "refresh")
        val encoded = BottomBarSlots.encode(slots)
        assertEquals("watchlist,,settings,refresh", encoded)
        assertEquals(slots, BottomBarSlots.decode(encoded))
        assertEquals(BottomBarSlots.DEFAULT, BottomBarSlots.decode(null))
    }

    @Test
    fun `assign tauscht bereits belegte Aktionen`() {
        val slots = BottomBarSlots.DEFAULT
        val updated = BottomBarSlots.assign(slots, 0, BottomBarAction.SETTINGS)
        assertEquals(listOf("settings", "shopping_list", "global_search", "home"), updated)
    }

    @Test
    fun `assign leert einen Platz und ignoriert ungueltige Indizes`() {
        val cleared = BottomBarSlots.assign(BottomBarSlots.DEFAULT, 1, null)
        assertEquals(listOf("home", "", "global_search", "settings"), cleared)
        assertEquals(
            BottomBarSlots.DEFAULT,
            BottomBarSlots.assign(BottomBarSlots.DEFAULT, 9, BottomBarAction.REFRESH),
        )
    }

    @Test
    fun `verfuegbare Aktionen achten auf Schalter und Nur-Lese-Modus`() {
        val all = availableBottomBarActions(
            readOnly = false,
            showShoppingList = true,
            showWatchlist = true,
            globalSearchAvailable = true,
            showGlobalSearch = true,
            showInventory = true,
            showDataQuality = true,
            showPrinters = true,
        )
        assertEquals(BottomBarAction.entries.toList(), all)

        val readOnly = availableBottomBarActions(
            readOnly = true,
            showShoppingList = true,
            showWatchlist = true,
            globalSearchAvailable = false,
            showGlobalSearch = true,
            showInventory = true,
            showDataQuality = true,
            showPrinters = true,
        )
        assertTrue(BottomBarAction.HOME in readOnly)
        assertTrue(BottomBarAction.SETTINGS in readOnly)
        assertTrue(BottomBarAction.REFRESH in readOnly)
        assertTrue(BottomBarAction.SHOPPING_LIST in readOnly)
        assertTrue(BottomBarAction.WATCHLIST in readOnly)
        assertFalse(BottomBarAction.GLOBAL_SEARCH in readOnly)
        assertFalse(BottomBarAction.INVENTORY in readOnly)
        assertFalse(BottomBarAction.DATA_QUALITY in readOnly)
        assertFalse(BottomBarAction.PRINTERS in readOnly)
    }

    @Test
    fun `abgeschaltete Funktionen werden nicht angeboten`() {
        val actions = availableBottomBarActions(
            readOnly = false,
            showShoppingList = false,
            showWatchlist = false,
            globalSearchAvailable = true,
            showGlobalSearch = false,
            showInventory = false,
            showDataQuality = false,
            showPrinters = false,
        )
        assertEquals(
            listOf(BottomBarAction.HOME, BottomBarAction.SETTINGS, BottomBarAction.REFRESH),
            actions,
        )
    }

    @Test
    fun `Ersetzen blendet nur belegte und verfuegbare Menuepunkte im Overflow aus`() {
        val available = listOf(
            BottomBarAction.HOME,
            BottomBarAction.WATCHLIST,
            BottomBarAction.GLOBAL_SEARCH,
            BottomBarAction.SETTINGS,
            BottomBarAction.REFRESH,
        )
        val slots = listOf("watchlist", "settings", "shopping_list", "")
        assertEquals(
            setOf(
                BottomBarAction.WATCHLIST,
                BottomBarAction.SETTINGS,
            ),
            bottomBarReplacedOverflowActions(
                showBottomBar = true,
                showBottomBarItems = true,
                replaceOverflow = true,
                bottomBarSlots = slots,
                availableActions = available,
            ),
        )
        assertEquals(
            emptySet<BottomBarAction>(),
            bottomBarReplacedOverflowActions(
                showBottomBar = true,
                showBottomBarItems = true,
                replaceOverflow = false,
                bottomBarSlots = slots,
                availableActions = available,
            ),
        )
        assertEquals(
            emptySet<BottomBarAction>(),
            bottomBarReplacedOverflowActions(
                showBottomBar = false,
                showBottomBarItems = true,
                replaceOverflow = true,
                bottomBarSlots = slots,
                availableActions = available,
            ),
        )
        assertEquals(
            emptySet<BottomBarAction>(),
            bottomBarReplacedOverflowActions(
                showBottomBar = true,
                showBottomBarItems = false,
                replaceOverflow = true,
                bottomBarSlots = slots,
                availableActions = available,
            ),
        )
    }
}
