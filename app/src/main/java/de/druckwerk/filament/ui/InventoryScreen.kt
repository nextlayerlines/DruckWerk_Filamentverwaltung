package de.druckwerk.filament.ui

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.druckwerk.filament.R
import de.druckwerk.filament.UiState
import de.druckwerk.filament.data.BottomBarAction
import de.druckwerk.filament.data.CsvExport
import de.druckwerk.filament.data.DryingIntervals
import de.druckwerk.filament.data.Spool
import de.druckwerk.filament.data.dryingDue
import java.time.LocalDate
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onScan: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
    onManageTables: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onShoppingList: () -> Unit = {},
    onWatchlist: () -> Unit = {},
    onGlobalSearch: () -> Unit = {},
    onInventory: () -> Unit = {},
    onDataQuality: () -> Unit = {},
    onPrinters: () -> Unit = {},
    onToggleWatchlist: (String) -> Unit = {},
    onLockedChange: (String, Boolean) -> Unit = { _, _ -> },
    onSaveWeight: (String, String, String, String, String, String) -> Unit =
        { _, _, _, _, _, _ -> },
    onDeleteSpool: (String) -> Unit = {},
    onBulkLocation: (Set<String>, String, String, String) -> Unit = { _, _, _, _ -> },
    onBulkDried: (Set<String>) -> Unit = {},
    onBulkDelete: (Set<String>) -> Unit = {},
    startInGrid: Boolean = false,
    readOnly: Boolean = false,
    showMultiSelect: Boolean = true,
    showShoppingList: Boolean = true,
    showWatchlist: Boolean = true,
    showGlobalSearch: Boolean = true,
    showBottomBar: Boolean = false,
    replacedInOverflow: Set<BottomBarAction> = emptySet(),
    watchlist: List<String> = emptyList(),
    groupSameSpools: Boolean = true,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var materialFilters by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var lowOnly by rememberSaveable { mutableStateOf(false) }
    var dryingOnly by rememberSaveable { mutableStateOf(false) }
    var colorBoard by rememberSaveable { mutableStateOf(startInGrid) }
    var cardColumns by rememberSaveable { mutableStateOf(0) }
    var showTablePicker by rememberSaveable { mutableStateOf(false) }
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var weighId by rememberSaveable { mutableStateOf<String?>(null) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    var sameGroup by remember { mutableStateOf<List<Spool>?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkLocation by remember { mutableStateOf(false) }
    var showBulkDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val knownLocations = remember(state.spools) { knownValues(state.spools) { it.location } }
    val knownShelves = remember(state.spools) { knownValues(state.spools) { it.shelf } }
    val knownCompartments = remember(state.spools) { knownValues(state.spools) { it.compartment } }

    // Änderungen an der Startansicht sofort übernehmen, aber ein manuelles
    // Umschalten in dieser Sitzung nicht zurücksetzen.
    var appliedStartView by rememberSaveable { mutableStateOf(startInGrid) }
    LaunchedEffect(startInGrid) {
        if (startInGrid != appliedStartView) {
            appliedStartView = startInGrid
            colorBoard = startInGrid
            if (startInGrid) {
                lowOnly = false
                dryingOnly = false
            }
        }
    }

    val materials = remember(state.spools) {
        val named = state.spools
            .map { it.material.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        // Spulen ohne Material bekommen einen eigenen Filter-Chip.
        if (state.spools.any { it.material.isBlank() }) named + NO_MATERIAL_LABEL else named
    }
    // „Fast leer“ gibt es nur in der Listenansicht.
    val lowActive = lowOnly && !colorBoard
    val dryingActive = dryingOnly && !colorBoard && state.dryingReminder
    val today = remember { LocalDate.now() }
    val dryingIntervals = state.dryingIntervals
    val dryingDueCount = remember(state.spools, dryingIntervals, today) {
        state.spools.count { it.dryingDue(today, dryingIntervals) }
    }
    val lowThreshold = lowStockRatio(state.lowStockPercent)
    val filtered = remember(
        state.spools,
        query,
        materialFilters,
        lowActive,
        dryingActive,
        dryingIntervals,
        today,
        lowThreshold,
        state.spoolSort,
    ) {
        sortForList(
            state.spools.filter { spool ->
                val matchesMaterial = spool.matchesMaterialFilters(materialFilters)
                val matchesQuery = spool.matchesQuery(query)
                val matchesLow = !lowActive || spool.isLowStock(lowThreshold)
                val matchesDrying = !dryingActive || spool.dryingDue(today, dryingIntervals)
                matchesMaterial && matchesQuery && matchesLow && matchesDrying
            },
            state.spoolSort,
        )
    }
    val totalRemaining = filtered.sumOf { it.remaining ?: 0 }
    // Gleiche Spulen (Material + Hersteller + Farbe) als eine Zeile bzw. Karte.
    // Ohne Gruppierung bleibt jede Spule einzeln, aber in der Listenreihenfolge.
    val grouped = remember(filtered, groupSameSpools, state.spoolSort) {
        if (groupSameSpools) {
            sortGroupsForList(groupIdenticalSpools(filtered), state.spoolSort)
        } else {
            filtered.map { SpoolGroup(listOf(it)) }
        }
    }
    val allRemaining = state.spools.sumOf { it.remaining ?: 0 }
    // Für die Einkaufsliste zählt der gesamte Bestand: Gibt es dieselbe Sorte
    // noch mit Rest, muss sie nicht nachbestellt werden.
    val shopping = remember(filtered, state.spools, lowThreshold) {
        shoppingListSpools(filtered, state.spools, lowThreshold)
    }
    // Geteilt werden nur die noch offenen Einträge (ohne Häkchen).
    val openShopping = remember(shopping, state.shoppingDone) {
        shopping.filterNot { it.shoppingEntryKey() in state.shoppingDone }
    }
    val stats = remember(state.spools, lowThreshold) {
        inventoryStats(state.spools, lowThreshold)
    }
    val filteredIds = remember(filtered) { filtered.map { it.id }.toSet() }
    val allFilteredSelected = filteredIds.isNotEmpty() && selectedIds.containsAll(filteredIds)

    fun clearSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }

    fun shareSelection() {
        val selected = state.spools.filter { it.id in selectedIds }
        if (selected.isEmpty()) return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Filament-Auswahl")
            putExtra(Intent.EXTRA_TEXT, CsvExport.build(selected))
        }
        context.startActivity(Intent.createChooser(send, "Auswahl teilen"))
    }

    // Beim Tabellenwechsel und beim Filtern keine unsichtbaren Spulen behalten.
    LaunchedEffect(state.activeProfileId) { clearSelection() }
    LaunchedEffect(showMultiSelect) {
        if (!showMultiSelect) clearSelection()
    }
    LaunchedEffect(filteredIds) {
        if (selectionMode) selectedIds = selectedIds.intersect(filteredIds)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        floatingActionButtonPosition = FabPosition.Center,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = {
                    // Auf sehr schmalen Displays bleibt neben den drei Aktionen
                    // wenig Platz; dort reicht der kurze Titel.
                    BoxWithConstraints {
                        val compact = maxWidth < 170.dp
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable(
                                    onClickLabel = "Tabelle wechseln",
                                    onClick = { showTablePicker = true },
                                ),
                            ) {
                                Text(
                                    text = if (compact) "Bestand" else "Aktueller Bestand",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = "Tabelle wechseln",
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = buildString {
                                    val tableName = state.activeProfile?.name.orEmpty()
                                    if (state.profiles.size > 1 && tableName.isNotBlank()) {
                                        append("$tableName · ")
                                    }
                                    if (state.spools.isEmpty()) {
                                        append(
                                            if (state.loading) "Lädt …" else "Noch keine Spulen",
                                        )
                                    } else {
                                        append(
                                            "${state.spools.size} Spulen · " +
                                                "${formatGrams(allRemaining)} Rest",
                                        )
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val next = !colorBoard
                            colorBoard = next
                            // Beim Wechsel in die Farbkarten die Listenfilter beenden.
                            if (next) {
                                lowOnly = false
                                dryingOnly = false
                                clearSelection()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (colorBoard) {
                                Icons.AutoMirrored.Filled.ViewList
                            } else {
                                Icons.Default.GridView
                            },
                            contentDescription = if (colorBoard) {
                                "Liste anzeigen"
                            } else {
                                "Farbkarten anzeigen"
                            },
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !state.loading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                    }
                    // Menüpunkte, die in der unteren Leiste liegen und die
                    // Option „Drei-Punkte-Menü ersetzen“ aktiv ist, entfallen hier.
                    val menuShoppingList = showShoppingList &&
                        BottomBarAction.SHOPPING_LIST !in replacedInOverflow
                    val menuWatchlist = showWatchlist &&
                        BottomBarAction.WATCHLIST !in replacedInOverflow
                    val menuGlobalSearch = showGlobalSearch &&
                        BottomBarAction.GLOBAL_SEARCH !in replacedInOverflow
                    val menuInventory = !readOnly && state.showInventory &&
                        BottomBarAction.INVENTORY !in replacedInOverflow
                    val menuDataQuality = !readOnly && state.showDataQuality &&
                        BottomBarAction.DATA_QUALITY !in replacedInOverflow
                    val menuPrinters = !readOnly && state.showPrinters &&
                        BottomBarAction.PRINTERS !in replacedInOverflow
                    val menuSettings = BottomBarAction.SETTINGS !in replacedInOverflow
                    val menuEntriesAvailable = menuShoppingList || menuWatchlist ||
                        menuGlobalSearch || menuInventory || menuDataQuality || menuPrinters
                    if (menuEntriesAvailable) {
                        InventoryHeaderMenu(
                            expanded = showMenu,
                            onOpen = { showMenu = true },
                            onDismiss = { showMenu = false },
                            showShoppingList = menuShoppingList,
                            showWatchlist = menuWatchlist,
                            showGlobalSearch = menuGlobalSearch,
                            showInventory = menuInventory,
                            showDataQuality = menuDataQuality,
                            showPrinters = menuPrinters,
                            showSettings = menuSettings,
                            onShoppingList = onShoppingList,
                            onWatchlist = onWatchlist,
                            onGlobalSearch = onGlobalSearch,
                            onInventory = onInventory,
                            onDataQuality = onDataQuality,
                            onPrinters = onPrinters,
                            onSettings = onSettings,
                        )
                    } else if (menuSettings) {
                        // Nur der Einstieg zu den Einstellungen übrig: zurück zum
                        // Zahnrad, das direkt öffnet.
                        IconButton(onClick = onSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Einstellungen")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (!readOnly && !showBottomBar) {
                FloatingActionButton(
                    onClick = onScan,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .size(68.dp)
                        .border(
                            width = 1.dp,
                            brush = glassBorderBrush(),
                            shape = CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterCenterFocus,
                        contentDescription = "Scannen",
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (!state.configured) {
                SetupCard(onSettings = onSettings, modifier = Modifier.padding(16.dp))
                return@Column
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .then(
                        if (showGlobalSearch) {
                            Modifier.onLongPressSearch(onGlobalSearch)
                        } else {
                            Modifier
                        },
                    ),
                singleLine = true,
                placeholder = { Text("ID, Material, Farbe, Ort, Notiz …") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Suche löschen")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.70f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                ),
                shape = RoundedCornerShape(18.dp),
            )

            if (materials.isNotEmpty() || (!colorBoard && state.spools.isNotEmpty())) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        GlassFilterChip(
                            selected = materialFilters.isEmpty() && !lowActive && !dryingActive,
                            onClick = {
                                materialFilters = emptyList()
                                lowOnly = false
                                dryingOnly = false
                            },
                            label = { Text("Alle") },
                        )
                    }
                    if (!colorBoard) {
                        item {
                            GlassFilterChip(
                                selected = lowOnly,
                                onClick = { lowOnly = !lowOnly },
                                label = { Text("Fast leer") },
                            )
                        }
                        if (state.dryingReminder && dryingDueCount > 0) {
                            item {
                                GlassFilterChip(
                                    selected = dryingOnly,
                                    onClick = { dryingOnly = !dryingOnly },
                                    label = { Text("Trocknen ($dryingDueCount)") },
                                    leadingIcon = {
                                        Icon(
                                            ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                    items(materials) { material ->
                        val isSelected = materialFilters.any {
                            it.equals(material, ignoreCase = true)
                        }
                        GlassFilterChip(
                            selected = isSelected,
                            onClick = {
                                // Tippen wählt genau dieses Material (bzw. hebt
                                // den Filter wieder auf).
                                materialFilters = if (isSelected) {
                                    emptyList()
                                } else {
                                    listOf(material)
                                }
                            },
                            onLongClick = {
                                // Langes Drücken fügt das Material der Auswahl
                                // hinzu oder entfernt es wieder.
                                materialFilters = if (isSelected) {
                                    materialFilters.filterNot {
                                        it.equals(material, ignoreCase = true)
                                    }
                                } else {
                                    materialFilters + material
                                }
                            },
                            label = { Text(material) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectionMode) {
                    Text(
                        text = if (selectedIds.isEmpty()) {
                            "Spulen auswählen"
                        } else {
                            "${selectedIds.size} ausgewählt"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            selectedIds = if (allFilteredSelected) emptySet() else filteredIds
                        },
                        enabled = filteredIds.isNotEmpty(),
                    ) {
                        Text(if (allFilteredSelected) "Keine" else "Alle")
                    }
                    TextButton(onClick = { clearSelection() }) {
                        Text("Fertig")
                    }
                } else {
                    Text(
                        text = "${filtered.size} Spule(n) · ${formatGrams(totalRemaining)} Rest",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (showShoppingList && lowActive && openShopping.isNotEmpty()) {
                        OutlinedIconButton(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Einkaufsliste Filament")
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        shoppingListText(openShopping, threshold = lowThreshold),
                                    )
                                }
                                context.startActivity(
                                    Intent.createChooser(send, "Einkaufsliste teilen"),
                                )
                            },
                            colors = IconButtonDefaults.outlinedIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.28f),
                            ),
                        ) {
                            Icon(
                                Icons.Default.IosShare,
                                contentDescription = "Einkaufsliste teilen",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (readOnly) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Nur Lesen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        if (!colorBoard && showMultiSelect) {
                            OutlinedIconButton(
                                onClick = {
                                    selectionMode = true
                                    selectedIds = emptySet()
                                },
                                colors = IconButtonDefaults.outlinedIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.28f),
                                ),
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Mehrfachauswahl",
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        OutlinedIconButton(
                            onClick = onAdd,
                            colors = IconButtonDefaults.outlinedIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.28f),
                            ),
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Neue Spule",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            if (selectionMode) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    item {
                        OutlinedButton(
                            onClick = { showBulkLocation = true },
                            enabled = selectedIds.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Ort")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                onBulkDried(selectedIds)
                                clearSelection()
                            },
                            enabled = selectedIds.isNotEmpty(),
                        ) {
                            Icon(
                                ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Getrocknet")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { shareSelection() },
                            enabled = selectedIds.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.Default.IosShare,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Teilen")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { showBulkDelete = true },
                            enabled = selectedIds.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Löschen")
                        }
                    }
                }
            }

            if (colorBoard) {
                when {
                    filtered.isEmpty() && state.spools.isEmpty() && !state.loading -> {
                        EmptyState(
                            title = if (readOnly) {
                                "Keine Spulen in dieser Tabelle"
                            } else {
                                "Noch keine Spulen"
                            },
                            text = if (readOnly) {
                                "In dieser Tabelle sind aktuell keine Spulen sichtbar."
                            } else {
                                "Scanne die ID einer Spule oder lege sie manuell an."
                            },
                            onScan = onScan,
                            onAdd = onAdd,
                            onRefresh = onRefresh,
                            readOnly = readOnly,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    filtered.isEmpty() && !state.loading -> {
                        EmptyState(
                            title = when {
                                dryingActive && query.isBlank() -> "Nichts zu trocknen"
                                lowActive && query.isBlank() -> "Nichts fast leer"
                                else -> "Nichts gefunden"
                            },
                            text = when {
                                dryingActive && query.isBlank() ->
                                    "Keine Spule hat ihr Trocknungsintervall überschritten."
                                lowActive && query.isBlank() ->
                                    "Alle Spulen haben mehr als ${state.lowStockPercent} % Rest."
                                else -> "Für „$query“ gibt es keinen Treffer."
                            },
                            onScan = onScan,
                            onAdd = onAdd,
                            onRefresh = onRefresh,
                            readOnly = readOnly,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    else -> ColorBoard(
                        groups = grouped,
                        onOpen = onOpen,
                        onOpenGroup = { sameGroup = it },
                        onWeigh = { weighId = it },
                        canWeigh = !readOnly,
                        columns = cardColumns,
                        onColumnsChange = { cardColumns = it },
                        resetColumns = state.cardResetColumns,
                        today = today,
                        dryingIntervals = dryingIntervals,
                        showDrying = state.dryingReminder,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                // Statistik und Spulenliste liegen in einer gemeinsamen
                // LazyColumn. So lässt sich auch eine ausgeklappte Statistik
                // mit vielen Materialien vollständig durchscrollen.
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 96.dp + LocalBottomBarInset.current,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    // In lesenden Tabellen wird die Statistik nie angezeigt.
                    if (!readOnly && state.showStats && state.spools.isNotEmpty()) {
                        item {
                            InventoryStatsCard(
                                stats = stats,
                                expanded = showStats,
                                onToggle = { showStats = !showStats },
                                selectedMaterials = materialFilters,
                                onMaterialClick = { material ->
                                    val onlyThis = materialFilters.size == 1 &&
                                        materialFilters.first()
                                            .equals(material, ignoreCase = true)
                                    materialFilters = if (onlyThis) {
                                        emptyList()
                                    } else {
                                        listOf(material)
                                    }
                                },
                            )
                        }
                    }

                    when {
                        filtered.isEmpty() && state.spools.isEmpty() && !state.loading -> {
                            item {
                                EmptyState(
                                    title = if (readOnly) {
                                        "Keine Spulen in dieser Tabelle"
                                    } else {
                                        "Noch keine Spulen"
                                    },
                                    text = if (readOnly) {
                                        "In dieser Tabelle sind aktuell keine Spulen sichtbar."
                                    } else {
                                        "Scanne die ID einer Spule oder lege sie manuell an."
                                    },
                                    onScan = onScan,
                                    onAdd = onAdd,
                                    onRefresh = onRefresh,
                                    readOnly = readOnly,
                                    modifier = Modifier.fillParentMaxHeight(0.75f),
                                )
                            }
                        }

                        filtered.isEmpty() && !state.loading -> {
                            item {
                                EmptyState(
                                    title = when {
                                        dryingActive && query.isBlank() -> "Nichts zu trocknen"
                                        lowActive && query.isBlank() -> "Nichts fast leer"
                                        else -> "Nichts gefunden"
                                    },
                                    text = when {
                                        dryingActive && query.isBlank() ->
                                            "Keine Spule hat ihr Trocknungsintervall überschritten."
                                        lowActive && query.isBlank() ->
                                            "Alle Spulen haben mehr als " +
                                                "${state.lowStockPercent} % Rest."
                                        else -> "Für „$query“ gibt es keinen Treffer."
                                    },
                                    onScan = onScan,
                                    onAdd = onAdd,
                                    onRefresh = onRefresh,
                                    readOnly = readOnly,
                                    modifier = Modifier.fillParentMaxHeight(0.75f),
                                )
                            }
                        }

                        else -> items(grouped, key = { it.lead.id }) { group ->
                            val groupIds = group.spools.map { it.id }.toSet()
                            val selected = groupIds.all { it in selectedIds }
                            val toggle = {
                                selectedIds = if (selected) {
                                    selectedIds - groupIds
                                } else {
                                    selectedIds + groupIds
                                }
                            }
                            SpoolCard(
                                group = group,
                                onClick = {
                                    if (selectionMode) {
                                        toggle()
                                    } else if (group.count > 1) {
                                        sameGroup = group.spools
                                    } else {
                                        onOpen(group.lead.id)
                                    }
                                },
                                onLongClick = if (selectionMode) {
                                    toggle
                                } else if (readOnly || group.count > 1) {
                                    null
                                } else {
                                    { weighId = group.lead.id }
                                },
                                today = today,
                                dryingIntervals = dryingIntervals,
                                showDrying = state.dryingReminder,
                                showLocation = !readOnly,
                                selectionMode = selectionMode,
                                selected = selected,
                                onToggleSelection = toggle,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTablePicker) {
        TablePickerDialog(
            profiles = state.profiles,
            activeProfileId = state.activeProfileId.orEmpty(),
            onDismiss = { showTablePicker = false },
            onSelect = { id ->
                query = ""
                materialFilters = emptyList()
                lowOnly = false
                onSelectProfile(id)
            },
            isProfileEnabled = { true },
            onManageTables = onManageTables,
        )
    }

    sameGroup?.let { group ->
        SameSpoolsDialog(
            spools = group,
            onDismiss = { sameGroup = null },
            onOpen = { id ->
                sameGroup = null
                onOpen(id)
            },
            readOnly = readOnly,
        )
    }

    val weighSpool = state.spools.firstOrNull { it.id == weighId }
    if (weighSpool != null) {
        WeightDialog(
            spool = weighSpool,
            knownLocations = knownLocations,
            knownShelves = knownShelves,
            knownCompartments = knownCompartments,
            onDismiss = { weighId = null },
            onSave = { measured, location, shelf, compartment, spoolWeight ->
                onSaveWeight(weighSpool.id, measured, location, shelf, compartment, spoolWeight)
                weighId = null
            },
            onDelete = {
                weighId = null
                onDeleteSpool(weighSpool.id)
            },
            inWatchlist = watchlist.any { it.equals(weighSpool.id, ignoreCase = true) },
            locked = weighSpool.locked,
            onToggleWatchlist = { onToggleWatchlist(weighSpool.id) },
            onToggleLocked = if (readOnly) {
                null
            } else {
                { locked -> onLockedChange(weighSpool.id, locked) }
            },
            showWatchlist = showWatchlist,
            quickChange = true,
        )
    }

    if (showBulkLocation) {
        val selectedSpools = state.spools.filter { it.id in selectedIds }
        fun common(selector: (Spool) -> String): String =
            selectedSpools.map(selector).distinct().singleOrNull().orEmpty()
        LocationDialog(
            location = common { it.location },
            shelf = common { it.shelf },
            compartment = common { it.compartment },
            knownLocations = knownLocations,
            knownShelves = knownShelves,
            knownCompartments = knownCompartments,
            title = "Lagerort für ${selectedIds.size} " +
                (if (selectedIds.size == 1) "Spule" else "Spulen"),
            onDismiss = { showBulkLocation = false },
            onSave = { location, shelf, compartment ->
                onBulkLocation(selectedIds, location, shelf, compartment)
                showBulkLocation = false
                clearSelection()
            },
        )
    }

    if (showBulkDelete) {
        val count = selectedIds.size
        AlertDialog(
            onDismissRequest = { showBulkDelete = false },
            title = {
                Text("$count ${if (count == 1) "Spule" else "Spulen"} löschen?")
            },
            text = {
                Text("Die ausgewählten Spulen werden aus der Tabelle entfernt.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = selectedIds
                        showBulkDelete = false
                        onBulkDelete(ids)
                        clearSelection()
                    },
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDelete = false }) {
                    Text("Abbrechen")
                }
            },
        )
    }
}

@Composable
fun ColorSwatch(
    hex: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
) {
    val colors = parseHexColors(hex)
    val transparent = colors.any { it.alpha < 1f }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (transparent) {
                    Modifier.alphaCheckerboard(cellSize = 6.dp)
                } else {
                    Modifier
                },
            )
            .then(
                if (colors.isNotEmpty()) {
                    Modifier.colorValueBackground(hex)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = CircleShape,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = "Farbpicker öffnen", onClick = onClick)
                } else {
                    Modifier
                },
            ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpoolCard(
    group: SpoolGroup,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    today: LocalDate = LocalDate.now(),
    dryingIntervals: DryingIntervals = DryingIntervals(),
    showDrying: Boolean = true,
    showLocation: Boolean = true,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelection: (() -> Unit)? = null,
) {
    val spool = group.lead
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(22.dp),
                tint = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
            )
            .combinedClickable(
                onClickLabel = if (selectionMode) "Auswahl umschalten" else "Details öffnen",
                onLongClickLabel = when {
                    selectionMode -> "Auswahl umschalten"
                    onLongClick != null -> "Schnelländerung"
                    else -> null
                },
                onLongClick = if (selectionMode) onToggleSelection else onLongClick,
                onClick = {
                    if (selectionMode) onToggleSelection?.invoke() else onClick()
                },
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggleSelection?.invoke() },
            )
            Spacer(Modifier.width(4.dp))
        }
        ColorSwatch(spool.colorHex)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = spool.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (group.hasLocked) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = group.lockedLabel,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            val meta = group.metaLabel
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showLocation) {
                Text(
                    text = group.locationLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val printerLine = group.printerLabel
            if (printerLine.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Print,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = printerLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val due = showDrying && group.spools.any { it.dryingDue(today, dryingIntervals) }
            if (due) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        ImageVector.vectorResource(R.drawable.ic_tumble_dryer),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Trocknen fällig",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatGrams(group.remaining),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = if (group.count > 1) "Rest gesamt" else "Rest",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SetupCard(onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                tint = MaterialTheme.colorScheme.primaryContainer,
                tintAlpha = 0.5f,
            )
            .padding(20.dp),
    ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Noch nicht mit der Tabelle verbunden",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Trage die /exec-URL deiner Apps-Script-Web-App und das Secret ein. " +
                    "Danach liest und schreibt die App direkt in dein Google-Sheet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onSettings) {
                Text("Jetzt einrichten")
            }
    }
}

@Composable
private fun EmptyState(
    title: String,
    text: String,
    onScan: () -> Unit,
    onAdd: () -> Unit,
    onRefresh: () -> Unit,
    readOnly: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!readOnly) {
                Button(onClick = onScan) {
                    Icon(
                        Icons.Default.FilterCenterFocus,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Scannen")
                }
                TextButton(onClick = onAdd) { Text("Manuell anlegen") }
            }
            TextButton(onClick = onRefresh) { Text("Neu laden") }
        }
    }
}

/** Drei-Punkte-Menü der Bestands-Kopfzeile im Glas-Stil. */
@Composable
private fun InventoryHeaderMenu(
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    showShoppingList: Boolean,
    showWatchlist: Boolean,
    showGlobalSearch: Boolean,
    showInventory: Boolean,
    showDataQuality: Boolean,
    showPrinters: Boolean,
    showSettings: Boolean,
    onShoppingList: () -> Unit,
    onWatchlist: () -> Unit,
    onGlobalSearch: () -> Unit,
    onInventory: () -> Unit,
    onDataQuality: () -> Unit,
    onPrinters: () -> Unit,
    onSettings: () -> Unit,
) {
    Box {
        IconButton(onClick = onOpen) {
            Icon(Icons.Default.MoreVert, contentDescription = "Menü")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(22.dp),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, glassBorderBrush()),
        ) {
            if (showShoppingList) {
                DropdownMenuItem(
                    text = { Text("Einkaufsliste") },
                    leadingIcon = {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null)
                    },
                    onClick = {
                        onDismiss()
                        onShoppingList()
                    },
                )
            }
            if (showWatchlist) {
                DropdownMenuItem(
                    text = { Text("Merkzettel") },
                    leadingIcon = {
                        Icon(Icons.Default.Bookmark, contentDescription = null)
                    },
                    onClick = {
                        onDismiss()
                        onWatchlist()
                    },
                )
            }
            if (showGlobalSearch) {
                DropdownMenuItem(
                    text = { Text("Globale Suche") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    onClick = {
                        onDismiss()
                        onGlobalSearch()
                    },
                )
            }
            if (showInventory) {
                DropdownMenuItem(
                    text = { Text("Inventur") },
                    leadingIcon = {
                        Icon(Icons.Default.Inventory2, contentDescription = null)
                    },
                    onClick = {
                        onDismiss()
                        onInventory()
                    },
                )
            }
            if (showDataQuality) {
                DropdownMenuItem(
                    text = { Text("Daten prüfen") },
                    leadingIcon = {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                    },
                    onClick = {
                        onDismiss()
                        onDataQuality()
                    },
                )
            }
            if (showPrinters) {
                DropdownMenuItem(
                    text = { Text("Was ist eingelegt?") },
                    leadingIcon = {
                        Icon(Icons.Default.Print, contentDescription = null)
                    },
                    onClick = {
                        onDismiss()
                        onPrinters()
                    },
                )
            }
            if (showSettings) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Einstellungen") },
                    leadingIcon = {
                        Icon(Icons.Default.Settings, contentDescription = null)
                    },
                    onClick = {
                        onDismiss()
                        onSettings()
                    },
                )
            }
        }
    }
}

/**
 * Reagiert auf langes Drücken, ohne Tippen oder Texteingabe im Suchfeld zu
 * blockieren. Die Ereignisse werden in der Initial-Phase nur beobachtet und
 * nicht konsumiert.
 */
private fun Modifier.onLongPressSearch(onLongPress: () -> Unit): Modifier =
    pointerInput(onLongPress) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var pressed = true
                while (pressed) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    pressed = change?.pressed == true
                }
                true
            }
            if (released == null) onLongPress()
        }
    }
