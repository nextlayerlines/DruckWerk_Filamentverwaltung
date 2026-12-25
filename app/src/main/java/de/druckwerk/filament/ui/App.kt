package de.druckwerk.filament.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.druckwerk.filament.ACTION_NEW_SPOOL
import de.druckwerk.filament.ACTION_SCAN
import de.druckwerk.filament.BuildConfig
import de.druckwerk.filament.InventoryViewModel
import de.druckwerk.filament.data.BottomBarAction
import de.druckwerk.filament.data.BottomBarSlots
import de.druckwerk.filament.data.StartView
import de.druckwerk.filament.data.ThemeDesign
import de.druckwerk.filament.data.ThemeMode
import de.druckwerk.filament.data.UiTextScale
import de.druckwerk.filament.data.availableBottomBarActions
import de.druckwerk.filament.data.bottomBarReplacedOverflowActions
import java.time.LocalDate

/** Ziel einer App-Verknüpfung oder eines NFC-Tags. */
private enum class LaunchKind { NEW_SPOOL, SCAN, WEIGH }

private data class LaunchRequest(
    val kind: LaunchKind,
    val spoolId: String = "",
) {
    val subtitle: String
        get() = when (kind) {
            LaunchKind.NEW_SPOOL -> "In welcher Tabelle soll die neue Spule angelegt werden?"
            LaunchKind.SCAN -> "In welcher Tabelle soll die gescannte Spule landen?"
            LaunchKind.WEIGH -> "In welcher Tabelle soll $spoolId gewogen werden?"
        }
}

@Composable
fun App(
    vm: InventoryViewModel = viewModel(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeDesign: ThemeDesign = ThemeDesign.PETROL_COPPER,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onThemeDesignChange: (ThemeDesign) -> Unit = {},
    uiTextScalePercent: Int = UiTextScale.DEFAULT_PERCENT,
    onUiTextScaleChange: (Int) -> Unit = {},
    initialAction: String? = null,
    pendingAction: String? = null,
    onActionHandled: () -> Unit = {},
    initialNfcId: String? = null,
    pendingNfcId: String? = null,
    onNfcHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    val hasInitialLaunch = initialAction != null || initialNfcId != null
    // Nur schreibbare, eingerichtete Tabellen kommen für Anlegen, Scannen und
    // Wiegen infrage. Offline ist keine Tabelle schreibbar. Bei mehreren fragt
    // die App nach der Zieltabelle.
    val writableProfiles = if (state.offline) {
        emptyList()
    } else {
        state.profiles.filter { !it.readOnly && it.ready }
    }

    // App-Verknüpfungen und NFC: Bei genau einer aktiven schreibbaren Tabelle
    // direkt zum Ziel starten, sonst die Übersicht zeigen und dort fragen.
    val startDestination = remember {
        val writable = if (state.offline) {
            emptyList()
        } else {
            state.profiles.filter { !it.readOnly && it.ready }
        }
        val only = writable.singleOrNull()
        val activeIsOnly = only != null && only.id == state.activeProfileId
        when {
            !hasInitialLaunch -> "inventory"
            !activeIsOnly -> "inventory"
            initialNfcId != null -> "detail/${Uri.encode(initialNfcId)}?weigh=true"
            initialAction == ACTION_NEW_SPOOL -> "create"
            initialAction == ACTION_SCAN -> "scan"
            else -> "inventory"
        }
    }
    val startedInAction = hasInitialLaunch
    // Der normale Ladebildschirm bleibt beim Kaltstart mindestens eine
    // Sekunde sichtbar, auch wenn der Bestand aus dem lokalen Zwischenstand
    // sofort verfügbar ist.
    var splashMinimumElapsed by remember { mutableStateOf(startedInAction) }
    LaunchedEffect(Unit) {
        if (!splashMinimumElapsed) {
            kotlinx.coroutines.delay(1000)
            splashMinimumElapsed = true
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var tableRequest by remember { mutableStateOf<LaunchRequest?>(null) }
    var showNoWritableTable by remember { mutableStateOf(false) }
    // Tabelle, zu der die Übersicht nach der Globalen Suche zurückkehrt.
    var searchOriginProfileId by rememberSaveable { mutableStateOf<String?>(null) }

    fun navigateTo(request: LaunchRequest) {
        when (request.kind) {
            LaunchKind.NEW_SPOOL -> navController.navigate("create") {
                launchSingleTop = true
            }
            LaunchKind.SCAN -> navController.navigate("scan") {
                launchSingleTop = true
            }
            LaunchKind.WEIGH -> navController.navigate(
                "detail/${Uri.encode(request.spoolId)}?weigh=true",
            ) {
                launchSingleTop = true
            }
        }
    }

    fun startLaunch(request: LaunchRequest) {
        if (state.offline) {
            vm.showOfflineNotice()
            return
        }
        val writable = state.profiles.filter { !it.readOnly && it.ready }
        when {
            writable.isEmpty() -> showNoWritableTable = true
            writable.size == 1 -> {
                val target = writable.first()
                if (target.id != state.activeProfileId) vm.selectProfile(target.id)
                navigateTo(request)
            }
            else -> tableRequest = request
        }
    }

    // Zurück zur Übersicht; legt sie an, wenn sie (Shortcut-Start) fehlt.
    fun backToOverview() {
        if (!navController.popBackStack("inventory", inclusive = false)) {
            navController.navigate("inventory") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Aktionen der unteren Schnellzugriffsleiste (feste Scan-Taste in der Mitte).
    val availableBarActions = availableBottomBarActions(
        readOnly = state.readOnly,
        showShoppingList = state.showShoppingList,
        showWatchlist = state.showWatchlist,
        globalSearchAvailable = state.globalSearchAvailable,
        showGlobalSearch = state.showGlobalSearch,
        showInventory = state.showInventory,
        showDataQuality = state.showDataQuality,
        showPrinters = state.showPrinters,
    )
    // Menüpunkte, die in der unteren Leiste liegen und deshalb im
    // Drei-Punkte-Menü ausgeblendet werden (nur wenn die Option aktiv ist).
    val replacedOverflowActions = bottomBarReplacedOverflowActions(
        showBottomBar = state.showBottomBar,
        showBottomBarItems = state.showBottomBarItems,
        replaceOverflow = state.bottomBarReplacesOverflow,
        bottomBarSlots = state.bottomBarSlots,
        availableActions = availableBarActions,
    )

    fun handleBottomBarAction(action: BottomBarAction) {
        if (action !in availableBarActions) return
        if (action == BottomBarAction.REFRESH) {
            vm.refresh()
            return
        }
        if (action == BottomBarAction.HOME) {
            if (currentRoute == "inventory") return
            searchOriginProfileId = null
            backToOverview()
            return
        }
        if (action != BottomBarAction.GLOBAL_SEARCH) {
            searchOriginProfileId = null
        } else {
            searchOriginProfileId = state.activeProfileId
        }
        val route = when (action) {
            BottomBarAction.SHOPPING_LIST -> "shopping"
            BottomBarAction.WATCHLIST -> "watchlist"
            BottomBarAction.GLOBAL_SEARCH -> "search"
            BottomBarAction.INVENTORY -> "settings/inventory"
            BottomBarAction.DATA_QUALITY -> "settings/data-quality"
            BottomBarAction.PRINTERS -> "settings/printers"
            BottomBarAction.SETTINGS -> "settings"
            else -> return
        }
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo("inventory") { inclusive = false }
            launchSingleTop = true
        }
    }

    fun scanFromBottomBar() {
        if (state.readOnly) {
            startLaunch(LaunchRequest(LaunchKind.SCAN))
        } else {
            navController.navigate("scan")
        }
    }

    // Aktion beim Kaltstart, sofern nicht schon direkt zum Ziel gestartet.
    LaunchedEffect(Unit) {
        if (startDestination != "inventory") return@LaunchedEffect
        val request = when {
            initialNfcId != null -> LaunchRequest(LaunchKind.WEIGH, initialNfcId)
            initialAction == ACTION_NEW_SPOOL -> LaunchRequest(LaunchKind.NEW_SPOOL)
            initialAction == ACTION_SCAN -> LaunchRequest(LaunchKind.SCAN)
            else -> null
        } ?: return@LaunchedEffect
        startLaunch(request)
    }

    // Aktionen, die eintreffen, während die App bereits läuft.
    LaunchedEffect(pendingAction, pendingNfcId) {
        if (pendingNfcId != null) {
            startLaunch(LaunchRequest(LaunchKind.WEIGH, pendingNfcId))
            onNfcHandled()
            return@LaunchedEffect
        }
        val request = when (pendingAction) {
            ACTION_NEW_SPOOL -> LaunchRequest(LaunchKind.NEW_SPOOL)
            ACTION_SCAN -> LaunchRequest(LaunchKind.SCAN)
            else -> null
        } ?: return@LaunchedEffect
        startLaunch(request)
        onActionHandled()
    }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            vm.clearError()
        }
    }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val undo = state.pendingUndo
        if (undo != null) {
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = "Rückgängig",
                withDismissAction = false,
                duration = SnackbarDuration.Long,
            )
            vm.clearMessage()
            if (result == SnackbarResult.ActionPerformed) {
                vm.undoDelete()
            } else {
                vm.clearUndo()
            }
        } else {
            snackbar.showSnackbar(message)
            vm.clearMessage()
        }
    }

    LaunchedEffect(state.updateNotice) {
        val notice = state.updateNotice ?: return@LaunchedEffect
        // Beim Kaltstart läuft die Prüfung schon, während noch das Logo zu sehen
        // ist. Den Hinweis erst danach einblenden, sonst läuft die Anzeigedauer
        // hinter dem Ladebildschirm ab.
        while (
            (state.loading && !state.initialLoadComplete) ||
            (!startedInAction && !splashMinimumElapsed)
        ) {
            kotlinx.coroutines.delay(100)
        }
        val result = snackbar.showSnackbar(
            message = notice,
            actionLabel = "Anzeigen",
            withDismissAction = false,
            duration = SnackbarDuration.Long,
        )
        vm.clearUpdateNotice()
        if (result == SnackbarResult.ActionPerformed) {
            navController.navigate("settings/update") {
                launchSingleTop = true
            }
        }
    }

    val bottomBarVisible = state.showBottomBar && showBottomBarOnRoute(currentRoute)
    val bottomBarSlots = List(BottomBarSlots.COUNT) { index ->
        val action = BottomBarAction.fromStorage(state.bottomBarSlots.getOrNull(index))
        action?.takeIf { it in availableBarActions }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .glassBackdrop()
            .pointerInput(Unit) {
                // Tippen außerhalb eines Eingabefelds schließt die Tastatur.
                detectTapGestures(onTap = { focusManager.clearFocus() })
            },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (bottomBarVisible) {
                    AppBottomBar(
                        slots = bottomBarSlots,
                        activeAction = bottomBarActionForRoute(currentRoute),
                        onAction = ::handleBottomBarAction,
                        onScan = ::scanFromBottomBar,
                        showItems = state.showBottomBarItems,
                    )
                }
            },
        ) { padding ->
            // Der Inhalt läuft bis unter die Glasleiste, damit er durch das
            // transluzente Menü schimmert. Nur oben wird Platz freigehalten;
            // die Höhe der Leiste geben wir scrollbaren Seiten als Reserve.
            val barInset = if (bottomBarVisible) padding.calculateBottomPadding() else 0.dp
            val navModifier = if (bottomBarVisible) {
                Modifier
                    .padding(top = padding.calculateTopPadding())
                    .consumeWindowInsets(WindowInsets.navigationBars)
            } else {
                Modifier.padding(padding)
            }
            CompositionLocalProvider(LocalBottomBarInset provides barInset) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = navModifier,
                ) {

                composable("inventory") {
                    InventoryScreen(
                        state = state,
                        onRefresh = vm::refresh,
                        onScan = { navController.navigate("scan") },
                        onAdd = { navController.navigate("create") },
                        onOpen = { id -> navController.navigate("detail/${Uri.encode(id)}") },
                        onSettings = { navController.navigate("settings") },
                        onManageTables = { navController.navigate("settings/tables") },
                        onSelectProfile = vm::selectProfile,
                        onShoppingList = { navController.navigate("shopping") },
                        showWatchlist = state.showWatchlist,
                        showGlobalSearch = state.globalSearchEnabled,
                        showBottomBar = state.showBottomBar,
                        replacedInOverflow = replacedOverflowActions,
                        watchlist = state.watchlist,
                        onWatchlist = { navController.navigate("watchlist") },
                        onGlobalSearch = {
                            searchOriginProfileId = state.activeProfileId
                            navController.navigate("search")
                        },
                        onInventory = { navController.navigate("settings/inventory") },
                        onDataQuality = { navController.navigate("settings/data-quality") },
                        onPrinters = { navController.navigate("settings/printers") },
                        onToggleWatchlist = vm::toggleWatchlist,
                        onLockedChange = { id, locked ->
                            vm.updateSpool(id, mapOf("locked" to locked.toString()))
                        },
                        onSaveWeight = { id, measured, location, shelf, compartment, spoolWeight ->
                            vm.updateSpool(
                                id,
                                weightFields(measured, location, shelf, compartment, spoolWeight),
                            )
                        },
                        onDeleteSpool = { id -> vm.deleteSpool(id) },
                        onBulkLocation = { ids, location, shelf, compartment ->
                            vm.updateSpools(
                                ids,
                                mapOf(
                                    "location" to location,
                                    "shelf" to shelf,
                                    "compartment" to compartment,
                                ),
                            )
                        },
                        onBulkDried = { ids ->
                            vm.updateSpools(ids, mapOf("lastDried" to LocalDate.now().toString()))
                        },
                        onBulkDelete = { ids -> vm.deleteSpools(ids) },
                        startInGrid = state.startView == StartView.GRID,
                        readOnly = state.readOnly,
                        showMultiSelect = state.showMultiSelect,
                        showShoppingList = state.showShoppingList,
                        groupSameSpools = if (state.readOnly) {
                            state.groupSameSpoolsReadOnly
                        } else {
                            state.groupSameSpoolsWrite
                        },
                    )
                }

                composable("shopping") {
                    if (!state.showShoppingList) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        ShoppingListScreen(
                            spools = state.spools,
                            lowStockPercent = state.lowStockPercent,
                            doneKeys = state.shoppingDone,
                            onBack = { navController.popBackStack() },
                            onToggleDone = vm::setShoppingDone,
                            onClearDone = vm::clearShoppingDone,
                            onOpen = { id -> navController.navigate("detail/${Uri.encode(id)}") },
                        )
                    }
                }

                composable("watchlist") {
                    if (!state.showWatchlist) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        WatchlistScreen(
                            spools = state.spools,
                            watchlist = state.watchlist,
                            onBack = { navController.popBackStack() },
                            onOpen = { id -> navController.navigate("detail/${Uri.encode(id)}") },
                            onToggleWatchlist = vm::toggleWatchlist,
                            onClear = vm::clearWatchlist,
                        )
                    }
                }

                composable("search") {
                    if (!state.globalSearchEnabled) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        // Treffer aus anderen Tabellen wechseln nur für die Details
                        // die aktive Tabelle. Beim Zurückkehren in die Suche gilt
                        // wieder die Tabelle, aus der die Suche geöffnet wurde.
                        LaunchedEffect(Unit) {
                            val origin = searchOriginProfileId
                            if (origin != null && origin != state.activeProfileId) {
                                vm.selectProfile(origin)
                            }
                        }
                        GlobalSearchScreen(
                            profiles = state.profiles,
                            activeProfileId = state.activeProfileId,
                            onBack = {
                                val origin = searchOriginProfileId
                                if (origin != null && origin != state.activeProfileId) {
                                    vm.selectProfile(origin)
                                }
                                searchOriginProfileId = null
                                navController.popBackStack()
                            },
                            loadSpools = { profileId -> vm.loadSpools(profileId) },
                            onOpen = { profileId, spoolId ->
                                if (profileId != state.activeProfileId) {
                                    vm.selectProfile(profileId)
                                }
                                navController.navigate("detail/${Uri.encode(spoolId)}")
                            },
                        )
                    }
                }

                composable("scan") {
                    ScanScreen(
                        onBack = { backToOverview() },
                        findSpool = { id -> state.spools.firstOrNull { it.id.equals(id, true) } },
                        knownIds = state.spools.map { it.id }.toSet(),
                        onScanned = { id ->
                            val exists = state.spools.any { it.id.equals(id, true) }
                            if (exists) {
                                navController.navigate("detail/${Uri.encode(id)}") {
                                    popUpTo("scan") { inclusive = true }
                                }
                            } else {
                                navController.navigate("create?scanned=${Uri.encode(id)}") {
                                    popUpTo("scan") { inclusive = true }
                                }
                            }
                        },
                        onWeigh = { id ->
                            navController.navigate("detail/${Uri.encode(id)}?weigh=true") {
                                popUpTo("scan") { inclusive = true }
                            }
                        },
                        onCreateWithId = { id ->
                            navController.navigate("create?scanned=${Uri.encode(id)}") {
                                popUpTo("scan") { inclusive = true }
                            }
                        },
                        scanMode = state.scanMode,
                        scanVibration = state.scanVibration,
                        knownLocations = remember(state.spools) {
                            knownValues(state.spools) { it.location }
                        },
                        knownShelves = remember(state.spools) {
                            knownValues(state.spools) { it.shelf }
                        },
                        knownCompartments = remember(state.spools) {
                            knownValues(state.spools) { it.compartment }
                        },
                        onSaveLocation = { id, location, shelf, compartment ->
                            vm.updateSpool(
                                id,
                                mapOf(
                                    "location" to location,
                                    "shelf" to shelf,
                                    "compartment" to compartment,
                                ),
                            )
                        },
                    )
                }

                composable(
                    route = "detail/{id}?weigh={weigh}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.StringType },
                        navArgument("weigh") {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                    ),
                ) { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    val weigh = entry.arguments?.getBoolean("weigh") ?: false
                    val spool = state.spools.firstOrNull { it.id.equals(id, true) }
                    DetailScreen(
                        spool = spool,
                        loading = state.loading,
                        openWeightOnStart = weigh,
                        spools = state.spools,
                        detailSwipe = state.detailSwipe,
                        groupSameSpools = if (state.readOnly) {
                            state.groupSameSpoolsReadOnly
                        } else {
                            state.groupSameSpoolsWrite
                        },
                        readOnly = state.readOnly,
                        onBack = {
                            // Zurück zur vorherigen Ansicht (Übersicht oder
                            // Einkaufsliste); notfalls die Übersicht anlegen.
                            if (!navController.popBackStack()) {
                                navController.navigate("inventory") {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        },
                        onRefresh = vm::refresh,
                        onSaveWeight = { measured, location, shelf, compartment, spoolWeight ->
                            vm.updateSpool(
                                id,
                                weightFields(measured, location, shelf, compartment, spoolWeight),
                            )
                        },
                        onSaveLocation = { location, shelf, compartment ->
                            vm.updateSpool(
                                id,
                                mapOf(
                                    "location" to location,
                                    "shelf" to shelf,
                                    "compartment" to compartment,
                                ),
                            )
                        },
                        onSaveNote = { note ->
                            vm.updateSpool(id, mapOf("note" to note))
                        },
                        onSavePrinter = { printer, slot ->
                            vm.updateSpool(
                                id,
                                mapOf("printer" to printer, "printerSlot" to slot),
                            )
                        },
                        onSaveTemperatures = { fields -> vm.updateSpool(id, fields) },
                        onSaveSpeeds = { fields -> vm.updateSpool(id, fields) },
                        onSaveArticle = { fields -> vm.updateSpool(id, fields) },
                        onSaveDrying = { date ->
                            vm.updateSpool(id, mapOf("lastDried" to date))
                        },
                        onSaveLocked = { locked ->
                            vm.updateSpool(id, mapOf("locked" to locked.toString()))
                        },
                        inWatchlist = state.watchlist.any { it.equals(id, ignoreCase = true) },
                        onToggleWatchlist = { vm.toggleWatchlist(id) },
                        showWatchlist = state.showWatchlist,
                        dryingIntervals = state.dryingIntervals,
                        showDrying = state.dryingReminder,
                        scanMode = state.scanMode,
                        scanVibration = state.scanVibration,
                        onCopy = { copyId ->
                            navController.navigate(
                                "create?scanned=${Uri.encode(copyId)}" +
                                    "&copy=${Uri.encode(id)}",
                            )
                        },
                        onNavigate = { nextId ->
                            navController.navigate("detail/${Uri.encode(nextId)}") {
                                popUpTo(entry.destination.id) { inclusive = true }
                            }
                        },
                        onDelete = {
                            // Sofort zurück zur Übersicht; Fehler beim Löschen
                            // werden dort als Meldung angezeigt. Stammt die
                            // Detailansicht aus der Globalen Suche, kehrt die
                            // Übersicht danach zur ursprünglichen Tabelle zurück.
                            val restore = searchOriginProfileId
                            if (restore != null && restore != state.activeProfileId) {
                                vm.deleteSpool(id) { vm.selectProfile(restore) }
                            } else {
                                vm.deleteSpool(id)
                            }
                            backToOverview()
                        },
                        onCreateMissing = {
                            navController.navigate("create?scanned=${Uri.encode(id)}") {
                                popUpTo("inventory")
                            }
                        },
                    )
                }

                composable(
                    route = "edit/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    val spool = state.spools.firstOrNull { it.id.equals(id, true) }
                    if (spool == null) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        EditSpoolScreen(
                            existing = spool,
                            initialId = spool.id,
                            isNew = false,
                            busy = state.saving,
                            onBack = { navController.popBackStack() },
                            onCopy = { copyId ->
                                navController.navigate(
                                    "create?scanned=${Uri.encode(copyId)}" +
                                        "&copy=${Uri.encode(spool.id)}",
                                ) {
                                    // Die Kopie ist ein eigener Vorgang; die
                                    // Bearbeiten-Seite nicht im Verlauf behalten.
                                    popUpTo("edit/{id}") { inclusive = true }
                                }
                            },
                            onSave = { _, fields ->
                                vm.updateSpool(spool.id, fields) { navController.popBackStack() }
                            },
                        )
                    }
                }

                composable(
                    route = "create?scanned={scanned}&copy={copy}",
                    arguments = listOf(
                        navArgument("scanned") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("copy") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val scanned = entry.arguments?.getString("scanned").orEmpty()
                    val copyId = entry.arguments?.getString("copy").orEmpty()
                    val copyFrom = state.spools.firstOrNull {
                        copyId.isNotBlank() && it.id.equals(copyId, true)
                    }
                    EditSpoolScreen(
                        existing = null,
                        initialId = scanned,
                        isNew = true,
                        copyFrom = copyFrom,
                        busy = state.creating,
                        spools = state.spools,
                        tableName = state.activeProfile?.name,
                        profiles = state.profiles,
                        activeProfileId = state.activeProfileId,
                        onSelectTable = vm::selectProfile,
                        onBack = {
                            if (copyFrom != null) {
                                navController.popBackStack()
                            } else {
                                backToOverview()
                            }
                        },
                        onSave = { id, fields ->
                            vm.createSpool(id, fields) { newId ->
                                if (startedInAction) {
                                    // Beim Shortcut-Start fehlt die Übersicht im
                                    // Verlauf; als Basis unter das Detail legen.
                                    navController.navigate("inventory") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                                navController.navigate("detail/${Uri.encode(newId)}") {
                                    // Das Formular nicht im Zurück-Verlauf lassen.
                                    popUpTo("create?scanned={scanned}&copy={copy}") { inclusive = true }
                                }
                            }
                        },
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        state = state,
                        themeMode = themeMode,
                        themeDesign = themeDesign,
                        uiTextScalePercent = uiTextScalePercent,
                        startView = state.startView,
                        onBack = { navController.popBackStack() },
                        onTables = { navController.navigate("settings/tables") },
                        onAppearance = { navController.navigate("settings/appearance") },
                        onFeatures = { navController.navigate("settings/features") },
                        onBackup = { navController.navigate("settings/backup") },
                        onDrying = { navController.navigate("settings/drying") },
                        onUpdates = { navController.navigate("settings/update") },
                    )
                }

                composable("settings/inventory") {
                    InventorySessionScreen(
                        spools = state.spools,
                        readOnly = state.readOnly,
                        onBack = { navController.popBackStack() },
                        onSaveWeight = { id, measured, location, shelf, compartment, spoolWeight ->
                            vm.updateSpool(
                                id,
                                weightFields(measured, location, shelf, compartment, spoolWeight),
                            )
                        },
                        onDeleteSpool = { id -> vm.deleteSpool(id) },
                        scanVibration = state.scanVibration,
                    )
                }

                composable("settings/tables") {
                    TableSettingsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveProfile = vm::updateProfileSettings,
                        onTestProfile = vm::testProfile,
                        onPrepareProfile = vm::prepareProfile,
                        onAddProfile = vm::addProfile,
                        onSelectProfile = vm::selectProfile,
                        onDeleteProfile = vm::deleteProfile,
                        onAddSheetProfile = vm::addSheetProfile,
                        onUpdateSheetProfile = vm::updateSheetProfile,
                        onTestSheetProfile = vm::testSheetProfile,
                        onClearTest = vm::clearTestResult,
                        onLoadViewConfig = vm::loadViewConfig,
                        onSaveViewConfig = vm::saveViewConfig,
                        onCloseViewConfig = vm::closeViewConfig,
                        onImportFor = vm::importSpools,
                        onLoadSpools = vm::loadSpools,
                        onMessage = vm::showMessage,
                    )
                }

                composable("settings/appearance") {
                    AppearanceSettingsScreen(
                        themeMode = themeMode,
                        themeDesign = themeDesign,
                        textScalePercent = uiTextScalePercent,
                        startView = state.startView,
                        cardResetColumns = state.cardResetColumns,
                        spoolSort = state.spoolSort,
                        lowStockPercent = state.lowStockPercent,
                        readOnly = state.readOnly,
                        onBack = { navController.popBackStack() },
                        onThemeModeChange = onThemeModeChange,
                        onThemeDesignChange = onThemeDesignChange,
                        onTextScaleChange = onUiTextScaleChange,
                        onStartViewChange = vm::setStartView,
                        onCardResetColumnsChange = vm::setCardResetColumns,
                        onSpoolSortChange = vm::setSpoolSort,
                        onLowStockPercentChange = vm::setLowStockPercent,
                    )
                }

                composable("settings/features") {
                    FeatureSettingsScreen(
                        detailSwipe = state.detailSwipe,
                        showShoppingList = state.showShoppingList,
                        showWatchlist = state.showWatchlist,
                        showGlobalSearch = state.showGlobalSearch,
                        globalSearchAvailable = state.globalSearchAvailable,
                        showInventory = state.showInventory,
                        showPrinters = state.showPrinters,
                        showStats = state.showStats,
                        groupSameSpoolsWrite = state.groupSameSpoolsWrite,
                        groupSameSpoolsReadOnly = state.groupSameSpoolsReadOnly,
                        showMultiSelect = state.showMultiSelect,
                        showDataQuality = state.showDataQuality,
                        showBottomBar = state.showBottomBar,
                        showBottomBarItems = state.showBottomBarItems,
                        bottomBarReplacesOverflow = state.bottomBarReplacesOverflow,
                        bottomBarSlots = state.bottomBarSlots,
                        scanMode = state.scanMode,
                        scanVibration = state.scanVibration,
                        updateCheckEnabled = state.updateCheckEnabled,
                        readOnly = state.readOnly,
                        onBack = { navController.popBackStack() },
                        onDetailSwipeChange = vm::setDetailSwipe,
                        onShowShoppingListChange = vm::setShowShoppingList,
                        onShowWatchlistChange = vm::setShowWatchlist,
                        onShowGlobalSearchChange = vm::setShowGlobalSearch,
                        onShowInventoryChange = vm::setShowInventory,
                        onShowPrintersChange = vm::setShowPrinters,
                        onShowStatsChange = vm::setShowStats,
                        onGroupSameSpoolsWriteChange = vm::setGroupSameSpoolsWrite,
                        onGroupSameSpoolsReadOnlyChange = vm::setGroupSameSpoolsReadOnly,
                        onShowMultiSelectChange = vm::setShowMultiSelect,
                        onShowDataQualityChange = vm::setShowDataQuality,
                        onShowBottomBarChange = vm::setShowBottomBar,
                        onShowBottomBarItemsChange = vm::setShowBottomBarItems,
                        onBottomBarReplacesOverflowChange = vm::setBottomBarReplacesOverflow,
                        onBottomBarSlotChange = vm::setBottomBarSlot,
                        onScanModeChange = vm::setScanMode,
                        onScanVibrationChange = vm::setScanVibration,
                        onUpdateCheckEnabledChange = vm::setUpdateCheckEnabled,
                    )
                }

                composable("settings/update") {
                    UpdateScreen(
                        currentVersion = BuildConfig.VERSION_NAME,
                        enabled = state.updateCheckEnabled,
                        checking = state.checkingUpdate,
                        result = state.updateResult,
                        onBack = { navController.popBackStack() },
                        onCheck = { vm.checkForUpdates(manual = true) },
                        onEnabledChange = vm::setUpdateCheckEnabled,
                    )
                }

                composable("settings/drying") {
                    DryingSettingsScreen(
                        reminder = state.dryingReminder,
                        intervals = state.dryingIntervals,
                        spools = state.spools,
                        onBack = { navController.popBackStack() },
                        onReminderChange = vm::setDryingReminder,
                        onDaysChange = vm::setDryingDays,
                        onOpenSpool = { id -> navController.navigate("detail/${Uri.encode(id)}") },
                    )
                }

                composable("settings/printers") {
                    PrinterOverviewScreen(
                        spools = state.spools,
                        onBack = { navController.popBackStack() },
                        onOpen = { id -> navController.navigate("detail/${Uri.encode(id)}") },
                    )
                }

                composable("settings/data-quality") {
                    if (state.readOnly || !state.showDataQuality) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        DataQualityScreen(
                            spools = state.spools,
                            hiddenIssues = state.hiddenDataIssues,
                            onBack = { navController.popBackStack() },
                            onOpen = { id -> navController.navigate("detail/${Uri.encode(id)}") },
                            onIssueEnabledChange = { type, enabled ->
                                vm.setDataIssueEnabled(type.name, enabled)
                            },
                        )
                    }
                }

                composable("settings/backup") {
                    BackupSettingsScreen(
                        onBack = { navController.popBackStack() },
                        createBackup = vm::backupJson,
                        onRestore = { raw ->
                            val backup = vm.restoreBackup(raw)
                            if (backup != null) {
                                onThemeModeChange(ThemeMode.fromStorage(backup.themeMode))
                                onThemeDesignChange(ThemeDesign.fromStorage(backup.themeDesign))
                                onUiTextScaleChange(backup.uiTextScalePercent)
                            }
                            backup != null
                        },
                        onMessage = vm::showMessage,
                    )
                }
            }
            }
        }

        tableRequest?.let { request ->
            TablePickerDialog(
                profiles = writableProfiles,
                activeProfileId = "",
                subtitle = request.subtitle,
                onDismiss = { tableRequest = null },
                onSelect = { id ->
                    tableRequest = null
                    vm.selectProfile(id)
                    navigateTo(request)
                },
                isProfileEnabled = { true },
            )
        }

        if (showNoWritableTable) {
            NoWritableTableDialog(
                onDismiss = { showNoWritableTable = false },
                onOpenTables = {
                    showNoWritableTable = false
                    navController.navigate("settings/tables") {
                        launchSingleTop = true
                    }
                },
            )
        }

        if (state.offlineNotice) {
            OfflineDialog(
                onDismiss = vm::dismissOfflineNotice,
                onRetry = vm::refresh,
            )
        }

        if (!state.offlineNotice) {
            state.backendIssue?.let { issue ->
                BackendUpdateDialog(
                    issue = issue,
                    onDismiss = vm::dismissBackendIssue,
                    onOpenTables = {
                        vm.dismissBackendIssue()
                        navController.navigate("settings/tables") {
                            launchSingleTop = true
                        }
                    },
                )
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) { data ->
            // Designangepasst statt der hellen Standard-Material-Fläche.
            AppSnackbar(data)
        }

        AnimatedVisibility(
            // Beim Shortcut-Start direkt zur Aktion, ohne Ladebildschirm.
            // Sonst mindestens eine Sekunde Ladebildschirm und länger, solange
            // der Bestand noch nicht geladen ist.
            visible = !startedInAction && (
                !splashMinimumElapsed ||
                    (state.loading && !state.initialLoadComplete)
                ),
            enter = EnterTransition.None,
            exit = fadeOut(animationSpec = tween(350)),
        ) {
            LoadingOverlay()
        }
    }
}

/**
 * Eigene Snackbar-Darstellung. Der Rahmen wird hier als Teil der Fläche
 * gezeichnet und liegt damit direkt an der sichtbaren Kante an. Bei der
 * Standard-Snackbar von Material sitzt der Rahmen außerhalb der Innenabstände
 * und steht dadurch sichtbar von der Fläche ab.
 */
@Composable
private fun AppSnackbar(data: SnackbarData) {
    val actionLabel = data.visuals.actionLabel
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
        ),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(
                start = 16.dp,
                end = if (actionLabel != null) 4.dp else 16.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = data.visuals.message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (actionLabel != null) {
                TextButton(
                    onClick = { data.performAction() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.inversePrimary,
                    ),
                ) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}

/**
 * Felder für einen Messwert-Update. Das Leerspulengewicht wird nur gesetzt,
 * wenn es erfasst wurde – sonst bleibt der bisherige Wert erhalten.
 */
private fun weightFields(
    measured: String,
    location: String,
    shelf: String,
    compartment: String,
    spoolWeight: String,
): Map<String, String> = buildMap {
    put("measuredWeight", measured)
    put("location", location)
    put("shelf", shelf)
    put("compartment", compartment)
    if (spoolWeight.isNotBlank()) put("spoolWeight", spoolWeight)
}
