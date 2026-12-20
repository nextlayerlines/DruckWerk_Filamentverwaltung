package de.druckwerk.filament.data

/**
 * Einträge, die in der unteren Schnellzugriffsleiste belegt werden können.
 * Die Scan-Taste in der Mitte ist fest und kein Teil dieser Auswahl.
 */
enum class BottomBarAction(val storageValue: String) {
    HOME("home"),
    SHOPPING_LIST("shopping_list"),
    WATCHLIST("watchlist"),
    GLOBAL_SEARCH("global_search"),
    INVENTORY("inventory"),
    DATA_QUALITY("data_quality"),
    PRINTERS("printers"),
    SETTINGS("settings"),
    REFRESH("refresh"),
    ;

    companion object {
        fun fromStorage(value: String?): BottomBarAction? =
            entries.firstOrNull { it.storageValue == value }
    }
}

/**
 * Belegung der vier Plätze der unteren Leiste in fester Reihenfolge:
 * links außen, links innen, rechts innen, rechts außen. Eine leere Zeichenkette
 * bedeutet, dass der Platz frei bleibt.
 */
object BottomBarSlots {
    const val COUNT = 4

    val DEFAULT: List<String> = listOf(
        BottomBarAction.HOME.storageValue,
        BottomBarAction.SHOPPING_LIST.storageValue,
        BottomBarAction.GLOBAL_SEARCH.storageValue,
        BottomBarAction.SETTINGS.storageValue,
    )

    /** Gültige Aktionen, leere Plätze und keine doppelten Belegungen. */
    fun normalize(slots: List<String>?): List<String> {
        if (slots == null) return DEFAULT
        val seen = mutableSetOf<String>()
        return List(COUNT) { index ->
            val action = BottomBarAction.fromStorage(slots.getOrNull(index))
            if (action == null || !seen.add(action.storageValue)) "" else action.storageValue
        }
    }

    fun encode(slots: List<String>): String = normalize(slots).joinToString(",")

    fun decode(raw: String?): List<String> {
        if (raw == null) return DEFAULT
        return normalize(raw.split(","))
    }

    /**
     * Belegt einen Platz neu. Ist die Aktion bereits an einem anderen Platz,
     * werden die beiden Plätze getauscht, damit nichts doppelt erscheint.
     */
    fun assign(slots: List<String>, index: Int, action: BottomBarAction?): List<String> {
        val current = normalize(slots).toMutableList()
        if (index !in 0 until COUNT) return current
        val previous = current[index]
        val next = action?.storageValue.orEmpty()
        if (next.isEmpty()) {
            current[index] = ""
            return current
        }
        val existing = current.indexOf(next)
        current[index] = next
        if (existing >= 0 && existing != index) current[existing] = previous
        return current
    }
}

/**
 * Aktionen, die in der unteren Leiste aktuell angeboten werden können.
 * Ausgeblendete Funktionen und Einträge, die eine schreibbare Tabelle
 * voraussetzen, fehlen in Nur-Lese-Tabellen.
 */
fun availableBottomBarActions(
    readOnly: Boolean,
    showShoppingList: Boolean,
    showWatchlist: Boolean,
    globalSearchAvailable: Boolean,
    showGlobalSearch: Boolean,
    showInventory: Boolean,
    showDataQuality: Boolean,
    showPrinters: Boolean,
): List<BottomBarAction> = buildList {
    add(BottomBarAction.HOME)
    if (showShoppingList) add(BottomBarAction.SHOPPING_LIST)
    if (showWatchlist) add(BottomBarAction.WATCHLIST)
    if (globalSearchAvailable && showGlobalSearch) add(BottomBarAction.GLOBAL_SEARCH)
    if (!readOnly && showInventory) add(BottomBarAction.INVENTORY)
    if (!readOnly && showDataQuality) add(BottomBarAction.DATA_QUALITY)
    if (!readOnly && showPrinters) add(BottomBarAction.PRINTERS)
    add(BottomBarAction.SETTINGS)
    add(BottomBarAction.REFRESH)
}

/**
 * Menüpunkte, die im Drei-Punkte-Menü ausgeblendet werden, weil sie in der
 * unteren Leiste belegt sind. Greift nur, wenn Leiste und Menüpunkte sichtbar
 * sind und die Option zum Ersetzen eingeschaltet ist; berücksichtigt werden
 * nur Aktionen, die in der Leiste aktuell auch angeboten werden.
 */
fun bottomBarReplacedOverflowActions(
    showBottomBar: Boolean,
    showBottomBarItems: Boolean,
    replaceOverflow: Boolean,
    bottomBarSlots: List<String>,
    availableActions: List<BottomBarAction>,
): Set<BottomBarAction> {
    if (!showBottomBar || !showBottomBarItems || !replaceOverflow) return emptySet()
    return bottomBarSlots
        .mapNotNull { BottomBarAction.fromStorage(it) }
        .filter { it in availableActions }
        .toSet()
}
